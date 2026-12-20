package com.simoneluconi.betterauto

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.simoneluconi.betterauto.media.NowPlaying
import com.simoneluconi.betterauto.ui.CarLabel
import com.simoneluconi.betterauto.ui.theme.LocalCarColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal object CarAppHost {
    const val TEMPLATE = "androidx.car.app.CarAppService"
    const val MEDIA = "android.media.browse.MediaBrowserService"
    fun discover(context: Context): List<String> {
        val pm = context.packageManager
        fun exposed(pkg: String, action: String) =
            pm.queryIntentServices(Intent(action).setPackage(pkg), 0).any {
                val info = it.serviceInfo
                info.exported && info.enabled && (info.permission == null ||
                    context.checkSelfPermission(info.permission) == PackageManager.PERMISSION_GRANTED)
            }
        return (AppLinks.navigation + AppLinks.SPOTIFY).mapNotNull { pkg ->
            if (pm.getLaunchIntentForPackage(pkg) == null) return@mapNotNull null
            val name = when (pkg) {
                AppLinks.MAPS -> "Google Maps"
                AppLinks.WAZE -> "Waze"
                else -> "Spotify"
            }
            val routes = buildList {
                if (exposed(pkg, TEMPLATE)) add("car service advertised")
                if (exposed(pkg, MEDIA)) add("media browser advertised")
                if (pkg in AppLinks.navigation) add("phone sharing")
                if (pkg == AppLinks.SPOTIFY) add("media session")
            }
            "$name · " + routes.joinToString(", ")
        }
    }
}

@Composable
internal fun HostStatus() {
    val context = LocalContext.current
    val colors = LocalCarColors.current
    val apps by produceState<List<String>?>(null, context) {
        value = withContext(Dispatchers.IO) { CarAppHost.discover(context) }
    }
    val scope = rememberCoroutineScope()
    var checking by remember { mutableStateOf(false) }
    var reports by remember { mutableStateOf(emptyList<String>()) }
    CarLabel("Car app connections", 20.sp, colors.text)
    apps?.let { list ->
        if (list.isEmpty()) CarLabel("Install Google Maps, Waze or Spotify on this phone.", 16.sp, colors.text2)
        list.forEach { CarLabel(it, 16.sp, colors.text2, maxLines = 3) }
        if (context.packageManager.getLaunchIntentForPackage(AppLinks.MAPS) != null) {
            PillButton(if (checking) "Checking Maps…" else "Check direct Google Maps access", false, Modifier.fillMaxWidth()) {
                if (!checking) scope.launch {
                    checking = true
                    reports = emptyList()
                    try {
                        MapsConnection.check(context) { reports = reports + it }
                    } finally {
                        checking = false
                    }
                }
            }
            if (reports.isNotEmpty()) {
                reports.forEach { CarLabel(it, 15.sp, colors.text, maxLines = 2) }
                CarLabel("This checks connections only. A response does not grant access to maps or guidance.", 15.sp, colors.text2, maxLines = 3)
            }
        }
    }
}

@Composable
internal fun SpotifyBar() {
    val track by NowPlaying.track.collectAsStateWithLifecycle()
    val current = track?.takeIf { it.packageName == AppLinks.SPOTIFY } ?: return
    Row(Modifier.fillMaxWidth().padding(4.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        CarLabel(current.title.ifBlank { "Spotify" }, 16.sp, androidx.compose.ui.graphics.Color.White, Modifier.weight(1f))
        PillButton("Previous", false) { NowPlaying.spotifyControl("previous") }
        PillButton(if (current.playing) "Pause" else "Play", true) {
            NowPlaying.spotifyControl(if (current.playing) "pause" else "play")
        }
        PillButton("Next", false) { NowPlaying.spotifyControl("next") }
    }
}
