# Projection capability plan
Foundation first: preserve working USB/wireless transport and reduced discovery payload. Verify current dashboard build before expanding.

Audit pinned BetterAuto and open Android Auto protocol definitions for service discovery, video sink/display identifiers, negotiated dimensions, density, codecs, input routing, navigation status, maneuvers, distance, ETA and optional cluster/HUD metadata. Record actual supported fields and version differences; do not assume a universal fixed list or that all receivers accept a second video stream.

Read-only audit DiConnect for reusable navigation metadata, cluster rendering, map camera synchronization and vehicle adapters. Reuse compatible owned code without changing DiConnect. Distinguish vehicle-side APIs from phone-side projection APIs.

Implementation gates: (1) working standard dashboard and touch, (2) negotiated capability diagnostics without changing working handshake, (3) navigation metadata on supported receivers, (4) independent secondary display test pattern where negotiated, (5) actual Google Maps main and secondary views via supported integration, (6) synchronized navigation and responsive themes. Google Maps private projection access remains unresolved; do not impersonate Google signatures or bypass authentication. Test parked, retain fallback and isolate each change.