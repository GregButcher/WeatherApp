package weatherapp.core

import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

/** The saved locations in the user's order. One is always selected unless there are none. */
@Serializable
internal data class SavedLocations(
    val locations: List<Place> = emptyList(),
    val selected: Place? = null,
) {
    /** Selects [place], adding it first if it is not saved yet. */
    fun select(place: Place) = SavedLocations(
        locations = if (place in locations) locations else locations + place,
        selected = place,
    )
}

/** Keeps the saved locations across restarts. */
internal class SavedLocationsStore(private val file: File) {
    private val json = Json { ignoreUnknownKeys = true }

    /** Unreadable contents count as no saved locations, so that the app can still open. */
    fun read(): SavedLocations {
        if (!file.exists()) return SavedLocations()
        return try {
            json.decodeFromString(file.readText())
        } catch (_: IOException) {
            SavedLocations()
        } catch (_: SerializationException) {
            SavedLocations()
        }
    }

    /** Replaces the file in one step, so that an interrupted write leaves the previous one intact. */
    fun write(savedLocations: SavedLocations) {
        val replacement = File(file.path + ".new")
        replacement.outputStream().use {
            it.write(json.encodeToString(savedLocations).toByteArray())
            it.fd.sync()
        }
        Files.move(replacement.toPath(), file.toPath(), StandardCopyOption.ATOMIC_MOVE)
    }
}
