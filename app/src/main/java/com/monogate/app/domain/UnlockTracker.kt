package com.monogate.app.domain

import java.util.Locale

object UnlockTracker {

    const val DEFAULT_UNLOCK_MINUTES = 10

    fun computeExpiryMillis(nowMillis: Long, durationMinutes: Int): Long {
        val safeMinutes = durationMinutes.coerceAtLeast(1)
        return nowMillis + safeMinutes * 60_000L
    }

    fun isUnlocked(expiryMillis: Long?, nowMillis: Long): Boolean {
        return expiryMillis != null && nowMillis < expiryMillis
    }

    fun remainingMillis(expiryMillis: Long?, nowMillis: Long): Long {
        if (expiryMillis == null) return 0L
        return (expiryMillis - nowMillis).coerceAtLeast(0L)
    }

    fun pruneExpired(
        unlockExpiries: Map<String, Long>,
        nowMillis: Long
    ): Map<String, Long> = unlockExpiries.filterValues { it > nowMillis }

    fun formatCountdown(remainingMillis: Long): String {
        val totalSeconds = ((remainingMillis + 999L) / 1000L).coerceAtLeast(0L)
        val minutes = totalSeconds / 60L
        val seconds = totalSeconds % 60L
        return String.format(Locale.US, "%02d:%02d", minutes, seconds)
    }
}
