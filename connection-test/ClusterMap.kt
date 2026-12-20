package com.simoneluconi.betterauto.projection

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.simoneluconi.betterauto.car.CarState
import com.simoneluconi.betterauto.car.Viewport
import com.simoneluconi.betterauto.map.nav.Navigation
import com.simoneluconi.betterauto.settings.LauncherSettings
import com.simoneluconi.betterauto.ui.launcher.rememberNight
import com.simoneluconi.betterauto.ui.map.CarMap
import com.simoneluconi.betterauto.ui.map.CarMapState
import com.simoneluconi.betterauto.ui.map.ManeuverCard
import com.simoneluconi.betterauto.ui.theme.CarTheme

/** A second camera on the same route. No input, phone apps or media controls on the instrument panel. */
@Composable
internal fun ClusterMap(viewport: Viewport? = null) {
    val context = LocalContext.current
    val settings = remember { LauncherSettings.get(context) }
    val mode by settings.themeMode.collectAsStateWithLifecycle()
    val night by CarState.nightMode.collectAsStateWithLifecycle()
    val direction by settings.mapOrientation.collectAsStateWithLifecycle()
    val zoom by settings.mapZoom.collectAsStateWithLifecycle()
    val nav by Navigation.state.collectAsStateWithLifecycle()
    val camera = remember { CarMapState(zoom.level - 1, 0.0) }
    LaunchedEffect(zoom) { camera.setDefaultZoom(zoom.level - 1) }
    val bounds = with(LocalDensity.current) {
        if (viewport == null) Modifier.fillMaxSize() else Modifier
            .absoluteOffset(viewport.left.toDp(), viewport.top.toDp())
            .size(viewport.width.toDp(), viewport.height.toDp())
    }
    CarTheme(night = rememberNight(context, settings, mode, night), album = null) {
        Box(Modifier.fillMaxSize().background(Color.Black)) {
            BoxWithConstraints(bounds) {
                CarMap(camera, direction, false, Modifier.fillMaxSize(), corner = 0.dp, arrow = 42.dp, autoZoom = true)
                if (maxWidth >= 360.dp && maxHeight >= 210.dp) {
                    nav?.let { ManeuverCard(it, Modifier.padding(10.dp), compact = true) }
                }
                com.simoneluconi.betterauto.ui.map.MapAttribution(Modifier.align(androidx.compose.ui.Alignment.BottomStart).padding(6.dp))
            }
        }
    }
}

/** Test bench only. Production HUDs render navigation messages in their own layout. */
@Composable
internal fun ClusterPreview() {
    val nav by Navigation.state.collectAsStateWithLifecycle()
    val planning by Navigation.planning.collectAsStateWithLifecycle()
    val preview by Navigation.preview.collectAsStateWithLifecycle()
    Column(Modifier.fillMaxSize().background(Color.Black)) {
        Box(Modifier.weight(1f).fillMaxWidth()) { ClusterMap() }
        CarTheme(night = true, album = null) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(20.dp),
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                val current = nav
                val next = current?.next
                com.simoneluconi.betterauto.ui.CarLabel("HUD preview", 16.sp, Color.LightGray)
                if (current != null && next != null && !current.rerouting && !current.arrived) {
                    val units = com.simoneluconi.betterauto.ui.vehicle.rememberUnits()
                    com.simoneluconi.betterauto.ui.CarIcon(com.simoneluconi.betterauto.ui.map.iconOf(next.kind), Color.White, Modifier.size(42.dp))
                    com.simoneluconi.betterauto.ui.CarLabel(com.simoneluconi.betterauto.ui.map.distanceText(current.toNextM, units), 28.sp, Color.White)
                    com.simoneluconi.betterauto.ui.CarLabel(next.street ?: next.instruction, 21.sp, Color.White, Modifier.weight(1f))
                } else {
                    val status = when {
                        current?.arrived == true -> "Arrived"
                        current?.rerouting == true -> "Rerouting"
                        preview != null -> "Route ready"
                        planning != null -> planning.toString().lowercase().replace('_', ' ')
                        else -> "Waiting for guidance"
                    }
                    com.simoneluconi.betterauto.ui.CarLabel(status, 18.sp, Color.White)
                }
            }
        }
    }
}
