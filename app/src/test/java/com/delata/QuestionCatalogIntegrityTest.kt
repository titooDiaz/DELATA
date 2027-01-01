package com.delata

import com.delata.domain.game.QuestionNormalizer
import com.delata.domain.model.IntensityLevel
import com.delata.domain.model.LocalQuestion
import com.delata.domain.model.QuestionCategory
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class QuestionCatalogIntegrityTest {

    private val strictJson = Json { ignoreUnknownKeys = false }

    private fun loadQuestionsAsset(): String {
        val candidates = listOf(
            File("src/main/assets/questions_es.json"),
            File("app/src/main/assets/questions_es.json")
        )
        val assetFile = candidates.firstOrNull { it.exists() }
            ?: error("Could not locate questions_es.json in ${candidates.map { it.path }}")
        return assetFile.readText(Charsets.UTF_8)
    }

    @Test
    fun questionsEsAsset_deserializesStrictlyAndPassesIntegrityChecks() {
        val raw = loadQuestionsAsset()
        val questions = strictJson.decodeFromString<List<LocalQuestion>>(raw)

        assertEquals("Expected 195 local questions", 195, questions.size)
        assertTrue("All questions must be enabled", questions.all { it.enabled })

        val validIntensities = IntensityLevel.entries.map { it.level }.toSet()
        val validCategories = QuestionCategory.entries.map { it.name }.toSet()

        val seenIds = mutableSetOf<String>()
        val seenNormalizedTexts = mutableSetOf<String>()
        val seenCategories = mutableSetOf<String>()

        for (q in questions) {
            assertTrue("Question ID must not be blank", q.id.isNotBlank())
            assertTrue("Duplicate question ID: ${q.id}", seenIds.add(q.id))

            assertTrue("Question text must not be blank for ${q.id}", q.text.isNotBlank())
            assertTrue(
                "Question text length out of range (10..165) for ${q.id}: ${q.text.length}",
                q.text.length in 10..165
            )
            val normalized = QuestionNormalizer.normalizeForDedupe(q.text)
            assertTrue("Normalized text must not be blank for ${q.id}", normalized.isNotBlank())
            assertTrue("Duplicate normalized text for ${q.id}: ${q.text}", seenNormalizedTexts.add(normalized))

            assertTrue("Invalid intensity ${q.intensity} for ${q.id}", q.intensity in validIntensities)
            assertTrue("Invalid category ${q.category} for ${q.id}", q.category in validCategories)
            assertEquals("Expected Spanish language for ${q.id}", "es", q.language)
            seenCategories.add(q.category)
        }

        assertEquals("All 15 categories should be represented", validCategories, seenCategories)

        val byIntensity = questions.groupingBy { it.intensity }.eachCount()
        assertTrue(
            "Expected balanced BOLD (intensity 3) pool >= 25, got ${byIntensity[IntensityLevel.BOLD.level]}",
            (byIntensity[IntensityLevel.BOLD.level] ?: 0) >= 25
        )
        assertTrue(
            "Expected balanced FRIENDS (intensity 2) pool >= 50, got ${byIntensity[IntensityLevel.FRIENDS.level]}",
            (byIntensity[IntensityLevel.FRIENDS.level] ?: 0) >= 50
        )
    }

    @Test
    fun localQuestion_roundTripsThroughKotlinxSerialization() {
        val sample = LocalQuestion(
            id = "test_001",
            text = "¿Quién es más probable que pierda el vuelo por mirar memes?",
            category = QuestionCategory.HUMOR.name,
            intensity = IntensityLevel.FRIENDS.level,
            language = "es",
            enabled = true
        )
        val encoded = strictJson.encodeToString(sample)
        val decoded = strictJson.decodeFromString<LocalQuestion>(encoded)
        assertEquals(sample, decoded)
        assertEquals(QuestionCategory.HUMOR, decoded.categoryEnum)
    }
}
