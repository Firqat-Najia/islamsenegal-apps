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
                    driver.execute(
                        null,
                        "INSERT INTO ListeningHistory (trackId, title, speaker, artworkUrl, listenedAt) VALUES (?, ?, ?, ?, ?)",
                        5,
                    ) {
                        bindLong(0, 7)
                        bindString(1, "Existing history")
                        bindString(2, "Speaker")
                        bindString(3, "artwork")
                        bindLong(4, 123)
                    }
                    IslamSenegalDatabase.Schema.migrate(driver, 4, 6)
                    driver.execute(null, "UPDATE ListeningHistory SET positionMs = 40000, durationMs = 600000 WHERE trackId = 7", 0)
                    IslamSenegalDatabase.Schema.migrate(driver, 6, IslamSenegalDatabase.Schema.version)
                    val history = ListeningHistoryRepository(database)
                    val migrated = history.observe().first().single()
                    assertEquals("Existing history", migrated.title)
                    assertEquals(123, migrated.listenedAt)
                    assertEquals(40_000, migrated.positionMs)
                    assertEquals(600_000, migrated.durationMs)
                    assertEquals(0, migrated.completed)
                    history.record(PlayerTrack(7, "Saved title", "Speaker", "https://audio", "artwork"), 1234)
                    history.savePosition(7, 120_000, 600_000)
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
                    val history = ListeningHistoryRepository(database)
                    assertEquals(120_000, history.resumePosition(7))
                    assertEquals(
                        600_000,
                        history
                            .observe()
                            .first()
                            .single()
                            .durationMs,
                    )
                }
            } finally {
                file.delete()
            }
        }
}
