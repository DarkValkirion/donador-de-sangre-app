package com.ipn.upiicsa.donatesdesangre.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "user_prefs")

class UserPreferences(private val context: Context) {
    companion object {
        val DARK_MODE_KEY = booleanPreferencesKey("modo_oscuro")
        val PERMISSIONS_PROMPTED_KEY = booleanPreferencesKey("permisos_solicitados")
    }

    val darkModeFlow: Flow<Boolean> = context.dataStore.data.map { it[DARK_MODE_KEY] ?: false }
    val permissionsPromptedFlow: Flow<Boolean> = context.dataStore.data.map { it[PERMISSIONS_PROMPTED_KEY] ?: false }

    suspend fun setDarkMode(enabled: Boolean) {
        context.dataStore.edit { it[DARK_MODE_KEY] = enabled }
    }

    suspend fun setPermissionsPrompted(prompted: Boolean) {
        context.dataStore.edit { it[PERMISSIONS_PROMPTED_KEY] = prompted }
    }
}
