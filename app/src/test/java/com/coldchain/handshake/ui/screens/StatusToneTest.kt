package com.coldchain.handshake.ui.screens

import com.coldchain.handshake.models.ShipmentStatus
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Found on the emulator (3 Dec): Transit drew QUARANTINED in green, the colour of "all is well", and ACCEPTED in amber.
 * The colour now follows what the status means for the cargo.
 */
class StatusToneTest {

    @Test
    fun onlyAnAcceptedShipmentIsShownAsGood() {
        assertEquals(StatusTone.GOOD, StatusTone.of(ShipmentStatus.ACCEPTED))
    }

    @Test
    fun aHeldShipmentIsShownAsAWarning() {
        assertEquals(StatusTone.HELD, StatusTone.of(ShipmentStatus.QUARANTINED))
        assertEquals(StatusTone.HELD, StatusTone.of(ShipmentStatus.REPLACEMENT_REQUESTED))
    }

    @Test
    fun aShipmentOnItsWayIsNeutral() {
        listOf(
            ShipmentStatus.CREATED, ShipmentStatus.DISPATCHED, ShipmentStatus.IN_TRANSIT,
            ShipmentStatus.ARRIVED, ShipmentStatus.INSPECTED
        ).forEach { assertEquals(it.name, StatusTone.NEUTRAL, StatusTone.of(it)) }
    }
}
