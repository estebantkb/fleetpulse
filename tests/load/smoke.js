// Smoke test: checks that an environment is up and that the API gateway protects the API
// (401 without a token, security headers and a request id on every answer).
// Run: k6 run -e BASE_URL=https://qa.example.com tests/load/smoke.js
import http from "k6/http";
import { check } from "k6";

// Environment under test, without a trailing slash.
const BASE_URL = __ENV.BASE_URL;
if (!BASE_URL) {
  throw new Error("Set BASE_URL, e.g. k6 run -e BASE_URL=https://qa.example.com tests/load/smoke.js");
}

export const options = {
  vus: 1, // one virtual user
  iterations: 5, // runs the default function 5 times
  thresholds: {
    checks: ["rate==1"], // every check must pass, otherwise k6 ends with an error
  },
};

export default function () {
  const health = http.get(`${BASE_URL}/healthz`);
  check(health, {
    "healthz answers 200 ok": (r) => r.status === 200 && r.body === "ok",
  });

  const vehicles = http.get(`${BASE_URL}/api/v1/vehicles`);
  check(vehicles, {
    "vehicles without a token answers 401": (r) => r.status === 401,
    // The gateway adds these headers to every answer, a 401 included.
    "has X-Content-Type-Options nosniff": (r) => r.headers["X-Content-Type-Options"] === "nosniff",
    "has X-Frame-Options DENY": (r) => r.headers["X-Frame-Options"] === "DENY",
    "has Strict-Transport-Security": (r) => !!r.headers["Strict-Transport-Security"],
    "has X-Request-Id": (r) => !!r.headers["X-Request-Id"],
  });
}
