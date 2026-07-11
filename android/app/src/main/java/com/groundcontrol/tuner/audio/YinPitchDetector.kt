package com.groundcontrol.tuner.audio

import kotlin.math.sqrt

data class PitchReading(
    val frequency: Double,
    val confidence: Double,
)

class YinPitchDetector(
    private val sampleRate: Double,
    private val bufferSize: Int,
    private val threshold: Double = 0.14,
) {
    fun detect(samples: FloatArray, hintHz: Double? = null): PitchReading? {
        if (samples.size < bufferSize) return null

        val window = samples.copyOfRange(samples.size - bufferSize, samples.size)
        val rms = sqrt(window.map { it * it }.average()).toFloat()
        if (rms < 0.002f) return null

        val yin = differenceFunction(window)
        val cmndf = cumulativeMeanNormalizedDifference(yin)

        val minTau = when {
            hintHz != null && hintHz > 0 -> (sampleRate / (hintHz * 1.18)).toInt()
            else -> (sampleRate / 1200.0).toInt()
        }.coerceAtLeast(2)

        val maxTau = when {
            hintHz != null && hintHz > 0 -> (sampleRate / (hintHz * 0.82)).toInt()
            else -> (sampleRate / 60.0).toInt()
        }.coerceAtMost(cmndf.size - 1)

        if (minTau >= maxTau) return null

        val (tau, confidence) = findBestTau(cmndf, minTau, maxTau) ?: return null
        val betterTau = parabolicInterpolation(cmndf, tau)
        val freq = sampleRate / betterTau

        if (freq !in 60.0..1200.0) return null
        if (confidence > threshold) return null

        return PitchReading(freq, 1.0 - confidence.coerceIn(0.0, 1.0))
    }

    private fun findBestTau(cmndf: DoubleArray, minTau: Int, maxTau: Int): Pair<Int, Double>? {
        var bestTau = -1
        var bestVal = Double.MAX_VALUE

        for (tau in minTau until maxTau) {
            if (cmndf[tau] < bestVal) {
                bestVal = cmndf[tau]
                bestTau = tau
            }
        }

        if (bestTau < 0 || bestVal >= threshold * 1.35) return null

        // Local minimum refinement
        var tau = bestTau
        while (tau + 1 < maxTau && cmndf[tau + 1] < cmndf[tau]) tau++

        return tau to cmndf[tau]
    }

    private fun differenceFunction(samples: FloatArray): DoubleArray {
        val half = samples.size / 2
        val yin = DoubleArray(half)
        for (tau in 1 until half) {
            var sum = 0.0
            for (i in 0 until half) {
                val diff = samples[i] - samples[i + tau]
                sum += diff * diff
            }
            yin[tau] = sum
        }
        return yin
    }

    private fun cumulativeMeanNormalizedDifference(yin: DoubleArray): DoubleArray {
        val cmndf = DoubleArray(yin.size)
        cmndf[0] = 1.0
        var runningSum = 0.0
        for (tau in 1 until yin.size) {
            runningSum += yin[tau]
            cmndf[tau] = if (runningSum == 0.0) 1.0 else yin[tau] * tau / runningSum
        }
        return cmndf
    }

    private fun parabolicInterpolation(cmndf: DoubleArray, tau: Int): Double {
        if (tau == 0 || tau >= cmndf.size - 1) return tau.toDouble()
        val s0 = cmndf[tau - 1]
        val s1 = cmndf[tau]
        val s2 = cmndf[tau + 1]
        val denom = 2.0 * (2.0 * s1 - s2 - s0)
        if (denom == 0.0) return tau.toDouble()
        val adjustment = (s2 - s0) / denom
        return if (adjustment.isFinite()) tau + adjustment else tau.toDouble()
    }
}