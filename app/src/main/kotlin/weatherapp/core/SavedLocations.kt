package weatherapp.core

import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

/** One of the user's places, with its page ready to display. */
data class SavedLocation(
    val place: Place,
    val page: LocationPageState = LocationPageState.Loading(place.name),
    /** The last forecast fetched, which [page] is worked out from. */
    internal val forecast: Forecast? = null,
)

/** The saved locations in the user's order. One is always selected unless there are none. */
data class SavedLocations(
    val locations: List<SavedLocation> = emptyList(),
    /** -1 when there are no saved locations. */
    val selectedIndex: Int = -1,
) {
    val selected: SavedLocation? get() = locations.getOrNull(selectedIndex)

    /** Changes nothing if [place] is not saved. */
    internal fun select(place: Place): SavedLocations {
        val index = indexOf(place)
        return if (index == -1) this else copy(selectedIndex = index)
    }

    /** Selects [place], adding it at the end first if it is not saved yet. */
    internal fun add(place: Place): SavedLocations {
        if (indexOf(place) != -1) return select(place)
        return SavedLocations(locations + SavedLocation(place), locations.size)
    }

    /** The selected location stays selected. Changes nothing if [place] is not saved. */
    internal fun move(place: Place, toIndex: Int): SavedLocations {
        val index = indexOf(place)
        val selectedPlace = selected?.place
        if (index == -1 || selectedPlace == null) return this
        val reordered = locations.toMutableList()
        val moved = reordered.removeAt(index)
        reordered.add(toIndex.coerceIn(0, reordered.size), moved)
        return copy(locations = reordered).select(selectedPlace)
    }

    /** If [place] was selected, the location that takes its place in the list is selected, or else the last one. */
    internal fun delete(place: Place): SavedLocations {
        val index = indexOf(place)
        if (index == -1) return this
        val remaining = locations.filterIndexed { i, _ -> i != index }
        return SavedLocations(
            locations = remaining,
            selectedIndex = if (index < selectedIndex) selectedIndex - 1 else minOf(selectedIndex, remaining.lastIndex),
        )
    }

    internal fun update(place: Place, transform: (SavedLocation) -> SavedLocation) =
        copy(locations = locations.map { if (it.place.isSamePlaceAs(place)) transform(it) else it })

    private fun indexOf(place: Place) = locations.indexOfFirst { it.place.isSamePlaceAs(place) }
}

@Serializable
private data class StoredLocations(val locations: List<Place>, val selected: Place?)

/** Keeps the saved locations across restarts. */
internal class SavedLocationsStore(private val file: File) {
    private val json = Json { ignoreUnknownKeys = true }

    /** Unreadable contents count as no saved locations, so that the app can still open. */
    fun read(): SavedLocations {
        if (!file.exists()) return SavedLocations()
        return try {
            val stored = json.decodeFromString<StoredLocations>(file.readText())
            SavedLocations(
                locations = stored.locations.map { SavedLocation(it) },
                selectedIndex = stored.locations.indexOf(stored.selected),
            )
        } catch (_: IOException) {
            SavedLocations()
        } catch (_: SerializationException) {
            SavedLocations()
        }
    }

    /**
     * Replaces the file in one step, so that an interrupted write leaves the previous one intact.
     *
     * @throws IOException if the file can't be written.
     */
    fun write(savedLocations: SavedLocations) {
        val stored = StoredLocations(savedLocations.locations.map { it.place }, savedLocations.selected?.place)
        val replacement = File(file.path + ".new")
        replacement.outputStream().use {
            it.write(json.encodeToString(stored).toByteArray())
            it.fd.sync()
        }
        Files.move(replacement.toPath(), file.toPath(), StandardCopyOption.ATOMIC_MOVE)
    }
}
