package weatherapp

import java.time.Instant
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import weatherapp.core.ComingDay
import weatherapp.core.Condition

class DailyForecastTest {
    @get:Rule
    val app = WeatherCoreRule()

    @Test
    fun `shows ten days, each with the chance for its own hours`() {
        app.now = Instant.parse("2026-12-31T12:13:00Z") // 21:13 in Tokyo

        val page = app.openAt(app.tokyo, app.recorded("tokyo-ten-days"))

        // The chance recorded for midnight on 1 January, 80%, covers the last hour of 31 December.
        assertEquals(
            listOf(
                ComingDay(LocalDate.of(2026, 12, 31), isToday = true, 8, 2, Condition.DRIZZLE, 96),
                ComingDay(LocalDate.of(2027, 1, 1), isToday = false, 14, 1, Condition.DRIZZLE, 73),
                ComingDay(LocalDate.of(2027, 1, 2), isToday = false, 9, 0, Condition.CLEAR, 0),
                ComingDay(LocalDate.of(2027, 1, 3), isToday = false, 7, -1, Condition.CLEAR, 0),
                ComingDay(LocalDate.of(2027, 1, 4), isToday = false, 8, -2, Condition.CLEAR, 0),
                ComingDay(LocalDate.of(2027, 1, 5), isToday = false, 7, -1, Condition.CLOUDY, 4),
                ComingDay(LocalDate.of(2027, 1, 6), isToday = false, 6, -2, Condition.CLOUDY, 4),
                ComingDay(LocalDate.of(2027, 1, 7), isToday = false, 6, -2, Condition.PARTLY_CLOUDY, 6),
                ComingDay(LocalDate.of(2027, 1, 8), isToday = false, 6, -2, Condition.CLOUDY, 0),
                ComingDay(LocalDate.of(2027, 1, 9), isToday = false, 7, -2, Condition.CLEAR, 2),
            ),
            page.comingDays,
        )
        assertEquals(page.comingDays.first(), page.today)
    }

    @Test
    fun `changes today at midnight at the location, not on the phone or in UTC`() {
        app.now = Instant.parse("2026-12-31T14:59:59Z") // 23:59:59 in Tokyo
        app.openAt(app.tokyo, app.recorded("tokyo-ten-days"))

        assertEquals(LocalDate.of(2026, 12, 31), page.today?.date)
        assertEquals(8, page.today?.highCelsius)
        assertEquals(10, page.comingDays.size)

        app.now = Instant.parse("2026-12-31T15:00:00Z") // midnight in Tokyo, still 31 December in UTC
        app.refreshInVain()

        assertEquals(LocalDate.of(2027, 1, 1), page.today?.date)
        assertEquals(14, page.today?.highCelsius)
        assertEquals(page.today, page.comingDays.first())
        assertEquals(9, page.comingDays.size)
    }

    @Test
    fun `keeps today at the location when UTC is already a day ahead`() {
        // Starts of 30 and 31 December in New York.
        val response = """
            {"timezone":"America/New_York","current":{},"daily":{
                "time":[1798606800,1798693200],
                "temperature_2m_max":[3.0,5.0]
            }}
            """
        app.now = Instant.parse("2026-12-31T04:59:59Z") // 23:59:59 on 30 December in New York
        app.openAt(app.london, response)

        assertEquals(LocalDate.of(2026, 12, 30), page.today?.date)
        assertEquals(3, page.today?.highCelsius)

        app.now = Instant.parse("2026-12-31T05:00:00Z")
        app.refreshInVain()

        assertEquals(LocalDate.of(2026, 12, 31), page.today?.date)
        assertEquals(5, page.today?.highCelsius)
    }

    @Test
    fun `gives days the right date and hours on both sides of a clock change`() {
        app.now = Instant.parse("2026-10-24T10:00:00Z")

        // Midnights of 24 to 26 October in Budapest by one offset throughout: first summer time, then winter time.
        listOf("1792792800,1792879200,1792965600", "1792796400,1792882800,1792969200").forEach { times ->
            // Chances for the first and last hours of 25 October, then the first hour of 26 October.
            app.openAt(
                app.budapest,
                """
                {"timezone":"Europe/Budapest","current":{},"daily":{"time":[$times]},"hourly":{
                    "time":[1792879200,1792882800,1792965600,1792969200,1792972800],
                    "precipitation_probability":[null,22,null,44,55]
                }}
                """,
            )

            assertEquals(
                listOf(LocalDate.of(2026, 10, 24), LocalDate.of(2026, 10, 25), LocalDate.of(2026, 10, 26)),
                page.comingDays.map { it.date },
            )
            assertEquals(listOf(null, 44, 55), page.comingDays.map { it.chanceOfPrecipitation })
        }
    }

    @Test
    fun `shows missing daily values as missing`() {
        app.now = Instant.parse("2026-12-28T20:37:00Z")

        // 28 and 29 December in Budapest, with no hourly values.
        app.openAt(
            app.budapest,
            """
            {"timezone":"Europe/Budapest","current":{},"daily":{
                "time":[1798412400,1798498800],
                "temperature_2m_max":[null,1.0],
                "weather_code":[null,42]
            }}
            """,
        )

        assertEquals(
            listOf(
                ComingDay(LocalDate.of(2026, 12, 28), isToday = true, null, null, null, null),
                ComingDay(LocalDate.of(2026, 12, 29), isToday = false, 1, null, Condition.UNKNOWN, null),
            ),
            page.comingDays,
        )
    }

    @Test
    fun `has no today once the forecast has run out`() {
        app.now = Instant.parse("2027-01-09T14:59:59Z") // the last second it covers
        app.openAt(app.tokyo, app.recorded("tokyo-ten-days"))
        assertEquals(1, page.comingDays.size)

        app.now = Instant.parse("2027-01-09T15:00:00Z")
        app.refreshInVain()

        assertEquals(emptyList<ComingDay>(), page.comingDays)
        assertNull(page.today)
    }

    private val page get() = app.page
}
