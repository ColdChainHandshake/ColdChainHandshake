# Final report: the Cold Chain Handshake rebuild

Branch `rebuild/trust-core`, 30 Oct to 3 Dec 2026, against `docs/agent/MASTER_PROMPT.md`. This is a prototype, not
for real vaccine or medicine stock. Every temperature reading is simulated on the courier's phone, and no hardware
logger was used (`HARDWARE = none`). What is proven, and on what, is in `docs/agent/STATUS.md`. This report summarises
it; the evidence for each line is in `docs/agent/PROGRESS.md` and `DECISIONS.md`.

## The target sentence, and how far it holds

> A logger that keeps its own history travels in a cooler; at handover the receiver's phone reads that history, each
> person confirms on their own device under their own login, and the server rejects a deleted, edited, re-ordered or
> back-dated reading.

- **Holds, on the hosted dev project and real devices:**
  - each person confirms on their own device under their own login;
  - custody moves only on two confirmations of the same history from two devices.
- **Holds on the local Docker stack, with the same migrations as the dev project:** the server rejects deleted,
  edited, re-ordered and back-dated readings, and uploads by anyone without custody (pgTAP and the live test). The
  attack tests ran there, not against the hosted project. The hosted schema's fingerprint (definitions, constraints,
  policies, privileges) matched the local one on 24 Nov, and every later migration was applied to both from the same
  file (STATUS).
- **Not prevented:** someone with the database owner's or the service-role key can rewrite readings and chain heads.
  A phone that still holds its own copy should see that it no longer matches (reasoned, not tested this way round);
  only a hardware logger keeping its own signed
  history would catch it on every phone (THREAT_MODEL).
- **Holds in code and tests, not with hardware:**
  - the logger protocol, a virtual logger and the firmware library agree on shared test vectors;
  - the receiver's check of a logger's signed history catches edits, cuts, replays, forks and withheld history.
  - On a device this has run only in the debug app's local mode, where the virtual logger is on the same phone.
- **Does not hold:** there is no logger in a cooler. The readings come from a simulator on the courier's phone, so a
  courier who controls their phone can invent them (finding 5, left open by the owner's switch).

## What changed, by phase

| Phase | What it did | Gate |
|---|---|---|
| 0, recon | Branch, baseline numbers (`BASELINE.md`), the check of findings 1 to 16, environment and handoff files, audit tests that show the bugs | `gate-0` `6129f8b` (30 Oct) |
| 1, lock down | Every table denies the anonymous role; the old demo project out of bounds (later deleted by the owner); a clean clone builds with `JAVA_HOME` alone; default tests offline; CI | `gate-1` `cf2a460` (24 Nov) |
| 2, safety logic | `:core-domain` module; heat, freeze and gaps per product profile; one alert per excursion; timed escalation; every lifecycle transition; PASS, FAIL and UNKNOWN | `gate-2` `f8507ce` (7 Nov) |
| 3, server trust | Supabase Auth with email codes; members-only reads; writes only through checked functions; hash chain v2 recomputed on the server; device keys in the Android Keystore; two-person handover by device | `gate-3` `87d130e` (24 Nov) |
| 4, logger as witness | `LOGGER_PROTOCOL.md` (BLE GATT, ECDSA P-256, paging, replay protection); shared vectors; the virtual logger; Bluetooth ingestion behind the repository; the receiver's logger check at handover; the firmware library (`FIRMWARE_OWNER = claude`); logger enrolment at creation | `gate-4` `e179af3` (28 Nov), met without hardware |
| 5, architecture and background | ViewModels and Hilt; a foreground recording service (`connectedDevice|location`); WorkManager sync; GPS queued in Room; incremental history; multi-leg custody; opaque QR codes; Android audits; R8 release build signed from the environment | `gate-5` `9f54987` (28 Nov) |
| 6, verification and hand-off | Location privacy (S8, migrations `0005` and `0006` on dev); the Gate 5 leftovers (R2, mutant 28, rotation scripted); the test pyramid; device runs (a four-day gap caught, the R8 multi-leg demo, the local-mode logger check) and screenshots; seven fixes from those runs; FIELD_TEST, THREAT_MODEL, README; the security pass and branch review (five findings fixed); this report | `gate-6` (below) |

## Tests, before and after

| | At the start (`BASELINE.md`, 30 Oct) | At the end (Gate 6's full proof at `5887de5`, 3 Dec) |
|---|---|---|
| Domain (`:core-domain:test`) | no domain module | 151 |
| App, debug build | 159 (plus 5 audit tests added that day), 8 live tests not run | 647 |
| App, release build | not run | 567 |
| Distinct Kotlin tests on the JVM | 164 | 801 |
| Database (pgTAP) | none | 281 |
| Firmware host tests | none | 39 |
| Instrumented | none | 3 (`KeystoreDeviceSignerTest`, on the S24 and the emulator) |
| Live integration (opt-in) | 8 written, never run | 4, run against the local stack (and the pinned Gate 3 build's 3) |
| Lint | not run | 0 errors, 12 warnings (`audit_5_5.md`) |
| CI | none | GitHub Actions: domain and app tests for both builds, lint, release build, pgTAP and advisors, firmware with sanitizers and fuzzing |

The test pyramid, with the kinds of test, is in `docs/TEST_PYRAMID.md`.

## Every gate

| Gate | Commit | Evidence | Review |
|---|---|---|---|
| 0 | `6129f8b` | `BASELINE.md`; PROGRESS "Gate 0" | Fresh reviewer, 30 Oct: criteria 3 and 5 failed, then fixed (PROGRESS) |
| 1 | `cf2a460` | The dev project's own advisors; a clean clone's build; the hosted deny-by-default queries (PROGRESS, Gate 1) | Gate 1 reviewer, 30 Oct (DECISIONS "Gate 1 review") |
| 2 | `f8507ce` | Domain tests for every rule (PROGRESS, Gate 2) | `gate2_review.md` |
| 3 | `87d130e` | `SHIP-3E4005` on the dev project: two devices, two confirmations, ACCEPTED (STATUS) | `security_review.md` (`gate-2..HEAD`, 24 Nov, read-only agent) |
| 4 | `e179af3` | Full proof at `9618514`; CI run 46158092337 | `gate4_review.md`: not met, then met with reservations, then met (Re-check 2) |
| 5 | `9f54987` | Full proof in four pieces; CI run 46100511408; the S24 kill, Doze, offline and rotation runs | `gate5_review.md`: not met, then met with reservations, then the full proof |
| 6 | tagged once the re-check says MET (STATUS "Gates", PROGRESS) | Full proof in five pieces at `5887de5`; the clean-clone build at `673075a` (G6-11); CI runs 47131475820 (`f50d4c1`) and 47134945658 (`46bce56`), then CI on the tagged commit | `gate6_review.md` |

Also: the Gate 5 reviewer's manual security review of `gate-3..HEAD` (S1 to S12, in `gate5_review.md`), and
`security_review_phase6.md` (`gate-4..HEAD`: no findings at confidence 8 or above).

## The 16 findings at the end

| # | Commit (the fix, or its cited test) | Finding | End state |
|---|---|---|---|
| 1 | `67aa2aa` | Anyone with the APK could read and write the cloud data | Closed: deny-by-default, proven on Docker and the dev project; the old demo project deleted by the owner |
| 2 | `adf006d`, `91fbf99` | Deleting or rewriting the hash chain went unnoticed | Closed: the server recomputes every hash and needs the next sequence; tail deletion caught by the head |
| 3 | `14ebab9` | Freezing was never a breach | Closed (domain tests) |
| 4 | `adf006d`, `3f53519` | Two checkboxes on one phone stood in for two signatures | Closed: two people, two devices, proven on the dev project |
| 5 | open (`cfb2e85`, `5a3a11b`) | No sensor, simulated readings | **Open by the owner's switch** (`HARDWARE = none`): the protocol, virtual logger, firmware library and handover check are built and tested; no hardware |
| 6 | `14ebab9` | Data gaps counted as safe | Closed: a gap is UNKNOWN; on devices, a four-day gap gave UNKNOWN and QUARANTINED (3 Dec) |
| 7 | `be3d59b`, `e21b382` | A new alert every tick, no escalation | Closed: one alert per excursion, escalation on a timer; an alert's notification seen on a device (3 Dec) |
| 8 | `cff7532` | A FAIL couldn't be recorded; some statuses never set | Closed |
| 9 | `9599fbf`, `229cefc`, `e942e87`, `2e73ea1` | Recording, sync and GPS stopped when the screen changed | Closed: a foreground service, proven on the S24 (screen off, Doze, kills, 74 minutes offline). GPS in deep Doze not proven |
| 10 | `91fbf99` | An app update could wipe the database | Closed: Room migrations with recorded hashes; 797 readings kept through 4 → 5 on the S24 |
| 11 | `1a4691c` | The receiver re-downloaded everything every 3 s | Closed: incremental, backing off to 30 s; measured on the dev project |
| 12 | `3f53519` | The QR code was trusted text | Closed: a code is only an ID to look up |
| 13 | `cff7532`, `36a1fce` | The handover trusted the caller's temperature result | Closed: the verdict is worked out from the readings |
| 14 | `837aa9c`, `a3d6ab6` | Only one handover per shipment | Closed: multi-leg, proven on devices (`SHIP-2DE57A`, `SHIP-4FCC45`) |
| 15 | `1bbe4cc`, `8cbdf71` | No ViewModels, global state, demo code in production | Closed: ViewModels and Hilt; debug tools only in the debug build |
| 16 | `ca9c39c`, `d20b448`, `03ddefc` | Build pinned to one PC, a test hit a live server, old SDK, no CI | Closed: clean-clone build, offline tests, CI on GitHub |

## Open issues

- **Finding 5, by the owner's switch:** no hardware logger; readings are simulated on the courier's phone.
- **GPS in deep Doze:** not proven (GPS with the screen off and the network on is).
- **S2:** a modified courier app can date readings ahead to cover the time until the receiver confirms; the server
  only flags `clock_ahead`. Moot while readings are simulated on the courier's phone; with a logger it needs the
  logger's key.
- **S9:** the firmware library can build about 400 KB for one history request; cap and stream before any board.
- **S10:** a receiver can quarantine during a courier-to-courier handover (it only ever holds a shipment back).
- **G4-4:** the enrolled logger key is locked but not in the genesis hash, so a receiver trusts the server's copy;
  kept for the pinned Gate 3 app.
- **29 Nov:** the S24 stopped recording `SHIP-010819`; the owner's answer is that it most likely ran out of battery or
  was switched off overnight. Most likely not an app fault, since it wasn't observed; the four-day gap was caught.
- **The database owner or the service-role key** can rewrite readings and chain heads; not prevented (THREAT_MODEL).
- Display-only items left as rated: R3 and R4 (Gate 5), "Taking Over" pre-selecting the person who handed over.

## The owner's remaining steps

In `docs/agent/HANDOFF.md`, with exact steps:
- the OTP expiry (600 s or less);
- leaked-password protection;
- back up `D:\cch-keys`;
- schedule the location purge or enable `pg_cron`;
- optionally delete the three false alerts;
- Play declarations if the app is ever published;
- review and merge the draft PR;
- a fresh email code if the emulator's debug install is needed signed in again.
