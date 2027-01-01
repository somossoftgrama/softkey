// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.latin.voice

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SoftKeyPcmBufferTest {
    @Test
    fun keepsNewestAudioWhenOverCapacity() {
        val buffer = SoftKeyPcmBuffer(maxSamples = 5)
        buffer.offer(floatArrayOf(1f, 1f, 1f))
        buffer.offer(floatArrayOf(2f, 2f, 2f))
        assertEquals(3, buffer.sampleCount())
        val drained = buffer.drain()
        assertEquals(1, drained.size)
        assertTrue(drained[0].all { it == 2f })
        assertEquals(0, buffer.sampleCount())
    }

    @Test
    fun drainReturnsBufferedChunksInOrder() {
        val buffer = SoftKeyPcmBuffer(maxSamples = 16)
        buffer.offer(floatArrayOf(1f))
        buffer.offer(floatArrayOf(2f, 3f))
        val drained = buffer.drain()
        assertEquals(2, drained.size)
        assertEquals(1f, drained[0][0])
        assertEquals(2f, drained[1][0])
        assertEquals(3f, drained[1][1])
    }
}
