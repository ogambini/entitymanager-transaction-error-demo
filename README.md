# EntityManager Bug Demo

Demonstrates why `@PersistenceContext` + manual `EntityTransaction` fails
under concurrent load with the error:

```
org.postgresql.Exception: Cannot commit when autoCommit is enabled
```

---

## Requirements

- Docker + Docker Compose
- (Optional) k6 for CLI load testing — https://k6.io/docs/get-started/installation/

---

## Quick Start

```bash
# 1. Build and start everything
docker compose up --build

# 2. Open the live dashboard
open http://localhost:8080
```

The dashboard auto-refreshes every second and shows:
- Total / Success / Failure counters
- Live failure rate bar
- Last 20 error messages with thread names

---

## How to Reproduce the Bug

### From the Dashboard (easiest)

| Button | What it does | Expected result |
|--------|-------------|-----------------|
| ▶ Sequential (5 req) | Fires 5 requests one-by-one | ✅ All succeed |
| 🔥 Concurrent (30 req) | Fires 30 requests simultaneously | ❌ Errors appear |

Click **Sequential** first — all green.
Click **Concurrent** — failures appear in the error log with:
```
Cannot commit when autoCommit is enabled
```

### From k6 CLI

```bash
# Sequential — should NOT fail
k6 run --vus 1 --iterations 20 k6/load_test.js

# Concurrent — WILL fail
k6 run --vus 30 --iterations 120 k6/load_test.js

# Gradual ramp-up (watch dashboard while running)
k6 run --stage 10s:1,30s:30,10s:0 k6/load_test.js
```

### Direct curl (sequential — safe)

```bash
for i in $(seq 1 10); do
  curl -s -X POST "http://localhost:8080/api/buggy/order?product=Widget&quantity=1"
  echo
done
```

### Direct curl (concurrent — triggers bug)

```bash
for i in $(seq 1 30); do
  curl -s -X POST "http://localhost:8080/api/buggy/order?product=Widget-$i&quantity=$i" &
done
wait
```

---

## Why It Fails

```
@PersistenceContext
private EntityManager em;   // <- PROXY, not the real EM

tx.begin();                 // setAutoCommit(false) on connection A
em.persist(order);          // proxy resolves connection B (pool pressure)
tx.commit();                // connection B: autoCommit still true -> ERROR
```

The proxy resolves a potentially different JDBC connection on each call.
Under sequential load the pool tends to reuse the same connection (lucky).
Under concurrent load the pool is saturated and rotates connections (bug surfaces).

---

## Reset Between Runs

```bash
curl -X POST http://localhost:8080/api/metrics/reset
```

Or click **Reset counters** in the dashboard.

---

## Stop

```bash
docker compose down -v
```
