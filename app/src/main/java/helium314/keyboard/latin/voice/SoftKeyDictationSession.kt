// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.latin.voice

/**
 * Serializes dictation session identity so late ASR callbacks cannot commit into a new field.
 */
class SoftKeyDictationSession {
    @Volatile
    var generation: Int = 0
        private set

    @Volatile
    var targetToken: String = ""
        private set

    @Volatile
    var active: Boolean = false
        private set

    @Synchronized
    fun begin(token: String): Int {
        generation += 1
        targetToken = token
        active = token.isNotEmpty()
        return generation
    }

    @Synchronized
    fun invalidate() {
        generation += 1
        targetToken = ""
        active = false
    }

    fun canCommit(sessionGeneration: Int, currentToken: String): Boolean =
        SoftKeyDictationPolicy.canCommitToTarget(
            sessionActive = active,
            sessionGeneration = sessionGeneration,
            currentGeneration = generation,
            sessionToken = targetToken,
            currentToken = currentToken
        )
}
