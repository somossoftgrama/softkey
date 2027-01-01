// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.latin.voice

import java.io.File

/**
 * Versioned on-disk model copies used only when the APK asset cannot be loaded directly.
 */
object SoftKeyModelStore {
    const val STORE_VERSION = 2
    const val VERSION_FILE_NAME = "model.version"
    const val ASR_FILE_NAME = "en-es-it-pt.tzf"
    const val VAD_FILE_NAME = "silero_vad.onnx"

    data class Snapshot(
        val version: Int,
        val asrBytes: Long,
        val vadBytes: Long
    )

    fun needsRefresh(stored: Snapshot?, expectedAsrBytes: Long, expectedVadBytes: Long): Boolean {
        if (stored == null) return true
        if (stored.version != STORE_VERSION) return true
        if (expectedAsrBytes > 0L && stored.asrBytes != expectedAsrBytes) return true
        if (expectedVadBytes > 0L && stored.vadBytes != expectedVadBytes) return true
        if (stored.asrBytes <= 0L || stored.vadBytes <= 0L) return true
        return false
    }

    fun readSnapshot(dir: File): Snapshot? {
        val versionFile = File(dir, VERSION_FILE_NAME)
        val asr = File(dir, ASR_FILE_NAME)
        val vad = File(dir, VAD_FILE_NAME)
        if (!versionFile.isFile || !asr.isFile || !vad.isFile) return null
        val version = versionFile.readText().trim().toIntOrNull() ?: return null
        return Snapshot(version, asr.length(), vad.length())
    }

    fun writeVersion(dir: File) {
        dir.mkdirs()
        File(dir, VERSION_FILE_NAME).writeText(STORE_VERSION.toString())
    }

    fun deleteCopy(dir: File) {
        File(dir, ASR_FILE_NAME).delete()
        File(dir, VAD_FILE_NAME).delete()
        File(dir, VERSION_FILE_NAME).delete()
        File(dir, "$ASR_FILE_NAME.tmp").delete()
        File(dir, "$VAD_FILE_NAME.tmp").delete()
    }
}
