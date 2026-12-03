package com.coldchain.handshake.handover

import com.coldchain.handshake.models.HandoverVerdict
import com.coldchain.handshake.safety.TemperatureVerdict
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Found on the emulator (3 Dec): a local trip recorded without "Start Journey" has no start time, so its temperature
 * can't be judged and the verdict is UNKNOWN, rightly. But the reason said "the readings have a gap", which was false:
 * the readings were a minute apart. An unknown start is its own reason.
 */
class TripStartUnknownTest {

    @Test
    fun anUnknownTripStartIsHeldWithoutBeingCalledAGap() {
        val evaluation = HandoverVerdictEngine.evaluate(
            temperature = TemperatureVerdict.UNKNOWN, integrityPassed = true, workerSigned = true, pharmacistSigned = true,
            tripStartKnown = false
        )

        assertEquals(HandoverVerdict.UNKNOWN, evaluation.verdict)
        assertEquals(listOf(HandoverFailureReason.TRIP_START_UNKNOWN), evaluation.failureReasons)
    }

    @Test
    fun aKnownStartWithAGapIsStillAGap() {
        val evaluation = HandoverVerdictEngine.evaluate(
            temperature = TemperatureVerdict.UNKNOWN, integrityPassed = true, workerSigned = true, pharmacistSigned = true
        )

        assertEquals(listOf(HandoverFailureReason.TEMPERATURE_UNKNOWN), evaluation.failureReasons)
    }

    @Test
    fun anUnknownStartDoesNotHideAHeatBreach() {
        val evaluation = HandoverVerdictEngine.evaluate(
            temperature = TemperatureVerdict.FAIL, integrityPassed = true, workerSigned = true, pharmacistSigned = true,
            tripStartKnown = false
        )

        assertEquals(HandoverVerdict.FAIL, evaluation.verdict)
    }
}
