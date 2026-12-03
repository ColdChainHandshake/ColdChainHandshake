# Gate 6 review

Reviewer: a fresh, bounded subagent, 3 Dec 2026. Branch `rebuild/trust-core`, HEAD `ebe955e`. The only difference
between HEAD and `a651719`, where the full proof ran, is documentation (`git diff --stat a651719 ebe955e`: five docs).
Gate 6 (MASTER 5.6) says a fresh subagent checks section 6 item by item and finds no unmet item without a recorded
reason. I tried to show it is not met.

## Verdict

**NOT MET.** One item (12, "no overclaiming text in the app") is unmet and has no recorded reason. A watcher's
Transit screen (the sender, the receiver, a courier after hand-over) shows "CURRENT TEMPERATURE 4.8 °C, WITHIN PRODUCT
RANGE" and never says the reading is simulated. The line that should say so is dead code (G6-1). The fix is small.
Every other item is met, some with a recorded reason and some with reservations (below).

## The 13 items of section 6

| # | Item | Verdict | Evidence checked |
|---|---|---|---|
| 1 | Findings 1 to 16 closed, each with commit and test | MET WITH A RECORDED REASON (plus reservation G6-10) | Finding 5 is open by the owner's switch `HARDWARE = none` (DECISIONS 26 Nov; MASTER 0). Every test named in STATUS's findings table exists (grep, 20 names and 15 classes). The tests exist, but STATUS and FINAL_REPORT give no commit for most findings. I found them with `git log -S` (G6-10). `test16_temperatureFailedQuarantinesShipment` comes from `main`; this branch changed it in `cff7532` and `36a1fce`, so it no longer takes the caller's result |
| 2 | Clean clone builds on Windows with only `JAVA_HOME` and `local.properties` | MET (reservation G6-11) | `gradle.properties` has no `org.gradle.java.home`. `app/build.gradle:26-27` falls back to placeholders without `local.properties`. Clean Windows clone of `0c42310` on 24 Nov: `assembleDebug testDebugUnitTest` succeeded (PROGRESS:914). CI checks out fresh on Linux. Since 24 Nov, `da4e737` and `55bc5c9` changed `app/build.gradle` |
| 3 | CI runs unit tests, lint and database tests | MET (reservation G6-12) | `.github/workflows/ci.yml`: `:core-domain:test testDebugUnitTest testReleaseUnitTest lintDebug assembleRelease`, `supabase test db`, advisors `--fail-on error`, firmware with g++, ASan/UBSan and fuzzing. Run IDs are recorded (47013440293 at `5721d16`); I couldn't check them (no network) |
| 4 | anon has no access; members see only their shipments; readings append-only | MET | pgTAP `0001_lockdown` (35), `0002_deny_by_default` (15). `0003_trust_core.test.sql:151-156`: update and delete of a reading refused (42501). `:335-340`: an outsider sees no shipments, readings, heads, custody or members. The live tests `someoneNotSignedInSeesNothing` and `aStrangerSeesNoneOfAnotherShipment` exist |
| 5 | Tail deletion, edits, re-ordering, gaps, wrong custodian, same-device dual confirmation, clock skew: rejected or flagged, each by a test | MET | `append_readings` (`0002_trust_core.sql:510-590`) raises CC001 (stale head), CC003 (sequence), CC004 (link, hash), CC009 (back-dated) and CC002 (custodian), and sets `clock_ahead`. Each code is asserted in `0003_trust_core.test.sql`; `clock_ahead` at `:366,371`. `RegressionTest.finding2_*` (2) and `ClockSkewDetectorTest` (7) exist. A reading dated ahead is only flagged, and S2 records why (THREAT_MODEL:65) |
| 6 | Heat, freeze, gap verdicts per profile; one alert per excursion; timed escalation with notifications | MET | `RegressionTest.finding3_*`, `finding6_*`, `finding7_*`; `ProductProfileEvaluationTest`; `AlertNotificationsTest.theWorkerEscalatesWhatIsDueNotifiesAndBooksTheNextCheck`. Notification seen on the emulator: `docs/demo/08_alert_notification.png`. The timers ran in WorkManager's test harness, and STATUS says so |
| 7 | PASS, FAIL, UNKNOWN recordable; quarantine and replacement reachable; VVM and shake test captured | MET | `HandoverDecisionTest`, `ShipmentLifecycleTest`, `ShipmentWorkflowTest:151-154` (the app's `requestReplacement`), pgTAP `request_replacement` (`0003:674-683`). Schema `vvm_stage` and `shake_test` (`0002_trust_core.sql:145-147`). Screenshot 05 shows the vial monitor and shake test fields |
| 8 | Recording and sync survive backgrounding, process death, offline | MET WITH A RECORDED REASON | STATUS lists the S24 runs (screen off, deep Doze, kills, 74 and 53 minutes offline). `RecordingServiceTest`, `RecordingLoopTest`, `SyncServiceTest` exist. GPS in deep Doze is recorded as not proven (STATUS "Not proven") |
| 9 | Logger protocol with shared vectors; virtual logger and hardware path verified at handover | MET WITH A RECORDED REASON | `docs/protocol/LOGGER_PROTOCOL.md` and `logger_vectors.json` exist. `VirtualLoggerVectorsTest` (3), `LoggerVectorsTest` (5), `LoggerGattVectorsTest` (7); firmware `Step4Vectors`. There is no hardware path, by the owner's switch (DECISIONS 26 Nov, Gate 4 "met without hardware") |
| 10 | Multi-leg custody works | MET | `MultiLegHandoverTest`, `LiveSupabaseIntegrationTest.aShipmentGoesThroughTwoCouriersBeforeTheReceiver`, `HandoverViewModelTest.aCourierTakingOverFromAnotherCourierStartsRecordingOnTheirPhone`. Device runs `SHIP-2DE57A` and `SHIP-4FCC45` are in PROGRESS and STATUS |
| 11 | No secrets in git history added by you; `local.properties` untouched | MET | I scanned every line added on `main..HEAD`, printing no values. No `sb_secret_`, no JWT-shaped string, no private-key block. `service_role` appears only as the word (the build's refusal code, grants, tests). The password lines read from properties. No `local.properties`, `.jks`, `.keystore`, `keystore.properties` or `.env` path was ever added. `.claude/settings.json:4-11` denies reading and editing `local.properties` |
| 12 | README, THREAT_MODEL, FIELD_TEST, FINAL_REPORT written; no overclaiming text in the app | **NOT MET** | All four documents exist. The app's text fails on G6-1, which has no recorded reason. Lesser overclaims: G6-2 to G6-5 in the app, G6-6 to G6-9 in the docs |
| 13 | HANDOFF lists every action the owner still has to take | MET (reservation G6-13) | HANDOFF items 0 to 9 cover each owner step that FINAL_REPORT lists. But HANDOFF:39-41 describes a PR and pushed tags that don't exist yet (G6-13) |

### Counts checked against PROGRESS's full proof at `a651719`

- **Kotlin `@Test` counts:** `core-domain/src/test` 151. `app/src/test` 568, less 4 live tests, is 564. `testDebug` 79, `testRelease` 3, `androidTest` 3.
- **Runs:** debug 564 + 79 = 643, release 564 + 3 = 567, distinct 797. These match PROGRESS, TEST_PYRAMID and FINAL_REPORT.
- **pgTAP plans:** 35 + 15 + 169 + 19 + 14 + 29 = 281. This matches.
- **TEST_PYRAMID class counts:** the ten attack classes total 103 and the four vector classes total 20, both as stated.
- **README paths:** the paths and presets it names all exist: `tools/device/{drive,rotation_check,offline_restart}.sh`, `tools/protocol/gen_logger_vectors.py`, `firmware/CMakePresets.json` (`host-tests`, `asan-ubsan`, `fuzz`), `docs/demo/` (ten PNGs) and `app/src/androidTest/.../KeystoreDeviceSignerTest.kt`.

## Overclaiming

| Where | Text | Why it overclaims | Suggested fix |
|---|---|---|---|
| `app/src/main/java/com/coldchain/handshake/ui/screens/TransitScreen.kt:375-494` (watching branch); dead lines at `:819` and `:825` | "CURRENT TEMPERATURE", the value, "WITHIN PRODUCT RANGE"; no "simulated" anywhere on a watcher's Transit screen | Implies real temperatures to the sender and the receiver (G6-1) | Show `TemperatureCard.lastReadingLine(…, watching = true)` and `watcherNote` in the watching branch |
| `DispatchScreen.kt:85`, `:327`; Transit log rows | Logger ID prefilled "LOG-902", "Logger ID (as printed on it)"; rows read "LOG-902 • reading 12" (screenshot 07) | Implies a physical logger with a printed ID | No default. Hint "No hardware logger: any label" |
| `TransitScreen.kt:763` | "CURRENT SENSOR READING" | There is no sensor. The line under it does say "simulated" | "CURRENT READING (SIMULATED)" |
| `DispatchScreen.kt:549`; `DispatchViewModel.kt:165` | "Dispatch Shipment (Seal Cargo)"; "Consignment … DISPATCHED and sealed" | Nothing is sealed | "Dispatch Shipment"; "Consignment … dispatched" |
| `HandoverScreen.kt:969` | "OFFICIAL RECORD: PASS" | "Official" suggests an authoritative record. Offline, it is only on the phone (`:333`, `:994`) | "RECORDED: PASS" |
| `app/src/debug/.../ChaosScreen.kt:257-269` | "Cryptographic Tamper Injection … will immediately detect tamper!", "cryptographic tamper detection" | Debug only, but it brings back the wording Gate 5 C8 removed | "the phone's record check finds the changed hash" |
| `DispatchScreen.kt:83`, `:347` | Default places "St. Jude Pharmacy", "City Central Hospital" | These look like real medical institutions in a cold-chain prototype | Neutral placeholders ("Origin A", "Destination B") |
| `README.md:3` | "a record nobody can quietly change" | The database owner (the dashboard's SQL editor) or anyone holding the service-role key can rewrite readings and `chain_heads`. `0001_lockdown.sql:3` leaves `service_role` unchanged, and no trigger guards `readings` or `chain_heads`; the only trigger guards the shipment manifest (`0002_trust_core.sql:317`). FIELD_TEST:53-55 and :82 (B5) say this themselves: only a logger would catch it, and no logger exists | "a record the app's users can't change once the server has it" |
| `docs/THREAT_MODEL.md` (missing row) | No row for a database owner rewriting readings and recomputing the chain | The residual risk is unstated; only the logger-key swap (G4-4, :69) is listed | Add the row: not prevented. The uploading phone's copy would differ; a receiver can't tell without a hardware logger |
| `docs/agent/FINAL_REPORT.md:14-17` | "Holds, on the hosted dev project and real devices: … the server rejects deleted, edited, re-ordered and back-dated readings …" | The rejection tests ran on the local Docker stack (STATUS:70-82). The hosted project has the same schema, by fingerprint, and only honest runs | "Holds on the local Postgres stack (same schema as the dev project); honest handovers on the hosted project with real devices" |
| `README.md:35-36`; `docs/THREAT_MODEL.md:95` | "… and to nobody 30 days after the trip ends" | The rows stay until the owner purges them (HANDOFF item 5), and the database owner can read them. A trip that never ends stays readable | "no app user" |
| `docs/agent/FINAL_REPORT.md:102`; `docs/THREAT_MODEL.md:53` | "Not an app fault"; "a courier's phone off for four days" | The cause was never observed (DECISIONS 3 Dec: "most likely") | "most likely not an app fault"; "a courier's phone that stopped recording for four days" |

Two extra sweeps of every string literal in `app/src/main`, `app/src/debug` and `core-domain/src/main` looked for
safe, real, guarantee, accurate, certif, proven, secur, integrity, seal, verif, live, tamper, witness, proof, authentic
and trusted. They found nothing beyond the rows above. "Live location" is real GPS and is fine.
I found no "tamper-proof", "immutable" or compliance claim in the reader-facing docs. Each of them says "prototype,
not for real vaccine or medicine stock", and so does the sign-in screen (`SignInScreen.kt:37`). The Handover screen is
honest: "This shows which phone uploaded, not that the readings are true."

## Findings

| ID | Severity | Where | What | Fix |
|---|---|---|---|---|
| G6-1 | **High (blocks item 12)** | `TransitScreen.kt:819`, `:825`, inside the courier branch `} else {` at `:649`; watching branch `:375-648` | `isMonitorMode` is always false in the courier branch. So `lastReadingLine(…, isMonitorMode)` never says "simulated on the courier's phone", and `watcherNote` is always null. A watcher sees an unlabelled "CURRENT TEMPERATURE" (screenshot `07_final_state_accepted.png`) and never the silence note. PROGRESS:402-404 (`8a9630d`) says both are shown. Gate 5 S4, R3 and mutants 8 and 27 were judged on a function the screen never renders. Only `TemperatureCardTest` covers it; no Compose test reads a watcher's text. Unchanged since `8a9630d` (27 Nov) | Move both calls under the watching card. Add `TransitScreenTest` cases: a watcher sees "simulated on the courier's phone", and the silence note past `maxSilenceMs`; see each fail first. Correct PROGRESS 27 Nov and add a note to `gate5_review.md` S4 |
| G6-2 | Low | `DispatchScreen.kt:85`, `:327` | Prefilled "LOG-902" with "as printed on it". Log rows show "LOG-902 • reading N" | No default; say no hardware logger exists |
| G6-3 | Low | `TransitScreen.kt:763` | "CURRENT SENSOR READING" | "CURRENT READING (SIMULATED)" |
| G6-4 | Low | `DispatchScreen.kt:549`, `DispatchViewModel.kt:165` | "Seal Cargo", "DISPATCHED and sealed" | Drop "seal" |
| G6-5 | Low | `HandoverScreen.kt:969` | "OFFICIAL RECORD" | "RECORDED" |
| G6-6 | Medium | `README.md:3`, `docs/THREAT_MODEL.md` | "nobody can quietly change". The database owner or the service-role key can rewrite `readings` and `chain_heads`: no trigger guards them. The threat model has no row for this; FIELD_TEST B5 implies it | Reword; add the row |
| G6-7 | Low | `FINAL_REPORT.md:14-17` | Server rejections listed as holding "on the hosted dev project" | Say local stack, same schema |
| G6-8 | Low | `README.md:35-36`, `THREAT_MODEL.md:95` | "to nobody 30 days after" | "no app user" |
| G6-9 | Low | `FINAL_REPORT.md:102`, `THREAT_MODEL.md:53` | An unobserved cause stated as fact | "most likely"; "stopped recording" |
| G6-10 | Medium (item 1 reservation) | PROGRESS:1675, STATUS findings table, FINAL_REPORT:69-88 | The checklist needs "the commit and test" for each finding. Most rows give a test only | Add a column "commit that added the fix or its cited test". My candidates, from `git log -S` on the cited tests and `--diff-filter=A` on the migrations; check each before copying: 1 `67aa2aa` (0001_lockdown); 2 `adf006d` (0002_trust_core), `91fbf99`; 3 `14ebab9`; 4 `adf006d`, `3f53519`; 6 `14ebab9`; 7 `be3d59b`, `e21b382`; 8 `cff7532`; 9 `229cefc`, `e942e87`, `2e73ea1`; 10 `91fbf99`; 11 `1a4691c`; 12 `3f53519`; 13 `cff7532`, `36a1fce`; 14 `837aa9c`, `a3d6ab6`; 15 `1bbe4cc`, `8cbdf71`; 16 `ca9c39c`, `d20b448` (CI), `03ddefc` |
| G6-11 | Low (item 2 reservation) | PROGRESS:914 | The only Windows clean-clone build is `0c42310` (24 Nov). It predates `da4e737` and `55bc5c9`, which changed `app/build.gradle` | Clone HEAD on D:, run `assembleDebug` with only `JAVA_HOME` and `ANDROID_HOME`, record it |
| G6-12 | Low (item 3 reservation) | PROGRESS:8 | The last recorded green CI run (`5721d16`) predates `44cb403`: app code, migration `0006`, two new pgTAP checks | Record a green run on HEAD before tagging `gate-6` |
| G6-13 | Low (item 13 reservation) | `HANDOFF.md:39-41`; DECISIONS:181 | Says a draft PR "is open" and `gate-0` to `gate-6` "are pushed". Neither is true at HEAD: `gate-6` doesn't exist, and PROGRESS:21 lists both as next. The recorded push policy says "never a tag", and no entry records the owner allowing tag pushes | Record the owner's permission in DECISIONS, or reword HANDOFF until it happens |
| G6-14 | Info | `docs/demo/README.md:3` vs `:10` | "Taken on 3 Dec", but row 01 is from 28 Nov | "28 Nov and 3 Dec" |
| G6-15 | Info | `CLAUDE.md` ("`PUSH_POLICY` is `local-only`: never push"), MASTER section 0 | Stale against DECISIONS 26 Nov (`push-branch`, `FIRMWARE_OWNER = claude`) | Point to DECISIONS for the switches in force |

## Commands run (read-only; no Gradle, Docker, device or MCP)

```text
git log --oneline -25; git status --short                      ebe955e at HEAD; clean
git show --stat ebe955e 44cb403 a651719; git tag -l             gate-0 … gate-5 (no gate-6)
git diff --stat a651719 ebe955e                                 5 files, docs only
git branch -vv; git log origin/rebuild/trust-core -1            origin ref at ebe955e
git ls-remote --tags origin                                     (empty output; one network read, run before I noted the no-network rule)
grep -n "plan(" supabase/tests/database/*.sql                   35, 15, 169, 19, 14, 29 = 281
grep -rh "@Test" per source set                                 151 | 568 (4 live) | 79 | 3 | 3
grep "@Test" per attack and vector class                        23 4 2 22 15 7 2 14 9 5 = 103; 5 5 3 7 = 20
grep for 20 cited test names and 15 classes                     all found
git log -S<test> main..HEAD                                     commits listed in G6-10
git log -p main..HEAD, secret patterns, values masked           no sb_secret, JWT or private key; service_role as a word only
git log --diff-filter=A --name-only main..HEAD | grep sensitive (none)
awk top-level branches of TransitScreen.kt                      317 if (no shipment) | 375 else if (isMonitorMode) | 649 else | 1063
git show 8a9630d:…/TransitScreen.kt | grep                      watcherNote already inside the courier branch (623 else, 798 note)
grep tests for "simulated on" / "had reached the server"        no screen test; only TemperatureCardTest
Read docs/demo/07_final_state_accepted.png                      watcher: CURRENT TEMPERATURE 4.8°C, no "simulated", rows "LOG-902 • reading N"
grep -n -i "trigger|service_role" supabase/migrations/*.sql      only the manifest trigger; service_role unchanged by 0001
PROGRESS:865-978 (hosted Blocks 1 and 3) grep refus|CC0|stale   only anon's 42501 and a wrong key; no chain attack on hosted
git log --diff-filter=A -- 0001_lockdown.sql 0002_trust_core.sql   adf006d, 67aa2aa
git merge-base --is-ancestor <each commit in G6-10> HEAD        all ok
two string sweeps for overclaim words                           only the rows already listed
git status --short                                              ?? docs/agent/gate6_review.md
```
