# Security review, Phase 6 (6.6), 3 Dec 2026

**Scope:** `git diff gate-4..HEAD` on `rebuild/trust-core`: 12 commits, 59 files, of which one changes the server
(`supabase/migrations/0005_location_privacy.sql`).

**How:** the `security-review` skill, run once from Claude Code. Its identification step went to a fresh, bounded
agent: one sitting, code reading only, no Gradle, Docker, devices, MCP or network, no files changed. The skill's rules
were used as they stand: high-confidence findings only (8 of 10 or more), with denial of service, missing hardening,
test-only files and documents excluded. The plugin's earlier failure ("model could not be reached") did not recur;
`py -m pip install --upgrade certifi pip-system-certs` reported both already current.

**Result: no vulnerability at confidence 8 or above.** With no findings, the false-positive filtering step had nothing
to filter.

## What was checked, and why each holds

- **The read rule on `gps_points` (`private.can_see_location`).**
  - It is the only read rule on the table. A point is readable by the shipment's sender, or by the owner of the
    device stored in the row.
  - The device route can't be borrowed:
    - `register_device` won't take over another person's `device_id` (CC005);
    - `append_gps_points` writes only for the caller's own device, and only while they hold custody (CC002).
  - `0006_location_privacy.test.sql` shows the receiver, a second courier and a stranger each read nothing. No other
    table, view or function returns a location.
- **`SECURITY DEFINER` and grants.**
  - `can_see_location` follows the `is_member` pattern: `search_path = ''`, revoked from PUBLIC, granted to
    `authenticated`, and on the deny-by-default allow-list.
  - `location_retention`, `trip_ended_at` and `purge_expired_location` are granted to no client role. A client
    calling the purge gets 42501 (pgTAP).
  - The purge is not `SECURITY DEFINER`, so only the owner can run it.
- **`append_gps_points` input.**
  - The identity and custody checks come first.
  - Each point's types are checked inside a `CASE`, so the order is fixed. Values are compared as `numeric`
    before any cast, so nothing overflows.
  - Times must be whole numbers within the shipment's life, there are at most 500 points per call, and a
    duplicate ID is ignored. There is no dynamic SQL.
- **The phone (S8).**
  - `forgetSentLocation` and `deleteSettled` delete only local rows, with a fixed query.
  - Transit's and Handover's location lines only choose what is shown; the server's rule enforces access.
  - `roleOnShipment` (R2) asks twice for rows the caller can already read.
- **Core-domain (`c93cab7`).**
  - `UploadAudit`, `HandoverVerdictEngine` (`TRIP_START_UNKNOWN` holds the shipment, never passes it) and
    `formatDuration` decide nothing on the server.
  - `addPeople` shows the sender only the addresses they typed, and the server's messages.
- **Debug and tools.**
  - `DebugTools.rewriteHistoryFrom` uses bound `?` arguments and lives only in the debug source set.
  - `tools/device/*` take their input from the developer's own arguments and the device's layout output; Python
    runs with `-I`.

## Noted, below the threshold

| ID | Severity | Where | What | Decision |
|---|---|---|---|---|
| P6-1 | Info | `0005_location_privacy.sql`, `private.can_see_location` | A signed-in user who owns a device could call it with any shipment ID. The result is one bit: whether that shipment exists, has ended (ACCEPTED or REPLACEMENT_REQUESTED) and did so more than 30 days ago. No location. | Not reachable: the API exposes only the `public` and `graphql_public` schemas (`supabase/config.toml`), so `private` functions can't be called over REST. It can only be used inside a policy. If `private` is ever exposed, add a membership check. Recorded in DECISIONS; no change. |
| P6-2 | Info | `append_gps_points` | The earliest allowed point time is the shipment's creation, not the start of the caller's custody. | The points still carry the caller's own device, and no one else's location is exposed. An integrity quirk only. No change. |
| P6-3 | Info | the read rule | The 30-day limit starts only when the trip ends (ACCEPTED or REPLACEMENT_REQUESTED). A shipment left QUARANTINED stays readable by its sender. | The design: QUARANTINED counts as on the move (Gate 5 S6). Already in THREAT_MODEL ("Left: the sender sees the whole route while the trip goes on"). |

## Branch review

`pr-review-toolkit`'s code reviewer, bounded the same way (one sitting, code only, nothing changed), over the same
range for correctness, the project's rules and honesty. It found one Medium issue and three Low ones, all fixed on
3 Dec, each test-first:

| ID | Severity | Where | What | Fix, and the test that failed first |
|---|---|---|---|---|
| B6-1 | Medium (privacy) | `0005_location_privacy.sql`, `private.trip_ended_at` | A receiver who records FAIL or UNKNOWN at delivery takes custody of a QUARANTINED shipment, which never becomes ACCEPTED. So the trip never "ended", the sender could read the route for ever, and the purge never deleted it. This contradicted the 30-day promise in README, THREAT_MODEL and the app. | Migration `0006_trip_end_for_retention.sql`: the trip also ends at a custody move to a member with the receiver role. Quarantined on the road, it still counts as on the move. pgTAP `0006_location_privacy` gained two cases: still readable on the road, unreadable 31 days after the receiver took it, purged. Both failed first. pgTAP Files=6, Tests=281, PASS; advisors clean. Live tests: HEAD 4/4, `05b342e` 3/3. Applied to the dev project through MCP; grants unchanged; `SHIP-010819` now counts as ended. |
| B6-2 | Low (test) | `0006_location_privacy.test.sql` "a fractional time is refused" | The time was in 2023, so the date check refused it and the whole-number check was untested. | Dated now plus 0.5 ms; the mutant that drops the whole-number check is killed. |
| B6-3 | Low (honesty) | `DispatchViewModel` | When some addresses failed, the banner said "people weren't added", although the others had been. | "Created SHIP-…. Not added: <address> (reason)". `DispatchViewModelTest.aRefusedPersonIsReportedAndTheShipmentStays` (expectation changed, failed first). |
| B6-4 | Low (display) | `TransitViewModel.watch` | One failed member read on the first round left a non-sender "waiting for live GPS updates" until custody next moved. | The member list is read again on every round until this person's role is known; the backoff is unchanged. `TransitViewModelTest.aFailedFirstMemberReadIsTriedAgainUntilTheRoleIsKnown`, failed first. |
| B6-5 | Minor | `BreachDetector.formatDuration` | Two KDoc blocks; the first was stale. | Removed. |

The reviewer also checked and found sound:
- the `0005` access rules, the `append_gps_points` checks and their order, and `plan(27)`;
- the `0003` fixture edit;
- that `forgetSentLocation` doesn't re-enter the sync lock;
- that no Room entity or RPC changed;
- `TRIP_START_UNKNOWN`, `UploadAudit`'s SYNCED filter, the `formatDuration` limits, `addPeople`'s handling of
  cancellation, and `StatusTone` covering every status;
- the device scripts;
- the honesty of the Dispatch and location wording.

Noted, not changed: points still unsent when a phone's process dies after custody has moved are refused later and
stay on that phone as REJECTED until its next trip ends (a narrow window).
