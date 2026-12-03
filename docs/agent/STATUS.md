# Status: what is proven, and on what

Updated 3 Dec 2026. This is a prototype. Nothing here makes it fit for real vaccine or medicine stock. No physical
temperature logger has been used at any point (`HARDWARE = none`): every reading so far is simulated on a phone.

"Real system" means a hosted Supabase project, an emulator or phone, or a real database running in Docker.
"Fakes" means tests, fake servers and test vectors that Claude wrote. A fake can agree with the code and still be
wrong about the world: the first real run found a server rule the fake server didn't copy.

## Proven on real systems

- **Logger enrolment on the dev project (28 Nov):** migration `0004_logger_enrolment` applied through MCP;
  `create_shipment` can take a logger's key and start sequence, executable by signed-in users only; the security
  advisor shows no errors. The pinned Gate 3 build (`05b342e`) still passes its own live test against that schema on
  the local stack (3 of 3). No shipment on the dev project has a logger enrolled: there is no hardware logger.
- **The hosted dev project (24 Nov):** migrations `0000` to `0003` applied. Its schema is the one the local tests
  ran on: definitions, constraints, policies and the privilege matrix hash the same on both. Every deny-by-default
  rule from the tests, run as a query on hosted (including for newly created objects), finds nothing. Supabase's
  advisors show no errors. Through the real API, a signed-out caller is refused (`permission denied`).
- **Gate 3, a whole handover on the hosted dev project with two real devices at once (24 Nov):** the app built from
  `05b342e`. Email-code sign-in with real emails from the hosted project for all three people. The sender
  (emulator) created and dispatched `SHIP-3E4005`. The courier (the Galaxy S24) took custody and uploaded 6 signed
  readings over 5 minutes, then confirmed. The receiver (emulator) recorded PASS on the same history. The server
  shows two confirmations from two device IDs, custody moved to the receiver, status ACCEPTED. The readings are
  simulated on the courier's phone; no logger was involved.

- **Recording in the background on the S24, against the dev project (26 Nov):** the courier's phone (Galaxy S24,
  Android 17) ran the recording as a foreground service of type `connectedDevice` after the Nearby devices prompt.
  - With the screen off and the phone in deep Doze (`mDeviceIdleMode=true`), readings reached the server 1 to 5 s
    after they were made, and the courier's handover confirmation renewed itself on each new head. This needed a fix
    found on the phone: the Supabase library dropped the sign-in from memory whenever the app left the screen, so
    before the fix nothing was sent while the screen was off.
  - Before that fix, 28 readings recorded once a minute through 28 minutes of screen-off and deep Doze stayed on the
    phone and reached the server in order, contiguous, once the app came back to the screen.
  - Overnight, 26 to 27 Nov: 582 readings made in nearly 10 hours of screen-off deep Doze all reached the server,
    at most 8 s late (battery history and server times, PROGRESS 27 Nov).

- **The S24 again, 27 Nov, `SHIP-1D87CC`, the build with GPS in the recording service:** the service ran as
  `connectedDevice|location`; the first GPS points on the dev project reached it 1 to 2 s after each fix. `am kill`
  left it alone; a real `kill -9` was restarted by Android in 4 s, location included, with no gap in the readings.
  **74 minutes offline** (airplane mode, deep Doze reached): the 72 readings made offline, a temperature alert
  raised offline and a GPS point recorded offline all reached the server in order on reconnecting. GPS kept arriving
  every minute with the screen off and the network on (28 minutes; not in Doze). Room 4 → 5 kept all 797 readings of
  the previous shipment on the phone. The receiver (emulator) recorded FAIL; the shipment was QUARANTINED, custody
  moved, and the S24 stopped recording by itself. No coordinates are kept anywhere: they are the owner's location.
- **The signed release build under R8, and multi-leg custody on devices (27 Nov, `SHIP-2DE57A`):** the release
  APK (R8 full mode, resource shrinking, the upload key) found one missing keep rule on its first start on the S24
  (ML Kit's registrars), fixed and guarded by a build check. Then, on the dev project: courier A (S24, debug build)
  took custody and recorded 11 readings; courier B (emulator, **release build**) took over and recorded 6 more on the
  same chain; the receiver (S24, **release build**) recorded PASS. Custody START, TRANSFER, TRANSFER; ACCEPTED; each
  handover's two confirmations on the same head from two physical devices; each courier's phone stopped recording by
  itself when custody moved, and B's phone showed ACCEPTED. Sign-up, sign-in, uploads, GPS, the scanner and
  confirmations all ran under R8 with no class or serialization error in the logs.
- **Process death while offline (28 Nov, `SHIP-192472`, the S24):** Gate 5's review found by reading the library
  that a restart with no signal could stop recording; reproduced with the real client (the account turned signed out)
  and fixed. On the S24, with only the app's network cut for 53 minutes, its process was killed outright; Android
  restarted it and recording carried on with no signal; once the network returned all 60 readings reached the server,
  in order, none missing, at most 61 s apart across the kill. Before 28 Nov a kill had only been tried online.
- **Rotation on the current builds (28 Nov, S24):** Transit while recording a dev-project shipment and Handover
  (courier and receiver, release build) keep their shipment, the recording and the receiver's inspection answers
  through landscape and back, in the same process.
- **Permissions on devices (27 Nov, `SHIP-CB7F34`):** a courier who refuses Nearby devices and location twice still
  takes custody, is offered the prompt again from Transit, then Settings, which opens. A courier taking over on
  Handover (the S24, permissions revoked) was asked for both before their confirmation was sent, and then recorded
  in the foreground with location.
- **Finding 11 on the dev project (edge logs):** a phone watching a shipment went from ~89 requests a minute to ~12
  while readings arrive and ~3.6 while nothing changes; the courier waiting for the receiver from ~48 to ~17, with
  one confirmation per new reading instead of one every 5 s.

The rest ran on the local Docker stack (Supabase's own Postgres 17, GoTrue, PostgREST and Kong images), not a
hosted project.

- **Database rules:** `npx supabase test db`, 281 of 281 checks pass (3 Dec). `db advisors --local`: no issues.
  They cover:
  - strangers are locked out;
  - readings can't be edited or deleted;
  - a dropped, edited, re-ordered or back-dated reading is refused;
  - only the custodian can upload;
  - one phone can't confirm for both people;
  - the logger test key is refused;
  - location points are bounded, readable only by the sender and the recording phone's owner, and unreadable to app
    users 30 days after the trip ends (migrations `0005` and `0006`, both also on the dev project).
- **The app's own server client, uploader and checks, for one whole handover:** `LiveSupabaseIntegrationTest`, 4 of 4
  (3 Dec, against the local stack with `0006`; the pinned Gate 3 build's own copy, 3 of 3).
  - It signs up three accounts. The sender creates and dispatches a shipment, the courier takes custody and uploads
    signed readings, and the receiver downloads and verifies them. Custody moves only after both confirm.
  - Each shortcut is refused: a stale chain head, an edited reading, an upload by someone without custody, one phone
    confirming for someone else, the sender confirming, and the old custodian uploading afterwards.
  - Someone not signed in, and a stranger, see nothing.
  - It signs up with passwords; email-code sign-in is proven through the app's screens instead (Gate 3, above).

On a phone and an emulator: a Galaxy S24 (SM-S921E, Android 17) and a Pixel 7 emulator (Android 16).

- **The phone's signing key (23 Nov):** `KeystoreDeviceSignerTest`, 3 of 3 on each. The key is made in the Android
  Keystore, stays the same between uses, and its signatures verify with the public key the server is given.
- **Screens on the S24 (23 and 24 Nov, builds up to `gate-3`, before the recording service):** the app starts in 1.1
  to 1.2 s with no stall. Sign-in shows clear of the status bar; a typed email survives rotation, going to the
  background, and the process being killed with the return from Recents. Debug local mode creates, dispatches and
  records. Killed while on Handover or Alerts, the app comes back on the same shipment with the inspection answers
  still selected (fixed on 24 Nov; checked in debug local mode only, not with a server shipment). No crash or ANR in
  the logs then. Read from the layout dump; no phone screenshots kept, because the phone showed personal data.
- **Screens on the emulator (23 and 24 Nov, same builds):** the same sign-in checks; local mode records through
  rotation and a kill; the alert worker is built by Hilt's factory and runs. Screenshots in `docs/agent/evidence/`.
  On 27 Nov the release build raised one ANR on the emulator ("Waited 5001ms for FocusEvent") with the camera open
  under software rendering, while system apps had ANRs too; the cause is not proven and it wasn't seen on the S24.
- **A whole handover through the app's own screens against the local Docker stack (23 Nov),** one emulator playing
  each person in turn after clearing its storage: email-code sign-in (codes from the local mail catcher), create
  and dispatch, take custody, signed readings, both confirmations from two device IDs, custody moved, ACCEPTED. A
  second run showed a receiver past the 3-minute window gets UNKNOWN, as it should.

## Proven only against our own fakes and vectors

- **Full unit and screen tests:** counts in `PROGRESS.md`.
- **Offline behaviour, retries and timing:** against a fake server that copies the real one's refusal rules.
- **Safety rules:** heat, freeze, gaps, one alert per excursion, escalation timing. These are pure logic tests; the
  timers ran in WorkManager's test harness, not in real time.
- **Screen behaviour in depth:** every state of the Dispatch, Transit, Handover and Alerts screens is driven by
  Robolectric on the PC's JVM; the devices above checked launch, rotation, process death and the handover flow.
- **Hash chain:** Python, Postgres and Kotlin agree on 18 shared test cases.
- **Logger protocol** (signed off by the owner on 26 Nov): Kotlin agrees with a separate Python version on the
  vectors. Both were written by Claude; one signature is checked against an outside source (RFC 6979).
- **Logger test key refused:** in unit tests for both builds, and neither built APK contains its private key.
- **Reading a logger over Bluetooth:** the protocol side runs against a fake Bluetooth server and the Python
  vectors, including lost and silent notifications, a forged header claiming a huge range, extra records and stray
  callbacks. The Android Bluetooth code compiles but has never talked to a logger, because there isn't one.
- **Checking the logger at handover:** in tests, a history that was edited, cut short, replayed, forked under a
  copied key, signed with the wrong or the test key, or doesn't match the readings fails the handover; one with holes
  or faults is UNKNOWN, and so is an enrolled logger the receiver's phone can't reach. The outcome reaches the
  recorded confirmation (`ServerHandoverTest`, against a fake server) and the Handover screen, which shows the
  reasons and doesn't offer PASS over a failed or pending check (`HandoverScreenTest`).
- **The virtual logger in debug local mode (28 Nov):** a shipment kept on one phone gets a virtual logger that
  records what the simulator measures; Handover reads it and checks the readings against it. The chaos lab's
  "Rewrite the history and recompute the chain" leaves the phone's own record adding up, and only the logger check
  catches it (`HandoverScreenTest`, `HandoverViewModelTest`). Its key is in the app, so it proves nothing about
  temperature. Server shipments don't use it.
- **Firmware library:** written by Claude on 26 Nov (`FIRMWARE_OWNER = claude`) against the existing tests; all 39
  host tests pass with MSYS2 g++, including the Bluetooth bytes, so the C++, the Python generator and the app's Kotlin
  protocol code agree on `logger_vectors.json` byte for byte. The app's `VirtualLogger` itself is checked against the
  same vectors (`VirtualLoggerVectorsTest`): record bytes, each batch's start and end hashes, the batch and head
  payloads and the head; its signatures are verified, not compared, because the JVM's ECDSA isn't deterministic. Its
  Bluetooth pages and ring-buffer overwrite are not compared with the vectors. Signing uses mbedTLS 3.6.8. It has never run on a logger board.

- **Devices again, 3 Dec (builds of `a14ecc1`, release under R8):**
  - `SHIP-010819` was left recording on the S24 from 28 Nov. Its readings stopped after 2.5 hours: the phone's own
    database and the server agree, nothing unsent. The owner's answer: the S24 most likely ran out of battery, or was
    switched off, overnight on 28/29 Nov, which fits its only boot since then being from the charging screen on 2 Dec
    (not observed, so "most likely"). A phone that is off records nothing, so this was most likely not an app
    fault. Four days later every phone's verdict
    was UNKNOWN ("the readings have a gap") and PASS was never offered. The second courier's phone raised a DATA_GAP
    alert, and **its own notification was seen in the notification shade**. The server recorded UNKNOWN at both
    handovers: QUARANTINED.
  - `SHIP-4FCC45`, a clean multi-leg run: two couriers, then the receiver's PASS, ACCEPTED, two devices per handover.
  - Location privacy (S8) checked on the dev project as each person: the receiver and the second courier read none of
    the first courier's points, the sender reads them all.
  - Rotation scripted and passed on the S24 (`tools/device/rotation_check.sh`).
  - **Debug local mode on the emulator:** the logger check PASSED on an honest trip. After the chaos lab rewrote five
    readings and recomputed the chain, the phone's record still added up, the logger check FAILED, and only FAIL could
    be recorded. Screenshots in `docs/demo/`.

## Not proven

- GPS in deep Doze. GPS with the screen off and the network on is proven (above).
- A real logger. None will be used (`HARDWARE = none`). The virtual logger is read at handover only in debug local
  mode; a two-phone handover on the dev project has no logger enrolled, so its logger check is "not checked".

## Gates

`gate-0`, `gate-1` (24 Nov, on the dev project's own advisors and a fresh clone's build), `gate-2` and `gate-3`
(24 Nov, the two-device handover on the dev project) and `gate-5` (28 Nov, on `9f54987`: the reviewer's re-check
met with reservations, and the full proof passed after four test races CI exposed were fixed) and `gate-4` (28 Nov,
on `e179af3`: met without hardware, `HARDWARE = none` waiving only the real reading; full proof at `9618514`, CI run
46158092337, `gate4_review.md` "Re-check 2") and `gate-6` (3 Dec, on `83ed1bb`: `gate6_review.md` "Final verdict 2"
MET; full proof at `5887de5`, the same main code; CI run 47143382324; a clean clone of `673075a` built and tested) are
tagged. All seven gates are tagged.

## The 16 findings

"Unit" means fixed and tested against fakes or in pure logic tests. "Docker" means proven on the local Docker stack.
"Hosted" means proven on the dev project. "Open" means not fixed yet. "Commit" is the commit that added the fix or the
test cited, checked with `git log` on 3 Dec (Gate 6 review G6-10).

| # | Commit | Finding, in short | State | Test that shows it |
|---|---|---|---|---|
| 1 | `67aa2aa` | Anyone with the APK could read and write the cloud data | Closed. Docker and hosted for the new schema. The old demo project is deleted: the owner found it is no longer in his Supabase account and its URL no longer resolves (26 Nov). Claude never contacted it, by rule | `0001_lockdown`, `0002_deny_by_default`; `LiveSupabaseIntegrationTest.someoneNotSignedInSeesNothing`, `aStrangerSeesNoneOfAnotherShipment`; the hosted deny-by-default queries (Gate 1) |
| 2 | `adf006d`, `91fbf99` | Deleting or rewriting the hash chain went unnoticed | Docker and unit | `0003_trust_core` (stale head CC001, gap or re-order CC003, edit CC004); the live test's stale-head and edit checks; `RegressionTest.finding2_*` |
| 3 | `14ebab9` | Freezing was never a breach | Unit | `RegressionTest.finding3_freezingFailsAFreezeSensitiveProduct` |
| 4 | `adf006d`, `3f53519` | Two checkboxes on one phone stood in for two signatures | Closed. Docker, and hosted with two real devices (Gate 3: two device IDs, custody moved, ACCEPTED) | `0003_trust_core` "one device cannot confirm for both people"; the live test's borrowed-phone check; `ServerHandoverTest.custodyMovesOnlyOnceBothPeopleHaveConfirmed`; `SHIP-3E4005` on the dev project |
| 5 | open (`cfb2e85`, `5a3a11b`) | No sensor, simulated readings | Open by the owner's switch (`HARDWARE = none`): readings are still simulated. The logger protocol, the virtual logger and the handover check are built; the virtual logger is read at handover in debug local mode only | `VirtualLoggerVectorsTest`, `LoggerHandoverCheckTest`, `ServerHandoverTest` (logger cases), `HandoverScreenTest.aChaosLabRewriteThatKeepsTheChainAddingUpIsCaughtByTheLoggerOnScreen` |
| 6 | `14ebab9` | Data gaps counted as safe | Unit | `RegressionTest.finding6_dataGapsAreUnknownNotSafe` |
| 7 | `be3d59b`, `e21b382` | A new alert every tick, no escalation | Unit | `RegressionTest.finding7_oneExcursionCreatesOneAlert`; `AlertNotificationsTest.theWorkerEscalatesWhatIsDueNotifiesAndBooksTheNextCheck` |
| 8 | `cff7532` | A FAIL handover couldn't be recorded; some statuses never set | Unit | `HandoverDecisionTest.aDeclaredFailureNeedsAReason`; `ShipmentLifecycleTest.everyPairOfStatusesIsEitherLegalOrRejected` |
| 9 | `9599fbf`, `229cefc`, `e942e87`, `2e73ea1` | Recording, sync and GPS stop when the screen changes | Closed. Recording, sync and GPS run in the recording service; proven on the S24 against the dev project: screen off, deep Doze, a real kill online, 74 minutes offline (26 and 27 Nov), and a real kill after 53 minutes offline with recording going on with no signal (28 Nov, `SHIP-192472`, after the Gate 5 fix `2e73ea1`). GPS in deep Doze is not proven | `RecordingLoopTest`, `RecordingServiceTest`, `LocationRecorderTest`, `SyncServiceTest`, `SyncWorkerTest`, `SupabaseClientProviderTest.theSessionStaysWhenTheAppGoesToTheBackground`; `SHIP-49A74F`, `SHIP-1D87CC` on the dev project |
| 10 | `91fbf99` | An app update could wipe the database | Unit (real SQLite under Robolectric), and on the S24: version 4 → 5 kept all 797 readings (27 Nov) | `ColdChainDatabaseMigrationTest.aVersion2ChainKeepsItsReadingsThroughTheMigration` |
| 11 | `1a4691c` | The receiver re-downloads everything every 3 s | Closed. Only new readings, asked for only when the head moved; watchers back off from 3 s to 30 s; the courier re-confirms only after a new reading. Measured on the dev project (27 Nov) | `PollBackoffTest`, `ShipmentHistorySyncCoordinatorTest.aFetchWithNothingNewAsksOnlyForTheHead`, `TransitViewModelTest.whileWatchingAndNothingChangesTheServerIsAskedLessAndLess`, `RecordingLoopTest.whileWaitingWithNothingNewRecordedTheCourierDoesNotConfirmAgain` |
| 12 | `3f53519` | The QR code was trusted text | Unit | `ShipmentWorkflowTest.aScannedCodeIsNeverTurnedIntoAShipment` |
| 13 | `cff7532`, `36a1fce` | The handover trusted the caller's temperature result | Unit; the argument no longer exists | `HandoverOrchestratorTest.test16_temperatureFailedQuarantinesShipment` |
| 14 | `837aa9c`, `a3d6ab6` | Only one handover per shipment | Closed. On fakes and Docker, and on devices against the dev project: `SHIP-2DE57A` went courier → courier → receiver, the second courier recording from taking over (27 Nov) | `MultiLegHandoverTest`, `LiveSupabaseIntegrationTest.aShipmentGoesThroughTwoCouriersBeforeTheReceiver`, `HandoverViewModelTest.aCourierTakingOverFromAnotherCourierStartsRecordingOnTheirPhone` |
| 15 | `1bbe4cc`, `8cbdf71` | No ViewModels, global state, demo code in production | Closed in code: a ViewModel per screen, Hilt builds everything, `RepositoryProvider` deleted, role-based tabs (24 Nov); demo code is debug-only. Process death checked on the S24 | `ReleaseHasNoDebugToolsTest`; `AppRootViewModelTest`, `DispatchViewModelTest`, `TransitViewModelTest`, `HandoverViewModelTest`, `AlertsViewModelTest`, `ScreenTabsTest` |
| 16 | `ca9c39c`, `d20b448`, `03ddefc` | Build pinned to one PC, a test hit a live server, old target SDK, no CI | Closed. A clean clone builds (Gate 1), and CI runs on GitHub: unit tests, lint, release build, database tests and the firmware tests (first green run 26 Nov) | `OfflineTestGuardTest`; the clean-clone build (`PROGRESS.md`, Gate 1); https://github.com/ColdChainHandshake/ColdChainHandshake/actions/runs/45842949385 |
