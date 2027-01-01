// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.latin.utils

import android.os.Build
import android.os.Debug
import android.os.SystemClock
import android.os.Trace
import android.view.Choreographer
import android.view.View
import helium314.keyboard.latin.BuildConfig

/**
 * Low-overhead tracing for SoftKey latency work.
 *
 * [android.os.Trace] sections are cheap when Perfetto/systrace is off and stay enabled in
 * release so the owner can capture a baseline on device. Timing logs are debug-only.
 */
object SoftKeyTrace {
    const val TAG = "SoftKeyPerf"

    const val SECTION_APP_ON_CREATE = "SK.App.onCreate"
    const val SECTION_IME_ON_CREATE = "SK.IME.onCreate"
    const val SECTION_DICT_LOAD_PRIMARY = "SK.Dict.loadPrimary"
    const val SECTION_DICT_LOAD_SECONDARY = "SK.Dict.loadSecondary"
    const val SECTION_IME_CREATE_INPUT_VIEW = "SK.IME.onCreateInputView"
    const val SECTION_IME_START_INPUT_VIEW = "SK.IME.onStartInputView"
    const val SECTION_IME_OPEN_TO_FIRST_FRAME = "SK.IME.openToFirstFrame"
    const val SECTION_KEY_PRESS_TO_COMMIT = "SK.Key.pressToCommit"
    const val SECTION_SUGGEST = "SK.Suggest.compute"
    const val SECTION_DICTATION_TAP_TO_RECORD = "SK.Dictation.tapToRecord"
    const val SECTION_DICTATION_TAP_TO_FIRST_TEXT = "SK.Dictation.tapToFirstText"
    const val SECTION_DICTATION_MODEL_LOAD = "SK.Dictation.modelLoad"
    const val SECTION_DICTATION_SESSION = "SK.Dictation.session"

    @Volatile private var keyPressElapsedNs: Long = 0L
    @Volatile private var keyPressActive = false
    @Volatile private var openToFirstFrameStartNs: Long = 0L
    @Volatile private var firstFrameArmed = false
    @Volatile private var dictationTapElapsedNs: Long = 0L
    @Volatile private var dictationRecordMarked = false
    @Volatile private var dictationFirstTextMarked = false

    @JvmStatic
    fun begin(section: String) {
        Trace.beginSection(section)
    }

    @JvmStatic
    fun end() {
        Trace.endSection()
    }

    inline fun <T> section(name: String, block: () -> T): T {
        begin(name)
        return try {
            block()
        } finally {
            end()
        }
    }

    @JvmStatic
    fun onImeOpenStarted() {
        openToFirstFrameStartNs = SystemClock.elapsedRealtimeNanos()
        firstFrameArmed = true
        begin(SECTION_IME_OPEN_TO_FIRST_FRAME)
        begin(SECTION_IME_START_INPUT_VIEW)
    }

    @JvmStatic
    fun onStartInputViewFinished() {
        end()
    }

    @JvmStatic
    fun armFirstFrame(view: View?) {
        if (!firstFrameArmed || view == null) return
        val target = view
        target.post {
            Choreographer.getInstance().postFrameCallback {
                if (!firstFrameArmed) return@postFrameCallback
                firstFrameArmed = false
                end()
                val elapsedMs = nanosToMs(SystemClock.elapsedRealtimeNanos() - openToFirstFrameStartNs)
                logDuration(SECTION_IME_OPEN_TO_FIRST_FRAME, elapsedMs)
            }
        }
    }

    @JvmStatic
    fun onKeyPress() {
        if (keyPressActive) {
            end()
        }
        keyPressElapsedNs = SystemClock.elapsedRealtimeNanos()
        keyPressActive = true
        begin(SECTION_KEY_PRESS_TO_COMMIT)
    }

    @JvmStatic
    fun onTextCommittedToEditor() {
        if (!keyPressActive) return
        keyPressActive = false
        end()
        val elapsedMs = nanosToMs(SystemClock.elapsedRealtimeNanos() - keyPressElapsedNs)
        logDuration(SECTION_KEY_PRESS_TO_COMMIT, elapsedMs)
    }

    @JvmStatic
    fun onDictationTap() {
        dictationTapElapsedNs = SystemClock.elapsedRealtimeNanos()
        dictationRecordMarked = false
        dictationFirstTextMarked = false
        begin(SECTION_DICTATION_TAP_TO_RECORD)
        begin(SECTION_DICTATION_TAP_TO_FIRST_TEXT)
        begin(SECTION_DICTATION_SESSION)
    }

    @JvmStatic
    fun onDictationRecordingStarted() {
        if (dictationRecordMarked) return
        dictationRecordMarked = true
        end()
        val elapsedMs = nanosToMs(SystemClock.elapsedRealtimeNanos() - dictationTapElapsedNs)
        logDuration(SECTION_DICTATION_TAP_TO_RECORD, elapsedMs)
        setCounter("SK.Dictation.tapToRecordMs", elapsedMs.toLong())
    }

    @JvmStatic
    fun onDictationFirstText() {
        if (dictationFirstTextMarked) return
        dictationFirstTextMarked = true
        end()
        val elapsedMs = nanosToMs(SystemClock.elapsedRealtimeNanos() - dictationTapElapsedNs)
        logDuration(SECTION_DICTATION_TAP_TO_FIRST_TEXT, elapsedMs)
        setCounter("SK.Dictation.tapToFirstTextMs", elapsedMs.toLong())
    }

    @JvmStatic
    fun onDictationSessionEnded() {
        if (!dictationRecordMarked) {
            end()
        }
        if (!dictationFirstTextMarked) {
            end()
        }
        end()
        dictationRecordMarked = true
        dictationFirstTextMarked = true
    }

    @JvmStatic
    fun logDuration(name: String, elapsedMs: Double) {
        if (BuildConfig.DEBUG) {
            Log.i(TAG, "$name ${"%.2f".format(elapsedMs)} ms")
        }
        setCounter(name, elapsedMs.toLong())
    }

    @JvmStatic
    fun logMemory(label: String) {
        val runtime = Runtime.getRuntime()
        val usedKb = (runtime.totalMemory() - runtime.freeMemory()) / 1024
        val nativeKb = Debug.getNativeHeapAllocatedSize() / 1024
        val pssKb = Debug.getPss()
        setCounter("SK.Mem.javaKb", usedKb)
        setCounter("SK.Mem.nativeKb", nativeKb)
        setCounter("SK.Mem.pssKb", pssKb)
        if (BuildConfig.DEBUG) {
            Log.i(TAG, "memory $label java=${usedKb}kB native=${nativeKb}kB pss=${pssKb}kB")
        }
    }

    private fun setCounter(name: String, value: Long) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            Trace.setCounter(name, value)
        }
    }

    private fun nanosToMs(nanos: Long): Double = nanos / 1_000_000.0
}
