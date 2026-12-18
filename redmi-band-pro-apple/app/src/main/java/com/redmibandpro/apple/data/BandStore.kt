package com.redmibandpro.apple.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.ds by preferencesDataStore("band_prefs")

data class BandConfig(val mac: String = "44:27:F3:4C:A9:D2", val authKey: String = "")

class BandStore(private val context: Context) {
    private val macKey = stringPreferencesKey("mac")
    private val authKeyKey = stringPreferencesKey("auth_key")

    val config: Flow<BandConfig> = context.ds.data
        .catch { e -> if (e is IOException) emit(emptyPreferences()) else throw e }
        .map { p ->
            BandConfig(
                mac = p[macKey] ?: "44:27:F3:4C:A9:D2",
                authKey = p[authKeyKey] ?: "",
            )
        }

    suspend fun save(mac: String, authKey: String) {
        context.ds.edit { p ->
            p[macKey] = mac.trim().uppercase()
            p[authKeyKey] = authKey.trim().lowercase()
        }
    }
}
