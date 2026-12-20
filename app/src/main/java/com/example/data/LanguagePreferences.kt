package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "blue_pay_prefs")

class LanguagePreferences(private val context: Context) {
    private val languageKey = stringPreferencesKey("app_language")

    val languageFlow: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[languageKey] ?: "en"
    }

    suspend fun setLanguage(lang: String) {
        val normalized = if (lang == "si") "si" else "en"
        context.dataStore.edit { prefs ->
            prefs[languageKey] = normalized
        }
    }
}
