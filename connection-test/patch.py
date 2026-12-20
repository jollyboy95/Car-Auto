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

# CarAuto owns the layout. Ask each media provider for its published tree before starting playback.
settings = base/"settings/LauncherSettings.kt"
replace(settings, "    fun setMusicTab(value: String) {", """    val librarySource = MutableStateFlow<String?>(null)
    val carPalette = MutableStateFlow(prefs.getString("car_palette", "Classic") ?: "Classic")
    fun choosePalette(name: String) {
        carPalette.value = name
        prefs.edit { putString("car_palette", name) }
    }
    fun browseSource(name: String) {
        librarySource.value = name
        setMusicPanel(true)
        setMusicTab("LIBRARY")
        setSection(Section.MUSIC)
    }
    fun setMusicTab(value: String) {""")
music = base/"ui/widgets/MusicScreen.kt"
replace(music, '    val savedTab by settings.musicTab', '''    val selectedSource by settings.librarySource.collectAsStateWithLifecycle()
    val savedTab by settings.musicTab''')
replace(music, 'LibraryList(track?.packageName)', 'LibraryList(selectedSource ?: track?.packageName)')
replace(music, 'AppsList(track?.packageName)', 'AppsList(selectedSource ?: track?.packageName)')
replace(music, 'NowPlaying.open(app.packageName)', 'LauncherSettings.get(context).browseSource(app.packageName)')
replace(music, 'LibraryState.Unavailable -> PanelMessage(stringResource(R.string.music_library_unavailable, appLabel))',
'''LibraryState.Unavailable -> Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            CarLabel("$appLabel does not share its library. Start playback to use the player.", 17.sp, LocalCarColors.current.text, maxLines = 4)
            ListRow(icon = null, fallback = CarIcons.Music, title = "Play via $appLabel",
                subtitle = "Use media session", highlighted = false) { NowPlaying.open(packageName) }
        }''')
apps = base/"ui/apps/AppsScreen.kt"
for path in (apps, base/"ui/launcher/AppRail.kt"):
    replace(path, 'NowPlaying.open(app.packageName)', 'settings.browseSource(app.packageName)')
replace(apps, "val media = RailLayout.mediaApps(pinned, recent, followed = null) { MediaApps.suggested(context) }",
        """val media = (pinned + recent + MediaApps.installed(context)).distinct()""")
replace(base/"settings/RailLayout.kt", "RailEntry(RailItem.APPS, RailSlot.HIDDEN)", "RailEntry(RailItem.APPS, RailSlot.BAR)")
replace(apps, 'import com.simoneluconi.betterauto.settings.RailLayout',
        'import com.simoneluconi.betterauto.settings.*')
replace(apps, '    val (media, phone) = lists', '''    val (media, phone) = lists
    val palette by settings.carPalette.collectAsStateWithLifecycle()
    val config = androidx.compose.ui.platform.LocalConfiguration.current
    val shape = ScreenShape.of(config.screenWidthDp.toFloat(), config.screenHeightDp.toFloat())''')
replace(apps, '            val first = homes.firstOrNull()?.id ?: media.firstOrNull()?.packageName ?: phone.firstOrNull()?.packageName?.takeIf { supported }',
'''            val first = ""
            val builtIns = listOf(
                Triple("Map", CarIcons.Map, Section.MAP), Triple("Music", CarIcons.Music, Section.MUSIC),
                Triple("Phone", CarIcons.Phone, Section.PHONE), Triple("Notifications", CarIcons.Bell, Section.NOTIFICATIONS),
                Triple("Vehicle", CarIcons.Car, Section.VEHICLE), Triple("Settings", CarIcons.Settings, Section.SETTINGS))
            items(builtIns, key = { "section:" + it.first }) { (name, icon, section) ->
                AppTile(name, section == Section.MAP, icon = { CarIcon(icon, colors.focus, Modifier.size(52.dp)) }) {
                    settings.setSection(section)
                }
            }
            item(span = { GridItemSpan(maxLineSpan) }) { GroupTitle("Colour theme") }
            items(listOf("Classic", "Lagoon", "Violet"), key = { "theme:$it" }) { name ->
                val swatch = when (name) {
                    "Lagoon" -> androidx.compose.ui.graphics.Color(0xFF009B8F)
                    "Violet" -> androidx.compose.ui.graphics.Color(0xFF9262E5)
                    else -> androidx.compose.ui.graphics.Color(0xFF4285D4)
                }
                AppTile(if (palette == name) "✓ $name" else name, false,
                    icon = { CarIcon(CarIcons.Sun, swatch, Modifier.size(44.dp)) }) { settings.choosePalette(name) }
            }
            item(span = { GridItemSpan(maxLineSpan) }) { GroupTitle("Home layout · replaces this screen’s widgets") }
            items(listOf("Map first", "Music first", "Map only"), key = { "layout:$it" }) { name ->
                AppTile(name, false, icon = { CarIcon(CarIcons.Layout, colors.focus, Modifier.size(44.dp)) }) {
                    val map = HomeLine(listOf(HomePlace(listOf(WidgetChoice(WidgetType.MAP)))), 0.62f)
                    val player = HomeLine(listOf(HomePlace(listOf(WidgetChoice(WidgetType.MUSIC)))), 0.38f)
                    val lines = when (name) {
                        "Music first" -> listOf(player.copy(weight = 0.58f), map.copy(weight = 0.42f))
                        "Map only" -> listOf(map.copy(weight = 1f))
                        else -> listOf(map, player)
                    }
                    settings.setHome(shape, HomeArrangement(shape == ScreenShape.PORTRAIT, lines))
                    settings.setSection(Section.HOME)
                }
            }''')
theme = base/"ui/theme/CarTheme.kt"
replace(theme, 'import androidx.compose.runtime.getValue', 'import androidx.compose.runtime.getValue\nimport androidx.compose.runtime.collectAsState')
replace(theme, '    val day = DayColors\n    val dark = NightColors', '''    val palette by com.simoneluconi.betterauto.settings.LauncherSettings.get(
        androidx.compose.ui.platform.LocalContext.current).carPalette.collectAsState()
    val day = when (palette) {
        "Lagoon" -> DayColors.copy(bg = Color(0xFFE0F1EF), surface2 = Color(0xFFCDEBE7), focus = Color(0xFF006B60), album = Color(0xFF006B60))
        "Violet" -> DayColors.copy(bg = Color(0xFFEEE9FA), surface2 = Color(0xFFE2DBF5), focus = Color(0xFF6235AD), album = Color(0xFF6235AD))
        else -> DayColors
    }
    val dark = when (palette) {
        "Lagoon" -> NightColors.copy(bg = Color(0xFF051718), surface = Color(0xFF102B2C), surface2 = Color(0xFF19403F), focus = Color(0xFF61E4D1), album = Color(0xFF61E4D1))
        "Violet" -> NightColors.copy(bg = Color(0xFF110D20), surface = Color(0xFF211A35), surface2 = Color(0xFF332752), focus = Color(0xFFC5AAFF), album = Color(0xFFC5AAFF))
        else -> NightColors
    }''')

# Two separate app lists. Browsing ordinary phone apps never launches them on a moving vehicle.
replace(apps, "    val chosen by settings.phoneApps.collectAsStateWithLifecycle()", """    var allPhone by remember { mutableStateOf(false) }
    val motion by com.simoneluconi.betterauto.car.CarMotionState.state.collectAsStateWithLifecycle()
    val parked = motion == com.simoneluconi.betterauto.car.CarMotion.STANDING
    val chosen = emptyList<String>()""")
replace(apps, "produceState(LastLists.value, pinned, recent, chosen)", "produceState(LastLists.value, pinned, recent, allPhone)")
replace(apps, "media to PhoneAppChoices.available(context, chosen).mapNotNull { MediaApps.info(context, it) }",
        "media to if (allPhone) PhoneAppChoices.installed(context).mapNotNull { MediaApps.info(context, it) } else emptyList()")
replace(apps, "        LazyVerticalGridWithBar(", """        if (allPhone) {
            AppTile("Back to driving apps", true, icon = {}) { allPhone = false }
            if (!supported) Note("In-car phone apps require Android 14 or newer and Shizuku. Built-in maps and media work separately.")
            else if (!parked) Note("Phone apps are available when the vehicle reports it is stationary.")
        } else {
            AppTile("Phone apps", false, icon = {}) { allPhone = true }
        }
        LazyVerticalGridWithBar(""")
replace(apps, '            val first = ""', '''            if (allPhone) {
                if (supported && parked) items(phone, key = { "phone:" + it.packageName }) { app ->
                    AppTile(app.label, false, icon = { AppIcon(app.icon, phone = true) }) { knob ->
                        if (com.simoneluconi.betterauto.car.CarMotionState.state.value == com.simoneluconi.betterauto.car.CarMotion.STANDING) {
                            PhoneAppOpening.takeKnob = knob
                            PhoneAppDisplay.open(app.packageName)
                            settings.setSection(Section.PHONE_APP)
                        }
                    }
                }
                return@LazyVerticalGridWithBar
            }
            val first = ""''')
s = apps.read_text()
a = s.index('            item(span = { GridItemSpan(maxLineSpan) }) { GroupTitle(stringResource(R.string.apps_phone))')
b = s.index('\n        }\n    }\n}', a)
apps.write_text(s[:a] + s[b:])
replace(base/"ui/apps/PhoneAppScreen.kt", 'val blocked = !whileMoving && motion == CarMotion.MOVING',
        'val blocked = motion != CarMotion.STANDING')
# Cluster video is optional and isolated from the main display's input, encoder and compatibility trial.
(base/"projection/ClusterMap.kt").write_bytes((source/"ClusterMap.kt").read_bytes())
proj = base/"projection/Projection.kt"
presentation = base/"projection/LauncherPresentation.kt"
replace(proj, 'class Projection(val context: Context) {', '''class Projection(val context: Context, val cluster: Boolean = false) {
    var clusterViewport: com.simoneluconi.betterauto.car.Viewport? = null''')
replace(proj, '        active = this', '        if (!cluster) active = this')
replace(proj, 'LauncherPresentation(context, display.display)', 'LauncherPresentation(context, display.display, if (cluster) clusterViewport else null)')
replace(proj, '            LauncherSettings.get(context).onSessionStart()', '''            if (cluster) {
                EventLog.log("Cluster projection started: ${width}x$height")
                return@post
            }
            LauncherSettings.get(context).onSessionStart()''')
replace(proj, '        if (presentation != null) {', '        if (!cluster && presentation != null) {')
replace(presentation, 'class LauncherPresentation(context: Context, display: Display)', 'class LauncherPresentation(context: Context, display: Display, private val clusterViewport: com.simoneluconi.betterauto.car.Viewport? = null)')
replace(presentation, 'setContent { ProjectedLauncher(focus) }', 'setContent { if (clusterViewport != null) ClusterMap(clusterViewport) else ProjectedLauncher(focus) }')
replace(session, '    private fun Service.isVideoSink()', '''    private var clusterChosen = false
    private fun Service.isVideoSink()''')
replace(session, '        // A second screen (instrument cluster, auxiliary): one projection only draws the main one, left closed', '''        service.isVideoSink() && service.mediaSinkService.displayType == DisplayType.DISPLAY_TYPE_CLUSTER &&
            !clusterChosen && service.mediaSinkService.hasDisplayId() && service.mediaSinkService.displayId != mainDisplayId &&
            compatibleVideoIndex(service.mediaSinkService.videoConfigsList, emptyList(), null) != null &&
            projection.context.getSharedPreferences("receiver", android.content.Context.MODE_PRIVATE).getBoolean("clusterMap", true) && projection.context.getSharedPreferences("receiver", android.content.Context.MODE_PRIVATE).getBoolean("mirrorMaps", false) -> {
            clusterChosen = true
            EventLog.log("Cluster map offered on channel ${service.id}, display ${service.mediaSinkService.displayId}")
            VideoChannel(this, service.id, service.mediaSinkService.videoConfigsList, Projection(projection.context, cluster = true))
        }
        // Unknown auxiliary screens and unsupported codecs remain closed.''')
replace(video, 'override val name = "video"', 'override val name = if (projection.cluster) "cluster video" else "video"')
replace(video, 'val forced = forcedConfig?.takeIf', 'val forced = forcedConfig?.takeUnless { projection.cluster }?.takeIf')
replace(video, '        askFocusIfNotGiven()', '        if (!projection.cluster) askFocusIfNotGiven()')
replace(video, '        CarState.viewport.value = cfg.viewport()', '        if (projection.cluster) projection.clusterViewport = cfg.viewport() else CarState.viewport.value = cfg.viewport()')
for marker in ('CarState.video.value = VideoStats(', 'CarState.video.value = CarState.video.value.copy(', 'active = this'):
    replace(video, '        '+marker, '        if (!projection.cluster) '+marker)
replace(video, '    private fun maybeStartStreaming() {', '''    private fun maybeStartStreaming() {
        if (!projection.cluster) return startVideo()
        try {
            startVideo()
        } catch (e: Exception) {
            EventLog.log("Cluster video unavailable: ${e.javaClass.simpleName}. Main display stays active.")
            runCatching { close() }
        }
    }

    private fun startVideo() {''')
replace(base/"MainActivity.kt", '            CarLabel("Car compatibility", 18.sp, colors.text, weight = FontWeight.Bold)', '''            CarLabel("Car compatibility", 18.sp, colors.text, weight = FontWeight.Bold)
            var clusterMap by remember { mutableStateOf(receiverPrefs.getBoolean("clusterMap", true)) }
            PillButton("Instrument cluster map · " + if (clusterMap) "On" else "Off", primary = false, modifier = Modifier.fillMaxWidth()) {
                clusterMap = !clusterMap
                receiverPrefs.edit().putBoolean("clusterMap", clusterMap).apply()
            }
            CarLabel("Requires a compatible cluster and phone navigation mirroring. Reconnect after changing.", 15.sp, colors.text2, maxLines = 5)''')
replace(base/"MainActivity.kt", 'startActivity(Intent(this, CarPreviewActivity::class.java))',
        'startActivity(Intent(this, CarPreviewActivity::class.java).putExtra("cluster", intent.getBooleanExtra("cluster", false)))')
replace(base/"CarPreviewActivity.kt", 'setContent { LauncherRoot() }', '''setContent {
            if (intent.getBooleanExtra("cluster", false)) com.simoneluconi.betterauto.projection.ClusterMap()
            else LauncherRoot()
        }''')

# Avoid leaving the previous road/turn active during a reroute or after arrival.
navchannel = base/"aap/NavigationStatusChannel.kt"
replace(navchannel, "            state == null -> NavigationStatus.NavigationStatusEnum.INACTIVE",
        "            state == null || state.arrived -> NavigationStatus.NavigationStatusEnum.INACTIVE")
replace(navchannel, "        latest = state?.takeUnless { it.rerouting }\n        if (state == null || state.rerouting) return",
        """        if (state == null || state.rerouting || state.arrived || state.next == null) {
            pendingDistance?.cancel()
            pendingDistance = null
            latest = null
            turn = null
            pacer.reset()
            return
        }
        latest = state""")

# App-specific requests must not fall back to another player or a route's camera centre.
for folder, name in [(base, "AppLinks.kt"), (tests.parent, "AppLinksTest.kt")]:
    (folder/name).write_text(Path(__file__).with_name(name).read_text())
replace(base/"media/MediaApps.kt", "            .map { it.serviceInfo.packageName }",
        "            .map { it.serviceInfo.packageName }\n            .plus(com.simoneluconi.betterauto.AppLinks.SPOTIFY)")
player = base/"media/NowPlaying.kt"
replace(player, "    fun playFromSearch(query: String): Boolean {", '''    fun playFromSearch(query: String): Boolean {
        val spotify = com.simoneluconi.betterauto.AppLinks.SPOTIFY
        val selected = if (::appContext.isInitialized) LauncherSettings.get(appContext).librarySource.value else null
        val term = com.simoneluconi.betterauto.AppLinks.spotifyQuery(query, selected)
        if (term != null) {
            val session = sessionManager?.let { activeSessions(it) }?.firstOrNull { it.packageName == spotify } ?: return false
            if ((session.playbackState?.actions ?: 0L) and PlaybackState.ACTION_PLAY_FROM_SEARCH == 0L) return false
            return runCatching {
                session.transportControls.playFromSearch(term, Bundle())
                if (followed?.sessionToken != session.sessionToken) attach(session)
                true
            }.getOrDefault(false)
        }''')
replace(player, "        if (active != null) {\n            attach(active)", '''        if (active != null) {
            if (packageName == com.simoneluconi.betterauto.AppLinks.SPOTIFY) {
                runCatching { active.transportControls.play() }
            }
            attach(active)''')
replace(player, "            if (wasLast) appContext.getSystemService", "            if (wasLast && packageName != com.simoneluconi.betterauto.AppLinks.SPOTIFY) appContext.getSystemService")
replace(music, 'CarLabel("$appLabel does not share its library. Start playback to use the player.",', '''CarLabel(if (packageName == com.simoneluconi.betterauto.AppLinks.SPOTIFY)
                "Start Spotify on your phone and allow CarAuto notification access for playback controls. Voice search requires Spotify session support."
                else "$appLabel does not share its library. Start playback to use the player.",''')
replace(apps, '            item(span = { GridItemSpan(maxLineSpan) }) { GroupTitle("Colour theme") }', '''            val spotify = media.firstOrNull { it.packageName == com.simoneluconi.betterauto.AppLinks.SPOTIFY }
            if (spotify != null) {
                item(key = "spotify:player") {
                    AppTile("Spotify", false, icon = { AppIcon(spotify.icon, phone = false) }) {
                        settings.browseSource(spotify.packageName)
                    }
                }
            }
            item(span = { GridItemSpan(maxLineSpan) }) { GroupTitle("Colour theme") }''')
replace(apps, '                items(media, key =', '                items(media.filterNot { it.packageName == com.simoneluconi.betterauto.AppLinks.SPOTIFY }, key =')
replace(apps, 'if (homes.isNotEmpty() || media.isNotEmpty())', 'if (homes.isNotEmpty() || media.any { it.packageName != com.simoneluconi.betterauto.AppLinks.SPOTIFY })')

# The cluster may sample only the app display, never the phone's main display.
display = base/"projection/PhoneAppDisplay.kt"
replace(display, "    val open: StateFlow<String?> = _open", """    val open: StateFlow<String?> = _open
    private val confirmedTop = MutableStateFlow<String?>(null)
    val topApp: StateFlow<String?> = confirmedTop
    @Volatile var mapView = java.lang.ref.WeakReference<android.view.TextureView>(null)""")
replace(display, "        override fun onTopApp(packageName: String?) {", """        override fun onTopApp(packageName: String?) {
            confirmedTop.value = packageName""")
replace(display, "        override fun onEmpty() {", """        override fun onEmpty() {
            confirmedTop.value = null""")
replace(display, "        if (packageName != _open.value) _secure.value = false", """        if (packageName != _open.value) {
            confirmedTop.value = null
            _secure.value = false
        }""")
replace(base/"ui/apps/PhoneAppScreen.kt", "                    surfaceTextureListener = pictureListener", """                    surfaceTextureListener = pictureListener
                    PhoneAppDisplay.mapView = java.lang.ref.WeakReference(this)""")
replace(base/"MainActivity.kt", '            var clusterMap by remember', '''            var mirrorMaps by remember { mutableStateOf(receiverPrefs.getBoolean("mirrorMaps", false)) }
            PillButton("Phone navigation on cluster · " + if (mirrorMaps) "On" else "Off", primary = false, modifier = Modifier.fillMaxWidth()) {
                mirrorMaps = !mirrorMaps
                receiverPrefs.edit().putBoolean("mirrorMaps", mirrorMaps).apply()
            }
            CarLabel("Experimental. Mirrors Google Maps or Waze, including visible personal details. Reconnect after changing.", 15.sp, colors.text2, maxLines = 5)
            var clusterMap by remember''')

# There is only one route owner: the installed navigation app.
def section_edit(path, start, end, value):
    text = path.read_text()
    at = text.index(start)
    stop = text.index(end, at)
    path.write_text(text[:at] + value + text[stop:])

(base/"ui/apps/PhoneNavigation.kt").write_bytes((source/"PhoneNavigation.kt").read_bytes())
replace(apps, "private fun AppTile(", "internal fun AppTile(")
replace(apps, 'Triple("Map", CarIcons.Map', 'Triple("Navigation", CarIcons.Map')
launcher = base/"ui/launcher/LauncherRoot.kt"
section_edit(launcher, "    // The trip (set on the phone", "    // After a group closes", "")
replace(launcher, "MapScreen(settings, Modifier.fillMaxSize())",
        "com.simoneluconi.betterauto.ui.apps.PhoneNavigation(settings, Modifier.fillMaxSize())")
replace(base/"ui/widgets/HomeWidgets.kt", "MapWidget(settings, modifier)",
        "com.simoneluconi.betterauto.ui.apps.PhoneNavigation(settings, modifier)")
section_edit(base/"settings/SettingsCatalog.kt", "        // Map\n", "        // Vehicle and units", "")
section_edit(root/"app/src/main/AndroidManifest.xml", '        <activity\n            android:name=".DestinationActivity"', '        <activity\n            android:name=".CarPreviewActivity"', "")
section_edit(base/"MainActivity.kt", "    LaunchedEffect(Unit) { Trip.init(context) }", "\n}\n", '''    com.simoneluconi.betterauto.AppLinks.navigation.forEach { app ->
        val launch = context.packageManager.getLaunchIntentForPackage(app)
        if (launch != null) {
            PillButton(if (app == "com.waze") "Open Waze" else "Open Google Maps", primary = false, modifier = Modifier.fillMaxWidth()) {
                runCatching { context.startActivity(launch) }
            }
        }
    }''')
section_edit(base/"voice/VoiceAssistant.kt", "            is VoiceCommand.Navigate -> {", "\n        }\n        restoreMusic()", '''            is VoiceCommand.Navigate, is VoiceCommand.AddStop, VoiceCommand.SkipStop, VoiceCommand.EndNavigation ->
                done("Use Google Maps or Waze for directions.")''')
screen = base/"ui/apps/PhoneAppScreen.kt"
replace(screen, "    val blocked = motion != CarMotion.STANDING", """    val top by PhoneAppDisplay.topApp.collectAsStateWithLifecycle()
    val readOnly = motion != CarMotion.STANDING
    val blocked = readOnly && !com.simoneluconi.betterauto.AppLinks.canMirror(top, app, secure, problem != null)
    LaunchedEffect(readOnly) { if (readOnly) PhoneAppFullscreen.on.value = false }""")
replace(screen, "focusable = !secure,", "focusable = !secure && !readOnly,")
replace(screen, "input = !secure && !panel,", "input = !secure && !panel && !readOnly,")
replace(screen, "val pointer = app in pointerApps && !touchscreen", "val pointer = !readOnly && app in pointerApps && !touchscreen")
replace(screen, "if (fullscreen && touchscreen && !panel && !secure)", "if (!readOnly && fullscreen && touchscreen && !panel && !secure)")
replace(screen, "                if (panel) {", "                if (panel && !readOnly) {")
replace(screen, "    var panel by remember { mutableStateOf(false) }", """    var panel by remember { mutableStateOf(false) }
    LaunchedEffect(readOnly, app) { if (readOnly) panel = false }""")

# Exclude the old map renderer, its native libraries, and its preview-only tools.
replace(root/"app/build.gradle.kts", "    implementation(libs.maplibre.android)\n", "")
replace(launcher, "import com.simoneluconi.betterauto.ui.map.MapScreen\n", "")
replace(base/"ui/widgets/HomeWidgets.kt", "import com.simoneluconi.betterauto.ui.map.MapWidget\n", "")
for name in ("map/MapStyle.kt", "ui/map/CarMap.kt", "ui/map/MapScreen.kt", "ui/map/MapWidget.kt"):
    (base/name).unlink()
for name in ("map/MapStyleTest.kt", "ui/map/OverviewPaddingTest.kt", "ui/map/SpeedZoomTest.kt"):
    (tests.parent/name).unlink()
debug = root/"app/src/debug/java/com/simoneluconi/betterauto"
(debug/"MapLagProbe.kt").unlink()
section_edit(debug/"DebugInputReceiver.kt", '        intent.getStringExtra("mapDrive")', '        if (intent.hasExtra("trips"))', "")
section_edit(base/"PhoneSettingsSections.kt", '        Section("route_server"', '            summary = { routeServerSummary() }) { RouteServerPhoneSettings() },', "")
replace(base/"PhoneSettingsSections.kt", '            summary = { routeServerSummary() }) { RouteServerPhoneSettings() },', "")
(res/"raw/map_style.json").unlink()
section_edit(base/"settings/SettingsCatalog.kt", '        ChoiceSetting(\n            "phone_apps_moving"', '        ChoiceSetting(\n            "phone_app_size"', "")
replace(screen, "    val whileMoving by settings.phoneAppsWhileMoving.collectAsStateWithLifecycle()\n", "")
replace(display, "    fun key(keyCode: Int, down: Boolean, shift: Boolean = false) = worker.execute {", """    private fun parked() = com.simoneluconi.betterauto.car.CarMotionState.state.value == com.simoneluconi.betterauto.car.CarMotion.STANDING

    fun key(keyCode: Int, down: Boolean, shift: Boolean = false) = worker.execute {
        if (down && !parked()) return@execute""")
replace(display, "    fun touch(pointerId: Int, action: Int, x: Float, y: Float) = worker.execute {", """    fun touch(pointerId: Int, action: Int, x: Float, y: Float) = worker.execute {
        if (!parked() && action != MotionEvent.ACTION_CANCEL && action != MotionEvent.ACTION_UP) return@execute""")
replace(display, "    fun tap(x: Float, y: Float) = worker.execute {", """    fun tap(x: Float, y: Float) = worker.execute {
        if (!parked()) return@execute""")
replace(display, "    fun scroll(x: Float, y: Float, width: Int, height: Int, steps: Int) {", """    fun scroll(x: Float, y: Float, width: Int, height: Int, steps: Int) {
        if (!parked()) return""")

# Explicit navigation sharing is separate from the audio-only consent path.
(base/"NavigationShare.kt").write_bytes((source/"NavigationShare.kt").read_bytes())
replace(base/"MainActivity.kt", "        NavigationCard()", "        NavigationShareControls()\n        NavigationCard()")
service = base/"AapService.kt"
replace(service, "        session = newSession", """        NavigationShare.disconnect()
        session = newSession
        NavigationShare.connection.value = android.os.SystemClock.elapsedRealtimeNanos()""")
replace(service, "        if (session !== ended) return", """        if (session !== ended) return
        NavigationShare.disconnect()""")
replace(service, "    override fun onDestroy() {", """    override fun onDestroy() {
        NavigationShare.disconnect()""")
replace(service, "        if (intent?.action == ACTION_AUDIO_CONSENT) {", """        if (intent?.action == NavigationShare.ACTION) {
            val grant = IntentCompat.getParcelableExtra(intent, EXTRA_RESULT_DATA, Intent::class.java)
            if (session == null) {
                stopSelf()
            } else if (grant != null && intent.getLongExtra("connection", -1L) == NavigationShare.connection.value) {
                runCatching {
                    foregroundTypes = foregroundTypes or ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION
                    startForeground(NOTIFICATION_ID, buildNotification(), foregroundTypes)
                    NavigationShare.start(this, grant)
                }.onFailure {
                    NavigationShare.stop()
                    android.widget.Toast.makeText(this, "Could not start sharing. Try again while parked.", android.widget.Toast.LENGTH_LONG).show()
                }
            }
            return START_NOT_STICKY
        }
        if (intent?.action == ACTION_AUDIO_CONSENT) {""")

# Public app discovery and optional user-directed taps on a shared navigation window.
for filename in ("CarAppHost.kt", "MapTouch.kt", "MapsConnection.kt", "NavigationDashboard.kt"):
    (base/filename).write_bytes((source/filename).read_bytes())
manifest = root/"app/src/main/AndroidManifest.xml"
replace(manifest, "    <queries>", '''    <queries>
        <intent><action android:name="androidx.car.app.CarAppService" /></intent>
        <package android:name="com.google.android.apps.maps" />
        <package android:name="com.waze" />
        <package android:name="com.spotify.music" />''')
replace(manifest, "    </application>", '''        <service android:name=".MapTouch" android:permission="android.permission.BIND_ACCESSIBILITY_SERVICE"
            android:exported="true" android:label="CarAuto parked map taps">
            <intent-filter><action android:name="android.accessibilityservice.AccessibilityService" /></intent-filter>
            <meta-data android:name="android.accessibilityservice" android:resource="@xml/car_map_touch" />
        </service>
    </application>''')
(res/"xml").mkdir(exist_ok=True)
(res/"xml/car_map_touch.xml").write_text('''<accessibility-service xmlns:android="http://schemas.android.com/apk/res/android"
    android:accessibilityEventTypes="typeWindowStateChanged"
    android:packageNames="com.google.android.apps.maps,com.waze"
    android:accessibilityFeedbackType="feedbackGeneric"
    android:accessibilityFlags="flagRetrieveInteractiveWindows"
    android:canRetrieveWindowContent="true" android:canPerformGestures="true"
    android:description="@string/car_map_touch_description" />''')
(res/"values/car_map_touch.xml").write_text('''<resources>
    <string name="car_map_touch_description">Optional parked navigation taps. CarAuto checks the active window and app identity and sends your taps to Google Maps or Waze during a sharing session. Android grants access to screen content and gesture control. No screen text is collected.</string>
</resources>''')
replace(base/"MainActivity.kt", "        NavigationShareControls()", "        HostStatus()\n        NavigationShareControls()")
replace(player, "    fun playPause() {", '''    fun spotifyControl(action: String) {
        val session = sessionManager?.let { activeSessions(it) }?.firstOrNull {
            it.packageName == com.simoneluconi.betterauto.AppLinks.SPOTIFY
        } ?: return
        runCatching {
            val controls = session.transportControls
            when (action) {
                "play" -> controls.play()
                "pause" -> controls.pause()
                "previous" -> controls.skipToPrevious()
                "next" -> controls.skipToNext()
                else -> Unit
            }
        }
    }

    fun playPause() {''')

# Independent, opt-in loopback receiver. The existing car-facing session stays in server mode.
for filename in ("LocalHeadUnit.kt", "ReceiverScreen.kt"):
    (base/filename).write_bytes((source/filename).read_bytes())
(tests/"ReceiverIdentityTest.kt").write_bytes((source/"ReceiverIdentityTest.kt").read_bytes())
(base/"aap/ReceiverIdentity.kt").write_bytes((source/"ReceiverIdentity.kt").read_bytes())
tls = base/"aap/AapTls.kt"
replace(tls, "class AapTls(pem: Collection<String>)", "class AapTls(pem: Collection<String>, receiver: Boolean = false, client: KeyManager? = null)")
replace(tls, "            useClientMode = false\n            wantClientAuth = true", """            useClientMode = receiver
            if (!receiver) wantClientAuth = true""")
replace(tls, "        engine = sslContext.createSSLEngine().apply {", """        engine = (if (client == null) sslContext.createSSLEngine()
            else sslContext.createSSLEngine("127.0.0.1", 5277)).apply {
            if (client != null) sslParameters = sslParameters.apply { endpointIdentificationAlgorithm = "HTTPS" }""")
replace(tls, "        sslContext.init(loadKeyManagers(pem), arrayOf(AcceptAnyHeadUnit), null)", """        if (client != null) {
            require(receiver)
            sslContext.init(arrayOf(client), null, null)
        } else sslContext.init(loadKeyManagers(pem), arrayOf(AcceptAnyHeadUnit), null)""")
replace(tls, "        fun fromAssets(context: Context)", """        internal fun localReceiver(context: Context, alias: String?) =
            if (alias == null) AapTls(assetPems(context), receiver = true)
            else AapTls(emptyList(), receiver = true, client = ReceiverIdentity.load(context, alias))

        fun fromAssets(context: Context)""")
replace(service, "        listener = server\n", "        listener = server\n        LocalHeadUnit.ownListener = true\n")
replace(service, "        listener?.let { runCatching { it.close() } }\n        val server", "        listener?.let { runCatching { it.close() } }\n        LocalHeadUnit.ownListener = false\n        val server")
replace(service, "                        listener = null\n                        EventLog.log(\"TCP:", "                        listener = null\n                        LocalHeadUnit.ownListener = false\n                        EventLog.log(\"TCP:")
replace(service, "                if (listener === server) listener = null", "                if (listener === server) { listener = null; LocalHeadUnit.ownListener = false }")
replace(service, "        listener = null\n        cancelRetry()", "        listener = null\n        LocalHeadUnit.ownListener = false\n        cancelRetry()")
replace(base/"MainActivity.kt", "        HostStatus()", '''        PillButton("Virtual head unit · Test", false, Modifier.fillMaxWidth()) {
            context.startActivity(Intent(context, CarPreviewActivity::class.java).putExtra("receiver", true))
        }
        HostStatus()''')
replace(base/"CarPreviewActivity.kt", '            if (intent.getBooleanExtra("cluster", false))', '''            if (intent.getBooleanExtra("receiver", false)) {
                com.simoneluconi.betterauto.ui.theme.CarTheme(night = true, album = null) {
                    ReceiverScreen(standalone = true) { finish() }
                }
            } else if (intent.getBooleanExtra("cluster", false))''')
