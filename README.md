# Cold Chain Handshake

An Android prototype for handing temperature-sensitive cargo from person to person with a record that the people
handling it can't quietly change. (The database's owner can; see the threat model.) A sender creates a shipment. A courier, or several in turn, carries it and records its temperature. A receiver
inspects it. At each handover both people confirm on their own phones, under their own sign-in. The server, not the
phones, decides whether a reading can be added, whether custody moves and what is on the record.

## Honest limits

- **This is a prototype, not for real vaccine or medicine stock.** Nothing here is a claim of compliance with any
  regulation.
- **The readings are simulated on the courier's phone.** There is no hardware logger (`HARDWARE = none`). A courier
  who controls their phone can therefore invent any reading; the system shows who uploaded what and when, not that
  the temperatures are true.
- **The logger is virtual.** The logger protocol, a virtual logger and the firmware library exist and are tested on a
  PC. The virtual logger's key lives inside the app, so it proves nothing about temperature. A receiver's phone reads
  it at handover only in the debug app's local mode, where one phone plays every part.
- What has run on real devices and the hosted project, and what only against fakes: [`docs/agent/STATUS.md`](docs/agent/STATUS.md).
  What it protects against and what it doesn't: [`docs/THREAT_MODEL.md`](docs/THREAT_MODEL.md).

## What it does

- **Sign-in by email code**; each person has a role (sender, courier, receiver) and sees only their own shipments.
- **Recording** in a foreground service, with the screen off, in Doze, offline and across a process restart; readings
  are queued on the phone and sent in order when the network returns.
- **A hash chain the server checks.** Every reading carries the hash of the one before; the server recomputes each one
  and refuses a deleted, edited, re-ordered or back-dated reading, and an upload by anyone without custody. Each
  upload is signed by the phone's Android Keystore key.
- **Safety rules per product**: heat and freeze excursions, gaps in the readings (unknown, never safe), one alert per
  excursion, escalation on a timer with notifications.
- **Handovers**, courier to courier or courier to receiver. Custody moves only when both people confirm the same
  history from two devices. A verdict is PASS, FAIL (with a reason) or UNKNOWN; a person can make it stricter than the
  checks, never more lenient, and anything but PASS holds the shipment (QUARANTINED). The receiver records the vial
  monitor and the shake test.
- **Location privacy**: the courier's position is visible only to the sender and to the courier whose phone recorded
  it, and to no app user 30 days after the trip ends (the rows stay in the database until the owner purges them).
- **Debug tools** (debug build only): a chaos lab that injects heat spikes, gaps, network loss and tampering, and a
  local mode that runs a whole trip on one phone with the virtual logger.

Screenshots: [`docs/demo/`](docs/demo/README.md).

## Architecture

```mermaid
flowchart LR
    subgraph Phones["Android app (Kotlin, Jetpack Compose, Hilt)"]
        UI["Screens and ViewModels<br/>Dispatch, Transit, Handover, Alerts"]
        Rec["Recording service<br/>simulator, GPS, sync"]
        Room[("Room<br/>readings, GPS, alerts queue")]
        KS["Android Keystore<br/>device signing key"]
        UI --> Rec --> Room
        Rec --> KS
    end
    subgraph Domain[":core-domain (pure Kotlin)"]
        Rules["Safety rules, verdict engine,<br/>hash chain, logger protocol and check"]
    end
    subgraph Server["Supabase (dev project)"]
        Auth["Auth: email codes"]
        API["PostgREST: reads under row-level security,<br/>writes only through checked functions"]
        DB[("Postgres: shipments, members, readings,<br/>custody, confirmations, GPS, alerts")]
        API --> DB
    end
    VL["Virtual logger<br/>(debug local mode)"]
    HW["Hardware logger + firmware<br/>(future: BLE, ECDSA P-256)"]
    UI --> Rules
    Rec --> Rules
    Rec -->|"signed batches, GPS, confirmations"| API
    UI -->|"sign-in"| Auth
    UI -.->|"read at handover"| VL
    UI -.->|"read at handover (future)"| HW
```

- `app/`: the Android app (`com.coldchain.handshake`; the debug build adds `.debug`).
- `core-domain/`: rules with no Android in them: models, safety, the hash chain, the logger protocol and handover check.
- `supabase/migrations/`, `supabase/tests/database/`: the schema and its pgTAP tests.
- `firmware/`: the logger's C++ library (encoding, record log, signing, Bluetooth pages), host-tested; no board yet.
- `docs/protocol/`: the logger protocol and the shared test vectors. `tools/protocol/`: the Python vector generator.
- `tools/device/`: Git Bash helpers for driving a phone or emulator from a PC.

## Setting up on Windows

1. **JDK 17**: Android Studio's `jbr` folder or Temurin 17. Set `JAVA_HOME` to it, and `ANDROID_HOME` to the Android
   SDK (`%LOCALAPPDATA%\Android\Sdk`). Use Git Bash for the commands below; in PowerShell use `.\gradlew.bat`.
2. **`local.properties`** in the project root (never committed):
   ```properties
   sdk.dir=C\:\\Users\\<you>\\AppData\\Local\\Android\\Sdk
   supabase.url=https://<your-project-ref>.supabase.co
   supabase.anon.key=<the project's publishable (anon) key>
   ```
   The build refuses a secret or service-role key, and a project's server-side key never belongs in an app. Without
   these values the app builds but can't sign in; the debug build still runs in local mode.
3. **A Supabase project** with the migrations in `supabase/migrations/` applied in order, and email sign-in with codes.
4. **Node.js**, then `npm ci` once: it installs the Supabase CLI version pinned in `package.json`. Always run it as
   `npx supabase`, which uses that copy.
5. **Docker Desktop**, for the database tests only.
6. **A signed release build** (optional): set `CCH_RELEASE_KEYS` to a properties file with `storeFile`,
   `storePassword`, `keyAlias` and `keyPassword`. Without it the release APK is built unsigned.

```bash
./gradlew assembleDebug                      # app/build/outputs/apk/debug/app-debug.apk
CCH_RELEASE_KEYS=/d/cch-keys/keystore.properties ./gradlew assembleRelease
```

## Tests

What each layer covers, with the counts: [`docs/TEST_PYRAMID.md`](docs/TEST_PYRAMID.md).

```bash
./gradlew :core-domain:test          # domain rules, plain JVM
./gradlew testDebugUnitTest          # the app: JVM, Robolectric and Compose screen tests, debug build
./gradlew testReleaseUnitTest        # the same for the release build, plus "release has no debug tools"
./gradlew lintDebug
./gradlew :app:connectedDebugAndroidTest    # on a connected phone or emulator: the Keystore signer
```

On a 16 GB PC, run these one at a time rather than in one Gradle call. The unit tests can't reach a real server by
accident: the test JVM points at a dead proxy, with Maven Central as the one exception, for Robolectric's jars.

**Database (pgTAP)**, on the local Docker stack:

```bash
npx supabase db start            # Postgres only
npx supabase db reset            # applies supabase/migrations
npx supabase test db
npx supabase db advisors --local
```

**The live integration test** runs the app's own server client through one whole handover with three new accounts. It
is off by default. Point it at a project you own, normally the local stack (`npx supabase start`, then
`npx supabase status -o env` for the URL and anon key):

```bash
CCH_LIVE_SUPABASE_URL=http://127.0.0.1:54321 CCH_LIVE_SUPABASE_KEY=<local anon key> ./gradlew :app:testDebugUnitTest
```

The build refuses the old demo project.

**Firmware host tests** (GoogleTest; on Windows with MSYS2's g++ first on `PATH`):

```bash
cd firmware
cmake --preset host-tests && cmake --build --preset host-tests && ctest --preset host-tests
```

The `asan-ubsan` and `fuzz` presets need clang on Linux or WSL; CI runs them.

**The protocol vectors**: `python -I tools/protocol/gen_logger_vectors.py` writes `docs/protocol/logger_vectors.json`,
which the Kotlin, C++ and Python implementations are all tested against.

**Device scripts** (Git Bash, a phone or emulator from `adb devices`):

```bash
S=emulator-5554; source tools/device/drive.sh            # screen, tap, focus_type, open_by_id, …
S=RZCY820AG0F; source tools/device/rotation_check.sh     # rotation_check SHIP-ID: PASS or FAIL from a layout dump
S=RZCY820AG0F; source tools/device/offline_restart.sh    # cut the app's network, kill it, count its readings
```

They read the screen from layout dumps, not screenshots, so nothing personal on a phone is kept.

**CI** (GitHub Actions, `.github/workflows/`) runs the domain and app unit tests for both builds, lint, the release
build, pgTAP with the advisors, and the firmware tests with sanitizers and fuzzing, on every push.

## Further reading

- [`docs/agent/STATUS.md`](docs/agent/STATUS.md): what is proven, and on what.
- [`docs/TEST_PYRAMID.md`](docs/TEST_PYRAMID.md): the tests by layer.
- [`docs/THREAT_MODEL.md`](docs/THREAT_MODEL.md): attacks, what is prevented, what is only detected, what is left.
- [`docs/FIELD_TEST.md`](docs/FIELD_TEST.md): a script for trying it with phones and a cooler, and what to film.
- [`docs/demo/`](docs/demo/README.md): screenshots from the device runs.
- [`docs/agent/FINAL_REPORT.md`](docs/agent/FINAL_REPORT.md): what the rebuild changed, gate by gate.
- [`docs/protocol/LOGGER_PROTOCOL.md`](docs/protocol/LOGGER_PROTOCOL.md) and [`firmware/WALKTHROUGH.md`](firmware/WALKTHROUGH.md): the logger.
- `docs/ARCHITECTURE.md`, `COMPONENTS.md`, `SHARED_CONTRACT.md`, `DEMO_FLOW.md`: the original four-person MVP, kept as
  history.
