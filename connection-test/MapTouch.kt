package com.simoneluconi.betterauto

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.app.KeyguardManager
import android.graphics.Path
import android.graphics.Rect
import android.view.Display
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityWindowInfo
import com.simoneluconi.betterauto.car.CarMotion
import com.simoneluconi.betterauto.car.CarMotionState
import kotlinx.coroutines.flow.MutableStateFlow

/** One direct tap per user gesture. No text, node traversal, storage or background actions. */
class MapTouch : AccessibilityService() {
    companion object {
        internal val available = MutableStateFlow(false)
        private var service: MapTouch? = null
        internal fun tap(x: Float, y: Float, width: Int, height: Int) {
            runCatching { service?.forward(x, y, width, height) }
        }
    }

    override fun onServiceConnected() {
        service = this
        available.value = true
    }
    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit
    override fun onInterrupt() { NavigationShare.touchTarget.value = null }
    override fun onDestroy() {
        if (service === this) {
            service = null
            available.value = false
            NavigationShare.touchTarget.value = null
        }
        super.onDestroy()
    }

    private fun forward(x: Float, y: Float, width: Int, height: Int) {
        val target = NavigationShare.touchTarget.value ?: return
        if (target !in AppLinks.navigation || !NavigationShare.active.value || !NavigationShare.visible ||
            NavigationShare.connection.value == 0L || CarMotionState.state.value != CarMotion.STANDING ||
            getSystemService(KeyguardManager::class.java).isDeviceLocked) return
        val windowsNow = windows
        val app = windowsNow.singleOrNull { it.isActive && it.isFocused &&
            it.type == AccessibilityWindowInfo.TYPE_APPLICATION } ?: return
        if (app.displayId != Display.DEFAULT_DISPLAY || app.root?.packageName?.toString() != target) return
        val rect = Rect().also { app.getBoundsInScreen(it) }
        val point = AppLinks.mapTap(x, y, width, height, NavigationShare.captureWidth,
            NavigationShare.captureHeight, rect.width(), rect.height()) ?: return
        val px = point.first + rect.left
        val py = point.second + rect.top
        if (windowsNow.any { it.layer > app.layer && Rect().apply { it.getBoundsInScreen(this) }.contains(px.toInt(), py.toInt()) }) return
        val stroke = GestureDescription.StrokeDescription(Path().apply { moveTo(px, py) }, 0, 60)
        dispatchGesture(GestureDescription.Builder().addStroke(stroke).build(), null, null)
    }
}
