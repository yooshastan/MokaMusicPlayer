# Moka Beta 6.4 standalone preview — acceptance

Candidate: 4.0.0-beta06.4-standalone-preview (versionCode 46), package com.mokamusic.player. No Core IPC, grants, kernel hooks, or requirement for root. Keep private HTTP bound to a unique Android-recognized VPN; kernel-only route remains unsupported. The offline preflight is advisory and not egress proof.

## Software checks
- Exact-head CI: unit tests, debug APK, Android test APK compilation, release lint. Download only successful matching artifacts; compare SHA256SUMS.
- Local release build must use the existing matching signing identity; compare installed and actual store APK public certificates independently. Preview must not be published to Uptodown. Do not uninstall or rotate keys merely to force installation.
- Host regressions cover route-policy refusal, TLS failure, transient retries, buffering recovery/cancellation, stale clock and retention. No app credentials, content or endpoints in local timing export.

## Consolidated device session
Use Samsung A36 (standard/rootless) and Pixel 8a (enhanced environment); preserve existing settings and library. Record version/signature, Android version and route mode, not identifiers or URLs.
1. Verify local FLAC/WAV, original network FLAC, WMA compatibility, DSP on/off, USB and Bluetooth, volume safety, gapless/track transitions, seeking, queue/shuffle, Android Auto.
2. Verify HTTPS Navidrome independently on Wi-Fi and cellular; Tailscale HTTPS; private numeric HTTP via Android VPN (WireGuard/Tailscale/Wonhee Standard or Enhanced only if Android exposes an approved route). No automatic cleartext fallback on VPN loss, route ambiguity or kernel-only setup. Check independent network evidence, not the offline UI label.
3. Change server/credentials after disconnect; confirm saved login, forget, cancellation and stream probe behavior; certificate refusal and unavailable VPN should fail immediately without redundant retries.
4. In Navidrome settings record Login check and First album page timing after reconnect, and Stream check timing after pressing the existing test button. These are end-to-end request durations, not throughput or FLAC first-audio time. Record at least five cold and five warm FLAC starts, seek latency, stall count/duration, album/library loads, and CPU/memory under same server/file/device/network/DSP conditions versus baseline. Use monotonic timing where available; report median and range. No performance claim before measurements. Export local playback snapshot only by explicit action; no song/server details. Timing does not establish actual route or kernel evidence.
5. Toggle Wonhee Home/Exit assignments and repeat reconnect/loss cases; verify YS Hardening and AFWall+ behavior without changing policy. Rootless Moka must work with Core and Hardening absent. KPM excluded.
6. Record each test as pass/fail/not run, sanitized evidence and regressions. Never infer device acceptance from CI.

## Future integration gate
Wait for accepted Wonhee/Core SDK and security contract. Moka consumes only separately approved read-only capabilities with authenticated caller/capability isolation, bounded timeouts, stale/unknown handling, lifecycle/revocation and no-op fallback. TCP support is not implied by Wonhee UDP. No synchronous IPC on playback paths, no automatic firewall or routing changes, and no sensitive data or cloud telemetry. Prepare fake denied/absent/restarted/expired capability fixtures against the accepted SDK before enrollment.

This is a first standalone engineering increment, not a complete performance optimization or validated signed release.
