package weatherapp.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import weatherapp.core.Place

@Composable
fun LocationListPage(
    places: List<Place>,
    onBack: () -> Unit,
    onAdd: () -> Unit,
    onSelect: (Place) -> Unit,
    onMove: (Place, toIndex: Int) -> Unit,
    onDelete: (Place) -> Unit,
) {
    Surface(Modifier.fillMaxSize()) {
        Column(Modifier.safeDrawingPadding()) {
            Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                ActionButton(R.drawable.action_back, stringResource(R.string.back), onBack)
                Text(
                    text = stringResource(R.string.locations_title),
                    modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
                    style = MaterialTheme.typography.headlineMedium,
                )
                ActionButton(R.drawable.action_add, stringResource(R.string.locations_add), onAdd)
            }
            LazyColumn {
                itemsIndexed(places) { index, place ->
                    ListItem(
                        headlineContent = { Text(place.name) },
                        supportingContent = place.regionAndCountry?.let { { Text(it) } },
                        trailingContent = {
                            Row {
                                ActionButton(
                                    icon = R.drawable.action_move_up,
                                    description = stringResource(R.string.locations_move_up, place.name),
                                    onClick = { onMove(place, index - 1) },
                                    enabled = index > 0,
                                )
                                ActionButton(
                                    icon = R.drawable.action_move_down,
                                    description = stringResource(R.string.locations_move_down, place.name),
                                    onClick = { onMove(place, index + 1) },
                                    enabled = index < places.lastIndex,
                                )
                                ActionButton(
                                    icon = R.drawable.action_delete,
                                    description = stringResource(R.string.locations_delete, place.name),
                                    onClick = { onDelete(place) },
                                )
                            }
                        },
                        modifier = Modifier.clickable { onSelect(place) },
                    )
                }
            }
        }
    }
}
