// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.latin.voice

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import androidx.core.content.ContextCompat
import helium314.keyboard.latin.LatinIME
import helium314.keyboard.latin.R
import helium314.keyboard.latin.settings.Settings
import helium314.keyboard.latin.utils.Log
import org.json.JSONArray
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.atomic.AtomicBoolean
import java.util.zip.GZIPInputStream

object SoftKeyVoiceEngine {
    private const val TAG = "SoftKeyVoiceEngine"
    private const val SAMPLE_RATE = 16000
    private const val CHUNK_SAMPLES = 3200 // 200 ms at 16 kHz
    private const val IDLE_UNLOAD_MS = 30_000L
    private const val ASR_ASSET = "tinyasr/en-es-it-pt.tzf"
    private const val VAD_ASSET = "tinyasr/silero_vad.onnx"

    private val mainHandler = Handler(Looper.getMainLooper())
    private val recording = AtomicBoolean(false)
    private val modelLock = Any()

    @Volatile private var nativeLibLoaded = false
    @Volatile private var modelsPtr: Long = 0L
    @Volatile private var workerThread: Thread? = null
    @Volatile private var stateListener: ((Boolean) -> Unit)? = null
    @Volatile private var partialListener: ((String?) -> Unit)? = null
    @Volatile private var overrideLang: String? = null
    @Volatile private var lastLatinIME: LatinIME? = null

    private val unloadRunnable = Runnable {
        if (!recording.get()) {
            Thread {
                synchronized(modelLock) {
                    if (!recording.get() && modelsPtr != 0L) {
                        nativeFree(modelsPtr)
                        modelsPtr = 0L
                        Log.i(TAG, "TinyASR model unloaded after idle")
                    }
                }
            }.start()
        }
    }

    private external fun nativeLoad(asrPath: String, vadPath: String, threads: Int): Long
    private external fun nativeFree(modelsPtr: Long)
    private external fun nativeSessionNew(modelsPtr: Long, lang: String): Long
    private external fun nativeSessionPush(sessionPtr: Long, pcm: FloatArray, length: Int): String?
    private external fun nativeSessionFinish(sessionPtr: Long): String?
    private external fun nativeSessionFree(sessionPtr: Long)

    fun isRecording(): Boolean = recording.get()

    fun setStateListener(listener: ((Boolean) -> Unit)?) {
        stateListener = listener
    }

    fun setPartialListener(listener: ((String?) -> Unit)?) {
        partialListener = listener
    }

    private fun notifyState(active: Boolean) {
        mainHandler.post { stateListener?.invoke(active) }
    }

    private fun notifyPartial(text: String?) {
        mainHandler.post { partialListener?.invoke(text) }
    }

    private fun ensureNativeLib(): Boolean {
        if (nativeLibLoaded) return true
        return runCatching {
            System.loadLibrary("softkey_tinyasr")
            nativeLibLoaded = true
            true
        }.onFailure {
            Log.e(TAG, "Failed to load libsoftkey_tinyasr.so", it)
        }.getOrDefault(false)
    }

    private fun extractAssetIfNeeded(context: Context, assetPath: String, destFile: File): Boolean {
        if (destFile.exists() && destFile.length() > 0L) return true
        destFile.parentFile?.mkdirs()
        val tmp = File(destFile.parentFile, destFile.name + ".tmp")
        return runCatching {
            context.assets.open(assetPath).use { raw ->
                FileOutputStream(tmp).use { out ->
                    raw.copyTo(out, bufferSize = 64 * 1024)
                }
            }
            if (destFile.exists()) destFile.delete()
            tmp.renameTo(destFile)
        }.onFailure {
            tmp.delete()
            Log.e(TAG, "Failed to extract $assetPath", it)
        }.getOrDefault(false)
    }

    private fun ensureModelsLoaded(context: Context): Long {
        synchronized(modelLock) {
            if (modelsPtr != 0L) return modelsPtr
            if (!ensureNativeLib()) return 0L
            val dir = File(context.filesDir, "tinyasr")
            val asrFile = File(dir, "en-es-it-pt.tzf")
            val vadFile = File(dir, "silero_vad.onnx")
            val firstExtract = !asrFile.exists() || !vadFile.exists()
            if (firstExtract) {
                mainHandler.post {
                    Toast.makeText(context, context.getString(R.string.voice_preparing_offline), Toast.LENGTH_SHORT).show()
                }
            }
            if (!extractAssetIfNeeded(context, ASR_ASSET, asrFile)) return 0L
            if (!extractAssetIfNeeded(context, VAD_ASSET, vadFile)) return 0L
            val ptr = nativeLoad(asrFile.absolutePath, vadFile.absolutePath, 2)
            modelsPtr = ptr
            return ptr
        }
    }

    @JvmStatic
    fun toggle(latinIME: LatinIME) {
        if (recording.get()) {
            stop()
            return
        }
        if (ContextCompat.checkSelfPermission(latinIME, Manifest.permission.RECORD_AUDIO)
            != PackageManager.PERMISSION_GRANTED
        ) {
            val intent = Intent(latinIME, VoicePermissionActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            latinIME.startActivity(intent)
            return
        }
        start(latinIME)
    }

    @JvmStatic
    fun stop() {
        if (recording.compareAndSet(true, false)) {
            notifyState(false)
        }
    }

    @JvmStatic
    fun toggleLanguage() {
        val ime = lastLatinIME ?: return
        val current = overrideLang ?: if (Settings.getValues().mLocale.language == "en") "en" else "es"
        overrideLang = if (current == "es") "en" else "es"
        if (recording.get()) {
            recording.set(false)
            mainHandler.postDelayed({ start(ime) }, 180L)
        }
    }

    @SuppressLint("MissingPermission")
    private fun start(latinIME: LatinIME) {
        lastLatinIME = latinIME
        mainHandler.removeCallbacks(unloadRunnable)
        val localeLang = Settings.getValues().mLocale.language
        val lang = overrideLang ?: if (localeLang == "en") "en" else "es"

        if (!recording.compareAndSet(false, true)) return
        notifyState(true)

        workerThread = Thread({
            var recorder: AudioRecord? = null
            var sessionPtr = 0L
            try {
                val ptr = ensureModelsLoaded(latinIME.applicationContext)
                if (ptr == 0L || !recording.get()) {
                    if (ptr == 0L) {
                        mainHandler.post {
                            Toast.makeText(latinIME, latinIME.getString(R.string.voice_error_loading), Toast.LENGTH_SHORT).show()
                        }
                    }
                    return@Thread
                }

                sessionPtr = nativeSessionNew(ptr, lang)
                if (sessionPtr == 0L) {
                    mainHandler.post {
                        Toast.makeText(latinIME, latinIME.getString(R.string.voice_error_loading), Toast.LENGTH_SHORT).show()
                    }
                    return@Thread
                }

                val minBuf = AudioRecord.getMinBufferSize(
                    SAMPLE_RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT
                ).coerceAtLeast(CHUNK_SAMPLES * 4)

                recorder = AudioRecord(
                    MediaRecorder.AudioSource.VOICE_RECOGNITION,
                    SAMPLE_RATE,
                    AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                    minBuf
                )
                if (recorder.state != AudioRecord.STATE_INITIALIZED) {
                    Log.e(TAG, "AudioRecord failed to initialize")
                    return@Thread
                }

                val listeningLabel = latinIME.getString(R.string.voice_listening, lang.uppercase())
                notifyPartial(listeningLabel)

                recorder.startRecording()
                val shortBuf = ShortArray(CHUNK_SAMPLES)
                val floatBuf = FloatArray(CHUNK_SAMPLES)

                while (recording.get()) {
                    val read = recorder.read(shortBuf, 0, CHUNK_SAMPLES)
                    if (read > 0) {
                        for (i in 0 until read) {
                            floatBuf[i] = shortBuf[i] / 32768.0f
                        }
                        val eventsJson = nativeSessionPush(sessionPtr, floatBuf, read)
                        handleEvents(latinIME, eventsJson, listeningLabel)
                    }
                }

                runCatching { recorder.stop() }
                val finalJson = nativeSessionFinish(sessionPtr)
                handleEvents(latinIME, finalJson, null)
            } catch (t: Throwable) {
                Log.e(TAG, "Voice dictation error", t)
            } finally {
                recording.set(false)
                notifyState(false)
                notifyPartial(null)
                if (sessionPtr != 0L) nativeSessionFree(sessionPtr)
                runCatching { recorder?.release() }
                mainHandler.postDelayed(unloadRunnable, IDLE_UNLOAD_MS)
            }
        }, "SoftKeyVoiceThread").apply { start() }
    }

    private fun joinWords(words: JSONArray?): String {
        if (words == null) return ""
        val sb = StringBuilder()
        for (j in 0 until words.length()) {
            val w = words.optJSONObject(j) ?: continue
            val text = w.optString("text", "")
            if (text.isNotEmpty()) {
                if (sb.isNotEmpty() && !w.optBoolean("join", false)) {
                    sb.append(' ')
                }
                sb.append(text)
            }
        }
        return sb.toString().trim()
    }

    private fun handleEvents(latinIME: LatinIME, eventsJson: String?, listeningLabel: String?) {
        if (eventsJson.isNullOrBlank()) return
        runCatching {
            val arr = JSONArray(eventsJson)
            val commitSb = StringBuilder()
            var latestPartial: String? = null
            for (i in 0 until arr.length()) {
                val ev = arr.optJSONObject(i) ?: continue
                when (ev.optString("type")) {
                    "commit" -> {
                        val piece = joinWords(ev.optJSONArray("words"))
                        if (piece.isNotEmpty()) {
                            if (commitSb.isNotEmpty()) commitSb.append(' ')
                            commitSb.append(piece)
                        }
                    }
                    "partial" -> {
                        val openStr = joinWords(ev.optJSONArray("open"))
                        val tailStr = joinWords(ev.optJSONArray("tail"))
                        val combined = listOf(openStr, tailStr).filter { it.isNotEmpty() }.joinToString(" ")
                        if (combined.isNotEmpty()) latestPartial = combined
                    }
                }
            }
            val committed = commitSb.toString().trim()
            if (committed.isNotEmpty()) {
                mainHandler.post {
                    latinIME.onTextInput("$committed ")
                }
                if (listeningLabel != null && recording.get()) {
                    notifyPartial(listeningLabel)
                }
            } else if (latestPartial != null && recording.get()) {
                notifyPartial(latestPartial)
            }
        }.onFailure {
            Log.e(TAG, "Failed to parse TinyASR events: $eventsJson", it)
        }
    }
}
