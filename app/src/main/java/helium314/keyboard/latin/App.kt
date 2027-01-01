// SPDX-License-Identifier: Apache-2.0 AND GPL-3.0-only
package helium314.keyboard.latin

import android.app.Application
import android.content.Context
import android.os.Build
import helium314.keyboard.keyboard.KeyboardTypeface
import helium314.keyboard.keyboard.emoji.SupportedEmojis
import helium314.keyboard.latin.define.DebugFlags
import helium314.keyboard.latin.dictionary.ExpandableDictionaryUtils
import helium314.keyboard.latin.settings.Defaults
import helium314.keyboard.latin.settings.Settings
import helium314.keyboard.latin.utils.FoldableUtils
import helium314.keyboard.latin.utils.LayoutUtilsCustom
import helium314.keyboard.latin.utils.Log
import helium314.keyboard.latin.utils.SoftKeyTrace
import helium314.keyboard.latin.utils.SubtypeSettings
import helium314.keyboard.latin.utils.prefs
import helium314.keyboard.latin.utils.upgradeToolbarPrefs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class App : Application() {
    override fun onCreate() {
        super.onCreate()
        SoftKeyTrace.begin(SoftKeyTrace.SECTION_APP_ON_CREATE)
        app = this
        val ctx: Context = this
        DebugFlags.init(this) // needed by several other inits, so do it first

        // Critical path only: IME and settings must be ready before LatinIME.onCreate.
        // Do this synchronously. runBlocking + Dispatchers.Default blocked startup and
        // could hang Robolectric tests when the default dispatcher stalled.
        // Settings must be first: subtype lookup reads Settings.isTablet().
        Settings.init(ctx)
        SubtypeSettings.init(ctx)
        RichInputMethodManager.init(ctx)
        FoldableUtils.init(ctx)
        Defaults.initDynamicDefaults(ctx)
        SoftKeyTrace.end()

        CoroutineScope(Dispatchers.Default).launch {
            if (BuildConfig.DEBUG) upgradeToolbarPrefs(prefs())
            checkVersionUpgrade(ctx)
            transferOldPinnedClips(ctx)
            KeyboardTypeface.customTypeface()
            SupportedEmojis.load(this@App)
            ExpandableDictionaryUtils.initUpToDateDicts(this@App)
            LayoutUtilsCustom.removeMissingLayouts(this@App)
            val packageInfo = packageManager.getPackageInfo(packageName, 0)
            @Suppress("DEPRECATION")
            Log.i(
                "startup", "Starting ${applicationInfo.processName} version ${packageInfo.versionName} (${
                    packageInfo.versionCode
                }) on Android ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT})"
            )
        }
    }

    companion object {
        // used so JniUtils can access application once
        private var app: App? = null
        fun getApp(): App? {
            val application = app
            app = null
            return application
        }
    }
}
