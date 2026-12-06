# QuickPlate — Full-Stack Food Ordering Platform

QuickPlate is a food ordering web app. Customers sign up, browse restaurants and menus, build a cart, and check out. Each checkout creates an order with price snapshots, and customers can view their order history.

**Tech stack:** Java 21 · Spring Boot 3.5 · Spring Data JDBC · Spring Security · PostgreSQL 15 · Caffeine cache · React 18 · Ant Design · Docker · JUnit 5 / Mockito / Testcontainers · JaCoCo · k6 · AWS (EC2, RDS)

## Architecture

```
React + Ant Design  ──HTTP (session cookie)──▶  Spring Boot
                                                 Controller → Service → Repository
                                                      │             │
                                               Caffeine cache   Spring Data JDBC
                                                                    │
                                                               PostgreSQL
```

- **Layered backend:** Controller → Service → Repository, with constructor-based dependency injection.
- **Data model:** `customers`, `restaurants`, `menu_items`, `carts`, `order_items` (cart lines), `orders`, `order_lines`, plus `authorities`. The schema is defined in [`database-init.sql`](backend/src/main/resources/database-init.sql) and enforces integrity with foreign-key and unique constraints.
- **Transactional checkout:** checkout runs in one transaction. It locks the cart rows (`SELECT ... FOR UPDATE`), writes the `orders` row and its `order_lines` (menu item name and unit price are copied as a snapshot), and then clears the cart.
- **Caching:** Caffeine caches the restaurant list, menus and carts (60 s TTL, size-bounded, stats exposed through Spring Boot Actuator). Writes to a cart evict that customer's cart cache.
- **Security:** Spring Security form login with BCrypt password hashing. Cart, checkout and order endpoints require authentication, while browsing restaurants and menus is public.

## API

| Method | Path | Auth | Description |
|---|---|---|---|
| POST | `/signup` | – | Register a customer |
| POST | `/login` / `/logout` | – | Session login / logout (Spring Security) |
| GET | `/restaurants` | – | List restaurants |
| GET | `/restaurant/{restaurantId}/menu` | – | Menu for one restaurant |
| GET | `/restaurants/menu` | – | All restaurants with their menus |
| GET | `/cart` | ✓ | Current cart |
| POST | `/cart` | ✓ | Add a menu item to the cart |
| POST | `/cart/checkout` | ✓ | Place an order from the cart |
| GET | `/orders` | ✓ | Order history |
| GET | `/orders/{orderId}` | ✓ | One order with its lines |

## Testing

There are 52 tests, all passing:
- **40 integration tests** (MockMvc + Testcontainers PostgreSQL) cover customers, menus, cart, orders and security rules, for example that unauthenticated requests to cart and checkout are rejected.
- **12 unit and service tests** (JUnit 5 + Mockito) include cache behavior tests.
- **JaCoCo line coverage:** 97.7% on the service layer.

```bash
cd backend
./gradlew test jacocoTestReport   # Docker must be running (Testcontainers)
```

## Load testing (k6)

Results are from a local run: one Apple M2 laptop ran the app, PostgreSQL and k6 together, with 503 restaurants and 10,030 seeded menu items and 100 virtual users. The full write-up is in [`backend/loadtest/RESULTS.md`](backend/loadtest/RESULTS.md).

**Full ordering flow** (browse → menu → add to cart → view cart → checkout → order history):

| Endpoint | p50 | p95 |
|---|---|---|
| `GET /restaurants` | 2.9 ms | 8.3 ms |
| `GET /restaurant/{id}/menu` | 4.3 ms | 11.9 ms |
| `POST /cart` | 9.2 ms | 18.3 ms |
| `POST /cart/checkout` | 12.0 ms | 22.1 ms |
| `GET /orders` | 6.3 ms | 14.3 ms |

Findings:
- **Payload fix:** the original home page loaded all menus at once (about 2 MB) and had a p95 of 14.8 s. Switching it to `/restaurants` (about 86 KB) brought the p95 down to 8.6 ms.
- **Cache hit rate:** the menu cache reached an 81.7% hit rate in the browsing workload.

## Run locally

```bash
# 1. Database
cd backend
docker compose up -d                       # PostgreSQL on localhost:5432

# 2. Backend (http://localhost:8080)
./gradlew bootRun

# 3. Frontend (http://localhost:3000)
cd ../frontend
npm install
npm start
```

The database connection is configured through the environment variables `DATABASE_URL`, `DATABASE_PORT`, `DATABASE_USERNAME` and `DATABASE_PASSWORD`. Their defaults point to the local Docker database.

## Deployment

The backend is packaged as a Docker image (see [`backend/Dockerfile`](backend/Dockerfile)) and was deployed on AWS EC2, with PostgreSQL on Amazon RDS.

## Project structure

```
backend/    Spring Boot API, schema, tests, k6 load tests
frontend/   React + Ant Design client
```
