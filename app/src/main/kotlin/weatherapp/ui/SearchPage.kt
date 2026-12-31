package weatherapp.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import weatherapp.core.Place
import weatherapp.core.PlaceSearchState

/** [onBack] is null when there is nothing to go back to. */
@Composable
fun SearchPage(
    state: PlaceSearchState,
    onBack: (() -> Unit)?,
    onSearch: (String) -> Unit,
    onChoose: (Place) -> Unit,
) {
    Surface(Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.safeDrawingPadding().padding(top = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(Modifier.padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                onBack?.let { ActionButton(R.drawable.action_back, stringResource(R.string.back), it) }
                Text(
                    text = stringResource(R.string.search_title),
                    modifier = Modifier.padding(horizontal = 8.dp),
                    style = MaterialTheme.typography.headlineMedium,
                )
            }
            SearchField(onSearch, Modifier.padding(horizontal = 16.dp))
            when (state) {
                is PlaceSearchState.Idle -> {}
                is PlaceSearchState.Searching -> SearchMessage(stringResource(R.string.search_searching))
                is PlaceSearchState.NoMatches ->
                    SearchMessage(stringResource(R.string.search_no_matches, state.name))
                is PlaceSearchState.Failed -> SearchMessage(stringResource(R.string.search_failed))
                is PlaceSearchState.SaveFailed -> SearchMessage(stringResource(R.string.search_save_failed))
                is PlaceSearchState.Results -> Results(state.places, onChoose)
            }
        }
    }
}

@Composable
private fun SearchField(onSearch: (String) -> Unit, modifier: Modifier = Modifier) {
    var name by rememberSaveable { mutableStateOf("") }
    val focus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    val search = {
        if (name.isNotBlank()) {
            keyboard?.hide() // It would cover the results.
            onSearch(name)
        }
    }

    LaunchedEffect(Unit) { if (name.isEmpty()) focus.requestFocus() }

    Column(modifier, horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            modifier = Modifier.fillMaxWidth().focusRequester(focus),
            label = { Text(stringResource(R.string.search_label)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Words,
                imeAction = ImeAction.Search,
            ),
            keyboardActions = KeyboardActions(onSearch = { search() }),
        )
        Button(onClick = search, enabled = name.isNotBlank()) { Text(stringResource(R.string.search_button)) }
    }
}

@Composable
private fun SearchMessage(text: String) {
    // A live region, so that a screen reader announces the outcome.
    Text(text, Modifier.padding(horizontal = 16.dp).semantics { liveRegion = LiveRegionMode.Polite })
}

@Composable
private fun Results(places: List<Place>, onChoose: (Place) -> Unit) {
    LazyColumn {
        items(places) { place ->
            ListItem(
                headlineContent = { Text(place.name) },
                supportingContent = place.regionAndCountry?.let { { Text(it) } },
                modifier = Modifier.clickable { onChoose(place) },
            )
        }
    }
}

/** Null for places that have neither. */
internal val Place.regionAndCountry: String?
    get() = listOfNotNull(region, country).joinToString().ifEmpty { null }
