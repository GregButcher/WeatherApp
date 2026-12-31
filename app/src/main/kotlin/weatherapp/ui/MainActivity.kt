package weatherapp.ui

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import weatherapp.core.WeatherCore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val app = application as WeatherApplication
        val core = app.weatherCore
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { core.followTime() }
                core.refresh()
            }
        }

        setContent {
            val context = LocalContext.current
            val colors =
                if (isSystemInDarkTheme()) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            MaterialTheme(colors) {
                WeatherScreens(core, app.scope)
            }
        }
    }
}

/** Shows search, the saved location list or the location pages, whichever is open. */
@Composable
private fun WeatherScreens(core: WeatherCore, scope: CoroutineScope) {
    val saved by core.savedLocations.collectAsStateWithLifecycle()
    val search by core.placeSearchState.collectAsStateWithLifecycle()
    var listOpen by rememberSaveable { mutableStateOf(false) }
    val context = LocalContext.current.applicationContext
    val change = { action: suspend () -> Boolean ->
        scope.launch {
            if (!action()) Toast.makeText(context, R.string.locations_change_failed, Toast.LENGTH_LONG).show()
        }
        Unit
    }

    val searchState = search
    if (searchState != null) {
        val canClose = saved.locations.isNotEmpty()
        BackHandler(enabled = canClose) { core.closeSearch() }
        SearchPage(
            state = searchState,
            onBack = if (canClose) core::closeSearch else null,
            onSearch = { scope.launch { core.search(it) } },
            onChoose = {
                listOpen = false // The chosen place's page opens next, not the list search was opened from.
                scope.launch { core.saveAndSelect(it) }
            },
        )
    } else if (listOpen) {
        BackHandler { listOpen = false }
        LocationListPage(
            places = saved.locations.map { it.place },
            onBack = { listOpen = false },
            onAdd = core::openSearch,
            onSelect = {
                scope.launch { core.select(it) }
                listOpen = false
            },
            onMove = { place, toIndex -> change { core.move(place, toIndex) } },
            onDelete = { change { core.delete(it) } },
        )
    } else {
        LocationPager(
            saved = saved,
            onSelect = { scope.launch { core.select(it) } },
            onRetry = { scope.launch { core.refresh() } },
            onOpenList = { listOpen = true },
        )
    }
}
