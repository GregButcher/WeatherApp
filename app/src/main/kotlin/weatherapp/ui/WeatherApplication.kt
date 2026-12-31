package weatherapp.ui

import android.app.Application
import java.io.File
import java.time.Clock
import java.time.Duration
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import okhttp3.OkHttpClient
import weatherapp.core.WeatherCore
import weatherapp.openmeteo.OpenMeteoForecastSource
import weatherapp.openmeteo.OpenMeteoPlaceSearch

class WeatherApplication : Application() {
    /**
     * For work that must outlive an activity, which Android recreates when the phone is rotated. Starts work
     * at once, so that a change to the selected location shows in the very next frame.
     */
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    val weatherCore by lazy {
        // Limits the whole call, so that an answer that trickles in can't keep a page loading for minutes.
        val client = OkHttpClient.Builder().callTimeout(Duration.ofSeconds(30)).build()
        val clock = Clock.systemUTC()
        WeatherCore(
            forecastSource = OpenMeteoForecastSource(clock, client = client),
            placeSearch = OpenMeteoPlaceSearch(client = client),
            savedLocationsFile = File(filesDir, "saved-locations.json"),
            forecastsFolder = File(filesDir, "forecasts"),
            clock = clock,
        )
    }
}
