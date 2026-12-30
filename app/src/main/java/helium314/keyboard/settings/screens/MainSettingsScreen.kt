// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.settings.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import helium314.keyboard.latin.AudioAndHapticFeedbackManager
import helium314.keyboard.latin.R
import helium314.keyboard.latin.settings.Defaults
import helium314.keyboard.latin.settings.Settings
import helium314.keyboard.latin.utils.Log
import helium314.keyboard.latin.utils.SubtypeLocaleUtils.displayName
import helium314.keyboard.latin.utils.SubtypeSettings
import helium314.keyboard.latin.utils.NextScreenIcon
import helium314.keyboard.latin.utils.getActivity
import helium314.keyboard.latin.utils.prefs
import helium314.keyboard.settings.SearchSettingsScreen
import helium314.keyboard.settings.SettingsActivity
import helium314.keyboard.latin.utils.Theme
import helium314.keyboard.settings.initPreview
import helium314.keyboard.settings.preferences.Preference
import helium314.keyboard.latin.utils.previewDark

@Composable
fun MainSettingsScreen(
    onClickAbout: () -> Unit,
    onClickTextCorrection: () -> Unit,
    onClickPreferences: () -> Unit,
    onClickToolbar: () -> Unit,
    onClickGestureTyping: () -> Unit,
    onClickDataGathering: () -> Unit,
    onClickAdvanced: () -> Unit,
    onClickAppearance: () -> Unit,
    onClickLanguage: () -> Unit,
    onClickLayouts: () -> Unit,
    onClickDictionaries: () -> Unit,
    onClickBack: () -> Unit,
) {
    val context = LocalContext.current
    val prefs = context.prefs()
    val b = (context.getActivity() as? SettingsActivity)?.prefChanged?.collectAsState()
    if ((b?.value ?: 0) < 0)
        Log.v("MainSettingsScreen", "recompose on pref change")

    val vibrateOn = prefs.getBoolean(Settings.PREF_VIBRATE_ON, Defaults.PREF_VIBRATE_ON)
    val soundOn = prefs.getBoolean(Settings.PREF_SOUND_ON, Defaults.PREF_SOUND_ON)

    SearchSettingsScreen(
        onClickBack = onClickBack,
        title = stringResource(R.string.ime_settings),
        settings = emptyList(),
    ) {
        val enabledSubtypes = SubtypeSettings.getEnabledSubtypes(true)
        Scaffold(contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom)) { innerPadding ->
            Column(
                Modifier.verticalScroll(rememberScrollState()).then(Modifier.padding(innerPadding))
            ) {
                Preference(
                    name = stringResource(R.string.language_and_layouts_title),
                    description = enabledSubtypes.joinToString(", ") { it.displayName() },
                    onClick = onClickLanguage,
                    icon = R.drawable.ic_settings_languages
                ) { NextScreenIcon() }

                SettingsActivity.settingsContainer[Settings.PREF_SHOW_COMMA_KEY]?.Preference()
                SettingsActivity.settingsContainer[Settings.PREF_SHOW_PERIOD_KEY]?.Preference()
                SettingsActivity.settingsContainer[Settings.PREF_SHOW_NUMBER_ROW]?.Preference()
                SettingsActivity.settingsContainer[Settings.PREF_SHOW_STRIP_EMOJI_BUTTON]?.Preference()
                SettingsActivity.settingsContainer[Settings.PREF_SHOW_STRIP_VOICE_BUTTON]?.Preference()
                SettingsActivity.settingsContainer[Settings.PREF_BILINGUAL_ES_EN]?.Preference()
                SettingsActivity.settingsContainer[Settings.PREF_AUTO_CORRECTION]?.Preference()
                SettingsActivity.settingsContainer[Settings.PREF_SHOW_SUGGESTIONS]?.Preference()
                SettingsActivity.settingsContainer[Settings.PREF_SUGGEST_CLIPBOARD_CONTENT]?.Preference()

                if (AudioAndHapticFeedbackManager.getInstance().hasVibrator()) {
                    SettingsActivity.settingsContainer[Settings.PREF_VIBRATE_ON]?.Preference()
                    AnimatedVisibility(visible = vibrateOn) {
                        SettingsActivity.settingsContainer[Settings.PREF_VIBRATION_DURATION_SETTINGS]?.Preference()
                    }
                }

                SettingsActivity.settingsContainer[Settings.PREF_SOUND_ON]?.Preference()
                AnimatedVisibility(visible = soundOn) {
                    SettingsActivity.settingsContainer[Settings.PREF_KEYPRESS_SOUND_VOLUME]?.Preference()
                }
            }
        }
    }
}

@Preview
@Composable
private fun PreviewScreen() {
    initPreview(LocalContext.current)
    Theme(previewDark) {
        Surface {
            MainSettingsScreen({}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {})
        }
    }
}
