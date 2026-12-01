package com.aquiila.hideandseek.match

import kotlin.random.Random

/**
 * A code is five characters, read aloud in the same room.
 * 0/O and 1/I are left out so two people do not hear different letters.
 */
object JoinCode {
    const val LENGTH = 5
    const val ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"

    fun isValid(code: String): Boolean =
        code.length == LENGTH && code.all { it in ALPHABET }

    fun random(random: Random = Random.Default): String =
        buildString(LENGTH) {
            repeat(LENGTH) {
                append(ALPHABET[random.nextInt(ALPHABET.length)])
            }
        }
}
