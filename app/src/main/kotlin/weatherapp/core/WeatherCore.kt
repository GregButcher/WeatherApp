package weatherapp.core

import java.io.File
import java.io.IOException
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.updateAndGet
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
        /** The next 24 hours, from the one in progress. Fewer when the forecast ends sooner. */
        val comingHours: List<ComingHour> = emptyList(),
        /** Ten days from today. Fewer when the forecast ends sooner. */
        val comingDays: List<ComingDay> = emptyList(),
        val details: WeatherDetails = WeatherDetails(),
    ) : LocationPageState {
        /** Null when the forecast doesn't cover today. */
        val today: ComingDay? get() = comingDays.firstOrNull { it.isToday }
    }
}

/** One hour of the hourly forecast. Null values are missing from the forecast. */
data class ComingHour(
    /** When the hour starts, in location time. */
    val time: LocalTime,
    val temperatureCelsius: Int?,
    val condition: Condition?,
    /** A percentage, covering the hour from [time]. */
    val chanceOfPrecipitation: Int?,
)

/** One day of the daily forecast. Null values are missing from the forecast. */
data class ComingDay(
    /** The date at the location. */
    val date: LocalDate,
    /** Whether it is this day at the location now, whatever the date is on the phone. */
    val isToday: Boolean,
    val highCelsius: Int?,
    val lowCelsius: Int?,
    val condition: Condition?,
    /** A percentage: the highest hourly chance of the day. */
    val chanceOfPrecipitation: Int?,
)

/** Null values are missing from the forecast. */
data class WeatherDetails(
    /** The current wind speed. */
    val windKmPerHour: Int? = null,
    /** The current relative humidity, as a percentage. */
    val humidity: Int? = null,
    /** The highest UV index today. */
    val highestUvIndex: Int? = null,
    /** Today's sunrise, in location time. Also null when the sun doesn't rise or set today, as is [sunset]. */
    val sunrise: LocalTime? = null,
    val sunset: LocalTime? = null,
)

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
    private val clock: Clock,
) {
    private val store = SavedLocationsStore(savedLocationsFile)
    private val storing = Mutex()

    private val _savedLocations = MutableStateFlow(store.read())

    /** The saved locations with their pages. When there are none, search is open instead. */
    val savedLocations: StateFlow<SavedLocations> = _savedLocations.asStateFlow()

    private val _placeSearchState = MutableStateFlow<PlaceSearchState?>(
        if (_savedLocations.value.locations.isEmpty()) PlaceSearchState.Idle else null,
    )

    /** The search page, or null while search is closed. It is always open when there are no saved locations. */
    val placeSearchState: StateFlow<PlaceSearchState?> = _placeSearchState.asStateFlow()

    private val latestSearch = AtomicInteger()

    fun openSearch() = resetSearch(PlaceSearchState.Idle)

    /** Does nothing when there are no saved locations to go back to. */
    fun closeSearch() {
        if (_savedLocations.value.locations.isNotEmpty()) resetSearch(null)
    }

    private fun resetSearch(state: PlaceSearchState?) {
        latestSearch.incrementAndGet() // The answer to a search still running is no longer wanted.
        _placeSearchState.value = state
    }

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
        val stored = change({ it.add(place) }, onDone = ::closeSearch)
        if (!stored) _placeSearchState.value = PlaceSearchState.SaveFailed
    }

    /**
     * Makes a saved location the selected one and fetches its forecast. The selection changes before this
     * first suspends, so that a screen drawn next already shows it.
     */
    suspend fun select(place: Place) {
        val before = _savedLocations.value.selected
        val after = _savedLocations.updateAndGet { it.select(place) }.selected
        if (after?.place == before?.place) return
        storing.withLock {
            try {
                withContext(Dispatchers.IO) { store.write(_savedLocations.value) }
            } catch (_: IOException) {
                // The location is shown all the same. Only reopening the app on it is lost.
            }
        }
        refresh(place)
    }

    /** Moves a saved location to [toIndex] in the list. Returns false if the new order couldn't be stored. */
    suspend fun move(place: Place, toIndex: Int): Boolean = change({ it.move(place, toIndex) })

    /**
     * Deletes a saved location. If it was selected, another one is selected instead, or search opens when
     * there are none left. Returns false if the deletion couldn't be stored.
     */
    suspend fun delete(place: Place): Boolean =
        change({ it.delete(place) }, onDone = { if (_savedLocations.value.locations.isEmpty()) openSearch() })

    /** Fetches the selected location's forecast. Does nothing when there are no saved locations. */
    suspend fun refresh() {
        _savedLocations.value.selected?.let { refresh(it.place) }
    }

    /**
     * Stores the result of [transform] if it changes anything, then shows it and calls [onDone]. Fetches the
     * forecast if another location is selected as a result. Returns false, with nothing changed and [onDone]
     * not called, if it couldn't be stored.
     */
    private suspend fun change(transform: (SavedLocations) -> SavedLocations, onDone: () -> Unit = {}): Boolean {
        val newlySelected = storing.withLock {
            val current = _savedLocations.value
            val changed = transform(current)
            if (changed != current) {
                try {
                    withContext(Dispatchers.IO) { store.write(changed) }
                } catch (_: IOException) {
                    return false
                }
            }
            // Applied afresh, as a selection or a forecast may have changed the saved locations meanwhile.
            val before = _savedLocations.value.selected?.place
            val after = _savedLocations.updateAndGet(transform).selected?.place
            onDone()
            after.takeIf { it != before }
        }
        newlySelected?.let { refresh(it) }
        return true
    }

    private suspend fun refresh(place: Place) {
        val forecast = try {
            forecastSource.forecast(place.coordinates)
        } catch (_: ForecastUnavailableException) {
            null
        }
        _savedLocations.update { saved ->
            saved.update(place) {
                // A failed refresh never replaces the last forecast.
                val latest = forecast ?: it.forecast
                if (latest != null) it.showing(latest) else it.copy(page = LocationPageState.Unavailable(place.name))
            }
        }
    }

    /** Keeps every page in step with the present time. Never returns, so cancel it once no page is on screen. */
    suspend fun followTime() {
        while (true) {
            _savedLocations.update { saved ->
                saved.copy(locations = saved.locations.map { if (it.forecast != null) it.showing(it.forecast) else it })
            }
            // Every minute rather than every hour, so that a change to the phone's clock is soon noticed too.
            delay(MILLIS_PER_MINUTE - clock.millis() % MILLIS_PER_MINUTE)
        }
    }

    /** Works out the page from [forecast] at the present time. */
    private fun SavedLocation.showing(forecast: Forecast): SavedLocation {
        val now = clock.instant()
        return copy(
            forecast = forecast,
            page = LocationPageState.Showing(
                locationName = place.name,
                temperatureCelsius = forecast.current.temperatureCelsius?.roundToInt(),
                condition = forecast.current.condition,
                updatedAt = forecast.fetchedAt,
                comingHours = forecast.comingHours(now),
                comingDays = forecast.comingDays(now),
                details = forecast.details(now),
            ),
        )
    }
}

private const val MILLIS_PER_MINUTE = 60_000L
private const val COMING_HOURS = 24

private fun Forecast.comingHours(now: Instant): List<ComingHour> = hours
    .filter { it.startsAt + Duration.ofHours(1) > now }
    .take(COMING_HOURS)
    .map {
        ComingHour(
            time = it.startsAt.atZone(timeZone).toLocalTime(),
            temperatureCelsius = it.temperatureCelsius?.roundToInt(),
            condition = it.condition,
            chanceOfPrecipitation = it.chanceOfPrecipitation,
        )
    }

private fun Forecast.dateAt(instant: Instant): LocalDate = instant.atZone(timeZone).toLocalDate()

private fun Forecast.comingDays(now: Instant): List<ComingDay> {
    val today = dateAt(now)
    return days
        .filter { it.date >= today }
        .map {
            ComingDay(
                date = it.date,
                isToday = it.date == today,
                highCelsius = it.highCelsius?.roundToInt(),
                lowCelsius = it.lowCelsius?.roundToInt(),
                condition = it.condition,
                chanceOfPrecipitation = it.chanceOfPrecipitation,
            )
        }
}

private fun Forecast.details(now: Instant): WeatherDetails {
    val date = dateAt(now)
    val today = days.firstOrNull { it.date == date }
    return WeatherDetails(
        windKmPerHour = current.windKmPerHour?.roundToInt(),
        humidity = current.humidity,
        highestUvIndex = today?.highestUvIndex?.roundToInt(),
        sunrise = today?.sunrise?.atZone(timeZone)?.toLocalTime(),
        sunset = today?.sunset?.atZone(timeZone)?.toLocalTime(),
    )
}
