@file:UseSerializers(InstantSerializer::class, LocalDateSerializer::class, ZoneIdSerializer::class)

package weatherapp.core

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.serialization.Serializable
import kotlinx.serialization.UseSerializers

/** A forecast in the app's own model. Units are fixed, and values the source lacks are null. */
@Serializable
data class Forecast(
    val fetchedAt: Instant,
    val timeZone: ZoneId,
    val current: CurrentConditions,
    /** In time order. */
    val hours: List<ForecastHour>,
    /** In date order. */
    val days: List<ForecastDay>,
)

@Serializable
data class CurrentConditions(
    val temperatureCelsius: Double?,
    val condition: Condition?,
    val windKmPerHour: Double?,
    /** Relative, as a percentage. */
    val humidity: Int?,
)

/** The hour from [startsAt]. Temperature and condition are those at its start. */
@Serializable
data class ForecastHour(
    val startsAt: Instant,
    val temperatureCelsius: Double?,
    val condition: Condition?,
    /** A percentage, covering the hour from [startsAt]. */
    val chanceOfPrecipitation: Int?,
)

/** The day of [date] at the location. */
@Serializable
data class ForecastDay(
    val date: LocalDate,
    val highCelsius: Double?,
    val lowCelsius: Double?,
    val condition: Condition?,
    /** A percentage: the highest hourly chance of the day. */
    val chanceOfPrecipitation: Int?,
    val highestUvIndex: Double?,
    /** Also null when the sun doesn't rise or set that day, as is [sunset]. */
    val sunrise: Instant?,
    val sunset: Instant?,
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
