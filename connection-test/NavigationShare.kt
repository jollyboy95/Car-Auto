package com.simoneluconi.betterauto

import android.app.Activity
import android.app.AppOpsManager
import android.content.Context
import android.content.Intent
import android.graphics.SurfaceTexture
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.*
import android.view.Surface
import android.view.TextureView
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.simoneluconi.betterauto.settings.LauncherSettings
import com.simoneluconi.betterauto.settings.Section
import com.simoneluconi.betterauto.ui.CarLabel
import com.simoneluconi.betterauto.ui.theme.LocalCarColors
import kotlinx.coroutines.flow.MutableStateFlow

// All lifecycle and surface operations run on the main looper. A grant is used once.
internal object NavigationShare {
    const val ACTION = "com.carauto.connectiontest.SHARE_NAVIGATION"
    val connection = MutableStateFlow(0L)
    val touchTarget = MutableStateFlow<String?>(null)
    var visible = false
    var captureWidth = 0
    var captureHeight = 0
    val active = MutableStateFlow(false)
    private var projection: MediaProjection? = null
    private var display: VirtualDisplay? = null
    private var output: Surface? = null
    private var density = 160
    private var width = 0
    private var height = 0

    fun stop() {
        val old = projection
        projection = null
        touchTarget.value = null
        visible = false
        captureWidth = 0
        captureHeight = 0
        active.value = false
        runCatching { display?.release() }
        display = null
        output = null
        runCatching { old?.stop() }
    }

    fun disconnect() {
        connection.value = 0L
        stop()
    }

    fun start(context: Context, grant: Intent) {
        stop()
        val manager = context.getSystemService(MediaProjectionManager::class.java)
        val token = manager.getMediaProjection(Activity.RESULT_OK, grant) ?: error("No share grant")
        projection = token
        density = context.resources.displayMetrics.densityDpi
        token.registerCallback(object : MediaProjection.Callback() {
            override fun onCapturedContentVisibilityChanged(isVisible: Boolean) {
                if (projection === token) visible = isVisible
            }
            override fun onCapturedContentResize(width: Int, height: Int) {
                if (projection === token) {
                    captureWidth = width
                    captureHeight = height
                }
            }
            override fun onStop() { if (projection === token) stop() }
        }, Handler(Looper.getMainLooper()))
        active.value = true
        LauncherSettings.get(context).setSection(Section.MAP)
    }

    fun attach(context: Context, surface: Surface, w: Int, h: Int) {
        val token = projection ?: return
        if (w <= 0 || h <= 0) return
        runCatching {
            val current = display
            if (current == null) {
                display = token.createVirtualDisplay("CarAuto navigation", w, h, density,
                    DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR, surface, null, null)
                    ?: error("No display")
            } else {
                if (w != width || h != height) current.resize(w, h, density)
                current.surface = surface
            }
            width = w
            height = h
            output = surface
        }.onFailure {
            stop()
            Toast.makeText(context, "Sharing stopped. Select one navigation app and try again.", Toast.LENGTH_LONG).show()
        }
    }

    fun detach(surface: Surface?) {
        if (surface != null && output === surface) {
            output = null
            runCatching { display?.surface = null }.onFailure { stop() }
        }
    }
}

@Composable
internal fun NavigationShareControls() {
    if (Build.VERSION.SDK_INT < 34) return
    val context = LocalContext.current
    val connection by NavigationShare.connection.collectAsStateWithLifecycle()
    val sharing by NavigationShare.active.collectAsStateWithLifecycle()
    var requested by remember { mutableLongStateOf(0L) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val grant = result.data
        if (result.resultCode == Activity.RESULT_OK && grant != null && requested != 0L && requested == NavigationShare.connection.value) {
            val command = Intent(context, AapService::class.java).setAction(NavigationShare.ACTION)
                .putExtra("connection", requested).putExtra(AapService.EXTRA_RESULT_DATA, grant)
            runCatching { context.startService(command) }.onFailure {
                Toast.makeText(context, "Reconnect the car and try again.", Toast.LENGTH_LONG).show()
            }
        }
        requested = 0L
    }
    if (connection == 0L) return
    val enabled by MapTouch.available.collectAsStateWithLifecycle()
    val target by NavigationShare.touchTarget.collectAsStateWithLifecycle()
    if (!enabled) {
        CarLabel("Optional parked taps require Accessibility access to inspect active windows and send gestures. CarAuto checks app identity and bounds without reading screen text. Sharing also works view-only.", 15.sp, LocalCarColors.current.text2, maxLines = 8)
        PillButton("Open Accessibility settings", false, Modifier.fillMaxWidth()) {
            runCatching { context.startActivity(Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
        }
    }
    if (sharing) {
        if (enabled) {
            CarLabel("For parked taps, choose the same app you shared, then return to it on the phone. Only use single-app sharing.", 16.sp, LocalCarColors.current.text, maxLines = 5)
            AppLinks.navigation.forEach { pkg ->
                val launch = context.packageManager.getLaunchIntentForPackage(pkg)
                if (launch != null) {
                    val name = if (pkg == AppLinks.MAPS) "Google Maps" else "Waze"
                    PillButton(if (target == pkg) "Turn off $name taps" else "Enable $name taps", false, Modifier.fillMaxWidth()) {
                        NavigationShare.touchTarget.value = if (target == pkg) null else pkg
                        if (NavigationShare.touchTarget.value != null) runCatching { context.startActivity(launch) }
                    }
                }
            }
        }
        PillButton("Stop sharing navigation", false, Modifier.fillMaxWidth()) { NavigationShare.stop() }
        return
    }
    CarLabel("While parked, choose One app and select Google Maps or Waze. Cancel if only Entire screen is offered. Entire screen exposes messages and other apps to the car. Sharing can interrupt car audio.", 16.sp, LocalCarColors.current.text, maxLines = 8)
    PillButton("Share navigation without Shizuku", true, Modifier.fillMaxWidth()) {
        val preapproved = runCatching {
            context.getSystemService(AppOpsManager::class.java).unsafeCheckOpNoThrow(
                "android:project_media", Process.myUid(), context.packageName) == AppOpsManager.MODE_ALLOWED
        }.getOrDefault(true)
        if (preapproved) {
            Toast.makeText(context, "Disable automatic screen capture approval to select one app.", Toast.LENGTH_LONG).show()
        } else {
            requested = connection
            runCatching {
                picker.launch(context.getSystemService(MediaProjectionManager::class.java).createScreenCaptureIntent())
            }.onFailure {
                requested = 0L
                Toast.makeText(context, "Screen sharing is unavailable on this phone.", Toast.LENGTH_LONG).show()
            }
        }
    }
}

@Composable
internal fun SharedNavigation(modifier: Modifier) {
    Column(modifier.background(Color.Black)) {
        AndroidView(factory = { context ->
            TextureView(context).apply {
                setOnTouchListener { view, event ->
                    if (NavigationShare.touchTarget.value == null) return@setOnTouchListener false
                    when (event.actionMasked) {
                        android.view.MotionEvent.ACTION_DOWN -> view.tag = event.x to event.y
                        android.view.MotionEvent.ACTION_MOVE -> {
                            val start = view.tag as? Pair<*, *>
                            if (start != null && kotlin.math.hypot(event.x - (start.first as Float), event.y - (start.second as Float)) > 15f) view.tag = null
                        }
                        android.view.MotionEvent.ACTION_UP -> {
                            if (view.tag != null && event.eventTime - event.downTime < 500) {
                                MapTouch.tap(event.x, event.y, view.width, view.height)
                            }
                            view.tag = null
                        }
                        else -> view.tag = null
                    }
                    true
                }
                surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                    private var surface: Surface? = null
                    override fun onSurfaceTextureAvailable(texture: SurfaceTexture, w: Int, h: Int) {
                        surface = Surface(texture).also { NavigationShare.attach(context, it, w, h) }
                    }
                    override fun onSurfaceTextureSizeChanged(texture: SurfaceTexture, w: Int, h: Int) {
                        surface?.let { NavigationShare.attach(context, it, w, h) }
                    }
                    override fun onSurfaceTextureDestroyed(texture: SurfaceTexture): Boolean {
                        NavigationShare.detach(surface)
                        surface?.release()
                        surface = null
                        return true
                    }
                    override fun onSurfaceTextureUpdated(texture: SurfaceTexture) = Unit
                }
            }
        }, modifier = Modifier.fillMaxWidth().weight(1f))
        SpotifyBar()
        val target by NavigationShare.touchTarget.collectAsStateWithLifecycle()
        val motion by com.simoneluconi.betterauto.car.CarMotionState.state.collectAsStateWithLifecycle()
        CarLabel(if (target != null && motion == com.simoneluconi.betterauto.car.CarMotion.STANDING) "Parked taps · Keep the shared map open on your phone" else "Phone sharing · View only", 15.sp, Color.White, Modifier.padding(8.dp))
    }
}
