package weatherapp.ui

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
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
import java.util.Locale
import weatherapp.core.ComingDay
import weatherapp.core.ComingHour
import weatherapp.core.Condition
import weatherapp.core.LocationPageState
import weatherapp.core.WeatherDetails

@Composable
fun LocationPage(page: LocationPageState, onRetry: () -> Unit) {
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
                is LocationPageState.Unavailable -> {
                    Message(R.string.forecast_unavailable)
                    Button(onRetry) { Text(stringResource(R.string.forecast_retry)) }
                }
                is LocationPageState.Showing -> {
                    CurrentWeather(page)
                    if (page.comingHours.isNotEmpty()) ComingHours(page.comingHours)
                    if (page.comingDays.isNotEmpty()) ComingDays(page.comingDays)
                    Details(page.details)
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
    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(
            text = stringResource(R.string.high, temperatureText(page.today?.highCelsius)),
            style = MaterialTheme.typography.titleMedium,
        )
        Text(
            text = stringResource(R.string.low, temperatureText(page.today?.lowCelsius)),
            style = MaterialTheme.typography.titleMedium,
        )
    }
    Text(
        text = updatedText(page),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        style = MaterialTheme.typography.bodyMedium,
    )
}

/** Gives the date too, with its year, unless it is today. The forecast can be of any age. */
@Composable
private fun updatedText(page: LocationPageState.Showing): String {
    val time = page.updatedAt.format(hourAndMinute)
    if (page.updatedToday) return stringResource(R.string.updated_today, time)
    val date = page.updatedAt.format(dateFormat("d MMM yyyy"))
    return stringResource(R.string.updated_earlier, date, time)
}

@Composable
private fun ComingHours(hours: List<ComingHour>) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ForecastTitle(R.string.hourly_title)
        LazyRow(
            contentPadding = PaddingValues(horizontal = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            items(hours) { Hour(it) }
        }
    }
}

/** Names a forecast, and says what the coloured figures in it are. */
@Composable
private fun ForecastTitle(@StringRes title: Int) {
    Column(Modifier.padding(horizontal = 24.dp)) {
        Text(stringResource(title), style = MaterialTheme.typography.titleMedium)
        Text(
            text = stringResource(R.string.chance_label),
            color = MaterialTheme.colorScheme.primary,
            style = MaterialTheme.typography.labelLarge,
        )
    }
}

@Composable
private fun Hour(hour: ComingHour) {
    Column(
        // Read out as one item.
        modifier = Modifier.semantics(mergeDescendants = true) {},
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(hour.time.format(hourAndMinute), style = MaterialTheme.typography.labelLarge)
        ConditionIcon(hour.condition)
        Text(temperatureText(hour.temperatureCelsius), style = MaterialTheme.typography.bodyLarge)
        Chance(hour.chanceOfPrecipitation)
    }
}

@Composable
private fun ComingDays(days: List<ComingDay>) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ForecastTitle(R.string.daily_title)
        days.forEach { Day(it) }
    }
}

@Composable
private fun Day(day: ComingDay) {
    val high = temperatureText(day.highCelsius)
    val low = temperatureText(day.lowCelsius)
    val highDescription = stringResource(R.string.high, high)
    val lowDescription = stringResource(R.string.low, low)
    Row(
        // Read out as one item.
        modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp).semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = if (day.isToday) {
                stringResource(R.string.daily_today)
            } else {
                day.date.format(dateFormat("EEE d MMM"))
            },
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyLarge,
        )
        ConditionIcon(day.condition)
        // Wide enough for the longest value, so that the columns line up.
        Chance(day.chanceOfPrecipitation, Modifier.widthIn(min = 48.dp))
        Text(
            text = high,
            modifier = Modifier.widthIn(min = 56.dp).semantics { contentDescription = highDescription },
            textAlign = TextAlign.End,
            style = MaterialTheme.typography.bodyLarge,
        )
        Text(
            text = low,
            modifier = Modifier.widthIn(min = 56.dp).semantics { contentDescription = lowDescription },
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.End,
            style = MaterialTheme.typography.bodyLarge,
        )
    }
}

@Composable
private fun Details(details: WeatherDetails) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(stringResource(R.string.details_title), style = MaterialTheme.typography.titleMedium)
        Detail(R.string.details_wind, details.windKmPerHour?.let { stringResource(R.string.speed_km_per_hour, it) })
        Detail(R.string.details_humidity, details.humidity?.let { stringResource(R.string.percentage, it) })
        Detail(R.string.details_uv, details.highestUvIndex?.toString())
        Detail(R.string.details_sunrise, details.sunrise?.format(hourAndMinute))
        Detail(R.string.details_sunset, details.sunset?.format(hourAndMinute))
    }
}

/** A null [value] is missing. */
@Composable
private fun Detail(@StringRes label: Int, value: String?) {
    Row(
        // Read out as one item.
        modifier = Modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(stringResource(label), Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        Text(value ?: stringResource(R.string.value_missing), style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun ConditionIcon(condition: Condition?) {
    Box(Modifier.size(32.dp), contentAlignment = Alignment.Center) {
        if (condition != null) {
            Icon(painterResource(condition.icon), stringResource(condition.label), Modifier.size(32.dp))
        } else {
            Text(stringResource(R.string.value_missing))
        }
    }
}

@Composable
private fun Chance(percentage: Int?, modifier: Modifier = Modifier) {
    val chance = percentage?.let { stringResource(R.string.percentage, it) }
    val description = stringResource(
        R.string.chance_description,
        chance ?: stringResource(R.string.value_missing_description),
    )
    Text(
        text = chance ?: stringResource(R.string.value_missing),
        modifier = modifier.semantics { contentDescription = description },
        color = MaterialTheme.colorScheme.primary,
        textAlign = TextAlign.End,
        style = MaterialTheme.typography.labelLarge,
    )
}

private val hourAndMinute = DateTimeFormatter.ofPattern("HH:mm")

/** Writes dates in the language of the rest of the app's text, whatever the phone's own language is. */
@Composable
private fun dateFormat(pattern: String): DateTimeFormatter =
    DateTimeFormatter.ofPattern(pattern, Locale.forLanguageTag(stringResource(R.string.date_language)))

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
