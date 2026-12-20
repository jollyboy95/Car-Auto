# Waze dashboard test on the Mac

This separate emulator app exercises the production SharedNavigation texture and MapTouch gesture service. It uses Android single-app sharing and the emulator's second display. The emulator simulates a parked vehicle. The dashboard window leaves input focus with Waze so MapTouch can verify the foreground app. No Android Auto server or Shizuku is required.

## Run

Use the CarAutoPlay Android 15 emulator on port 5572, with Waze installed. The launcher assumes the existing CarAutoPreview Mac setup. Start CarAuto-Waze.command. Allow the optional Waze preview parked taps service in Android Accessibility settings on this emulator only. Android grants broad screen access and gesture privileges. Turn it off after testing if no longer needed.

Choose Share navigation, A single app, Start, then Waze. Cancel if only full-screen sharing is available. Keep Waze visible, unlocked and in the foreground. Select Enable Waze taps on the second display. Check that Search opens from a dashboard tap and that Disable taps prevents it. Stop sharing ends the projection. Android requires fresh consent for a new session.

The preview supports short taps. Use the phone display for keyboard input. Portrait content is letterboxed. Rotate the phone display for a wider dashboard map.

## Rebuild

Run mac-preview/build.sh from the repository root with the path to a fresh disposable upstream checkout at the revision in the projection workflow. It requires a compatible JDK, Android SDK with build tools 36.0.0, and the standard local Android debug key. The script patches that checkout, runs AppLinksTest, builds and installs com.carauto.wazepreview on CarAutoPlay only. The public release workflow does not include this preview.
