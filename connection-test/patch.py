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
replace(base/"aap/AapSession.kt", 'send(ControlMessageType.MESSAGE_SERVICE_DISCOVERY_REQUEST_VALUE, request.build(), encrypted = true)', 'EventLog.log("CarAuto: discovery payload bytes=" + request.build().serializedSize)\n        send(ControlMessageType.MESSAGE_SERVICE_DISCOVERY_REQUEST_VALUE, request.build(), encrypted = true)')
replace(root/"app/build.gradle.kts", 'applicationId = "com.simoneluconi.betterauto"', 'applicationId = "com.carauto.connectiontest"')

# Rebrand visible resources, not protocol identities or copyright notices.
for path in (root/"app/src/main/res").glob("values*/strings.xml"):
    s = path.read_text()
    import re
    s = re.sub(r"(?i)\bbetter[ -]?auto\b", "CarAuto", s)
    s = re.sub(r'(<string name="app_name">)[^<]*(</string>)', r'\g<1>CarAuto\g<2>', s)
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
(assets/"CAR-AUTO-ATTRIBUTION.txt").write_text("CarAuto is a modified version of BetterAuto by simoneluconi and contributors.\\nUpstream: https://github.com/simoneluconi/BetterAuto\\nGPL-3.0; corresponding modified source: https://github.com/jollyboy95/Car-Auto\\n")

# Use the same full launcher for the car and the local preview.
home = base/"settings/HomeArrangement.kt"
layout = home.read_text()
start = layout.index("                HomeLine(", layout.index("fun default(shape:"))
end = layout.index("            ),\n        )", start)
home.write_text(layout[:start] + """                HomeLine(listOf(HomePlace(listOf(WidgetChoice(WidgetType.MAP)))), 0.62f),
                HomeLine(listOf(HomePlace(listOf(WidgetChoice(WidgetType.MUSIC)))), 0.38f),
""" + layout[end:])
replace(base/"settings/LauncherSettings.kt", "prefs.getBoolean(KEY_MUSIC_PANEL, false)", "prefs.getBoolean(KEY_MUSIC_PANEL, true)")
replace(base/"ui/widgets/MusicScreen.kt", "?.first ?: tabs.first().first",
        "?.first ?: if (track == null) MusicTab.APPS else tabs.first().first")
replace(base/"ui/launcher/LauncherRoot.kt", "if (down) NowPlaying.playPause()", """if (down && event.nativeKeyEvent.repeatCount == 0) {
                                when (event.key) {
                                    Key.MediaPlay -> NowPlaying.resume()
                                    Key.MediaPause -> NowPlaying.pause()
                                    else -> NowPlaying.playPause()
                                }
                            }""")
replace(root/"app/build.gradle.kts", 'val appVersion = "0.4.14"', 'val appVersion = "0.4.15"')

# Respect autoplay opt-in even during the reconnect memory window.
replace(base/"settings/LauncherSettings.kt", "prefs.getBoolean(KEY_AUTO_PLAY, true)", "prefs.getBoolean(KEY_AUTO_PLAY, false)")
replace(base/"audio/CarAudio.kt", "private fun shouldAutoPlay(): Boolean {", "private fun shouldAutoPlay(): Boolean {\n        if (!LauncherSettings.get(appContext).autoPlay.value) return false")
# Persist acknowledgement synchronously before dismissing.
replace(base/"MainActivity.kt", "prefs.edit { putBoolean(KEY_SELF_SIGNED_SHOWN, true) }", "prefs.edit().putBoolean(KEY_SELF_SIGNED_SHOWN, true).commit()")
# Update certificate warning without changing certificate or trust checks.
strings = res/"values/strings.xml"
s = strings.read_text()
s = re.sub(r'(<string name="self_signed_text">)[^<]*(</string>)', r'\g<1>CarAuto uses an independent development certificate. Some factory infotainment systems may reject it. Compatibility is not guaranteed. This is experimental software; test only while safely parked and at your own risk.\g<2>', s)
strings.write_text(s)

# Keep debug behaviour, but require a separate signing step for distribution.
gradle = root / "app/build.gradle.kts"
replace(gradle, "    buildTypes {", """    buildTypes {
        getByName("debug") { signingConfig = null }""")
replace(gradle, """versionCode = appVersion.split('.').map(String::toInt).let { (major, minor, patch) -> major * 10000 + minor * 100 + patch }""",
        'versionCode = providers.gradleProperty("carAutoVersionCode").get().toInt()')

# USB and wireless share the same post-authentication discovery exchange.
source = Path(__file__).resolve().parent
tests = root / "app/src/test/java/com/simoneluconi/betterauto/aap"
tests.mkdir(parents=True, exist_ok=True)
for dest in (base/"aap/ReceiverTrial.kt", base/"aap/ReceiverCompatibility.kt", tests/"ReceiverCompatibilityTest.kt"):
    dest.write_bytes((source/dest.name).read_bytes())
replace(base/"MainActivity.kt", "        SettingsCard(onOpenSettings)", """        SettingsCard(onOpenSettings)
        val receiverPrefs = remember { context.getSharedPreferences("receiver", Context.MODE_PRIVATE) }
        var autoMode by remember { mutableStateOf(receiverPrefs.getBoolean("autoMode", true)) }
        val profiles = com.simoneluconi.betterauto.aap.DiscoveryProfile.values()
        var selected by remember { mutableStateOf(com.simoneluconi.betterauto.aap.DiscoveryProfile.load(receiverPrefs.getString("discovery", null))) }
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(colors.surface).padding(18.dp)) {
            CarLabel("Car compatibility", 18.sp, colors.text, weight = FontWeight.Bold)
            Row(Modifier.fillMaxWidth().clickable {
                autoMode = !autoMode
                receiverPrefs.edit().putBoolean("autoMode", autoMode).apply()
            }.padding(vertical = 14.dp)) {
                CarLabel("Automatic · " + (if (autoMode) "On" else "Off"), 16.sp, colors.text)
            }
            if (autoMode) {
                CarLabel("Remembers each receiver on this phone. If setup stalls, reconnect to try the next setting.", 15.sp, colors.text2, maxLines = 5)
            } else {
                profiles.forEach { profile ->
                    Row(Modifier.fillMaxWidth().clickable {
                        selected = profile
                        receiverPrefs.edit().putString("discovery", profile.name).apply()
                    }.padding(vertical = 14.dp)) {
                        CarLabel((if (selected == profile) "●  " else "○  ") + profile.title, 16.sp, colors.text)
                    }
                }
                var lowUsb by remember { mutableStateOf(receiverPrefs.getBoolean("lowUsb", false)) }
                Row(Modifier.fillMaxWidth().clickable {
                    lowUsb = !lowUsb
                    receiverPrefs.edit().putBoolean("lowUsb", lowUsb).apply()
                }.padding(vertical = 14.dp)) {
                    CarLabel("Older USB receiver · " + (if (lowUsb) "On" else "Off"), 16.sp, colors.text)
                }
                CarLabel("Prefer lighter video modes over USB only. Reconnect to apply.", 15.sp, colors.text2, maxLines = 3)
            }
        }""")
replace(base/"AapService.kt", "        val newSession = AapSession(", """        val settings = getSharedPreferences("receiver", android.content.Context.MODE_PRIVATE)
        val learned = getSharedPreferences("receiver_trials", android.content.Context.MODE_PRIVATE)
        lateinit var current: AapSession
        val trial = com.simoneluconi.betterauto.aap.ReceiverTrial(
            newLink == Link.USB, receiverId,
            if (settings.getBoolean("autoMode", true)) null else
                com.simoneluconi.betterauto.aap.DiscoveryProfile.load(settings.getString("discovery", null)),
            settings.getBoolean("lowUsb", false),
            { learned.getString(it, null) },
            { key, value -> main.post {
                if (session === current) {
                    learned.edit().putString(key, value).apply()
                    EventLog.log("Receiver setting for next connection: $value")
                }
            } },
            { action -> main.postDelayed({ if (session === current) action() }, 10000L) },
        )
        val newSession = AapSession(""")
replace(base/"AapService.kt",
        "AppIcon.Sizes.mapNotNull { AppIcon.png(this, it) }.takeIf { it.size == AppIcon.Sizes.size }.orEmpty()",
        "AppIcon.Sizes.take(trial.profile.iconCount).mapNotNull { AppIcon.png(this, it) }.takeIf { it.size == trial.profile.iconCount }.orEmpty()")
replace(base/"aap/VideoChannel.kt",
        "        val index = forced ?: accepted.firstOrNull() ?: 0",
        """        val index = compatibleVideoIndex(configs, accepted, forced, trial?.lowUsb == true)
        if (index == null) {
            EventLog.log("Video: no accepted H.264 configuration; accepted=$accepted")
            return
        }
        EventLog.log("Video: selected H.264 configuration $index")""")
replace(base/"aap/VideoChannel.kt", 'if (forced != null) ", using $forced (forced)"', 'if (forced == index) ", using $forced (forced)"')
service = base/"AapService.kt"
session = base/"aap/AapSession.kt"
video = base/"aap/VideoChannel.kt"
replace(service, 'newLink: Link, label: String)', 'newLink: Link, label: String, receiverId: String = "tcp:$label")')
replace(service, 'Link.USB, "${accessory.manufacturer} ${accessory.model}")',
        '''Link.USB, "${accessory.manufacturer} ${accessory.model}",
            "usb:${accessory.manufacturer}|${accessory.model}|${runCatching { accessory.serial }.getOrNull().orEmpty()}")''')
replace(service, 'Link.NETWORK, getString(R.string.wireless_title))',
        'Link.NETWORK, getString(R.string.wireless_title), "wireless:$address")')
replace(service, '        session = newSession', '        current = newSession\n        session = newSession')
replace(service, '            phoneId = if (newLink', '            trial = trial,\n            phoneId = if (newLink')
replace(base/"aap/AapTls.kt", '    private fun peerName() =', '''    fun receiverFingerprint() = runCatching {
        java.security.MessageDigest.getInstance("SHA-256").digest(engine.session.peerCertificates.first().encoded)
            .joinToString("") { "%02x".format(it) }
    }.getOrDefault("")

    private fun peerName() =''')
replace(session, '    private val phoneId: String? = null,', '''    private val phoneId: String? = null,
    private val trial: ReceiverTrial? = null,''')
replace(session, '        val request = ServiceDiscoveryRequest.newBuilder()', '''        if (auth.status == 0) {
            trial?.begin(if (transport.kind == "USB") tls.receiverFingerprint() else "")
            EventLog.log("Receiver discovery: ${trial?.profile}, low USB: ${trial?.lowUsb}")
        }
        val request = ServiceDiscoveryRequest.newBuilder()''')
replace(session, '        val services = response.channelsList', '''        trial?.discovered()
        val services = response.channelsList
        if (services.none { it.isVideoSink() && it.isMainDisplay() }) trial?.stalled("ready")''')
replace(session, 'service.mediaSinkService.videoConfigsList, projection)',
        'service.mediaSinkService.videoConfigsList, projection, trial)')
replace(video, '    private val projection: Projection,', '''    private val projection: Projection,
    private val trial: ReceiverTrial? = null,''')
replace(video, '-> window.release(ackedMessages(msg.payload))', '''-> {
                window.release(ackedMessages(msg.payload))
                if (focused && started) trial?.acknowledged()
            }''')
replace(video, '            send(MediaMessageId.MEDIA_MESSAGE_DATA_VALUE, payload)', '''            send(MediaMessageId.MEDIA_MESSAGE_DATA_VALUE, payload)
            trial?.frame()''')
replace(video, '        if (focused == wasFocused) return', '''        if (!focused) trial?.pause()
        if (focused == wasFocused) return''')
for marker in ('Video: no accepted H.264 configuration;', 'Video: configuration rejected ('):
    replace(video, '            EventLog.log("' + marker, '            trial?.stalled("ready")\n            EventLog.log("' + marker)
replace(session, '            if (!established && !closedByPhone && !problemReported)',
        '''            if (!closedByPhone && !problemReported) trial?.dropped()
            if (!established && !closedByPhone && !problemReported)''')

# Distinguish a negotiated audio channel from permission to feed it.
audio = base/"audio/CarAudio.kt"
replace(audio, 'object CarAudio {', '''object CarAudio {
    val route = kotlinx.coroutines.flow.MutableStateFlow("Disconnected")
    @Synchronized fun retryRoute() {
        if (sink == null) return
        shizukuFailed = false
        restart()
    }
    @Synchronized fun endedProjection(value: MediaProjection) {
        if (projection === value) setProjection(null)
    }''')
replace(audio, '        val shizukuState = if (s != null)', '''        route.value = if (s == null) "Disconnected" else "Needs permission"
        val shizukuState = if (s != null)''')
replace(audio, 'onStarted = { autoPlayOnce() },', '''onStarted = {
                    if (shizuku === started) {
                        route.value = "Car audio · direct"
                        autoPlayOnce()
                    }
                },''')
replace(audio, '        watchCopy()', '        route.value = "Car audio · playback capture"\n        watchCopy()')
replace(audio, '                        speakerBack = true', '''                        speakerBack = true
                        route.value = "No captured sound · phone speaker restored"''')
replace(audio, '                        speakerBack = false', '''                        speakerBack = false
                        route.value = "Car audio · playback capture"''')
replace(audio, '        if (sink == null || away > RESUME_MEMORY_MS', '''        if (!LauncherSettings.get(appContext).autoPlay.value) return
        if (sink == null || away > RESUME_MEMORY_MS''')
replace(service, '                CarAudio.setProjection(null)', '                CarAudio.endedProjection(projection)')
replace(base/"MainActivity.kt", '        ConnectionCard()', '''        ConnectionCard()
        val route by CarAudio.route.collectAsStateWithLifecycle()
        if (route != "Disconnected") {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(colors.surface).padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)) {
                CarLabel(route, 17.sp, colors.text, maxLines = 3)
                val needsConsent = route == "Needs permission"
                CarLabel(if (needsConsent) "Allow Android playback capture to send music to the car."
                    else "If music is silent, reconnect audio while parked. Some apps block capture.",
                    15.sp, colors.text2, maxLines = 4)
                PillButton(if (needsConsent) "Enable car audio" else "Reconnect audio", primary = true, modifier = Modifier.fillMaxWidth()) {
                    if (needsConsent) context.startActivity(Intent(context, AudioConsentActivity::class.java))
                    else CarAudio.retryRoute()
                }
            }
        }''')
replace(base/"MainActivity.kt", '        ShizukuAudio.init(this)', '''        ShizukuAudio.init(this)
        if (Build.HARDWARE in setOf("ranchu", "goldfish") && intent?.getBooleanExtra("car_auto_preview", false) == true) {
            startActivity(Intent(this, CarPreviewActivity::class.java))
            finish()
            return
        }''')
replace(audio, "            shizuku = started.also { it.start() }", "            shizuku = started\n            started.start()")

# Only the phone UI can start an update. Android owns the final installation prompt.
(base/"GitHubUpdate.kt").write_bytes((source/"GitHubUpdate.kt").read_bytes())
replace(root/"app/src/main/AndroidManifest.xml", '    <uses-permission android:name="android.permission.INTERNET" />',
        '''    <uses-permission android:name="android.permission.INTERNET" />
    <uses-permission android:name="android.permission.REQUEST_INSTALL_PACKAGES" />''')
replace(res/"xml/shared_files.xml", "</paths>", '    <cache-path name="updates" path="updates/" />\n</paths>')
replace(base/"MainActivity.kt", "        NavigationCard()", "        UpdateCard()\n        NavigationCard()")
with (base/"MainActivity.kt").open("a") as out:
    out.write('''

@Composable
private fun UpdateCard() {
    val context = LocalContext.current
    val colors = LocalCarColors.current
    val scope = rememberCoroutineScope()
    val installed = remember { GitHubUpdate.installed(context) }
    var release by remember { mutableStateOf<CarRelease?>(null) }
    var apk by remember { mutableStateOf<java.io.File?>(null) }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("Checking GitHub…") }
    fun checkLatest() {
        if (busy) return
        busy = true
        message = "Checking GitHub…"
        scope.launch {
            try {
                val result = withContext(kotlinx.coroutines.Dispatchers.IO) { GitHubUpdate.latest() }
                release = result.takeIf { it.build > installed }
                message = if (release == null) "Up to date" else "Build ${result.build} available · ${result.size / 1000000} MB"
            } catch (e: java.util.concurrent.CancellationException) { throw e }
            catch (_: Exception) { message = "Could not check GitHub. Try again when online." }
            finally { busy = false }
        }
    }
    LaunchedEffect(Unit) { checkLatest() }
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(colors.surface).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)) {
        CarLabel("CarAuto · Build $installed", 18.sp, colors.text, weight = FontWeight.Bold)
        CarLabel(message, 15.sp, colors.text2, maxLines = 4)
        if (!busy) {
            val next = release
            val ready = apk
            val label = when {
                ready != null -> "Install verified update"
                next != null -> "Download build ${next.build}"
                else -> "Check for updates"
            }
            PillButton(label, primary = next != null, modifier = Modifier.fillMaxWidth()) {
                if (ready != null) {
                    message = "If prompted, allow installs from CarAuto, then return and tap Install again. Update only while parked."
                    runCatching { GitHubUpdate.install(context, ready) }.onFailure {
                        message = "Android could not open the installer. Use GitHub Releases."
                    }
                } else if (next == null) checkLatest()
                else if (!busy) {
                    busy = true
                    message = "Downloading and verifying build ${next.build}…"
                    scope.launch {
                        try {
                            apk = withContext(kotlinx.coroutines.Dispatchers.IO) { GitHubUpdate.download(context, next) }
                            message = "Build ${next.build} verified. Disconnect from the car and install while parked."
                        } catch (e: java.util.concurrent.CancellationException) { throw e }
                        catch (_: Exception) { message = "Download or verification failed. Nothing installed." }
                        finally { busy = false }
                    }
                }
            }
        }
    }
}
''')

# Some Android devices and Mac emulator images cannot create a Vulkan map surface.
replace(root/"gradle/libs.versions.toml", 'module = "org.maplibre.gl:android-sdk"',
        'module = "org.maplibre.gl:android-sdk-opengl"')

# The source archive and packaged attribution retain the upstream authors and licence.
# Keep class names, authentication redirects and preference keys unchanged.
replace(base/"OpenSourceLicences.kt", '"https://github.com/simoneluconi/BetterAuto"',
        '"https://github.com/jollyboy95/Car-Auto/tree/development/foundation"')
replace(res/"raw/map_style.json", '"name": "BetterAuto"', '"name": "CarAuto"')
for path in base.rglob("*.kt"):
    original = path.read_text()
    branded = original.replace('"BetterAuto (https://github.com/simoneluconi/BetterAuto)"',
                                '"CarAuto (https://github.com/jollyboy95/Car-Auto)"')
    branded = branded.replace('"BetterAuto', '"CarAuto')
    if original != branded:
        path.write_text(branded)
for path in res.glob("values*/strings.xml"):
    if re.search(r"(?i)\bbetter[ -]?auto\b", path.read_text()):
        raise ValueError(f"Unexpected old app name in {path}")
