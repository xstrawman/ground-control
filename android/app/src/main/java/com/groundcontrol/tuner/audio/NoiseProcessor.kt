package com.groundcontrol.tuner.audio

import kotlin.math.sqrt

/**
 * High-pass filter + adaptive noise floor + soft noise gate.
 * Tuned for guitar: sensitive to plucks, ignores steady background hum.
 */
class NoiseProcessor(
    sampleRate: Double,
    private val gateMultiplier: Float = 1.65f,
) {
    private val hpAlpha = (2.0 * Math.PI * 70.0 / sampleRate).toFloat().coerceIn(0f, 1f)
    private var hpPrevIn = 0f
    private var hpPrevOut = 0f
    private var noiseFloor = 0.002f
    private val noiseAlpha = 0.015f

    val currentNoiseFloor: Float get() = noiseFloor

    fun process(samples: FloatArray): ProcessedAudio {
        if (samples.isEmpty()) return ProcessedAudio(FloatArray(0), 0f, false, 0f)

        val cleaned = FloatArray(samples.size)
        var sumSq = 0.0
        var peak = 0f
        for (i in samples.indices) {
            val hp = highPass(samples[i])
            cleaned[i] = hp
            val abs = kotlin.math.abs(hp)
            sumSq += hp * hp
            if (abs > peak) peak = abs
        }
        val rms = sqrt(sumSq / samples.size).toFloat()

        // Learn noise floor only during quiet passages
        if (rms < noiseFloor * 1.8f && peak < noiseFloor * 4f) {
            noiseFloor = noiseFloor * (1f - noiseAlpha) + rms * noiseAlpha
        }
        noiseFloor = noiseFloor.coerceIn(0.0008f, 0.06f)

        val threshold = noiseFloor * gateMultiplier
        val snr = rms / noiseFloor.coerceAtLeast(0.0001f)

        // Accept guitar plucks: need RMS above floor OR sharp peak (attack)
        val aboveGate = rms > threshold || peak > threshold * 2.2f || snr > 2.2f

        if (aboveGate && snr > 1.5f) {
            val reduction = noiseFloor * 0.55f
            for (i in cleaned.indices) {
                val sign = if (cleaned[i] >= 0f) 1f else -1f
                val mag = kotlin.math.abs(cleaned[i]) - reduction
                cleaned[i] = sign * mag.coerceAtLeast(0f)
            }
        }

        return ProcessedAudio(cleaned, rms, aboveGate, snr)
    }

    private fun highPass(sample: Float): Float {
        val out = hpAlpha * (hpPrevOut + sample - hpPrevIn)
        hpPrevIn = sample
        hpPrevOut = out
        return out
    }

    fun reset() {
        hpPrevIn = 0f
        hpPrevOut = 0f
        noiseFloor = 0.002f
    }
}

data class ProcessedAudio(
    val samples: FloatArray,
    val rms: Float,
    val aboveNoiseGate: Boolean,
    val snr: Float,
)