// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.latin.voice

import android.text.InputType
import android.view.inputmethod.EditorInfo
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
class SoftKeyDictationPolicyTest {
    @Test
    fun passwordFieldsAreSensitive() {
        assertTrue(SoftKeyDictationPolicy.isPasswordField(InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD))
        assertTrue(SoftKeyDictationPolicy.isPasswordField(InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD))
        assertTrue(SoftKeyDictationPolicy.isPasswordField(InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD))
        assertTrue(SoftKeyDictationPolicy.isPasswordField(InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD))
        assertFalse(SoftKeyDictationPolicy.isPasswordField(InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_NORMAL))
    }

    @Test
    fun dictationIsBlockedInPasswordAndNoLearningFields() {
        val password = EditorInfo().apply {
            packageName = "com.example"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
        }
        assertFalse(SoftKeyDictationPolicy.isDictationAllowed(password))

        val sensitive = EditorInfo().apply {
            packageName = "com.example"
            inputType = InputType.TYPE_CLASS_TEXT
            imeOptions = EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING
        }
        assertFalse(SoftKeyDictationPolicy.isDictationAllowed(sensitive))

        val normal = EditorInfo().apply {
            packageName = "com.example"
            fieldId = 7
            inputType = InputType.TYPE_CLASS_TEXT
        }
        assertTrue(SoftKeyDictationPolicy.isDictationAllowed(normal))
        assertFalse(SoftKeyDictationPolicy.isDictationAllowed(null))
    }

    @Test
    fun noMicrophonePrivateOptionBlocksDictation() {
        assertTrue(
            SoftKeyDictationPolicy.isSensitiveField(
                InputType.TYPE_CLASS_TEXT,
                0,
                "com.example.noMicrophoneKey",
                "com.example"
            )
        )
    }

    @Test
    fun fieldTokenChangesWhenTheEditorChanges() {
        val first = EditorInfo().apply {
            packageName = "com.one"
            fieldId = 1
            inputType = InputType.TYPE_CLASS_TEXT
        }
        val second = EditorInfo().apply {
            packageName = "com.one"
            fieldId = 2
            inputType = InputType.TYPE_CLASS_TEXT
        }
        assertTrue(SoftKeyDictationPolicy.fieldToken(first) != SoftKeyDictationPolicy.fieldToken(second))
        assertEquals("", SoftKeyDictationPolicy.fieldToken(null))
    }

    @Test
    fun audioReadErrorsAreFatalAndCommitRequiresSameTarget() {
        assertTrue(SoftKeyDictationPolicy.isFatalAudioRead(-1))
        assertTrue(SoftKeyDictationPolicy.isFatalAudioRead(-3))
        assertFalse(SoftKeyDictationPolicy.isFatalAudioRead(0))
        assertFalse(SoftKeyDictationPolicy.isFatalAudioRead(320))

        assertTrue(SoftKeyDictationPolicy.canCommitToTarget(true, 3, 3, "field-a", "field-a"))
        assertFalse(SoftKeyDictationPolicy.canCommitToTarget(true, 3, 4, "field-a", "field-a"))
        assertFalse(SoftKeyDictationPolicy.canCommitToTarget(true, 3, 3, "field-a", "field-b"))
        assertFalse(SoftKeyDictationPolicy.canCommitToTarget(false, 3, 3, "field-a", "field-a"))
    }
}
