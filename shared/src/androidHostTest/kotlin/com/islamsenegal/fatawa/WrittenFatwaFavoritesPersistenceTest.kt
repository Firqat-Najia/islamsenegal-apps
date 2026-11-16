package com.islamsenegal.fatawa

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.islamsenegal.data.models.AudioTrack
import com.islamsenegal.data.models.WrittenFatwa
import com.islamsenegal.data.models.WrittenFatwaThemeRef
import com.islamsenegal.data.repository.FavoriteRepository
import com.islamsenegal.data.repository.WrittenFatwaFavoriteRepository
import com.islamsenegal.db.IslamSenegalDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class WrittenFatwaFavoritesPersistenceTest {
    private val fatwa =
        WrittenFatwa(
            id = 41,
            title = "Prier assis",
            question = "Puis-je prier assis ?",
            answer = "<div>Oui.</div>",
            reference = "<div>Bukhari</div>",
            theme = WrittenFatwaThemeRef("Prière du malade", "priere-du-malade"),
            related = listOf(),
        )

    @Test
    fun upgradeFromTheShippedSchemaKeepsAudioFavoritesAndAddsWrittenFavorites() =
        runTest {
            val file = Files.createTempFile("written-favorites", ".db").toFile()
            try {
                JdbcSqliteDriver("jdbc:sqlite:${file.absolutePath}").use { driver ->
                    // The schema mobile 2.10 shipped (version 5), before written favourites existed.
                    val shipped = checkNotNull(javaClass.getResource("/schema-v5.sql")).readText()
                    shipped.split(';').filter { it.isNotBlank() }.forEach { driver.execute(null, it, 0) }
                    val database = IslamSenegalDatabase(driver)
                    FavoriteRepository(database).addFavorite(AudioTrack(id = 7, title = "Audio favourite"))
                    database.islamSenegalQueries.insertFavoritePlaylist(8, "Playlist", null)

                    IslamSenegalDatabase.Schema.migrate(driver, 5, IslamSenegalDatabase.Schema.version)

                    WrittenFatwaFavoriteRepository(database).toggle(fatwa)
                }
                JdbcSqliteDriver("jdbc:sqlite:${file.absolutePath}").use { driver ->
                    val database = IslamSenegalDatabase(driver)
                    assertEquals(
                        "Audio favourite",
                        database.islamSenegalQueries
                            .selectById(7)
                            .executeAsOne()
                            .title,
                    )
                    assertEquals(
                        "Playlist",
                        database.islamSenegalQueries
                            .selectFavoritePlaylists()
                            .executeAsOne()
                            .title,
                    )
                    assertEquals(fatwa, WrittenFatwaFavoriteRepository(database).saved(41))
                }
            } finally {
                file.delete()
            }
        }

    @Test
    fun favouritesAreAddedRemovedRestoredAndReadableWithoutNetwork() =
        runTest {
            val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY).also { IslamSenegalDatabase.Schema.create(it) }
            val favorites = WrittenFatwaFavoriteRepository(IslamSenegalDatabase(driver))
            val other = fatwa.copy(id = 42, title = "Prier couché", reference = null)

            favorites.toggle(fatwa)
            favorites.toggle(other)
            assertTrue(favorites.isFavorite(41).first())
            assertEquals(listOf(42, 41), favorites.observe().first().map { it.id })
            assertEquals(WrittenFatwaThemeRef("Prière du malade", "priere-du-malade"), favorites.observe().first()[0].theme)

            favorites.remove(41)
            assertFalse(favorites.isFavorite(41).first())
            assertNull(favorites.saved(41))

            favorites.toggle(fatwa)
            assertEquals(fatwa, favorites.saved(41))
            assertNull(favorites.saved(42)?.reference)

            // A fresh copy from the network replaces the saved one only while it is a favourite.
            favorites.refresh(fatwa.copy(answer = "<div>Oui, corrigé.</div>"))
            assertEquals("<div>Oui, corrigé.</div>", favorites.saved(41)?.answer)
            favorites.remove(42)
            favorites.refresh(other)
            assertNull(favorites.saved(42))
        }
}
