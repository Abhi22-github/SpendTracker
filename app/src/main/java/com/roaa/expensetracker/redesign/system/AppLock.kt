package com.roaa.expensetracker.redesign.system

import android.content.Context
import android.os.SystemClock
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.core.content.edit
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import java.security.KeyStore
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.KeyGenerator
import javax.crypto.Mac
import javax.crypto.SecretKey
import javax.inject.Inject
import javax.inject.Singleton

/**
 * App lock with a fingerprint or a 4-digit PIN. Its file is left out of Android's backup, because the
 * key that checks the PIN never leaves this phone.
 */
@Singleton
class AppLock @Inject constructor(@ApplicationContext context: Context) {
    private val store = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    val isOn = MutableStateFlow(store.contains(HASH))
    val isLocked = MutableStateFlow(isOn.value)
    private var leftAt = 0L

    fun setPin(pin: String) {
        val salt = ByteArray(SALT_BYTES).also { SecureRandom().nextBytes(it) }
        store.edit {
            putString(SALT, encode(salt))
            putString(HASH, encode(hash(pin, salt)))
            remove(WRONG)
            remove(WAIT_UNTIL)
        }
        isOn.value = true
        isLocked.value = false
    }

    fun turnOff() {
        store.edit(commit = true) { clear() }
        runCatching { keyStore().deleteEntry(KEY) }
        isOn.value = false
        isLocked.value = false
    }

    /** Seconds until another try is allowed. */
    fun secondsToWait(): Int {
        val left = store.getLong(WAIT_UNTIL, 0) - System.currentTimeMillis()
        // A clock that was moved back must not make the wait longer
        return (left.coerceAtMost(WAIT_MILLIS) / MILLIS + if (left > 0) 1 else 0).toInt().coerceAtLeast(0)
    }

    val triesLeft: Int get() = MAX_TRIES - store.getInt(WRONG, 0)

    /** Checks [pin] and counts wrong tries. After [MAX_TRIES] of them the next try has to wait. */
    fun check(pin: String): Boolean {
        if (secondsToWait() > 0) return false
        val salt = Base64.decode(store.getString(SALT, ""), Base64.NO_WRAP)
        val saved = Base64.decode(store.getString(HASH, ""), Base64.NO_WRAP)
        val isRight = MessageDigest.isEqual(saved, hash(pin, salt))
        val wrong = if (isRight) 0 else store.getInt(WRONG, 0) + 1
        store.edit(commit = true) {
            if (wrong >= MAX_TRIES) {
                putInt(WRONG, 0)
                putLong(WAIT_UNTIL, System.currentTimeMillis() + WAIT_MILLIS)
            } else putInt(WRONG, wrong)
        }
        return isRight
    }

    fun unlock() {
        store.edit { remove(WRONG); remove(WAIT_UNTIL) }
        isLocked.value = false
    }

    fun onBackground() {
        leftAt = SystemClock.elapsedRealtime()
    }

    fun onForeground() {
        if (isOn.value && leftAt > 0 && SystemClock.elapsedRealtime() - leftAt >= RELOCK_MILLIS) isLocked.value = true
    }

    private fun hash(pin: String, salt: ByteArray): ByteArray =
        Mac.getInstance(ALGORITHM).run { init(key()); update(salt); doFinal(pin.toByteArray()) }

    private fun keyStore() = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }

    private fun key(): SecretKey = keyStore().getKey(KEY, null) as SecretKey?
        ?: KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_HMAC_SHA256, ANDROID_KEYSTORE).run {
            init(KeyGenParameterSpec.Builder(KEY, KeyProperties.PURPOSE_SIGN).build())
            generateKey()
        }

    private fun encode(bytes: ByteArray) = Base64.encodeToString(bytes, Base64.NO_WRAP)

    companion object {
        /** Also named in backup_rules.xml and data_extraction_rules.xml. */
        const val FILE = "app_lock"
        const val PIN_LENGTH = 4
        const val MAX_TRIES = 5
        private const val WAIT_MILLIS = 30_000L
        private const val RELOCK_MILLIS = 60_000L
        private const val MILLIS = 1000
        private const val SALT_BYTES = 16
        private const val SALT = "salt"
        private const val HASH = "hash"
        private const val WRONG = "wrong"
        private const val WAIT_UNTIL = "wait_until"
        private const val KEY = "app_lock_pin"
        private const val ALGORITHM = "HmacSHA256"
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
    }
}
