# Google Maps release requirement

User requires actual Google Maps compatibility. Pinned AARE docs/maps-projection.md at 56ffb5228e74669c5a6aa51c421969c898c54571 reports private GMS projection interface, signature permission restriction, unverified device implementation and unfinished launcher, input, audio and location integration. Ordinary app and Shizuku-only access are not supported by that documented approach.

Investigate supported Google integration options and user-authorised Android screen sharing or app display approaches, with explicit consent and driving-safe interaction. Do not assume these provide the native car UI or full touch control. No signature impersonation or credential redistribution. Retain standard Android Auto fallback. Alternative maps and turn metadata alone do not satisfy the user's requirement.

Acceptance: actual Google Maps display, destination search, route guidance, location updates, rerouting, voice audio, day/night, safe input, split/full-screen and reconnect on stock Xiaomi Android 17 and compatible receiver. Record any permission or authentication blockers. Waze separately investigated. No public stable release claim until Google Maps requirement is validated or user explicitly revises it.
