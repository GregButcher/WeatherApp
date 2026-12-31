package weatherapp.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import weatherapp.core.Place
import weatherapp.core.SavedLocations

/** The saved locations' pages, side by side in list order. Opens on the selected location. */
@Composable
fun LocationPager(saved: SavedLocations, onSelect: (Place) -> Unit, onRetry: () -> Unit, onOpenList: () -> Unit) {
    val current by rememberUpdatedState(saved)
    val pager = rememberPagerState(initialPage = saved.selectedIndex) { current.locations.size }

    LaunchedEffect(pager) {
        // The settled page, so that pages passed on the way to another one are not selected.
        snapshotFlow { pager.settledPage }.collect { index ->
            current.locations.getOrNull(index)?.let { onSelect(it.place) }
        }
    }

    // Follows a change made elsewhere, such as a deletion that finishes after the list was closed. After a
    // swipe there is nothing to do, as the settled page has just been selected.
    LaunchedEffect(pager, saved.selectedIndex) {
        val selectedIndex = current.selectedIndex
        if (selectedIndex != -1 && pager.settledPage != selectedIndex) pager.scrollToPage(selectedIndex)
    }

    Box {
        HorizontalPager(pager) { index ->
            // Null for a moment while the pager catches up with a shorter list.
            saved.locations.getOrNull(index)?.let { LocationPage(it.page, onRetry) }
        }
        ActionButton(
            icon = R.drawable.action_list,
            description = stringResource(R.string.locations_title),
            onClick = onOpenList,
            modifier = Modifier.align(Alignment.TopEnd).safeDrawingPadding().padding(8.dp),
        )
    }
}
