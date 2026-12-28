package weatherapp.core

/** A weather service. Implementations translate its data into the app's own model. */
interface ForecastSource {
    /** @throws ForecastUnavailableException if the service can't be reached or its answer can't be used. */
    suspend fun forecast(coordinates: Coordinates): Forecast
}

class ForecastUnavailableException(cause: Throwable) : Exception(cause)
