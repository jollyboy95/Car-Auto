package com.simoneluconi.betterauto

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.IBinder
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/** Resolve by advertised role. Never assume an exported service accepts CarAuto as a renderer. */
internal object MapsConnection {
    private const val CATEGORY = "com.google.android.gms.car.category."
    private val roles = listOf(
        "Main display" to Intent.CATEGORY_LAUNCHER,
        "Cluster" to CATEGORY + "CATEGORY_CLUSTER_DISPLAY",
        "Dashboard widget" to CATEGORY + "CATEGORY_SECONDARY_REGION",
        "Auxiliary display" to CATEGORY + "CATEGORY_AUXILIARY_DISPLAY",
        "Navigation provider" to "com.google.android.car.category.NAVIGATION_PROVIDER"
    )

    suspend fun check(context: Context, show: (String) -> Unit) {
        val app = context.applicationContext
        val pm = app.packageManager
        for ((label, category) in roles) {
            val request = Intent(Intent.ACTION_MAIN).setPackage(AppLinks.MAPS).addCategory(category)
            if (category != roles.last().second) request.addCategory(CATEGORY + "CATEGORY_PROJECTION_NAVIGATION")
            val info = withContext(Dispatchers.IO) {
                pm.queryIntentServices(request, 0).map { it.serviceInfo }.singleOrNull {
                    it.packageName == AppLinks.MAPS && it.enabled && it.exported
                }
            }
            val result = when {
                info == null -> "No unique public service"
                info.permission != null && app.checkSelfPermission(info.permission) != PackageManager.PERMISSION_GRANTED ->
                    "Requires permission"
                else -> checkService(app, request.setComponent(ComponentName(info.packageName, info.name)), label)
            }
            EventLog.log("Maps host: $label · $result")
            show("$label · $result")
        }
    }

    private suspend fun checkService(context: Context, intent: Intent, label: String): String {
        val reply = CompletableDeferred<IBinder?>()
        val connection = object : ServiceConnection {
            override fun onServiceConnected(name: ComponentName, service: IBinder) { reply.complete(service) }
            override fun onNullBinding(name: ComponentName) { reply.complete(null) }
            override fun onBindingDied(name: ComponentName) { reply.complete(null) }
            override fun onServiceDisconnected(name: ComponentName) { reply.complete(null) }
        }
        return try {
            if (!context.bindService(intent, connection, Context.BIND_AUTO_CREATE)) return "Binding declined"
            withTimeoutOrNull(4000L) {
                val binder = reply.await() ?: return@withTimeoutOrNull "No connection returned"
                val descriptor = withContext(Dispatchers.IO) { binder.interfaceDescriptor }
                EventLog.log("Maps host: $label interface " + descriptor.orEmpty().take(160))
                if (binder.isBinderAlive) "Service responded" else "Disconnected"
            } ?: "Timed out"
        } catch (_: SecurityException) {
            "Access denied"
        } catch (_: android.os.RemoteException) {
            "Disconnected"
        } finally {
            runCatching { context.unbindService(connection) }
        }
    }
}
