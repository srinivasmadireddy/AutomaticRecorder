package com.autorecorder.app.security

import android.content.Context
import android.util.Base64
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec
import javax.inject.Inject
import javax.inject.Singleton

private val Context.securityDataStore: DataStore<Preferences> by preferencesDataStore(name = "security")

/**
 * Stores the app-lock PIN securely. The PIN itself is NEVER stored — only a
 * PBKDF2 hash with a per-install random salt. Verification re-derives the hash
 * and compares in constant time.
 */
@Singleton
class SecurityRepository @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private object Keys {
        val ENABLED = booleanPreferencesKey("lock_enabled")
        val HASH = stringPreferencesKey("pin_hash")
        val SALT = stringPreferencesKey("pin_salt")
        val RELOCK_BG = booleanPreferencesKey("relock_on_background")
    }

    /** True only when lock is enabled AND a PIN has actually been stored. */
    val isLockEnabled: Flow<Boolean> = context.securityDataStore.data.map { prefs ->
        (prefs[Keys.ENABLED] ?: false) && prefs[Keys.HASH] != null
    }

    val reLockOnBackground: Flow<Boolean> = context.securityDataStore.data.map { prefs ->
        prefs[Keys.RELOCK_BG] ?: false
    }

    suspend fun isPinSet(): Boolean =
        context.securityDataStore.data.first()[Keys.HASH] != null

    /** Set (or replace) the PIN and enable the lock. */
    suspend fun setPin(pin: String) {
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val hash = pbkdf2(pin, salt)
        context.securityDataStore.edit { prefs ->
            prefs[Keys.SALT] = Base64.encodeToString(salt, Base64.NO_WRAP)
            prefs[Keys.HASH] = Base64.encodeToString(hash, Base64.NO_WRAP)
            prefs[Keys.ENABLED] = true
        }
    }

    /** Constant-time verification of an entered PIN against the stored hash. */
    suspend fun verifyPin(pin: String): Boolean {
        val prefs = context.securityDataStore.data.first()
        val saltB64 = prefs[Keys.SALT] ?: return false
        val hashB64 = prefs[Keys.HASH] ?: return false
        val salt = Base64.decode(saltB64, Base64.NO_WRAP)
        val expected = Base64.decode(hashB64, Base64.NO_WRAP)
        val actual = pbkdf2(pin, salt)
        return MessageDigest.isEqual(expected, actual)
    }

    /** Verify the current PIN and, only if it matches, replace it with a new one. */
    suspend fun changePin(currentPin: String, newPin: String): Boolean {
        if (!verifyPin(currentPin)) return false
        setPin(newPin)
        return true
    }

    /** Disable the lock and wipe the stored hash/salt. */
    suspend fun disableLock() {
        context.securityDataStore.edit { prefs ->
            prefs.remove(Keys.ENABLED)
            prefs.remove(Keys.HASH)
            prefs.remove(Keys.SALT)
        }
    }

    suspend fun setReLockOnBackground(enabled: Boolean) {
        context.securityDataStore.edit { it[Keys.RELOCK_BG] = enabled }
    }

    private fun pbkdf2(pin: String, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(pin.toCharArray(), salt, ITERATIONS, KEY_LENGTH_BITS)
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        return factory.generateSecret(spec).encoded
    }

    companion object {
        private const val ITERATIONS = 120_000
        private const val KEY_LENGTH_BITS = 256
        const val PIN_LENGTH = 6
    }
}
