// HTTP server for the P+R Live app: one route per data source, with answers shared by all users.

import { createServer } from 'node:http';
import { pathToFileURL } from 'node:url';
import { Cache } from './cache.js';
import { configuredSources, loadConfig } from './config.js';
import { fetchLines, linesCacheKey, linesRequestCity, parseLinesRequest } from './lines.js';
import { createLogger, duration } from './log.js';
import { createSources } from './sources.js';

const MINUTE = 60_000;
const DAY = 24 * 60 * MINUTE;
const MAX_BODY_BYTES = 100_000;

/** Lines change rarely and Overpass is shared, so answers are kept for a week and served stale for two months. */
const LINES_AGES = { ttlMs: 7 * DAY, staleMs: 60 * DAY };

/** Data providers, as named in the logs. */
const PROVIDERS = {
  lyon: 'data.grandlyon.com',
  madrid: 'EMT Madrid',
  prague: 'Golemio',
  switzerland: 'opentransportdata.swiss',
};

/** Licences that must be linked from the data they cover. */
const LICENCES = {
  lyon: 'https://data.grandlyon.com/portail/fr/assets/licences/Licence_mobilit%C3%A9s_V_02_2021.pdf',
};

/** Path -> data source, loader and cache ages. */
const ROUTES = {
  '/v1/lyon/parks': { source: 'lyon', load: 'lyonParks', ttlMs: MINUTE, staleMs: 15 * MINUTE },
  '/v1/madrid/parkings': { source: 'madrid', load: 'madridParkings', ttlMs: MINUTE, staleMs: 15 * MINUTE },
  '/v1/prague/parkings': { source: 'prague', load: 'pragueParkings', ttlMs: 60 * MINUTE, staleMs: 24 * 60 * MINUTE },
  '/v1/prague/measurements': { source: 'prague', load: 'pragueMeasurements', ttlMs: MINUTE, staleMs: 15 * MINUTE },
  '/v1/switzerland/parkings': { source: 'switzerland', load: 'switzerlandParkings', ttlMs: 30 * MINUTE, staleMs: 6 * 60 * MINUTE },
};

export function createApp(config, { fetchImpl = fetch, now = () => Date.now(), log = createLogger(), linesRetryDelaysMs } = {}) {
  const configured = configuredSources(config);
  const sources = createSources(config, fetchImpl, now);
  const cache = new Cache(now);
  const linesCache = new Cache(now, { file: config.linesCacheFile, log });

  /** POST /v1/lines: transit lines near the given car parks. */
  const handleLines = async (request, send) => {
    if (request.method !== 'POST') return send(405, JSON.stringify({ error: 'method not allowed' }));
    if (!configured.lines) return send(503, JSON.stringify({ error: 'lines are not configured on this server' }));
    let body = null;
    try {
      body = JSON.parse(await readBody(request));
    } catch {
      body = null;
    }
    const parks = parseLinesRequest(body);
    if (!parks) return send(400, JSON.stringify({ error: 'expected {"parks": [{"id", "lat", "lon"}]}' }));
    const label = `POST /v1/lines (${linesRequestCity(body) ?? 'unnamed city'}, ${parks.length} car parks)`;
    const key = linesCacheKey(parks);
    const state = linesCache.state(key, LINES_AGES.ttlMs);
    if (state === 'pending') log.info(`${label}: waiting for the lookup in progress`);
    const started = now();
    try {
      const entry = await linesCache.get(key, LINES_AGES, async () => {
        const lines = await fetchLines(parks, { overpassUrls: config.overpassUrls, fetchImpl, log, label, cache: linesCache, ages: LINES_AGES, retryDelaysMs: linesRetryDelaysMs });
        log.info(`${label}: done in ${duration(now() - started)}, kept for 7 days`);
        return Buffer.from(JSON.stringify(lines));
      });
      if (now() - entry.fetchedAt >= LINES_AGES.ttlMs) log.info(`${label}: lookup failed, served the lines from ${new Date(entry.fetchedAt).toISOString()}`);
      send(200, entry.body, { 'Cache-Control': 'private, max-age=3600' });
    } catch (error) {
      log.error(`${label}: failed after ${duration(now() - started)} (${error.message})`);
      send(502, JSON.stringify({ error: 'upstream unavailable' }));
    }
  };

  return createServer(async (request, response) => {
    const send = (status, body, headers = {}) => {
      response.writeHead(status, { 'Content-Type': 'application/json; charset=utf-8', ...headers });
      response.end(body);
    };
    const { pathname } = new URL(request.url, 'http://localhost');
    if (pathname === '/v1/lines') return handleLines(request, send);
    if (request.method !== 'GET') return send(405, JSON.stringify({ error: 'method not allowed' }));

    if (pathname === '/health') return send(200, JSON.stringify({ status: 'ok' }));
    if (pathname === '/v1/status') return send(200, JSON.stringify(configured));

    const route = ROUTES[pathname];
    if (!route) return send(404, JSON.stringify({ error: 'not found' }));
    if (!configured[route.source]) return send(503, JSON.stringify({ error: `${route.source} is not configured on this server` }));

    const label = `GET ${pathname}`;
    const provider = PROVIDERS[route.source];
    if (cache.state(pathname, route.ttlMs) === 'pending') log.info(`${label}: waiting for the call to ${provider} in progress`);
    const started = now();
    try {
      const entry = await cache.get(pathname, route, async () => {
        log.info(`${label}: calling ${provider}`);
        const body = await sources[route.load]();
        log.info(`${label}: ${provider} answered in ${duration(now() - started)}`);
        return body;
      });
      const age = now() - entry.fetchedAt;
      if (age >= route.ttlMs) log.info(`${label}: ${provider} failed, served its answer from ${duration(age)} ago`);
      const maxAge = Math.max(0, Math.round((route.ttlMs - age) / 1000));
      const licence = LICENCES[route.source];
      send(200, entry.body, { 'Cache-Control': `public, max-age=${maxAge}`, ...(licence && { Link: `<${licence}>; rel="license"` }) });
    } catch (error) {
      log.error(`${label}: ${provider} failed after ${duration(now() - started)} (${error.message})`);
      send(502, JSON.stringify({ error: 'upstream unavailable' }));
    }
  });
}

async function readBody(request) {
  let size = 0;
  const chunks = [];
  for await (const chunk of request) {
    size += chunk.length;
    if (size > MAX_BODY_BYTES) throw new Error('body too large');
    chunks.push(chunk);
  }
  return Buffer.concat(chunks).toString();
}

if (process.argv[1] && import.meta.url === pathToFileURL(process.argv[1]).href) {
  const config = loadConfig();
  const log = createLogger();
  createApp(config, { log }).listen(config.port, () => {
    const enabled = Object.entries(configuredSources(config)).filter(([, on]) => on).map(([name]) => name);
    log.info(`P+R Live server listening on port ${config.port}; sources: ${enabled.join(', ') || 'none'}`);
  });
}
