package com.islamsenegal.screenshots

import android.app.Activity
import android.app.Instrumentation
import android.content.Intent
import android.graphics.Bitmap
import android.os.Bundle
import android.view.accessibility.AccessibilityNodeInfo
import app.cash.sqldelight.db.SqlDriver
import coil3.EventListener
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.annotation.ExperimentalCoilApi
import coil3.network.ConnectivityChecker
import coil3.network.ktor3.KtorNetworkFetcherFactory
import coil3.request.ErrorResult
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import com.islamsenegal.MainActivity
import com.islamsenegal.app.BuildConfig
import com.islamsenegal.data.models.AudioTrack
import com.islamsenegal.db.IslamSenegalDatabase
import com.islamsenegal.platform.AppPreferences
import com.islamsenegal.platform.PrefsKeys
import com.islamsenegal.platform.ThemeMode
import com.islamsenegal.player.AudioPlayerController
import com.islamsenegal.player.PlaybackObservation
import com.islamsenegal.player.PlayerError
import com.islamsenegal.player.PlayerState
import com.islamsenegal.player.PlayerTrack
import com.islamsenegal.player.RepeatMode
import com.islamsenegal.player.toPlayerTrack
import com.islamsenegal.shared.Res
import com.islamsenegal.shared.collapse_player
import com.islamsenegal.shared.favorite_playlists
import com.islamsenegal.shared.favorite_tracks
import com.islamsenegal.shared.playlist_view_all
import com.islamsenegal.shared.recently_listened
import com.islamsenegal.shared.skip_next
import com.islamsenegal.shared.tab_library
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import org.jetbrains.compose.resources.getString
import org.json.JSONObject
import org.koin.core.context.GlobalContext
import org.koin.dsl.module
import java.io.File
import java.net.URL
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.atomic.AtomicInteger

/** Only packaged in the instrumentation APK. Drives the real app through its accessibility tree. */
class StoreScreenshots : Instrumentation() {
    private val pendingImages = AtomicInteger()
    private val imageErrors = ConcurrentLinkedQueue<String>()

    override fun onCreate(arguments: Bundle?) {
        super.onCreate(arguments)
        start()
    }

    override fun onStart() {
        try {
            waitForIdleSync()
            captureScenario()
            finish(Activity.RESULT_OK, Bundle().apply { putString("stream", "SCREENSHOTS_OK\n") })
        } catch (error: Throwable) {
            finish(Activity.RESULT_CANCELED, Bundle().apply { putString("stream", error.stackTraceToString()) })
        }
    }

    @OptIn(ExperimentalCoilApi::class)
    private fun captureScenario() {
        check(BuildConfig.DEBUG && BuildConfig.API_BASE_URL == "http://127.0.0.1:18764/api/")
        // Loopback via adb reverse works even when the dedicated emulator has no internet.
        SingletonImageLoader.setSafe { context ->
            ImageLoader
                .Builder(context)
                .components { add(KtorNetworkFetcherFactory(connectivityChecker = { ConnectivityChecker.ONLINE })) }
                .eventListener(
                    object : EventListener() {
                        override fun onStart(request: ImageRequest) {
                            pendingImages.incrementAndGet()
                        }

                        override fun onCancel(request: ImageRequest) {
                            pendingImages.decrementAndGet()
                        }

                        override fun onError(
                            request: ImageRequest,
                            result: ErrorResult,
                        ) {
                            imageErrors.add("${request.data}: ${result.throwable}")
                            pendingImages.decrementAndGet()
                        }

                        override fun onSuccess(
                            request: ImageRequest,
                            result: SuccessResult,
                        ) {
                            pendingImages.decrementAndGet()
                        }
                    },
                ).build()
        }
        val fixture = JSONObject(URL("http://127.0.0.1:18764/scenario").readText())
        val decoder = Json { ignoreUnknownKeys = true }
        val tracks = fixture.getJSONArray("tracks")
        val first = decoder.decodeFromString<AudioTrack>(fixture.getJSONObject("player").toString())
        val second = decoder.decodeFromString<AudioTrack>(tracks.getJSONObject(0).toString())
        val playlist = fixture.getJSONArray("playlists").getJSONObject(0)
        val koin = GlobalContext.get()
        val player = PausedPlayer()
        koin.loadModules(listOf(module { single<AudioPlayerController> { player } }))
        val prefs = koin.get<AppPreferences>()
        prefs.putBoolean(PrefsKeys.ONBOARDING_COMPLETED, true)
        prefs.putBoolean(PrefsKeys.HAS_RATED, true)
        prefs.putInt(PrefsKeys.THEME_MODE, ThemeMode.LIGHT.preferenceValue)
        val queries = koin.get<IslamSenegalDatabase>().islamSenegalQueries
        queries.transaction {
            queries.deleteAll()
            queries.clearHistory()
            val otherPlaylist = fixture.getJSONArray("playlists").getJSONObject(4)
            queries.insertFavoritePlaylist(
                otherPlaylist.getLong("id"),
                otherPlaylist.getString("title"),
                otherPlaylist.getString("cover_url"),
            )
            queries.insertFavoritePlaylist(playlist.getLong("id"), playlist.getString("title"), playlist.getString("cover_url"))
            koin.get<SqlDriver>().execute(null, "UPDATE FavoritePlaylist SET savedAt = ?", 1) {
                bindString(0, "2025-01-01 12:00:00")
            }
            queries.insert(
                second.id!!.toLong(),
                second.title,
                second.description,
                second.imageUrl,
                second.audioUrl,
                null,
                second.duration?.toLong(),
                second.authorDisplayName,
                null,
                null,
                null,
            )
            // Epoch is fixed so date labels never depend on the date of capture.
            queries.upsertHistory(first.id!!.toLong(), first.title!!, first.authorDisplayName!!, first.imageUrl, 1_735_732_800_000)
            queries.updateHistoryPosition(900_000, first.duration!!.toLong(), first.id!!.toLong())
            queries.upsertHistory(second.id!!.toLong(), second.title!!, second.authorDisplayName!!, second.imageUrl, 1_735_729_200_000)
            queries.updateHistoryPosition(600_000, second.duration!!.toLong(), second.id!!.toLong())
        }
        val activity = startActivitySync(Intent(targetContext, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        awaitText(fixture.getJSONArray("latest").getJSONObject(0).getString("title"))
        snapshot("01-home")
        click(runBlocking { getString(Res.string.playlist_view_all) })
        awaitText(playlist.getString("title"))
        snapshot("02-lecture-list")
        click(playlist.getString("title"))
        awaitText(second.title!!)
        snapshot("03-lecture-details")
        // Loading is synthetic and never creates a Media3 service or opens an audio URL.
        runOnMainSync { player.loadTrack(first.toPlayerTrack(), playWhenReady = false) }
        awaitText(runBlocking { getString(Res.string.skip_next) })
        // Open the mini player through its title.
        click(first.title!!, last = true)
        val collapse = runBlocking { getString(Res.string.collapse_player) }
        awaitText(collapse)
        snapshot("04-player")
        runOnMainSync {
            activity.finish()
            player.currentTrack.value = null
        }
        waitForIdleSync()
        startActivitySync(Intent(targetContext, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        awaitText(runBlocking { getString(Res.string.playlist_view_all) })
        click(runBlocking { getString(Res.string.tab_library) })
        awaitText(runBlocking { getString(Res.string.recently_listened) })
        awaitText(runBlocking { getString(Res.string.favorite_playlists) })
        awaitText(runBlocking { getString(Res.string.favorite_tracks) })
        snapshot("05-library")
    }

    private fun nodes(): List<AccessibilityNodeInfo> {
        fun visit(node: AccessibilityNodeInfo): List<AccessibilityNodeInfo> =
            listOf(node) + (0 until node.childCount).flatMap { node.getChild(it)?.let(::visit).orEmpty() }
        return uiAutomation.rootInActiveWindow?.let(::visit).orEmpty()
    }

    private fun matching(text: String) = nodes().filter { it.text?.toString() == text || it.contentDescription?.toString() == text }

    private fun awaitText(text: String) {
        val deadline = System.currentTimeMillis() + 30_000
        while (System.currentTimeMillis() < deadline) {
            if (matching(text).isNotEmpty()) return
            Thread.sleep(200)
        }
        error("Missing '$text': ${nodes().map { it.text ?: it.contentDescription }}")
    }

    private fun click(
        text: String,
        last: Boolean = false,
    ) {
        awaitText(text)
        val matches = matching(text)
        var node: AccessibilityNodeInfo? = if (last) matches.last() else matches.first()
        while (node != null && !node.isClickable) node = node.parent
        check(node?.performAction(AccessibilityNodeInfo.ACTION_CLICK) == true) { "Cannot click '$text'" }
        Thread.sleep(600)
    }

    private fun snapshot(name: String) {
        // Wait for network images and transitions, then require an unchanged rendered frame.
        Thread.sleep(2_000)
        var previous = uiAutomation.takeScreenshot() ?: error("No screenshot")
        repeat(30) {
            Thread.sleep(500)
            val next = uiAutomation.takeScreenshot() ?: error("No screenshot")
            check(imageErrors.isEmpty()) { "Cover loading failed: $imageErrors" }
            val stable = pendingImages.get() == 0 && next.sameAs(previous)
            previous.recycle()
            if (stable) {
                val directory = File(targetContext.getExternalFilesDir(null), "store-screenshots").apply { mkdirs() }
                File(directory, "$name.png").outputStream().use { next.compress(Bitmap.CompressFormat.PNG, 100, it) }
                next.recycle()
                return
            }
            previous = next
        }
        previous.recycle()
        error("Screen did not settle: $name")
    }
}

/** A frozen player for the scenario, with the same state contract as the real controller. */
private class PausedPlayer : AudioPlayerController {
    override val playbackEvents = MutableSharedFlow<PlaybackObservation>()
    override val currentTrack = MutableStateFlow<PlayerTrack?>(null)
    override val isPlaying = MutableStateFlow(false)
    override val progressMs = MutableStateFlow(900_000L)
    override val durationMs = MutableStateFlow(0L)
    override val bufferedPositionMs = MutableStateFlow(0L)
    override val repeatMode = MutableStateFlow(RepeatMode.OFF)
    override val queue = MutableStateFlow(emptyList<PlayerTrack>())
    override val currentIndex = MutableStateFlow(0)
    override val playerState = MutableStateFlow(PlayerState.READY)
    override val error = MutableStateFlow<PlayerError?>(null)
    override val playbackSpeed = MutableStateFlow(1f)

    override fun loadTrack(
        track: PlayerTrack,
        playWhenReady: Boolean,
    ) {
        currentTrack.value = track
        queue.value = listOf(track)
        durationMs.value = track.durationMs
        bufferedPositionMs.value = track.durationMs
    }

    override fun loadQueue(
        tracks: List<PlayerTrack>,
        startIndex: Int,
        playWhenReady: Boolean,
    ) = loadTrack(tracks[startIndex], false)

    override fun addToQueue(track: PlayerTrack) = Unit

    override fun play() = Unit

    override fun pause() = Unit

    override fun togglePlayPause() = Unit

    override fun skipToNext() = Unit

    override fun skipToPrevious() = Unit

    override fun seekTo(positionMs: Long) = Unit

    override fun seekBack() = Unit

    override fun seekForward() = Unit

    override fun seekToQueueItem(index: Int) = Unit

    override fun setPlaybackSpeed(speed: Float) = Unit

    override fun setRepeatMode(mode: RepeatMode) = Unit

    override fun release() = Unit
}
