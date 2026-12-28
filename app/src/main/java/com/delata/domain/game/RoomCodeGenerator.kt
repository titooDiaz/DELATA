package com.delata.domain.game

import kotlin.random.Random

object RoomCodeGenerator {
    // Excludes ambiguous characters: 0, O, 1, I
    const val ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
    const val CODE_LENGTH = 5

    fun generate(random: Random = Random.Default): String = buildString(CODE_LENGTH) {
        repeat(CODE_LENGTH) {
            append(ALPHABET[random.nextInt(ALPHABET.length)])
        }
    }

    fun normalize(input: String): String =
        input.uppercase().filter { it.isLetterOrDigit() }.take(CODE_LENGTH)

    fun isValid(code: String): Boolean {
        val clean = normalize(code)
        return clean.length == CODE_LENGTH && clean.all { it in ALPHABET }
    }
}
