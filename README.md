[![CI](https://github.com/simepy/prlive/actions/workflows/ci.yml/badge.svg?branch=main)](https://github.com/simepy/prlive/actions/workflows/ci.yml)
[![Docker Hub](https://img.shields.io/docker/v/simepy/prlive-server?sort=semver&logo=docker&label=server%20image)](https://hub.docker.com/r/simepy/prlive-server)
# P+R Live

Live free spaces in Park & Ride (P+R) car parks, for Android and iOS.

P+R Live shows every P+R of a city with its free spaces, updated every minute from official open data. It is free, has no ads, no account and no tracking, and it is not affiliated with any transport operator.

<p align="center">
  <img src="docs/screenshots/list.png" alt="List of Nantes P+R with live free spaces" width="260">
  <img src="docs/screenshots/settings.png" alt="City list in Settings, with Nantes selected" width="260">
  <img src="docs/screenshots/widgets.png" alt="Home-screen widgets" width="260">
</p>

## Features

- **13 cities and 21 Swiss cantons**: Bordeaux, Grenoble, Nantes, Rennes, Strasbourg, Amsterdam, Hamburg, Helsinki, Leipzig and Luxembourg, plus Lyon, Madrid, Prague and the SBB P+Rail stations of Switzerland, by canton, with the [server](#server). The city is chosen on first launch and can be changed in Settings.
- **Search**: find a city or country in Settings, and a car park or town in the list.
- **Live free spaces**, refreshed every minute and on pull-to-refresh. Closed car parks and missing sensors are shown as such.
- **Favorites**: star a car park to pin it to the top. Favorites are kept per city.
- **Closest first**: with location access, car parks are sorted by distance. The location never leaves the device.
- **Directions** in Google Maps, Waze or the default maps app on Android, and Apple Maps, Google Maps or Waze on iOS.
- **Transit lines** near each car park, with the [server](#server): metro, tram, train and bus, in their official colors.
- **Widgets**: resizable Android widget, from 1×1 (first favorite) to a full list; iOS home-screen and lock-screen widgets. Both have a refresh button.
- **English and French.**

## Cities and data sources

Data belongs to its publishers and is used under their licences. Sources marked *server* need credentials and go through the [server](#server); all others are public and called directly by the app.

| City | Source | Licence |
|---|---|---|
| Bordeaux | Bordeaux Métropole open data, dataset `st_park_p` (P+R tariff only) | Licence Ouverte |
| Grenoble | Métromobilité API (`findType/json?types=parking`, `dyn/parking/json`) | ODbL |
| Lyon | data.grandlyon.com WFS: P+R `tcl_sytral.tclparcrelaisst`; live counts `tclparcrelaistr` (*server*) | Licence Ouverte; [Licence Mobilités](https://data.grandlyon.com/portail/fr/assets/licences/Licence_mobilit%C3%A9s_V_02_2021.pdf) for [live counts](https://www.data.gouv.fr/datasets/parcs-relais-du-reseau-transports-en-commun-lyonnais-disponibilites-temps-reel) |
| Nantes | Nantes Métropole open data, dataset `244400404_parcs-relais-nantes-metropole-disponibilites` | ODbL |
| Rennes | STAR open data, dataset `tco-parcsrelais-star-etat-tr` | ODbL |
| Strasbourg | Strasbourg open data, datasets `parkings` and `occupation-parkings-temps-reel` | Licence Ouverte |
| Amsterdam | `p-info.vorin-amsterdam.nl/v1/ParkingLocation.json` | CC BY 4.0, Gemeente Amsterdam |
| Hamburg | WFS `geodienste.hamburg.de/HH_WFS_P_und_R` | dl-de/by-2-0, Freie und Hansestadt Hamburg, BWVI |
| Helsinki | Fintraffic parking API (`parking.fintraffic.fi/api/v1`), HSL sites within 60 km | CC BY 4.0 |
| Leipzig | WFS `geodienste.leipzig.de/l5/Amt66/pr_anlage_belegung_lastrecord` | dl-de/by-2-0, Stadt Leipzig |
| Luxembourg | `feed.vdl.lu/circulation/parking/feed.json` | CC BY, Ville de Luxembourg |
| Madrid | EMT MobilityLabs car-park availability, P+R car parks only (*server*) | EMT terms, "Powered by EMT de Madrid" |
| Prague | Golemio parking API, P+R car parks from TSK (*server*) | Golemio terms (Operátor ICT) |
| Switzerland | opentransportdata.swiss `bike-and-car-parking` file, SBB P+Rail car parks with an occupancy estimate (*server*, which trims the 10 MB file); cantons from the swisstopo register of localities | opentransportdata.swiss terms; swisstopo open data |

Notes:

- These sources can change without notice. Some car parks have no live sensor and show their capacity only. Counts older than 24 hours are treated as missing.
- Without a server, there are no transit lines, and Lyon, Madrid, Prague and the Swiss cantons are hidden.
- Swiss figures are estimates: SBB publishes an occupancy ratio, updated every 30 minutes, and the app shows the matching number of free spaces as "≈ N".
- Swiss car parks are listed by canton, found from their postcode in the swisstopo register of localities. The 21 cantons with an SBB P+Rail estimate are listed.
- Transit lines come from [OpenStreetMap](https://www.openstreetmap.org/copyright) (© OpenStreetMap contributors, ODbL) through the server, for every city: the lines stopping within 650 m (metro, tram, train) or 300 m (bus) of each car park, without night and school lines, express variants or long-distance trains. They are downloaded at most once a week.

## Privacy

The app talks directly to the public sources above, and to the [server](#server) for the sources that need credentials and the transit lines. Location is only used on the device to sort car parks. The server receives no location or personal data and keeps no IP addresses. Nothing is collected or shared.

## Tech stack

| | |
|---|---|
| Shared code | Kotlin 2.4, Kotlin Multiplatform, Ktor 3, kotlinx.serialization, kotlinx.coroutines, kotlinx-datetime |
| UI | Compose Multiplatform 1.12 (Material 3), shared by Android and iOS |
| Android | AGP 9.5, minSdk 26 (Android 8.0), targetSdk 36, Jetpack Glance widget, WorkManager |
| iOS | SwiftUI host and WidgetKit extension, iOS 17+ |

## Project structure

```
shared/          Data layer, also built as Shared.framework for the iOS widget
  model/           City, ParkRelay, ParkSnapshot, TransitLine, ParkLines
  cities/          One provider per city, server client, parsing helpers, OpenStreetMap lines parsing
    lyon/          Grand Lyon open data client
  data/            ParkRelayRepository, transit lines loader, sorting, HTTP client
  geo/             Coordinates and distances
  storage/         Selected city, favorites and cached data (SharedPreferences / App Group NSUserDefaults)
  util/            Coroutine and time helpers
  widget/          Data source for the iOS widget (iOS only)
composeApp/      Compose Multiplatform UI (list, settings, city picker, theme), location and maps launchers;
                 built as ComposeApp.framework for the iOS app
androidApp/      Android application and Glance widget
iosApp/          Xcode project
  iosApp/          SwiftUI host app
  PRLiveWidget/    WidgetKit extension (target PRLiveWidgetExtension)
  Configuration/   Team, bundle and App Group IDs, Info.plist and entitlements
server/          Self-hosted server (Node.js, no dependencies)
  src/             HTTP routes, credentialed sources, cache, transit lines from Overpass, Swiss cantons
  test/            Server tests
  scripts/         Fake upstream sources, to run without credentials; Swiss postcode table builder
docs/            Screenshots, release steps
fastlane/        Android store listing in English and French, read by F-Droid
.github/         CI (server tests, shared tests and Android build, iOS build), releases and the server image
```

## Build and run

Requirements:

- JDK 17 or newer to run Gradle (the Gradle daemon downloads JDK 25 itself)
- Android SDK; a recent Android Studio supporting AGP 9.5 if you use the IDE (open the root folder)
- For iOS: macOS with a recent Xcode (tested with Xcode 27.2)

Android:

```bash
./gradlew :androidApp:installDebug
```

iOS: open `iosApp/iosApp.xcodeproj` in Xcode and run the `iosApp` scheme. A build phase calls Gradle to build the Kotlin frameworks.

To run on a device, set `TEAM_ID` in `iosApp/Configuration/Config.xcconfig`, and change `BUNDLE_ID` and `APP_GROUP_ID` to identifiers owned by your team. The App Group lets the widget read the selected city, favorites and cached data.

Tests:

```bash
./gradlew :shared:testAndroidHostTest
cd server && npm test
```

Releases are built and published by GitHub Actions for each version tag; see [docs/RELEASING.md](docs/RELEASING.md).

## Server

Lyon's live counts, Madrid and Prague need credentials that must not ship inside a public app. The [server](server/README.md) keeps them: it adds them to each request, caches every answer (a minute for live counts) so all users share one call, and returns the data unchanged. It also reduces Switzerland's 10 MB file to the 80 KB the app needs, with each car park's canton, and looks up the transit lines near each car park in OpenStreetMap, once a week per city. It is a single Node.js program with no dependencies, also published as a Docker image for each release. See [server/README.md](server/README.md) to get the free credentials and run your own.

The app uses the project's server, `https://prlive-server.nextmiracle.eu`, by default. Anyone can switch to another server in the app, under **Settings** › **Server**; it must use `https://`. To change the default when building, put its address in `local.properties`:

```properties
prlive.serverUrl=https://prlive.example.com
```

It can also be set with the `PRLIVE_SERVER_URL` environment variable, which takes precedence. An empty value builds without a server. Debug builds accept plain HTTP to a local server: `http://10.0.2.2:8080` from the Android emulator, `http://localhost:8080` from the iOS simulator.

## Contributing

Contributions are welcome, especially new cities. See [CONTRIBUTING.md](CONTRIBUTING.md) for how to add one. To ask for a city, open an issue or write to prlive@nextmiracle.eu.

## Support

P+R Live is free and has no ads. If it helps you, you can [support it on Ko-fi](https://ko-fi.com/simepy).

## Licence

The code is licensed under the [Apache License 2.0](LICENSE). See [NOTICE](NOTICE).

P+R Live is an unofficial app. It is not affiliated with any operator or city named here, and live data may be delayed or wrong.
