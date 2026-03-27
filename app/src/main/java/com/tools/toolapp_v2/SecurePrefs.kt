package com.tools.toolapp_v2

import android.content.Context
import android.content.SharedPreferences
import android.security.keystore.KeyPermanentlyInvalidatedException
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import java.io.IOException
import java.security.GeneralSecurityException
import javax.crypto.AEADBadTagException

object SecurePrefs {
    private const val ENCRYPTED_PREFS_FILE = "secure_tokens_prefs"
    @Volatile private var cached: SharedPreferences? = null

    fun getEncryptedPrefs(context: Context): SharedPreferences {
        cached?.let { return it }
        return synchronized(this) {
            cached?.let { return it }
            val prefs = tryCreate(context.applicationContext)
            cached = prefs
            prefs
        }
    }

    private fun tryCreate(appContext: Context): SharedPreferences {
        return try {
            createEncryptedPrefs(appContext)
        } catch (e: Exception) {
            if (e is AEADBadTagException || e is GeneralSecurityException || e is IOException || e is KeyPermanentlyInvalidatedException) {
                appContext.deleteSharedPreferences(ENCRYPTED_PREFS_FILE)
                createEncryptedPrefs(appContext)
            } else {
                throw e
            }
        }
    }

    private fun createEncryptedPrefs(appContext: Context): SharedPreferences {
        val masterKey = MasterKey.Builder(appContext)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
        return EncryptedSharedPreferences.create(
            appContext,
            ENCRYPTED_PREFS_FILE,
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }
}
