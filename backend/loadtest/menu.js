// k6 压测：模拟用户浏览餐厅和菜单（和前端 doordash-app 的 FoodList 请求顺序一致）
// 每个虚拟用户的一轮操作：打开首页加载餐厅列表（GET /restaurants），
// 然后随机点开 5 家餐厅（GET /restaurant/{id}/menu），每次之间停 1–3 秒（模拟用户思考时间）。
//
// 运行（Docker）：
//   docker run --rm -i -e BASE_URL=http://host.docker.internal:8080 grafana/k6:0.54.0 run - < loadtest/menu.js
// 环境变量：BASE_URL、VUS（默认 100）、DURATION（默认 3m）、RESTAURANTS（默认 503）

import http from 'k6/http';
import { check, sleep } from 'k6';

const BASE_URL = __ENV.BASE_URL || 'http://localhost:8080';
const RESTAURANTS = parseInt(__ENV.RESTAURANTS || '503');
const VUS = parseInt(__ENV.VUS || '100');

export const options = {
  stages: [
    { duration: '30s', target: VUS },               // 30 秒内逐步加到 VUS 个用户
    { duration: __ENV.DURATION || '3m', target: VUS }, // 保持 VUS 个用户
    { duration: '10s', target: 0 },                  // 逐步结束
  ],
  summaryTrendStats: ['avg', 'med', 'p(90)', 'p(95)', 'p(99)', 'max'],
  // 按接口分别统计延迟（k6 只为写在 thresholds 里的子指标出统计）；目标 p95 < 150ms
  thresholds: {
    'http_req_duration{name:all_restaurants}': ['p(95)<150'],
    'http_req_duration{name:restaurant_menu}': ['p(95)<150'],
    http_req_failed: ['rate<0.01'],
  },
};

function think() {
  sleep(1 + Math.random() * 2);
}

export default function () {
  const home = http.get(`${BASE_URL}/restaurants`, { tags: { name: 'all_restaurants' } });
  check(home, { 'all_restaurants 200': (r) => r.status === 200 });
  think();

  for (let i = 0; i < 5; i++) {
    const id = 1 + Math.floor(Math.random() * RESTAURANTS);
    const res = http.get(`${BASE_URL}/restaurant/${id}/menu`, { tags: { name: 'restaurant_menu' } });
    check(res, { 'restaurant_menu 200': (r) => r.status === 200 });
    think();
  }
}

// 只输出每个接口的延迟统计，不依赖外部库
export function handleSummary(data) {
  const pick = (name) => {
    const m = data.metrics[`http_req_duration{name:${name}}`];
    return m ? m.values : null;
  };
  const out = {
    all_restaurants: pick('all_restaurants'),
    restaurant_menu: pick('restaurant_menu'),
    total_requests: data.metrics.http_reqs.values.count,
    rps: data.metrics.http_reqs.values.rate,
    failed_rate: data.metrics.http_req_failed.values.rate,
  };
  return { stdout: JSON.stringify(out, null, 2) + '\n' };
}
