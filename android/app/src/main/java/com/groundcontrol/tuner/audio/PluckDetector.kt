package com.groundcontrol.tuner.audio

/**
 * Detects guitar pluck attacks via RMS envelope for precision zoom mode.
 */
class PluckDetector(
    private val attackRatio: Float = 1.55f,
    private val sustainThreshold: Float = 0.004f,
    private val holdMs: Long = 1100,
) {
    private var prevRms = 0f
    private var pluckUntil = 0L
    private var zoom = 0f

    fun update(rms: Float, hasPitch: Boolean, nowMs: Long): PluckState {
        val attack = prevRms > 0.0005f && rms > prevRms * attackRatio && rms > sustainThreshold
        if (attack) {
            pluckUntil = nowMs + holdMs
        } else if (hasPitch && rms > sustainThreshold) {
            pluckUntil = pluckUntil.coerceAtLeast(nowMs + 250)
        }

        val isPlucking = nowMs < pluckUntil && (hasPitch || rms > sustainThreshold * 0.7f)
        val targetZoom = if (isPlucking && hasPitch) 1f else 0f
        zoom += (targetZoom - zoom) * if (isPlucking) 0.25f else 0.1f

        prevRms = rms
        return PluckState(isPlucking, zoom.coerceIn(0f, 1f))
    }

    fun reset() {
        prevRms = 0f
        pluckUntil = 0L
        zoom = 0f
    }
}

data class PluckState(
    val isPlucking: Boolean,
    val zoomAmount: Float,
)