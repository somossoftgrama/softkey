// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.latin.voice

import java.io.File
import kotlin.io.path.createTempDirectory
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SoftKeyModelStoreTest {
    @Test
    fun missingOrStaleCopiesNeedRefresh() {
        assertTrue(SoftKeyModelStore.needsRefresh(null, 10, 4))
        assertTrue(
            SoftKeyModelStore.needsRefresh(
                SoftKeyModelStore.Snapshot(SoftKeyModelStore.STORE_VERSION - 1, 10, 4),
                10,
                4
            )
        )
        assertTrue(
            SoftKeyModelStore.needsRefresh(
                SoftKeyModelStore.Snapshot(SoftKeyModelStore.STORE_VERSION, 9, 4),
                10,
                4
            )
        )
        assertFalse(
            SoftKeyModelStore.needsRefresh(
                SoftKeyModelStore.Snapshot(SoftKeyModelStore.STORE_VERSION, 10, 4),
                10,
                4
            )
        )
    }

    @Test
    fun snapshotRoundTripAndDelete() {
        val dir = createTempDirectory("tinyasr-store").toFile()
        try {
            assertNull(SoftKeyModelStore.readSnapshot(dir))
            File(dir, SoftKeyModelStore.ASR_FILE_NAME).writeBytes(ByteArray(10) { 1 })
            File(dir, SoftKeyModelStore.VAD_FILE_NAME).writeBytes(ByteArray(4) { 2 })
            SoftKeyModelStore.writeVersion(dir)
            val snapshot = SoftKeyModelStore.readSnapshot(dir)
            assertTrue(snapshot != null && snapshot.asrBytes == 10L && snapshot.vadBytes == 4L)
            SoftKeyModelStore.deleteCopy(dir)
            assertNull(SoftKeyModelStore.readSnapshot(dir))
            assertFalse(File(dir, SoftKeyModelStore.ASR_FILE_NAME).exists())
        } finally {
            dir.deleteRecursively()
        }
    }
}
