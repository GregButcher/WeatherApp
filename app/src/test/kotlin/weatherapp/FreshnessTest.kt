package weatherapp

import java.time.Duration
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import weatherapp.core.LocationPageState

class FreshnessTest {
    @get:Rule
    val app = WeatherCoreRule()

    @Test
    fun `shows the last forecast at once when the app is reopened`() {
        val before = app.openAt(app.tokyo, app.recorded("tokyo-ten-days"))

        assertEquals(before, app.openApp().selectedPage)
    }

    @Test
    fun `refreshes a forecast that is more than 15 minutes old, and not before`() = runBlocking {
        app.openAt(app.budapest, app.recorded("budapest-current"))
        val fetchedAt = app.now
        app.respondWith(warmer)
        val reopened = app.openApp()

        app.now = fetchedAt + Duration.ofMinutes(15)
        reopened.refresh()

        assertEquals(6, reopened.showing.temperatureCelsius)
        assertEquals(1, app.server.requestCount)

        app.now = fetchedAt + Duration.ofMinutes(15) + Duration.ofSeconds(1)
        reopened.refresh()

        assertEquals(20, reopened.showing.temperatureCelsius)
        assertEquals(2, app.server.requestCount)
    }

    @Test
    fun `refreshes a forecast from the future, as the phone's clock must have been wrong`() = runBlocking {
        app.openAt(app.budapest, app.recorded("budapest-current"))
        app.now -= Duration.ofDays(1)
        app.respondWith(warmer)

        app.core.refresh()

        assertEquals(20, app.page.temperatureCelsius)
    }

    @Test
    fun `selecting a location refreshes it only when its forecast is old`() = runBlocking {
        app.openAt(app.budapest, app.recorded("budapest-current"))
        app.respondWith(app.recorded("tokyo-hourly"))
        app.core.saveAndSelect(app.tokyo)

        app.core.select(app.budapest)
        assertEquals(2, app.server.requestCount)

        app.now += Duration.ofMinutes(16)
        app.respondWith(warmer)
        app.core.select(app.tokyo)
        assertEquals(3, app.server.requestCount)
    }

    @Test
    fun `shows the last forecast while a slow refresh runs, then the new one`() = runBlocking {
        val before = app.openAt(app.budapest, app.recorded("budapest-current"))
        app.now += Duration.ofHours(1)
        app.server.enqueue(app.late(warmer))

        val refresh = launch(start = CoroutineStart.UNDISPATCHED) { app.core.refresh() }

        assertEquals(before, app.page)
        refresh.join()
        assertEquals(20, app.page.temperatureCelsius)
        assertEquals(app.nowOnPhone, app.page.updatedAt)
    }

    @Test
    fun `says it is loading while a slow retry runs, then shows the forecast`() = runBlocking {
        app.respondWith("", code = 500)
        val core = app.openApp()
        core.saveAndSelect(app.budapest)
        assertEquals(LocationPageState.Unavailable("Budapest"), core.selectedPage)
        app.server.enqueue(app.late(warmer))

        val retry = launch(start = CoroutineStart.UNDISPATCHED) { core.refresh() }

        assertEquals(LocationPageState.Loading("Budapest"), core.selectedPage)
        retry.join()
        assertEquals(20, core.showing.temperatureCelsius)
    }

    @Test
    fun `keeps the last forecast when a slow refresh fails in the end`() = runBlocking {
        val before = app.openAt(app.budapest, app.recorded("budapest-current"))
        app.now += Duration.ofHours(1)
        app.server.enqueue(app.late("", code = 500))

        app.core.refresh()

        assertEquals(before, app.page)
        assertEquals(before, app.openApp().selectedPage)
    }

    @Test
    fun `says the forecast is unavailable only once a slow request has failed`() = runBlocking {
        app.server.enqueue(app.late("", code = 500))
        val core = app.openApp()

        val saving = launch { core.saveAndSelect(app.budapest) }
        core.savedLocations.first { it.selected != null }

        assertEquals(LocationPageState.Loading("Budapest"), core.selectedPage)
        saving.join()
        assertEquals(LocationPageState.Unavailable("Budapest"), core.selectedPage)
    }

    @Test
    fun `reopening the app while a forecast is on its way doesn't fetch it twice`() = runBlocking {
        app.server.enqueue(app.late(warmer))
        val core = app.openApp()
        val saving = launch { core.saveAndSelect(app.budapest) }
        core.savedLocations.first { it.selected != null }

        core.refresh()
        saving.join()

        assertEquals(20, core.showing.temperatureCelsius)
        assertEquals(1, app.server.requestCount)
    }

    @Test
    fun `keeps the last forecast through failed and malformed responses, also after a restart`() = runBlocking {
        val before = app.openAt(app.budapest, app.recorded("budapest-current"))
        app.now += Duration.ofHours(1)

        listOf("" to 500, "<html>Sign in</html>" to 200, warmer.take(150) to 200, "{}" to 200).forEach { (body, code) ->
            app.respondWith(body, code)
            app.core.refresh()

            assertEquals(body, before, app.page)
            assertEquals(body, before, app.openApp().selectedPage)
        }
        assertEquals(5, app.server.requestCount)
    }

    @Test
    fun `keeps showing a forecast of any age, with the time it was updated`() = runBlocking {
        app.openAt(app.budapest, app.recorded("budapest-current"))
        val updatedAt = app.nowOnPhone
        app.now += Duration.ofDays(400)
        app.reopen()

        app.refreshInVain()

        assertEquals(6, app.page.temperatureCelsius)
        assertEquals(updatedAt, app.page.updatedAt)
        assertFalse(app.page.updatedToday)
    }

    @Test
    fun `gives the update time as the phone shows it, wherever the location is`() {
        app.now = Instant.parse("2026-12-31T12:13:00Z")
        app.phoneTimeZone = ZoneId.of("America/New_York")

        val page = app.openAt(app.tokyo, app.recorded("tokyo-ten-days"))

        assertEquals(LocalDateTime.parse("2026-12-31T07:13:00"), page.updatedAt)
        assertTrue(page.updatedToday)
    }

    @Test
    fun `was updated today until midnight on the phone`() {
        app.phoneTimeZone = ZoneId.of("America/New_York")
        app.now = Instant.parse("2027-01-01T04:50:00Z") // 23:50 on 31 December in New York
        app.openAt(app.tokyo, app.recorded("tokyo-ten-days"))

        app.now = Instant.parse("2027-01-01T04:59:59Z")
        app.reopen()
        assertTrue(app.page.updatedToday)

        app.now = Instant.parse("2027-01-01T05:00:00Z")
        app.reopen()
        assertFalse(app.page.updatedToday)
    }

    @Test
    fun `fetches a new forecast when the stored one can't be read`() = runBlocking {
        app.openAt(app.budapest, app.recorded("budapest-current"))
        val file = app.forecastsFolder.listFiles()!!.single()
        val stored = file.readText()

        listOf(stored.take(40), stored.replace("Europe/Budapest", "Nowhere/Land")).forEach { damaged ->
            file.writeText(damaged)
            val core = app.openApp()
            assertEquals(LocationPageState.Loading("Budapest"), core.selectedPage)

            app.respondWith(warmer)
            core.refresh()
            assertEquals(20, core.showing.temperatureCelsius)
        }
    }

    @Test
    fun `shows a forecast even when it can't be stored`() = runBlocking {
        app.makeStoringForecastsFail()
        val core = app.openApp()
        app.respondWith(app.recorded("budapest-current"))

        core.saveAndSelect(app.budapest)

        assertEquals(6, core.showing.temperatureCelsius)
    }

    @Test
    fun `stores nothing for a deleted location, even when its forecast arrives late`() = runBlocking {
        app.openAt(app.budapest, app.recorded("budapest-current"))
        app.now += Duration.ofHours(1)
        app.server.enqueue(app.late(warmer))
        val refresh = launch(start = CoroutineStart.UNDISPATCHED) { app.core.refresh() }

        assertTrue(app.core.delete(app.budapest))
        refresh.join()

        val reopened = app.openApp()
        app.respondWith("", code = 500)
        reopened.saveAndSelect(app.budapest)
        assertEquals(LocationPageState.Unavailable("Budapest"), reopened.selectedPage)
    }

    /** As recorded for Budapest, but 20 degrees. */
    private val warmer get() =
        app.recorded("budapest-current").replace("\"temperature_2m\":6.3", "\"temperature_2m\":20.0")
}
