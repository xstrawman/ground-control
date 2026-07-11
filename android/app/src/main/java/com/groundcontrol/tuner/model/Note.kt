package com.groundcontrol.tuner.model

import kotlin.math.pow

data class Note(val name: String, val midi: Int) {
    fun frequency(): Double = NoteMath.midiToFrequency(midi.toDouble())
}

object NoteMath {
    const val A4_FREQ = 440.0
    const val A4_MIDI = 69.0
    const val IN_TUNE_CENTS = 5.0
    const val RANGE_CENTS = 50.0

    fun midiToFrequency(midi: Double): Double =
        A4_FREQ * 2.0.pow((midi - A4_MIDI) / 12.0)

    fun frequencyToMidi(freq: Double): Double =
        12.0 * (freq / A4_FREQ).let { kotlin.math.ln(it) / kotlin.math.ln(2.0) } + A4_MIDI

    fun centsOff(detected: Double, target: Double): Double {
        if (detected <= 0.0 || target <= 0.0) return 0.0
        return 1200.0 * (kotlin.math.ln(detected / target) / kotlin.math.ln(2.0))
    }

    fun formatCents(cents: Double): String = when {
        kotlin.math.abs(cents) < 0.5 -> "ORBIT LOCKED"
        cents > 0 -> "+${cents.toInt()}¢ DRIFT HIGH"
        else -> "${cents.toInt()}¢ DRIFT LOW"
    }
}