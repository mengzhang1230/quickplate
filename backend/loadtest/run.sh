#!/usr/bin/env bash
# 一次完整的压测：启动应用 → 预热 → 正式压测 → 读缓存命中指标 → 关闭应用
# 用法：loadtest/run.sh cache [menu|order]     （开缓存）
#       loadtest/run.sh nocache [menu|order]   （关缓存，spring.cache.type=none）
#   第二个参数选压测脚本：menu = 只浏览（menu.js，默认）；order = 完整点餐流程（order.js）
# 前提：docker compose up -d 已启动，已执行 loadtest/seed.sql，已用 bootJar 打好包，
#       数据库里有测试账号 cachetest@example.test / test1234（用来读 /actuator 指标）
set -euo pipefail
cd "$(dirname "$0")/.."

MODE=${1:-cache}
SCRIPT=${2:-menu}
if [ "$SCRIPT" = menu ]; then OUT=loadtest/results/$MODE; else OUT=loadtest/results/${SCRIPT}_$MODE; fi
mkdir -p "$OUT"
BASE=http://localhost:8080
JAR=build/libs/OnlineOrder-0.0.1-SNAPSHOT.jar
JAVA=${JAVA_HOME:-/usr}/bin/java
k6() { # 用法：k6 [额外的 -e KEY=VAL ...]
  docker run --rm -i -e BASE_URL=http://host.docker.internal:8080 "$@" grafana/k6:0.54.0 run --quiet -
}

EXTRA=()
[ "$MODE" = nocache ] && EXTRA+=(--spring.cache.type=none)

# DevRunner 每次启动都会注册 foo@mail.com；INIT_DB=never 时表不重建，要先删掉它，否则启动报唯一键冲突
docker compose exec -T db psql -q -U postgres -d onlineorder -c "DELETE FROM customers WHERE email = 'foo@mail.com'" > /dev/null

# INIT_DB=never：保留种子数据；关掉调试日志，避免日志 IO 拖慢延迟
INIT_DB=never "$JAVA" -jar "$JAR" \
  --logging.level.org.springframework.jdbc.core=INFO \
  --logging.level.org.apache.coyote.http11.Http11InputBuffer=INFO \
  --logging.level.org.springframework.jdbc.datasource.init=INFO \
  ${EXTRA[@]+"${EXTRA[@]}"} > "$OUT/app.log" 2>&1 &
APP=$!
trap 'kill $APP 2>/dev/null || true' EXIT
until curl -s -o /dev/null "$BASE/restaurants"; do sleep 1; done
echo "[$MODE] app started"

echo "[$MODE] warmup (20 users)"
k6 -e VUS=20 -e DURATION=10s < "loadtest/$SCRIPT.js" > "$OUT/warmup.json" 2>/dev/null || true

metrics() {
  local jar; jar=$(mktemp)
  curl -s -m 30 -c "$jar" -o /dev/null -X POST "$BASE/login" -d 'username=cachetest@example.test&password=test1234' || true
  for cache in menu restaurantList cart; do
    for r in hit miss; do
      # 关缓存时没有这个指标，grep 会失败；用 || true 防止 set -e 让脚本直接退出
      v=$(curl -s -m 30 -b "$jar" "$BASE/actuator/metrics/cache.gets?tag=name:$cache&tag=result:$r" | grep -o '"value":[0-9.E]*' | cut -d: -f2 || true)
      echo "$cache.$r=${v:-n/a}"
    done
  done
  rm -f "$jar"
}
metrics > "$OUT/metrics_before.txt"

echo "[$MODE/$SCRIPT] main run (100 users)"
k6 < "loadtest/$SCRIPT.js" > "$OUT/summary.json" 2> "$OUT/k6.log" || true
metrics > "$OUT/metrics_after.txt"
echo "[$MODE] done"
