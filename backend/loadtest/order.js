// k6 压测：完整点餐流程（浏览 → 加购物车 → 查看购物车 → 结账）
// - setup()：给每个虚拟用户注册一个独立账号（每个账号有自己的购物车，不能共用）
// - 每个虚拟用户第一轮先登录一次（BCrypt 校验本身就慢，真实用户也不会每次下单都重新登录），之后 k6 自动带上会话 cookie
// - 每一轮：餐厅列表 → 随机一家的菜单 → 加 2–3 个菜 → 查看购物车 → 结账（生成订单）→ 查看订单历史，每步之间停 1–3 秒
//
// 运行（Docker）：
//   docker run --rm -i -e BASE_URL=http://host.docker.internal:8080 grafana/k6:0.54.0 run - < loadtest/order.js
// 环境变量：BASE_URL、VUS（默认 100）、DURATION（默认 3m）、RESTAURANTS（默认 503）

import http from 'k6/http';
import { check, sleep } from 'k6';

const BASE_URL = __ENV.BASE_URL || 'http://localhost:8080';
const RESTAURANTS = parseInt(__ENV.RESTAURANTS || '503');
const VUS = parseInt(__ENV.VUS || '100');
const PASSWORD = 'loadtest123';

const ENDPOINTS = ['restaurants', 'restaurant_menu', 'add_to_cart', 'get_cart', 'checkout', 'orders', 'login'];

const thresholds = { http_req_failed: ['rate<0.01'] };
for (const name of ENDPOINTS) {
  // 登录包含 BCrypt，不算在 150ms 目标里，只记录
  thresholds[`http_req_duration{name:${name}}`] = name === 'login' ? ['p(95)<5000'] : ['p(95)<150'];
}

export const options = {
  setupTimeout: '180s',
  // k6 默认每轮结束清空 cookie，会把登录会话也清掉；这里保留，模拟真实用户一直保持登录
  noCookiesReset: true,
  stages: [
    { duration: '30s', target: VUS },
    { duration: __ENV.DURATION || '3m', target: VUS },
    { duration: '10s', target: 0 },
  ],
  summaryTrendStats: ['avg', 'med', 'p(90)', 'p(95)', 'p(99)', 'max'],
  thresholds,
};

export function setup() {
  // 每次运行用不同的邮箱前缀，避免和上次压测注册的账号冲突
  const runId = Date.now();
  const users = [];
  for (let i = 1; i <= VUS; i++) {
    const email = `lt-${runId}-${i}@example.test`;
    const res = http.post(`${BASE_URL}/signup`,
      JSON.stringify({ email, password: PASSWORD, first_name: 'Load', last_name: `User${i}` }),
      { headers: { 'Content-Type': 'application/json' }, tags: { name: 'signup' } });
    if (res.status !== 201) throw new Error(`signup failed for ${email}: ${res.status}`);
    users.push(email);
  }
  return { users };
}

let loggedIn = false;

function think() {
  sleep(1 + Math.random() * 2);
}

export default function (data) {
  if (!loggedIn) {
    const email = data.users[(__VU - 1) % data.users.length];
    const res = http.post(`${BASE_URL}/login`, { username: email, password: PASSWORD }, { tags: { name: 'login' } });
    loggedIn = check(res, { 'login 200': (r) => r.status === 200 });
    if (!loggedIn) return;
  }

  const list = http.get(`${BASE_URL}/restaurants`, { tags: { name: 'restaurants' } });
  check(list, { 'restaurants 200': (r) => r.status === 200 });
  think();

  const restId = 1 + Math.floor(Math.random() * RESTAURANTS);
  const menu = http.get(`${BASE_URL}/restaurant/${restId}/menu`, { tags: { name: 'restaurant_menu' } });
  check(menu, { 'restaurant_menu 200': (r) => r.status === 200 });
  const items = menu.status === 200 ? menu.json() : [];
  think();

  const count = 2 + Math.floor(Math.random() * 2);
  for (let i = 0; i < count && items.length > 0; i++) {
    const item = items[Math.floor(Math.random() * items.length)];
    const add = http.post(`${BASE_URL}/cart`, JSON.stringify({ menu_id: item.id }),
      { headers: { 'Content-Type': 'application/json' }, tags: { name: 'add_to_cart' } });
    check(add, { 'add_to_cart 200': (r) => r.status === 200 });
    think();
  }

  const cart = http.get(`${BASE_URL}/cart`, { tags: { name: 'get_cart' } });
  check(cart, {
    'get_cart 200': (r) => r.status === 200,
    'cart has items': (r) => r.status === 200 && r.json('order_items').length > 0,
  });
  think();

  const checkout = http.post(`${BASE_URL}/cart/checkout`, null, { tags: { name: 'checkout' } });
  check(checkout, {
    'checkout 201': (r) => r.status === 201,
    'order has lines': (r) => r.status === 201 && r.json('lines').length > 0,
  });
  think();

  // 下单后查看订单历史（随着压测进行，每个用户的订单会越来越多）
  const orders = http.get(`${BASE_URL}/orders`, { tags: { name: 'orders' } });
  check(orders, { 'orders 200': (r) => r.status === 200 && r.json().length > 0 });
  think();
}

export function handleSummary(data) {
  const out = {};
  for (const name of ENDPOINTS) {
    const m = data.metrics[`http_req_duration{name:${name}}`];
    out[name] = m ? m.values : null;
  }
  out.total_requests = data.metrics.http_reqs.values.count;
  out.rps = data.metrics.http_reqs.values.rate;
  out.failed_rate = data.metrics.http_req_failed.values.rate;
  out.checks_passed_rate = data.metrics.checks.values.rate;
  return { stdout: JSON.stringify(out, null, 2) + '\n' };
}
