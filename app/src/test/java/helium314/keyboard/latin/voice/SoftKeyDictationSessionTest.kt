// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.latin.voice

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SoftKeyDictationSessionTest {
    @Test
    fun beginInvalidatesPreviousGeneration() {
        val session = SoftKeyDictationSession()
        val first = session.begin("field-a")
        assertTrue(session.canCommit(first, "field-a"))

        session.invalidate()
        assertFalse(session.canCommit(first, "field-a"))
        assertFalse(session.active)

        val second = session.begin("field-b")
        assertTrue(second > first)
        assertFalse(session.canCommit(first, "field-b"))
        assertTrue(session.canCommit(second, "field-b"))
        assertFalse(session.canCommit(second, "field-a"))
    }

    @Test
    fun emptyTokenDoesNotActivateSession() {
        val session = SoftKeyDictationSession()
        val generation = session.begin("")
        assertEquals(1, generation)
        assertFalse(session.active)
        assertFalse(session.canCommit(generation, ""))
    }
}
