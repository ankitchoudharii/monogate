package com.monogate.app.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class GateDecisionEngineTest {

    private val ownPkg = "com.monogate.app"
    private val gated = setOf("com.instagram.android", "com.google.android.youtube")

    @Test
    fun `shows gate when gated locked app enters foreground`() {
        val decision = GateDecisionEngine.evaluate(
            protectionEnabled = true,
            foregroundPackage = "com.instagram.android",
            ownPackage = ownPkg,
            gatedPackages = gated,
            unlockExpiryMillis = null,
            nowEpochMillis = 1_000L,
            activeGatePackage = null,
            lastLaunchPackage = null,
            lastLaunchElapsedMillis = 0L,
            nowElapsedMillis = 5_000L
        )
        assertEquals(GateDecision.ShowGate("com.instagram.android"), decision)
    }

    @Test
    fun `allows gated app during active 10 minute unlock window`() {
        val decision = GateDecisionEngine.evaluate(
            protectionEnabled = true,
            foregroundPackage = "com.instagram.android",
            ownPackage = ownPkg,
            gatedPackages = gated,
            unlockExpiryMillis = 601_000L,
            nowEpochMillis = 100_000L,
            activeGatePackage = null,
            lastLaunchPackage = null,
            lastLaunchElapsedMillis = 0L,
            nowElapsedMillis = 5_000L
        )
        assertEquals(GateDecision.NoOp, decision)
    }

    @Test
    fun `re-locks immediately once unlock window expires`() {
        val decision = GateDecisionEngine.evaluate(
            protectionEnabled = true,
            foregroundPackage = "com.instagram.android",
            ownPackage = ownPkg,
            gatedPackages = gated,
            unlockExpiryMillis = 601_000L,
            nowEpochMillis = 601_000L,
            activeGatePackage = null,
            lastLaunchPackage = null,
            lastLaunchElapsedMillis = 0L,
            nowElapsedMillis = 5_000L
        )
        assertEquals(GateDecision.ShowGate("com.instagram.android"), decision)
    }

    @Test
    fun `debounces duplicate launch while activity is opening`() {
        val decision = GateDecisionEngine.evaluate(
            protectionEnabled = true,
            foregroundPackage = "com.instagram.android",
            ownPackage = ownPkg,
            gatedPackages = gated,
            unlockExpiryMillis = null,
            nowEpochMillis = 1_000L,
            activeGatePackage = null,
            lastLaunchPackage = "com.instagram.android",
            lastLaunchElapsedMillis = 4_500L,
            nowElapsedMillis = 5_000L
        )
        assertEquals(GateDecision.NoOp, decision)
    }

    @Test
    fun `dismisses gate when user switches to non-gated app`() {
        val decision = GateDecisionEngine.evaluate(
            protectionEnabled = true,
            foregroundPackage = "com.android.chrome",
            ownPackage = ownPkg,
            gatedPackages = gated,
            unlockExpiryMillis = null,
            nowEpochMillis = 1_000L,
            activeGatePackage = "com.instagram.android",
            lastLaunchPackage = null,
            lastLaunchElapsedMillis = 0L,
            nowElapsedMillis = 5_000L
        )
        assertEquals(GateDecision.DismissGate, decision)
    }

    @Test
    fun `switches gate target if user opens another gated app`() {
        val decision = GateDecisionEngine.evaluate(
            protectionEnabled = true,
            foregroundPackage = "com.google.android.youtube",
            ownPackage = ownPkg,
            gatedPackages = gated,
            unlockExpiryMillis = null,
            nowEpochMillis = 1_000L,
            activeGatePackage = "com.instagram.android",
            lastLaunchPackage = "com.instagram.android",
            lastLaunchElapsedMillis = 4_800L,
            nowElapsedMillis = 5_000L
        )
        assertEquals(GateDecision.ShowGate("com.google.android.youtube"), decision)
    }

    @Test
    fun `never gates own package and dismisses stale gate`() {
        val decision = GateDecisionEngine.evaluate(
            protectionEnabled = true,
            foregroundPackage = ownPkg,
            ownPackage = ownPkg,
            gatedPackages = gated,
            unlockExpiryMillis = null,
            nowEpochMillis = 1_000L,
            activeGatePackage = "com.instagram.android",
            lastLaunchPackage = null,
            lastLaunchElapsedMillis = 0L,
            nowElapsedMillis = 5_000L
        )
        assertEquals(GateDecision.DismissGate, decision)
    }
}
