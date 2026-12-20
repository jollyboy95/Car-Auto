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
                CarLabel("CarAuto · Waze test", 22.sp, Color.White)
                NavigationShareControls()
            }
        } }
    }
}

class WazeDashboard : ComponentActivity() {
    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        if (Build.HARDWARE != "ranchu" || display?.displayId == 0) { finish(); return }
        window.addFlags(android.view.WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE)
        setContent { CarTheme(true, null) {
            val sharing by NavigationShare.active.collectAsState()
            val enabled by MapTouch.available.collectAsState()
            val target by NavigationShare.touchTarget.collectAsState()
            Row(Modifier.fillMaxSize().background(Color(0xff101827)).systemBarsPadding()) {
                Column(Modifier.width(215.dp).fillMaxHeight().padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    CarLabel("CarAuto", 30.sp, Color.White)
                    CarLabel("Waze · Mac preview", 17.sp, Color.White)
                    CarLabel(if (!sharing) "Choose Waze on the phone display" else if (enabled && target == AppLinks.WAZE) "Parked taps enabled" else "View only", 16.sp, Color(0xff87dfcd), maxLines = 5)
                    if (sharing) {
                        if (enabled) PillButton(if (target == null) "Enable Waze taps" else "Disable taps", false) {
                            NavigationShare.touchTarget.value = if (target == null) AppLinks.WAZE else null
                        }
                        PillButton("Stop sharing", false) { NavigationShare.stop() }
                    }
                }
                if (sharing) SharedNavigation(Modifier.weight(1f).fillMaxHeight())
            }
        } }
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
