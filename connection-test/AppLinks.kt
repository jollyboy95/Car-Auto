package com.simoneluconi.betterauto


internal object AppLinks {
    const val SPOTIFY = "com.spotify.music"
    const val MAPS = "com.google.android.apps.maps"

    const val WAZE = "com.waze"
    val navigation = listOf(MAPS, WAZE)
    fun canMirror(top: String?, opened: String?, secure: Boolean, failed: Boolean) =
        top != null && top == opened && top in navigation && !secure && !failed

    fun spotifyQuery(text: String, selected: String?): String? {
        val match = Regex("""(?i)^(.+?)\s+on\s+spotify[.!?]*$""").matchEntire(text.trim())
        return match?.groupValues?.get(1)?.trim() ?: text.trim().takeIf { selected == SPOTIFY }
    }
}
