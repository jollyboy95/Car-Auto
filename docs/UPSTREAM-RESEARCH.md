# Upstream research

Initial README and root directory review, 2026-12-13. No code imported or tested.

| Upstream | Candidate use | Licence status |
|---|---|---|
| https://github.com/prototux/AARE | Phone-side transport, app hosting, media, desktop receiver | GPL-3.0 per README |
| https://github.com/simoneluconi/BetterAuto | Kotlin transport, Compose rendering, H.264, widgets | GPL-3.0 repository metadata |
| https://github.com/mretallack/AndroidAuto | USB stability, focus, diagnostics | GPL-3.0 repository metadata |
| https://github.com/mrmees/open-android-auto | Protocol schemas, 17.3 capabilities | Verify before import |
| https://github.com/tomasz-grobelny/AACS | Historical transport architecture | GPL-3.0 repository metadata |

Next: pin upstream commits, audit file-level licences and dependencies, compare build and test results, choose one transport implementation rather than merging competing stacks. Preserve attribution. Factory authentication is unresolved; use authorised credentials and supported test receivers only. Do not commit proprietary APKs, extracted credentials or Google code. Beta APK version and provenance require verification before analysis.
