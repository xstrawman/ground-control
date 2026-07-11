package com.groundcontrol.tuner.audio

import kotlin.math.abs

/**
 * Median + outlier rejection + adaptive smoothing — steady needle, sensitive to real pitch.
 */
class PitchStabilizer {
    private val history = ArrayDeque<Double>(9)
    private var smoothed: Double? = null

    fun stabilize(raw: Double, zoomAmount: Float, confidence: Double): Double? {
        if (!raw.isFinite() || raw <= 0.0) return smoothed

        val median = if (history.isEmpty()) {
            raw
        } else {
            val sorted = (history + raw).sorted()
            sorted[sorted.size / 2]
        }

        val maxJumpCents = when {
            zoomAmount > 0.5f -> 12.0
            history.size >= 3 -> 18.0
            else -> 35.0
        }
        if (history.isNotEmpty() && smoothed != null) {
            val jump = abs(NoteMathCompat.centsBetween(raw, smoothed!!))
            if (jump > maxJumpCents && confidence < 0.55) return smoothed
        }

        history.addLast(raw)
        while (history.size > 9) history.removeFirst()

        val alpha = when {
            confidence > 0.7 -> 0.28
            zoomAmount > 0.5f -> 0.2
            zoomAmount > 0.2f -> 0.14
            else -> 0.1
        }

        val prev = smoothed
        smoothed = if (prev == null) {
            median
        } else {
            alpha * median + (1.0 - alpha) * prev
        }
        return smoothed
    }

    fun reset() {
        history.clear()
        smoothed = null
    }
}

private object NoteMathCompat {
    fun centsBetween(a: Double, b: Double): Double =
        1200.0 * (kotlin.math.ln(a / b) / kotlin.math.ln(2.0))
}

object TuningPrecision {
    const val WIDE_RANGE_CENTS = 50.0
    const val ZOOM_RANGE_CENTS = 10.0
    const val WIDE_IN_TUNE_CENTS = 5.0
    const val ZOOM_IN_TUNE_CENTS = 2.0

    fun rangeCents(zoomAmount: Float): Double =
        ZOOM_RANGE_CENTS + (WIDE_RANGE_CENTS - ZOOM_RANGE_CENTS) * (1.0 - zoomAmount)

    fun inTuneCents(zoomAmount: Float): Double =
        ZOOM_IN_TUNE_CENTS + (WIDE_IN_TUNE_CENTS - ZOOM_IN_TUNE_CENTS) * (1.0 - zoomAmount)
}