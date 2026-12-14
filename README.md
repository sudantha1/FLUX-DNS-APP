# Flux DNS — Android App

Native Android Command Center for **FluxDNS** private DNS servers (DoT, DoH & UDP/TCP), built with **Jetpack Compose**, **Material 3**, **OkHttp**, and **Kotlinx Serialization**.

## Highlights

- **Aurora Glass UI & 120Hz Motion** — Custom dark obsidian-navy palette with cyan–indigo–violet accents, 120Hz/144Hz high-refresh-rate unlock, spring-driven floating capsule dock, animated counters, and zero-recomposition deferred canvas drawing.
- **Custom XML Vector Brand & Launch Animation** — Adaptive XML vector launcher icon (`ic_launcher_foreground.xml` / `ic_launcher_background.xml` / `ic_launcher_monochrome.xml`), Android 12+ `AnimatedVectorDrawable` splash (`avd_flux_splash.xml`), and a 120fps encrypted-DNS sonar launch intro.
- **Settings-Driven Connection Setup** — Configure your **Dashboard URL**, **Username**, and **Password** on first launch or anytime in **Settings → Dashboard Connection** (passwords encrypted at rest with Android Keystore AES-GCM). Supports dashboards with login enabled or disabled.
- **Overview & Interactive Analytics** — Master filtering toggle, live server telemetry (Rules, Cache, RAM, Goroutines), copyable DoT/DoH/UDP endpoints, time-range & per-device filtering, touch-scrubbable query evolution area chart, Encrypted/Cache/DNSSEC rings, ranked Traffic Intelligence, GAFAM donut chart, and global traffic destinations.
- **Live Query Stream** — 3-second real-time log streaming with pause/resume, instant search, status pills (`All`, `Blocked`, `Cached`, `Resolved`), infinite pagination, one-tap Allow/Deny, and a full Query Inspector sheet.
- **Shield Suite** — Threat Intelligence (`HaGeZi TIF Mini`, `Phishing Army`), DNS Rebinding protection, UDP Flood rate-limiting, Blocking response modes (`ZeroIP`, `NXDOMAIN`, `REFUSED`), Android Private DNS (DoT / Let's Encrypt Auto-TLS), and Parental Controls (SafeSearch, 13 app/game toggles, 7 content categories, and daily Recreation Time schedule).
- **Rules & Lists Hub** — Curated Blocklist catalog + custom remote URLs, manual Denylist, manual Allowlist, and Custom DNS Rewrites (`hostname → IP`).

## Building

GitHub Actions automatically builds signed Release and Debug APKs on every push to `main` (`.github/workflows/build.yml`).

```bash
./gradlew :app:assembleRelease :app:assembleDebug
```