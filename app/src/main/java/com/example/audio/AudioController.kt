package com.example.audio

import android.content.Context
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.media.PlaybackParams
import android.os.Build
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder

private const val TAG = "AudioController"

class AudioController(private val context: Context) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    private var mediaRecorder: MediaRecorder? = null
    private var recordingFile: File? = null
    private var amplitudeJob: Job? = null

    private var mediaPlayer: MediaPlayer? = null
    private var playbackTempFile: File? = null

    private val _isRecording = MutableStateFlow(false)
    val isRecording: StateFlow<Boolean> = _isRecording.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _amplitude = MutableStateFlow(0f)
    val amplitude: StateFlow<Float> = _amplitude.asStateFlow()

    fun startRecording(): Boolean {
        stopPlayback()
        cancelRecording()

        return try {
            val outFile = File(appContext.cacheDir, "german_voice_${System.currentTimeMillis()}.m4a")
            val recorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(appContext)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            recorder.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioSamplingRate(16000)
                setAudioEncodingBitRate(32000)
                setAudioChannels(1)
                setOutputFile(outFile.absolutePath)
                prepare()
                start()
            }
            mediaRecorder = recorder
            recordingFile = outFile
            _isRecording.value = true

            amplitudeJob = scope.launch {
                while (isActive && _isRecording.value) {
                    val amp = try {
                        mediaRecorder?.maxAmplitude ?: 0
                    } catch (_: Exception) {
                        0
                    }
                    _amplitude.value = (amp / 18000f).coerceIn(0f, 1f)
                    delay(80L)
                }
            }
            true
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start recording", e)
            cancelRecording()
            false
        }
    }

    fun stopRecording(): ByteArray? {
        amplitudeJob?.cancel()
        amplitudeJob = null
        _isRecording.value = false
        _amplitude.value = 0f

        val recorder = mediaRecorder ?: return null
        val file = recordingFile
        mediaRecorder = null
        recordingFile = null

        return try {
            recorder.stop()
            recorder.release()
            if (file != null && file.exists() && file.length() > 0L) {
                val bytes = file.readBytes()
                file.delete()
                bytes
            } else {
                file?.delete()
                null
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to stop recording cleanly", e)
            try { recorder.release() } catch (_: Exception) {}
            file?.delete()
            null
        }
    }

    fun cancelRecording() {
        amplitudeJob?.cancel()
        amplitudeJob = null
        _isRecording.value = false
        _amplitude.value = 0f
        try {
            mediaRecorder?.stop()
        } catch (_: Exception) {}
        try {
            mediaRecorder?.release()
        } catch (_: Exception) {}
        mediaRecorder = null
        recordingFile?.delete()
        recordingFile = null
    }

    fun playAudioBytes(
        audioBytes: ByteArray,
        mimeType: String,
        slowSpeed: Boolean = false,
        onError: (String) -> Unit = {}
    ) {
        stopPlayback()
        try {
            val lowerMime = mimeType.lowercase()
            val (fileBytes, ext) = when {
                lowerMime.contains("pcm") || lowerMime.contains("l16") -> {
                    val rate = parseSampleRate(lowerMime) ?: 24000
                    pcm16ToWav(audioBytes, sampleRate = rate, channels = 1) to "wav"
                }
                lowerMime.contains("wav") -> audioBytes to "wav"
                lowerMime.contains("mp3") || lowerMime.contains("mpeg") -> audioBytes to "mp3"
                lowerMime.contains("ogg") -> audioBytes to "ogg"
                else -> audioBytes to "m4a"
            }

            val tempFile = File(appContext.cacheDir, "tts_play_${System.currentTimeMillis()}.$ext")
            tempFile.writeBytes(fileBytes)
            playbackTempFile = tempFile

            val player = MediaPlayer().apply {
                setDataSource(tempFile.absolutePath)
                prepare()
                if (slowSpeed) {
                    try {
                        playbackParams = PlaybackParams().setSpeed(0.76f)
                    } catch (e: Exception) {
                        Log.w(TAG, "PlaybackParams speed adjustment unsupported", e)
                    }
                }
                setOnCompletionListener {
                    _isPlaying.value = false
                    stopPlayback()
                }
                setOnErrorListener { _, what, extra ->
                    Log.e(TAG, "MediaPlayer error what=$what extra=$extra")
                    _isPlaying.value = false
                    stopPlayback()
                    onError("No se pudo reproducir el audio.")
                    true
                }
                start()
            }
            mediaPlayer = player
            _isPlaying.value = true
        } catch (e: Exception) {
            Log.e(TAG, "Failed to play AI audio", e)
            _isPlaying.value = false
            stopPlayback()
            onError("Error al reproducir el audio de IA.")
        }
    }

    fun stopPlayback() {
        _isPlaying.value = false
        try {
            mediaPlayer?.stop()
        } catch (_: Exception) {}
        try {
            mediaPlayer?.release()
        } catch (_: Exception) {}
        mediaPlayer = null
        playbackTempFile?.delete()
        playbackTempFile = null
    }

    fun release() {
        cancelRecording()
        stopPlayback()
    }

    private fun parseSampleRate(mimeType: String): Int? {
        val match = Regex("rate=(\\d+)").find(mimeType) ?: return null
        return match.groupValues[1].toIntOrNull()
    }

    private fun pcm16ToWav(pcmData: ByteArray, sampleRate: Int, channels: Int): ByteArray {
        val bitsPerSample = 16
        val byteRate = sampleRate * channels * bitsPerSample / 8
        val blockAlign = channels * bitsPerSample / 8
        val dataSize = pcmData.size
        val chunkSize = 36 + dataSize

        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray(Charsets.US_ASCII))
            putInt(chunkSize)
            put("WAVE".toByteArray(Charsets.US_ASCII))
            put("fmt ".toByteArray(Charsets.US_ASCII))
            putInt(16) // PCM subchunk size
            putShort(1.toShort()) // PCM format
            putShort(channels.toShort())
            putInt(sampleRate)
            putInt(byteRate)
            putShort(blockAlign.toShort())
            putShort(bitsPerSample.toShort())
            put("data".toByteArray(Charsets.US_ASCII))
            putInt(dataSize)
        }.array()

        return ByteArrayOutputStream(44 + dataSize).apply {
            write(header)
            write(pcmData)
        }.toByteArray()
    }
}
