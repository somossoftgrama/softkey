// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.latin.voice

import android.os.Build
import android.text.InputType
import android.view.inputmethod.EditorInfo
import helium314.keyboard.latin.utils.InputTypeUtils

/**
 * Pure dictation policy helpers. Kept free of IME/service state so unit tests can cover them.
 */
object SoftKeyDictationPolicy {
    const val AUDIO_READ_OK_MIN = 1

    fun isPasswordField(inputType: Int): Boolean =
        InputTypeUtils.isAnyPasswordInputType(inputType)

    fun isSensitiveField(editorInfo: EditorInfo?): Boolean {
        if (editorInfo == null) return true
        return isSensitiveField(
            editorInfo.inputType,
            editorInfo.imeOptions,
            editorInfo.privateImeOptions,
            editorInfo.packageName
        )
    }

    fun isSensitiveField(
        inputType: Int,
        imeOptions: Int,
        privateImeOptions: String?,
        packageName: String?
    ): Boolean {
        if (isPasswordField(inputType)) return true
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            (imeOptions and EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING) != 0
        ) {
            return true
        }
        if (hasNoMicrophoneOption(privateImeOptions, packageName)) return true
        val inputClass = inputType and InputType.TYPE_MASK_CLASS
        if (inputClass == InputType.TYPE_CLASS_NUMBER &&
            (inputType and InputType.TYPE_MASK_VARIATION) == InputType.TYPE_NUMBER_VARIATION_PASSWORD
        ) {
            return true
        }
        return false
    }

    fun isDictationAllowed(editorInfo: EditorInfo?): Boolean = !isSensitiveField(editorInfo)

    fun fieldToken(editorInfo: EditorInfo?): String {
        if (editorInfo == null) return ""
        return listOf(
            editorInfo.packageName.orEmpty(),
            editorInfo.fieldId.toString(),
            editorInfo.inputType.toString(),
            editorInfo.imeOptions.toString()
        ).joinToString("|")
    }

    fun isFatalAudioRead(read: Int): Boolean = read < 0

    fun canCommitToTarget(
        sessionActive: Boolean,
        sessionGeneration: Int,
        currentGeneration: Int,
        sessionToken: String,
        currentToken: String
    ): Boolean {
        if (!sessionActive) return false
        if (sessionGeneration != currentGeneration) return false
        if (sessionToken.isEmpty() || currentToken.isEmpty()) return false
        return sessionToken == currentToken
    }

    private fun hasNoMicrophoneOption(privateImeOptions: String?, packageName: String?): Boolean {
        if (privateImeOptions.isNullOrEmpty()) return false
        val key = "noMicrophoneKey"
        val packaged = if (packageName.isNullOrEmpty()) key else "$packageName.$key"
        return privateImeOptions.split(',').any { option ->
            val trimmed = option.trim()
            trimmed == key || trimmed == packaged
        }
    }
}
