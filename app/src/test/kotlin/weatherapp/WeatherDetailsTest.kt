package weatherapp

import java.time.Instant
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import weatherapp.core.WeatherDetails

class WeatherDetailsTest {
    @get:Rule
    val app = WeatherCoreRule()

    @Test
    fun `shows wind, humidity, UV, and sunrise and sunset in location time`() {
        app.now = Instant.parse("2026-12-31T12:13:00Z") // 21:13 in Tokyo

        val page = app.openAt(app.tokyo, app.recorded("tokyo-ten-days"))

        assertEquals(
            WeatherDetails(
                windKmPerHour = 4,
                humidity = 94,
                highestUvIndex = 3,
                sunrise = LocalTime.of(6, 50, 39),
                sunset = LocalTime.of(16, 37, 22),
            ),
            page.details,
        )
    }

    @Test
    fun `moves on to the new day's sun at midnight at the location`() {
        app.now = Instant.parse("2026-12-31T14:59:59Z") // 23:59:59 in Tokyo
        app.openAt(app.tokyo, app.recorded("tokyo-ten-days"))
        assertEquals(LocalTime.of(16, 37, 22), page.details.sunset)

        app.now = Instant.parse("2026-12-31T15:00:00Z")
        app.refreshInVain()

        assertEquals(LocalTime.of(6, 50, 51), page.details.sunrise)
        assertEquals(LocalTime.of(16, 38, 7), page.details.sunset)
    }

    @Test
    fun `shows details the source lacks as missing, and a real zero as zero`() {
        app.now = Instant.parse("2026-12-28T20:37:00Z")

        val page = app.openAt(
            app.budapest,
            """
            {"timezone":"Europe/Budapest","current":{"wind_speed_10m":0.0,"relative_humidity_2m":null},
             "daily":{"time":[1798412400],"uv_index_max":[null],"sunrise":[null]}}
            """,
        )

        assertEquals(WeatherDetails(0, null, null, null, null), page.details)
    }

    @Test
    fun `shows no sunrise or sunset when the sun stays down or up all day`() {
        app.now = Instant.parse("2026-12-31T12:00:00Z")

        // As recorded for Tromsø: both times are the start of the day.
        val polarNight = app.openAt(
            app.budapest,
            """
            {"timezone":"Europe/Oslo","current":{},
             "daily":{"time":[1798671600],"sunrise":[1798671600],"sunset":[1798671600]}}
            """,
        )
        assertEquals(WeatherDetails(), polarNight.details)

        // As recorded for McMurdo Station: from the start of the day to its end.
        val polarDay = app.openAt(
            app.budapest,
            """
            {"timezone":"Antarctica/McMurdo","current":{},
             "daily":{"time":[1798714800],"sunrise":[1798714800],"sunset":[1798801200]}}
            """,
        )
        assertEquals(WeatherDetails(), polarDay.details)
    }

    private val page get() = app.page
}
