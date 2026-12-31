package weatherapp.ui

import android.app.Application
import java.io.File
import java.time.Clock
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
        val client = OkHttpClient()
        val clock = Clock.systemUTC()
        WeatherCore(
            forecastSource = OpenMeteoForecastSource(clock, client = client),
            placeSearch = OpenMeteoPlaceSearch(client = client),
            savedLocationsFile = File(filesDir, "saved-locations.json"),
            clock = clock,
        )
    }
}
