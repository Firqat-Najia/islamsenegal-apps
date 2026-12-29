package com.islamsenegal.data.models

import kotlinx.serialization.KSerializer
import kotlinx.serialization.builtins.nullable
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder

/** The fixture API of debug builds serves audio and pictures over plain http from this address of the device itself. */
private val fixtureAuthority = Regex("""127\.0\.0\.1(:[0-9]{1,5})?""")

/**
 * [value] when it is an https address with a host, or an http address of the fixture API; null otherwise.
 * Audio and image addresses are used only after this check: any other value counts as a missing
 * address. The scheme is returned in lower case.
 */
fun webAddress(value: String?): String? {
    if (value == null || value.any { it < ' ' || it == '\u007F' }) return null
    val scheme = listOf("https://", "http://").firstOrNull { value.startsWithAscii(it) } ?: return null
    val rest = value.substring(scheme.length)
    val authority = rest.takeWhile { it != '/' && it != '?' && it != '#' }
    val host = authority.substringAfterLast('@')
    return when {
        host.isBlank() || host.startsWith(':') -> null
        // Compared whole, so that no user name, other spelling of the address or longer host name passes.
        scheme == "http://" && !fixtureAuthority.matches(authority) -> null
        else -> scheme + rest
    }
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
