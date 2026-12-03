package com.coldchain.handshake.ui.screens

/** Lines the Handover screen always shows, so a verdict is never read as a statement about real temperatures. */
object HandoverScreenText {
    const val SIMULATED_ON_COURIERS_PHONE =
        "Readings are simulated on the courier's phone; no hardware logger was used."
    const val SIMULATED_ON_THIS_PHONE =
        "Readings are simulated on this phone; no hardware logger was used."
}
