package com.simoneluconi.betterauto

import org.junit.Assert.*
import org.junit.Test

class AppLinksTest {
    @Test fun onlyConfirmedNavigationWindows() {
        for (app in AppLinks.navigation) {
            assertTrue(AppLinks.canMirror(app, app, false, false))
            assertFalse(AppLinks.canMirror(app, app, true, false))
            assertFalse(AppLinks.canMirror(app, app, false, true))
            assertFalse(AppLinks.canMirror(null, app, false, false))
        }
        assertFalse(AppLinks.canMirror(AppLinks.MAPS, AppLinks.WAZE, false, false))
        assertFalse(AppLinks.canMirror("other", "other", false, false))
    }

    @Test fun spotifyRequests() {
        assertEquals("Road Trip", AppLinks.spotifyQuery("Road Trip on Spotify!", "another.player"))
        assertEquals("Road Trip", AppLinks.spotifyQuery("Road Trip", AppLinks.SPOTIFY))
        assertNull(AppLinks.spotifyQuery("Road Trip", "another.player"))
    }

    @Test fun touchGeometry() {
        fun tap(x: Float, y: Float, aw: Int = 400) = AppLinks.mapTap(x, y, 1000, 600, 400, 800, aw, 800)
        assertEquals(200f to 400f, tap(500f, 300f))
        assertNull(tap(300f, 300f))
        assertNull(tap(650f, 300f))
        assertNull(tap(Float.NaN, 10f))
        assertNull(tap(500f, 300f, 800))
        assertNull(AppLinks.mapTap(50f, 10f, 100, 200, 100, 50, 100, 50))
    }
}
