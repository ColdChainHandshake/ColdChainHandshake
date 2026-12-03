package com.coldchain.handshake.ui.screens

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.coldchain.handshake.models.ShipmentStatus
import com.coldchain.handshake.ui.theme.StatusAmber
import com.coldchain.handshake.ui.theme.StatusGreen

/**
 * What a shipment's status means for the cargo, which decides the colour it is shown in. Found on the emulator (3 Dec):
 * Transit drew QUARANTINED in green and ACCEPTED in amber.
 */
enum class StatusTone {
    GOOD, HELD, NEUTRAL;

    /** Green only for an accepted shipment; amber for one held, as the verdict panel shows UNKNOWN; neutral otherwise. */
    @Composable
    fun color(): Color = when (this) {
        GOOD -> StatusGreen
        HELD -> StatusAmber
        NEUTRAL -> MaterialTheme.colorScheme.primary
    }

    companion object {
        fun of(status: ShipmentStatus): StatusTone = when (status) {
            ShipmentStatus.ACCEPTED -> GOOD
            ShipmentStatus.QUARANTINED, ShipmentStatus.REPLACEMENT_REQUESTED -> HELD
            ShipmentStatus.CREATED, ShipmentStatus.DISPATCHED, ShipmentStatus.IN_TRANSIT,
            ShipmentStatus.ARRIVED, ShipmentStatus.INSPECTED -> NEUTRAL
        }
    }
}
