// Transit lines near car parks, from OpenStreetMap through the Overpass API.

import { createHash } from 'node:crypto';
import { setTimeout as sleep } from 'node:timers/promises';
import { duration } from './log.js';
import { UpstreamError } from './sources.js';

const RAIL_ROUTES = '^(subway|light_rail|tram|train|monorail)$';
const BUS_ROUTES = '^(bus|trolleybus)$';
const RAIL_RADIUS_M = 650;
const BUS_RADIUS_M = 300;
const BATCH_SIZE = 10;
const MAX_PARKS = 600;
const OVERPASS_TIMEOUT_MS = 120_000;
/** Waits between rounds over all endpoints, doubling as Overpass asks when at capacity. */
const RETRY_DELAYS_MS = [30, 60, 120, 240, 480, 960].map((seconds) => seconds * 1000);

/** The city named in a lines request, for the logs. */
export function linesRequestCity(body) {
  return typeof body?.city === 'string' && /^[a-z-]{1,40}$/.test(body.city) ? body.city : null;
}

/** Validates a `{"parks": [{"id", "lat", "lon"}]}` request; returns the parks with rounded coordinates, or null. */
export function parseLinesRequest(body) {
  const parks = body?.parks;
  if (!Array.isArray(parks) || parks.length === 0 || parks.length > MAX_PARKS) return null;
  const valid = parks.every((park) =>
    typeof park?.id === 'string' && park.id.length > 0 && park.id.length <= 200 &&
    Number.isFinite(park.lat) && Math.abs(park.lat) <= 90 && Number.isFinite(park.lon) && Math.abs(park.lon) <= 180);
  if (!valid) return null;
  const round = (value) => Math.round(value * 1e5) / 1e5;
  return parks
    .map((park) => ({ id: park.id, lat: round(park.lat), lon: round(park.lon) }))
    .sort((a, b) => (a.id < b.id ? -1 : a.id > b.id ? 1 : 0));
}

/** Cache key of a validated request. */
export function linesCacheKey(parks) {
  return 'lines:' + createHash('sha256').update(JSON.stringify(parks)).digest('hex');
}

/** Overpass query: for each car park, a marker, then the rail routes stopping within 650 m and the bus routes within 300 m. */
export function overpassQuery(parks) {
  const parts = ['[out:json][timeout:180];'];
  parks.forEach((park, index) => {
    const at = `${park.lat},${park.lon}`;
    parts.push(
      `node(around:${RAIL_RADIUS_M},${at})[public_transport~"^(stop_position|platform)$"]->.s;`,
      `make park index="${index}";out;`,
      `rel(bn.s)[type=route][route~"${RAIL_ROUTES}"];out tags;`,
      `node.s(around:${BUS_RADIUS_M},${at})->.b;`,
      `rel(bn.b)[type=route][route~"${BUS_ROUTES}"];out tags;`,
    );
  });
  return parts.join('\n');
}

/** Route tags per car park id from an Overpass answer, one entry per distinct route, ref and colour. */
export function parseOverpass(data, parks) {
  const result = Object.fromEntries(parks.map((park) => [park.id, []]));
  let current = null;
  const seen = new Set();
  for (const element of data.elements ?? []) {
    if (element.type === 'park') {
      current = parks[Number(element.tags?.index)]?.id ?? null;
      continue;
    }
    const tags = element.tags ?? {};
    if (current === null || element.type !== 'relation' || !tags.ref) continue;
    const line = {
      route: tags.route,
      ref: tags.ref,
      colour: tags.colour ?? null,
      service: tags.service ?? null,
      by_night: tags.by_night ?? null,
    };
    const key = `${current}|${line.route}|${line.ref}|${line.colour}`;
    if (seen.has(key)) continue;
    seen.add(key);
    result[current].push(line);
  }
  return result;
}

/** Overpass queries run one at a time: public instances allow few parallel queries per address. */
let queue = Promise.resolve();
let queued = 0;

/**
 * Fetches the lines of all `parks` in batches. Each batch tries every Overpass endpoint in turn, then again after
 * each of `retryDelaysMs`; batches already fetched are kept in `cache` so a retry only redoes the others.
 */
export async function fetchLines(parks, { overpassUrls, fetchImpl = fetch, log, label, cache, ages, retryDelaysMs = RETRY_DELAYS_MS }) {
  const total = Math.ceil(parks.length / BATCH_SIZE);
  log.info(`${label}: looking up transit lines in OpenStreetMap, ${total} batch${total > 1 ? 'es' : ''} of up to ${BATCH_SIZE} car parks`);
  const lines = {};
  for (let index = 0; index < total; index++) {
    const batch = parks.slice(index * BATCH_SIZE, (index + 1) * BATCH_SIZE);
    const name = `${label}: batch ${index + 1}/${total}`;
    const entry = await cache.get(`${linesCacheKey(batch)}:batch`, ages, async () => {
      if (queued > 0) log.info(`${name}: waiting for another OpenStreetMap lookup to finish`);
      queued += 1;
      const answer = queue.then(() => queryBatch(batch, name, overpassUrls, fetchImpl, log, retryDelaysMs));
      queue = answer.catch(() => {}).finally(() => { queued -= 1; });
      return Buffer.from(JSON.stringify(parseOverpass(await answer, batch)));
    });
    Object.assign(lines, JSON.parse(entry.body.toString()));
  }
  return { parks: lines };
}

async function queryBatch(batch, name, urls, fetchImpl, log, retryDelaysMs) {
  const query = overpassQuery(batch);
  const rounds = retryDelaysMs.length + 1;
  for (let round = 1; round <= rounds; round++) {
    for (const url of urls) {
      const host = new URL(url).host;
      const started = Date.now();
      log.info(`${name}: asking ${host}`);
      try {
        const response = await fetchImpl(url, {
          method: 'POST',
          headers: { 'Content-Type': 'application/x-www-form-urlencoded', 'User-Agent': 'PRLive-server/1.0' },
          body: new URLSearchParams({ data: query }).toString(),
          signal: AbortSignal.timeout(OVERPASS_TIMEOUT_MS),
        });
        if (!response.ok) throw new UpstreamError(`answered ${response.status}`);
        const data = await response.json();
        log.info(`${name}: ${host} answered in ${duration(Date.now() - started)}`);
        return data;
      } catch (error) {
        log.error(`${name}: ${host} failed after ${duration(Date.now() - started)} (${error.message})`);
      }
    }
    if (round < rounds) {
      const delay = retryDelaysMs[round - 1];
      log.info(`${name}: no Overpass server answered, trying again in ${duration(delay)} (round ${round + 1}/${rounds})`);
      await sleep(delay);
    }
  }
  throw new UpstreamError(`no Overpass server answered after ${rounds} rounds`);
}
