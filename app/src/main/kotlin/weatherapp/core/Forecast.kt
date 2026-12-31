package weatherapp.core

import java.time.Instant
import java.time.ZoneId

/** A forecast in the app's own model. Units are fixed, and values the source lacks are null. */
data class Forecast(
    val fetchedAt: Instant,
    val timeZone: ZoneId,
    val current: CurrentConditions,
    /** In time order. */
    val hours: List<ForecastHour>,
)

data class CurrentConditions(
    val temperatureCelsius: Double?,
    val condition: Condition?,
)

/** The hour from [startsAt]. Temperature and condition are those at its start. */
data class ForecastHour(
    val startsAt: Instant,
    val temperatureCelsius: Double?,
    val condition: Condition?,
    /** A percentage, covering the hour from [startsAt]. */
    val chanceOfPrecipitation: Int?,
)

/** The state of the sky and weather, whichever source supplied it. */
enum class Condition {
    CLEAR,
    PARTLY_CLOUDY,
    CLOUDY,
    FOG,
    DRIZZLE,
    RAIN,
    FREEZING_RAIN,
    SNOW,
    THUNDERSTORM,

    /** The source gave a condition the app does not recognise. */
    UNKNOWN,
}
