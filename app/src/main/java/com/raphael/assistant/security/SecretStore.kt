package com.raphael.assistant.security

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

/**
 * Stores API keys in EncryptedSharedPreferences backed by Android Keystore.
 * Keys are never logged and never exposed to the UI beyond masked status.
 */
class SecretStore(context: Context) {
    private val prefs: SharedPreferences by lazy {
        val masterKey = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
        EncryptedSharedPreferences.create(
            context,
            "raphael_secrets",
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }

    fun setSecret(alias: String, value: String) {
        prefs.edit().putString(alias, value).apply()
    }

    fun getSecret(alias: String): String? = prefs.getString(alias, null)

    fun hasSecret(alias: String): Boolean = !getSecret(alias).isNullOrBlank()

    fun removeSecret(alias: String) {
        prefs.edit().remove(alias).apply()
    }

    fun masked(alias: String): String {
        val v = getSecret(alias) ?: return "Not set"
        if (v.length <= 8) return "••••••••"
        return v.take(4) + "••••••••" + v.takeLast(4)
    }
}
