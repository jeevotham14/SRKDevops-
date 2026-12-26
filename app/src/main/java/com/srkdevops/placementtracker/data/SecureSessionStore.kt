package com.srkdevops.placementtracker.data

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

class SecureSessionStore(context: Context) {
    private val prefs: SharedPreferences = run {
        val masterKey = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()

        EncryptedSharedPreferences.create(
            context,
            "srk_secure_session",
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }

    fun saveToken(token: String) {
        prefs.edit().putString(KEY_JWT, token).apply()
    }

    fun getToken(): String? = prefs.getString(KEY_JWT, null)

    fun clearToken() {
        prefs.edit().remove(KEY_JWT).apply()
    }

    fun saveServerUrl(url: String) {
        val normalized = url.trim().trimEnd('/')
        if (normalized.isNotEmpty()) {
            prefs.edit().putString(KEY_SERVER_URL, normalized).apply()
        }
    }

    fun getServerUrl(): String {
        return prefs.getString(KEY_SERVER_URL, DEFAULT_SERVER_URL) ?: DEFAULT_SERVER_URL
    }

    fun saveLastSeenNotificationMs(ms: Long) {
        prefs.edit().putLong(KEY_LAST_SEEN_NOTIF_MS, ms).apply()
    }

    fun getLastSeenNotificationMs(): Long {
        return prefs.getLong(KEY_LAST_SEEN_NOTIF_MS, 0L)
    }

    companion object {
        private const val KEY_JWT = "jwt_token"
        private const val KEY_SERVER_URL = "server_base_url"
        private const val KEY_LAST_SEEN_NOTIF_MS = "last_seen_notif_ms"
        // Works out of the box over `adb reverse tcp:4000 tcp:4000` on a USB-connected phone
        const val DEFAULT_SERVER_URL = "http://127.0.0.1:4000"
    }
}
