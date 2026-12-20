package com.simoneluconi.betterauto

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.core.content.FileProvider
import java.io.File
import java.security.MessageDigest
import java.util.concurrent.TimeUnit
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject

internal data class CarRelease(val build: Long, val size: Long, val digest: String) {
    val url get() = "https://github.com/jollyboy95/Car-Auto/releases/download/car-auto-$build/Car-Auto-connection-test.apk"
}

internal object GitHubUpdate {
    private const val api = "https://api.github.com/repos/jollyboy95/Car-Auto/releases/latest"
    private val client by lazy {
        OkHttpClient.Builder().followSslRedirects(false).callTimeout(4, TimeUnit.MINUTES).build()
    }
    fun installed(context: Context) = context.packageManager.getPackageInfo(context.packageName, 0).longVersionCode

    fun parse(json: JSONObject): CarRelease {
        require(!json.getBoolean("draft") && !json.getBoolean("prerelease"))
        val tag = json.getString("tag_name")
        val build = requireNotNull(Regex("car-auto-([0-9]+)").matchEntire(tag)).groupValues[1].toLong()
        val assets = json.getJSONArray("assets")
        val asset = (0 until assets.length()).map { assets.getJSONObject(it) }
            .single { it.getString("name") == "Car-Auto-connection-test.apk" }
        val release = CarRelease(build, asset.getLong("size"), asset.getString("digest"))
        require(release.size in 1L..200_000_000L && release.digest.matches(Regex("sha256:[a-f0-9]{64}")))
        require(asset.getString("browser_download_url") == release.url)
        return release
    }

    private fun fetch(url: String) = client.newCall(Request.Builder().url(url)
        .header("User-Agent", "Car-Auto-Android").build()).execute()

    fun latest() = fetch(api).use {
        check(it.isSuccessful)
        parse(JSONObject(requireNotNull(it.body).string()))
    }

    @Synchronized fun download(context: Context, release: CarRelease): File {
        require(release.build > installed(context))
        val folder = File(context.cacheDir, "updates").apply { mkdirs() }
        val target = File(folder, "Car-Auto-${release.build}.apk")
        val part = File.createTempFile("update", ".apk", folder)
        try {
            val hash = MessageDigest.getInstance("SHA-256")
            fetch(release.url).use { result ->
                check(result.isSuccessful)
                requireNotNull(result.body).byteStream().use { input ->
                    part.outputStream().use { output ->
                        val buffer = ByteArray(65536)
                        var total = 0L
                        while (true) {
                            val count = input.read(buffer)
                            if (count < 0) break
                            total += count
                            require(total <= release.size)
                            output.write(buffer, 0, count)
                            hash.update(buffer, 0, count)
                        }
                        require(total == release.size)
                    }
                }
            }
            require("sha256:" + hash.digest().joinToString("") { "%02x".format(it) } == release.digest)
            val pm = context.packageManager
            val flags = PackageManager.GET_SIGNING_CERTIFICATES
            val candidate = requireNotNull(pm.getPackageArchiveInfo(part.path, flags))
            val current = pm.getPackageInfo(context.packageName, flags)
            require(candidate.packageName == current.packageName && candidate.longVersionCode == release.build)
            require(candidate.longVersionCode > current.longVersionCode)
            val signer = requireNotNull(current.signingInfo).apkContentsSigners.single()
            require(requireNotNull(candidate.signingInfo).apkContentsSigners.single() == signer)
            check(part.renameTo(target))
            folder.listFiles()?.filter { it != target && it.name.startsWith("Car-Auto-") }?.forEach { it.delete() }
            return target
        } finally { part.delete() }
    }

    fun install(context: Context, file: File) {
        if (!context.packageManager.canRequestPackageInstalls()) {
            context.startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}")))
            return
        }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", file)
        context.startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(uri, "application/vnd.android.package-archive")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION))
    }
}
