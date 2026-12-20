package com.simoneluconi.betterauto

import android.content.ComponentName
import android.content.Context
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.simoneluconi.betterauto.car.*
import com.simoneluconi.betterauto.media.MediaListenerService
import com.simoneluconi.betterauto.settings.LauncherSettings
import com.simoneluconi.betterauto.ui.CarLabel
import com.simoneluconi.betterauto.ui.theme.LocalCarColors

// The emulator harness can opt into its own test session. Production always uses Spotify.
internal val LocalAudioTest = staticCompositionLocalOf<(@Composable () -> Unit)?> { null }
internal val LocalTestSession = compositionLocalOf { false }

@Composable
internal fun NavigationDashboard(modifier: Modifier) {
    val context = LocalContext.current
    val colors = LocalCarColors.current
    val settings = remember { LauncherSettings.get(context) }
    val palette by settings.carPalette.collectAsStateWithLifecycle()
    val motion by CarMotionState.state.collectAsStateWithLifecycle()
    val target by NavigationShare.touchTarget.collectAsStateWithLifecycle()
    val enabled by MapTouch.available.collectAsStateWithLifecycle()
    val prefs = remember { context.getSharedPreferences("navigation_panel", Context.MODE_PRIVATE) }
    var layout by remember { mutableIntStateOf(prefs.getInt("layout", 0).coerceIn(0, 2)) }
    val parked = motion == CarMotion.STANDING
    val preview = LocalAudioTest.current
    Column(modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        BoxWithConstraints(Modifier.fillMaxWidth().weight(1f)) {
            val stacked = layout == 2 || maxWidth < 740.dp
            val mediaWidth = if (stacked) maxWidth else (maxWidth * .31f).coerceIn(285.dp, 390.dp)
            val mediaHeight = if (stacked) 102.dp else maxHeight
            val left = !stacked && layout == 1
            val inset = if (stacked) 0.dp else mediaWidth + 12.dp
            SharedNavigation(Modifier.fillMaxSize().padding(
                start = if (left) inset else 0.dp, end = if (left) 0.dp else inset,
                bottom = if (stacked) mediaHeight + 10.dp else 0.dp
            ).clip(RoundedCornerShape(22.dp)))
            Box(Modifier.align(if (stacked) Alignment.BottomCenter else if (left) Alignment.CenterStart else Alignment.CenterEnd)
                .size(mediaWidth, mediaHeight).clip(RoundedCornerShape(22.dp)).background(colors.surface)) {
                SessionPanel(stacked)
            }
        }
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (parked) {
                PillButton("Theme · $palette", false) {
                    val names = listOf("Classic", "Lagoon", "Violet")
                    settings.choosePalette(names[(names.indexOf(palette) + 1) % names.size])
                }
                PillButton(listOf("Music right", "Music left", "Music below")[layout], false) {
                    layout = (layout + 1) % 3
                    prefs.edit().putInt("layout", layout).apply()
                }
                if (preview != null && enabled) PillButton(if (target == null) "Enable Waze taps" else "Disable taps", false) {
                    NavigationShare.touchTarget.value = if (target == null) AppLinks.WAZE else null
                }
                preview?.invoke()
            }
            CarLabel(if (parked && enabled && target != null) "Parked taps" else "View only", 16.sp, colors.text2)
            PillButton("Stop sharing", false) { NavigationShare.stop() }
        }
    }
}

@Composable
private fun SessionPanel(compact: Boolean) {
    val context = LocalContext.current
    val test = LocalTestSession.current
    val pkg = if (test) context.packageName else AppLinks.SPOTIFY
    val colors = LocalCarColors.current
    var controller by remember(pkg) { mutableStateOf<MediaController?>(null) }
    var playback by remember(pkg) { mutableStateOf<PlaybackState?>(null) }
    var metadata by remember(pkg) { mutableStateOf<MediaMetadata?>(null) }
    var access by remember { mutableStateOf(false) }
    DisposableEffect(pkg, context) {
        val manager = context.getSystemService(MediaSessionManager::class.java)
        val listener = ComponentName(context, MediaListenerService::class.java)
        val callback = object : MediaController.Callback() {
            override fun onPlaybackStateChanged(state: PlaybackState?) { playback = state }
            override fun onMetadataChanged(data: MediaMetadata?) { metadata = data }
            override fun onSessionDestroyed() { controller = null; playback = null; metadata = null }
        }
        fun update(items: List<MediaController>?) {
            controller?.unregisterCallback(callback)
            controller = items.orEmpty().firstOrNull { it.packageName == pkg }
            controller?.registerCallback(callback)
            playback = controller?.playbackState
            metadata = controller?.metadata
        }
        val changes = MediaSessionManager.OnActiveSessionsChangedListener { update(it) }
        try {
            manager.addOnActiveSessionsChangedListener(changes, listener)
            update(manager.getActiveSessions(listener))
            access = true
        } catch (_: SecurityException) { access = false; update(null) }
        onDispose {
            controller?.unregisterCallback(callback)
            manager.removeOnActiveSessionsChangedListener(changes)
        }
    }
    val installed = remember(pkg) { context.packageManager.getLaunchIntentForPackage(pkg) != null } || controller != null
    val error = playback?.state == PlaybackState.STATE_ERROR
    val title = when {
        test && controller == null -> "Preparing local audio"
        !installed -> "Install Spotify on your phone"
        !access -> "Allow notification access on your phone"
        error -> AppLinks.spotifyError(playback?.errorMessage?.toString())
        else -> metadata?.getString(MediaMetadata.METADATA_KEY_TITLE)?.takeIf { it.isNotBlank() }
            ?: "Start music in Spotify on your phone"
    }
    val artist = metadata?.getString(MediaMetadata.METADATA_KEY_ARTIST).orEmpty()
    val art = metadata?.description?.iconBitmap
    val playing = playback?.state == PlaybackState.STATE_PLAYING
    val actions = playback?.actions ?: 0L
    val ready = controller != null && !error && access && playback != null
    @Composable fun details(mod: Modifier) {
        Column(mod, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                val icon = remember(pkg) { runCatching { context.packageManager.getApplicationIcon(pkg) }.getOrNull() }
                if (icon != null) androidx.compose.ui.viewinterop.AndroidView(
                    factory = { android.widget.ImageView(it) }, update = { it.setImageDrawable(icon) }, modifier = Modifier.size(28.dp))
                CarLabel(if (test) "Local audio test" else "Spotify", 19.sp, colors.focus)
            }
            if (!compact && art != null && !art.isRecycled) Image(art.asImageBitmap(), null,
                Modifier.fillMaxWidth().heightIn(max = 144.dp).clip(RoundedCornerShape(14.dp)))
            CarLabel(title, if (compact) 18.sp else 23.sp, colors.text, maxLines = if (compact) 1 else 3)
            if (!compact && artist.isNotBlank()) CarLabel(artist, 17.sp, colors.text2)
        }
    }
    @Composable fun controls() {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            fun send(action: String) {
                val controls = controller?.transportControls ?: return
                runCatching { when (action) {
                    "Prev" -> controls.skipToPrevious()
                    "Next" -> controls.skipToNext()
                    "Pause" -> controls.pause()
                    else -> controls.play()
                } }
            }
            listOf("Prev" to PlaybackState.ACTION_SKIP_TO_PREVIOUS,
                (if (playing) "Pause" else "Play") to (PlaybackState.ACTION_PLAY_PAUSE or
                    if (playing) PlaybackState.ACTION_PAUSE else PlaybackState.ACTION_PLAY),
                "Next" to PlaybackState.ACTION_SKIP_TO_NEXT).forEach { (name, flag) ->
                val available = ready && (actions and flag) != 0L
                Box(Modifier.width(78.dp).height(52.dp).clip(RoundedCornerShape(26.dp))
                    .background(colors.surface2).clickable(enabled = available) { send(name) }, contentAlignment = Alignment.Center) {
                    CarLabel(name, 16.sp, if (available) colors.focus else colors.text2.copy(alpha = .6f))
                }
            }
        }
    }
    if (compact) Row(Modifier.fillMaxSize().padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
        details(Modifier.weight(1f)); controls()
    } else Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally) {
        details(Modifier.fillMaxWidth().weight(1f, fill = false).verticalScroll(rememberScrollState()))
        controls()
    }
}
