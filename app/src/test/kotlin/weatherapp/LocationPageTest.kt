package weatherapp

import java.time.Duration
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import weatherapp.core.Condition
import weatherapp.core.LocationPageState
import weatherapp.core.WeatherCore

class LocationPageTest {
    @get:Rule
    val app = WeatherCoreRule()

    private lateinit var core: WeatherCore

    @Before
    fun setUp() {
        app.respondWith("", code = 500)
        runBlocking { app.openApp().saveAndSelect(app.budapest) }
        app.server.takeRequest()
        core = app.openApp()
    }

    @Test
    fun `shows the current temperature and condition with the time they were fetched`() {
        app.respondWith(app.recorded("budapest-current"))

        assertEquals(
            LocationPageState.Showing("Budapest", 6, Condition.CLEAR, updatedAt = app.nowOnPhone, updatedToday = true),
            pageAfterRefresh(),
        )
    }

    @Test
    fun `translates every weather code Open-Meteo documents`() {
        val documented = mapOf(
            0 to Condition.CLEAR,
            1 to Condition.CLEAR, // mainly clear
            2 to Condition.PARTLY_CLOUDY,
            3 to Condition.CLOUDY,
            45 to Condition.FOG,
            48 to Condition.FOG, // depositing rime fog
            51 to Condition.DRIZZLE,
            53 to Condition.DRIZZLE,
            55 to Condition.DRIZZLE,
            56 to Condition.FREEZING_RAIN, // freezing drizzle
            57 to Condition.FREEZING_RAIN, // freezing drizzle
            61 to Condition.RAIN,
            63 to Condition.RAIN,
            65 to Condition.RAIN,
            66 to Condition.FREEZING_RAIN,
            67 to Condition.FREEZING_RAIN,
            71 to Condition.SNOW,
            73 to Condition.SNOW,
            75 to Condition.SNOW,
            77 to Condition.SNOW, // snow grains
            80 to Condition.RAIN, // rain showers
            81 to Condition.RAIN,
            82 to Condition.RAIN,
            85 to Condition.SNOW, // snow showers
            86 to Condition.SNOW,
            95 to Condition.THUNDERSTORM,
            96 to Condition.THUNDERSTORM, // with hail
            99 to Condition.THUNDERSTORM,
        )

        assertEquals(documented, documented.mapValues { (code, _) -> conditionShownFor(code) })
    }

    @Test
    fun `shows an unrecognised weather code as unknown, with the rest of the forecast`() {
        app.respondWith(app.recorded("budapest-current").replace(RECORDED_CODE, "\"weather_code\":42"))

        val page = pageAfterRefresh() as LocationPageState.Showing

        assertEquals(Condition.UNKNOWN, page.condition)
        assertEquals(6, page.temperatureCelsius)
    }

    @Test
    fun `shows values given as null as missing`() {
        app.respondWith(
            app.recorded("budapest-current")
                .replace(RECORDED_TEMPERATURE, "\"temperature_2m\":null")
                .replace(RECORDED_CODE, "\"weather_code\":null"),
        )

        assertEquals(nothingKnown, pageAfterRefresh())
    }

    @Test
    fun `shows values left out of the response as missing`() {
        app.respondWith("{\"timezone\":\"Europe/Budapest\",\"current\":{}}")

        assertEquals(nothingKnown, pageAfterRefresh())
    }

    @Test
    fun `shows a real zero as zero`() {
        app.respondWith(app.recorded("budapest-current").replace(RECORDED_TEMPERATURE, "\"temperature_2m\":-0.4"))

        assertEquals(0, (pageAfterRefresh() as LocationPageState.Showing).temperatureCelsius)
    }

    @Test
    fun `asks for the forecast at the place's coordinates`() {
        app.respondWith(app.recorded("budapest-current"))

        pageAfterRefresh()

        val url = app.server.takeRequest().url
        assertEquals("/v1/forecast", url.encodedPath)
        assertEquals("47.4979", url.queryParameter("latitude"))
        assertEquals("19.0402", url.queryParameter("longitude"))
    }

    @Test
    fun `asks for ten days of the values it shows, with unambiguous times`() {
        app.respondWith(app.recorded("budapest-current"))

        pageAfterRefresh()

        val url = app.server.takeRequest().url
        assertEquals(
            "temperature_2m,weather_code,wind_speed_10m,relative_humidity_2m",
            url.queryParameter("current"),
        )
        assertEquals("temperature_2m,weather_code,precipitation_probability", url.queryParameter("hourly"))
        assertEquals(
            "weather_code,temperature_2m_max,temperature_2m_min,uv_index_max,sunrise,sunset",
            url.queryParameter("daily"),
        )
        assertEquals("10", url.queryParameter("forecast_days"))
        assertEquals("auto", url.queryParameter("timezone"))
        assertEquals("unixtime", url.queryParameter("timeformat"))
    }

    @Test
    fun `is loading until the first forecast arrives`() {
        assertEquals(LocationPageState.Loading("Budapest"), core.selectedPage)
    }

    @Test
    fun `says the forecast is unavailable when the server reports an error`() {
        app.respondWith("{\"error\":true,\"reason\":\"Daily API request limit exceeded\"}", code = 429)

        assertEquals(unavailable, pageAfterRefresh())
    }

    @Test
    fun `says the forecast is unavailable when the response is malformed`() {
        val malformed = listOf(
            "<html>Sign in to this Wi-Fi network</html>",
            app.recorded("budapest-current").take(150),
            "{}",
            "{\"timezone\":\"Europe/Budapest\"}",
            "{\"timezone\":\"Nowhere/Land\",\"current\":{}}",
        )

        malformed.forEach { body ->
            app.respondWith(body)
            assertEquals(body, unavailable, pageAfterRefresh())
        }
    }

    @Test
    fun `says the forecast is unavailable when the server can't be reached`() {
        app.server.close()

        assertEquals(unavailable, pageAfterRefresh())
    }

    @Test
    fun `keeps showing the last forecast when a later refresh fails`() {
        app.respondWith(app.recorded("budapest-current"))
        val before = pageAfterRefresh()
        app.now += Duration.ofHours(1)
        app.respondWith("", code = 500)

        assertEquals(before, pageAfterRefresh())
        assertEquals(3, app.server.requestCount) // the one in setUp, then these two
    }

    @Test
    fun `shows the forecast once a refresh succeeds after a failure`() {
        app.respondWith("", code = 500)
        pageAfterRefresh()
        app.respondWith(app.recorded("budapest-current"))

        assertEquals(6, (pageAfterRefresh() as LocationPageState.Showing).temperatureCelsius)
    }

    private fun conditionShownFor(code: Int): Condition? {
        app.now += Duration.ofHours(1) // The forecast shown before must be old enough to be replaced.
        app.respondWith(app.recorded("budapest-current").replace(RECORDED_CODE, "\"weather_code\":$code"))
        return (pageAfterRefresh() as LocationPageState.Showing).condition
    }

    private fun pageAfterRefresh(): LocationPageState? = runBlocking {
        core.refresh()
        core.selectedPage
    }

    private val nothingKnown =
        LocationPageState.Showing("Budapest", temperatureCelsius = null, condition = null, updatedAt = app.nowOnPhone, updatedToday = true)
    private val unavailable = LocationPageState.Unavailable("Budapest")

    private companion object {
        const val RECORDED_TEMPERATURE = "\"temperature_2m\":6.3"
        const val RECORDED_CODE = "\"weather_code\":0"
    }
}
