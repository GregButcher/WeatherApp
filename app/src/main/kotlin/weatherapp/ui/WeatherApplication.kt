package weatherapp.ui

import android.app.Application
import java.time.Clock
import weatherapp.core.Coordinates
import weatherapp.core.Place
import weatherapp.core.WeatherCore
import weatherapp.openmeteo.OpenMeteoForecastSource

class WeatherApplication : Application() {
    val weatherCore by lazy {
        WeatherCore(
            forecastSource = OpenMeteoForecastSource(Clock.systemUTC()),
            place = Place("Budapest", Coordinates(47.4979, 19.0402)),
        )
    }
}
