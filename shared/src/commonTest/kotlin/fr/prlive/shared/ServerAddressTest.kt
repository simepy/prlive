package fr.prlive.shared

import fr.prlive.shared.data.ParkRelayRepository
import fr.prlive.shared.data.defaultServerUrl
import fr.prlive.shared.data.normalizeServerUrl
import fr.prlive.shared.data.prliveDefaults
import fr.prlive.shared.model.City
import fr.prlive.shared.storage.KeyValueStore
import fr.prlive.shared.storage.LocalStore
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respondError
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFails
import kotlin.test.assertNull

class ServerAddressTest {

    private class MemoryStore : KeyValueStore {
        val values = mutableMapOf<String, String>()
        override fun getString(key: String): String? = values[key]
        override fun putString(key: String, value: String?) {
            if (value == null) values.remove(key) else values[key] = value
        }
    }

    @Test
    fun acceptsHttpsAddressesWithoutTrailingSlash() {
        assertEquals("https://example.org", normalizeServerUrl(" https://example.org/ "))
        assertEquals("https://my-server.example.eu:8443/prlive", normalizeServerUrl("https://my-server.example.eu:8443/prlive/"))
    }

    @Test
    fun rejectsOtherAddresses() {
        listOf("", "example.org", "http://example.org", "https://", "https://exa mple.org", "https://example.org?x=1", "ftp://example.org")
            .forEach { assertNull(normalizeServerUrl(it), it) }
    }

    @Test
    fun customAddressReplacesTheDefaultUntilReset() {
        val local = LocalStore(MemoryStore())
        assertEquals(defaultServerUrl, local.serverUrl)
        local.setCustomServerUrl("https://mine.example.org")
        assertEquals("https://mine.example.org", local.serverUrl)
        assertEquals("https://mine.example.org", local.customServerUrl.value)
        local.setCustomServerUrl(null)
        assertEquals(defaultServerUrl, local.serverUrl)
        assertNull(local.customServerUrl.value)
    }

    @Test
    fun serverCitiesNeedAnAddress() {
        assertEquals(City.entries.filterNot { it.needsServer }, City.available(""))
        assertEquals(City.entries, City.available("https://mine.example.org"))
    }

    @Test
    fun repositoryUsesTheNewAddressAtTheNextRefresh() = runTest {
        val hosts = mutableListOf<String>()
        val client = HttpClient(MockEngine { request ->
            hosts += request.url.host
            respondError(HttpStatusCode.ServiceUnavailable)
        }) { prliveDefaults() }
        val local = LocalStore(MemoryStore())
        val repository = ParkRelayRepository(local, loadLines = false, client = client)

        local.setCustomServerUrl("https://first.example.org")
        assertFails { repository.refresh(City.Madrid) }
        local.setCustomServerUrl("https://second.example.org")
        assertFails { repository.refresh(City.Madrid) }

        assertEquals(listOf("first.example.org", "second.example.org"), hosts)
    }
}
