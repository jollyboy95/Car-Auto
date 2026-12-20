"""Apply to a disposable checkout of BetterAuto 6304d56b91f0ae2cfe21449684e524e95f386fef.
Preserve upstream GPL notices and transport implementation.
"""
from pathlib import Path
import sys
root = Path(sys.argv[1])
base = root / "app/src/main/java/com/simoneluconi/betterauto"
def replace(path, old, new):
    s = path.read_text()
    assert s.count(old) == 1, f"Unexpected upstream source: {path}"
    path.write_text(s.replace(old, new))
replace(base/"aap/AapSession.kt", "icons().map(ByteString::copyFrom).let { png ->", "emptyList<ByteString>().let { png ->")
replace(base/"aap/AapSession.kt", 'send(ControlMessageType.MESSAGE_SERVICE_DISCOVERY_REQUEST_VALUE, request.build(), encrypted = true)', 'EventLog.log("Car-Auto test: discovery payload bytes=" + request.build().serializedSize)\n        send(ControlMessageType.MESSAGE_SERVICE_DISCOVERY_REQUEST_VALUE, request.build(), encrypted = true)')
replace(base/"projection/LauncherPresentation.kt", "setContent { ProjectedLauncher(focus) }", """setContent {
                androidx.compose.foundation.Canvas(
                    modifier = androidx.compose.ui.Modifier.fillMaxSize()
                ) {
                    drawRect(androidx.compose.ui.graphics.Color(0xFF101318))
                    drawCircle(androidx.compose.ui.graphics.Color(0xFF39B878), radius = size.minDimension / 12f)
                }
            }""")
replace(base/"projection/LauncherPresentation.kt", "import android.app.Presentation", "import androidx.compose.foundation.layout.fillMaxSize\nimport android.app.Presentation")
replace(root/"app/build.gradle.kts", 'applicationId = "com.simoneluconi.betterauto"', 'applicationId = "com.carauto.connectiontest"')

# Rebrand visible resources, not protocol identities or copyright notices.
for path in (root/"app/src/main/res").glob("values*/strings.xml"):
    s = path.read_text()
    import re
    s = re.sub(r'(<string name="app_name">)[^<]*(</string>)', r'\g<1>Car-Auto\g<2>', s)
    path.write_text(s)
res = root/"app/src/main/res"
(res/"drawable").mkdir(exist_ok=True)
(res/"drawable/carauto_brand.xml").write_text("""<vector xmlns:android="http://schemas.android.com/apk/res/android" android:width="108dp" android:height="108dp" android:viewportWidth="108" android:viewportHeight="108">
<path android:fillColor="#101827" android:pathData="M0,0H108V108H0Z"/>
<path android:fillColor="#A78BFA" android:pathData="M54,19L87,83H72L54,47L36,83H21Z"/>
<path android:fillColor="#FFFFFF" android:pathData="M43,67H65L71,78H37Z"/>
</vector>""")
replace(root/"app/src/main/AndroidManifest.xml", 'android:icon="@mipmap/ic_launcher"', 'android:icon="@drawable/carauto_brand"')
# Keep attribution visible in the packaged app.
assets = root/"app/src/main/assets"
(assets/"CAR-AUTO-ATTRIBUTION.txt").write_text("Car-Auto is a modified version of BetterAuto by simoneluconi and contributors.\\nUpstream: https://github.com/simoneluconi/BetterAuto\\nGPL-3.0; corresponding modified source: https://github.com/jollyboy95/Car-Auto\\n")

# Replace only the projected presentation; retain the verified transport patch.
presentation = base/"projection/LauncherPresentation.kt"
s = presentation.read_text()
start = s.index("            setContent {")
end = s.index("\n        }\n        setContentView", start)
s = s[:start] + "            setContent { CarAutoDashboard() }" + s[end:]
presentation.write_text(s)
(base/"projection/CarAutoDashboard.kt").write_text("""package com.simoneluconi.betterauto.projection

import androidx.compose.foundation.Image
import com.simoneluconi.betterauto.media.NowPlaying
import com.simoneluconi.betterauto.media.MediaApps
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
private fun Label(value: String, size: Int = 18, color: Color = Color.White) {
    BasicText(value, style = TextStyle(color = color, fontSize = size.sp))
}

@Composable
fun CarAutoDashboard() {
    var selected by remember { mutableStateOf("Home") }
    var taps by remember { mutableIntStateOf(0) }
    val context = LocalContext.current
    val track by NowPlaying.track.collectAsState()
    val hasAccess by NowPlaying.hasAccess.collectAsState()
    val apps = remember(context) { MediaApps.installed(context).mapNotNull { MediaApps.info(context, it) } }
    var status by remember { mutableStateOf("") }
    LaunchedEffect(Unit) {
        while (true) {
            val battery = context.getSystemService(android.content.Context.BATTERY_SERVICE) as android.os.BatteryManager
            val percent = battery.getIntProperty(android.os.BatteryManager.BATTERY_PROPERTY_CAPACITY)
            val clock = android.text.format.DateFormat.getTimeFormat(context).format(java.util.Date())
            status = clock + if (percent in 0..100) "  |  " + percent + "%" + if (battery.isCharging) " ⚡" else "" else ""
            kotlinx.coroutines.delay(5000)
        }
    }
    val accent = Color(0xFFA78BFA)
    val panel = Color(0xFF1C2638)
    Column(Modifier.fillMaxSize().background(Color(0xFF101827)).padding(12.dp)) {
        Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(Modifier.weight(2f).fillMaxHeight().background(panel, RoundedCornerShape(16.dp))) {
            Column(Modifier.fillMaxSize().padding(16.dp),
                verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                Label(selected, 28, accent)
                Spacer(Modifier.height(12.dp))
                Label(when(selected) {
                    "Home" -> "Navigation integration pending"
                    "Media" -> "Installed music apps"
                    "Phone" -> "Call controls pending"
                    else -> "Settings integration pending"
                }, 16)
                Spacer(Modifier.height(16.dp))
                if (selected == "Media") {
                    androidx.compose.foundation.lazy.LazyColumn(Modifier.weight(1f).fillMaxWidth()) {
                        items(apps.size) { index ->
                            val app = apps[index]
                            Row(Modifier.fillMaxWidth().height(52.dp).clickable { NowPlaying.open(app.packageName) }.padding(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Image(app.icon, contentDescription = null, modifier = Modifier.size(32.dp))
                                Spacer(Modifier.width(10.dp))
                                Label(app.label, 16)
                            }
                        }
                    }
                }
                Box(Modifier.background(Color(0xFF494064), RoundedCornerShape(12.dp)).clickable { taps++ }.padding(16.dp)) {
                    Label("Touch test: " + taps)
                }
            }
                Box(Modifier.align(Alignment.TopStart).padding(8.dp).size(26.dp).background(Color(0xCC101827), RoundedCornerShape(7.dp)), contentAlignment = Alignment.Center) {
                    androidx.compose.foundation.Canvas(Modifier.size(16.dp)) {
                        val w = size.width
                        val h = size.height
                        drawLine(accent, androidx.compose.ui.geometry.Offset(w*.15f,h*.85f), androidx.compose.ui.geometry.Offset(w*.5f,h*.12f), strokeWidth=w*.11f)
                        drawLine(accent, androidx.compose.ui.geometry.Offset(w*.5f,h*.12f), androidx.compose.ui.geometry.Offset(w*.85f,h*.85f), strokeWidth=w*.11f)
                        drawLine(Color.White, androidx.compose.ui.geometry.Offset(w*.32f,h*.63f), androidx.compose.ui.geometry.Offset(w*.68f,h*.63f), strokeWidth=w*.09f)
                    }
                }

            }
            Column(Modifier.weight(1f).fillMaxHeight().background(panel, RoundedCornerShape(16.dp)).padding(12.dp),
                verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                Label(status, 14, accent)
                Spacer(Modifier.height(8.dp))
                Label("Media", 22, accent)
                Spacer(Modifier.height(12.dp))
                val current = track
                if (current != null) {
                    current.art?.let { Image(it, contentDescription = "Album artwork", modifier = Modifier.size(96.dp)) }
                    BasicText(current.title, style = TextStyle(color = Color.White, fontSize = 18.sp), maxLines = 2)
                    BasicText(current.artist, style = TextStyle(color = accent, fontSize = 14.sp), maxLines = 1)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Previous", if (current.playing) "Pause" else "Play", "Next").forEachIndexed { index, name ->
                            Box(Modifier.weight(1f).height(48.dp).background(Color(0xFF494064), RoundedCornerShape(8.dp)).clickable {
                                when(index) { 0 -> NowPlaying.previous(); 1 -> NowPlaying.playPause(); else -> NowPlaying.next() }
                            }, contentAlignment = Alignment.Center) { Label(name, 12) }
                        }
                    }
                } else {
                    Label(if (hasAccess) "Choose a music app" else "Enable notification access on phone", 14)
                }
            }
            Column(Modifier.width(84.dp).fillMaxHeight().background(panel, RoundedCornerShape(16.dp)).padding(6.dp),
                verticalArrangement = Arrangement.SpaceEvenly) {
                listOf("Home", "Media", "Phone", "Settings").forEach { name ->
                    Box(Modifier.fillMaxWidth().weight(1f).padding(vertical = 3.dp)
                        .background(if (selected == name) Color(0xFF494064) else panel, RoundedCornerShape(10.dp))
                        .clickable { selected = name }, contentAlignment = Alignment.Center) {
                        Label(name, 13, if (selected == name) accent else Color.White)
                    }
                }
            }
        }
    }
}
""")
replace(root/"app/build.gradle.kts", 'val appVersion = "0.4.14"', 'val appVersion = "0.4.15"')

# Respect autoplay opt-in even during the reconnect memory window.
replace(base/"settings/LauncherSettings.kt", "prefs.getBoolean(KEY_AUTO_PLAY, true)", "prefs.getBoolean(KEY_AUTO_PLAY, false)")
replace(base/"audio/CarAudio.kt", "private fun shouldAutoPlay(): Boolean {", "private fun shouldAutoPlay(): Boolean {\n        if (!LauncherSettings.get(appContext).autoPlay.value) return false")
# Persist acknowledgement synchronously before dismissing.
replace(base/"MainActivity.kt", "prefs.edit { putBoolean(KEY_SELF_SIGNED_SHOWN, true) }", "prefs.edit().putBoolean(KEY_SELF_SIGNED_SHOWN, true).commit()")
# Update certificate warning without changing certificate or trust checks.
strings = res/"values/strings.xml"
s = strings.read_text()
s = re.sub(r'(<string name="self_signed_text">)[^<]*(</string>)', r'\g<1>Car-Auto uses an independent development certificate. Some factory infotainment systems may reject it. Compatibility is not guaranteed. This is experimental software; test only while safely parked and at your own risk.\g<2>', s)
strings.write_text(s)

# Keep debug behaviour, but require a separate signing step for distribution.
gradle = root / "app/build.gradle.kts"
replace(gradle, "    buildTypes {", """    buildTypes {
        getByName("debug") { signingConfig = null }""")
replace(gradle, """versionCode = appVersion.split('.').map(String::toInt).let { (major, minor, patch) -> major * 10000 + minor * 100 + patch }""",
        'versionCode = providers.gradleProperty("carAutoVersionCode").get().toInt()')
