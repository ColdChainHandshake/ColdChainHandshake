# Field test

A script for trying Cold Chain Handshake outside the test suite, and for filming it. Updated 3 Dec 2026 for build
`0.5.0` (the branch `rebuild/trust-core`). This is a prototype: use water bottles or empty vials, never real vaccine
or medicine stock.

Part A works today with two phones (or a phone and the emulator). Every reading in Part A is **simulated on the
courier's phone**: it shows the rules, the server's checks and the handovers, not real temperatures. Say so on camera.
Part B needs a hardware logger, which doesn't exist (`HARDWARE = none`); it is the test that would make the
temperature claim real.

## Before you start

- **Two builds.** The release app (`com.coldchain.handshake`) is what a person would use: signed in, no debug tools.
  The debug app (`com.coldchain.handshake.debug`) adds the Chaos tab, a Pause/Tick control on Transit and "Continue
  Without an Account (Debug)" (local mode). Both can be installed side by side, and each keeps its own sign-in.
- **Accounts.** A sender, two couriers and a receiver on the dev project. Gmail plus-addresses on one inbox are four
  accounts to Supabase. The sender can only add people who already have an account, so they sign up first.
- **One account per install.** A phone's install stays with the first account that signs in on it (its device key is
  registered to that person), so courier and receiver need different installs, and a handover pair should be on two
  physical devices.
- **Filming.** Screen recording on each phone, and a third camera on the cooler. Turn on Do Not Disturb first, and
  don't film a sender's or courier's screen while it shows the location: it is your real position.

## Part A: what you can show now

| # | Do this | Expect | Film |
|---|---|---|---|
| A1 | Sender creates a shipment with two couriers (commas between) and a receiver, then dispatches it. Courier A takes custody on Transit and records for 5 minutes | One reading a minute; Transit says "simulated on this phone" | The label code (the shipment ID only), courier A's recording screen |
| A2 | Courier A: Handover, choose courier B under "Taking Over", Confirm Handover. Courier B on their own phone: Handover, record what they found (PASS) | Custody moves to B; A's phone stops recording by itself; B's starts. B is asked for Nearby devices and location before confirming | Both Handover screens |
| A3 | B records 3 minutes, names the receiver and confirms; the receiver records PASS within 3 minutes of B's last reading | ACCEPTED; every phone stops recording; each handover has two confirmations from two devices | The receiver's verdict and "Custody has moved" |
| A4 | Location (S8): the receiver and courier B watch Transit while A records | Neither sees A's position: "Only the sender and the courier whose phone recorded it can see where this shipment is." The sender sees it (don't film that) | The receiver's line |
| A5 | Courier: Chaos tab, Inject Heat Spike for 10 minutes, then deactivate | One alert, not one per reading; escalation notifications if nobody acknowledges; the receiver sees FAIL and can't record PASS | The alert list, the notification, the verdict |
| A6 | Courier's phone switched off (or left without power) for over 3 minutes, then on again and the app opened | Recording resumes; the next person sees UNKNOWN, "The readings have a gap", and can't record PASS; a DATA_GAP alert is raised. Seen on 3 Dec with a gap of four days | The verdict and the alert notification |
| A7 | Courier: aeroplane mode for 10 minutes while recording, then back online | Readings keep being stored and reach the server afterwards, in order | The telemetry log moving from PENDING to SYNCED |
| A8 | Receiver: try to record PASS when the screen says FAIL or UNKNOWN | Only the stricter verdicts are offered | The verdict options |
| A9 | Rotate the phone while on Transit or Handover | Nothing lost (`tools/device/rotation_check.sh` checks this from a layout dump) | |

### Local mode and the logger check (debug app only)

One phone plays every part, and a **virtual logger** in the app records alongside the simulator. Its key is in the app,
so it proves nothing about temperature; it shows the check a receiver would run on a real logger.

| # | Do this | Expect | Film |
|---|---|---|---|
| L1 | Sign-in screen: Continue Without an Account (Debug). Dispatch: Create Shipment, Dispatch Shipment, then **Start Journey**. Transit: Resume, let it record 5 minutes | Readings one a minute. Without Start Journey the trip has no start and the verdict says "The trip's start isn't recorded, so the shipment is held" | Transit |
| L2 | Handover | **LOGGER: PASSED**, "The logger's own signed history matches the shipment's readings"; FINAL VERDICT: PASS | The logger line and the verdict |
| L3 | Chaos tab: Scenario 4b, Rewrite last five readings. Then Handover | **RECORD UNBROKEN** (the chain on the phone was recomputed and still adds up), but **LOGGER: FAILED**, "Reading n differs from the logger's record"; FINAL VERDICT: FAIL; only FAIL can be recorded | The record check, the logger lines, the verdict options |
| L4 | Chaos tab: Scenario 4, Tamper / Corrupt Telemetry in DB, then Handover | The phone's own chain check catches it (the hash no longer matches) | The record check |

### Attacks on the server (dev project only)

These must be tried **as a signed-in app user, through the API**, the way a phone talks to the server. Don't use the
dashboard's SQL editor: it runs as the database owner, which bypasses every rule, so an edit there succeeds and
proves nothing. Never run anything on the old demo project.

| # | Try, as a signed-in user | Expect |
|---|---|---|
| A10 | Update or delete a reading | Refused: no client role may change readings |
| A11 | Upload a reading with an edited temperature but the old hash | Refused, "does not match its hash" (CC004) |
| A12 | Upload a reading dated before the previous one | Refused (CC009) |
| A13 | Upload from an account that doesn't hold custody | Refused (CC002) |
| A14 | Read another courier's location points, as the receiver | Nothing comes back (S8) |
| A15 | Send a location point with a latitude of 91, or 501 points at once | Refused (CC011) |

The easy way to show A10 to A13 is `LiveSupabaseIntegrationTest` (`README.md`, "Tests"): it signs in as real users and
tries each one. Run it against the local stack, not the dev project, because it creates three accounts each time. The
same checks, and A14 and A15, run on every build as database tests (`supabase/tests/database/`).

## Part B: with a hardware logger (future)

Needs the logger firmware (`firmware/WALKTHROUGH.md`) on a board, the logger's key and start enrolled on the shipment
at creation, and the app reading it over Bluetooth. None of this has been done: no board was chosen, and before one is
used the firmware needs the history cap in `WALKTHROUGH.md` (security review S9).

| # | Do this | Expect | Film |
|---|---|---|---|
| B1 | Cooler with ice packs and the logger taped inside, lid closed, 2 hours | PASS; the receiver's phone reads the logger directly and it matches the server's copy | The receiver reading the logger |
| B2 | Open the lid in a warm room for 20 minutes | Heat excursion; FAIL | Thermometer next to the logger, then the verdict |
| B3 | Put the logger in direct contact with a frozen ice pack for 20 minutes | Freeze excursion; FAIL on the freeze-sensitive profile even though it was cold, not warm | Same |
| B4 | Leave the logger out of Bluetooth range for an hour, then come back | The courier's phone back-fills the missed records in order | The telemetry log catching up |
| B5 | Delete the server's last readings, or edit one, through the dashboard as owner | The receiver's logger check reports the difference and fails the handover | The handover screen |
| B6 | Take the logger out of the receiver's reach at handover | UNKNOWN: an enrolled logger the phone can't reach is never "not checked" | The logger line |
| B7 | Set the courier's phone clock an hour ahead | Readings flagged as dated after they arrived | The clock flag on the handover screen |

What none of this proves: that the logger was inside the cargo the whole time. That is a matter of packing and
sealing, and of the receiver's own vial monitor and shake test (`docs/THREAT_MODEL.md`).
