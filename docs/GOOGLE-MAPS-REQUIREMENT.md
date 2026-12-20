# Google Maps release requirement

User requires actual Google Maps compatibility. Pinned AARE docs/maps-projection.md at 56ffb5228e74669c5a6aa51c421969c898c54571 reports private GMS projection interface, signature permission restriction, unverified device implementation and unfinished launcher, input, audio and location integration. Ordinary app and Shizuku-only access are not supported by that documented approach.

Investigate supported Google integration options and user-authorised Android screen sharing or app display approaches, with explicit consent and driving-safe interaction. Do not assume these provide the native car UI or full touch control. No signature impersonation or credential redistribution. Retain standard Android Auto fallback. Alternative maps and turn metadata alone do not satisfy the user's requirement.

Acceptance: actual Google Maps display, destination search, route guidance, location updates, rerouting, voice audio, day/night, safe input, split/full-screen and reconnect on stock Xiaomi Android 17 and compatible receiver. Record any permission or authentication blockers. Waze separately investigated. No public stable release claim until Google Maps requirement is validated or user explicitly revises it.

## Direct projection investigation, 20 December 2026

CarAuto build 442 on the Android 13 Mac emulator bound to the Google Maps 11.129.0103 main display, cluster, dashboard widget and auxiliary services. All four returned the same Binder interface name, `com.google.android.gms.car.ICarProjection`. The navigation provider returned a live binder with an empty descriptor. The check unbinds after reading that metadata. It does not establish a rendering session, send input or receive guidance.

The emulator contains AndroidAutoStubPrebuilt rather than a full Android Auto installation. The observations below come from static inspection of the receiving Maps package. They do not establish the host call order or the behaviour of another Maps release.

The inspected Maps APK had SHA-256 `535e31432439ebc05b4233149294d79b7153190d3fb2b8c879ae40d2785548f5`. The following names are specific to its fifth DEX file.

| Stage | Evidence | Implication |
| --- | --- | --- |
| Service | The exported services have no manifest binding permission. The dispatcher is `axan`, implemented by `axee`. | Binding only establishes transport. |
| Host authorization | Display setup methods `axee.k/l/m` and reconfiguration method `w` call `axei.g`. It checks calling UID packages through the Google certificate verifier `axio.b`, then checks `android.permission.CAPTURE_VIDEO_OUTPUT` if no package qualifies. Failure raises SecurityException. | CarAuto's independent signing key and ordinary install do not meet either condition. This is a static finding. No protected transaction was attempted. |
| Rendering | DrawingSpec carries dimensions, density, a Surface and insets. The display helper `basm` creates a virtual display and manages surface replacement and release. `axbd` extends Android Presentation. | Maps renders a separate car presentation. Phone screen sharing is a separate mechanism. |
| Input | `axee.B` receives MotionEvent, checks its source and queues work. `axed` dispatches input to the projected window and handles generic motion separately. Keys and focus have distinct handlers. | A working presentation is needed for useful map interaction. Input alone cannot create one. |

The emulator classified CAPTURE_VIDEO_OUTPUT as signature-only. The installed CarAuto package has FOREGROUND_SERVICE_MEDIA_PROJECTION, a different permission used by the consent-based sharing feature. No setting in CarAuto turns one into the other.

Keep the acceptance test separate from service discovery. Require a live frame from Maps on a CarAuto-owned surface, a verified map response to a parked tap, and a clean reconnect without MediaProjection before claiming direct support. No Google files are included here.
