package weatherapp.core

import java.io.File
import java.io.IOException
import java.time.DateTimeException
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

/** Keeps the last forecast for each place across restarts, as one file per place in [folder]. */
internal class ForecastStore(private val folder: File) {
    private val json = Json { ignoreUnknownKeys = true }

    /** Null when there is no stored forecast. Unreadable contents count as none, so that a new one is fetched. */
    fun read(place: Place): Forecast? {
        val file = fileFor(place)
        if (!file.exists()) return null
        return try {
            json.decodeFromString<Forecast>(file.readText())
        } catch (_: IOException) {
            null
        } catch (_: SerializationException) {
            null
        } catch (_: DateTimeException) {
            null
        }
    }

    /** @throws IOException if the forecast can't be written. Any earlier one is then still there. */
    fun write(place: Place, forecast: Forecast) {
        folder.mkdirs()
        fileFor(place).replaceContents(json.encodeToString(forecast))
    }

    fun delete(place: Place) {
        fileFor(place).delete()
    }

    /** Named by coordinates, as they identify a place. */
    private fun fileFor(place: Place) =
        File(folder, "${place.coordinates.latitude},${place.coordinates.longitude}.json")
}
