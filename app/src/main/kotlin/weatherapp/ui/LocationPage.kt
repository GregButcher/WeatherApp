package weatherapp.ui

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import weatherapp.core.Condition
import weatherapp.core.LocationPageState

@Composable
fun LocationPage(page: LocationPageState) {
    Surface(Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.safeDrawingPadding().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        ) {
            Text(page.locationName, style = MaterialTheme.typography.headlineMedium)
            when (page) {
                is LocationPageState.Loading -> Message(R.string.forecast_loading)
                is LocationPageState.Unavailable -> Message(R.string.forecast_unavailable)
                is LocationPageState.Showing -> CurrentWeather(page)
            }
        }
    }
}

@Composable
private fun Message(@StringRes text: Int) {
    Text(stringResource(text), textAlign = TextAlign.Center)
}

@Composable
private fun CurrentWeather(page: LocationPageState.Showing) {
    page.condition?.let {
        // The condition's name is written out below, so the icon needs no description of its own.
        Icon(painterResource(it.icon), contentDescription = null, Modifier.size(96.dp))
    }
    Text(
        text = page.temperatureCelsius?.let { stringResource(R.string.temperature_celsius, it) }
            ?: stringResource(R.string.value_missing),
        style = MaterialTheme.typography.displayLarge,
    )
    Text(
        text = stringResource(page.condition?.label ?: R.string.value_missing),
        style = MaterialTheme.typography.titleLarge,
    )
}

@get:StringRes
private val Condition.label: Int
    get() = when (this) {
        Condition.CLEAR -> R.string.condition_clear
        Condition.PARTLY_CLOUDY -> R.string.condition_partly_cloudy
        Condition.CLOUDY -> R.string.condition_cloudy
        Condition.FOG -> R.string.condition_fog
        Condition.DRIZZLE -> R.string.condition_drizzle
        Condition.RAIN -> R.string.condition_rain
        Condition.FREEZING_RAIN -> R.string.condition_freezing_rain
        Condition.SNOW -> R.string.condition_snow
        Condition.THUNDERSTORM -> R.string.condition_thunderstorm
        Condition.UNKNOWN -> R.string.condition_unknown
    }

@get:DrawableRes
private val Condition.icon: Int
    get() = when (this) {
        Condition.CLEAR -> R.drawable.condition_clear
        Condition.PARTLY_CLOUDY -> R.drawable.condition_partly_cloudy
        Condition.CLOUDY -> R.drawable.condition_cloudy
        Condition.FOG -> R.drawable.condition_fog
        Condition.DRIZZLE -> R.drawable.condition_drizzle
        Condition.RAIN -> R.drawable.condition_rain
        Condition.FREEZING_RAIN -> R.drawable.condition_freezing_rain
        Condition.SNOW -> R.drawable.condition_snow
        Condition.THUNDERSTORM -> R.drawable.condition_thunderstorm
        Condition.UNKNOWN -> R.drawable.condition_unknown
    }
