package com.aquiila.hideandseek.place

/**
 * This file holds the places a match can use.
 * A city is just an id and a name.
 * The border is a playable area: one closed ring and the stations inside it.
 * An area can be part of one city, or parts of several cities.
 * Each station records which city it belongs to.
 * Medium size is separate: 60 minutes and a 500 m zone.
 */

enum class TransitMode {
    Metro,
    Train,
    Bus,
    Tram,
    Ferry,
}

data class Coordinates(
    val latitude: Double,
    val longitude: Double,
)

data class City(
    val id: String,
    val name: String,
)

data class Station(
    val id: String,
    val name: String,
    val coordinates: Coordinates,
    val mode: TransitMode,
    val cityId: String,
)

data class PlayableArea(
    val id: String,
    val name: String,
    /** Closed ring: the last point repeats the first. */
    val border: List<Coordinates>,
    val stationIds: List<String>,
)

data class GameSize(
    val hidingMinutes: Int,
    val zoneRadiusMeters: Int,
)

/** Medium is separate from the city and from the playable area. */
val mediumSize = GameSize(
    hidingMinutes = 60,
    zoneRadiusMeters = 500,
)

val vancouver = City(
    id = "vancouver",
    name = "Vancouver",
)

/**
 * Same four stations as before. Each one belongs to Vancouver.
 * Earlier stations win a tie, so the pick stays the same every time.
 */
val stations = listOf(
    Station(
        id = "waterfront",
        name = "Waterfront",
        coordinates = Coordinates(latitude = 49.285929, longitude = -123.111532),
        mode = TransitMode.Metro,
        cityId = vancouver.id,
    ),
    Station(
        id = "king-edward",
        name = "King Edward",
        coordinates = Coordinates(latitude = 49.249175, longitude = -123.115450),
        mode = TransitMode.Metro,
        cityId = vancouver.id,
    ),
    Station(
        id = "marine-drive",
        name = "Marine Drive",
        coordinates = Coordinates(latitude = 49.209779, longitude = -123.117058),
        mode = TransitMode.Metro,
        cityId = vancouver.id,
    ),
    Station(
        id = "joyce-collingwood",
        name = "Joyce-Collingwood",
        coordinates = Coordinates(latitude = 49.238399, longitude = -123.031791),
        mode = TransitMode.Metro,
        cityId = vancouver.id,
    ),
)

/**
 * The area this version ships. The host names an area.
 * If they do not, the name is the city, then Area, then a number.
 * This one is Vancouver_Area_001. An area may be a whole city.
 * It uses the same four stations.
 */
val playableArea = PlayableArea(
    id = "vancouver-area-001",
    name = "Vancouver_Area_001",
    border = listOf(
        Coordinates(latitude = 49.28277, longitude = -123.22198),
        Coordinates(latitude = 49.25838, longitude = -123.21539),
        Coordinates(latitude = 49.25653, longitude = -123.19658),
        Coordinates(latitude = 49.23483, longitude = -123.19685),
        Coordinates(latitude = 49.23626, longitude = -123.22221),
        Coordinates(latitude = 49.22068, longitude = -123.19928),
        Coordinates(latitude = 49.19835, longitude = -123.13342),
        Coordinates(latitude = 49.20071, longitude = -123.02342),
        Coordinates(latitude = 49.29456, longitude = -123.02315),
        Coordinates(latitude = 49.31614, longitude = -123.16447),
        Coordinates(latitude = 49.28199, longitude = -123.16435),
        Coordinates(latitude = 49.28277, longitude = -123.22198),
    ),
    stationIds = listOf(
        "waterfront",
        "king-edward",
        "marine-drive",
        "joyce-collingwood",
    ),
)
