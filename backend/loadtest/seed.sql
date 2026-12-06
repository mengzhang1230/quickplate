-- 压测用种子数据：在 database-init.sql 的 3 家餐厅基础上，再加 500 家餐厅，每家 20 个菜品（共 10,000 个）
-- 用法（应用启动过一次、表已建好之后执行）：
--   docker compose exec -T db psql -U postgres -d onlineorder < loadtest/seed.sql
-- 之后用 INIT_DB=never 启动应用，否则启动时会删表重建，数据被清空。

INSERT INTO restaurants (name, address, image_url, phone)
SELECT 'Load Test Restaurant ' || g,
       g || ' Test Street, San Jose, CA 95112',
       'https://example.com/restaurant/' || g || '.jpg',
       '(408) 555-' || lpad(g::text, 4, '0')
FROM generate_series(1, 500) AS g;

INSERT INTO menu_items (restaurant_id, name, price, description, image_url)
SELECT r.id,
       'Dish ' || i || ' of ' || r.name,
       round((5 + random() * 25)::numeric, 2),
       'A test dish used for load testing. Item number ' || i || '.',
       'https://example.com/menu/' || r.id || '/' || i || '.jpg'
FROM restaurants r
CROSS JOIN generate_series(1, 20) AS i
WHERE r.name LIKE 'Load Test Restaurant %';

SELECT (SELECT count(*) FROM restaurants) AS restaurants,
       (SELECT count(*) FROM menu_items)  AS menu_items;
