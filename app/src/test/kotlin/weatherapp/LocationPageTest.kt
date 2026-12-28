package weatherapp

import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import kotlinx.coroutines.runBlocking
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import weatherapp.core.Condition
import weatherapp.core.Coordinates
import weatherapp.core.LocationPageState
import weatherapp.core.Place
import weatherapp.core.WeatherCore
import weatherapp.openmeteo.OpenMeteoForecastSource

/**
 * Tests at the app's one seam: the real weather core against a fake web server returning recorded
 * Open-Meteo responses, at a time the test sets, checking display-ready state.
 */
class LocationPageTest {
    private val server = MockWebServer()
    private val now = Instant.parse("2026-12-28T20:37:00Z")
    private val budapest = Place("Budapest", Coordinates(47.4979, 19.0402))

    private lateinit var core: WeatherCore

    @Before
    fun setUp() {
        server.start()
        val source = OpenMeteoForecastSource(Clock.fixed(now, ZoneOffset.UTC), server.url("/"))
        core = WeatherCore(source, budapest)
    }

    @After
    fun tearDown() = server.close()

    @Test
    fun `shows the current temperature and condition with the time they were fetched`() {
        respondWith(recorded("budapest-current"))

        assertEquals(
            LocationPageState.Showing("Budapest", 6, Condition.CLEAR, updatedAt = now),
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
        respondWith(recorded("budapest-current").replace(RECORDED_CODE, "\"weather_code\":42"))

        val page = pageAfterRefresh() as LocationPageState.Showing

        assertEquals(Condition.UNKNOWN, page.condition)
        assertEquals(6, page.temperatureCelsius)
    }

    @Test
    fun `shows values given as null as missing`() {
        respondWith(
            recorded("budapest-current")
                .replace(RECORDED_TEMPERATURE, "\"temperature_2m\":null")
                .replace(RECORDED_CODE, "\"weather_code\":null"),
        )

        assertEquals(nothingKnown, pageAfterRefresh())
    }

    @Test
    fun `shows values left out of the response as missing`() {
        respondWith("{\"timezone\":\"Europe/Budapest\",\"current\":{}}")

        assertEquals(nothingKnown, pageAfterRefresh())
    }

    @Test
    fun `shows a real zero as zero`() {
        respondWith(recorded("budapest-current").replace(RECORDED_TEMPERATURE, "\"temperature_2m\":-0.4"))

        assertEquals(0, (pageAfterRefresh() as LocationPageState.Showing).temperatureCelsius)
    }

    @Test
    fun `asks for the forecast at the place's coordinates`() {
        respondWith(recorded("budapest-current"))

        pageAfterRefresh()

        val url = server.takeRequest().url
        assertEquals("/v1/forecast", url.encodedPath)
        assertEquals("47.4979", url.queryParameter("latitude"))
        assertEquals("19.0402", url.queryParameter("longitude"))
    }

    @Test
    fun `is loading until the first forecast arrives`() {
        assertEquals(LocationPageState.Loading("Budapest"), core.locationPage.value)
    }

    @Test
    fun `says the forecast is unavailable when the server reports an error`() {
        respondWith("{\"error\":true,\"reason\":\"Daily API request limit exceeded\"}", code = 429)

        assertEquals(unavailable, pageAfterRefresh())
    }

    @Test
    fun `says the forecast is unavailable when the response is malformed`() {
        val malformed = listOf(
            "<html>Sign in to this Wi-Fi network</html>",
            recorded("budapest-current").take(150),
            "{}",
            "{\"timezone\":\"Europe/Budapest\"}",
            "{\"timezone\":\"Nowhere/Land\",\"current\":{}}",
        )

        malformed.forEach { body ->
            respondWith(body)
            assertEquals(body, unavailable, pageAfterRefresh())
        }
    }

    @Test
    fun `says the forecast is unavailable when the server can't be reached`() {
        server.close()

        assertEquals(unavailable, pageAfterRefresh())
    }

    @Test
    fun `keeps showing the last forecast when a later refresh fails`() {
        respondWith(recorded("budapest-current"))
        val before = pageAfterRefresh()
        respondWith("", code = 500)

        assertEquals(before, pageAfterRefresh())
    }

    @Test
    fun `shows the forecast once a refresh succeeds after a failure`() {
        respondWith("", code = 500)
        pageAfterRefresh()
        respondWith(recorded("budapest-current"))

        assertEquals(6, (pageAfterRefresh() as LocationPageState.Showing).temperatureCelsius)
    }

    private fun conditionShownFor(code: Int): Condition? {
        respondWith(recorded("budapest-current").replace(RECORDED_CODE, "\"weather_code\":$code"))
        return (pageAfterRefresh() as LocationPageState.Showing).condition
    }

    private fun respondWith(body: String, code: Int = 200) =
        server.enqueue(MockResponse(code = code, body = body))

    private fun pageAfterRefresh(): LocationPageState = runBlocking {
        core.refresh()
        core.locationPage.value
    }

    private fun recorded(name: String): String =
        checkNotNull(javaClass.getResource("/open-meteo/$name.json")).readText()

    private val nothingKnown =
        LocationPageState.Showing("Budapest", temperatureCelsius = null, condition = null, updatedAt = now)
    private val unavailable = LocationPageState.Unavailable("Budapest")

    private companion object {
        const val RECORDED_TEMPERATURE = "\"temperature_2m\":6.3"
        const val RECORDED_CODE = "\"weather_code\":0"
    }
}
