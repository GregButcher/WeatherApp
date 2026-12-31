package weatherapp.ui

import android.app.Application
import java.io.File
import java.time.Clock
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.MainScope
import okhttp3.OkHttpClient
import weatherapp.core.WeatherCore
import weatherapp.openmeteo.OpenMeteoForecastSource
import weatherapp.openmeteo.OpenMeteoPlaceSearch

class WeatherApplication : Application() {
    /** For work that must outlive an activity, which Android recreates when the phone is rotated. */
    val scope: CoroutineScope = MainScope()

    val weatherCore by lazy {
        val client = OkHttpClient()
        WeatherCore(
            forecastSource = OpenMeteoForecastSource(Clock.systemUTC(), client = client),
            placeSearch = OpenMeteoPlaceSearch(client = client),
            savedLocationsFile = File(filesDir, "saved-locations.json"),
        )
    }
}
