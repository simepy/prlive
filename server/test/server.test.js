import assert from 'node:assert/strict';
import { once } from 'node:events';
import { mkdtempSync, rmSync } from 'node:fs';
import { tmpdir } from 'node:os';
import { join } from 'node:path';
import { after, before, test } from 'node:test';
import { createFakeUpstream } from '../scripts/fake-upstream.js';
import { cantonOf } from '../src/cantons.js';
import { loadConfig } from '../src/config.js';
import { createApp } from '../src/server.js';

const quiet = { error() {}, info() {} };
let upstream;
let upstreamUrl;
const cacheDir = mkdtempSync(join(tmpdir(), 'prlive-test-'));
let apps = 0;

async function listen(server) {
  server.listen(0);
  await once(server, 'listening');
  return `http://localhost:${server.address().port}`;
}

/** Starts an app with the given environment and its own lines cache file; returns its base URL and a stop function. */
async function startApp(env, options = {}) {
  apps += 1;
  const config = loadConfig({ LINES_CACHE_FILE: join(cacheDir, `lines-${apps}.json`), ...env });
  const app = createApp(config, { log: quiet, ...options });
  const url = await listen(app);
  return { url, stop: () => app.close() };
}

const allSources = () => ({
  GRANDLYON_URL: upstreamUrl, GRANDLYON_USERNAME: 'user', GRANDLYON_PASSWORD: 'secret',
  EMT_URL: upstreamUrl, EMT_CLIENT_ID: 'client', EMT_PASS_KEY: 'pass',
  GOLEMIO_URL: upstreamUrl, GOLEMIO_API_KEY: 'key',
  SBB_PARKING_URL: `${upstreamUrl}/sbb/bike-and-car-parking.json`,
  OVERPASS_URLS: `http://localhost:1/unreachable,${upstreamUrl}/api/interpreter`,
});

before(async () => {
  upstream = createFakeUpstream();
  upstreamUrl = await listen(upstream.server);
});
after(() => {
  upstream.server.close();
  rmSync(cacheDir, { recursive: true, force: true });
});

test('status lists configured sources and unconfigured routes answer 503', async () => {
  const app = await startApp({ GOLEMIO_API_KEY: 'key' });
  try {
    assert.deepEqual(await (await fetch(`${app.url}/v1/status`)).json(), { lyon: false, madrid: false, prague: true, switzerland: true, lines: true });
    const response = await fetch(`${app.url}/v1/lyon/parks`);
    assert.equal(response.status, 503);
  } finally {
    app.stop();
  }
});

test('Lyon is fetched with basic auth and cached for a minute', async () => {
  let now = 1_000_000;
  const app = await startApp(allSources(), { now: () => now });
  try {
    const before = upstream.calls['/geoserver/sytral/ows'] ?? 0;
    const first = await fetch(`${app.url}/v1/lyon/parks`);
    assert.match(first.headers.get('link'), /^<https:\/\/data\.grandlyon\.com\/.+\.pdf>; rel="license"$/);
    assert.equal(first.status, 200);
    assert.equal((await first.json()).features[0].properties.id, 'VAI1');
    await fetch(`${app.url}/v1/lyon/parks`);
    assert.equal(upstream.calls['/geoserver/sytral/ows'], before + 1);
    now += 61_000;
    await fetch(`${app.url}/v1/lyon/parks`);
    assert.equal(upstream.calls['/geoserver/sytral/ows'], before + 2);
  } finally {
    app.stop();
  }
});

test('Madrid logs in once and again when the token is rejected', async () => {
  const app = await startApp(allSources());
  try {
    const loginsBefore = upstream.emtLogins;
    const body = await (await fetch(`${app.url}/v1/madrid/parkings`)).json();
    assert.equal(body.data.length, 3);
    assert.equal(upstream.emtLogins, loginsBefore + 1);
  } finally {
    app.stop();
  }
  // A second app instance holds no token, then another login makes the first token stale.
  let now = 0;
  const second = await startApp(allSources(), { now: () => now });
  try {
    await fetch(`${second.url}/v1/madrid/parkings`);
    const loginsBefore = upstream.emtLogins;
    await fetch(`${upstreamUrl}/v1/mobilitylabs/user/login/`, { headers: { 'X-ClientId': 'c', passKey: 'p' } });
    now += 61_000;
    const response = await fetch(`${second.url}/v1/madrid/parkings`);
    assert.equal(response.status, 200);
    assert.equal(upstream.emtLogins, loginsBefore + 2);
  } finally {
    second.stop();
  }
});

test('Prague car parks and measurements are fetched with the API key', async () => {
  const app = await startApp(allSources());
  try {
    const parks = await (await fetch(`${app.url}/v1/prague/parkings`)).json();
    const measurements = await (await fetch(`${app.url}/v1/prague/measurements`)).json();
    assert.equal(parks.features.length, 2);
    assert.equal(measurements[0].parking_id, 'tsk-zlicin-1');
  } finally {
    app.stop();
  }
});

test('a failed upstream answers 502, or the last answer while it is recent', async () => {
  let now = 0;
  let failing = false;
  const flaky = (url, init) => (failing ? Promise.reject(new Error('down')) : fetch(url, init));
  const app = await startApp(allSources(), { now: () => now, fetchImpl: flaky });
  try {
    failing = true;
    assert.equal((await fetch(`${app.url}/v1/lyon/parks`)).status, 502);
    failing = false;
    assert.equal((await fetch(`${app.url}/v1/lyon/parks`)).status, 200);
    failing = true;
    now += 5 * 60_000;
    assert.equal((await fetch(`${app.url}/v1/lyon/parks`)).status, 200);
    now += 20 * 60_000;
    assert.equal((await fetch(`${app.url}/v1/lyon/parks`)).status, 502);
  } finally {
    app.stop();
  }
});

test('Switzerland keeps P+Rail car parks with an estimate, trimmed to the fields the app uses', async () => {
  const app = await startApp(allSources());
  try {
    const { parks } = await (await fetch(`${app.url}/v1/switzerland/parkings`)).json();
    assert.deepEqual(parks.map((park) => park.id), ['sbb-seebach', 'sbb-bern-wankdorf']);
    assert.deepEqual(parks[0], {
      id: 'sbb-seebach', name: 'Zürich Seebach', city: 'Zürich Seebach', canton: 'ZH', lat: 47.4187, lon: 8.5447,
      capacity: 14, occupancy: 0.5556, level: 'MEDIUM',
    });
    assert.equal(parks[1].canton, 'BE');
  } finally {
    app.stop();
  }
});

test('the canton comes from the postcode, or the nearest locality when it spans cantons or is unknown', () => {
  assert.equal(cantonOf('8001', 8.54, 47.37), 'ZH');
  assert.equal(cantonOf('4303', 7.7262, 47.5376), 'AG');
  assert.equal(cantonOf('1290', 6.1647, 46.2813), 'GE');
  assert.equal(cantonOf('1290', 6.133, 46.315), 'VD');
  assert.equal(cantonOf(undefined, 7.4643, 46.9677), 'BE');
});

test('lines are fetched from the next Overpass endpoint, in batches, and cached', async () => {
  const app = await startApp(allSources());
  const post = (body) => fetch(`${app.url}/v1/lines`, { method: 'POST', body: JSON.stringify(body) });
  try {
    const parks = Array.from({ length: 25 }, (_, i) => ({ id: `p${i}`, lat: 45 + i / 100, lon: 4.8 }));
    const before = upstream.calls['/api/interpreter'] ?? 0;
    const body = await (await post({ parks })).json();
    assert.equal(Object.keys(body.parks).length, 25);
    assert.deepEqual(body.parks.p3.map((line) => line.ref), ['T1', 'S6', '24', 'N8']);
    assert.equal(upstream.calls['/api/interpreter'], before + 3);
    await post({ parks: [...parks].reverse() });
    assert.equal(upstream.calls['/api/interpreter'], before + 3);
  } finally {
    app.stop();
  }
});

test('invalid lines requests answer 400', async () => {
  const app = await startApp(allSources());
  try {
    const response = await fetch(`${app.url}/v1/lines`, { method: 'POST', body: '{"parks":[{"id":"a","lat":"x"}]}' });
    assert.equal(response.status, 400);
    assert.equal((await fetch(`${app.url}/v1/lines`)).status, 405);
  } finally {
    app.stop();
  }
});

test('lines are saved to disk and served after a restart', async () => {
  const env = { ...allSources(), LINES_CACHE_FILE: join(cacheDir, 'restart.json') };
  const parks = [{ id: 'p3', lat: 45.03, lon: 4.8 }];
  const post = (url) => fetch(`${url}/v1/lines`, { method: 'POST', body: JSON.stringify({ parks }) });
  const first = await startApp(env);
  const answer = await (await post(first.url)).json();
  first.stop();
  const down = () => Promise.reject(new Error('down'));
  const second = await startApp(env, { fetchImpl: down, linesRetryDelaysMs: [] });
  try {
    assert.deepEqual(await (await post(second.url)).json(), answer);
  } finally {
    second.stop();
  }
});

test('lines retry every Overpass endpoint after a wait when all fail', async () => {
  let failures = 2;
  const flaky = (url, init) => (url.includes('/api/interpreter') && failures-- > 0 ? Promise.reject(new Error('busy')) : fetch(url, init));
  const app = await startApp(allSources(), { fetchImpl: flaky, linesRetryDelaysMs: [0, 0] });
  try {
    const response = await fetch(`${app.url}/v1/lines`, { method: 'POST', body: JSON.stringify({ parks: [{ id: 'p3', lat: 45.03, lon: 4.8 }] }) });
    assert.equal(response.status, 200);
    assert.deepEqual((await response.json()).parks.p3.map((line) => line.ref), ['T1', 'S6', '24', 'N8']);
    assert.equal(failures, -1);
  } finally {
    app.stop();
  }
});
