package weatherapp.core

import java.time.Instant
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class Place(val name: String, val coordinates: Coordinates)

/** Everything the location page draws, ready to display. */
sealed interface LocationPageState {
    val locationName: String

    data class Loading(override val locationName: String) : LocationPageState

    data class Unavailable(override val locationName: String) : LocationPageState

    /** Null values are missing from the forecast. */
    data class Showing(
        override val locationName: String,
        val temperatureCelsius: Int?,
        val condition: Condition?,
        val updatedAt: Instant,
    ) : LocationPageState
}

class WeatherCore(
    private val forecastSource: ForecastSource,
    private val place: Place,
) {
    private val _locationPage = MutableStateFlow<LocationPageState>(LocationPageState.Loading(place.name))
    val locationPage: StateFlow<LocationPageState> = _locationPage.asStateFlow()

    suspend fun refresh() {
        val forecast = try {
            forecastSource.forecast(place.coordinates)
        } catch (_: ForecastUnavailableException) {
            // A failed refresh never replaces a forecast already shown.
            if (_locationPage.value !is LocationPageState.Showing) {
                _locationPage.value = LocationPageState.Unavailable(place.name)
            }
            return
        }
        _locationPage.value = LocationPageState.Showing(
            locationName = place.name,
            temperatureCelsius = forecast.current.temperatureCelsius?.roundToInt(),
            condition = forecast.current.condition,
            updatedAt = forecast.fetchedAt,
        )
    }
}
