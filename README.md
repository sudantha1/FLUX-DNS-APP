# Flux DNS — Android App

Native Android Command Center for **FluxDNS** private DNS servers (DoT, DoH & UDP/TCP), built with **Jetpack Compose**, **Material 3**, **OkHttp**, and **Kotlinx Serialization**.

## Highlights

- **Midnight UI & Adaptive Motion** — Midnight-navy surfaces, sapphire accents, an animated floating navigation dock, spring-based controls, animated metrics, and a frame-synchronized launch handoff. The app requests the highest available display refresh rate without assuming a fixed frame rate.
- **Single-Owner Launch Animation** — The Android splash and Compose intro share the same static vector mark and background; Compose owns the ring and word reveal. Dashboard requests run in parallel while the intro is visible, with a bounded wait for slow or offline servers.
- **Settings-Driven Connection Setup** — Configure your **Dashboard URL**, **Username**, and **Password** on first launch or anytime in **Settings → Dashboard Connection** (passwords encrypted at rest with Android Keystore AES-GCM). Supports dashboards with login enabled or disabled.
- **Overview & Interactive Analytics** — Master filtering toggle, live server telemetry (Rules, Cache, RAM, Goroutines), copyable DoT/DoH/UDP endpoints, time-range & per-device filtering, touch-scrubbable query evolution area chart, Encrypted/Cache/DNSSEC rings, ranked Traffic Intelligence, GAFAM donut chart, and global traffic destinations. The last non-secret dashboard snapshot is cached locally for fast reopen and refreshed on launch.
- **Live Query Stream** — 3-second real-time log streaming with pause/resume, instant search, status pills (`All`, `Blocked`, `Cached`, `Resolved`), infinite pagination, one-tap Allow/Deny, and a full Query Inspector sheet.
- **Shield Suite** — Threat Intelligence (`HaGeZi TIF Mini`, `Phishing Army`), DNS Rebinding protection, UDP Flood rate-limiting, Blocking response modes (`ZeroIP`, `NXDOMAIN`, `REFUSED`), Android Private DNS (DoT / Let's Encrypt Auto-TLS), and Parental Controls (SafeSearch, 13 app/game toggles, 7 content categories, and daily Recreation Time schedule).
- **Rules & Lists Hub** — Curated Blocklist catalog + custom remote URLs, manual Denylist, manual Allowlist, and Custom DNS Rewrites (`hostname → IP`).

## Building

GitHub Actions runs unit tests and builds signed Release and Debug APKs on pushes to `main` and `arena/**`, and on pull requests or manual dispatch (`.github/workflows/build.yml`). The universal release APK is available as an Actions artifact.

```bash
./gradlew :app:testDebugUnitTest :app:assembleRelease :app:assembleDebug
```