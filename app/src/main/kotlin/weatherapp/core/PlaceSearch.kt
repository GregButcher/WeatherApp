package weatherapp.core

/** Finds places by name. Separate from [ForecastSource], as many weather services offer no search. */
interface PlaceSearch {
    /**
     * Returns the matching places, best match first, or an empty list when there are none.
     *
     * @throws PlaceSearchUnavailableException if the service can't be reached or its answer can't be used.
     */
    suspend fun search(name: String): List<Place>
}

class PlaceSearchUnavailableException(cause: Throwable) : Exception(cause)
