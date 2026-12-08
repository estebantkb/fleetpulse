// Rate limit test: the public tracking route allows 5 requests per minute per IP,
// so 10 quick requests from the same machine must get at least one 429 from the gateway.
// Run: k6 run -e BASE_URL=https://qa.example.com tests/load/rate-limit.js
// It uses up this machine's limit on that route for about a minute.
import http from "k6/http";
import { check } from "k6";

const BASE_URL = __ENV.BASE_URL;
if (!BASE_URL) {
  throw new Error("Set BASE_URL, e.g. k6 run -e BASE_URL=https://qa.example.com tests/load/rate-limit.js");
}

export const options = {
  vus: 1,
  iterations: 1, // a single run that sends the 10 requests itself
  thresholds: {
    checks: ["rate==1"],
  },
};

export default function () {
  const statuses = [];
  for (let i = 0; i < 10; i++) {
    // Any token works: the limit is checked by IP before core-api looks at the token.
    statuses.push(http.get(`${BASE_URL}/api/public/track/k6-test`).status);
  }
  console.log(`statuses: ${statuses.join(", ")}`);

  check(statuses, {
    "the first request is not limited": (s) => s[0] !== 429,
    "at least one request answers 429": (s) => s.includes(429),
  });
}
