package com.oneword.rsvp.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.oneword.rsvp.core.RsvpConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "settings")

data class ReaderSettings(val wpm: Int = RsvpConfig.DEFAULT_WPM, val orpHighlight: Boolean = true)

class SettingsStore(private val context: Context) {
    private val wpmKey = intPreferencesKey("wpm")
    private val orpKey = booleanPreferencesKey("orp_highlight")
    private val adsRemovedKey = booleanPreferencesKey("ads_removed")

    val reader: Flow<ReaderSettings> = context.dataStore.data.map {
        ReaderSettings(
            wpm = RsvpConfig.clampWpm(it[wpmKey] ?: RsvpConfig.DEFAULT_WPM),
            orpHighlight = it[orpKey] ?: true,
        )
    }

    /** Último estado conhecido da compra, para não piscar anúncio enquanto a Play Store responde. */
    val adsRemovedCache: Flow<Boolean> = context.dataStore.data.map { it[adsRemovedKey] ?: false }

    suspend fun setWpm(wpm: Int) = context.dataStore.edit { it[wpmKey] = RsvpConfig.clampWpm(wpm) }
    suspend fun setOrpHighlight(on: Boolean) = context.dataStore.edit { it[orpKey] = on }
    suspend fun setAdsRemovedCache(removed: Boolean) = context.dataStore.edit { it[adsRemovedKey] = removed }
}
