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
