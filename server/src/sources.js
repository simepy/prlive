// Calls to the data sources. Each function returns the body to serve: the raw response, except for Switzerland.

import { cantonOf } from './cantons.js';

export class UpstreamError extends Error {}

const TIMEOUT_MS = 15_000;

async function fetchBody(fetchImpl, url, headers, timeoutMs = TIMEOUT_MS) {
  const response = await fetchImpl(url, { headers, signal: AbortSignal.timeout(timeoutMs) });
  if (!response.ok) throw new UpstreamError(`${url.host} answered ${response.status}`);
  return Buffer.from(await response.arrayBuffer());
}

/**
 * Keeps the SBB P+Rail car parks that have an occupancy estimate, with only the fields the app uses and their canton.
 * The source is a GeoJSON file of about 10 MB with every bike and car parking at Swiss stations.
 */
export function trimSbbParking(data) {
  const parks = [];
  for (const feature of data.features ?? []) {
    const p = feature.properties ?? {};
    if (p.parkingFacilityType !== 'PARK_AND_RAIL' || typeof p.currentEstimatedOccupancy !== 'number') continue;
    const geometries = feature.geometry?.type === 'GeometryCollection' ? feature.geometry.geometries : [feature.geometry];
    const point = geometries?.find((geometry) => geometry?.type === 'Point')?.coordinates;
    if (!point) continue;
    parks.push({
      id: feature.id,
      name: p.displayName,
      city: p.address?.city ?? null,
      canton: cantonOf(p.address?.postalCode, point[0], point[1]),
      lat: point[1],
      lon: point[0],
      capacity: p.capacities?.find((capacity) => capacity.categoryType === 'STANDARD')?.total ?? null,
      occupancy: p.currentEstimatedOccupancy,
      level: p.currentEstimatedOccupancyLevel ?? null,
    });
  }
  return { parks };
}

export function createSources(config, fetchImpl = fetch, now = () => Date.now()) {
  const { grandLyon, emt, golemio, sbb } = config;

  /** Lyon: TCL P+R real-time availability from data.grandlyon.com (HTTP basic auth). */
  const lyonParks = () => {
    const url = new URL('/geoserver/sytral/ows', grandLyon.url);
    url.search = new URLSearchParams({
      SERVICE: 'WFS',
      VERSION: '2.0.0',
      request: 'GetFeature',
      typename: 'sytral:tcl_sytral.tclparcrelaistr',
      outputFormat: 'application/json',
      SRSNAME: 'EPSG:4326',
    }).toString();
    const credentials = Buffer.from(`${grandLyon.username}:${grandLyon.password}`).toString('base64');
    return fetchBody(fetchImpl, url, { Authorization: `Basic ${credentials}`, Accept: 'application/json' });
  };

  /** Madrid: EMT access token, kept until a minute before it expires. */
  let token = null;
  const emtLogin = async () => {
    const headers = emt.clientId
      ? { 'X-ClientId': emt.clientId, passKey: emt.passKey }
      : { email: emt.email, password: emt.password };
    const body = JSON.parse((await fetchBody(fetchImpl, new URL('/v1/mobilitylabs/user/login/', emt.url), headers)).toString());
    const user = body.data?.[0];
    if (!user?.accessToken) throw new UpstreamError(`EMT login failed (code ${body.code})`);
    const lifetimeSeconds = Number(user.tokenSecExpiration) || 3600;
    token = { value: user.accessToken, expiresAt: now() + Math.max(lifetimeSeconds - 60, 60) * 1000 };
    return token.value;
  };

  /** Madrid: EMT car parks with real-time free spaces. Logs in again once when the token is rejected. */
  const madridParkings = async () => {
    for (let attempt = 0; attempt < 2; attempt++) {
      const accessToken = token && now() < token.expiresAt ? token.value : await emtLogin();
      const raw = await fetchBody(fetchImpl, new URL('/v2/citymad/places/parkings/availability/', emt.url), { accessToken });
      const body = JSON.parse(raw.toString());
      if (Array.isArray(body.data) && body.data.length > 0) return raw;
      token = null;
    }
    throw new UpstreamError('EMT returned no car parks');
  };

  const golemioHeaders = { 'X-Access-Token': golemio.apiKey, Accept: 'application/json' };

  /** Prague: P+R car parks run by TSK, from Golemio (source `tsk-offstreet`). */
  const pragueParkings = () =>
    fetchBody(fetchImpl, new URL('/v3/parking?parkingPolicy[]=park_and_ride&primarySource[]=tsk-offstreet', golemio.url), golemioHeaders);

  /** Prague: latest occupancy of the TSK car parks, from Golemio. */
  const pragueMeasurements = () =>
    fetchBody(fetchImpl, new URL('/v3/parking-measurements?primarySource[]=tsk-offstreet', golemio.url), golemioHeaders);

  /** Switzerland: SBB P+Rail occupancy estimates, trimmed from the opentransportdata.swiss file. */
  const switzerlandParkings = async () => {
    const raw = await fetchBody(fetchImpl, new URL(sbb.url), { Accept: 'application/json' }, 120_000);
    return Buffer.from(JSON.stringify(trimSbbParking(JSON.parse(raw.toString()))));
  };

  return { lyonParks, madridParkings, pragueParkings, pragueMeasurements, switzerlandParkings };
}
