package com.islamsenegal.ui.screens.playlist

import com.islamsenegal.data.models.AudioTrack
import com.islamsenegal.data.models.Author
import com.islamsenegal.data.models.PlayablePlaylist
import com.islamsenegal.data.remote.IslamSenegalApi
import com.islamsenegal.data.repository.PlaylistRepository
import com.islamsenegal.ui.screens.FakePlayer
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class PlaylistDetailViewModelTest {
    // The fake API supplies playlist responses directly. Fail if a test reaches HTTP.
    private val client =
        HttpClient(MockEngine) {
            engine { addHandler { error("Unexpected HTTP request") } }
        }
    private val player = FakePlayer()
    private val playlist =
        PlayablePlaylist(
            title = "Playlist title",
            trackCount = 2,
            tracks =
                listOf(
                    AudioTrack(id = 1, title = "First track", author = Author(fullname = "First artist")),
                    AudioTrack(id = 2, title = "Second track", author = Author(fullname = "Second artist")),
                ),
        )

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(StandardTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        client.close()
        Dispatchers.resetMain()
    }

    @Test
    fun failedRefreshKeepsPlaylistAndAllowsRetry() =
        runTest {
            val error = IllegalStateException("Refresh failed")
            val updated = playlist.copy(title = "Updated playlist")
            val retry = CompletableDeferred<PlayablePlaylist>()
            val responses = listOf(Result.success(playlist), Result.failure(error)).iterator()
            val viewModel = viewModel { if (responses.hasNext()) responses.next().getOrThrow() else retry.await() }
            runCurrent()
            assertEquals(playlist, assertIs<PlaylistDetailState.Loaded>(viewModel.state.value).detail)

            viewModel.load()
            val refreshing = assertIs<PlaylistDetailState.Loaded>(viewModel.state.value)
            assertEquals(playlist, refreshing.detail)
            assertTrue(refreshing.isRefreshing)
            runCurrent()

            val failedRefresh = assertIs<PlaylistDetailState.Loaded>(viewModel.state.value)
            assertEquals(playlist, failedRefresh.detail)
            assertFalse(failedRefresh.isRefreshing)
            assertSame(error, failedRefresh.refreshError)

            viewModel.load()
            runCurrent()
            val retrying = assertIs<PlaylistDetailState.Loaded>(viewModel.state.value)
            assertEquals(playlist, retrying.detail)
            assertTrue(retrying.isRefreshing)
            assertNull(retrying.refreshError)
            retry.complete(updated)
            runCurrent()
            val retried = assertIs<PlaylistDetailState.Loaded>(viewModel.state.value)
            assertEquals(updated, retried.detail)
            assertFalse(retried.isRefreshing)
            assertNull(retried.refreshError)
        }

    @Test
    fun secondLoadDuringActiveRequestDoesNotStartAnotherRequest() =
        runTest {
            val response = CompletableDeferred<PlayablePlaylist>()
            val requests = mutableListOf<Int>()
            val viewModel =
                viewModel { id ->
                    requests.add(id)
                    response.await()
                }
            try {
                runCurrent()
                assertEquals(listOf(42), requests)

                viewModel.load()
                runCurrent()
                assertEquals(listOf(42), requests)
                assertEquals(PlaylistDetailState.Loading, viewModel.state.value)
            } finally {
                response.complete(playlist)
                runCurrent()
            }
            assertEquals(playlist, assertIs<PlaylistDetailState.Loaded>(viewModel.state.value).detail)
            assertEquals(listOf(42), requests)
        }

    @Test
    fun quranPlaybackUsesPlaylistTitleForEveryTrack() =
        runTest {
            val viewModel = viewModel(fromQuran = true) { playlist }
            runCurrent()

            viewModel.playFrom(1)

            assertEquals(listOf(playlist.title, playlist.title), player.queue.value.map { it.artist })
            assertEquals(1, player.currentIndex.value)
        }

    @Test
    fun libraryPlaybackPreservesEachTrackArtist() =
        runTest {
            val viewModel = viewModel { playlist }
            runCurrent()

            viewModel.playFrom(1)

            assertEquals(listOf("First artist", "Second artist"), player.queue.value.map { it.artist })
            assertEquals(1, player.currentIndex.value)
        }

    @Test
    fun offlinePlaybackSkipsUndownloadedTracksAndKeepsTheSelectedTrack() =
        runTest {
            val viewModel = viewModel { playlist }
            runCurrent()
            viewModel.playFrom(1, downloadedIds = setOf(2))
            assertEquals(listOf(2), player.queue.value.map { it.id })
            assertEquals(0, player.currentIndex.value)
        }

    private fun viewModel(
        fromQuran: Boolean = false,
        fetch: suspend (Int) -> PlayablePlaylist,
    ): PlaylistDetailViewModel {
        val api =
            object : IslamSenegalApi(client) {
                override suspend fun fetchPlayablePlaylist(id: Int): PlayablePlaylist = fetch(id)
            }
        return PlaylistDetailViewModel(42, PlaylistRepository(api), player, fromQuran)
    }
}
