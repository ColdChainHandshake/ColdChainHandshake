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

## Re-check (3 Dec, evening)

Reviewer: a fresh, bounded subagent. Branch `rebuild/trust-core`, HEAD `f50d4c1`. I read the fixes in `6492bc7..f50d4c1`,
ran one targeted test class twice (once with two mutants) and swept the app's text and the reader-facing docs again.
No device, Docker, MCP or network.

**Verdict: MET WITH RESERVATIONS.** G6-1, the only blocker, is fixed, and both of its tests kill their mutants. Every
other finding is closed except G6-12 (CI on a commit that holds the fixes), which DECISIONS defers to before the tag.
Every section-6 item is met or has a recorded reason. New findings G6-16 to G6-19 are reservations, not blockers.

### The earlier findings

| ID | State | Evidence |
|---|---|---|
| G6-1 | CLOSED | `6492bc7` moves `lastReadingLine(…, watching = true)` and `watcherNote` into the watching branch (`TransitScreen.kt:494-519`); the courier branch keeps `watching = false` (`:848`). Tests `TransitScreenTest.aWatcherIsToldTheReadingsAreSimulatedOnTheCouriersPhone` and `aWatcherSeesWhenNothingNewHasReachedTheServerForTooLong` (`6492bc7`, `b3075d5`) wait for "simulated on the courier's phone" and "had reached the server when this phone checked". Both strings come only from `TemperatureCard.kt:27-28,54`. My run: 4 of 4 pass. With two mutants (`watching = false` in the watcher's card; the watcher's note forced to null), both tests failed on their own `waitUntil` timeouts. The other two passed. Reverted |
| G6-2 | CLOSED | `2d39ef0`: default "LABEL-01", label "Logger label (no hardware logger is read)" (`DispatchScreen.kt:328`). Residue in G6-17 |
| G6-3 | CLOSED | `TransitScreen.kt:792` "CURRENT READING (SIMULATED)" |
| G6-4 | CLOSED | "Dispatch Shipment" (`DispatchScreen.kt`); banner "… dispatched, on this phone only" (`DispatchViewModel.kt:165`), on the local-only path (the server path at `:157` has its own banner). `DispatchScreenTest` updated. No "seal" left in `app/src` or `tools/` |
| G6-5 | CLOSED | `HandoverScreen.kt:969` "RECORDED: …" |
| G6-6 | CLOSED | `README.md:3-4` now says the people handling the record can't quietly change it, and the database's owner can. This doesn't contradict `README.md:13` (a courier can invent readings): inventing is not changing a stored record. `THREAT_MODEL.md` has the new row for the owner or the service-role key: "Not prevented" |
| G6-7 | CLOSED | `FINAL_REPORT.md:17-21`: the rejections hold on the local Docker stack, with the same migrations; the attack tests didn't run on the hosted project |
| G6-8 | CLOSED | `README.md:36`, `THREAT_MODEL.md:96` say "no app user" and that the rows stay until purged. Residue: `STATUS.md:81` (G6-19) |
| G6-9 | CLOSED | `FINAL_REPORT.md:108-109` "Most likely not an app fault"; `THREAT_MODEL.md` "stopped recording … (most likely switched off or out of battery)"; `STATUS.md` reworded too |
| G6-10 | CLOSED | A Commit column in `STATUS.md:182-197` and `FINAL_REPORT.md:80-95`. All 23 commits are ancestors of HEAD. Spot checks with `git log -S`: finding 3 `14ebab9`, 10 `91fbf99`, 11 `1a4691c`, 12 `3f53519` and 8 `cff7532` each add the cited test. Finding 7's test first appears in `fcf04f9`. `be3d59b` is the fix, which the column allows ("the fix, or its cited test") |
| G6-11 | CLOSED (on the record) | PROGRESS:17-24: a fresh clone on D:, `local.properties` with `sdk.dir` only, `JAVA_HOME` and `ANDROID_HOME`. At `6324243`: 645 tests, 1 failure ("Database is closed", a reading left in flight by `RecordingServiceTest`). At `673075a`: `BUILD SUCCESSFUL in 2m 22s`, 645, 0 failures. The fix (`RecordingServiceTest.kt:114`) waits on the simulator's tick mutex (`TemperatureSimulator.kt:177`), so it is a real wait, not a sleep. `673075a..HEAD` changes docs only. I didn't repeat the clone |
| G6-12 | **OPEN** (recorded reason) | The last recorded green CI is `ebe955e` (run 47076679322, PROGRESS:27). That run predates every code fix (`6492bc7`, `2d39ef0`, `673075a`). The remote-tracking ref is at `f50d4c1`, but no run on it is recorded. DECISIONS 3 Dec (evening) says "G6-12 CI on HEAD before the tag". Record that run before tagging `gate-6` |
| G6-13 | CLOSED | `HANDOFF.md:39-41` now says "Not open yet". DECISIONS 3 Dec (evening) records the owner's permission to push the gate tags and open a draft PR. I can't confirm that the owner gave it, only that it is recorded |
| G6-14 | CLOSED | `docs/demo/README.md:3`: `01` on 28 Nov, the rest on 3 Dec, all builds of `a14ecc1` (committed 28 Nov 21:13). It also says later commits changed some wording |
| G6-15 | CLOSED | `CLAUDE.md` points to the latest switches in DECISIONS, which override MASTER section 0 |

### The 13 items of section 6

| # | Item | Verdict | Evidence now |
|---|---|---|---|
| 1 | Findings 1 to 16, commit and test | MET WITH A RECORDED REASON | Commit and test per finding (G6-10). Finding 5 is open by `HARDWARE = none` |
| 2 | Clean clone builds on Windows | MET | G6-11, at `673075a`: 645 tests, 0 failures. HEAD differs by docs only |
| 3 | CI runs unit tests, lint, database tests | MET (reservation G6-12) | `ci.yml` unchanged since the first review. No CI run is recorded on a commit that holds the fixes |
| 4 | anon none; members only; append-only | MET | `supabase/` unchanged since `a651719`. pgTAP plans 35+15+169+19+14+29 = 281 |
| 5 | Chain attacks rejected or flagged | MET | Unchanged since the first review (CC001 to CC009, `clock_ahead`, `RegressionTest.finding2_*`) |
| 6 | Verdicts, one alert, escalation | MET | Unchanged. Notification body seen in `08_alert_notification.png` |
| 7 | PASS, FAIL, UNKNOWN; quarantine; VVM and shake test | MET | Unchanged. Vial monitor and shake test fields in `05_…png` |
| 8 | Survives background, death, offline | MET WITH A RECORDED REASON | Unchanged. GPS in deep Doze is not proven (STATUS) |
| 9 | Logger protocol, vectors, handover check | MET WITH A RECORDED REASON | Unchanged. No hardware, by the owner's switch |
| 10 | Multi-leg custody | MET | Unchanged |
| 11 | No secrets; `local.properties` untouched | MET | Lines added in `ebe955e..HEAD`: the only pattern match is the earlier review's own sentence. No sensitive path added |
| 12 | Docs written; no overclaiming in the app | MET WITH RESERVATIONS (G6-16, G6-17) | G6-1 to G6-5 fixed. A watcher's Transit screen now says the readings are simulated, and a test proves it |
| 13 | HANDOFF lists every owner action | MET | G6-13 closed; items 0 to 9 unchanged |

Counts checked against PROGRESS's full proof at `db9a4dc`: `@Test` in `core-domain/src/test` 151; `app/src/test` 568
less 4 live = 564; `testDebug` 81; `testRelease` 3. Debug 564 + 81 = 645, release 564 + 3 = 567, distinct
151 + 564 + 81 + 3 = 799. These match PROGRESS, `TEST_PYRAMID.md` (50 Compose tests = 48 + 2) and FINAL_REPORT.
Lint 0 errors is as recorded; I didn't re-run lint.

### Overclaiming sweep

I grepped string literals in `app/src/main`, `app/src/debug` and `core-domain/src/main` for tamper, immutable,
secure, guarantee, certif, complian, proven, proof, sensor, real, live, official, seal, authentic, trusted, verified,
safe, logger, temperature, stream and monitor. I also checked `res/values/strings.xml` (app name only), the
manifest label, the notification builder (`AndroidAlertNotifier.kt:53-55`, the alert's own message) and screenshots
05, 06 and 08. Then I grepped the eight reader-facing docs for the same words, plus "nobody", "append-only" and
"30 days".

| Where | Text | Why | Fix |
|---|---|---|---|
| `HandoverScreen.kt:432`, `:825`, `:830` | "Temperature Result: ✓ IN RANGE", "FINAL VERDICT: PASS", "Eligible for Acceptance" | "simulated" appears nowhere in `HandoverScreen.kt`. The only caveat ("…not that the readings are true", `:1114-1118`) shows only once the server's batches have been read. `uploadIssues` is null on a failed fetch (`HandoverViewModel.kt:412`). See G6-16 | Add "(simulated readings)" to the result line, or an unconditional line on the verdict card |
| `TransitScreen.kt:470` | Watcher's heading "CURRENT TEMPERATURE" | The line below now says "simulated", but the courier's heading says "CURRENT READING (SIMULATED)" | Use the same heading |
| `DispatchScreen.kt:457`; `DispatchViewModel.kt:213` | "Logger ID"; "Logger ID $code read from its label" | Suggests a physical logger with a printed label. The form now says "Logger label" | "Logger label"; "Logger label $code scanned" |
| `QRScannerDialog.kt:262` | "Point camera at shipment or logger QR code" | Suggests a logger exists | "Point the camera at a shipment's code" |
| `DispatchScreen.kt:589` | "View Live Transit Stream" | The stream is simulated readings | "View Transit" |
| `di/AppStartup.kt:50` (main source, chaos-triggered) | "Chaos injected: Logger sensor disconnected" | No sensor exists; it reaches the Alerts list and a notification | "Chaos lab: logger disconnect simulated" |
| `ChaosScreen.kt:262` (debug) | "Tamper / Corrupt Telemetry in DB" | Debug only; the description above it was fixed | "Change a reading" |
| `FINAL_REPORT.md:22-24` | "A phone that still holds its own copy sees that it no longer matches" | Stated as fact. THREAT_MODEL's new row says "not tested this way round" | Add "(reasoned, not tested)" |
| `FINAL_REPORT.md:71` | Gate 6: "the `gate-6` tag", "CI on the tagged commit" | Neither exists at `f50d4c1` | "to be tagged after this review"; fill in when done |
| `STATUS.md:81` | "unreadable 30 days after the trip ends" | Missing G6-8's "by app users" | "unreadable to app users 30 days after …" |

Nothing says tamper-proof, immutable, secure or compliant. Every reader-facing doc says it is a prototype and not
for real vaccine or medicine stock, and so does the sign-in screen (`SignInScreen.kt:37`). The numbers in
TEST_PYRAMID and FINAL_REPORT match the counts above.

### New findings

| ID | Severity | Where | What | Fix |
|---|---|---|---|---|
| G6-16 | Medium (item 12 reservation) | `HandoverScreen.kt:432`, `:825-830`, `:1114-1118`; `HandoverViewModel.kt:412` | The Handover screen shows IN RANGE and "PASS, Eligible for Acceptance" and never says the readings are simulated. Its caveat depends on the batch fetch succeeding. `uploadIssues` is used only for display (`:180`, `:771`, `:1044`, `:1114`), not in the verdict (`:782-791`). So if only `getBatches` fails, PASS shows without the caveat: that path is reachable. Not a blocker: the normal path carries the caveat (screenshots 05, 06), the first review judged it honest, and unlike G6-1 (every watcher, every view) this needs one call to fail | One unconditional line: "Readings are simulated on the courier's phone." Add a `HandoverScreenTest` that finds it |
| G6-17 | Low (item 12 reservation) | `TransitScreen.kt:470`, `DispatchScreen.kt:457,589`, `DispatchViewModel.kt:213`, `QRScannerDialog.kt:262`, `AppStartup.kt:50`, `ChaosScreen.kt:262` | Wording residue that hints at a real logger, sensor or live data (table above) | Reword as in the table |
| G6-18 | Low | `FINAL_REPORT.md:22-24` | Reasoning stated as fact, though THREAT_MODEL marks it untested | Add "(reasoned, not tested)" |
| G6-19 | Info | `FINAL_REPORT.md:71`; PROGRESS section-6 checklist (`:1735-1767`); PROGRESS:26-30; `STATUS.md:81` | Gate 6 row cites a tag and CI run that don't exist yet. The checklist still cites the Gate 1 clean clone and CI `5721d16`, not `673075a` and a run on HEAD. The "NEXT ACTION" block still says G6-1 is in progress. `STATUS.md:81` is missing "by app users" | Refresh these when the CI run and the tag exist |

### Commands run

```text
git log --oneline 6492bc7~1..HEAD; git status --short           7 commits; clean
git show --stat / git show <each of the 7 commits>               diffs read
git merge-base --is-ancestor <23 commits in G6-10> HEAD          all ancestors
git log --reverse -S<test> main..HEAD (6 tests)                  14ebab9, 91fbf99, 1a4691c, 3f53519, cff7532; finding 7 test fcf04f9
git diff --stat a651719 HEAD -- supabase app/build.gradle …      (none)
git diff --stat 673075a HEAD                                     3 docs only
git log -1 origin/rebuild/trust-core; git tag -l                 f50d4c1; gate-0 … gate-5
grep -rh "@Test" per source set; grep "plan(" supabase/tests     151 | 568 (4 live) | 81 | 3 | 3; 281
git diff ebe955e HEAD, secret patterns (values masked)           1 match: the earlier review's own sentence
string sweeps of app/src/main, app/src/debug, core-domain, docs  rows above
./gradlew :app:testDebugUnitTest --tests '*TransitScreenTest' --rerun
    BUILD SUCCESSFUL in 23s | TEST-…TransitScreenTest.xml tests="4" failures="0"
mutants: watcher's card watching = false; watcher's note forced to null (TransitScreen.kt)
./gradlew :app:testDebugUnitTest --tests '*TransitScreenTest' --rerun
    4 tests completed, 2 failed (aWatcherSeesWhenNothingNewHasReachedTheServerForTooLong,
    aWatcherIsToldTheReadingsAreSimulatedOnTheCouriersPhone: ComposeTimeoutException after 10000 ms) | BUILD FAILED in 1m 7s
reverted; git diff --stat                                        (empty)
git status --short (end)                                         M docs/agent/gate6_review.md
```

## Re-check 2 (3 Dec, evening)

Reviewer: the same bounded subagent, at HEAD `46bce56` (`f50d4c1..HEAD`: `20d14a2` my re-check, `46bce56` the fixes).
I read the diff, ran `HandoverScreenTest` three times (once clean, then once for each of two mutants), and made one
network call (`gh run list`). No device, Docker or MCP.

**Verdict: MET WITH RESERVATIONS.** G6-16 to G6-19 are closed. G6-12 is the only open item. Its CI run on `46bce56`
was still running when I finished. Close G6-12 when that run is green, and before tagging `gate-6`. Nothing else is
unmet.

| ID | State | Evidence |
|---|---|---|
| G6-12 | **OPEN** (pending; reason recorded) | PROGRESS records run 47131475820 green at `f50d4c1`. I didn't check it (one network call allowed). `gh run list --branch rebuild/trust-core --limit 1`: run 47134945658 on `46bce56`, status `in_progress`, 3m16s. `46bce56` changes main code, so the run on `f50d4c1` doesn't cover it |
| G6-16 | CLOSED | `HandoverScreen.kt:367-373`: an unconditional line in the TRIP SUMMARY card. On the server it reads `HandoverScreenText.SIMULATED_ON_COURIERS_PHONE`; in local mode it reads `SIMULATED_ON_THIS_PHONE` (`HandoverScreenText.kt`). The card is in the same block as the verdict card. Tests: `HandoverScreenTest.theReceiverIsAlwaysToldTheReadingsAreSimulated`, `aLocalTripSaysItsReadingsAreSimulatedOnThisPhone`. Clean run: 31 of 31 pass. Mutant 1 shows the line only when `uploadIssues != null` (the old weakness): killed by `aLocalTripSays…`. `theReceiverIsAlways…` survived it, because the fake always returns the batches (see G6-21). Mutant 2 swaps the two texts: both tests fail. Both mutants reverted; `git diff --stat` empty |
| G6-17 | CLOSED | `TransitScreen.kt` "NEWEST READING (SIMULATED)"; `DispatchScreen.kt` "Logger label (no hardware logger)", "Open Transit"; `DispatchViewModel.kt` "Logger label $code read from the code"; `QRScannerDialog.kt` "Point the camera at the shipment's label code"; `AppStartup.kt` "Chaos lab: the simulated logger was cut off"; `ChaosScreen.kt` "Change the latest reading"; `FIELD_TEST.md` L4 follows. No old string is left in `app/src`, `tools/` or the docs (a code comment at `TransitScreen.kt:455` aside) |
| G6-18 | CLOSED | `FINAL_REPORT.md:23`: "should see that it no longer matches (reasoned, not tested this way round)" |
| G6-19 | CLOSED | `FINAL_REPORT.md:72`: "tagged once the re-check says MET", CI run 47131475820 at `f50d4c1`, then CI on the tagged commit. PROGRESS checklist items 2 and 3 cite `673075a` and 47131475820. The old NEXT ACTION block is marked superseded. `STATUS.md:81` says "unreadable to app users" |

### Overclaiming sweep (app strings, and the docs changed since `f50d4c1`)

The changed strings are listed above. Each is plainer than the one it replaced, and none claims a real logger, sensor
or temperature. The new Handover line says "no hardware logger was used". That is true in local mode too, where the
virtual logger lives on the same phone. In `FIELD_TEST.md`, `FINAL_REPORT.md`, `STATUS.md` and `PROGRESS.md` (the
changed hunks), I found no "tamper-proof", "immutable", "secure", compliance claim or unmarked "proven". Each new
statement is true at `46bce56`. FINAL_REPORT no longer cites a tag or a CI run that doesn't exist.

### New findings

| ID | Severity | Where | What | Fix |
|---|---|---|---|---|
| G6-20 | Info | `TEST_PYRAMID.md:13,23`; `FINAL_REPORT.md:50,52` | Both say 645 debug and 799 distinct "at `db9a4dc`", which is true for that commit. HEAD has 2 more `testDebug` tests (83), so the next full proof should give debug 647, release 567, distinct 801 | Refresh the counts from the full proof at the tagged commit |
| G6-21 | Info | `HandoverScreenTest.theReceiverIsAlwaysToldTheReadingsAreSimulated` | The name says "always", but the fake server always returns the batches, so the test doesn't exercise G6-16's own case (a failed batch fetch). The code is unconditional and the local-mode test kills the "only with batches" mutant, so the gap is in the test, not the app | Optional: let the fake fail `getBatches` in that test |

### Commands run

```text
git log --oneline f50d4c1..HEAD; git diff --stat f50d4c1 HEAD     46bce56, 20d14a2; 14 files
git diff f50d4c1 HEAD -- app docs/…                                diffs read
git diff --stat 20d14a2 HEAD -- docs/agent/gate6_review.md         (none)
grep for the old strings in app/src, tools, docs                   only a code comment, TransitScreen.kt:455
grep -rh "@Test" app/src/testDebug | wc -l                         83
./gradlew :app:testDebugUnitTest --tests '*HandoverScreenTest' --rerun
    BUILD SUCCESSFUL in 28s | tests="31" failures="0"
mutant 1: `if (uploadIssues != null)` before the new line
    31 tests completed, 1 failed (aLocalTripSaysItsReadingsAreSimulatedOnThisPhone) | BUILD FAILED in 49s
mutant 2: `if (!onServer)` (texts swapped)
    31 tests completed, 2 failed (aLocalTripSays…, theReceiverIsAlwaysTold…) | BUILD FAILED in 57s
reverted; git diff --stat                                          (empty)
gh run list --branch rebuild/trust-core --limit 1                  in_progress … CI rebuild/trust-core push 47134945658 3m16s
git status --short (end)                                           M docs/agent/gate6_review.md
```

## Final verdict (3 Dec, evening)

Reviewer: the same bounded subagent, at HEAD `7f3b68d` (`46bce56..HEAD`: `5cbe4cc` re-check 2, `5887de5` the G6-21
test, `7f3b68d` docs).

**Verdict: NOT MET.** CI run 47140811536 on `7f3b68d` failed: the `android` job failed in its step "Unit tests, lint
and release build". The `database` and `firmware` jobs passed. Per the coordinator's rule, MET only on a green run.
Everything else is closed.

Run seen: https://github.com/ColdChainHandshake/ColdChainHandshake/actions/runs/47140811536 (head `7f3b68d4c1…`,
`gh run watch … --exit-status` exit 1; `X android in 10m39s`, `✓ database in 1m27s`, `✓ firmware in 2m27s`). I didn't
read the job's log; that would have been a further network call.

| ID | State | Evidence |
|---|---|---|
| G6-12 | **OPEN** | Run 47140811536 at `7f3b68d` failed (android job). PROGRESS records 47134945658 green at `46bce56`, but `5887de5` changed test code since. Find the failure (`gh run view 47140811536 --log-failed`), fix it or record why it is a flake, and get a green run on the commit to be tagged |
| G6-20 | CLOSED | `TEST_PYRAMID.md` and `FINAL_REPORT.md` now cite the full proof at `5887de5`: 647 debug, 801 distinct, 52 Compose, 83 debug-only. `grep -rh "@Test" app/src/testDebug` = 83, so 564 + 83 = 647 and 151 + 564 + 83 + 3 = 801. PROGRESS records 151 / 647 / 567, lint 0 errors |
| G6-21 | CLOSED | `FakeColdChainServer.failBatches` (`core-domain/src/testFixtures`) throws only from `getBatches`. `HandoverScreenTest.theReceiverIsAlwaysToldTheReadingsAreSimulated` sets it before showing the screen. Mutant `if (!onServer \|\| uploadIssues != null) Text(`: 31 tests, 1 failed (`theReceiverIsAlwaysToldTheReadingsAreSimulated`). Reverted; `git diff --stat` empty; clean run 31 of 31 |

Commands:

```text
git log --oneline 46bce56..HEAD; git diff 46bce56 HEAD             3 commits; app test, fake server, 4 docs
./gradlew :app:testDebugUnitTest --tests '*HandoverScreenTest' --rerun   (mutant)  31 tests completed, 1 failed | BUILD FAILED in 1m 29s
reverted; git diff --stat                                           (empty)
./gradlew :app:testDebugUnitTest --tests '*HandoverScreenTest' --rerun   BUILD SUCCESSFUL in 43s | tests="31" failures="0"
gh run list --branch rebuild/trust-core --limit 1 --json …          47140811536, head 7f3b68d, in_progress
gh run watch 47140811536 --exit-status                              exit 1: X android (step "Unit tests, lint and release build")
git status --short                                                  M docs/agent/gate6_review.md
```

## Final verdict 2 (3 Dec, evening)

Reviewer: the same bounded subagent, at HEAD `83ed1bb` (`7f3b68d..HEAD`: one commit).

**Verdict: MET.** Every section-6 item is met or has a recorded reason (finding 5 and the hardware path by
`HARDWARE = none`; GPS in deep Doze not proven). G6-1 to G6-21 are closed.

| ID | State | Evidence |
|---|---|---|
| G6-12 | CLOSED | `gh run view 47143382324 --json conclusion,status,headSha,jobs`: `completed`, `success`, headSha `83ed1bbc83df…` = HEAD; jobs android, database and firmware all `success`. https://github.com/ColdChainHandshake/ColdChainHandshake/actions/runs/47143382324 |

The fix for run 47140811536 (`83ed1bb`) only adds a wait, and the test is no weaker:
- `git show --stat 83ed1bb`: `AppSmokeTest.kt` (+6 −1, an import and the wait), `DECISIONS.md` (+1), `gate6_review.md`
  (+31, my final-verdict section, unchanged). Nothing in `app/src/main` or `core-domain/src/main` changed.
- `AppSmokeTest.kt:196-198` waits up to 10 s for the Transit tab to be selected. `waitUntil` throws if it never is, so
  a phone that never opens on Transit still fails the test.
- Every assertion is still there after the wait: Transit `assertIsSelected()` (`:199`), no Dispatch tab (`:200`), and
  each courier tab clicked and asserted selected (`:201-206`). The no-Dispatch check now runs after the first screen
  has settled, so it can't pass early on an empty screen. That makes it slightly stronger.

Commands:

```text
git log --oneline 7f3b68d..HEAD; git show --stat 83ed1bb          83ed1bb; 3 files, AppSmokeTest only in code
git show 83ed1bb -- app; sed -n 185,215p AppSmokeTest.kt           wait added, assertions unchanged
git diff --stat 7f3b68d 83ed1bb -- app/src/main core-domain/src/main   (none)
gh run view 47143382324 --json conclusion,status,headSha,jobs      completed, success, head 83ed1bb; android, database, firmware success
git status --short                                                  M docs/agent/gate6_review.md
```
