package com.simoneluconi.betterauto

import org.junit.Assert.*
import org.junit.Test

class AppLinksTest {
    @Test fun directionsIgnoreCameraAndOrigin() {
        assertEquals("Sydney Opera House", AppLinks.directions("https://www.google.com.au/maps/dir/Town+Hall/Sydney+Opera+House/@-33.87,151.20,14z/data=!3d1.23!4d4.56"))
        assertEquals("-33.8571,151.2152", AppLinks.directions("https://maps.google.com/maps/dir/?api=1&origin=1,2&destination=-33.8571%2C151.2152"))
        assertEquals("Circular Quay", AppLinks.directions("https://maps.google.com/?saddr=Town+Hall&daddr=Circular%20Quay"))
        assertNull(AppLinks.directions("https://www.google.com/maps/place/Sydney"))
        assertNull(AppLinks.directions("https://google.com.example.com/maps/dir/a/b"))
    }

    @Test fun spotifyRequests() {
        assertEquals("Road Trip", AppLinks.spotifyQuery("Road Trip on Spotify!", "another.player"))
        assertEquals("Road Trip", AppLinks.spotifyQuery("Road Trip", AppLinks.SPOTIFY))
        assertNull(AppLinks.spotifyQuery("Road Trip", "another.player"))
    }
}
