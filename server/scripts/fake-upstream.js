// Fake Grand Lyon, EMT Madrid, Golemio and SBB data with samples, for tests and for trying the app without keys.
// Run: node scripts/fake-upstream.js, then start the server with GRANDLYON_URL, EMT_URL and GOLEMIO_URL
// set to http://localhost:8090, SBB_PARKING_URL to http://localhost:8090/sbb/bike-and-car-parking.json,
// OVERPASS_URLS to http://localhost:8090/api/interpreter, and any non-empty credentials.

import { createServer } from 'node:http';
import { pathToFileURL } from 'node:url';

const json = (response, status, body) => {
  response.writeHead(status, { 'Content-Type': 'application/json' });
  response.end(JSON.stringify(body));
};

const localMadridTime = () =>
  new Date().toLocaleString('sv-SE', { timeZone: 'Europe/Madrid' }).replace(' ', 'T') + '.000000';

/** Starts the fake APIs; `calls` counts requests per path. */
export function createFakeUpstream({ emtTokenLifetimeSeconds = 86_400 } = {}) {
  const calls = {};
  let emtLogins = 0;
  const server = createServer((request, response) => {
    const url = new URL(request.url, 'http://localhost');
    calls[url.pathname] = (calls[url.pathname] ?? 0) + 1;
    const now = new Date().toISOString();

    if (url.pathname === '/geoserver/sytral/ows') {
      if (!request.headers.authorization?.startsWith('Basic ')) return json(response, 401, { detail: 'no credentials' });
      return json(response, 200, {
        type: 'FeatureCollection',
        features: [
          { type: 'Feature', geometry: { type: 'MultiPoint', coordinates: [[4.8055883, 45.78166099]] },
            properties: { id: 'VAI1', nom: 'Vaise 1', capacite: 497, nb_tot_place_dispo: 123, last_update: now } },
          { type: 'Feature', geometry: { type: 'MultiPoint', coordinates: [[4.80448, 45.78123]] },
            properties: { id: 'VAI2', nom: 'Vaise 2', capacite: 748, nb_tot_place_dispo: 0, last_update: now } },
        ],
      });
    }
    if (url.pathname === '/v1/mobilitylabs/user/login/') {
      const ok = (request.headers['x-clientid'] && request.headers.passkey) || (request.headers.email && request.headers.password);
      if (!ok) return json(response, 200, { code: '99', data: [] });
      emtLogins += 1;
      return json(response, 200, { code: '00', data: [{ accessToken: `token-${emtLogins}`, tokenSecExpiration: emtTokenLifetimeSeconds }] });
    }
    if (url.pathname === '/v2/citymad/places/parkings/availability/') {
      if (request.headers.accesstoken !== `token-${emtLogins}`) return json(response, 200, { code: '80', data: [] });
      const lastUpd = localMadridTime();
      return json(response, 200, {
        code: '00',
        data: [
          { id: 76, name: 'Pitis', address: 'Avda. Ventisquero de la Condesa', freeParking: 212, parkingSpaces: 461, lastUpd,
            geometry: { type: 'Point', coordinates: [-3.72649, 40.49512] } },
          { id: 80, name: 'Wanda Metropolitano', address: 'Avda. de Luis Aragonés', freeParking: 2480, parkingSpaces: 3027, lastUpd,
            geometry: { type: 'Point', coordinates: [-3.59962, 40.43617] } },
          { id: 9, name: 'Paseo de Recoletos', freeParking: 50, parkingSpaces: 281, lastUpd,
            geometry: { type: 'Point', coordinates: [-3.692164, 40.420692] } },
        ],
      });
    }
    if (url.pathname.startsWith('/v3/')) {
      if (!request.headers['x-access-token']) return json(response, 401, { error_message: 'Unauthorized' });
      if (url.pathname === '/v3/parking') {
        return json(response, 200, {
          type: 'FeatureCollection',
          features: [
            { type: 'Feature', geometry: { type: 'Point', coordinates: [14.2902, 50.0533] },
              properties: { id: 'tsk-zlicin-1', name: 'P+R Zličín 1', capacity: 81, parking_policy: 'park_and_ride',
                centroid: { type: 'Point', coordinates: [14.2902, 50.0533] }, address: { address_locality: 'Praha' } } },
            { type: 'Feature', geometry: { type: 'Point', coordinates: [14.5085, 50.0279] },
              properties: { id: 'tsk-opatov', name: 'P+R Opatov', capacity: 220, parking_policy: 'park_and_ride',
                centroid: { type: 'Point', coordinates: [14.5085, 50.0279] }, address: { address_locality: 'Praha' } } },
          ],
        });
      }
      if (url.pathname === '/v3/parking-measurements') {
        return json(response, 200, [
          { parking_id: 'tsk-zlicin-1', primary_source: 'tsk-offstreet', free_spot_number: 12, total_spot_number: 81, last_updated: now },
          { parking_id: 'tsk-opatov', primary_source: 'tsk-offstreet', free_spot_number: 95, total_spot_number: 220, last_updated: now },
        ]);
      }
    }
    if (url.pathname === '/api/interpreter' && request.method === 'POST') {
      let body = '';
      request.on('data', (chunk) => { body += chunk; });
      request.on('end', () => {
        const query = new URLSearchParams(body).get('data') ?? '';
        const indexes = [...query.matchAll(/make park index="(\d+)"/g)].map((match) => match[1]);
        json(response, 200, {
          elements: indexes.flatMap((index) => [
            { type: 'park', id: Number(index) + 1, tags: { index } },
            { type: 'relation', id: 1, tags: { type: 'route', route: 'tram', ref: 'T1', colour: '#004F9F' } },
            { type: 'relation', id: 2, tags: { type: 'route', route: 'tram', ref: 'T1', colour: '#004F9F' } },
            { type: 'relation', id: 3, tags: { type: 'route', route: 'train', ref: 'S6', colour: '#7751A1', service: 'commuter' } },
            { type: 'relation', id: 4, tags: { type: 'route', route: 'bus', ref: '24', colour: 'red' } },
            { type: 'relation', id: 5, tags: { type: 'route', route: 'bus', ref: 'N8', by_night: 'only' } },
          ]),
        });
      });
      return;
    }
    if (url.pathname === '/sbb/bike-and-car-parking.json') {
      const point = (lon, lat) => ({ type: 'GeometryCollection', geometries: [{ type: 'Point', coordinates: [lon, lat] }] });
      const capacities = (total) => [{ categoryType: 'STANDARD', total }, { categoryType: 'DISABLED_PARKING_SPACE', total: 1 }];
      return json(response, 200, {
        type: 'FeatureCollection',
        features: [
          { type: 'Feature', id: 'sbb-seebach', geometry: point(8.5447, 47.4187),
            properties: { displayName: 'Zürich Seebach', parkingFacilityType: 'PARK_AND_RAIL', capacities: capacities(14),
              currentEstimatedOccupancy: 0.5556, currentEstimatedOccupancyLevel: 'MEDIUM', address: { city: 'Zürich Seebach', postalCode: '8052' } } },
          { type: 'Feature', id: 'sbb-bern-wankdorf', geometry: point(7.4643, 46.9677),
            properties: { displayName: 'Bern Wankdorf', parkingFacilityType: 'PARK_AND_RAIL', capacities: capacities(120),
              currentEstimatedOccupancy: 0.2, currentEstimatedOccupancyLevel: 'LOW', address: { city: 'Bern Wankdorf', postalCode: '3014 ' } } },
          { type: 'Feature', id: 'sbb-no-estimate', geometry: point(8.0, 47.0),
            properties: { displayName: 'Without estimate', parkingFacilityType: 'PARK_AND_RAIL', capacities: capacities(30),
              currentEstimatedOccupancy: null } },
          { type: 'Feature', id: 'sbb-bikes', geometry: point(8.1, 47.1),
            properties: { displayName: 'Bike parking', parkingFacilityType: 'BIKE_PARKING', currentEstimatedOccupancy: 0.3 } },
        ],
      });
    }
    json(response, 404, { error: 'not found' });
  });
  return { server, calls, get emtLogins() { return emtLogins; } };
}

if (process.argv[1] && import.meta.url === pathToFileURL(process.argv[1]).href) {
  const port = Number(process.env.PORT ?? 8090);
  createFakeUpstream().server.listen(port, () => console.log(`Fake upstream APIs on port ${port}`));
}
