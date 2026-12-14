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
                androidx.compose.foundation.layout.Box(
                    modifier = androidx.compose.ui.Modifier,
                    contentAlignment = androidx.compose.ui.Alignment.Center
                ) {
                    androidx.compose.material3.Text("Car-Auto | Projection test")
                }
            }""")
