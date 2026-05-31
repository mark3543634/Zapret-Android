package com.zapret.android.utils

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "zapret_prefs")

@Singleton
class PreferencesManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private object Keys {
        val AUTOSTART = booleanPreferencesKey("autostart")
        val WATCHDOG = booleanPreferencesKey("watchdog")
        val SAVED_STRATEGY = stringPreferencesKey("saved_strategy")
        val FAVORITE_STRATEGY = stringPreferencesKey("favorite_strategy")
    }

    val autostart: Flow<Boolean> = context.dataStore.data.map { it[Keys.AUTOSTART] ?: false }
    val watchdog: Flow<Boolean> = context.dataStore.data.map { it[Keys.WATCHDOG] ?: true }
    val savedStrategy: Flow<String> = context.dataStore.data.map { it[Keys.SAVED_STRATEGY] ?: "combo" }
    val favoriteStrategy: Flow<String?> = context.dataStore.data.map { it[Keys.FAVORITE_STRATEGY] }

    suspend fun setAutostart(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTOSTART] = enabled }
    }

    suspend fun setWatchdog(enabled: Boolean) {
        context.dataStore.edit { it[Keys.WATCHDOG] = enabled }
    }

    suspend fun setSavedStrategy(id: String) {
        context.dataStore.edit { it[Keys.SAVED_STRATEGY] = id }
    }

    suspend fun setFavoriteStrategy(id: String?) {
        context.dataStore.edit {
            if (id == null) it.remove(Keys.FAVORITE_STRATEGY)
            else it[Keys.FAVORITE_STRATEGY] = id
        }
    }

    // Synchronous read for BootReceiver (runs before DataStore is ready)
    fun getAutostartSync(): Boolean {
        return context.getSharedPreferences("zapret_boot", Context.MODE_PRIVATE)
            .getBoolean("autostart", false)
    }

    suspend fun setAutostartSync(enabled: Boolean) {
        context.getSharedPreferences("zapret_boot", Context.MODE_PRIVATE)
            .edit().putBoolean("autostart", enabled).apply()
        setAutostart(enabled)
    }
}
