package fr.prlive.shared.storage

import fr.prlive.shared.ServerConfig
import fr.prlive.shared.geo.GeoPoint
import fr.prlive.shared.model.City
import fr.prlive.shared.model.ParkLines
import fr.prlive.shared.model.ParkSnapshot
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.json.Json

/** Selected city, favorites, server address, snapshots and last known location, shared by the app and its widgets. */
class LocalStore(private val store: KeyValueStore) {

    private val json = Json { ignoreUnknownKeys = true }

    private val _city = MutableStateFlow(readCity())

    /** The selected city; null until the user picks one. */
    val city: StateFlow<City?> = _city.asStateFlow()

    private val _favorites = MutableStateFlow(readFavorites(_city.value))

    /** Favorite car park ids of the selected city. */
    val favorites: StateFlow<Set<String>> = _favorites.asStateFlow()

    private val _customServerUrl = MutableStateFlow(store.getString(KEY_SERVER_URL))

    /** Server address chosen by the user; null for the build's default. */
    val customServerUrl: StateFlow<String?> = _customServerUrl.asStateFlow()

    /** Server address in use, read from storage each time so widgets follow the app; empty when there is none. */
    val serverUrl: String get() = store.getString(KEY_SERVER_URL) ?: ServerConfig.URL

    private val _changes = MutableStateFlow(0)

    /** Incremented whenever this instance writes the city, favorites, a snapshot or the location. */
    val changes: StateFlow<Int> = _changes.asStateFlow()

    fun selectCity(city: City) {
        store.putString(KEY_CITY, city.id)
        _city.value = city
        _favorites.value = readFavorites(city)
        _changes.value++
    }

    /** Re-reads the city and favorites written by another component (e.g. the app while a widget is alive). */
    fun reloadCity(): City? = readCity().also {
        _city.value = it
        _favorites.value = readFavorites(it)
    }

    fun toggleFavorite(id: String) {
        val city = _city.value ?: return
        val updated = _favorites.value.let { if (id in it) it - id else it + id }
        store.putString(favoritesKey(city), updated.joinToString(SEPARATOR))
        _favorites.value = updated
        _changes.value++
    }

    /** Saves [url] as the server address; null goes back to the build's default. */
    fun setCustomServerUrl(url: String?) {
        store.putString(KEY_SERVER_URL, url)
        _customServerUrl.value = url
        reloadCity()
        _changes.value++
    }

    /** Re-reads favorites of the selected city written by another component. */
    fun reloadFavorites(): Set<String> = readFavorites(_city.value).also { _favorites.value = it }

    fun snapshot(city: City): ParkSnapshot? =
        store.getString(snapshotKey(city))?.let { runCatching { json.decodeFromString<ParkSnapshot>(it) }.getOrNull() }

    fun saveSnapshot(city: City, snapshot: ParkSnapshot?) {
        store.putString(snapshotKey(city), snapshot?.let { json.encodeToString(it) })
        _changes.value++
    }

    var lastLocation: GeoPoint?
        get() = store.getString(KEY_LOCATION)?.let { runCatching { json.decodeFromString<GeoPoint>(it) }.getOrNull() }
        set(value) {
            store.putString(KEY_LOCATION, value?.let { json.encodeToString(it) })
            _changes.value++
        }

    fun parkLines(city: City): ParkLines? =
        store.getString(linesKey(city))?.let { runCatching { json.decodeFromString<ParkLines>(it) }.getOrNull() }

    fun saveParkLines(city: City, lines: ParkLines) {
        store.putString(linesKey(city), json.encodeToString(lines))
    }

    var locationPromptDismissed: Boolean
        get() = store.getString(KEY_LOCATION_PROMPT) == "1"
        set(value) = store.putString(KEY_LOCATION_PROMPT, if (value) "1" else null)

    private fun readCity(): City? = City.fromId(store.getString(KEY_CITY))?.takeIf { it.isAvailable(serverUrl) }

    private fun readFavorites(city: City?): Set<String> {
        if (city == null) return emptySet()
        return store.getString(favoritesKey(city))?.split(SEPARATOR)?.filter { it.isNotBlank() }?.toSet().orEmpty()
    }

    /** Lyon uses the unsuffixed keys. */
    private fun favoritesKey(city: City) = if (city == City.Lyon) KEY_FAVORITES else "${KEY_FAVORITES}_${city.id}"

    private fun snapshotKey(city: City) = if (city == City.Lyon) KEY_SNAPSHOT else "${KEY_SNAPSHOT}_${city.id}"

    private fun linesKey(city: City) = if (city == City.Lyon) KEY_LINES else "${KEY_LINES}_${city.id}"

    private companion object {
        const val KEY_CITY = "city"
        const val KEY_LINES = "park_lines"
        const val KEY_LOCATION_PROMPT = "location_prompt_dismissed"
        const val KEY_FAVORITES = "favorites"
        const val KEY_SNAPSHOT = "snapshot"
        const val KEY_LOCATION = "last_location"
        const val KEY_SERVER_URL = "server_url"
        const val SEPARATOR = ","
    }
}
