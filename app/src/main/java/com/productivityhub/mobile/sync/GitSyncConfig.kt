package com.productivityhub.mobile.sync

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

data class GitSyncConfig(
    val remoteUrl: String = "",
    val branch: String = "main",
    val username: String = "git",
    val token: String = "",
    val intervalMinutes: Long = 30L,
) {
    val isConfigured: Boolean get() = remoteUrl.isNotBlank()
}

/**
 * Stores Git remote settings and Personal Access Token (PAT) in EncryptedSharedPreferences.
 */
class GitCredentialsStore(context: Context) {

    private val prefs: SharedPreferences by lazy {
        val masterKey = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
        EncryptedSharedPreferences.create(
            context,
            "git_sync_credentials",
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
        )
    }

    fun load(): GitSyncConfig = GitSyncConfig(
        remoteUrl = prefs.getString(KEY_REMOTE_URL, "") ?: "",
        branch = prefs.getString(KEY_BRANCH, "main") ?: "main",
        username = prefs.getString(KEY_USERNAME, "git") ?: "git",
        token = prefs.getString(KEY_TOKEN, "") ?: "",
        intervalMinutes = prefs.getLong(KEY_INTERVAL_MINUTES, 30L),
    )

    fun save(config: GitSyncConfig) {
        prefs.edit()
            .putString(KEY_REMOTE_URL, config.remoteUrl.trim())
            .putString(KEY_BRANCH, config.branch.trim().ifEmpty { "main" })
            .putString(KEY_USERNAME, config.username.trim().ifEmpty { "git" })
            .putString(KEY_TOKEN, config.token)
            .putLong(KEY_INTERVAL_MINUTES, config.intervalMinutes.coerceAtLeast(15L))
            .apply()
    }

    fun clear() {
        prefs.edit().clear().apply()
    }

    private companion object {
        const val KEY_REMOTE_URL = "remote_url"
        const val KEY_BRANCH = "branch"
        const val KEY_USERNAME = "username"
        const val KEY_TOKEN = "token"
        const val KEY_INTERVAL_MINUTES = "interval_minutes"
    }
}
