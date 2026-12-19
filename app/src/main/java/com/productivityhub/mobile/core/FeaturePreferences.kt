package com.productivityhub.mobile.core

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.featureDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "feature_modules"
)

/**
 * Persists which [FeatureModule]s are enabled on this device.
 * Stored locally (not synced via Git) so desktop and mobile can differ.
 */
class FeaturePreferences(private val context: Context) {

    val enabledModules: Flow<Set<FeatureModule>> = context.featureDataStore.data.map { prefs ->
        FeatureModule.entries
            .filter { module -> prefs[keyFor(module)] ?: module.defaultEnabled }
            .toSet()
    }

    fun isEnabled(module: FeatureModule): Flow<Boolean> =
        context.featureDataStore.data.map { prefs ->
            prefs[keyFor(module)] ?: module.defaultEnabled
        }

    suspend fun setEnabled(module: FeatureModule, enabled: Boolean) {
        context.featureDataStore.edit { prefs ->
            prefs[keyFor(module)] = enabled
        }
    }

    suspend fun resetDefaults() {
        context.featureDataStore.edit { prefs ->
            FeatureModule.entries.forEach { module ->
                prefs[keyFor(module)] = module.defaultEnabled
            }
        }
    }

    private fun keyFor(module: FeatureModule): Preferences.Key<Boolean> =
        booleanPreferencesKey("module_${module.id}_enabled")
}
