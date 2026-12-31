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
)
