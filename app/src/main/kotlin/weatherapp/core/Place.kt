package weatherapp.core

import kotlinx.serialization.Serializable

@Serializable
data class Coordinates(val latitude: Double, val longitude: Double)

/** Region and country are null for places that have none, such as some islands. */
@Serializable
data class Place(
    val name: String,
    val region: String?,
    val country: String?,
    val coordinates: Coordinates,
) {
    /**
     * Coordinates identify a place, so that one is still recognised after the search service changes its
     * name or region. Two places with the same coordinates have the same weather anyway.
     */
    fun isSamePlaceAs(other: Place) = coordinates == other.coordinates
}
