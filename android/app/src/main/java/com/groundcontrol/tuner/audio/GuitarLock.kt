package com.groundcontrol.tuner.audio

import com.groundcontrol.tuner.model.NoteMath
import kotlin.math.abs

/**
 * Keeps pitch locked on the active guitar string — rejects background tones.
 */
class GuitarLock {
    private var lockedHz: Double? = null
    private var holdUntilMs = 0L

    fun update(
        reading: PitchReading?,
        targetHz: Double,
        tuningHz: DoubleArray,
        rms: Float,
        noiseFloor: Float,
        nowMs: Long,
    ): PitchReading? {
        if (reading == null) {
            return holdOrNull(nowMs)
        }

        val snapped = snapToGuitarFundamental(reading.frequency, targetHz, tuningHz)
        val snr = if (noiseFloor > 0f) rms / noiseFloor else 0f

        // Strong guitar signal — accept more readily
        val nearestCents = tuningHz.minOf { abs(NoteMath.centsOff(snapped, it)) }
        val targetCents = abs(NoteMath.centsOff(snapped, targetHz))

        val minConfidence = when {
            snr > 8f && nearestCents < 30 -> 0.08
            snr > 4f && nearestCents < 40 -> 0.15
            snr > 2f -> 0.25
            else -> 0.4
        }

        if (reading.confidence < minConfidence && nearestCents > 35) {
            return holdOrNull(nowMs)
        }

        // Accept if near any string in tuning OR near target
        val accept = nearestCents < 50.0 || targetCents < 60.0 || lockedHz != null
        if (!accept) return holdOrNull(nowMs)

        lockedHz = snapped
        holdUntilMs = nowMs + 320
        return PitchReading(snapped, reading.confidence.coerceAtLeast(0.3))
    }

    private fun holdOrNull(nowMs: Long): PitchReading? {
        if (nowMs < holdUntilMs && lockedHz != null) {
            return PitchReading(lockedHz!!, 0.35)
        }
        if (nowMs > holdUntilMs + 150) lockedHz = null
        return null
    }

    private fun snapToGuitarFundamental(raw: Double, targetHz: Double, tuningHz: DoubleArray): Double {
        val candidates = listOf(raw, raw / 2.0, raw / 3.0, raw / 4.0).filter { it in 55.0..1200.0 }
        return candidates.minByOrNull { candidate ->
            val toTarget = abs(NoteMath.centsOff(candidate, targetHz))
            val toTuning = tuningHz.minOf { abs(NoteMath.centsOff(candidate, it)) }
            toTarget * 0.55 + toTuning * 0.45
        } ?: raw
    }

    fun reset() {
        lockedHz = null
        holdUntilMs = 0L
    }
}