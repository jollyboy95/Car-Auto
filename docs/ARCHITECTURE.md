# Proposed architecture

Car-Auto is an independent phone-side projection application using the existing Android Auto wire protocol, not a modification of Google's APK. No new head unit app should be required on compatible receivers.

Proposed modules: app, core/protocol, core/connection, core/projection, core/audio, core/input, integrations/navigation, integrations/media, integrations/phone, integrations/vehicle, ui/dashboard, ui/widgets, ui/themes, ui/settings, testing.

Kotlin and Compose are candidates, not final choices. Use one audited connection engine, capability negotiation, explicit connection state, redacted diagnostics and test fixtures. Keep vehicle integration optional. Standard Android Auto must remain available as a fallback. Existing proprietary app hosting and factory authentication are not guaranteed.

Development on branches; main unchanged until review. Separate package, signing and update channel from DiConnect.
