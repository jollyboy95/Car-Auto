package com.simoneluconi.betterauto

import java.net.URI
import java.net.URLDecoder

internal object AppLinks {
    const val SPOTIFY = "com.spotify.music"
    const val MAPS = "com.google.android.apps.maps"

    // A directions URL can contain an origin, several stops and a camera centre.
    // Only the final destination belongs in a new single-destination trip.
    fun directions(url: String): String? {
        val uri = runCatching { URI(url) }.getOrNull() ?: return null
        val host = uri.host?.lowercase() ?: return null
        if (!Regex("""(?:(?:www|maps)\.)?google\.(?:com|[a-z]{2}|com\.[a-z]{2}|co\.[a-z]{2})""").matches(host)) return null
        fun decode(s: String) = runCatching { URLDecoder.decode(s, "UTF-8").trim() }.getOrDefault("")
        val params = uri.rawQuery.orEmpty().split('&')
        for (key in listOf("destination", "daddr")) {
            val value = params.firstOrNull { it.startsWith("$key=") } ?: continue
            return decode(value.substringAfter('='))
        }
        val path = uri.rawPath.orEmpty()
        if (!path.startsWith("/maps/dir/")) return null
        val parts = path.removePrefix("/maps/dir/").split('/').takeWhile { !it.startsWith("@") && !it.startsWith("data=") }
        return decode(parts.lastOrNull { it.isNotBlank() }.orEmpty())
    }

    fun spotifyQuery(text: String, selected: String?): String? {
        val match = Regex("""(?i)^(.+?)\s+on\s+spotify[.!?]*$""").matchEntire(text.trim())
        return match?.groupValues?.get(1)?.trim() ?: text.trim().takeIf { selected == SPOTIFY }
    }
}
