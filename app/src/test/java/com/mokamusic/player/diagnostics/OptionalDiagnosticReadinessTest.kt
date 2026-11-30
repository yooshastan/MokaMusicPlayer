package com.mokamusic.player.diagnostics

import org.junit.Assert.assertEquals
import org.junit.Test
import com.mokamusic.player.diagnostics.OptionalDiagnosticReadiness as Gate
import com.mokamusic.player.diagnostics.OptionalDiagnosticReadiness.State

class OptionalDiagnosticReadinessTest {
    private val sample = Gate.Observation(7, 100, 200, true)
    private fun state(enabled: Boolean = true, supported: Boolean = true,
        compatible: Boolean = true, authorized: Boolean = true, generation: Long = 7,
        now: Long = 150, evidence: Gate.Observation? = sample) =
        Gate.evaluate(enabled, supported, compatible, authorized, generation, now, evidence)

    @Test fun defaultIsDisabled() = assertEquals(State.DISABLED, Gate.evaluate())
    @Test fun disabledWinsOverAllEvidence() = assertEquals(State.DISABLED, state(enabled = false))
    @Test fun absentHelperIsUnavailable() = assertEquals(State.UNAVAILABLE, state(supported = false))
    @Test fun incompatibleHelperIsNotReady() = assertEquals(State.INCOMPATIBLE, state(compatible = false))
    @Test fun revocationRejectsPreviouslyFreshEvidence() = assertEquals(State.DENIED, state(authorized = false))
    @Test fun noEvidenceWaits() = assertEquals(State.WAITING, state(evidence = null))
    @Test fun partialEvidenceWaits() = assertEquals(State.WAITING, state(evidence = sample.copy(complete = false)))
    @Test fun currentEvidenceIsLocallyReady() = assertEquals(State.READY, state())
    @Test fun restartInvalidatesOldGeneration() = assertEquals(State.STALE, state(generation = 8))
    @Test fun expiresAtBoundary() = assertEquals(State.STALE, state(now = 200))
    @Test fun futureTimestampRejected() = assertEquals(State.STALE, state(now = 99))
    @Test fun invalidClockRejected() = assertEquals(State.STALE, state(now = -1))
    @Test fun invalidExpiryRejected() = assertEquals(State.STALE, state(evidence = sample.copy(expiresElapsedMs = 100)))
    @Test fun negativeGenerationRejected() = assertEquals(State.STALE,
        state(generation = -1, evidence = sample.copy(generation = -1)))
}
