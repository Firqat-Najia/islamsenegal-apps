package com.islamsenegal.data.repository

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import app.cash.sqldelight.coroutines.mapToOneOrNull
import com.islamsenegal.data.models.WrittenFatwa
import com.islamsenegal.data.models.WrittenFatwaSummary
import com.islamsenegal.data.models.WrittenFatwaThemeRef
import com.islamsenegal.db.FavoriteWrittenFatwa
import com.islamsenegal.db.IslamSenegalDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

/** Written fatawa kept with their full text, so a favourite opens at once and offline. */
class WrittenFatwaFavoriteRepository(
    private val database: IslamSenegalDatabase,
) {
    private val queries get() = database.islamSenegalQueries

    fun observe(): Flow<List<WrittenFatwaSummary>> =
        queries
            .selectWrittenFavorites()
            .asFlow()
            .mapToList(Dispatchers.IO)
            .map { rows -> rows.map { WrittenFatwaSummary(it.id.toInt(), it.title, WrittenFatwaThemeRef(it.themeName, it.themeSlug)) } }

    fun isFavorite(id: Int): Flow<Boolean> =
        queries
            .isWrittenFavorite(id.toLong())
            .asFlow()
            .mapToOneOrNull(Dispatchers.IO)
            .map { it ?: false }

    suspend fun saved(id: Int): WrittenFatwa? =
        withContext(Dispatchers.IO) {
            queries.selectWrittenFavorite(id.toLong()).executeAsOneOrNull()?.toWrittenFatwa()
        }

    suspend fun toggle(fatwa: WrittenFatwa) =
        withContext(Dispatchers.IO) {
            queries.transaction {
                if (queries.isWrittenFavorite(fatwa.id.toLong()).executeAsOne()) {
                    queries.deleteWrittenFavorite(fatwa.id.toLong())
                } else {
                    queries.insertWrittenFavorite(
                        fatwa.id.toLong(),
                        fatwa.title,
                        fatwa.theme.name,
                        fatwa.theme.slug,
                        fatwa.question,
                        fatwa.answer,
                        fatwa.reference,
                    )
                }
            }
        }

    suspend fun remove(id: Int) = withContext(Dispatchers.IO) { queries.deleteWrittenFavorite(id.toLong()) }

    /** Replaces the saved copy with a fresh one; does nothing when the fatwa is not a favourite. */
    suspend fun refresh(fatwa: WrittenFatwa) =
        withContext(Dispatchers.IO) {
            queries.updateWrittenFavorite(
                title = fatwa.title,
                themeName = fatwa.theme.name,
                themeSlug = fatwa.theme.slug,
                question = fatwa.question,
                answer = fatwa.answer,
                reference = fatwa.reference,
                id = fatwa.id.toLong(),
            )
        }
}

private fun FavoriteWrittenFatwa.toWrittenFatwa() =
    WrittenFatwa(
        id = id.toInt(),
        title = title,
        question = question,
        answer = answer,
        reference = reference,
        theme = WrittenFatwaThemeRef(themeName, themeSlug),
    )
