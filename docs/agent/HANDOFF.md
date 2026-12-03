# Handoff: what the owner needs to do

Updated on 3 Dec 2026. Questions first, then your list, most important first. `docs/agent/STATUS.md` says what is
proven and on what; `docs/agent/FINAL_REPORT.md` sums up the rebuild.

## Questions for you

None open.

- Closed 3 Dec: why the S24 stopped recording `SHIP-010819` on 29 Nov. Your answer: it most likely ran out of battery,
  or was switched off, overnight on 28/29 Nov. That fits its only boot afterwards being from the charging screen, on
  2 Dec 20:43. Not observed, so "most likely"; not an app fault. The four-day gap was caught (STATUS).
- Closed earlier: Q1 (dev project access, 24 Nov), Q2 (gate-1, 24 Nov), Q3 (`local.properties`, 26 Nov), Q4 (logger
  protocol signed off, 26 Nov), Q5 (the full proof, 28 Nov).

## Your list

### 0. State of your devices and accounts (3 Dec)

- **Nothing is recording anywhere.**
  - `SHIP-010819` is QUARANTINED: the four-day gap, closed out honestly.
  - `SHIP-4FCC45` is ACCEPTED: the clean demo run.
  - `SHIP-CF3A4A` exists only on the emulator: local mode, paused.
- **The emulator (`cch_pixel_api36`), off:**
  - The debug app is **signed out** and in local mode ("Continue Without an Account (Debug)"). Signing it in again
    needs a fresh email code, for Gate3 Sender or anyone.
  - The release app is signed in as Courier Two. Location was refused on this emulator, so it records without GPS.
- **The S24:**
  - The debug app is signed in as Gate3 Courier.
  - The release app is signed in as Gate3 Receiver.
  - Both are builds of `a14ecc1`, installed in place, so the sign-ins stayed. Later commits (`c93cab7`, `44cb403`)
    change wording, colours, adding people and Transit's member reads. Install the APKs from
    `app/build/outputs/apk/` over them (`adb install -r`, same keys) to keep the sign-ins.
- **The dev project (`yjvoxozaoiarwbusyqke`):** migrations `0000` to `0006` are applied through MCP, with timestamp
  versions. Don't run `supabase db push` against it: it would try to apply them all again.

### 1. Review and merge the pull request

Open as a draft since 3 Dec, evening: https://github.com/ColdChainHandshake/ColdChainHandshake/pull/1 (from
`rebuild/trust-core` into `main`). The gate tags `gate-0` to `gate-6` are pushed (`gate-6` on `83ed1bb`, CI run
47143382324 green). Read it, mark it ready, and merge it yourself; Claude never merges.

### 2. Back up `D:\cch-keys`

`cch-release.jks` and `keystore.properties` sign the release app (PKCS12, alias `cch-release`, random passwords in
the file). If they are lost, an installed release app can't be updated in place. Copy the folder somewhere safe and
offline. Never commit it. A signed release build needs `CCH_RELEASE_KEYS=D:\cch-keys\keystore.properties`; without it
the release APK is built unsigned, as on CI.

### 3. Optional, 1 minute: OTP expiry (security review S7)

Authentication, Providers, Email: set **Email OTP Expiration** to 600 seconds or less. A 6-digit code is one in a
million, so it shouldn't stay valid for the default hour. Claude doesn't change project settings.

### 4. Optional: leaked-password protection

The dev project's security advisor warns "leaked password protection disabled" (Authentication, Attack Protection).
The app signs in with email codes, not passwords, so it doesn't affect it; turning it on clears the warning.

### 5. Optional: delete expired location points on a schedule (S8)

A courier's location points can't be read 30 days after their trip ends: after ACCEPTED or REPLACEMENT_REQUESTED, or
once the receiver has taken the shipment (`0006`). They stay in the table until deleted, though.
- **By hand:** run `select private.purge_expired_location();` in the dashboard's SQL editor now and then.
- **On a schedule:** enable the `pg_cron` extension (Database, Extensions), then run
  `select cron.schedule('purge-location', '0 3 * * *', 'select private.purge_expired_location()');`.

Claude didn't, because enabling an extension is a project setting. **Check:** the `select` returns a number.

### 6. Optional: the three false alerts

DATA_GAP on `SHIP-49A74F` from the receiver's account, 27 Nov 10:46:55 to 10:46:56: 49:29, 12:58 and 718:54. They
came from a bug fixed that day (`91db6ea`). Clients can't delete alerts; delete them in the dashboard (Table editor,
`alerts`) if you like.

### 7. Only if the app is ever published on Google Play

- The Data safety form: precise location, collected while a courier records, shared with the shipment's sender.
- The foreground service types (`connectedDevice`, `location`), with a short video of why.
- A privacy policy.

The app is a prototype and must not be published for real stock in its present state (README, "Honest limits").

### 8. Only if a logger board is ever chosen: firmware memory (security review S9)

Before the firmware runs on a board, cap `max_records` in a history request and send the pages as they are built:
today one request can make the library build about 400 KB (`firmware/WALKTHROUGH.md`, "After step 4").

### 9. Optional: Docker's disk off C:

If Docker ever hangs on "starting": quit Docker Desktop, run `wsl --shutdown`, then start it again. To move its disk:
Docker Desktop, Settings, Resources, Advanced, Disk image location, a folder on D:, Apply & Restart.

## Done (newest first)

- **3 Dec:** the device runs (STATUS), the security pass (`security_review_phase6.md`), migration `0006` on dev.
- **28 Nov:** `gate-4` and `gate-5`; S8 (`0005`) on dev.
- **26 Nov:** the old demo project is gone (you found it no longer in your Supabase account; Claude never contacted
  it). Backups: the branch is pushed at the end of every session, and a verified bundle is made on D:.
- **24 Nov:** Gate 3 on the dev project with two devices; the dev project set up; `gate-1`.
- **23 Nov:** the S24 (`RZCY820AG0F`) with USB debugging; the emulator in `D:\Android\avd`; environment variables.
