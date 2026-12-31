package weatherapp.ui

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import java.time.format.DateTimeFormatter
import weatherapp.core.ComingHour
import weatherapp.core.Condition
import weatherapp.core.LocationPageState

@Composable
fun LocationPage(page: LocationPageState) {
    Surface(Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.verticalScroll(rememberScrollState()).safeDrawingPadding().padding(vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        ) {
            Text(
                text = page.locationName,
                modifier = Modifier.padding(horizontal = 24.dp),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.headlineMedium,
            )
            when (page) {
                is LocationPageState.Loading -> Message(R.string.forecast_loading)
                is LocationPageState.Unavailable -> Message(R.string.forecast_unavailable)
                is LocationPageState.Showing -> {
                    CurrentWeather(page)
                    if (page.comingHours.isNotEmpty()) ComingHours(page.comingHours)
                }
            }
        }
    }
}

@Composable
private fun Message(@StringRes text: Int) {
    Text(stringResource(text), Modifier.padding(horizontal = 24.dp), textAlign = TextAlign.Center)
}

@Composable
private fun CurrentWeather(page: LocationPageState.Showing) {
    page.condition?.let {
        // The condition's name is written out below, so the icon needs no description of its own.
        Icon(painterResource(it.icon), contentDescription = null, Modifier.size(96.dp))
    }
    Text(
        text = temperatureText(page.temperatureCelsius),
        style = MaterialTheme.typography.displayLarge,
    )
    Text(
        text = stringResource(page.condition?.label ?: R.string.value_missing),
        style = MaterialTheme.typography.titleLarge,
    )
}

@Composable
private fun ComingHours(hours: List<ComingHour>) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Column(Modifier.padding(horizontal = 24.dp)) {
            Text(stringResource(R.string.hourly_title), style = MaterialTheme.typography.titleMedium)
            Text(
                text = stringResource(R.string.hourly_chance_label),
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.labelLarge,
            )
        }
        LazyRow(
            contentPadding = PaddingValues(horizontal = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            items(hours) { Hour(it) }
        }
    }
}

@Composable
private fun Hour(hour: ComingHour) {
    val chance = hour.chanceOfPrecipitation?.let { stringResource(R.string.percentage, it) }
    val chanceDescription = stringResource(
        R.string.hourly_chance_description,
        chance ?: stringResource(R.string.value_missing_description),
    )
    Column(
        // Read out as one item.
        modifier = Modifier.semantics(mergeDescendants = true) {},
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(hour.time.format(hourAndMinute), style = MaterialTheme.typography.labelLarge)
        Box(Modifier.height(32.dp), contentAlignment = Alignment.Center) {
            if (hour.condition != null) {
                Icon(painterResource(hour.condition.icon), stringResource(hour.condition.label), Modifier.size(32.dp))
            } else {
                Text(stringResource(R.string.value_missing))
            }
        }
        Text(temperatureText(hour.temperatureCelsius), style = MaterialTheme.typography.bodyLarge)
        Text(
            text = chance ?: stringResource(R.string.value_missing),
            modifier = Modifier.semantics { contentDescription = chanceDescription },
            color = MaterialTheme.colorScheme.primary,
            style = MaterialTheme.typography.labelLarge,
        )
    }
}

private val hourAndMinute = DateTimeFormatter.ofPattern("HH:mm")

@Composable
private fun temperatureText(celsius: Int?): String =
    if (celsius != null) stringResource(R.string.temperature_celsius, celsius) else stringResource(R.string.value_missing)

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
