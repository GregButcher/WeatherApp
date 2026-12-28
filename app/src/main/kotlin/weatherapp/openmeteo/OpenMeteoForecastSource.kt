package weatherapp.openmeteo

import java.io.IOException
import java.time.Clock
import java.time.DateTimeException
import java.time.ZoneId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.coroutines.executeAsync
import weatherapp.core.Condition
import weatherapp.core.Coordinates
import weatherapp.core.CurrentConditions
import weatherapp.core.Forecast
import weatherapp.core.ForecastSource
import weatherapp.core.ForecastUnavailableException

class OpenMeteoForecastSource(
    private val clock: Clock,
    private val baseUrl: HttpUrl = "https://api.open-meteo.com/".toHttpUrl(),
    private val client: OkHttpClient = OkHttpClient(),
) : ForecastSource {
    private val json = Json { ignoreUnknownKeys = true }

    override suspend fun forecast(coordinates: Coordinates): Forecast {
        val url = baseUrl.newBuilder()
            .addPathSegments("v1/forecast")
            .addQueryParameter("latitude", coordinates.latitude.toString())
            .addQueryParameter("longitude", coordinates.longitude.toString())
            .addQueryParameter("current", "temperature_2m,weather_code")
            .addQueryParameter("timezone", "auto")
            .build()
        return try {
            json.decodeFromString<ForecastResponse>(get(url)).toForecast()
        } catch (e: IOException) {
            throw ForecastUnavailableException(e)
        } catch (e: SerializationException) {
            throw ForecastUnavailableException(e)
        } catch (e: DateTimeException) { // an unusable time zone
            throw ForecastUnavailableException(e)
        }
    }

    private suspend fun get(url: HttpUrl): String =
        client.newCall(Request(url)).executeAsync().use { response ->
            if (!response.isSuccessful) throw IOException("Open-Meteo answered ${response.code}")
            withContext(Dispatchers.IO) { response.body.string() }
        }

    private fun ForecastResponse.toForecast() = Forecast(
        fetchedAt = clock.instant(),
        timeZone = ZoneId.of(timezone),
        current = CurrentConditions(
            temperatureCelsius = current.temperature,
            condition = current.weatherCode?.let(::conditionFor),
        ),
    )
}

@Serializable
private data class ForecastResponse(val timezone: String, val current: CurrentResponse)

@Serializable
private data class CurrentResponse(
    @SerialName("temperature_2m") val temperature: Double? = null,
    @SerialName("weather_code") val weatherCode: Int? = null,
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
