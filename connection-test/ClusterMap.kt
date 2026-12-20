package com.simoneluconi.betterauto.projection

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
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
