package com.arybishal.samachar.voice

import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import com.arybishal.samachar.data.VoicePack
import com.k2fsa.sherpa.onnx.OfflineTts
import com.k2fsa.sherpa.onnx.OfflineTtsConfig
import com.k2fsa.sherpa.onnx.OfflineTtsModelConfig
import com.k2fsa.sherpa.onnx.OfflineTtsVitsModelConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * v1.6.1: local Nepali voice playback (Piper via sherpa-onnx 1.12.23,
 * same native stack as TechKura's working voice; v1.6.0's 1.13.8
 * static-link AAR failed to start on the user's phone).
 * Sentence-by-sentence synthesis on a background thread, streamed to an
 * AudioTrack. The native library is touched ONLY here, inside try/catch
 * (Throwable) — an unsupported ABI or load failure can never crash launch;
 * the UI falls back to the phone's system TTS with a clear message.
 * Playback runs under a foreground service so it continues with the
 * screen off, with pause/stop in the notification.
 */
object NepaliVoicePlayer {
    var activeId by mutableStateOf<String?>(null)
    var title by mutableStateOf("")
    var playing by mutableStateOf(false)
    var paused by mutableStateOf(false)
    var preparing by mutableStateOf(false)
    var sentenceIndex by mutableIntStateOf(0)
    var sentenceCount by mutableIntStateOf(0)
    var speed by mutableFloatStateOf(1.0f)
    var errorLabel by mutableStateOf<String?>(null)
    /** Short diagnostic shown in UI so a screenshot identifies the stage:
     *  E1 native load, E2 engine create, E3 generate, E4 audio, E5 pack. */
    var errorDetail by mutableStateOf<String?>(null)

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var job: Job? = null
    @Volatile private var stopRequested = false
    @Volatile private var pauseRequested = false
    private var track: AudioTrack? = null
    private var tts: OfflineTts? = null
    private var appContext: Context? = null
    private var session = 0

    val isActive: Boolean get() = activeId != null

    fun play(context: Context, id: String, title: String, sentences: List<String>) {
        if (sentences.isEmpty()) return
        stop()
        val app = context.applicationContext
        appContext = app
        activeId = id; this.title = title
        sentenceCount = sentences.size; sentenceIndex = 0
        playing = true; paused = false; preparing = true; errorLabel = null
        errorDetail = null
        stopRequested = false; pauseRequested = false
        try {
            ContextCompat.startForegroundService(
                app, Intent(app, VoiceService::class.java).setAction(VoiceService.ACTION_START))
        } catch (_: Exception) { /* playback still works in-app */ }
        val mySession = ++session
        job = scope.launch {
            val ok = withContext(Dispatchers.Default) { runPlayback(app, sentences) }
            if (mySession == session) {
                if (!ok && !stopRequested) {
                    errorLabel = "नेपाली आवाज चल्न सकेन — फोनको आवाज प्रयोग गर्नुहोस्" +
                        (errorDetail?.let { "\nकारण: $it" } ?: "")
                }
                finish()
            }
        }
    }

    fun togglePause() {
        if (!isActive) return
        if (paused) {
            pauseRequested = false; paused = false; playing = true
            try { track?.play() } catch (_: Exception) { }
        } else {
            pauseRequested = true; paused = true; playing = false
            try { track?.pause() } catch (_: Exception) { }
        }
        refreshNotification()
    }

    fun stop() {
        if (!isActive && job == null) return
        stopRequested = true; pauseRequested = false
        try { track?.pause(); track?.flush(); track?.stop() } catch (_: Exception) { }
        job?.cancel(); job = null
        finish()
    }

    private fun finish() {
        playing = false; paused = false; preparing = false
        activeId = null; sentenceIndex = 0; sentenceCount = 0
        try { track?.release() } catch (_: Exception) { }
        track = null
        appContext?.let {
            try { it.stopService(Intent(it, VoiceService::class.java)) }
            catch (_: Exception) { }
        }
    }

    private fun refreshNotification() {
        val app = appContext ?: return
        try {
            ContextCompat.startForegroundService(
                app, Intent(app, VoiceService::class.java).setAction(VoiceService.ACTION_REFRESH))
        } catch (_: Exception) { }
    }

    /** Lazily load the model once; guarded so native failure = fallback, not crash. */
    private fun ensureTts(context: Context): OfflineTts? {
        tts?.let { return it }
        val missing = VoicePack.missingFiles(context)
        if (missing.isNotEmpty()) {
            errorDetail = "E5 आवाज pack अधुरो (${missing.first()}) — Settings बाट मर्मत गर्नुहोस्"
            return null
        }
        // Stage E1: native library load, separated so the screenshot
        // diagnostic can tell load failure from engine-create failure.
        try {
            System.loadLibrary("sherpa-onnx-jni")
        } catch (e: Throwable) {
            errorDetail = "E1 native load: ${e.javaClass.simpleName}"
            return null
        }
        return try {
            val config = OfflineTtsConfig(
                model = OfflineTtsModelConfig(
                    vits = OfflineTtsVitsModelConfig(
                        model = VoicePack.modelFile(context).absolutePath,
                        tokens = VoicePack.tokensFile(context).absolutePath,
                        dataDir = VoicePack.espeakDir(context).absolutePath,
                    ),
                    numThreads = 2,
                    debug = false,
                    provider = "cpu",
                ),
                maxNumSentences = 1,
            )
            OfflineTts(assetManager = null, config = config).also { tts = it }
        } catch (e: Throwable) {
            errorDetail = "E2 engine: ${e.javaClass.simpleName}" +
                (e.message?.take(60)?.let { " $it" } ?: "")
            null
        }
    }

    private suspend fun runPlayback(context: Context, sentences: List<String>): Boolean {
        val engine = ensureTts(context) ?: return false
        val sampleRate = try { engine.sampleRate() } catch (_: Throwable) { 22050 }
        val minBuf = AudioTrack.getMinBufferSize(
            sampleRate, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_FLOAT)
        val audioTrack = try {
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build())
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .setEncoding(AudioFormat.ENCODING_PCM_FLOAT)
                        .build())
                // generous buffer like TechKura's working player
                .setBufferSizeInBytes(maxOf(minBuf, 8192 * 4))
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()
        } catch (e: Throwable) {
            errorDetail = "E4 audio: ${e.javaClass.simpleName}"; return false
        }
        if (audioTrack.state != AudioTrack.STATE_INITIALIZED) {
            errorDetail = "E4 audio state ${audioTrack.state}"
            try { audioTrack.release() } catch (_: Exception) { }
            return false
        }
        track = audioTrack
        try {
            audioTrack.play()
            for ((i, sentence) in sentences.withIndex()) {
                if (stopRequested) return true
                withContext(Dispatchers.Main) {
                    sentenceIndex = i + 1
                    preparing = i == 0
                }
                refreshNotification()
                val audio = try {
                    engine.generate(sentence, sid = 0, speed = speed)
                } catch (e: Throwable) {
                    errorDetail = "E3 generate: ${e.javaClass.simpleName}"
                    return false
                }
                withContext(Dispatchers.Main) { preparing = false }
                val samples = audio.samples
                if (samples.isEmpty()) continue
                var offset = 0
                while (offset < samples.size) {
                    if (stopRequested) return true
                    while (pauseRequested && !stopRequested) delay(120)
                    if (stopRequested) return true
                    val chunk = minOf(8192, samples.size - offset)
                    val written = audioTrack.write(
                        samples, offset, chunk, AudioTrack.WRITE_BLOCKING)
                    if (written < 0) {
                        errorDetail = "E4 audio write $written"; return false
                    }
                    offset += written
                }
                // short natural pause between sentences
                val silence = FloatArray(sampleRate / 5)
                var sOff = 0
                while (sOff < silence.size && !stopRequested) {
                    while (pauseRequested && !stopRequested) delay(120)
                    val w = audioTrack.write(
                        silence, sOff, silence.size - sOff, AudioTrack.WRITE_BLOCKING)
                    if (w < 0) break
                    sOff += w
                }
            }
            // let the last sentence finish playing out of the buffer
            while (!stopRequested && audioTrack.playbackHeadPosition > 0 &&
                audioTrack.playState == AudioTrack.PLAYSTATE_PLAYING) {
                // head position stops advancing when the buffer drains
                val before = audioTrack.playbackHeadPosition
                delay(250)
                if (audioTrack.playbackHeadPosition == before) break
            }
            return true
        } catch (_: Throwable) {
            return false
        } finally {
            try { audioTrack.stop() } catch (_: Exception) { }
        }
    }

    /** Release the model (voice pack deleted from Settings). */
    fun releaseEngine() {
        stop()
        try { tts?.free() } catch (_: Throwable) { }
        tts = null
    }
}
