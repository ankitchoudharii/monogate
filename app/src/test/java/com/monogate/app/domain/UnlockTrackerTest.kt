package com.monogate.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UnlockTrackerTest {

    @Test
    fun `ten minute unlock expires cleanly at boundary`() {
        val start = 1_700_000_000_000L
        val expiry = UnlockTracker.computeExpiryMillis(start, 10)
        assertEquals(start + 600_000L, expiry)

        assertTrue(UnlockTracker.isUnlocked(expiry, start))
        assertTrue(UnlockTracker.isUnlocked(expiry, expiry - 1L))
        assertFalse(UnlockTracker.isUnlocked(expiry, expiry))
        assertFalse(UnlockTracker.isUnlocked(expiry, expiry + 1L))
        assertFalse(UnlockTracker.isUnlocked(null, start))
    }

    @Test
    fun `remainingMillis clamps to zero and formats countdown`() {
        val expiry = 100_000L
        assertEquals(90_000L, UnlockTracker.remainingMillis(expiry, 10_000L))
        assertEquals(0L, UnlockTracker.remainingMillis(expiry, 120_000L))
        assertEquals(0L, UnlockTracker.remainingMillis(null, 10_000L))

        assertEquals("10:00", UnlockTracker.formatCountdown(600_000L))
        assertEquals("09:59", UnlockTracker.formatCountdown(598_500L))
        assertEquals("00:01", UnlockTracker.formatCountdown(1L))
        assertEquals("00:00", UnlockTracker.formatCountdown(0L))
    }

    @Test
    fun `pruneExpired removes expired entries only`() {
        val now = 500_000L
        val map = mapOf(
            "com.expired" to 499_999L,
            "com.exact" to 500_000L,
            "com.active" to 500_001L
        )
        val pruned = UnlockTracker.pruneExpired(map, now)
        assertEquals(mapOf("com.active" to 500_001L), pruned)
    }
}
