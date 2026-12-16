package moe.yumeyuka.yumehub.ui.platform

import android.app.LocaleManager
import android.content.Context
import android.content.res.Resources
import android.os.Build
import android.os.LocaleList
import androidx.annotation.RequiresApi
import java.util.Locale
import moe.yumeyuka.yumehub.locale.AppLanguage
import moe.yumeyuka.yumehub.locale.AppLocaleManager

object AppLanguageManager {
    // Android 12 and older have no per-app language API, so the choice is kept in preferences.
    private const val PrefsName = "app_language"
    private const val LanguageKey = "language"

    fun current(context: Context): AppLanguage {
        val language =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                localeManager(context).applicationLocales[0]?.language
            } else {
                prefs(context).getString(LanguageKey, null)
            } ?: return AppLanguage.System
        return AppLanguage.entries.firstOrNull { it.languageTag.substringBefore('-') == language }
            ?: AppLanguage.System
    }

    fun apply(context: Context, language: AppLanguage) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            localeManager(context).applicationLocales =
                if (language == AppLanguage.System) LocaleList.getEmptyLocaleList()
                else LocaleList.forLanguageTags(language.languageTag)
        } else {
            val editor = prefs(context).edit()
            if (language == AppLanguage.System) editor.remove(LanguageKey)
            else editor.putString(LanguageKey, language.languageTag.substringBefore('-'))
            editor.apply()
        }
        syncLocale(language)
    }

    fun sync(context: Context) {
        syncLocale(current(context))
    }

    private fun syncLocale(language: AppLanguage) {
        val locale = resolveLocale(language)
        Locale.setDefault(locale)
        AppLocaleManager.updateLocale(locale.toLanguageTag().lowercase())
    }

    private fun resolveLocale(language: AppLanguage): Locale =
        when (language) {
            AppLanguage.System -> systemLocale()
            AppLanguage.Chinese -> Locale.SIMPLIFIED_CHINESE
            AppLanguage.English -> Locale.ENGLISH
        }

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    private fun localeManager(context: Context): LocaleManager =
        requireNotNull(context.getSystemService(LocaleManager::class.java))

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PrefsName, Context.MODE_PRIVATE)
}

private fun systemLocale(): Locale =
    Resources.getSystem().configuration.locales[0] ?: Locale.getDefault()
