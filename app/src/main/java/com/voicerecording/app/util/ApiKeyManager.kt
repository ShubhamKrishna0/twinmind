package com.voicerecording.app.util

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ApiKeyManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    
    private val masterKey = MasterKey.Builder(context)
        .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
        .build()
    
    private val encryptedPrefs = EncryptedSharedPreferences.create(
        context,
        "api_keys",
        masterKey,
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
    )
    
    fun saveOpenAIKey(key: String) {
        encryptedPrefs.edit().putString(KEY_OPENAI, key).apply()
    }
    
    fun getOpenAIKey(): String? {
        return encryptedPrefs.getString(KEY_OPENAI, null)
    }
    
    fun saveGeminiKey(key: String) {
        encryptedPrefs.edit().putString(KEY_GEMINI, key).apply()
    }
    
    fun getGeminiKey(): String? {
        return encryptedPrefs.getString(KEY_GEMINI, null)
    }
    
    fun hasOpenAIKey(): Boolean = !getOpenAIKey().isNullOrEmpty()
    
    fun hasGeminiKey(): Boolean = !getGeminiKey().isNullOrEmpty()
    
    companion object {
        private const val KEY_OPENAI = "openai_api_key"
        private const val KEY_GEMINI = "gemini_api_key"
    }
}
