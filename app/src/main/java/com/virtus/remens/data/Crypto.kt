package com.virtus.remens.data

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/** Cihaz içi şifreleme (Android Keystore AES-256-GCM) + parola tabanlı yedek şifreleme. */
object Crypto {
    private const val ALIAS = "remens_master_key"
    private const val TRANSFORM = "AES/GCM/NoPadding"
    private val BACKUP_MAGIC = "REMENS1".toByteArray()

    private fun deviceKey(): SecretKey {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (ks.getKey(ALIAS, null) as? SecretKey)?.let { return it }
        val gen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        gen.init(
            KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
        )
        return gen.generateKey()
    }

    fun encrypt(plain: ByteArray): ByteArray {
        val c = Cipher.getInstance(TRANSFORM)
        c.init(Cipher.ENCRYPT_MODE, deviceKey())
        return c.iv + c.doFinal(plain)
    }

    fun decrypt(data: ByteArray): ByteArray {
        val c = Cipher.getInstance(TRANSFORM)
        c.init(Cipher.DECRYPT_MODE, deviceKey(), GCMParameterSpec(128, data.copyOfRange(0, 12)))
        return c.doFinal(data, 12, data.size - 12)
    }

    private fun random(n: Int) = ByteArray(n).also { SecureRandom().nextBytes(it) }

    private fun pbkdf2(password: String, salt: ByteArray, iterations: Int = 120_000): ByteArray {
        val spec = PBEKeySpec(password.toCharArray(), salt, iterations, 256)
        return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
    }

    fun newSalt(): String = Base64.encodeToString(random(16), Base64.NO_WRAP)

    fun hashPin(pin: String, salt: String): String =
        Base64.encodeToString(pbkdf2(pin, Base64.decode(salt, Base64.NO_WRAP), 20_000), Base64.NO_WRAP)

    /** Yedek dosyası: MAGIC | salt(16) | iv(12) | şifreli veri */
    fun encryptWithPassword(plain: ByteArray, password: String): ByteArray {
        val salt = random(16)
        val key = SecretKeySpec(pbkdf2(password, salt), "AES")
        val c = Cipher.getInstance(TRANSFORM)
        c.init(Cipher.ENCRYPT_MODE, key)
        return BACKUP_MAGIC + salt + c.iv + c.doFinal(plain)
    }

    fun decryptWithPassword(data: ByteArray, password: String): ByteArray {
        val m = BACKUP_MAGIC.size
        require(data.size > m + 28 && data.copyOfRange(0, m).contentEquals(BACKUP_MAGIC)) { "Geçersiz yedek dosyası" }
        val salt = data.copyOfRange(m, m + 16)
        val iv = data.copyOfRange(m + 16, m + 28)
        val key = SecretKeySpec(pbkdf2(password, salt), "AES")
        val c = Cipher.getInstance(TRANSFORM)
        c.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv))
        return c.doFinal(data, m + 28, data.size - m - 28)
    }
}
