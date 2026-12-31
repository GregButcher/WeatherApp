package weatherapp.core

import java.io.File
import java.io.IOException
import java.time.Instant
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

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

/** Everything the search page draws, ready to display. */
sealed interface PlaceSearchState {
    /** Nothing has been searched for yet. */
    data object Idle : PlaceSearchState

    data object Searching : PlaceSearchState

    data class NoMatches(val name: String) : PlaceSearchState

    /** The search service couldn't be reached or gave no usable answer. */
    data object Failed : PlaceSearchState

    /** The chosen place couldn't be stored on the phone. */
    data object SaveFailed : PlaceSearchState

    data class Results(val places: List<Place>) : PlaceSearchState
}

/** The saved locations are read from [savedLocationsFile] at once, so that the right page opens first. */
class WeatherCore(
    private val forecastSource: ForecastSource,
    private val placeSearch: PlaceSearch,
    savedLocationsFile: File,
) {
    private val store = SavedLocationsStore(savedLocationsFile)
    private val saving = Mutex()

    @Volatile
    private var savedLocations = store.read()

    private val _locationPage =
        MutableStateFlow<LocationPageState?>(savedLocations.selected?.let { LocationPageState.Loading(it.name) })

    /** The selected location's page, or null when there are no saved locations and search opens instead. */
    val locationPage: StateFlow<LocationPageState?> = _locationPage.asStateFlow()

    private val _placeSearchState = MutableStateFlow<PlaceSearchState>(PlaceSearchState.Idle)
    val placeSearchState: StateFlow<PlaceSearchState> = _placeSearchState.asStateFlow()

    private val latestSearch = AtomicInteger()

    suspend fun search(name: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return

        val thisSearch = latestSearch.incrementAndGet()
        _placeSearchState.value = PlaceSearchState.Searching
        val outcome = try {
            val places = placeSearch.search(trimmed)
            if (places.isEmpty()) PlaceSearchState.NoMatches(trimmed) else PlaceSearchState.Results(places)
        } catch (_: PlaceSearchUnavailableException) {
            PlaceSearchState.Failed
        }
        // Another search may have started while this one's answer was on its way.
        if (thisSearch == latestSearch.get()) _placeSearchState.value = outcome
    }

    /** Makes [place] the selected location, saving it if it is new, and fetches its forecast. */
    suspend fun saveAndSelect(place: Place) {
        saving.withLock {
            if (place == savedLocations.selected) return // such as a second tap on the same result
            val updated = savedLocations.select(place)
            try {
                withContext(Dispatchers.IO) { store.write(updated) }
            } catch (_: IOException) {
                _placeSearchState.value = PlaceSearchState.SaveFailed
                return
            }
            savedLocations = updated
            _locationPage.value = LocationPageState.Loading(place.name)
            _placeSearchState.value = PlaceSearchState.Idle
        }
        refresh()
    }

    /** Fetches the selected location's forecast. Does nothing when there are no saved locations. */
    suspend fun refresh() {
        val place = savedLocations.selected ?: return
        val forecast = try {
            forecastSource.forecast(place.coordinates)
        } catch (_: ForecastUnavailableException) {
            null
        }
        // Another location may have been selected while this one's forecast was on its way.
        if (place != savedLocations.selected) return

        if (forecast != null) {
            _locationPage.value = LocationPageState.Showing(
                locationName = place.name,
                temperatureCelsius = forecast.current.temperatureCelsius?.roundToInt(),
                condition = forecast.current.condition,
                updatedAt = forecast.fetchedAt,
            )
        } else if (_locationPage.value !is LocationPageState.Showing) {
            // A failed refresh never replaces a forecast already shown.
            _locationPage.value = LocationPageState.Unavailable(place.name)
        }
    }
}
