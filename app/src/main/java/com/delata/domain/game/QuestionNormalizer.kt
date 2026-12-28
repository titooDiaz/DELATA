package com.delata.domain.game

import java.text.Normalizer

data class RawSubmission(
    val id: String,
    val authorUid: String,
    val text: String,
    val category: String = "PERSONALIZADA"
)

object QuestionNormalizer {
    const val MAX_LENGTH = 120
    const val MIN_LENGTH = 4
    private const val PREFIX = "¿Quién es más probable que "

    private val prefixRegex = Regex(
        pattern = "^¿?\\s*quien\\s+es\\s+mas\\s+probable\\s+que\\s+",
        options = setOf(RegexOption.IGNORE_CASE)
    )

    fun stripPrefix(raw: String): String {
        val trimmed = raw.trim().replace(Regex("\\s+"), " ")
        val deAccentedHead = Normalizer.normalize(trimmed.take(36), Normalizer.Form.NFD)
            .replace(Regex("\\p{M}+"), "")
        return if (prefixRegex.containsMatchIn(deAccentedHead)) {
            val match = prefixRegex.find(deAccentedHead)!!
            trimmed.drop(match.value.length).trimEnd('?').trim()
        } else {
            trimmed.trimStart('¿').trimEnd('?').trim()
        }
    }

    fun formatFullQuestion(raw: String): String {
        val body = stripPrefix(raw)
        if (body.isBlank()) return ""
        val lowerFirst = if (body.length > 1 && body[0].isUpperCase() && body[1].isLowerCase()) {
            body.replaceFirstChar { it.lowercase() }
        } else body
        return "$PREFIX$lowerFirst?"
    }

    fun normalizeForDedupe(raw: String): String {
        val body = stripPrefix(raw)
        val nfd = Normalizer.normalize(body, Normalizer.Form.NFD)
        return nfd
            .replace(Regex("\\p{M}+"), "")
            .lowercase()
            .replace(Regex("[^a-z0-9\\s]"), "")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    sealed interface ValidationResult {
        data class Valid(val body: String, val fullText: String) : ValidationResult
        data class Invalid(val reason: String) : ValidationResult
    }

    fun validate(raw: String): ValidationResult {
        val cleaned = stripPrefix(raw)
        if (cleaned.length < MIN_LENGTH) {
            return ValidationResult.Invalid("Escribe al menos $MIN_LENGTH caracteres.")
        }
        if (cleaned.length > MAX_LENGTH) {
            return ValidationResult.Invalid("Máximo $MAX_LENGTH caracteres.")
        }
        if (cleaned.all { !it.isLetterOrDigit() }) {
            return ValidationResult.Invalid("Usa palabras para completar la pregunta.")
        }
        return ValidationResult.Valid(
            body = cleaned,
            fullText = formatFullQuestion(cleaned)
        )
    }

    fun deduplicateAndShuffle(
        submissions: List<RawSubmission>,
        seed: Long
    ): List<RawSubmission> {
        val seenKeys = mutableSetOf<String>()
        val unique = mutableListOf<RawSubmission>()
        for (sub in submissions) {
            val validation = validate(sub.text)
            if (validation !is ValidationResult.Valid) continue
            val key = normalizeForDedupe(validation.body)
            if (key.isEmpty() || !seenKeys.add(key)) continue
            unique.add(sub.copy(text = validation.fullText))
        }
        return unique.shuffled(kotlin.random.Random(seed))
    }
}
