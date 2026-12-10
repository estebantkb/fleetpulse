#!/usr/bin/env node
/**
 * FleetPulse OsmAnd GPS Simulator (FTW-64)
 *
 * Replays a realistic route in Quito, Ecuador to the OsmAnd ingestion endpoint
 * (`/api/osmand`) for one or more registered device IMEIs.
 * Zero external dependencies — requires Node 24+ (native fetch).
 */

const DEFAULT_BASE_URL = "http://localhost:8081";
const DEFAULT_IMEIS = ["000000000043001"];
const DEFAULT_INTERVAL_MS = 2000;
const KNOTS_PER_KMH = 1 / 1.852;

// Route in Quito, Ecuador (starts near DEMO-001 seed coordinate -0.224167, -78.493333)
const ECUADOR_ROUTE = [
  { lat: -0.224167, lon: -78.493333, bearing: 15, speedKmh: 38, label: "Av. 12 de Octubre & Patria" },
  { lat: -0.218500, lon: -78.491200, bearing: 18, speedKmh: 45, label: "Parque El Ejido" },
  { lat: -0.211200, lon: -78.488900, bearing: 20, speedKmh: 52, label: "Av. Amazonas & Colon" },
  { lat: -0.203800, lon: -78.486400, bearing: 12, speedKmh: 48, label: "Plaza Foch / Mariscal" },
  { lat: -0.195600, lon: -78.484800, bearing: 5, speedKmh: 55, label: "Av. Naciones Unidas" },
  { lat: -0.186900, lon: -78.484100, bearing: 355, speedKmh: 42, label: "Parque La Carolina" },
];

function printUsage() {
  console.log(`Usage: node tests/gps-simulator/simulate.mjs [options]

Options:
  --base-url <url>      Target base URL (default: BASE_URL env or ${DEFAULT_BASE_URL})
  --imeis <list>        Comma-separated device IMEIs (default: IMEIS env or ${DEFAULT_IMEIS.join(",")})
  --interval-ms <ms>    Delay between points in ms (default: ${DEFAULT_INTERVAL_MS})
  --mode <mode>         Simulation mode: normal | speeding | no-signal (default: normal)
  --speed-kmh <kmh>     Override speed in km/h (sent in knots per OsmAnd protocol)
  --stop-after <n>      Stop sending after N points (useful for no-signal; default: 2 in no-signal)
  --cycles <n>          Number of route passes (default: 1; use 0 for infinite loop)
  --method <GET|POST>   HTTP method for /api/osmand (default: POST)
  --sos                 Append alarm=sos query param (note: ignored until backend supports it)
  --ignition <on|off>   Append ignition=true|false query param (note: ignored until backend supports it)
  --dry-run             Print URLs without sending HTTP requests
  -h, --help            Show this help message
`);
}

function parseArgs(argv) {
  const opts = {
    baseUrl: process.env.BASE_URL || DEFAULT_BASE_URL,
    imeis: process.env.IMEIS
      ? process.env.IMEIS.split(",").map((s) => s.trim()).filter(Boolean)
      : [...DEFAULT_IMEIS],
    intervalMs: Number(process.env.INTERVAL_MS || DEFAULT_INTERVAL_MS),
    mode: "normal",
    speedKmh: null,
    stopAfter: null,
    cycles: 1,
    method: "POST",
    sos: false,
    ignition: null,
    dryRun: false,
  };

  for (let i = 0; i < argv.length; i += 1) {
    const arg = argv[i];
    const next = () => {
      if (i + 1 >= argv.length) {
        throw new Error(`Missing value for ${arg}`);
      }
      i += 1;
      return argv[i];
    };

    switch (arg) {
      case "--base-url":
        opts.baseUrl = next();
        break;
      case "--imeis":
        opts.imeis = next().split(",").map((s) => s.trim()).filter(Boolean);
        break;
      case "--interval-ms":
        opts.intervalMs = Number(next());
        break;
      case "--mode":
        opts.mode = next();
        break;
      case "--speed-kmh":
        opts.speedKmh = Number(next());
        break;
      case "--stop-after":
        opts.stopAfter = Number(next());
        break;
      case "--cycles":
        opts.cycles = Number(next());
        break;
      case "--method":
        opts.method = next().toUpperCase();
        break;
      case "--sos":
        opts.sos = true;
        break;
      case "--ignition":
        opts.ignition = next().toLowerCase();
        break;
      case "--dry-run":
        opts.dryRun = true;
        break;
      case "-h":
      case "--help":
        printUsage();
        process.exit(0);
        break;
      default:
        throw new Error(`Unknown argument: ${arg}`);
    }
  }

  if (!["normal", "speeding", "no-signal"].includes(opts.mode)) {
    throw new Error(`Invalid --mode "${opts.mode}". Expected normal, speeding, or no-signal.`);
  }
  if (!["GET", "POST"].includes(opts.method)) {
    throw new Error(`Invalid --method "${opts.method}". Expected GET or POST.`);
  }
  if (opts.imeis.length === 0) {
    throw new Error("At least one IMEI must be provided.");
  }
  if (!Number.isFinite(opts.intervalMs) || opts.intervalMs < 0) {
    throw new Error("--interval-ms must be a non-negative number.");
  }
  if (opts.mode === "no-signal" && opts.stopAfter === null) {
    opts.stopAfter = 2;
  }

  return opts;
}

function sleep(ms) {
  return new Promise((resolve) => setTimeout(resolve, ms));
}

function buildOsmandUrl(baseUrl, imei, point, opts) {
  const cleanBase = baseUrl.replace(/\/+$/, "");
  const url = new URL(`${cleanBase}/api/osmand`);

  let speedKmh = point.speedKmh;
  if (opts.speedKmh !== null && Number.isFinite(opts.speedKmh)) {
    speedKmh = opts.speedKmh;
  } else if (opts.mode === "speeding") {
    speedKmh = 115; // > 90 km/h typical urban/highway limit
  }

  const speedKnots = (speedKmh * KNOTS_PER_KMH).toFixed(2);
  const timestampSec = Math.floor(Date.now() / 1000);

  url.searchParams.set("id", imei);
  url.searchParams.set("lat", String(point.lat));
  url.searchParams.set("lon", String(point.lon));
  url.searchParams.set("timestamp", String(timestampSec));
  url.searchParams.set("speed", speedKnots);
  url.searchParams.set("bearing", String(point.bearing));

  if (opts.sos) {
    url.searchParams.set("alarm", "sos");
  }
  if (opts.ignition === "on" || opts.ignition === "true") {
    url.searchParams.set("ignition", "true");
  } else if (opts.ignition === "off" || opts.ignition === "false") {
    url.searchParams.set("ignition", "false");
  }

  return { url: url.toString(), speedKmh };
}

async function sendPoint(url, method, dryRun) {
  if (dryRun) {
    console.log(`[DRY-RUN] ${method} ${url}`);
    return true;
  }

  const response = await fetch(url, { method });
  if (!response.ok) {
    const body = await response.text();
    console.error(`[ERROR] ${method} ${url} -> HTTP ${response.status}: ${body}`);
    return false;
  }
  return true;
}

async function main() {
  const opts = parseArgs(process.argv.slice(2));
  console.log(
    `Starting OsmAnd simulator: baseUrl=${opts.baseUrl}, mode=${opts.mode}, imeis=${opts.imeis.join(",")}, intervalMs=${opts.intervalMs}`
  );

  let sentCount = 0;
  let cycle = 0;

  while (opts.cycles === 0 || cycle < opts.cycles) {
    cycle += 1;
    for (const point of ECUADOR_ROUTE) {
      if (opts.stopAfter !== null && sentCount >= opts.stopAfter) {
        console.log(
          `Stopped sending after ${sentCount} point(s) (mode=${opts.mode}). Device will transition to no-signal/offline once TTL expires.`
        );
        return;
      }

      for (const imei of opts.imeis) {
        const { url, speedKmh } = buildOsmandUrl(opts.baseUrl, imei, point, opts);
        const ok = await sendPoint(url, opts.method, opts.dryRun);
        if (ok && !opts.dryRun) {
          console.log(
            `[OK] imei=${imei} lat=${point.lat} lon=${point.lon} speed=${speedKmh}km/h (${point.label})`
          );
        }
      }

      sentCount += 1;
      await sleep(opts.intervalMs);
    }
  }

  console.log(`Simulation complete (${sentCount} route step(s) sent).`);
}

main().catch((err) => {
  console.error(`Simulator failed: ${err.message}`);
  process.exit(1);
});
