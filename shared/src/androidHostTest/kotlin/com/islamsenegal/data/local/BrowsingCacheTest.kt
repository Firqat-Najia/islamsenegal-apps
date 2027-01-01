package com.islamsenegal.data.local

import androidx.paging.PagingSource
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.islamsenegal.data.models.AudioTrack
import com.islamsenegal.data.models.PaginatedResponse
import com.islamsenegal.data.models.PlayablePlaylist
import com.islamsenegal.data.models.PlaylistSummary
import com.islamsenegal.data.paging.TrackPagingSource
import com.islamsenegal.data.remote.IslamSenegalApi
import com.islamsenegal.data.repository.PlaylistRepository
import com.islamsenegal.db.IslamSenegalDatabase
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import kotlinx.coroutines.test.runTest
import kotlinx.io.IOException
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertNull

class BrowsingCacheTest {
    private val tracks = listOf(AudioTrack(id = 7, title = "Lecture", audioUrl = "https://audio"))
    private val playlist = PlayablePlaylist("Playlist", trackCount = 1, tracks = tracks)
    private val promotions = listOf(PlaylistSummary(42, playlist.title, trackCount = 1))

    @Test
    fun coldStartKeepsFirstPageAndPlaylistAfterFailedLoads() =
        runTest {
            val file = Files.createTempFile("browsing", ".db").toFile()
            try {
                HttpClient(MockEngine { error("Unexpected HTTP request") }).use { client ->
                    var offline = false
                    val api =
                        object : IslamSenegalApi(client) {
                            override suspend fun fetchLatestTracks(page: Int): PaginatedResponse<AudioTrack> {
                                if (offline) throw IOException("Offline")
                                return PaginatedResponse(if (page == 1) tracks else emptyList(), 2, page)
                            }

                            override suspend fun fetchPlayablePlaylist(id: Int): PlayablePlaylist {
                                if (offline) throw IOException("Offline")
                                return playlist
                            }
                        }
                    val url = "jdbc:sqlite:${file.absolutePath}"
                    JdbcSqliteDriver(url).use { driver ->
                        IslamSenegalDatabase.Schema.create(driver)
                        val cache = BrowsingCache(IslamSenegalDatabase(driver))
                        val source = TrackPagingSource(api, cache)
                        source.load(PagingSource.LoadParams.Refresh(1, 20, false))
                        source.load(PagingSource.LoadParams.Append(2, 20, false))
                        cache.savePromotions(promotions)
                        PlaylistRepository(api, cache).getPlayablePlaylist(42)
                    }
                    offline = true
                    JdbcSqliteDriver(url).use { driver ->
                        val cache = BrowsingCache(IslamSenegalDatabase(driver))
                        val source = TrackPagingSource(api, cache)
                        val repository = PlaylistRepository(api, cache)
                        assertIs<PagingSource.LoadResult.Error<Int, AudioTrack>>(source.load(PagingSource.LoadParams.Refresh(1, 20, false)))
                        assertFailsWith<IOException> { repository.getPlayablePlaylist(42) }
                        assertEquals(tracks, cache.latestTracks())
                        assertEquals(promotions, repository.savedPromotions())
                        assertEquals(playlist, repository.savedPlaylist(42))
                        assertNull(repository.savedPlaylist(43))
                    }
                }
            } finally {
                file.delete()
            }
        }

    @Test
    fun contentCachedBeforeAddressesWereCheckedIsCheckedWhenRead() =
        runTest {
            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY).use { driver ->
                IslamSenegalDatabase.Schema.create(driver)
                val database = IslamSenegalDatabase(driver)
                val track = """{"id":7,"audio_url":"file:///sdcard/a.mp3","sd_audio_url":"/sdcard/a.mp3","image_url":"content://media/1"}"""
                database.islamSenegalQueries.saveContent("latest", "[$track]")
                database.islamSenegalQueries.saveContent(
                    "promotions",
                    """[{"id":1,"title":"t","track_count":1,"cover_url":"file:///sdcard/a.jpg"}]""",
                )
                database.islamSenegalQueries.saveContent(
                    "playlist/1",
                    """{"title":"t","track_count":1,"cover_url":"//server/share/a.jpg","tracks":[$track]}""",
                )
                val cache = BrowsingCache(database)

                val restored = cache.latestTracks() + cache.playlist(1)!!.tracks
                assertEquals(listOf(7, 7), restored.map { it.id })
                assertEquals(emptyList(), restored.mapNotNull { it.audioUrl ?: it.sdAudioUrl ?: it.imageUrl })
                assertNull(cache.promotions().single().coverUrl)
                assertNull(cache.playlist(1)!!.coverUrl)
            }
        }

    @Test
    fun keepsTwentyMostRecentPlaylistsAndReplacesEmptyHomeResults() =
        runTest {
            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY).use { driver ->
                IslamSenegalDatabase.Schema.create(driver)
                val cache = BrowsingCache(IslamSenegalDatabase(driver))
                cache.saveLatestTracks(tracks)
                cache.savePromotions(promotions)
                for (id in 1..20) cache.savePlaylist(id, playlist)
                cache.savePlaylist(1, playlist.copy(title = "Updated"))
                cache.savePlaylist(21, playlist)
                assertEquals("Updated", cache.playlist(1)?.title)
                assertNull(cache.playlist(2))
                assertEquals(playlist, cache.playlist(21))
                assertEquals(promotions, cache.promotions())
                assertEquals(tracks, cache.latestTracks())
                cache.saveLatestTracks(emptyList())
                assertEquals(emptyList(), cache.latestTracks())
            }
        }
}
