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
}
