// Builds src/swiss-postcodes.csv from swisstopo's official register of localities with postcodes.
// Download and unzip https://data.geo.admin.ch/ch.swisstopo-vd.ortschaftenverzeichnis_plz/ortschaftenverzeichnis_plz/ortschaftenverzeichnis_plz_4326.csv.zip,
// then run: node scripts/swiss-postcodes.js AMTOVZ_CSV_WGS84.csv

import { readFileSync, writeFileSync } from 'node:fs';

const lines = readFileSync(process.argv[2], 'utf8').replace(/^﻿/, '').trim().split(/\r?\n/);
const header = lines[0].split(';');
const column = (name) => {
  const index = header.indexOf(name);
  if (index < 0) throw new Error(`Column ${name} not found`);
  return index;
};
const [postcodeColumn, cantonColumn, shareColumn, lonColumn, latColumn] = ['PLZ4', 'Kantonskürzel', 'Adressenanteil', 'E', 'N'].map(column);

// Each row is the part of a locality in one municipality, with its share of the locality's addresses.
const localities = lines.slice(1).map((line) => {
  const fields = line.split(';');
  return {
    postcode: fields[postcodeColumn],
    canton: fields[cantonColumn],
    share: Number.parseFloat(fields[shareColumn]),
    lon: Number(fields[lonColumn]),
    lat: Number(fields[latColumn]),
  };
});

// One row per postcode in a single canton, at the mean of its localities; every locality part when it spans cantons.
// Parts with under 5% of a locality's addresses are left out, so they don't win the nearest-locality match.
const rows = new Set();
for (const [postcode, all] of Map.groupBy(localities, (locality) => locality.postcode)) {
  const main = all.filter((locality) => locality.share >= 5);
  const group = main.length > 0 ? main : all;
  const cantons = new Set(group.map((locality) => locality.canton));
  const points = cantons.size === 1
    ? [{ canton: group[0].canton, lon: mean(group.map((l) => l.lon)), lat: mean(group.map((l) => l.lat)) }]
    : group;
  for (const point of points) rows.add(`${postcode},${point.canton},${point.lon.toFixed(4)},${point.lat.toFixed(4)}`);
}

const output = new URL('../src/swiss-postcodes.csv', import.meta.url);
writeFileSync(output, `postcode,canton,lon,lat\n${[...rows].sort().join('\n')}\n`);
console.log(`${rows.size} rows written to ${output.pathname}`);

function mean(values) {
  return values.reduce((sum, value) => sum + value, 0) / values.length;
}
