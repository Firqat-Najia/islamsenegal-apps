package com.islamsenegal.history

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.islamsenegal.data.models.AudioTrack
import com.islamsenegal.data.repository.FavoriteRepository
import com.islamsenegal.db.IslamSenegalDatabase
import com.islamsenegal.player.PlayerTrack
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals

class HistoryPersistenceTest {
    @Test
    fun migratesPreviousDatabaseWithoutLosingFavoritesOrDownloadsAndSurvivesReopen() =
        runTest {
            val file = Files.createTempFile("listening-history", ".db").toFile()
            try {
                JdbcSqliteDriver("jdbc:sqlite:${file.absolutePath}").use { driver ->
                    // Snapshot of the shipped v3 schema, before listening history existed.
                    val oldSchema = checkNotNull(javaClass.getResource("/history-v3.sql")).readText()
                    oldSchema.split(';').filter { it.isNotBlank() }.forEach { driver.execute(null, it, 0) }
                    val database = IslamSenegalDatabase(driver)
                    FavoriteRepository(database).addFavorite(AudioTrack(id = 7, title = "Favorite", sdAudioUrl = "https://sd"))
                    database.islamSenegalQueries.insertFavoritePlaylist(8, "Playlist", "cover")
                    database.islamSenegalQueries.insertDownload(
                        9,
                        "Download",
                        null,
                        null,
                        "https://audio",
                        "/local/9",
                        1000,
                        "Speaker",
                        null,
                        null,
                        42,
                    )
                    IslamSenegalDatabase.Schema.migrate(driver, 3, 4)
                    val history = ListeningHistoryRepository(database)
                    history.record(PlayerTrack(7, "Saved title", "Speaker", "https://audio", "artwork"), 1234)
                    assertEquals(1, history.observe().first().size)
                }
                JdbcSqliteDriver("jdbc:sqlite:${file.absolutePath}").use { driver ->
                    val database = IslamSenegalDatabase(driver)
                    assertEquals(
                        "Favorite",
                        database.islamSenegalQueries
                            .selectById(7)
                            .executeAsOne()
                            .title,
                    )
                    assertEquals(
                        "https://sd",
                        database.islamSenegalQueries
                            .selectById(7)
                            .executeAsOne()
                            .sdAudioUrl,
                    )
                    assertEquals(
                        "Playlist",
                        database.islamSenegalQueries
                            .selectFavoritePlaylists()
                            .executeAsOne()
                            .title,
                    )
                    assertEquals(
                        "/local/9",
                        database.islamSenegalQueries
                            .selectDownloadById(9)
                            .executeAsOne()
                            .localFilePath,
                    )
                    assertEquals(
                        "Saved title",
                        ListeningHistoryRepository(database)
                            .observe()
                            .first()
                            .single()
                            .title,
                    )
                }
            } finally {
                file.delete()
            }
        }
}
