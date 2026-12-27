# P+R Live server

A small proxy for the data sources that need credentials or are too large for a phone. It adds your credentials to each request, caches every answer so all app users share one call to the data provider, and returns the data unchanged, except for Switzerland (see below). The app does the rest of the parsing.

It has no dependencies: it needs Node.js 22.9 or newer, or Docker.

| City | Source | Route |
|---|---|---|
| Lyon | data.grandlyon.com, TCL P+R real-time availability (`tcl_sytral.tclparcrelaistr`) | `/v1/lyon/parks` |
| Madrid | EMT MobilityLabs, car-park availability | `/v1/madrid/parkings` |
| Prague | Golemio, P+R car parks and occupancy (TSK, source `tsk-offstreet`) | `/v1/prague/parkings`, `/v1/prague/measurements` |
| Switzerland | opentransportdata.swiss `bike-and-car-parking` file (no credentials) | `/v1/switzerland/parkings` |
| All cities | OpenStreetMap transit lines through the Overpass API (no credentials) | `POST /v1/lines` |

Switzerland's file (about 10 MB, updated every 30 minutes) lists every bike and car parking at Swiss stations. The server downloads it every 30 minutes and keeps the SBB P+Rail car parks that have an occupancy estimate, as `{"parks": [{"id", "name", "city", "canton", "lat", "lon", "capacity", "occupancy", "level"}]}` (about 80 KB).

`canton` is the two-letter code of the car park's canton, found from its postcode in `src/swiss-postcodes.csv`; when a postcode spans cantons, or is unknown, the nearest locality decides. The table comes from the official register of localities with postcodes by swisstopo (Source: Federal Office of Topography swisstopo). To update it, download and unzip [`ortschaftenverzeichnis_plz_4326.csv.zip`](https://data.geo.admin.ch/ch.swisstopo-vd.ortschaftenverzeichnis_plz/ortschaftenverzeichnis_plz/ortschaftenverzeichnis_plz_4326.csv.zip), then run `node scripts/swiss-postcodes.js AMTOVZ_CSV_WGS84.csv`.

`POST /v1/lines` takes `{"parks": [{"id", "lat", "lon"}]}` (up to 600 car parks) and answers `{"parks": {"<id>": [{"route", "ref", "colour", "service", "by_night"}]}}`: the OpenStreetMap routes stopping within 650 m (metro, tram, train) or 300 m (bus) of each car park. The app filters and colors them. Overpass is queried in batches of 10 car parks, trying each URL of `OVERPASS_URLS` in turn, then again after 30 s, 1, 2, 4, 8 and 16 minutes when all fail (the public servers are often full). Answers are saved in `LINES_CACHE_FILE` (default `data/lines-cache.json`, a volume with Docker Compose), kept for a week and, if Overpass fails, served for up to two months. A first request for a city can take a minute or more; the app asks again later.

`/v1/status` lists which sources are available and `/health` answers `{"status":"ok"}`. A source without credentials answers 503. When a data provider fails, the last answer is served for up to 15 minutes, then the route answers 502.

## Credentials

All are free. They are personal: keep them in `.env` or your host's secret settings, never in the app or in git.

- **Lyon (Grand Lyon)**
  1. Create a GrandLyon Connect account at <https://moncompte.grandlyon.com/login>.
  2. Log out, then set a separate data-platform password at <https://data.grandlyon.com/portail/fr/mot-de-passe-oublie>.
  3. Use that username and data-platform password as `GRANDLYON_USERNAME` and `GRANDLYON_PASSWORD`.

  The real-time data is published under the [Licence Mobilités](https://data.grandlyon.com/portail/fr/assets/licences/Licence_mobilit%C3%A9s_V_02_2021.pdf). `/v1/lyon/parks` links to it in its `Link` header, as the licence requires when passing the data on.
- **Madrid (EMT MobilityLabs)**
  1. Register at <https://mobilitylabs.emtmadrid.es> and confirm your email. Your account email and password (`EMT_EMAIL`, `EMT_PASSWORD`) are enough: 25,000 calls a day, far more than the server needs.
  2. For a higher quota, register the app there to get its `X-ClientId` and `passKey` (`EMT_CLIENT_ID`, `EMT_PASS_KEY`). EMT asks for the app's store link and reviews the request first.

  The app shows "Powered by EMT de Madrid", as the terms require.
- **Prague (Golemio)**
  1. Sign up at <https://api.golemio.cz/api-keys/auth/sign-up> and confirm your email.
  2. Generate a key in the dashboard: `GOLEMIO_API_KEY`.

## Run

With Docker, using the image published on Docker Hub for each release as [`simepy/prlive-server`](https://hub.docker.com/r/simepy/prlive-server) (x86-64 and ARM64). The image holds no credentials: they go in a `.env` file next to `compose.yaml`. In an empty folder:

```bash
curl -O https://raw.githubusercontent.com/simepy/prlive/main/server/compose.yaml
curl -o .env https://raw.githubusercontent.com/simepy/prlive/main/server/.env.example    # then fill it in
docker compose up -d
```

To update to the latest release:

```bash
docker compose pull && docker compose up -d
```

To run your own changes instead, build the image under the same name in `server/`, then run `docker compose up -d`:

```bash
docker build -t simepy/prlive-server:latest .
```

With Node.js (22.9 or newer), which reads `.env`:

```bash
cp .env.example .env    # then fill it in
npm start
```

In `.env`, put values containing `#`, `$` or spaces in single quotes.

The server listens on `PORT` (8080 by default). Put it behind HTTPS (for example a reverse proxy such as Caddy, a Cloudflare Tunnel, or a platform that provides HTTPS), then build the app with its address; see [Server](../README.md#server) in the main README.

### HTTPS with a Cloudflare Tunnel

A Cloudflare Tunnel gives the server an HTTPS address without opening any port or needing a public IP, for example on a machine at home. It needs a domain managed by Cloudflare, and runs `cloudflared` on the same machine as the server, whether it runs with Docker or Node.js.

1. In the Cloudflare dashboard, go to **Networking** > **Tunnels** and create a tunnel. Choose the machine's system and run the commands shown: they install `cloudflared` and start it as a service with the tunnel's token (on Linux, `sudo cloudflared service install <token>`).
2. On the tunnel's **Routes** tab, add a **Published application** route: a hostname such as `prlive.example.com`, with the service URL `http://localhost:8080`.
3. Check `https://prlive.example.com/health`, then build the app with that address.

Cloudflare cuts requests that get no answer within about two minutes. A first transit-line lookup that takes longer fails in the app, which asks again ten minutes later and gets the lines the server has saved meanwhile.

## Test

```bash
npm test
```

To try the app without credentials, run the fake data providers and point the server at them:

```bash
node scripts/fake-upstream.js &
GRANDLYON_URL=http://localhost:8090 GRANDLYON_USERNAME=demo GRANDLYON_PASSWORD=demo \
EMT_URL=http://localhost:8090 EMT_CLIENT_ID=demo EMT_PASS_KEY=demo \
GOLEMIO_URL=http://localhost:8090 GOLEMIO_API_KEY=demo \
SBB_PARKING_URL=http://localhost:8090/sbb/bike-and-car-parking.json node src/server.js
```
