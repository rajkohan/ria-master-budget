package com.example.data.auth

import android.content.Context
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

object PasswordHashUtil {
    private const val ITERATIONS = 10000
    private const val KEY_LENGTH_BITS = 256

    fun generateSaltHex(): String {
        val salt = ByteArray(16)
        SecureRandom().nextBytes(salt)
        return salt.toHex()
    }

    fun hashPassword(password: String, saltHex: String): String {
        val saltBytes = hexToBytes(saltHex)
        val spec = PBEKeySpec(password.toCharArray(), saltBytes, ITERATIONS, KEY_LENGTH_BITS)
        return try {
            val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
            factory.generateSecret(spec).encoded.toHex()
        } catch (_: Exception) {
            val md = MessageDigest.getInstance("SHA-256")
            md.update(saltBytes)
            md.digest(password.toByteArray(Charsets.UTF_8)).toHex()
        } finally {
            spec.clearPassword()
        }
    }

    fun verifyPassword(password: String, saltHex: String, expectedHashHex: String): Boolean {
        val computed = hashPassword(password, saltHex)
        return MessageDigest.isEqual(
            computed.toByteArray(Charsets.UTF_8),
            expectedHashHex.toByteArray(Charsets.UTF_8)
        )
    }

    private fun ByteArray.toHex(): String = joinToString("") { "%02x".format(it) }

    private fun hexToBytes(hex: String): ByteArray {
        val clean = if (hex.length % 2 == 0) hex else "0$hex"
        return ByteArray(clean.length / 2) { i ->
            clean.substring(i * 2, i * 2 + 2).toInt(16).toByte()
        }
    }
}

class ProfileSessionPrefs(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("finansije_ria_session", Context.MODE_PRIVATE)

    fun getLastProfileId(uid: String): String? = prefs.getString("last_profile_$uid", null)

    fun setLastProfileId(uid: String, profileId: String?) {
        prefs.edit().apply {
            if (profileId == null) remove("last_profile_$uid")
            else putString("last_profile_$uid", profileId)
        }.apply()
    }

    fun isAutoQuickLoginEnabled(uid: String, profileId: String): Boolean =
        prefs.getBoolean("quick_login_${uid}_$profileId", false)

    fun setAutoQuickLoginEnabled(uid: String, profileId: String, enabled: Boolean) {
        prefs.edit().putBoolean("quick_login_${uid}_$profileId", enabled).apply()
    }
}
