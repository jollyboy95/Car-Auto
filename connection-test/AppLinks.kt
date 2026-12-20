package com.simoneluconi.betterauto


internal object AppLinks {
    const val SPOTIFY = "com.spotify.music"
    const val MAPS = "com.google.android.apps.maps"

    const val WAZE = "com.waze"
    val navigation = listOf(MAPS, WAZE)
    fun canMirror(top: String?, opened: String?, secure: Boolean, failed: Boolean) =
        top != null && top == opened && top in navigation && !secure && !failed

    fun spotifyError(message: String?): String {
        val text = message.orEmpty().trim()
        return when {
            text.contains("login", true) || text.contains("log in", true) || text.contains("sign in", true) ->
                "Sign in to Spotify on your phone"
            text.isBlank() -> "Check Spotify on your phone"
            else -> text
        }
    }

    fun spotifyQuery(text: String, selected: String?): String? {
        val match = Regex("""(?i)^(.+?)\s+on\s+spotify[.!?]*$""").matchEntire(text.trim())
        return match?.groupValues?.get(1)?.trim() ?: text.trim().takeIf { selected == SPOTIFY }
    }

    // Android centres the captured app inside the virtual display and preserves its aspect ratio.
    fun mapTap(x: Float, y: Float, w: Int, h: Int, cw: Int, ch: Int, aw: Int, ah: Int): Pair<Float, Float>? {
        if (minOf(w, h, cw, ch, aw, ah) <= 0 || !x.isFinite() || !y.isFinite()) return null
        if (kotlin.math.abs(cw - aw) > 2 || kotlin.math.abs(ch - ah) > 2) return null
        val scale = minOf(w.toFloat() / cw, h.toFloat() / ch)
        val px = (x - (w - cw * scale) / 2f) / scale
        val py = (y - (h - ch * scale) / 2f) / scale
        if (px < 0 || py < 0 || px >= aw || py >= ah) return null
        return px to py
    }
}
