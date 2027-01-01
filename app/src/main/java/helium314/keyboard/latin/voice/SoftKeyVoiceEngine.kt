// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.latin.voice

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.AssetManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.widget.Toast
import androidx.core.content.ContextCompat
import helium314.keyboard.latin.LatinIME
import helium314.keyboard.latin.R
import helium314.keyboard.latin.settings.Settings
import helium314.keyboard.latin.utils.Log
import helium314.keyboard.latin.utils.SoftKeyTrace
import org.json.JSONArray
import java.io.File
import java.io.FileOutputStream
import java.lang.ref.WeakReference
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import java.util.zip.GZIPInputStream

object SoftKeyVoiceEngine {
    private const val TAG = "SoftKeyVoiceEngine"
    private const val SAMPLE_RATE = 16000
    private const val CHUNK_SAMPLES = 3200 // 200 ms at 16 kHz
    private const val IDLE_UNLOAD_MS = 30_000L
    private const val MAX_BUFFERED_SAMPLES = SAMPLE_RATE * 12
    private const val ASR_ASSET = "tinyasr/en-es-it-pt.tzf"
    private const val VAD_ASSET = "tinyasr/silero_vad.onnx"
    private const val ASR_ASSET_GZ = "tinyasr/en-es-it-pt.tzf.gz"
    private const val VAD_ASSET_GZ = "tinyasr/silero_vad.onnx.gz"
    private const val WORKER_JOIN_MS = 1500L

    private val mainHandler = Handler(Looper.getMainLooper())
    private val recording = AtomicBoolean(false)
    private val modelLock = Any()
    private val session = SoftKeyDictationSession()
    // Real Java thread, not HandlerThread: Robolectric pauses Android loopers and would deadlock tests.
    private val commandExecutor = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "SoftKeyVoiceCmd").apply { isDaemon = true }
    }
    private val workerGeneration = AtomicInteger(0)

    private fun postCommand(block: () -> Unit) {
        commandExecutor.execute {
            runCatching(block).onFailure { Log.e(TAG, "Voice command failed", it) }
        }
    }

    @Volatile private var nativeLibLoaded = false
    @Volatile private var modelsPtr: Long = 0L
    @Volatile private var workerThread: Thread? = null
    @Volatile private var captureThread: Thread? = null
    @Volatile private var imeRef: WeakReference<LatinIME>? = null
    @Volatile private var appContext: Context? = null
    @Volatile private var stateListener: ((Boolean) -> Unit)? = null
    @Volatile private var partialListener: ((String?) -> Unit)? = null
    @Volatile private var overrideLang: String? = null
    @Volatile private var keyboardVisible = false
    @Volatile private var pendingRestartLang: String? = null

    private val unloadRunnable = Runnable {
        if (!recording.get() && !keyboardVisible) {
            postCommand { unloadModels("idle") }
        }
    }

    private external fun nativeLoad(asrPath: String, vadPath: String, threads: Int): Long
    private external fun nativeLoadFromAssets(
        assetManager: AssetManager,
        asrAsset: String,
        vadAsset: String,
        threads: Int
    ): Long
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

    fun clearUiListeners() {
        stateListener = null
        partialListener = null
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

    @JvmStatic
    fun onKeyboardShown(latinIME: LatinIME) {
        imeRef = WeakReference(latinIME)
        appContext = latinIME.applicationContext
        keyboardVisible = true
        mainHandler.removeCallbacks(unloadRunnable)
        postCommand { preloadModels(latinIME.applicationContext) }
    }

    @JvmStatic
    fun onInputFieldChanged(latinIME: LatinIME) {
        imeRef = WeakReference(latinIME)
        appContext = latinIME.applicationContext
        val editorInfo = latinIME.currentInputEditorInfo
        if (!SoftKeyDictationPolicy.isDictationAllowed(editorInfo)) {
            postCommand { stopAndDrop("sensitive-field") }
            return
        }
        if (recording.get()) {
            val current = SoftKeyDictationPolicy.fieldToken(editorInfo)
            if (!session.canCommit(session.generation, current)) {
                postCommand { stopAndDrop("field-changed") }
            }
        }
    }

    @JvmStatic
    fun onKeyboardHidden() {
        keyboardVisible = false
        postCommand { stopAndDrop("keyboard-hidden") }
        mainHandler.removeCallbacks(unloadRunnable)
        mainHandler.postDelayed(unloadRunnable, IDLE_UNLOAD_MS)
    }

    @JvmStatic
    fun onTrimMemory(level: Int) {
        if (level >= 10) { // TRIM_MEMORY_RUNNING_LOW
            if (!recording.get()) {
                postCommand { unloadModels("trim-$level") }
            }
        }
    }

    @JvmStatic
    fun onDestroy() {
        keyboardVisible = false
        postCommand {
            stopAndDrop("destroy")
            unloadModels("destroy")
        }
        clearUiListeners()
        imeRef = null
    }

    @JvmStatic
    fun toggle(latinIME: LatinIME) {
        imeRef = WeakReference(latinIME)
        appContext = latinIME.applicationContext
        if (recording.get()) {
            stop()
            return
        }
        if (!SoftKeyDictationPolicy.isDictationAllowed(latinIME.currentInputEditorInfo)) {
            Log.i(TAG, "Dictation blocked in a password or sensitive field")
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
        postCommand { start(latinIME) }
    }

    @JvmStatic
    fun stop() {
        postCommand { stopAndDrop("user-stop", dropPending = false) }
    }

    @JvmStatic
    fun toggleLanguage() {
        val ime = imeRef?.get() ?: return
        val current = overrideLang ?: if (Settings.getValues().mLocale.language == "en") "en" else "es"
        overrideLang = if (current == "es") "en" else "es"
        if (recording.get()) {
            pendingRestartLang = overrideLang
            postCommand { stopAndDrop("language-switch", dropPending = false) }
        }
    }

    private fun stopAndDrop(reason: String, dropPending: Boolean = true) {
        if (reason != "language-switch") {
            pendingRestartLang = null
        }
        if (dropPending) {
            session.invalidate()
        }
        if (recording.compareAndSet(true, false)) {
            notifyState(false)
            Log.i(TAG, "Stopping dictation ($reason)")
        }
        joinWorker()
        val restartLang = pendingRestartLang
        pendingRestartLang = null
        if (restartLang != null && keyboardVisible) {
            val ime = imeRef?.get()
            if (ime != null && SoftKeyDictationPolicy.isDictationAllowed(ime.currentInputEditorInfo)) {
                start(ime)
            }
        }
    }

    private fun joinWorker() {
        val worker = workerThread
        val capture = captureThread
        if (worker != null && worker.isAlive && worker != Thread.currentThread()) {
            runCatching { worker.join(WORKER_JOIN_MS) }
        }
        if (capture != null && capture.isAlive && capture != Thread.currentThread()) {
            runCatching { capture.join(WORKER_JOIN_MS) }
        }
    }

    @SuppressLint("MissingPermission")
    private fun start(latinIME: LatinIME) {
        if (!SoftKeyDictationPolicy.isDictationAllowed(latinIME.currentInputEditorInfo)) return
        imeRef = WeakReference(latinIME)
        appContext = latinIME.applicationContext
        mainHandler.removeCallbacks(unloadRunnable)
        joinWorker()

        val localeLang = Settings.getValues().mLocale.language
        val lang = overrideLang ?: if (localeLang == "en") "en" else "es"
        val token = SoftKeyDictationPolicy.fieldToken(latinIME.currentInputEditorInfo)
        val sessionGen = session.begin(token)
        val workerGen = workerGeneration.incrementAndGet()

        if (!recording.compareAndSet(false, true)) return
        SoftKeyTrace.onDictationTap()
        SoftKeyTrace.logMemory("dictation-start")
        notifyState(true)

        val appCtx = latinIME.applicationContext
        val pcmBuffer = SoftKeyPcmBuffer(MAX_BUFFERED_SAMPLES)
        val captureReady = CountDownLatch(1)
        val captureFailed = AtomicBoolean(false)

        captureThread = Thread({
            var recorder: AudioRecord? = null
            try {
                recorder = createRecorder()
                if (recorder == null) {
                    captureFailed.set(true)
                    recording.set(false)
                    return@Thread
                }
                recorder.startRecording()
                SoftKeyTrace.onDictationRecordingStarted()
                captureReady.countDown()
                val shortBuf = ShortArray(CHUNK_SAMPLES)
                while (recording.get() && workerGeneration.get() == workerGen) {
                    val read = recorder.read(shortBuf, 0, CHUNK_SAMPLES)
                    if (SoftKeyDictationPolicy.isFatalAudioRead(read)) {
                        Log.e(TAG, "AudioRecord.read failed with code $read")
                        recording.set(false)
                        break
                    }
                    if (read > 0) {
                        val floats = FloatArray(read)
                        for (i in 0 until read) {
                            floats[i] = shortBuf[i] / 32768.0f
                        }
                        pcmBuffer.offer(floats)
                    }
                }
                runCatching { recorder.stop() }
            } catch (t: Throwable) {
                Log.e(TAG, "Audio capture error", t)
                captureFailed.set(true)
                recording.set(false)
            } finally {
                captureReady.countDown()
                runCatching { recorder?.release() }
            }
        }, "SoftKeyVoiceCapture").apply { start() }

        workerThread = Thread({
            var sessionPtr = 0L
            try {
                if (!captureReady.await(2, TimeUnit.SECONDS) || captureFailed.get()) {
                    mainHandler.post {
                        Toast.makeText(appCtx, appCtx.getString(R.string.voice_error_loading), Toast.LENGTH_SHORT).show()
                    }
                    return@Thread
                }
                val ptr = ensureModelsLoaded(appCtx)
                if (ptr == 0L || !recording.get() || workerGeneration.get() != workerGen) {
                    if (ptr == 0L) {
                        mainHandler.post {
                            Toast.makeText(appCtx, appCtx.getString(R.string.voice_error_loading), Toast.LENGTH_SHORT).show()
                        }
                    }
                    return@Thread
                }

                sessionPtr = nativeSessionNew(ptr, lang)
                if (sessionPtr == 0L) {
                    mainHandler.post {
                        Toast.makeText(appCtx, appCtx.getString(R.string.voice_error_loading), Toast.LENGTH_SHORT).show()
                    }
                    return@Thread
                }

                val listeningLabel = appCtx.getString(R.string.voice_listening, lang.uppercase())
                notifyPartial(listeningLabel)

                fun pushChunk(chunk: FloatArray) {
                    val eventsJson = nativeSessionPush(sessionPtr, chunk, chunk.size)
                    handleEvents(sessionGen, eventsJson, listeningLabel)
                }

                pcmBuffer.drain().forEach(::pushChunk)
                while (recording.get() && workerGeneration.get() == workerGen) {
                    val pending = pcmBuffer.drain()
                    if (pending.isEmpty()) {
                        SystemClock.sleep(20)
                        continue
                    }
                    pending.forEach(::pushChunk)
                }

                pcmBuffer.drain().forEach(::pushChunk)
                val finalJson = nativeSessionFinish(sessionPtr)
                handleEvents(sessionGen, finalJson, null)
            } catch (t: Throwable) {
                Log.e(TAG, "Voice dictation error", t)
            } finally {
                recording.set(false)
                notifyState(false)
                notifyPartial(null)
                if (sessionPtr != 0L) nativeSessionFree(sessionPtr)
                SoftKeyTrace.onDictationSessionEnded()
                SoftKeyTrace.logMemory("dictation-end")
                if (!keyboardVisible) {
                    mainHandler.postDelayed(unloadRunnable, IDLE_UNLOAD_MS)
                }
            }
        }, "SoftKeyVoiceThread").apply { start() }
    }

    @SuppressLint("MissingPermission")
    private fun createRecorder(): AudioRecord? {
        val minBuf = AudioRecord.getMinBufferSize(
            SAMPLE_RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(CHUNK_SAMPLES * 4)
        val recorder = AudioRecord(
            MediaRecorder.AudioSource.VOICE_RECOGNITION,
            SAMPLE_RATE,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
            minBuf
        )
        if (recorder.state != AudioRecord.STATE_INITIALIZED) {
            Log.e(TAG, "AudioRecord failed to initialize")
            recorder.release()
            return null
        }
        return recorder
    }

    private fun preloadModels(context: Context) {
        SoftKeyTrace.logMemory("preload-before")
        ensureModelsLoaded(context)
        SoftKeyTrace.logMemory("preload-after")
    }

    private fun unloadModels(reason: String) {
        synchronized(modelLock) {
            if (!recording.get() && modelsPtr != 0L) {
                nativeFree(modelsPtr)
                modelsPtr = 0L
                Log.i(TAG, "TinyASR model unloaded ($reason)")
                SoftKeyTrace.logMemory("model-unloaded")
            }
        }
    }

    private fun ensureModelsLoaded(context: Context): Long {
        synchronized(modelLock) {
            if (modelsPtr != 0L) return modelsPtr
            if (!ensureNativeLib()) return 0L
            SoftKeyTrace.begin(SoftKeyTrace.SECTION_DICTATION_MODEL_LOAD)
            val started = SystemClock.elapsedRealtimeNanos()
            try {
                val fromAssets = runCatching {
                    nativeLoadFromAssets(context.assets, ASR_ASSET, VAD_ASSET, 2)
                }.getOrDefault(0L)
                if (fromAssets != 0L) {
                    modelsPtr = fromAssets
                    deleteLegacyCopies(context)
                    return fromAssets
                }
                val extracted = extractAndLoad(context)
                modelsPtr = extracted
                return extracted
            } finally {
                SoftKeyTrace.end()
                val elapsedMs = (SystemClock.elapsedRealtimeNanos() - started) / 1_000_000.0
                SoftKeyTrace.logDuration(SoftKeyTrace.SECTION_DICTATION_MODEL_LOAD, elapsedMs)
            }
        }
    }

    private fun extractAndLoad(context: Context): Long {
        val dir = File(context.filesDir, "tinyasr")
        val asrFile = File(dir, SoftKeyModelStore.ASR_FILE_NAME)
        val vadFile = File(dir, SoftKeyModelStore.VAD_FILE_NAME)
        val expectedAsr = assetLength(context, ASR_ASSET)
        val expectedVad = assetLength(context, VAD_ASSET)
        val snapshot = SoftKeyModelStore.readSnapshot(dir)
        if (SoftKeyModelStore.needsRefresh(snapshot, expectedAsr, expectedVad)) {
            SoftKeyModelStore.deleteCopy(dir)
            val firstExtract = true
            if (firstExtract) {
                mainHandler.post {
                    Toast.makeText(context, context.getString(R.string.voice_preparing_offline), Toast.LENGTH_SHORT).show()
                }
            }
            if (!extractAssetIfNeeded(context, ASR_ASSET, ASR_ASSET_GZ, asrFile)) return 0L
            if (!extractAssetIfNeeded(context, VAD_ASSET, VAD_ASSET_GZ, vadFile)) return 0L
            SoftKeyModelStore.writeVersion(dir)
        }
        val ptr = nativeLoad(asrFile.absolutePath, vadFile.absolutePath, 2)
        if (ptr == 0L) {
            Log.e(TAG, "TinyASR rejected extracted models; deleting copy")
            SoftKeyModelStore.deleteCopy(dir)
        }
        return ptr
    }

    private fun extractAssetIfNeeded(context: Context, assetPath: String, gzPath: String, destFile: File): Boolean {
        destFile.parentFile?.mkdirs()
        val tmp = File(destFile.parentFile, destFile.name + ".tmp")
        return runCatching {
            val opened = runCatching { context.assets.open(assetPath) }.getOrNull()
            if (opened != null) {
                opened.use { raw ->
                    FileOutputStream(tmp).use { out -> raw.copyTo(out, bufferSize = 64 * 1024) }
                }
            } else {
                context.assets.open(gzPath).use { raw ->
                    GZIPInputStream(raw).use { gzip ->
                        FileOutputStream(tmp).use { out -> gzip.copyTo(out, bufferSize = 64 * 1024) }
                    }
                }
            }
            if (destFile.exists()) destFile.delete()
            if (!tmp.renameTo(destFile) || destFile.length() <= 0L) {
                tmp.delete()
                return false
            }
            true
        }.onFailure {
            tmp.delete()
            destFile.delete()
            Log.e(TAG, "Failed to extract $assetPath", it)
        }.getOrDefault(false)
    }

    private fun assetLength(context: Context, assetPath: String): Long {
        return runCatching {
            context.assets.openFd(assetPath).use { it.length }
        }.getOrDefault(-1L)
    }

    private fun deleteLegacyCopies(context: Context) {
        val dir = File(context.filesDir, "tinyasr")
        if (dir.isDirectory) {
            SoftKeyModelStore.deleteCopy(dir)
        }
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

    private fun handleEvents(sessionGen: Int, eventsJson: String?, listeningLabel: String?) {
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
                    val ime = imeRef?.get() ?: return@post
                    val currentToken = SoftKeyDictationPolicy.fieldToken(ime.currentInputEditorInfo)
                    if (!session.canCommit(sessionGen, currentToken)) {
                        Log.i(TAG, "Dropping dictation commit because the target field changed")
                        return@post
                    }
                    if (!SoftKeyDictationPolicy.isDictationAllowed(ime.currentInputEditorInfo)) {
                        Log.i(TAG, "Dropping dictation commit in a sensitive field")
                        return@post
                    }
                    SoftKeyTrace.onDictationFirstText()
                    ime.onTextInput("$committed ")
                }
                if (listeningLabel != null && recording.get()) {
                    notifyPartial(listeningLabel)
                }
            } else if (latestPartial != null && recording.get()) {
                notifyPartial(latestPartial)
            }
        }.onFailure {
            Log.e(TAG, "Failed to parse TinyASR events (payload omitted)", it)
        }
    }
}
