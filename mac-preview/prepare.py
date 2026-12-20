"""Run on a disposable already-patched Android checkout, never on the release build."""
from pathlib import Path
import sys
app = Path(sys.argv[1]) / "app"
src = app / "src/main/java/com/simoneluconi/betterauto"
def edit(file, old, new):
    s = file.read_text()
    assert s.count(old) == 1, file
    file.write_text(s.replace(old, new))
edit(app/"build.gradle.kts", 'applicationId = "com.carauto.connectiontest"', 'applicationId = "com.carauto.wazepreview"')
edit(app/"src/main/AndroidManifest.xml", '        <activity\n            android:name=".MainActivity"', '''        <activity android:name=".WazeDashboard" android:exported="false" android:taskAffinity="com.carauto.wazepreview.dashboard" android:launchMode="singleTask" />
        <service android:name=".PreviewShareService" android:exported="false" android:foregroundServiceType="mediaProjection" />
        <activity android:name=".MainActivity" android:exported="false" />
        <activity
            android:name=".WazePreview"''')
edit(app/"src/main/AndroidManifest.xml", 'android:icon="@drawable/carauto_brand"\n        android:label="@string/app_name"', 'android:icon="@drawable/carauto_brand"\n        android:label="CarAuto Waze preview"')
edit(src/"NavigationShare.kt", 'Intent(context, AapService::class.java)', 'Intent(context, PreviewShareService::class.java)')
edit(src/"NavigationShare.kt", 'context.startService(command)', 'context.startForegroundService(command)')
edit(src/"NavigationShare.kt", '        LauncherSettings.get(context).setSection(Section.MAP)', '''        token.registerCallback(object : MediaProjection.Callback() {
            override fun onStop() { if (!active.value) context.stopService(Intent(context, PreviewShareService::class.java)) }
        }, Handler(Looper.getMainLooper()))''')
(src/"WazePreview.kt").write_bytes(Path(__file__).with_name("WazePreview.kt").read_bytes())
edit(app/"src/main/AndroidManifest.xml", "CarAuto parked map taps", "Waze preview parked taps")
(src/"PreviewAudio.kt").write_bytes(Path(__file__).with_name("PreviewAudio.kt").read_bytes())
