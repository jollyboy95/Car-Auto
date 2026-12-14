# Car-Auto

Car-Auto is an experimental Android phone-side automotive projection project focused on flexible, responsive dashboards and vehicle compatibility.

**Development preview — not ready for general use.** Test only while parked. Car-Auto is an independent project, not affiliated with Google or BetterAuto.

## ⚠️ Experimental software — use at your own risk

Car-Auto is an independent, experimental custom software project. It is not an official Google, Android Auto, BetterAuto or vehicle manufacturer product. It has not undergone comprehensive compatibility, reliability or automotive safety testing.

Installation and use are voluntary and at your own risk. Compatibility with any particular phone, vehicle, infotainment system or instrument cluster is not guaranteed. Unexpected behaviour, connection failures, software instability, data loss, device malfunction or interference with vehicle display functions may occur.

Test only while safely parked. Do not rely on Car-Auto for safety-critical information, vehicle warnings or essential driving functions. Stop using it immediately if it interferes with normal vehicle operation. Keep a supported factory configuration available and back up relevant data before testing.

To the maximum extent permitted by applicable law, the software is provided **AS IS**, without warranties or guarantees of any kind. The maintainers and contributors disclaim liability for damage, loss, malfunction, repair costs or other consequences arising from installation, modification or use of the software, subject to applicable law and the warranty and liability provisions of the GNU GPL version 3.

Nothing in this disclaimer excludes, restricts or modifies any rights, guarantees, remedies or liabilities that cannot lawfully be excluded, including under applicable Australian Consumer Law.

By choosing to install or test Car-Auto, you acknowledge its experimental nature and the risks described above.

## Current status

- Initial wired and wireless projection tested successfully on a 2026 Haval H7 Vanta Hybrid using a modified BetterAuto foundation and a reduced discovery payload.
- Original dashboard, touch diagnostics, branding, clock and battery display are under development; latest compilation and vehicle validation are pending.
- Google Maps projection, independent cluster map rendering, HUD navigation, Gemini, notifications and full media/phone controls are goals, not verified working features.

## Roadmap

1. Stable projection, dashboard and touch input.
2. Vehicle capability negotiation and responsive layouts.
3. Live media, phone status, calls, notifications and voice assistance.
4. Navigation metadata and independent secondary display support.
5. Actual Google Maps integration and synchronized main/cluster navigation, subject to supported interfaces.
6. Custom themes, widgets and optional vehicle adapters.

See [core requirements](docs/CORE-FEATURE-REQUIREMENTS.md) and [projection plan](docs/PROJECTION-CAPABILITY-PLAN.md).

## Acknowledgements and upstream foundation

Car-Auto is a modified derivative of [BetterAuto](https://github.com/simoneluconi/BetterAuto), originally developed by **simoneluconi and BetterAuto contributors**. Their work provides the initial phone-side projection and transport foundation. We gratefully acknowledge their contributions.

The current build pins upstream commit [6304d56b91f0ae2cfe21449684e524e95f386fef](https://github.com/simoneluconi/BetterAuto/tree/6304d56b91f0ae2cfe21449684e524e95f386fef). Car-Auto modifications include discovery diagnostics, branding and a custom projected dashboard. Original upstream copyright and license notices must be retained.

Compatible components from the separately maintained DiConnect project may be reused after compatibility and license review. Other upstream dependencies retain their applicable licenses and attribution.

## License and source

The BetterAuto-derived work is distributed under the GNU General Public License version 3, as set out in [LICENSE](LICENSE), subject to applicable upstream notices. See the upstream repository for original authorship and notices.

The build workflow checks out the pinned upstream source, applies [our modifications](connection-test/patch.py), and packages the APK with a corresponding source archive. Before public binary distribution, verify that complete corresponding source, build scripts, license texts, notices and modification notices are supplied in accordance with GPL requirements. No proprietary Google code or credentials are included intentionally.

## Development builds

See [GitHub Actions](https://github.com/jollyboy95/Car-Auto/actions) for experimental build results. Development takes place on `development/foundation`; public releases require separate approval.

Google Maps, Android Auto and Gemini are Google products. Their names describe intended interoperability, not endorsement or affiliation. Their proprietary interfaces are not assumed to be available to this project.
