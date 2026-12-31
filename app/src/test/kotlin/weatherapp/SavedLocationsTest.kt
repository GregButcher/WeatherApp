package weatherapp

import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import mockwebserver3.MockResponse
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import weatherapp.core.Condition
import weatherapp.core.Coordinates
import weatherapp.core.LocationPageState
import weatherapp.core.Place
import weatherapp.core.PlaceSearchState

class SavedLocationsTest {
    @get:Rule
    val app = WeatherCoreRule()

    @Test
    fun `has no location page on first launch, so that search opens`() = runBlocking {
        val core = app.openApp()

        core.refresh()

        assertNull(core.locationPage.value)
        assertEquals(0, app.server.requestCount)
    }

    @Test
    fun `choosing a search result shows its weather`() = runBlocking {
        val core = app.openApp()
        app.respondWith(app.recorded("search-springfield"))
        core.search("Springfield")
        val illinois = (core.placeSearchState.value as PlaceSearchState.Results).places[1]
        app.respondWith(app.recorded("budapest-current"))

        core.saveAndSelect(illinois)

        assertEquals(
            LocationPageState.Showing("Springfield", 6, Condition.CLEAR, updatedAt = app.now),
            core.locationPage.value,
        )
        app.server.takeRequest() // the search
        val url = app.server.takeRequest().url
        assertEquals("39.80172", url.queryParameter("latitude"))
        assertEquals("-89.64371", url.queryParameter("longitude"))
    }

    @Test
    fun `choosing a search result clears the search`() = runBlocking {
        val core = app.openApp()
        app.respondWith(app.recorded("search-springfield"))
        core.search("Springfield")
        app.respondWith(app.recorded("budapest-current"))

        core.saveAndSelect(app.budapest)

        assertEquals(PlaceSearchState.Idle, core.placeSearchState.value)
    }

    @Test
    fun `reopens on the selected location`() = runBlocking {
        app.respondWith(app.recorded("budapest-current"))
        app.openApp().saveAndSelect(app.budapest)

        assertEquals(LocationPageState.Loading("Budapest"), app.openApp().locationPage.value)
    }

    @Test
    fun `saves a location even when its forecast is unavailable`() = runBlocking {
        app.server.close()
        val core = app.openApp()

        core.saveAndSelect(app.budapest)

        assertEquals(LocationPageState.Unavailable("Budapest"), core.locationPage.value)
        assertEquals(LocationPageState.Loading("Budapest"), app.openApp().locationPage.value)
    }

    @Test
    fun `ignores a late forecast for a location that is no longer selected`() = runBlocking {
        val london = Place("London", "England", "United Kingdom", Coordinates(51.50853, -0.12574))
        app.respondBy { request ->
            if (request.url.queryParameter("latitude") == "47.4979") {
                app.late(app.recorded("budapest-current"))
            } else {
                MockResponse(code = 500)
            }
        }
        val core = app.openApp()

        val earlier = launch { core.saveAndSelect(app.budapest) }
        core.locationPage.first { it == LocationPageState.Loading("Budapest") }
        core.saveAndSelect(london)
        earlier.join()

        assertEquals(LocationPageState.Unavailable("London"), core.locationPage.value)
    }

    @Test
    fun `starts again from search when the saved locations can't be read`() {
        app.savedLocationsFile.writeText("{\"locations\":")

        assertNull(app.openApp().locationPage.value)
    }

    @Test
    fun `says when a location can't be saved, and stays on search`() = runBlocking {
        File(app.savedLocationsFile, "in the way").mkdirs() // A folder where the file belongs.
        val core = app.openApp()

        core.saveAndSelect(app.budapest)

        assertEquals(PlaceSearchState.SaveFailed, core.placeSearchState.value)
        assertNull(core.locationPage.value)
    }
}
