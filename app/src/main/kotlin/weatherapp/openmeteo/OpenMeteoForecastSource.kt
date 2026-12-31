package weatherapp.openmeteo

import java.io.IOException
import java.time.Clock
import java.time.DateTimeException
import java.time.Instant
import java.time.ZoneId
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import weatherapp.core.Condition
import weatherapp.core.Coordinates
import weatherapp.core.CurrentConditions
import weatherapp.core.Forecast
import weatherapp.core.ForecastDay
import weatherapp.core.ForecastHour
import weatherapp.core.ForecastSource
import weatherapp.core.ForecastUnavailableException

class OpenMeteoForecastSource(
    private val clock: Clock,
    private val baseUrl: HttpUrl = "https://api.open-meteo.com/".toHttpUrl(),
    private val client: OkHttpClient = OkHttpClient(),
) : ForecastSource {
    override suspend fun forecast(coordinates: Coordinates): Forecast {
        val url = baseUrl.newBuilder()
            .addPathSegments("v1/forecast")
            .addQueryParameter("latitude", coordinates.latitude.toString())
            .addQueryParameter("longitude", coordinates.longitude.toString())
            .addQueryParameter("current", "temperature_2m,weather_code,wind_speed_10m,relative_humidity_2m")
            .addQueryParameter("hourly", "temperature_2m,weather_code,precipitation_probability")
            .addQueryParameter(
                "daily",
                "weather_code,temperature_2m_max,temperature_2m_min,uv_index_max,sunrise,sunset",
            )
            .addQueryParameter("forecast_days", "10")
            .addQueryParameter("timezone", "auto")
            // Times given in location time would be ambiguous, or an hour out, around a daylight saving change.
            .addQueryParameter("timeformat", "unixtime")
            .build()
        return try {
            openMeteoJson.decodeFromString<ForecastResponse>(client.getText(url)).toForecast()
        } catch (e: IOException) {
            throw ForecastUnavailableException(e)
        } catch (e: SerializationException) {
            throw ForecastUnavailableException(e)
        } catch (e: DateTimeException) { // an unusable time zone
            throw ForecastUnavailableException(e)
        }
    }

    private fun ForecastResponse.toForecast(): Forecast {
        val timeZone = ZoneId.of(timezone)
        val hours = hourly.toHours()
        return Forecast(
            fetchedAt = clock.instant(),
            timeZone = timeZone,
            current = CurrentConditions(
                temperatureCelsius = current.temperature,
                condition = current.weatherCode?.let(::conditionFor),
                windKmPerHour = current.windSpeed,
                humidity = current.humidity,
            ),
            hours = hours,
            days = daily.toDays(timeZone, hours),
        )
    }

    private fun HourlyResponse.toHours(): List<ForecastHour> {
        val chanceByHourEnd = time.zip(chanceOfPrecipitation).toMap()
        return time.mapIndexed { i, startsAt ->
            ForecastHour(
                startsAt = Instant.ofEpochSecond(startsAt),
                temperatureCelsius = temperature.getOrNull(i),
                condition = weatherCode.getOrNull(i)?.let(::conditionFor),
                // Open-Meteo stamps a chance with the end of the hour it covers.
                chanceOfPrecipitation = chanceByHourEnd[startsAt + SECONDS_PER_HOUR],
            )
        }
    }

    private fun DailyResponse.toDays(timeZone: ZoneId, hours: List<ForecastHour>): List<ForecastDay> {
        val hoursByDate = hours.groupBy { it.startsAt.atZone(timeZone).toLocalDate() }
        return time.mapIndexed { i, startsAt ->
            // Open-Meteo applies one offset to the whole forecast, so beyond a daylight saving change its days
            // start an hour before or after midnight. Their middle is always on the right date.
            val date = Instant.ofEpochSecond(startsAt + SECONDS_PER_DAY / 2).atZone(timeZone).toLocalDate()
            val sunrise = sunrise.getOrNull(i)
            val sunset = sunset.getOrNull(i)
            // When the sun stays down all day both are given as the start of the day. When it stays up they are
            // the start and end of the day.
            val sunRisesAndSets =
                sunrise == null || sunset == null || sunset - sunrise in 1 until SECONDS_PER_DAY
            ForecastDay(
                date = date,
                highCelsius = high.getOrNull(i),
                lowCelsius = low.getOrNull(i),
                condition = weatherCode.getOrNull(i)?.let(::conditionFor),
                // Open-Meteo's own daily figure takes in the hour before midnight, which is the day before's.
                chanceOfPrecipitation = hoursByDate[date].orEmpty().mapNotNull { it.chanceOfPrecipitation }.maxOrNull(),
                highestUvIndex = highestUvIndex.getOrNull(i),
                sunrise = sunrise?.takeIf { sunRisesAndSets }?.let(Instant::ofEpochSecond),
                sunset = sunset?.takeIf { sunRisesAndSets }?.let(Instant::ofEpochSecond),
            )
        }
    }

    private companion object {
        const val SECONDS_PER_HOUR = 3600L
        const val SECONDS_PER_DAY = 24 * SECONDS_PER_HOUR
    }
}

@Serializable
private data class ForecastResponse(
    val timezone: String,
    val current: CurrentResponse,
    val hourly: HourlyResponse = HourlyResponse(),
    val daily: DailyResponse = DailyResponse(),
)

@Serializable
private data class CurrentResponse(
    @SerialName("temperature_2m") val temperature: Double? = null,
    @SerialName("weather_code") val weatherCode: Int? = null,
    @SerialName("wind_speed_10m") val windSpeed: Double? = null,
    @SerialName("relative_humidity_2m") val humidity: Int? = null,
)

/** Lists in step with [time], which is in seconds since 1970. */
@Serializable
private data class HourlyResponse(
    val time: List<Long> = emptyList(),
    @SerialName("temperature_2m") val temperature: List<Double?> = emptyList(),
    @SerialName("weather_code") val weatherCode: List<Int?> = emptyList(),
    @SerialName("precipitation_probability") val chanceOfPrecipitation: List<Int?> = emptyList(),
)

/** Lists in step with [time], the start of each day in seconds since 1970. */
@Serializable
private data class DailyResponse(
    val time: List<Long> = emptyList(),
    @SerialName("weather_code") val weatherCode: List<Int?> = emptyList(),
    @SerialName("temperature_2m_max") val high: List<Double?> = emptyList(),
    @SerialName("temperature_2m_min") val low: List<Double?> = emptyList(),
    @SerialName("uv_index_max") val highestUvIndex: List<Double?> = emptyList(),
    val sunrise: List<Long?> = emptyList(),
    val sunset: List<Long?> = emptyList(),
)

/** Translates the WMO weather codes listed at https://open-meteo.com/en/docs. */
private fun conditionFor(weatherCode: Int): Condition = when (weatherCode) {
    0, 1 -> Condition.CLEAR
    2 -> Condition.PARTLY_CLOUDY
    3 -> Condition.CLOUDY
    45, 48 -> Condition.FOG
    51, 53, 55 -> Condition.DRIZZLE
    61, 63, 65, 80, 81, 82 -> Condition.RAIN
    56, 57, 66, 67 -> Condition.FREEZING_RAIN
    71, 73, 75, 77, 85, 86 -> Condition.SNOW
    95, 96, 99 -> Condition.THUNDERSTORM
    else -> Condition.UNKNOWN
}
