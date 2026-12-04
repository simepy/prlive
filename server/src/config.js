// Reads the server configuration from environment variables.

/** @param {NodeJS.ProcessEnv} env */
export function loadConfig(env = process.env) {
  const value = (name) => env[name]?.trim() || undefined;
  return {
    port: Number(value('PORT') ?? 8080),
    grandLyon: {
      url: value('GRANDLYON_URL') ?? 'https://data.grandlyon.com',
      username: value('GRANDLYON_USERNAME'),
      password: value('GRANDLYON_PASSWORD'),
    },
    emt: {
      url: value('EMT_URL') ?? 'https://openapi.emtmadrid.es',
      clientId: value('EMT_CLIENT_ID'),
      passKey: value('EMT_PASS_KEY'),
      email: value('EMT_EMAIL'),
      password: value('EMT_PASSWORD'),
    },
    golemio: {
      url: value('GOLEMIO_URL') ?? 'https://api.golemio.cz',
      apiKey: value('GOLEMIO_API_KEY'),
    },
    sbb: {
      url: value('SBB_PARKING_URL') ?? 'https://data.opentransportdata.swiss/en/dataset/bike-and-car-parking/permalink',
    },
    overpassUrls: (value('OVERPASS_URLS') ??
      'https://overpass-api.de/api/interpreter,https://maps.mail.ru/osm/tools/overpass/api/interpreter,https://overpass.kumi.systems/api/interpreter,https://overpass.private.coffee/api/interpreter')
      .split(',').map((url) => url.trim()).filter(Boolean),
    linesCacheFile: value('LINES_CACHE_FILE') ?? 'data/lines-cache.json',
  };
}

/** Which data sources can be served: those with credentials, plus Switzerland and the transit lines, which need none. */
export function configuredSources(config) {
  const { grandLyon, emt, golemio } = config;
  return {
    lyon: Boolean(grandLyon.username && grandLyon.password),
    madrid: Boolean((emt.clientId && emt.passKey) || (emt.email && emt.password)),
    prague: Boolean(golemio.apiKey),
    switzerland: true,
    lines: config.overpassUrls.length > 0,
  };
}
