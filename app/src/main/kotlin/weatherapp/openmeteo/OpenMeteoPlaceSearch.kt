package weatherapp.openmeteo

import java.io.IOException
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import weatherapp.core.Coordinates
import weatherapp.core.Place
import weatherapp.core.PlaceSearch
import weatherapp.core.PlaceSearchUnavailableException

class OpenMeteoPlaceSearch(
    private val baseUrl: HttpUrl = "https://geocoding-api.open-meteo.com/".toHttpUrl(),
    private val client: OkHttpClient = OkHttpClient(),
) : PlaceSearch {
    override suspend fun search(name: String): List<Place> {
        val url = baseUrl.newBuilder()
            .addPathSegments("v1/search")
            .addQueryParameter("name", name)
            .addQueryParameter("count", "20") // Room for common names. The default is 10.
            .addQueryParameter("language", "en")
            .build()
        return try {
            openMeteoJson.decodeFromString<SearchResponse>(client.getText(url)).results.map { it.toPlace() }
        } catch (e: IOException) {
            throw PlaceSearchUnavailableException(e)
        } catch (e: SerializationException) {
            throw PlaceSearchUnavailableException(e)
        }
    }
}

/** Open-Meteo leaves the results out altogether when nothing matches. */
@Serializable
private data class SearchResponse(val results: List<PlaceResponse> = emptyList())

@Serializable
private data class PlaceResponse(
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val admin1: String? = null,
    val country: String? = null,
) {
    fun toPlace() = Place(name, region = admin1, country, Coordinates(latitude, longitude))
}
