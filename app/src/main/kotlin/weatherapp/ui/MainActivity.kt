package weatherapp.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val app = application as WeatherApplication
        val core = app.weatherCore
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) { core.refresh() }
        }

        setContent {
            val context = LocalContext.current
            val colors =
                if (isSystemInDarkTheme()) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            MaterialTheme(colors) {
                val page by core.locationPage.collectAsStateWithLifecycle()
                when (val shown = page) {
                    null -> {
                        val search by core.placeSearchState.collectAsStateWithLifecycle()
                        SearchPage(
                            state = search,
                            onSearch = { app.scope.launch { core.search(it) } },
                            onChoose = { app.scope.launch { core.saveAndSelect(it) } },
                        )
                    }
                    else -> LocationPage(shown)
                }
            }
        }
    }
}
