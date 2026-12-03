package com.coldchain.handshake.safety

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Found on the emulator (3 Dec): a data gap of four days read "No readings for 6096:22", minutes and seconds. Short
 * excursions keep the minutes-and-seconds form people already know from the screens; long ones say hours and days.
 */
class DurationFormatTest {

    private val minute = 60_000L
    private val hour = 60 * minute

    @Test
    fun underAnHourIsMinutesAndSeconds() {
        assertEquals("00:00", BreachDetector.formatDuration(0))
        assertEquals("07:05", BreachDetector.formatDuration(7 * minute + 5_000))
        assertEquals("59:59", BreachDetector.formatDuration(hour - 1_000))
    }

    @Test
    fun anHourOrMoreIsHoursAndMinutes() {
        assertEquals("1 h 00 min", BreachDetector.formatDuration(hour))
        assertEquals("23 h 59 min", BreachDetector.formatDuration(24 * hour - 1_000))
    }

    @Test
    fun aDayOrMoreIsDaysAndHours() {
        // The gap seen on the emulator: 6096 minutes 22 seconds.
        assertEquals("4 d 5 h", BreachDetector.formatDuration(6096 * minute + 22_000))
    }
}
