package com.islamsenegal.data.models

import com.islamsenegal.player.AudioQuality
import com.islamsenegal.player.audioSource
import com.islamsenegal.player.toPlayerTrack
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Values that are not an http or https address with a host. */
internal val notWebAddresses =
    listOf(
        // Files and paths
        "file:///sdcard/Music/a.mp3",
        "file:/etc/hosts",
        "file://server/share/a.mp3",
        "FILE:///etc/hosts",
        "/data/data/com.islam.senegal/files/a.mp3",
        "/etc/hosts",
        "a.mp3",
        "./a.mp3",
        "../a.mp3",
        "cdn.example/a.mp3",
        "C:\\Users\\a.mp3",
        "C:/Users/a.mp3",
        // Network shares and addresses without a scheme
        "\\\\server\\share\\a.mp3",
        "//server/share/a.mp3",
        "smb://server/share/a.mp3",
        // Other schemes
        "content://media/external/audio/media/1",
        "android.resource://com.islam.senegal/raw/a",
        "asset:///a.mp3",
        "rawresource:///1",
        "data:audio/mpeg;base64,AAAA",
        "javascript:alert(1)",
        "jar:https://cdn.example/a.jar!/a.mp3",
        "blob:https://cdn.example/1",
        "intent://cdn.example/#Intent;scheme=https;end",
        "ftp://cdn.example/a.mp3",
        "rtmp://cdn.example/a",
        "about:blank",
        // http(s) without a host, or not written as scheme://host
        "https:",
        "https:/",
        "https://",
        "https:///a.mp3",
        "https://?a",
        "https://#a",
        "https://:443/a.mp3",
        "https://user@/a.mp3",
        "https:// /a.mp3",
        "https:/cdn.example/a.mp3",
        "https:cdn.example/a.mp3",
        "https:\\\\cdn.example\\a.mp3",
        "https//cdn.example/a.mp3",
        "https ://cdn.example/a.mp3",
        // Plain http for anything but the fixture API of debug builds, which serves from 127.0.0.1
        "http://cdn.example/a.mp3",
        "http://islam-sn.fra1.cdn.digitaloceanspaces.com/audios/2022/06/10/a.mp3",
        "http://app.islamsenegal.com/images/medium/2022/06/10/cover.jpg",
        "HTTP://CDN.EXAMPLE/A.MP3",
        "http://cdn.example:18764/media/7.mp3",
        // ... a user name, or a longer host name, that looks like it
        "http://127.0.0.1@cdn.example/a.mp3",
        "http://127.0.0.1:18764@cdn.example/a.mp3",
        "http://127.0.0.1:18764@cdn.example:18764/a.mp3",
        "http://user@127.0.0.1/a.mp3",
        "http://user:secret@127.0.0.1:18764/a.mp3",
        "http://@127.0.0.1/a.mp3",
        "http://127.0.0.1\\@cdn.example/a.mp3",
        "http://cdn.example\\@127.0.0.1/a.mp3",
        "http://127.0.0.1\\cdn.example/a.mp3",
        "http://127.0.0.1.cdn.example/a.mp3",
        "http://127.0.0.1.nip.io/a.mp3",
        "http://127.0.0.1cdn.example/a.mp3",
        "http://cdn.example.127.0.0.1/a.mp3",
        "http://127.0.0.1%2Ecdn.example/a.mp3",
        "http://127.0.0.1%40cdn.example/a.mp3",
        // ... other names and spellings of the local machine, which no fixture set-up uses
        "http://localhost/a.mp3",
        "http://localhost:18764/a.mp3",
        "http://LOCALHOST/a.mp3",
        "http://localhost./a.mp3",
        "http://localhost.cdn.example/a.mp3",
        "http://[::1]/a.mp3",
        "http://[::1]:18764/a.mp3",
        "http://[::ffff:127.0.0.1]/a.mp3",
        "http://[0:0:0:0:0:0:0:1]/a.mp3",
        "http://::1/a.mp3",
        "http://10.0.2.2:18764/a.mp3",
        "http://0.0.0.0/a.mp3",
        "http://127.0.0.2/a.mp3",
        "http://127.1/a.mp3",
        "http://127.0.1/a.mp3",
        "http://2130706433/a.mp3",
        "http://017700000001/a.mp3",
        "http://0x7f000001/a.mp3",
        "http://0x7f.0.0.1/a.mp3",
        "http://0177.0.0.1/a.mp3",
        "http://127.0.0.01/a.mp3",
        "http://127.000.000.001/a.mp3",
        "http://127.0.0.1./a.mp3",
        "http://127\u30020\u30020\u30021/a.mp3",
        "http://\uFF11\uFF12\uFF17.0.0.1/a.mp3",
        "http://127.0.0.\u0661/a.mp3",
        // ... or a port that is not a number
        "http://127.0.0.1:/a.mp3",
        "http://127.0.0.1:18764:80/a.mp3",
        "http://127.0.0.1:http/a.mp3",
        "http://127.0.0.1:123456/a.mp3",
        "http://127.0.0.1:\u0661\u0668/a.mp3",
        "http://127.0.0.1 /a.mp3",
        "http://127.0.0.1:18764 /a.mp3",
        "http:// 127.0.0.1/a.mp3",
        // A letter that only folds to the scheme's
        "http\u017F://cdn.example/a.mp3",
        "http\u017F://127.0.0.1/a.mp3",
        // Percent-encoded scheme or separators
        "https%3A%2F%2Fcdn.example/a.mp3",
        "https%3A//cdn.example/a.mp3",
        "%68ttps://cdn.example/a.mp3",
        "%66ile:///etc/hosts",
        "file%3A///etc/hosts",
        // Space or control character before the scheme, control character anywhere
        " https://cdn.example/a.mp3",
        "\thttps://cdn.example/a.mp3",
        "\nhttps://cdn.example/a.mp3",
        "\uFEFFhttps://cdn.example/a.mp3",
        "\u0000file:///etc/hosts",
        "https://cdn.example/a.mp3\n",
        "https://cdn.example/\r\na.mp3",
        "https://cdn.example/a\u0000.mp3",
        "https://cdn.example/a.mp3\u007F",
        "ht\ttps://cdn.example/a.mp3",
        // Nothing
        "",
        " ",
        "/" + "a".repeat(1_000_000),
    )

/** What the API sends, and what stays stored from before addresses were checked. */
class ApiAddressesTest {
    private val json = Json { ignoreUnknownKeys = true }
    private val audio = "https://islam-sn.fra1.cdn.digitaloceanspaces.com/audios/2022/06/10/001-62a3d53bac090731981784.mp3"
    private val sd = "https://islam-sn.fra1.cdn.digitaloceanspaces.com/audios/2022/06/10/001-62a3d53bac090731981784_sd.mp3"
    private val image = "https://app.islamsenegal.com/images/medium/2022/06/10/cover.jpg"
    private val download = "/data/user/0/com.islam.senegal/files/audio_downloads/track_7.mp3"

    private fun apiTrack(
        audioUrl: String?,
        sdAudioUrl: String? = null,
        imageUrl: String? = null,
        photoUrl: String? = null,
    ): AudioTrack =
        json.decodeFromString(
            buildJsonObject {
                put("id", 7)
                put("audio_url", audioUrl)
                put("sd_audio_url", sdAudioUrl)
                put("image_url", imageUrl)
                putJsonObject("author") { put("photo_url", photoUrl) }
            }.toString(),
        )

    private fun label(value: String) = value.take(60)

    @Test
    fun apiTrackWithAnotherKindOfAddressHasNothingToPlayAndIsNotOffline() {
        val played =
            notWebAddresses.filter { other ->
                val track = apiTrack(other, other, other, other).toPlayerTrack()
                AudioQuality.entries.any { quality ->
                    val source = track.audioSource(quality)
                    source.url.isNotEmpty() || source.isLocal
                }
            }
        assertEquals(emptyList(), played.map(::label))
    }

    @Test
    fun apiTrackWithAnotherKindOfImageAddressHasNoArtwork() {
        val shown =
            notWebAddresses.filter { other ->
                val track = apiTrack(audio, imageUrl = other, photoUrl = other)
                track.imageUrl != null || track.author?.photo != null || track.toPlayerTrack().artworkUrl != null
            }
        assertEquals(emptyList(), shown.map(::label))
    }

    @Test
    fun apiPlaylistsAndAuthorsWithAnotherKindOfCoverHaveNone() {
        val kept =
            notWebAddresses.filter { other ->
                val cover = buildJsonObject { put("cover_url", other) }.toString().removeSurrounding("{", "}")
                listOf(
                    json.decodeFromString<Playlist>("{$cover}").coverUrl,
                    json.decodeFromString<PlaylistSummary>("""{"id":1,"title":"t","track_count":0,$cover}""").coverUrl,
                    json.decodeFromString<PlayablePlaylist>("""{"title":"t","track_count":0,"tracks":[],$cover}""").coverUrl,
                    json.decodeFromString<Author>("{$cover}").cover,
                    json.decodeFromString<Track>("""{"audio_url":${Json.encodeToString(other)}}""").audioUrl,
                ).any { it != null }
            }
        assertEquals(emptyList(), kept.map(::label))
    }

    @Test
    fun apiTrackKeepsItsWebAddresses() {
        val track = apiTrack(audio, sd, image, "https://app.islamsenegal.com/images/medium/2020/01/01/author.jpg")

        assertEquals(audio, track.audioUrl)
        assertEquals(sd, track.sdAudioUrl)
        assertEquals(image, track.imageUrl)
        assertEquals(image, track.toPlayerTrack().artworkUrl)
        assertEquals(sd, track.toPlayerTrack().audioSource(AudioQuality.STANDARD).url)
        assertEquals(audio, track.toPlayerTrack().audioSource(AudioQuality.HIGH).url)
        assertEquals(
            image,
            json.decodeFromString<PlaylistSummary>("""{"id":1,"title":"t","track_count":0,"cover_url":"$image"}""").coverUrl,
        )
        // Plain http on 127.0.0.1 is refused until a debug build enables the fixture switch.
        assertNull(apiTrack("http://127.0.0.1:18764/media/7.mp3").audioUrl)
        withPlainHttpFixture {
            assertEquals("http://127.0.0.1:18764/media/7.mp3", apiTrack("http://127.0.0.1:18764/media/7.mp3").audioUrl)
        }
    }

    @Test
    fun trackWithoutItsOwnImageShowsItsAuthor() {
        val photo = "https://app.islamsenegal.com/images/medium/2020/01/01/author.jpg"

        assertEquals(photo, apiTrack(audio, imageUrl = null, photoUrl = photo).toPlayerTrack().artworkUrl)
        assertEquals(photo, apiTrack(audio, imageUrl = "file:///sdcard/a.jpg", photoUrl = photo).toPlayerTrack().artworkUrl)
    }

    @Test
    fun downloadedTrackPlaysFromItsFileAndKeepsItsStreamAddress() {
        val track = apiTrack(audio, sd).toPlayerTrack(localFilePath = download)

        AudioQuality.entries.forEach { quality ->
            val source = track.audioSource(quality)
            assertEquals(download, source.url)
            assertTrue(source.isLocal)
        }
        assertEquals(audio, track.audioUrl)
    }

    @Test
    fun downloadedTrackStillPlaysOfflineWhenItsApiAddressIsOfAnotherKind() {
        listOf("file:///sdcard/Music/a.mp3", "/etc/hosts", "//server/share/a.mp3", "", null).forEach { other ->
            val fromDownloads = apiTrack(other, other).toPlayerTrack(localFilePath = download)
            val fromCatalogue = apiTrack(other, other).toPlayerTrack()

            AudioQuality.entries.forEach { quality ->
                assertEquals(download, fromDownloads.audioSource(quality).url)
                assertTrue(fromDownloads.audioSource(quality).isLocal)
                assertEquals(download, fromCatalogue.audioSource(quality, findDownload = { download }).url)
                assertTrue(fromCatalogue.audioSource(quality, findDownload = { download }).isLocal)
            }
        }
    }

    @Test
    fun rowStoredBeforeAddressesWereCheckedIsCheckedWhenItIsPlayed() {
        // Favourites and downloads rebuild a track from their table, without the decoder.
        val stored =
            AudioTrack(
                id = 7,
                audioUrl = download,
                sdAudioUrl = "file:///sdcard/Music/a.mp3",
                imageUrl = "content://media/external/images/media/1",
                author = Author(photo = "/sdcard/Pictures/a.jpg"),
            ).toPlayerTrack()

        AudioQuality.entries.forEach { quality ->
            assertEquals("", stored.audioSource(quality).url)
            assertFalse(stored.audioSource(quality).isLocal)
        }
        assertEquals("", stored.audioUrl)
        assertNull(stored.sdAudioUrl)
        assertNull(stored.artworkUrl)
    }
}
