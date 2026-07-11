package com.groundcontrol.tuner.audio

import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.util.Log
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicReference

data class AudioSnapshot(
    val pitchHz: Double?,
    val rms: Float,
    val inputLevel: Float,
    val isPlucking: Boolean,
    val zoomAmount: Float,
    val hasSignal: Boolean,
    val micActive: Boolean,
    val error: String?,
    val debugInfo: String?,
)

private data class MicConfig(
    val record: AudioRecord,
    val encoding: Int,
    val sampleRate: Int,
    val readBuffer: Int,
    val label: String,
)

class AudioEngine(private val context: Context) {
    companion object {
        private const val TAG = "GroundControlAudio"
    }

    private var mic: MicConfig? = null
    private var job: Job? = null
    private var analysisBufferSize = 2048

    private val snapshot = AtomicReference(
        AudioSnapshot(null, 0f, 0f, false, 0f, false, false, null, null),
    )
    private val targetHz = AtomicReference(0.0)
    private val tuningHz = AtomicReference(DoubleArray(6))
    private val resetPipeline = AtomicReference(false)

    fun currentSnapshot(): AudioSnapshot = snapshot.get()

    fun setTarget(hz: Double) {
        val prev = targetHz.get()
        if (prev > 0 && kotlin.math.abs(hz - prev) > 0.5) {
            resetPipeline.set(true)
        }
        targetHz.set(hz)
    }

    fun setTuningFrequencies(frequencies: DoubleArray) {
        tuningHz.set(frequencies)
    }

    fun start(scope: CoroutineScope) {
        stop()

        if (ContextCompat.checkSelfPermission(context, android.Manifest.permission.RECORD_AUDIO)
            != PackageManager.PERMISSION_GRANTED
        ) {
            snapshot.set(
                AudioSnapshot(null, 0f, 0f, false, 0f, false, false, "Mic permission not granted", null),
            )
            return
        }

        val config = openMicrophone() ?: run {
            snapshot.set(
                AudioSnapshot(null, 0f, 0f, false, 0f, false, false, "No compatible microphone found", null),
            )
            return
        }
        mic = config
        analysisBufferSize = (config.sampleRate / 20).coerceIn(2048, 4096)

        val noise = NoiseProcessor(config.sampleRate.toDouble())
        val detector = YinPitchDetector(config.sampleRate.toDouble(), analysisBufferSize)
        val stabilizer = PitchStabilizer()
        val pluck = PluckDetector()
        val guitarLock = GuitarLock()
        val sampleBuf = FloatArray(analysisBufferSize * 2)
        var filled = 0
        val floatChunk = FloatArray(config.readBuffer)
        val shortChunk = ShortArray(config.readBuffer)
        var totalReads = 0L

        try {
            config.record.startRecording()
        } catch (e: SecurityException) {
            snapshot.set(
                AudioSnapshot(null, 0f, 0f, false, 0f, false, false, "Mic permission denied", null),
            )
            config.record.release()
            mic = null
            return
        }

        if (config.record.recordingState != AudioRecord.RECORDSTATE_RECORDING) {
            snapshot.set(
                AudioSnapshot(null, 0f, 0f, false, 0f, false, false, "Mic failed to start", null),
            )
            config.record.release()
            mic = null
            return
        }

        snapshot.set(
            AudioSnapshot(null, 0f, 0f, false, 0f, false, true, null, config.label),
        )
        Log.i(TAG, "Recording: ${config.label}")

        job = scope.launch(Dispatchers.Default) {
            while (isActive) {
                val read = when (config.encoding) {
                    AudioFormat.ENCODING_PCM_FLOAT ->
                        config.record.read(floatChunk, 0, floatChunk.size, AudioRecord.READ_BLOCKING)
                    else ->
                        config.record.read(shortChunk, 0, shortChunk.size, AudioRecord.READ_BLOCKING)
                }

                if (read > 0) {
                    totalReads++
                    var chunkPeak = 0f
                    for (i in 0 until read) {
                        val sample = when (config.encoding) {
                            AudioFormat.ENCODING_PCM_FLOAT -> floatChunk[i]
                            else -> shortChunk[i] / 32768f
                        }
                        val abs = kotlin.math.abs(sample)
                        if (abs > chunkPeak) chunkPeak = abs
                        if (filled >= sampleBuf.size) {
                            System.arraycopy(sampleBuf, 1, sampleBuf, 0, sampleBuf.size - 1)
                            filled = sampleBuf.size - 1
                        }
                        sampleBuf[filled++] = sample
                    }

                    val inputLevel = chunkPeak.coerceIn(0f, 1f)

                    if (filled < analysisBufferSize) {
                        snapshot.set(
                            AudioSnapshot(
                                pitchHz = null,
                                rms = 0f,
                                inputLevel = inputLevel,
                                isPlucking = false,
                                zoomAmount = 0f,
                                hasSignal = false,
                                micActive = true,
                                error = null,
                                debugInfo = "Buffering… ${config.label}",
                            ),
                        )
                        continue
                    }

                    if (resetPipeline.getAndSet(false)) {
                        guitarLock.reset()
                        stabilizer.reset()
                        pluck.reset()
                    }

                    val window = sampleBuf.copyOfRange(filled - analysisBufferSize, filled)
                    val processed = noise.process(window)
                    val now = System.currentTimeMillis()
                    val hint = targetHz.get().takeIf { it > 0.0 }

                    // Always attempt pitch detect when there's any audio energy
                    val rawReading = if (processed.rms > 0.0003f || processed.aboveNoiseGate) {
                        detector.detect(processed.samples, hint)
                            ?: detector.detect(processed.samples, null)
                    } else {
                        null
                    }

                    val locked = guitarLock.update(
                        reading = rawReading,
                        targetHz = hint ?: 110.0,
                        tuningHz = tuningHz.get(),
                        rms = processed.rms,
                        noiseFloor = noise.currentNoiseFloor,
                        nowMs = now,
                    )

                    val pluckState = pluck.update(processed.rms, locked != null, now)
                    val stablePitch = locked?.let {
                        stabilizer.stabilize(it.frequency, pluckState.zoomAmount, it.confidence)
                    }

                    snapshot.set(
                        AudioSnapshot(
                            pitchHz = stablePitch,
                            rms = processed.rms,
                            inputLevel = inputLevel.coerceAtLeast(processed.rms * 4f).coerceIn(0f, 1f),
                            isPlucking = pluckState.isPlucking,
                            zoomAmount = pluckState.zoomAmount,
                            hasSignal = stablePitch != null,
                            micActive = true,
                            error = null,
                            debugInfo = config.label,
                        ),
                    )
                } else if (read < 0) {
                    Log.e(TAG, "read error $read")
                    snapshot.set(
                        AudioSnapshot(
                            pitchHz = null,
                            rms = 0f,
                            inputLevel = 0f,
                            isPlucking = false,
                            zoomAmount = 0f,
                            hasSignal = false,
                            micActive = false,
                            error = "Mic read error ($read)",
                            debugInfo = config.label,
                        ),
                    )
                } else if (totalReads == 0L) {
                    snapshot.set(
                        AudioSnapshot(
                            pitchHz = null,
                            rms = 0f,
                            inputLevel = 0f,
                            isPlucking = false,
                            zoomAmount = 0f,
                            hasSignal = false,
                            micActive = true,
                            error = "Mic open but no data yet",
                            debugInfo = config.label,
                        ),
                    )
                }
            }
        }
    }

    private fun openMicrophone(): MicConfig? {
        val sampleRates = intArrayOf(48000, 44100, 22050)
        val sources = intArrayOf(
            MediaRecorder.AudioSource.MIC,
            MediaRecorder.AudioSource.CAMCORDER,
            MediaRecorder.AudioSource.DEFAULT,
            MediaRecorder.AudioSource.VOICE_RECOGNITION,
            MediaRecorder.AudioSource.UNPROCESSED,
        )
        val encodings = intArrayOf(
            AudioFormat.ENCODING_PCM_16BIT,
            AudioFormat.ENCODING_PCM_FLOAT,
        )

        for (rate in sampleRates) {
            for (source in sources) {
                for (encoding in encodings) {
                    val minBuf = AudioRecord.getMinBufferSize(
                        rate,
                        AudioFormat.CHANNEL_IN_MONO,
                        encoding,
                    )
                    if (minBuf <= 0) continue

                    val bufferBytes = minBuf * 4
                    try {
                        val record = AudioRecord(
                            source,
                            rate,
                            AudioFormat.CHANNEL_IN_MONO,
                            encoding,
                            bufferBytes,
                        )
                        if (record.state != AudioRecord.STATE_INITIALIZED) {
                            record.release()
                            continue
                        }

                        // Quick probe: read a few buffers and verify non-silence capability
                        val label = "src=$source rate=$rate enc=$encoding"
                        val probe = probeMic(record, encoding, rate, label)
                        if (probe) {
                            return MicConfig(record, encoding, rate, 2048, label)
                        }
                        record.release()
                    } catch (e: Exception) {
                        Log.w(TAG, "init fail $source/$rate/$encoding: ${e.message}")
                    }
                }
            }
        }
        return null
    }

    private fun probeMic(record: AudioRecord, encoding: Int, rate: Int, label: String): Boolean {
        return try {
            record.startRecording()
            if (record.recordingState != AudioRecord.RECORDSTATE_RECORDING) {
                record.stop()
                return false
            }
            val shorts = ShortArray(512)
            val floats = FloatArray(512)
            var gotData = false
            repeat(8) {
                val n = if (encoding == AudioFormat.ENCODING_PCM_FLOAT) {
                    record.read(floats, 0, floats.size, AudioRecord.READ_BLOCKING)
                } else {
                    record.read(shorts, 0, shorts.size, AudioRecord.READ_BLOCKING)
                }
                if (n > 0) gotData = true
            }
            record.stop()
            if (gotData) Log.i(TAG, "Probe OK: $label")
            gotData
        } catch (e: Exception) {
            Log.w(TAG, "Probe fail $label: ${e.message}")
            try {
                record.stop()
            } catch (_: Exception) {
            }
            false
        }
    }

    fun stop() {
        job?.cancel()
        job = null
        mic?.record?.run {
            try {
                stop()
            } catch (_: Exception) {
            }
            release()
        }
        mic = null
        snapshot.set(AudioSnapshot(null, 0f, 0f, false, 0f, false, false, null, null))
    }
}