package com.simoneluconi.betterauto

import android.content.Context
import android.graphics.SurfaceTexture
import android.view.Surface
import android.view.TextureView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.simoneluconi.betterauto.car.CarMotion
import com.simoneluconi.betterauto.car.CarMotionState
import com.simoneluconi.betterauto.media.NowPlaying
import com.simoneluconi.betterauto.ui.CarLabel
import com.simoneluconi.betterauto.ui.theme.LocalCarColors
import kotlinx.coroutines.flow.MutableStateFlow

@Composable
internal fun ReceiverScreen(standalone: Boolean = false, exit: () -> Unit) {
    val activity = androidx.activity.compose.LocalActivity.current
    val context = LocalContext.current.applicationContext
    val colors = LocalCarColors.current
    val initial = "Start the head unit server in Android Auto developer settings, then connect."
    val state = remember { MutableStateFlow(initial to false) }
    val current by state.collectAsStateWithLifecycle()
    val (status, connected) = current
    val motion by CarMotionState.state.collectAsStateWithLifecycle()
    val vehicle by com.simoneluconi.betterauto.car.VehicleData.snapshot.collectAsStateWithLifecycle()
    val parked = motion == CarMotion.STANDING || (standalone && !vehicle.connected && motion == CarMotion.UNKNOWN)
    val prefs = remember { context.getSharedPreferences("receiver", Context.MODE_PRIVATE) }
    var alias by remember { mutableStateOf(prefs.getString("clientAlias", null)) }
    var split by remember { mutableStateOf(prefs.getBoolean("localSplit", true)) }
    var surface by remember { mutableStateOf<Surface?>(null) }
    var receiver by remember { mutableStateOf<LocalHeadUnit?>(null) }
    val generation = remember { java.util.concurrent.atomic.AtomicLong() }
    val owner = LocalLifecycleOwner.current
    fun stop() {
        generation.incrementAndGet()
        receiver?.close()
        receiver = null
        state.value = "Disconnected" to false
    }
    DisposableEffect(owner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) stop()
        }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer); stop() }
    }
    Column(Modifier.fillMaxSize().background(colors.bg).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CarLabel("Virtual head unit", 20.sp, colors.text, Modifier.weight(1f))
            if (standalone && !connected && parked && activity != null) {
                PillButton(if (alias == null) "Certificate" else "Clear cert", false) {
                    if (alias != null) {
                        prefs.edit().remove("clientAlias").apply()
                        alias = null
                        state.value = "Using development certificate" to false
                    } else {
                        android.security.KeyChain.choosePrivateKeyAlias(activity, { selected ->
                            if (selected != null) activity.runOnUiThread {
                                prefs.edit().putString("clientAlias", selected).apply()
                                alias = selected
                                state.value = "Receiver certificate selected. Connect to test." to false
                            }
                        }, arrayOf("RSA", "EC"), null, "127.0.0.1", 5277, null)
                    }
                }
            }
            PillButton(if (split) "Full width" else "Split", false) {
                split = !split
                prefs.edit().putBoolean("localSplit", split).apply()
            }
            PillButton(if (!connected) "Connect" else "Disconnect", true) {
                if (connected) stop()
                else if (parked) surface?.let { output ->
                    receiver?.close()
                    val id = generation.incrementAndGet()
                    state.value = "Connecting" to true
                    val session = LocalHeadUnit(context, output, alias) { text, running ->
                        if (generation.get() == id) state.value = text to running
                    }
                    receiver = session
                    session.start()
                } else state.value = "Connect while parked" to false
            }
            PillButton("Exit", false) { stop(); exit() }
        }
        Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(Modifier.weight(1f).fillMaxHeight().background(Color.Black), contentAlignment = Alignment.Center) {
                AndroidView(factory = { ctx ->
                    TextureView(ctx).apply {
                        surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                            override fun onSurfaceTextureAvailable(t: SurfaceTexture, w: Int, h: Int) {
                                surface = Surface(t)
                            }
                            override fun onSurfaceTextureSizeChanged(t: SurfaceTexture, w: Int, h: Int) = Unit
                            override fun onSurfaceTextureUpdated(t: SurfaceTexture) = Unit
                            override fun onSurfaceTextureDestroyed(t: SurfaceTexture): Boolean {
                                stop()
                                surface?.release()
                                surface = null
                                return true
                            }
                        }

                    }
                }, update = { view ->
                    view.setOnTouchListener { v, e ->
                        val start = v.tag as? android.graphics.PointF
                        val moved = start == null || kotlin.math.hypot(e.x - start.x, e.y - start.y) >
                            android.view.ViewConfiguration.get(v.context).scaledTouchSlop
                        when {
                            !parked || !connected || e.pointerCount != 1 -> v.tag = null
                            e.actionMasked == android.view.MotionEvent.ACTION_DOWN -> v.tag = android.graphics.PointF(e.x, e.y)
                            e.actionMasked == android.view.MotionEvent.ACTION_MOVE -> if (moved) v.tag = null
                            e.actionMasked == android.view.MotionEvent.ACTION_UP -> {
                                if (!moved && e.eventTime - e.downTime < 500 && v.width > 0 && v.height > 0)
                                    receiver?.tap((e.x * 800 / v.width).toInt(), (e.y * 480 / v.height).toInt())
                                v.tag = null
                            }
                            else -> v.tag = null
                        }
                        true
                    }
                }, modifier = Modifier.aspectRatio(800f / 480f))
                if (status != "Video connected") CarLabel(status, 19.sp, Color.White, Modifier.padding(20.dp), maxLines = 5)
            }
            if (split) Column(Modifier.fillMaxHeight().weight(0.42f).background(colors.surface).padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically)) {
                val track by NowPlaying.track.collectAsStateWithLifecycle()
                CarLabel("Now playing", 16.sp, colors.text2)
                CarLabel(track?.title ?: "No active player", 21.sp, colors.text, maxLines = 2)
                track?.let {
                    CarLabel(it.artist, 15.sp, colors.text2)
                    PillButton(if (it.playing) "Pause" else "Play", true) { NowPlaying.playPause() }
                    PillButton("Next", false) { NowPlaying.next() }
                }
            }
        }
        CarLabel(if (parked) "Experimental · Local server on port 5277 · Video and taps only" else "View only · Park to use touch", 15.sp, colors.text2)
    }
}
