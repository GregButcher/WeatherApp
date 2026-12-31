package weatherapp

import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import mockwebserver3.MockResponse
import mockwebserver3.SocketEffect
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import weatherapp.core.Coordinates
import weatherapp.core.Place
import weatherapp.core.PlaceSearchState

class PlaceSearchTest {
    @get:Rule
    val app = WeatherCoreRule()

    private val core by lazy { app.openApp() }

    @Test
    fun `shows matching places with their region and country`() {
        app.respondWith(app.recorded("search-springfield"))

        val places = (stateAfterSearching("Springfield") as PlaceSearchState.Results).places

        assertEquals(
            listOf(
                Place("Springfield", "Missouri", "United States", Coordinates(37.21533, -93.29824)),
                Place("Springfield", "Illinois", "United States", Coordinates(39.80172, -89.64371)),
            ),
            places.take(2),
        )
    }

    @Test
    fun `leaves out a region or country the place doesn't have`() {
        app.respondWith("{\"results\":[{\"name\":\"Atlantis\",\"latitude\":1.5,\"longitude\":2.5}]}")

        assertEquals(
            PlaceSearchState.Results(listOf(Place("Atlantis", null, null, Coordinates(1.5, 2.5)))),
            stateAfterSearching("Atlantis"),
        )
    }

    @Test
    fun `searches for the name as typed, without surrounding spaces`() {
        app.respondWith(app.recorded("search-no-matches"))

        stateAfterSearching(" São Paulo & co ")

        val url = app.server.takeRequest().url
        assertEquals("/v1/search", url.encodedPath)
        assertEquals("São Paulo & co", url.queryParameter("name"))
    }

    @Test
    fun `says when no place matches`() {
        app.respondWith(app.recorded("search-no-matches"))

        assertEquals(PlaceSearchState.NoMatches("Qqzzxx"), stateAfterSearching("Qqzzxx"))
    }

    @Test
    fun `says the search failed when offline`() {
        app.server.close()

        assertEquals(PlaceSearchState.Failed, stateAfterSearching("Springfield"))
    }

    @Test
    fun `says the search failed when the server reports an error`() {
        app.respondWith("{\"error\":true,\"reason\":\"Daily API request limit exceeded\"}", code = 429)

        assertEquals(PlaceSearchState.Failed, stateAfterSearching("Springfield"))
    }

    @Test
    fun `says the search failed when the response is malformed`() {
        val malformed = listOf(
            "<html>Sign in to this Wi-Fi network</html>",
            app.recorded("search-springfield").take(150),
            "{\"results\":[{\"name\":\"Nowhere\"}]}",
        )

        malformed.forEach { body ->
            app.respondWith(body)
            assertEquals(body, PlaceSearchState.Failed, stateAfterSearching("Springfield"))
        }
    }

    @Test
    fun `shows results once a search succeeds after a failure`() {
        app.respondWith("", code = 500)
        stateAfterSearching("Springfield")
        app.respondWith(app.recorded("search-springfield"))

        assertEquals(20, (stateAfterSearching("Springfield") as PlaceSearchState.Results).places.size)
    }

    @Test
    fun `ignores a search for nothing`() {
        assertEquals(PlaceSearchState.Idle, stateAfterSearching("  "))
        assertEquals(0, app.server.requestCount)
    }

    @Test
    fun `is searching until the answer arrives`() = runBlocking {
        app.server.enqueue(MockResponse.Builder().onRequestStart(SocketEffect.Stall).build())
        val search = launch { core.search("Springfield") }

        withTimeout(5_000) { core.placeSearchState.first { it == PlaceSearchState.Searching } }

        search.cancelAndJoin()
    }

    @Test
    fun `shows only the latest search when an earlier one answers late`() = runBlocking {
        app.respondBy { request ->
            if (request.url.queryParameter("name") == "Springfield") {
                app.late(app.recorded("search-springfield"))
            } else {
                MockResponse(body = app.recorded("search-no-matches"))
            }
        }

        val earlier = launch { core.search("Springfield") }
        core.placeSearchState.first { it == PlaceSearchState.Searching }
        core.search("Qqzzxx")
        earlier.join()

        assertEquals(PlaceSearchState.NoMatches("Qqzzxx"), core.placeSearchState.value)
    }

    @Test
    fun `shows only the latest search when it repeats an earlier one`() = runBlocking {
        val requests = AtomicInteger()
        app.respondBy {
            when (requests.incrementAndGet()) {
                1 -> app.late("", code = 500)
                2 -> MockResponse(body = app.recorded("search-no-matches"))
                else -> app.late(app.recorded("search-springfield"), delayMillis = 1_500)
            }
        }

        val earlier = launch { core.search("Springfield") }
        core.placeSearchState.first { it == PlaceSearchState.Searching }
        while (requests.get() == 0) delay(5)
        core.search("Qqzzxx")
        val latest = launch { core.search("Springfield") }
        latest.join()
        earlier.join()

        assertTrue(core.placeSearchState.value is PlaceSearchState.Results)
    }

    private fun stateAfterSearching(name: String): PlaceSearchState? = runBlocking {
        core.search(name)
        core.placeSearchState.value
    }
}
