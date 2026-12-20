package com.simoneluconi.betterauto.ui.apps

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.simoneluconi.betterauto.AppLinks
import com.simoneluconi.betterauto.car.CarMotion
import com.simoneluconi.betterauto.car.CarMotionState
import com.simoneluconi.betterauto.media.MediaApps
import com.simoneluconi.betterauto.projection.PhoneAppDisplay
import com.simoneluconi.betterauto.settings.LauncherSettings
import com.simoneluconi.betterauto.settings.Section
import com.simoneluconi.betterauto.ui.CarLabel
import com.simoneluconi.betterauto.ui.theme.LocalCarColors

@Composable
internal fun PhoneNavigation(settings: LauncherSettings, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val colors = LocalCarColors.current
    val sharing by com.simoneluconi.betterauto.NavigationShare.active.collectAsStateWithLifecycle()
    val section by settings.section.collectAsStateWithLifecycle()
    if (sharing) {
        if (section == Section.MAP) com.simoneluconi.betterauto.NavigationDashboard(modifier)
        else Box(modifier, contentAlignment = androidx.compose.ui.Alignment.Center) {
            AppTile("Show shared navigation", true, icon = {}) { settings.setSection(Section.MAP) }
        }
        return
    }
    var receiver by remember { mutableStateOf(false) }
    if (section == Section.MAP && receiver) {
        com.simoneluconi.betterauto.ReceiverScreen { receiver = false }
        return
    }
    val motion by CarMotionState.state.collectAsStateWithLifecycle()
    val emulator = android.os.Build.HARDWARE in setOf("ranchu", "goldfish")
    val apps = remember(context) {
        AppLinks.navigation.filter { context.packageManager.getLaunchIntentForPackage(it) != null }
            .mapNotNull { MediaApps.info(context, it) }
    }
    val ready = PhoneAppDisplay.supported(context)
    val message = when {
        apps.isEmpty() -> "Install Google Maps or Waze on your phone."
        emulator -> "Mac preview opens the installed app on the emulator. Use Back to return."
        android.os.Build.VERSION.SDK_INT < 34 -> "Phone navigation sharing requires Android 14 or newer."
        !ready -> "On Android 14+, open CarAuto on your phone and tap Share navigation while parked. Choose one app only."
        motion != CarMotion.STANDING -> "Choose your navigation app while parked."
        else -> "Start your route while parked. The map becomes read-only when moving."
    }
    Column(modifier.background(colors.surface, RoundedCornerShape(24.dp)).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp, androidx.compose.ui.Alignment.CenterVertically)) {
        CarLabel("Navigation", 23.sp, colors.text)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            apps.forEachIndexed { index, app ->
                Box(Modifier.weight(1f)) {
                    AppTile(if (app.packageName == AppLinks.MAPS) "Google Maps" else "Waze", index == 0,
                        icon = { AppIcon(app.icon, phone = false, size = 48) }) { knob ->
                        if (emulator) {
                            context.packageManager.getLaunchIntentForPackage(app.packageName)?.let {
                                runCatching { context.startActivity(it) }
                            }
                        } else if (PhoneAppDisplay.supported(context) && CarMotionState.state.value == CarMotion.STANDING) {
                            PhoneAppOpening.takeKnob = knob
                            PhoneAppDisplay.open(app.packageName)
                            settings.setSection(Section.PHONE_APP)
                        }
                    }
                }
            }
        }
        if (section == Section.MAP) {
            com.simoneluconi.betterauto.PillButton("Virtual head unit · Test", false, Modifier.fillMaxWidth()) { receiver = true }
        }
        CarLabel(message, 16.sp, colors.text2, maxLines = 4)
    }
}
