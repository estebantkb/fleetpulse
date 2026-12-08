// Load test: 10 virtual users for 1 minute. Fails if 95% of the answers take more than 500 ms.
// Run: k6 run -e BASE_URL=https://qa.example.com tests/load/load.js
import http from "k6/http";
import { check, sleep } from "k6";

const BASE_URL = __ENV.BASE_URL;
if (!BASE_URL) {
  throw new Error("Set BASE_URL, e.g. k6 run -e BASE_URL=https://qa.example.com tests/load/load.js");
}

export const options = {
  vus: 10,
  duration: "1m",
  thresholds: {
    http_req_duration: ["p(95)<500"],
  },
};

export default function () {
  const health = http.get(`${BASE_URL}/healthz`);
  check(health, { "healthz answers 200": (r) => r.status === 200 });
  sleep(1);
}
