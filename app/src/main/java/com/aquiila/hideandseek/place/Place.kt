package com.aquiila.hideandseek.place

/**
 * The city and the medium size, as plain numbers the rules can read.
 *
 * Rules take a border, a station list, a hiding time, and a zone radius.
 * This file is one way to fill those in. The city name stays here, so a later
 * search can replace the border and the stations without a change to the rules.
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

data class Station(
    val id: String,
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val mode: TransitMode,
)

data class City(
    val id: String,
    val name: String,
    val border: List<Coordinates>,
    /** Earlier stations win a tie, so the pick stays the same every time. */
    val stations: List<Station>,
)

data class GameSize(
    val hidingMinutes: Int,
    val zoneRadiusMeters: Int,
)

/** Medium is separate from the city. A match copies these two numbers. */
val mediumSize = GameSize(
    hidingMinutes = 60,
    zoneRadiusMeters = 500,
)

/**
 * One city. The border is a closed ring: the last point repeats the first.
 * The stations sit kilometres apart, so the nearest one is obvious in a test.
 */
val city = City(
    id = "vancouver",
    name = "Vancouver",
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
    stations = listOf(
        Station(
            id = "waterfront",
            name = "Waterfront",
            latitude = 49.285929,
            longitude = -123.111532,
            mode = TransitMode.Metro,
        ),
        Station(
            id = "king-edward",
            name = "King Edward",
            latitude = 49.249175,
            longitude = -123.115450,
            mode = TransitMode.Metro,
        ),
        Station(
            id = "marine-drive",
            name = "Marine Drive",
            latitude = 49.209779,
            longitude = -123.117058,
            mode = TransitMode.Metro,
        ),
        Station(
            id = "joyce-collingwood",
            name = "Joyce-Collingwood",
            latitude = 49.238399,
            longitude = -123.031791,
            mode = TransitMode.Metro,
        ),
    ),
)
