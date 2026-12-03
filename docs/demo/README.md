# Demo screenshots

Taken on the Android emulator (Pixel 7 image, Android 16) against the dev Supabase project, all with builds of `a14ecc1`: `01` on 28 Nov 2026, the rest on 3 Dec 2026. Later commits changed some
wording on these screens (for example "Dispatch Shipment", "Logger label"). Every reading is simulated on the courier's phone; no logger hardware was used. Screens that show a courier's
location, an email address or anything personal were not captured. The phone runs (a Galaxy S24) were checked from
layout dumps instead of screenshots. What each run proved is in `docs/agent/PROGRESS.md` (3 Dec).

| File | What it shows |
|---|---|
| `01_sender_dispatched.png` | The sender has created and dispatched a shipment; its label code is the shipment ID only (28 Nov, `SHIP-010819`) |
| `02_courier_b_handover_after_a_gap.png` | `SHIP-010819` after its courier's phone stopped for four days: the second courier's Handover shows UNKNOWN, "The readings have a gap" |
| `03_courier_b_holds_it_location_line.png` | The same courier after taking over: the DATA_GAP alert, the location-privacy line (S8), UNKNOWN recorded |
| `04_courier_b_recording.png` | The second courier recording (release build); location refused on this emulator, so none is recorded |
| `05_courier_b_handover_pass.png` | The demo run `SHIP-4FCC45`: the second courier's Handover before taking over, PASS |
| `06_courier_b_took_over_privacy_line.png` | After taking over: "Recorded: PASS", custody moved, the privacy line in place of the first courier's location |
| `07_final_state_accepted.png` | The demo shipment ACCEPTED, as the second courier's phone sees it |
| `08_alert_notification.png` | An alert's own notification on the device (the DATA_GAP alert above, escalated to supervisor) |
| `09_local_mode_logger_passed.png` | Debug local mode: the shipment's virtual logger checked at handover, PASSED. The verdict is UNKNOWN because local mode had no trip start (found here, fixed afterwards) |
| `10_local_mode_chaos_rewrite_logger_failed.png` | After the chaos lab rewrote five readings and recomputed the chain: the record still adds up, the logger check FAILED, the verdict FAIL |
