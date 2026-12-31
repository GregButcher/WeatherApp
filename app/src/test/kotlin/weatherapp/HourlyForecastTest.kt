package weatherapp

import java.time.Instant
import java.time.LocalTime
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import weatherapp.core.ComingHour
import weatherapp.core.Condition
import weatherapp.core.LocationPageState
import weatherapp.core.Place
import weatherapp.core.WeatherCore

class HourlyForecastTest {
    @get:Rule
    val app = WeatherCoreRule()

    @Test
    fun `shows the coming hours in location time, each with the chance for the hour it starts`() {
        app.now = Instant.parse("2026-12-31T11:53:00Z") // 20:53 in Tokyo

        val hours = openAt(app.tokyo, app.recorded("tokyo-hourly")).comingHours

        // The chance recorded for 21:00, 96%, covers 20:00 to 21:00.
        assertEquals(
            listOf(
                ComingHour(LocalTime.of(20, 0), 5, Condition.DRIZZLE, 96),
                ComingHour(LocalTime.of(21, 0), 5, Condition.DRIZZLE, 94),
                ComingHour(LocalTime.of(22, 0), 4, Condition.DRIZZLE, 88),
                ComingHour(LocalTime.of(23, 0), 4, Condition.DRIZZLE, 80),
                ComingHour(LocalTime.of(0, 0), 4, Condition.DRIZZLE, 70),
                ComingHour(LocalTime.of(1, 0), 4, Condition.CLEAR, 57),
            ),
            hours.take(6),
        )
        assertEquals(24, hours.size)
    }

    @Test
    fun `shows the repeated hour twice when the clocks go back`() {
        app.now = Instant.parse("2026-10-24T23:30:00Z") // 01:30 in Budapest, still on summer time

        val hours = openAt(app.budapest, app.recorded("budapest-clocks-go-back")).comingHours

        assertEquals(
            listOf(
                ComingHour(LocalTime.of(1, 0), 10, Condition.DRIZZLE, 37),
                ComingHour(LocalTime.of(2, 0), 10, Condition.DRIZZLE, 22),
                ComingHour(LocalTime.of(2, 0), 10, Condition.CLOUDY, 9),
                ComingHour(LocalTime.of(3, 0), 10, Condition.CLOUDY, 0),
                ComingHour(LocalTime.of(4, 0), 10, Condition.CLEAR, 0),
            ),
            hours.take(5),
        )
    }

    @Test
    fun `tells rain from snow, and shows missing values as missing`() {
        app.now = Instant.parse("2026-12-28T20:37:00Z") // 21:37 in Budapest

        // The hours starting at 21:00, 22:00, 23:00 and 00:00 in Budapest.
        val hours = openAt(
            app.budapest,
            """
            {"timezone":"Europe/Budapest","current":{},"hourly":{
                "time":[1798488000,1798491600,1798495200,1798498800],
                "temperature_2m":[1.2,-0.4,null,-2.6],
                "weather_code":[61,71,null,42],
                "precipitation_probability":[90,80,null,0]
            }}
            """,
        ).comingHours

        assertEquals(
            listOf(
                ComingHour(LocalTime.of(21, 0), 1, Condition.RAIN, 80),
                ComingHour(LocalTime.of(22, 0), 0, Condition.SNOW, null),
                ComingHour(LocalTime.of(23, 0), null, null, 0),
                ComingHour(LocalTime.of(0, 0), -3, Condition.UNKNOWN, null), // the forecast ends here
            ),
            hours,
        )
    }

    @Test
    fun `shows the rest of the forecast when hourly values are left out`() {
        val page = openAt(app.budapest, app.recorded("budapest-current"))

        assertEquals(6, page.temperatureCelsius)
        assertEquals(emptyList<ComingHour>(), page.comingHours)
    }

    @Test
    fun `moves on with the present time when a later refresh fails`() {
        app.now = Instant.parse("2026-12-31T11:53:00Z")
        openAt(app.tokyo, app.recorded("tokyo-hourly"))

        app.now = Instant.parse("2026-12-31T14:00:00Z") // exactly 23:00 in Tokyo
        app.respondWith("", code = 500)
        runBlocking { core.refresh() }

        assertEquals(ComingHour(LocalTime.of(23, 0), 4, Condition.DRIZZLE, 80), page.comingHours.first())
        assertEquals(24, page.comingHours.size)
        assertEquals(Instant.parse("2026-12-31T11:53:00Z"), page.updatedAt)
    }

    @Test
    fun `moves on with the present time while the app is open`() = runBlocking {
        app.now = Instant.parse("2026-12-31T11:53:00Z")
        openAt(app.tokyo, app.recorded("tokyo-hourly"))

        app.now = Instant.parse("2026-12-31T12:59:59.900Z")
        val following = launch { core.followTime() }
        core.savedLocations.first { firstHourShown() == LocalTime.of(21, 0) }
        app.now = Instant.parse("2026-12-31T13:00:00Z")
        core.savedLocations.first { firstHourShown() == LocalTime.of(22, 0) }

        following.cancel()
    }

    @Test
    fun `shows no coming hours once the forecast has run out`() {
        app.now = Instant.parse("2027-01-09T14:59:00Z") // the last minute it covers

        assertEquals(1, openAt(app.tokyo, app.recorded("tokyo-hourly")).comingHours.size)

        app.now = Instant.parse("2027-01-09T15:00:00Z")
        app.respondWith("", code = 500)
        runBlocking { core.refresh() }
        assertEquals(emptyList<ComingHour>(), page.comingHours)
    }

    private fun firstHourShown() = page.comingHours.first().time

    /** Opens the app for the first time and saves [place], with [response] as its forecast. */
    private fun openAt(place: Place, response: String): LocationPageState.Showing {
        core = app.openApp()
        app.respondWith(response)
        runBlocking { core.saveAndSelect(place) }
        return page
    }

    private lateinit var core: WeatherCore

    private val page get() = core.selectedPage as LocationPageState.Showing
}
