package com.groundcontrol.tuner.ui

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.groundcontrol.tuner.audio.AudioEngine
import com.groundcontrol.tuner.audio.TuningPrecision
import com.groundcontrol.tuner.model.NoteMath
import com.groundcontrol.tuner.model.Tuning
import com.groundcontrol.tuner.model.Tunings
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class TunerViewModel(application: Application) : AndroidViewModel(application) {
    var screen by mutableStateOf(GroundControlScreen.Intro)
        private set
    var tuningIndex by mutableIntStateOf(0)
        private set
    var stringIndex by mutableIntStateOf(0)
        private set
    var detectedHz by mutableStateOf<Double?>(null)
        private set
    var listening by mutableStateOf(false)
        private set
    var isPlucking by mutableStateOf(false)
        private set
    var zoomAmount by mutableFloatStateOf(0f)
        private set
    var signalStrength by mutableFloatStateOf(0f)
        private set
    var inputLevel by mutableFloatStateOf(0f)
        private set
    var micActive by mutableStateOf(false)
        private set
    var micError by mutableStateOf<String?>(null)
        private set
    var micDebug by mutableStateOf<String?>(null)
        private set

    private val audio = AudioEngine(application.applicationContext)
    private var pollJob: Job? = null

    val tuning: Tuning get() = Tunings.all[tuningIndex]
    val targetHz: Double get() = tuning.notes[stringIndex].frequency()

    val rangeCents: Double get() = TuningPrecision.rangeCents(zoomAmount)
    val inTuneCents: Double get() = TuningPrecision.inTuneCents(zoomAmount)

    val cents: Double?
        get() = detectedHz?.let { NoteMath.centsOff(it, targetHz) }

    val isZoomed: Boolean get() = zoomAmount > 0.35f
    val micReceiving: Boolean get() = inputLevel > 0.01f

    fun finishIntro() {
        if (screen == GroundControlScreen.Intro) {
            screen = GroundControlScreen.TuningSelect
        }
    }

    fun selectTuning(index: Int) {
        tuningIndex = index.coerceIn(0, Tunings.all.lastIndex)
        stringIndex = 0
        screen = GroundControlScreen.Tuner
        pushAudioTargets()
        restartListening()
    }

    fun openTuningSelect() {
        screen = GroundControlScreen.TuningSelect
    }

    fun selectString(index: Int) {
        stringIndex = index.coerceIn(0, 5)
        audio.setTarget(targetHz)
    }

    fun restartListening() {
        stopListening()
        pushAudioTargets()
        startListening()
    }

    fun startListening() {
        pushAudioTargets()
        audio.start(viewModelScope)
        listening = true
        pollJob?.cancel()
        pollJob = viewModelScope.launch {
            while (isActive) {
                val snap = audio.currentSnapshot()
                detectedHz = snap.pitchHz
                isPlucking = snap.isPlucking
                zoomAmount = snap.zoomAmount
                micActive = snap.micActive
                micError = snap.error
                micDebug = snap.debugInfo
                inputLevel = snap.inputLevel
                signalStrength = snap.inputLevel.coerceIn(0f, 1f)

                if (snap.pitchHz != null && screen == GroundControlScreen.Tuner) {
                    val candidate = nearestString(snap.pitchHz)
                    val currentCents = kotlin.math.abs(NoteMath.centsOff(snap.pitchHz, targetHz))
                    val candidateCents = kotlin.math.abs(
                        NoteMath.centsOff(snap.pitchHz, tuning.notes[candidate].frequency()),
                    )
                    if (candidate != stringIndex && candidateCents < 20.0 && currentCents > 30.0) {
                        stringIndex = candidate
                        audio.setTarget(targetHz)
                    }
                }
                delay(25)
            }
        }
    }

    fun stopListening() {
        pollJob?.cancel()
        audio.stop()
        listening = false
        detectedHz = null
        isPlucking = false
        zoomAmount = 0f
        signalStrength = 0f
        inputLevel = 0f
        micActive = false
        micError = null
        micDebug = null
    }

    private fun pushAudioTargets() {
        audio.setTarget(targetHz)
        audio.setTuningFrequencies(
            tuning.notes.map { it.frequency() }.toDoubleArray(),
        )
    }

    private fun nearestString(freq: Double): Int {
        val midi = NoteMath.frequencyToMidi(freq)
        return tuning.notes.indices.minByOrNull { i ->
            kotlin.math.abs(tuning.notes[i].midi - midi)
        } ?: stringIndex
    }

    override fun onCleared() {
        stopListening()
        super.onCleared()
    }
}

enum class GroundControlScreen {
    Intro,
    TuningSelect,
    Tuner,
}