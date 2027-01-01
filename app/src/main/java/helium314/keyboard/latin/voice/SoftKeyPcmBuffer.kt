// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.latin.voice

/**
 * Bounded PCM queue so audio captured while TinyASR loads is not dropped, without growing forever.
 */
class SoftKeyPcmBuffer(private val maxSamples: Int) {
    private val chunks = ArrayDeque<FloatArray>()
    private var samples = 0

    @Synchronized
    fun offer(chunk: FloatArray) {
        if (chunk.isEmpty()) return
        chunks.addLast(chunk)
        samples += chunk.size
        while (samples > maxSamples && chunks.isNotEmpty()) {
            val dropped = chunks.removeFirst()
            samples -= dropped.size
        }
    }

    @Synchronized
    fun drain(): List<FloatArray> {
        if (chunks.isEmpty()) return emptyList()
        val out = chunks.toList()
        chunks.clear()
        samples = 0
        return out
    }

    @Synchronized
    fun clear() {
        chunks.clear()
        samples = 0
    }

    @Synchronized
    fun sampleCount(): Int = samples
}
