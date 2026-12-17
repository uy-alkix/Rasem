package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.SortOrder
import com.example.data.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.vaultPrefsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "resim_ambiri_prefs"
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val SORT_ORDER = stringPreferencesKey("sort_order")
    }

    val themeMode: Flow<ThemeMode> = context.vaultPrefsDataStore.data.map { prefs ->
        val raw = prefs[Keys.THEME_MODE]
        ThemeMode.entries.firstOrNull { it.name == raw } ?: ThemeMode.SYSTEM
    }

    val sortOrder: Flow<SortOrder> = context.vaultPrefsDataStore.data.map { prefs ->
        val raw = prefs[Keys.SORT_ORDER]
        SortOrder.entries.firstOrNull { it.name == raw } ?: SortOrder.NEWEST
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.vaultPrefsDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = mode.name
        }
    }

    suspend fun setSortOrder(order: SortOrder) {
        context.vaultPrefsDataStore.edit { prefs ->
            prefs[Keys.SORT_ORDER] = order.name
        }
    }
}
