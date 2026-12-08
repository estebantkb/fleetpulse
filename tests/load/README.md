# Load Tests

Load and performance tests with [k6](https://grafana.com/docs/k6/latest/). They run from
outside the system (black-box), so they do not change any backend or frontend code.

| Test | What it checks |
| --- | --- |
| [`smoke.js`](smoke.js) | `/healthz` answers `200 ok` and `/api/v1/vehicles` without a token answers `401` |

## Run

Set `BASE_URL` to the environment under test, without a trailing slash:

```bash
# With k6 installed
k6 run -e BASE_URL=https://qa.example.com tests/load/smoke.js

# Or with Docker, from the repository root
docker run --rm -i grafana/k6 run -e BASE_URL=https://qa.example.com - < tests/load/smoke.js
```

k6 exits with an error if any check fails.
