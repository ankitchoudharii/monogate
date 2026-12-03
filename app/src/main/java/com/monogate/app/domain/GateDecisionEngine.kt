package com.monogate.app.domain

sealed interface GateDecision {
    data object NoOp : GateDecision
    data class ShowGate(val packageName: String) : GateDecision
    data object DismissGate : GateDecision
}

object GateDecisionEngine {

    const val DEFAULT_LAUNCH_DEBOUNCE_MS = 1_200L

    fun evaluate(
        protectionEnabled: Boolean,
        foregroundPackage: String?,
        ownPackage: String,
        gatedPackages: Set<String>,
        unlockExpiryMillis: Long?,
        nowEpochMillis: Long,
        activeGatePackage: String?,
        lastLaunchPackage: String?,
        lastLaunchElapsedMillis: Long,
        nowElapsedMillis: Long,
        launchDebounceMillis: Long = DEFAULT_LAUNCH_DEBOUNCE_MS
    ): GateDecision {
        if (!protectionEnabled) {
            return if (activeGatePackage != null) GateDecision.DismissGate else GateDecision.NoOp
        }

        if (foregroundPackage == null || foregroundPackage == ownPackage) {
            return if (activeGatePackage != null) GateDecision.DismissGate else GateDecision.NoOp
        }

        if (foregroundPackage !in gatedPackages) {
            return if (activeGatePackage != null) GateDecision.DismissGate else GateDecision.NoOp
        }

        if (UnlockTracker.isUnlocked(unlockExpiryMillis, nowEpochMillis)) {
            return if (activeGatePackage != null) GateDecision.DismissGate else GateDecision.NoOp
        }

        if (activeGatePackage == foregroundPackage) {
            return GateDecision.NoOp
        }

        val elapsedSinceLastLaunch = nowElapsedMillis - lastLaunchElapsedMillis
        if (lastLaunchPackage == foregroundPackage &&
            elapsedSinceLastLaunch in 0 until launchDebounceMillis
        ) {
            return GateDecision.NoOp
        }

        return GateDecision.ShowGate(foregroundPackage)
    }
}
