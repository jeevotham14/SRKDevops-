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

    fun saveSeenNotificationIds(userKey: String, ids: Set<String>) {
        val trimmed = ids.toList().takeLast(200).toSet()
        prefs.edit().putStringSet("${KEY_SEEN_IDS_PREFIX}$userKey", trimmed).apply()
    }

    fun getSeenNotificationIds(userKey: String): Set<String> {
        return prefs.getStringSet("${KEY_SEEN_IDS_PREFIX}$userKey", emptySet())?.toSet() ?: emptySet()
    }

    companion object {
        private const val KEY_JWT = "jwt_token"
        private const val KEY_SERVER_URL = "server_base_url"
        private const val KEY_SEEN_IDS_PREFIX = "seen_notif_ids_"
        // Works out of the box over `adb reverse tcp:4000 tcp:4000` on a USB-connected phone
        const val DEFAULT_SERVER_URL = "http://127.0.0.1:4000"
    }
}
