# Initial source audit — 2026-12-13

## Pinned references
- AARE: https://github.com/prototux/AARE/tree/56ffb5228e74669c5a6aa51c421969c898c54571
- BetterAuto: https://github.com/simoneluconi/BetterAuto/tree/6304d56b91f0ae2cfe21449684e524e95f386fef
- Protocol reference: https://github.com/mrmees/open-android-auto/tree/61eab61c5f9968154ff1a80faa8c0a427b208479

## Observations from source
AARE separates the protocol into aap, app and desktop headunit Gradle modules (also an optional xposed module). Its Transport interface exposes input/output streams and close. ProjectionDisplay renders Compose via a private virtual display and Presentation into an encoder surface, dispatching touch locally. CarAppCatalog discovers AndroidX CarAppService and checks declared navigation categories and permissions. Source tree includes loopback, wireless bootstrap, reconnect, codec, focus and app-host tests.

BetterAuto uses a single app Gradle module, a transport interface with exact-length reads and writes, and Projection hosting a private virtual display and launcher presentation. Its tree includes wireless, touch mapping and video configuration tests. Both approaches avoid capturing the entire phone screen for their own UI.

## Provisional decision
Prefer evaluating AARE as a coherent baseline because its protocol module, test receiver and app host are already separated. Do not combine two transport engines. Use BetterAuto as a comparative reference for rendering and UI. No upstream code imported; no builds or tests executed. Review GPL obligations and transitive dependencies before adoption. Factory authentication must use authorised credentials and compatible receivers; no credential extraction or redistribution.

## Acceptance gates
1. Reproducible upstream build and test report at pinned revision.
2. Desktop receiver connection and projected test screen.
3. Touch, audio focus, disconnect/reconnect and camera-priority checks.
4. Parked H7 compatibility test with explicit authentication outcome.
5. Original dashboard implementation and app-host compatibility matrix.

Beta APK analysis remains pending; obtain a legitimate copy and verify version/hash. Keep APK and proprietary material outside public Git.
