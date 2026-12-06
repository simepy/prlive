// Swiss canton of an address, from swisstopo's register of localities (swiss-postcodes.csv, built by scripts/swiss-postcodes.js).

import { readFileSync } from 'node:fs';

const localities = readFileSync(new URL('./swiss-postcodes.csv', import.meta.url), 'utf8')
  .trim().split('\n').slice(1)
  .map((line) => {
    const [postcode, canton, lon, lat] = line.split(',');
    return { postcode, canton, lon: Number(lon), lat: Number(lat) };
  });

const byPostcode = Map.groupBy(localities, (locality) => locality.postcode);

/**
 * Two-letter code of the canton of [postcode]. When the postcode spans cantons or is unknown,
 * the canton of the nearest locality to the point, among those with that postcode if any.
 */
export function cantonOf(postcode, lon, lat) {
  const candidates = byPostcode.get(String(postcode ?? '').trim()) ?? localities;
  if (candidates.every((locality) => locality.canton === candidates[0].canton)) return candidates[0].canton;
  const scale = Math.cos((lat * Math.PI) / 180);
  let nearest = candidates[0];
  let best = Infinity;
  for (const locality of candidates) {
    const distance = ((locality.lon - lon) * scale) ** 2 + (locality.lat - lat) ** 2;
    if (distance < best) [nearest, best] = [locality, distance];
  }
  return nearest.canton;
}
