# Car-Auto roadmap

## Phase 0: research
- Audit upstream source and licences; decide distribution licence before importing code.
- Compare AARE and BetterAuto transport and rendering.
- Obtain a legitimate Android Auto beta for local compatibility analysis; record version and hash, not APK contents in Git.

## Phase 1: proof of projection
- Establish desktop receiver test harness and reproducible Android build.
- Verify USB, wireless, video, touch, audio focus, disconnect/reconnect.
- Test Haval H7 while parked; report authentication compatibility without bypassing verification.

## Phase 2: original UI
- Compose dashboard, adaptive RHD/LHD layouts, widgets, dock, themes and settings.
- Keep projection transport independent of UI.

## Phase 3: integrations
- Media, navigation, calls, notifications, cluster/HUD where supported.
- Driving-safe interactions; preserve camera and vehicle safety UI priority.

## Phase 4: release
- CI tests, compatibility matrix, signed builds and opt-in updater. No publishing without approval.
