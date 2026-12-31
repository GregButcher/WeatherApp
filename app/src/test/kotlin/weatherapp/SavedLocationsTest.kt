package weatherapp

import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import mockwebserver3.MockResponse
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import weatherapp.core.Condition
import weatherapp.core.Coordinates
import weatherapp.core.LocationPageState
import weatherapp.core.Place
import weatherapp.core.PlaceSearchState
import weatherapp.core.WeatherCore

class SavedLocationsTest {
    @get:Rule
    val app = WeatherCoreRule()

    @Test
    fun `has no location page on first launch, so that search opens`() = runBlocking {
        val core = app.openApp()

        core.refresh()

        assertNull(core.selectedPage)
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
            LocationPageState.Showing("Springfield", 6, Condition.CLEAR, updatedAt = app.nowOnPhone, updatedToday = true),
            core.selectedPage,
        )
        app.server.takeRequest() // the search
        val url = app.server.takeRequest().url
        assertEquals("39.80172", url.queryParameter("latitude"))
        assertEquals("-89.64371", url.queryParameter("longitude"))
    }

    @Test
    fun `choosing a search result closes search`() = runBlocking {
        val core = app.openApp()
        app.respondWith(app.recorded("search-springfield"))
        core.search("Springfield")
        app.respondWith(app.recorded("budapest-current"))

        core.saveAndSelect(app.budapest)

        assertNull(core.placeSearchState.value)
    }

    @Test
    fun `reopens on the selected location`() = runBlocking {
        app.respondWith("", code = 500)
        app.openApp().saveAndSelect(app.budapest)

        assertEquals(LocationPageState.Loading("Budapest"), app.openApp().selectedPage)
    }

    @Test
    fun `saves a location even when its forecast is unavailable`() = runBlocking {
        app.server.close()
        val core = app.openApp()

        core.saveAndSelect(app.budapest)

        assertEquals(LocationPageState.Unavailable("Budapest"), core.selectedPage)
        assertEquals(LocationPageState.Loading("Budapest"), app.openApp().selectedPage)
    }

    @Test
    fun `a late forecast goes to its own page when another location has been selected meanwhile`() = runBlocking {
        app.respondBy { request ->
            if (request.url.queryParameter("latitude") == "47.4979") {
                app.late(app.recorded("budapest-current"))
            } else {
                MockResponse(code = 500)
            }
        }
        val core = app.openApp()

        val earlier = launch { core.saveAndSelect(app.budapest) }
        core.savedLocations.first { it.selected?.place == app.budapest }
        core.saveAndSelect(app.london)
        earlier.join()

        assertEquals(LocationPageState.Unavailable("London"), core.selectedPage)
        assertEquals(
            LocationPageState.Showing("Budapest", 6, Condition.CLEAR, updatedAt = app.nowOnPhone, updatedToday = true),
            core.savedLocations.value.locations.first().page,
        )
    }

    @Test
    fun `starts again from search when the saved locations can't be read`() {
        app.savedLocationsFile.writeText("{\"locations\":")

        assertNull(app.openApp().selectedPage)
    }

    @Test
    fun `says when a location can't be saved, and stays on search`() = runBlocking {
        app.makeSavingFail()
        val core = app.openApp()

        core.saveAndSelect(app.budapest)

        assertEquals(PlaceSearchState.SaveFailed, core.placeSearchState.value)
        assertNull(core.selectedPage)
    }

    @Test
    fun `selecting another saved location shows its page, and the app reopens on it`() = runBlocking {
        val core = appWithThreeLocations()

        core.select(app.budapest)

        assertEquals(app.budapest, core.savedLocations.value.selected?.place)
        assertEquals(listOf(app.budapest, app.london, app.tokyo), core.places)
        val reopened = app.openApp()
        assertEquals(LocationPageState.Loading("Budapest"), reopened.selectedPage)
        assertEquals(listOf(app.budapest, app.london, app.tokyo), reopened.places)
    }

    @Test
    fun `selecting a location fetches its forecast and leaves the other pages as they were`() = runBlocking {
        val core = appWithThreeLocations()
        app.respondBy { MockResponse(body = app.recorded("budapest-current")) }

        core.select(app.budapest)

        assertEquals(
            listOf(
                LocationPageState.Showing("Budapest", 6, Condition.CLEAR, updatedAt = app.nowOnPhone, updatedToday = true),
                LocationPageState.Unavailable("London"),
                LocationPageState.Unavailable("Tokyo"),
            ),
            core.savedLocations.value.locations.map { it.page },
        )
    }

    @Test
    fun `choosing a place that is already saved goes to it without a duplicate`() = runBlocking {
        val core = appWithThreeLocations()

        core.saveAndSelect(app.budapest)

        assertEquals(app.budapest, core.savedLocations.value.selected?.place)
        assertEquals(listOf(app.budapest, app.london, app.tokyo), core.places)
    }

    @Test
    fun `recognises a saved place by its coordinates when the search service has renamed it`() = runBlocking {
        val core = appWithThreeLocations()

        core.saveAndSelect(app.budapest.copy(name = "Budapest City", region = "Central Hungary"))

        assertEquals(app.budapest, core.savedLocations.value.selected?.place)
        assertEquals(listOf(app.budapest, app.london, app.tokyo), core.places)
    }

    @Test
    fun `saves places with the same name separately`() = runBlocking {
        val core = appWithThreeLocations()
        val londonOntario = Place("London", "Ontario", "Canada", Coordinates(42.98339, -81.23304))

        core.saveAndSelect(londonOntario)

        assertEquals(listOf(app.budapest, app.london, app.tokyo, londonOntario), core.places)
        assertEquals(londonOntario, core.savedLocations.value.selected?.place)
    }

    @Test
    fun `reordering keeps the selected location, and the new order survives a restart`() = runBlocking {
        val core = appWithThreeLocations()

        assertTrue(core.move(app.tokyo, toIndex = 0))

        assertEquals(listOf(app.tokyo, app.budapest, app.london), core.places)
        assertEquals(app.tokyo, core.savedLocations.value.selected?.place)

        assertTrue(core.move(app.budapest, toIndex = 2))

        assertEquals(listOf(app.tokyo, app.london, app.budapest), core.places)
        assertEquals(app.tokyo, core.savedLocations.value.selected?.place)
        val reopened = app.openApp()
        assertEquals(listOf(app.tokyo, app.london, app.budapest), reopened.places)
        assertEquals(app.tokyo, reopened.savedLocations.value.selected?.place)
    }

    @Test
    fun `moving a location past either end leaves it at that end`() = runBlocking {
        val core = appWithThreeLocations()

        core.move(app.budapest, toIndex = -1)
        assertEquals(listOf(app.budapest, app.london, app.tokyo), core.places)

        core.move(app.budapest, toIndex = 3)
        assertEquals(listOf(app.london, app.tokyo, app.budapest), core.places)
    }

    @Test
    fun `deleting another location keeps the selected one, and survives a restart`() = runBlocking {
        val core = appWithThreeLocations()

        assertTrue(core.delete(app.budapest))

        assertEquals(listOf(app.london, app.tokyo), core.places)
        assertEquals(app.tokyo, core.savedLocations.value.selected?.place)
        val reopened = app.openApp()
        assertEquals(listOf(app.london, app.tokyo), reopened.places)
        assertEquals(app.tokyo, reopened.savedLocations.value.selected?.place)
    }

    @Test
    fun `deleting the selected location selects the one that takes its place and fetches its forecast`() = runBlocking {
        val core = appWithThreeLocations()
        core.select(app.london)
        app.respondBy { MockResponse(body = app.recorded("budapest-current")) }

        core.delete(app.london)

        assertEquals(app.tokyo, core.savedLocations.value.selected?.place)
        assertEquals(
            LocationPageState.Showing("Tokyo", 6, Condition.CLEAR, updatedAt = app.nowOnPhone, updatedToday = true),
            core.selectedPage,
        )
    }

    @Test
    fun `deleting the selected location at the end of the list selects the one before it`() = runBlocking {
        val core = appWithThreeLocations()

        core.delete(app.tokyo)

        assertEquals(app.london, core.savedLocations.value.selected?.place)
        assertEquals(app.london, app.openApp().savedLocations.value.selected?.place)
    }

    @Test
    fun `deleting the last location opens search, also after a restart`() = runBlocking {
        app.respondWith("", code = 500)
        val core = app.openApp()
        core.saveAndSelect(app.budapest)
        assertNull(core.placeSearchState.value)

        core.delete(app.budapest)

        assertNull(core.selectedPage)
        assertEquals(PlaceSearchState.Idle, core.placeSearchState.value)
        val reopened = app.openApp()
        assertNull(reopened.selectedPage)
        assertEquals(PlaceSearchState.Idle, reopened.placeSearchState.value)
    }

    @Test
    fun `opens on the selected location rather than search when there are saved locations`() = runBlocking {
        appWithThreeLocations()

        assertNull(app.openApp().placeSearchState.value)
    }

    @Test
    fun `search opens empty to add a location, and can be closed again`() = runBlocking {
        val core = appWithThreeLocations()
        core.openSearch()
        assertEquals(PlaceSearchState.Idle, core.placeSearchState.value)
        core.search("Springfield")
        assertEquals(PlaceSearchState.Failed, core.placeSearchState.value)

        core.closeSearch()

        assertNull(core.placeSearchState.value)
        assertEquals(app.tokyo, core.savedLocations.value.selected?.place)
        core.openSearch()
        assertEquals(PlaceSearchState.Idle, core.placeSearchState.value)
    }

    @Test
    fun `a search that answers after search was closed doesn't reopen it`() = runBlocking {
        val core = appWithThreeLocations()
        app.respondBy { app.late(app.recorded("search-springfield")) }
        core.openSearch()
        val search = launch { core.search("Springfield") }
        core.placeSearchState.first { it == PlaceSearchState.Searching }

        core.closeSearch()
        search.join()

        assertNull(core.placeSearchState.value)
    }

    @Test
    fun `changes nothing when a new order or a deletion can't be stored`() = runBlocking {
        val core = appWithThreeLocations()
        app.makeSavingFail()

        assertFalse(core.move(app.tokyo, toIndex = 0))
        assertFalse(core.delete(app.tokyo))

        assertEquals(listOf(app.budapest, app.london, app.tokyo), core.places)
        assertEquals(app.tokyo, core.savedLocations.value.selected?.place)
    }

    @Test
    fun `shows the location swiped to even when the selection can't be stored`() = runBlocking {
        val core = appWithThreeLocations()
        app.makeSavingFail()

        core.select(app.budapest)

        assertEquals(app.budapest, core.savedLocations.value.selected?.place)
    }

    @Test
    fun `fetches the forecast of the location left selected when the user selects one being deleted`() = runBlocking {
        val core = appWithThreeLocations()
        app.respondBy { MockResponse(body = app.recorded("budapest-current")) }

        // Both run up to where they wait for the phone's storage, so the selection lands mid-deletion.
        val deletion = launch(start = CoroutineStart.UNDISPATCHED) { core.delete(app.london) }
        val selection = launch(start = CoroutineStart.UNDISPATCHED) { core.select(app.london) }
        assertEquals(app.london, core.savedLocations.value.selected?.place)
        joinAll(deletion, selection)

        assertEquals(
            LocationPageState.Showing("Tokyo", 6, Condition.CLEAR, updatedAt = app.nowOnPhone, updatedToday = true),
            core.selectedPage,
        )
        assertEquals(app.tokyo, app.openApp().savedLocations.value.selected?.place)
    }

    /** Budapest, London and Tokyo in that order, with Tokyo selected and no forecasts. */
    private suspend fun appWithThreeLocations(): WeatherCore {
        app.respondBy { MockResponse(code = 500) }
        return app.openApp().apply {
            saveAndSelect(app.budapest)
            saveAndSelect(app.london)
            saveAndSelect(app.tokyo)
        }
    }

    private val WeatherCore.places get() = savedLocations.value.locations.map { it.place }
}
