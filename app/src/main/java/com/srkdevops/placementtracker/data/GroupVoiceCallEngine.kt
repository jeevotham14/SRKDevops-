package com.srkdevops.placementtracker.data

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaRecorder
import android.media.audiofx.AcousticEchoCanceler
import android.media.audiofx.NoiseSuppressor
import android.util.Base64
import org.json.JSONObject
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Full-duplex 16kHz PCM Mono group voice call engine over the authenticated WebSocket.
 */
class GroupVoiceCallEngine(
    context: Context,
    private val sendWsMessage: (JSONObject) -> Boolean
) {
    private val appContext = context.applicationContext
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    private val running = AtomicBoolean(false)
    private val muted = AtomicBoolean(false)
    private val speakerOn = AtomicBoolean(true)

    private var audioRecord: AudioRecord? = null
    private var echoCanceler: AcousticEchoCanceler? = null
    private var noiseSuppressor: NoiseSuppressor? = null
    private var captureThread: Thread? = null

    private val playbackExecutor = Executors.newSingleThreadExecutor()
    private val remoteTracks = ConcurrentHashMap<String, AudioTrack>()

    private var previousAudioMode: Int = AudioManager.MODE_NORMAL
    private var previousSpeakerState: Boolean = false

    @SuppressLint("MissingPermission")
    fun start(initialMuted: Boolean = false, initialSpeaker: Boolean = true): Boolean {
        if (running.get()) return true

        val minBuf = AudioRecord.getMinBufferSize(
            SAMPLE_RATE,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(FRAME_BYTES * 8)

        val recorder = AudioRecord(
            MediaRecorder.AudioSource.VOICE_COMMUNICATION,
            SAMPLE_RATE,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
            minBuf
        )
        if (recorder.state != AudioRecord.STATE_INITIALIZED) {
            recorder.release()
            return false
        }

        runCatching {
            if (AcousticEchoCanceler.isAvailable()) {
                echoCanceler = AcousticEchoCanceler.create(recorder.audioSessionId)?.apply {
                    enabled = true
                }
            }
            if (NoiseSuppressor.isAvailable()) {
                noiseSuppressor = NoiseSuppressor.create(recorder.audioSessionId)?.apply {
                    enabled = true
                }
            }
        }

        previousAudioMode = audioManager.mode
        previousSpeakerState = audioManager.isSpeakerphoneOn
        runCatching {
            audioManager.mode = AudioManager.MODE_IN_COMMUNICATION
            audioManager.isSpeakerphoneOn = initialSpeaker
        }

        muted.set(initialMuted)
        speakerOn.set(initialSpeaker)
        audioRecord = recorder
        running.set(true)

        recorder.startRecording()

        captureThread = Thread({
            val buffer = ByteArray(FRAME_BYTES)
            while (running.get()) {
                val read = recorder.read(buffer, 0, buffer.size)
                if (read > 0 && !muted.get()) {
                    val encoded = Base64.encodeToString(buffer, 0, read, Base64.NO_WRAP)
                    val packet = JSONObject()
                        .put("type", "VOICE_AUDIO")
                        .put("data", encoded)
                    sendWsMessage(packet)
                }
            }
        }, "GroupVoiceCapture").apply {
            priority = Thread.MAX_PRIORITY
            start()
        }

        return true
    }

    fun setMuted(isMuted: Boolean) {
        muted.set(isMuted)
    }

    fun setSpeakerphone(enabled: Boolean) {
        speakerOn.set(enabled)
        runCatching {
            audioManager.isSpeakerphoneOn = enabled
        }
    }

    fun onRemoteAudio(senderKey: String, base64Pcm: String) {
        if (!running.get() || base64Pcm.isBlank()) return
        playbackExecutor.execute {
            if (!running.get()) return@execute
            val pcm = runCatching { Base64.decode(base64Pcm, Base64.DEFAULT) }.getOrNull() ?: return@execute
            if (pcm.isEmpty()) return@execute

            val track = remoteTracks.getOrPut(senderKey) { createAudioTrack() }
            if (track.state == AudioTrack.STATE_INITIALIZED) {
                if (track.playState != AudioTrack.PLAYSTATE_PLAYING) {
                    runCatching { track.play() }
                }
                runCatching { track.write(pcm, 0, pcm.size) }
            }
        }
    }

    fun stop() {
        if (!running.getAndSet(false)) return

        runCatching { captureThread?.join(300) }
        captureThread = null

        runCatching { audioRecord?.stop() }
        runCatching { echoCanceler?.release() }
        runCatching { noiseSuppressor?.release() }
        runCatching { audioRecord?.release() }
        echoCanceler = null
        noiseSuppressor = null
        audioRecord = null

        playbackExecutor.execute {
            remoteTracks.values.forEach { track ->
                runCatching {
                    track.stop()
                    track.release()
                }
            }
            remoteTracks.clear()
        }

        runCatching {
            audioManager.isSpeakerphoneOn = previousSpeakerState
            audioManager.mode = previousAudioMode
        }
    }

    private fun createAudioTrack(): AudioTrack {
        val minBuf = AudioTrack.getMinBufferSize(
            SAMPLE_RATE,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(FRAME_BYTES * 8)

        val attributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_VOICE_COMMUNICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
            .build()

        val format = AudioFormat.Builder()
            .setSampleRate(SAMPLE_RATE)
            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
            .build()

        return AudioTrack(
            attributes,
            format,
            minBuf,
            AudioTrack.MODE_STREAM,
            AudioManager.AUDIO_SESSION_ID_GENERATE
        )
    }

    companion object {
        private const val SAMPLE_RATE = 16000
        private const val FRAME_BYTES = 640 // 20 ms @ 16kHz 16-bit mono
    }
}
