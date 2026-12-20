package com.simoneluconi.betterauto.projection

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.simoneluconi.betterauto.AppLinks
import com.simoneluconi.betterauto.car.Viewport
import com.simoneluconi.betterauto.ui.theme.CarTheme
import com.simoneluconi.betterauto.ui.CarLabel

@Composable
internal fun ClusterMap(viewport: Viewport? = null) {
    val bounds = with(LocalDensity.current) {
        if (viewport == null) Modifier.fillMaxSize() else Modifier
            .absoluteOffset(viewport.left.toDp(), viewport.top.toDp())
            .size(viewport.width.toDp(), viewport.height.toDp())
    }
    CarTheme(night = true, album = null) {
        Box(Modifier.fillMaxSize().background(Color.Black)) {
            Box(bounds, contentAlignment = androidx.compose.ui.Alignment.Center) {
                if (!PhoneMapsMirror()) {
                    CarLabel("Open Google Maps or Waze on the car display", 18.sp, Color.LightGray,
                        Modifier.padding(16.dp), maxLines = 3)
                }
            }
        }
    }
}

@Composable
private fun PhoneMapsMirror(): Boolean {
    val top by PhoneAppDisplay.topApp.collectAsStateWithLifecycle()
    val opened by PhoneAppDisplay.open.collectAsStateWithLifecycle()
    val secure by PhoneAppDisplay.secure.collectAsStateWithLifecycle()
    val problem by PhoneAppDisplay.problem.collectAsStateWithLifecycle()
    if (!AppLinks.canMirror(top, opened, secure, problem != null)) return false
    val frame by produceState<androidx.compose.ui.graphics.ImageBitmap?>(null) {
        while (true) {
            val view = PhoneAppDisplay.mapView.get()
            value = if (view != null && view.isAvailable && view.isShown && view.isAttachedToWindow &&
                view.width > 0 && view.height > 0 && !PhoneAppDisplay.secure.value &&
                AppLinks.canMirror(PhoneAppDisplay.topApp.value, PhoneAppDisplay.open.value, PhoneAppDisplay.secure.value, PhoneAppDisplay.problem.value != null)) {
                val scale = minOf(1f, 800f / view.width, 480f / view.height)
                runCatching { view.getBitmap((view.width * scale).toInt(), (view.height * scale).toInt())?.asImageBitmap() }.getOrNull()
            } else null
            kotlinx.coroutines.delay(400)
        }
    }
    val image = frame ?: return false
    androidx.compose.foundation.Image(image, "Phone navigation", Modifier.fillMaxSize())
    return true
}
