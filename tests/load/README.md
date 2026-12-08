# Load Tests

Load and performance tests with [k6](https://grafana.com/docs/k6/latest/). They run from
outside the system (black-box), so they do not change any backend or frontend code.

| Test | What it checks |
| --- | --- |
| [`smoke.js`](smoke.js) | `/healthz` answers `200 ok`; `/api/v1/vehicles` without a token answers `401` with the gateway security headers and `X-Request-Id` |
| [`rate-limit.js`](rate-limit.js) | 10 quick requests to `/api/public/track/...` get at least one `429` (limit: 5 per minute per IP). Wait 1 minute before running it again |
| [`load.js`](load.js) | 10 virtual users for 1 minute on `/healthz`; 95% of the answers must take less than 500 ms |

## Run

Set `BASE_URL` to the environment under test, without a trailing slash:

```bash
# With k6 installed
k6 run -e BASE_URL=https://qa.example.com tests/load/smoke.js

# Or with Docker, from the repository root
docker run --rm -i grafana/k6 run -e BASE_URL=https://qa.example.com - < tests/load/smoke.js
```

Change `smoke.js` for `rate-limit.js` or `load.js` to run the other tests.
k6 exits with an error if a check or a threshold fails.
