package com.islamsenegal.data.models

import kotlinx.serialization.KSerializer
import kotlinx.serialization.builtins.nullable
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlin.concurrent.Volatile

/** The fixture API of debug builds serves audio and pictures over plain http from this address of the device itself. */
private val fixtureAuthority = Regex("""127\.0\.0\.1(:[0-9]{1,5})?""")

@Volatile
internal var plainHttpFixtureAllowed = false

/**
 * Allows plain http audio and image addresses on `127.0.0.1` for the local fixture API.
 * Off by default: only https is accepted. Debug builds of the Android and iOS apps, and the desktop app
 * when it is started against the fixture API, call this once at start.
 */
fun allowPlainHttpFixture() {
    plainHttpFixtureAllowed = true
}

/** Whether [value] is a plain http address on `127.0.0.1` with an optional numeric port, as served by the local fixture API. */
fun isPlainHttpFixtureAddress(value: String?): Boolean {
    if (value == null || value.any { it < ' ' || it == '\u007F' } || !value.startsWithAscii("http://")) return false
    val authority = value.substring("http://".length).takeWhile { it != '/' && it != '?' && it != '#' }
    // Compared whole, so that no user name, other spelling of the address or longer host name passes.
    return fixtureAuthority.matches(authority)
}

/**
 * [value] when it is an https address with a host, or (when [allowPlainHttpFixture] was called)
 * an http address of the fixture API; null otherwise.
 * Audio and image addresses are used only after this check: any other value counts as a missing
 * address. The scheme is returned in lower case.
 */
fun webAddress(value: String?): String? {
    if (value == null || value.any { it < ' ' || it == '\u007F' }) return null
    if (value.startsWithAscii("https://")) {
        val rest = value.substring("https://".length)
        val host = rest.takeWhile { it != '/' && it != '?' && it != '#' }.substringAfterLast('@')
        return if (host.isBlank() || host.startsWith(':')) null else "https://$rest"
    }
    if (plainHttpFixtureAllowed && isPlainHttpFixtureAddress(value)) {
        return "http://${value.substring("http://".length)}"
    }
    return null
}

/** Whether this text starts with the ASCII letters of [prefix] in either case, and no other letter that folds to them. */
private fun String.startsWithAscii(prefix: String): Boolean =
    length >= prefix.length && prefix.indices.all { this[it] == prefix[it] || this[it] == prefix[it].uppercaseChar() }

/** Decodes an address with [webAddress], so that a model read from the API or the cache holds no other kind. */
object WebAddressSerializer : KSerializer<String?> {
    private val text = String.serializer().nullable

    override val descriptor: SerialDescriptor = text.descriptor

    override fun serialize(
        encoder: Encoder,
        value: String?,
    ) = text.serialize(encoder, value)

    override fun deserialize(decoder: Decoder): String? = webAddress(text.deserialize(decoder))
}
