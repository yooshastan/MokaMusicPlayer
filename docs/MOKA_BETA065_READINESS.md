# Beta 6.5 independent readiness (M7–M12)

Accepted rollback: Beta 6.4 v46, 55ef47a4d0eb4ef7849d3038d3a5043778a49c16; owner-reported 12/12 functional checks, CI 46452880669. Do not alter or replace the accepted candidate.

2026-11-30 dependency status: Core #6 and Wonhee #105 document the denied generic socket_device boundary. Keep SELinux enforcing, broker disabled/nonexported, grants empty. No workaround, new transport, SDK version assumption, or kernel module dependency. Hardening RC1 qualification is independent.

## This increment
- Pure local readiness evaluation for hypothetical future authenticated SDK facts. Disabled default; no production caller, provider registration, IPC, permission, background task, settings changes or playback path changes.
- Unit fixtures cover absent/incompatible helper, denied/revoked authorization, incomplete/no evidence, expired/future time, service generation mismatch and default disabled.
- The model is not the shared wire contract or a security boundary. READY only means local readiness for diagnostic presentation, never authorization, verified routing or leak protection.
- Host unit-test CI only: no new device APK or version bump. No new installation needed.

## Next gates
M7: integrate a pinned, accepted SDK only when reference Wonhee integration proves authorized deployment, peer identity, isolation and cleanup. Reconcile the local model against its real semantics, not the reverse.
M8: separate consent, bounded asynchronous request lifecycle, cancellation/timeouts, revocation, restart and no-op fallback. No synchronous IPC on playback paths. Do not enroll before explicit authorization.
M9: TCP observation only if separately supported and approved; Wonhee UDP evidence cannot establish Moka TCP support.
M10: correlate local request/buffering timing with independently scoped evidence; no song IDs, URLs, accounts, tokens, IPs, content or listening history. Never infer verified egress from timing.
M11: optimize only measured bottlenecks; compare repeated cold/warm FLAC starts, seeking, library loads, CPU/memory and overhead against v46.
M12: consolidated device tests on rootless and enhanced environments, helper unavailable/denied/lost/restarted, no network policy change, protected HTTP, Android Auto/DSP/audio regressions, signing provenance and store gates.

No claim of integration completion, measurable performance improvement, signed APK, or hardware qualification from this host-only increment.
