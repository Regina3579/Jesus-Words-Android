package com.iregina.jesuswords.widget

import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.stringPreferencesKey
import com.iregina.jesuswords.data.AppLanguage

/**
 * One widget's settings (VerseWidgetIntent in JesusWordsWidget.swift), saved in that
 * widget's own Glance state. A widget that was never configured follows the app's language
 * and uses Daily Surprise.
 */
data class WidgetConfig(val language: AppLanguage, val design: WidgetDesign) {

    fun writeTo(prefs: MutablePreferences) {
        prefs[LANGUAGE] = language.key
        prefs[DESIGN] = design.key
    }

    companion object {
        private val LANGUAGE = stringPreferencesKey("widgetLanguage")
        private val DESIGN = stringPreferencesKey("widgetDesign")

        fun isConfigured(prefs: Preferences): Boolean = prefs[DESIGN] != null

        fun from(prefs: Preferences, appLanguage: AppLanguage): WidgetConfig = WidgetConfig(
            language = prefs[LANGUAGE]?.let(AppLanguage::fromKey) ?: appLanguage,
            design = WidgetDesign.fromKey(prefs[DESIGN]),
        )
    }
}
