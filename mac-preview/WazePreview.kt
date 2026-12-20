package com.simoneluconi.betterauto

import android.app.*
import android.content.Intent
import android.hardware.display.DisplayManager
import android.os.*
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.*
import com.simoneluconi.betterauto.car.*
import com.simoneluconi.betterauto.ui.CarLabel
import com.simoneluconi.betterauto.ui.theme.CarTheme

// Compiled only into the separate emulator package. No vehicle connection is created.
class WazePreview : ComponentActivity() {
    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        if (Build.HARDWARE != "ranchu" || Build.VERSION.SDK_INT < 34) { finish(); return }
        val screen = getSystemService(DisplayManager::class.java).displays.firstOrNull {
            it.name == "Emulator 2D Display"
        } ?: run { finish(); return }
        NavigationShare.connection.value = SystemClock.elapsedRealtimeNanos()
        CarMotionState.pretend.value = CarMotion.STANDING
        startActivity(Intent(this, WazeDashboard::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            ActivityOptions.makeBasic().setLaunchDisplayId(screen.displayId).toBundle())
        setContent { CarTheme(true, null) {
            Column(Modifier.fillMaxSize().background(Color.Black).systemBarsPadding()
                .verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                CarLabel("CarAuto · Dashboard", 22.sp, Color.White)
                NavigationShareControls()
                PillButton("Open Spotify", false, Modifier.fillMaxWidth()) {
                    packageManager.getLaunchIntentForPackage(AppLinks.SPOTIFY)?.let { startActivity(it) }
                }
                PillButton("Media access", false, Modifier.fillMaxWidth()) {
                    startActivity(Intent(android.provider.Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                }
            }
        } }
    }
}

class WazeDashboard : ComponentActivity() {
    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        if (Build.HARDWARE != "ranchu" || display?.displayId == 0) { finish(); return }
        window.addFlags(android.view.WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE)
        val settings = com.simoneluconi.betterauto.settings.LauncherSettings.get(this)
        settings.setSection(com.simoneluconi.betterauto.settings.Section.MAP)
        setContent {
            val sharing by NavigationShare.active.collectAsState()
            var test by remember { mutableStateOf(false) }
            LaunchedEffect(sharing) {
                if (sharing) settings.setSection(com.simoneluconi.betterauto.settings.Section.MAP)
                else test = false
            }
            DisposableEffect(test) {
                val sample = if (test) PreviewAudio(this@WazeDashboard) else null
                onDispose { sample?.close() }
            }
            CompositionLocalProvider(LocalTestSession provides test, LocalAudioTest provides {
                PillButton(if (test) "Spotify" else "Test audio", false) { test = !test }
            }) {
                com.simoneluconi.betterauto.ui.launcher.LauncherRoot(Modifier.systemBarsPadding())
            }
        }
    }
    override fun onStart() {
        super.onStart()
        com.simoneluconi.betterauto.media.NowPlaying.acquire(this)
    }
    override fun onStop() {
        com.simoneluconi.betterauto.media.NowPlaying.release()
        super.onStop()
    }
    override fun onDestroy() {
        if (!isChangingConfigurations) {
            NavigationShare.disconnect()
            CarMotionState.pretend.value = null
        }
        super.onDestroy()
    }
}

class PreviewShareService : android.app.Service() {
    override fun onBind(intent: Intent?) = null
    override fun onStartCommand(intent: Intent?, flags: Int, id: Int): Int {
        val grant = intent?.getParcelableExtra(AapService.EXTRA_RESULT_DATA, Intent::class.java)
        if (Build.HARDWARE != "ranchu" || grant == null || NavigationShare.connection.value == 0L ||
            intent.getLongExtra("connection", 0) != NavigationShare.connection.value) {
            stopSelf(); return START_NOT_STICKY
        }
        val channel = "preview"
        getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(channel, "CarAuto preview", NotificationManager.IMPORTANCE_LOW))
        startForeground(11, Notification.Builder(this, channel).setSmallIcon(android.R.drawable.ic_menu_mapmode)
            .setContentTitle("CarAuto navigation preview").build())
        runCatching { NavigationShare.start(this, grant) }.onFailure { NavigationShare.stop() }
        return START_NOT_STICKY
    }
    override fun onDestroy() { NavigationShare.stop(); super.onDestroy() }
}
