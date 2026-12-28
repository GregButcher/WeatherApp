package weatherapp.core

import java.time.Instant
import java.time.ZoneId

data class Coordinates(val latitude: Double, val longitude: Double)

/** A forecast in the app's own model. Units are fixed, and values the source lacks are null. */
data class Forecast(
    val fetchedAt: Instant,
    val timeZone: ZoneId,
    val current: CurrentConditions,
)

data class CurrentConditions(
    val temperatureCelsius: Double?,
    val condition: Condition?,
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
