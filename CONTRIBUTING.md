# Contributing

Bug reports, fixes and new cities are welcome. Please open an issue before large changes.

## Build and test

See [Build and run](README.md#build-and-run) in the README. Before opening a pull request:

```bash
./gradlew :shared:testAndroidHostTest :androidApp:assembleDebug
```

If you changed shared or iOS code, also build the `iosApp` scheme in Xcode. If you changed the server, run `npm test` in `server/`.

## Adding a city

A city can be added when it publishes **live** free spaces for its P+R car parks under a licence that allows reuse. Sources that need a key or an account go through the [server](server/README.md) instead of being called by the app.

1. **Model**: add an entry to `City` in `shared/src/commonMain/kotlin/fr/prlive/shared/model/City.kt` with a stable `id` (used in storage keys), its `Country`, and the data source and licence to credit. Add the country to `Country` if it is new (France first, then alphabetical order).
2. **Provider**: create `shared/src/commonMain/kotlin/fr/prlive/shared/cities/<City>.kt` with
   - a `suspend fun <city>(client: HttpClient): List<ParkRelay>` that downloads the data, and
   - a pure parsing function (for example `<city>Parks(root: JsonObject, nowMs: Long)`) that can be unit-tested.

   Use the helpers in `Parsing.kt` (`string`, `int`, `cleanName`, `isFresh`, …) and `Opendatasoft.kt`. Keep only P+R sites, use ids that stay the same between calls, set `available` to null when the count is missing or older than `STALE_AFTER_MS`, and set `isClosed` when the source says so.

   When the car parks and their live counts come from separate calls, load the counts with `resultNonCancellation` and build the list with `withLiveData` (see `Strasbourg.kt`). If only the counts fail, the app keeps the last counts and says the connection is lost, or shows the car parks without counts when it has none yet.
3. **Registry**: return the provider from `CityProviders.forCity` in `cities/CityProviders.kt`: `City.<City> -> ParkProvider { <city>(client) }`, or `<city>(requireServer())` for a source behind the server.
4. **Names**: add `city_<id>` (and `country_<name>` if new) to `composeApp/src/commonMain/composeResources/values/strings.xml` and `values-fr/strings.xml`, and map them in `composeApp/.../settings/CityNames.kt`.
5. **Tests**: add a test with a trimmed sample of the real response to `FranceProvidersTest` or `EuropeProvidersTest` in `shared/src/commonTest` (`ServerCitiesTest` for a source behind the server).
6. **Docs**: in the README, add the city to the Features list and count, and its endpoint and licence to the city table.

For a source that needs credentials, also:

- add its credentials to `server/src/config.js` (with its flag in `configuredSources`) and `server/.env.example`, a loader to `server/src/sources.js`, its route to `ROUTES` and its provider to `PROVIDERS` in `server/src/server.js`, sample data to `server/scripts/fake-upstream.js`, a test to `server/test`, and the route to the table in `server/README.md`;
- set `needsServer = true` on the `City` entry, so it is hidden in builds without a server, and fetch the route with `ServerApi` in the provider;
- in the README, add the city to the cities hidden without a server, in the Notes, and to the Server section.

The compiler points out every `when` that still needs the new city. Transit lines near the car parks come from OpenStreetMap through the server, with nothing to add per city.

### Swiss cantons

Switzerland is listed by canton: the server adds each car park's canton, and the app keeps the car parks of the selected one. Only the cantons with SBB P+Rail estimates are listed; Basel-Stadt, Obwalden, Nidwalden and the two Appenzells have none today. To add one, add a `City` entry with its `canton` code, its name to both string files, and it to the Swiss cases of `CityProviders.forCity` and to `CityNames.kt`, then update the canton count in the README.

## Code style

- Kotlin [coding conventions](https://kotlinlang.org/docs/coding-conventions.html), 4-space indentation, trailing commas.
- Short comments that say what the code does.
- User-facing text goes in string resources, in English and French.
