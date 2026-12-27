package com.islamsenegal.ui.screens.postlist

import com.islamsenegal.data.models.AudioTrack
import com.islamsenegal.data.remote.IslamSenegalApi
import com.islamsenegal.data.repository.TrackRepository
import com.islamsenegal.ui.screens.FakePlayer
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import kotlin.test.Test
import kotlin.test.assertEquals

class PostListViewModelTest {
    @Test
    fun offlineQueueKeepsDownloadedTracksAndStartsAtTheSelectedTrack() {
        HttpClient(MockEngine { error("Unexpected HTTP request") }).use { client ->
            val player = FakePlayer()
            val viewModel = PostListViewModel(TrackRepository(IslamSenegalApi(client)), player)
            val tracks = (1..4).map { AudioTrack(id = it) }
            viewModel.onTrackClicked(tracks, tracks[2], downloadedIds = setOf(1, 3))
            assertEquals(listOf(1, 3), player.queue.value.map { it.id })
            assertEquals(1, player.currentIndex.value)

            viewModel.onTrackClicked(tracks, tracks[1], downloadedIds = setOf(1, 3))
            assertEquals(1, player.currentIndex.value)
            viewModel.onTrackClicked(tracks, tracks[2], downloadedIds = null)
            assertEquals(listOf(1, 2, 3, 4), player.queue.value.map { it.id })
            assertEquals(2, player.currentIndex.value)
        }
    }
}
