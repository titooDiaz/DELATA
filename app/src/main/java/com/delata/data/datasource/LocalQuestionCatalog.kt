package com.delata.data.datasource

import android.content.Context
import com.delata.domain.model.IntensityLevel
import com.delata.domain.model.LocalQuestion
import com.delata.domain.model.QuestionCategory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

interface QuestionCatalogSource {
    fun nextSuggestion(
        category: QuestionCategory? = null,
        maxIntensity: IntensityLevel = IntensityLevel.FRIENDS
    ): LocalQuestion?

    fun resetSession()
}

class LocalQuestionCatalog(private val context: Context) : QuestionCatalogSource {
    private val json = Json { ignoreUnknownKeys = true }
    private val loadLock = Any()
    private val usedIdsLock = Any()

    @Volatile
    private var cached: List<LocalQuestion>? = null

    private val usedIds = mutableSetOf<String>()

    suspend fun preload(): List<LocalQuestion> = withContext(Dispatchers.IO) {
        loadBlockingIfNeeded()
    }

    private fun loadBlockingIfNeeded(): List<LocalQuestion> {
        cached?.let { return it }
        synchronized(loadLock) {
            cached?.let { return it }
            val loaded = runCatching {
                val raw = context.assets.open("questions_es.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
                json.decodeFromString<List<LocalQuestion>>(raw).filter { it.enabled }
            }.getOrDefault(emptyList())
            cached = loaded
            return loaded
        }
    }

    fun allQuestions(): List<LocalQuestion> = cached ?: loadBlockingIfNeeded()

    fun filtered(
        category: QuestionCategory? = null,
        maxIntensity: IntensityLevel = IntensityLevel.BOLD
    ): List<LocalQuestion> = allQuestions().filter { q ->
        q.intensity <= maxIntensity.level && (category == null || q.categoryEnum == category)
    }

    override fun nextSuggestion(
        category: QuestionCategory?,
        maxIntensity: IntensityLevel
    ): LocalQuestion? {
        val pool = filtered(category, maxIntensity)
        if (pool.isEmpty()) return null
        return synchronized(usedIdsLock) {
            val fresh = pool.filter { it.id !in usedIds }
            val source = if (fresh.isNotEmpty()) fresh else {
                usedIds.removeAll(pool.map { it.id }.toSet())
                pool
            }
            val pick = source.random()
            usedIds.add(pick.id)
            pick
        }
    }

    fun pickUnique(
        count: Int,
        maxIntensity: IntensityLevel = IntensityLevel.FRIENDS,
        excludeIds: Set<String> = emptySet(),
        seed: Long? = null
    ): List<LocalQuestion> {
        val pool = filtered(null, maxIntensity).filter { it.id !in excludeIds }
        val rng = if (seed != null) kotlin.random.Random(seed) else kotlin.random.Random.Default
        return pool.shuffled(rng).take(count)
    }

    override fun resetSession() {
        synchronized(usedIdsLock) {
            usedIds.clear()
        }
    }
}
