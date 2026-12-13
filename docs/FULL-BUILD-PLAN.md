# Full-feature development build strategy

User approved building the complete application before broad bug testing. Preserve the working upstream feature set rather than replacing it with placeholder screens. Use the pinned AARE baseline as the provisional foundation, subject to licence and dependency review. Keep main and DiConnect untouched.

## Integration checklist
- Preserve USB and wireless connection, reconnect, audio focus, touch and rotary input, service discovery, and video projection.
- Preserve supported car app hosting, media, navigation, calls, notifications, voice, and cluster capabilities; do not promise proprietary app compatibility.
- Establish independent package, branding, settings and update channel; disable upstream update checks for derivative builds.
- Integrate original adaptive dashboard, configurable dock, RHD/LHD, themes and widgets with real upstream state and callbacks; no placeholder replacement of working functions.
- Preserve driving restrictions, camera priority, and supported authentication; no credential extraction or redistribution.
- Review GPL obligations, notices and dependencies before importing or distributing upstream code.
- Build and test full app and desktop receiver in CI. Record regressions and compatibility gaps. No APK publication without approval.

## Bug matrix
Connection: USB/wireless, reconnect, phone sleep, Wi-Fi transitions. Projection: aspect ratio, touch coordinates, focus, day/night, camera interruption. Apps: navigation, media, calls, notifications, voice. Device: Xiaomi Android 17 and Haval H7 parked tests. Performance: startup, frame latency, thermal and battery behaviour. Record expected vs actual, logs with secrets redacted, severity and reproducibility.

Status: upstream CI passed; original dashboard standalone only. Full integration, licence review and physical tests pending.
