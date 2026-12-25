package com.example.lockedindungeon.utils.nfc

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

private const val ANDROID_KEYSTORE = "AndroidKeyStore"
private const val KEY_ALIAS = "locked_in_dungeon_nfc_message_key"
private const val TRANSFORMATION = "AES/GCM/NoPadding"
private const val GCM_IV_LENGTH_BYTES = 12
private const val GCM_TAG_LENGTH_BITS = 128
private const val GCM_TAG_LENGTH_BYTES = GCM_TAG_LENGTH_BITS / 8

/**
 * Encrypts [plaintext] with an AndroidKeyStore AES-256-GCM key and packs `iv || ciphertext+tag`
 * into a single compact Base64 string suitable for an NDEF text record.
 */
fun encryptNfcMessage(plaintext: String): String {
    val cipher = Cipher.getInstance(TRANSFORMATION)
    cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
    val iv = cipher.iv
    val ciphertext = cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8))

    val combined = ByteArray(iv.size + ciphertext.size)
    System.arraycopy(iv, 0, combined, 0, iv.size)
    System.arraycopy(ciphertext, 0, combined, iv.size, ciphertext.size)
    return Base64.encodeToString(combined, Base64.NO_WRAP)
}

/**
 * Decrypts a payload previously created by [encryptNfcMessage].
 * Returns `null` when the payload is malformed, written by another device/app, or fails GCM auth.
 */
fun decryptNfcMessage(encoded: String): String? = runCatching {
    val key = getExistingKey() ?: return null
    val combined = Base64.decode(encoded.trim(), Base64.NO_WRAP)
    if (combined.size <= GCM_IV_LENGTH_BYTES + GCM_TAG_LENGTH_BYTES) return null

    val iv = combined.copyOfRange(0, GCM_IV_LENGTH_BYTES)
    val ciphertext = combined.copyOfRange(GCM_IV_LENGTH_BYTES, combined.size)

    val cipher = Cipher.getInstance(TRANSFORMATION)
    cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv))
    String(cipher.doFinal(ciphertext), Charsets.UTF_8)
}.getOrNull()

private fun getExistingKey(): SecretKey? {
    val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
    return keyStore.getKey(KEY_ALIAS, null) as? SecretKey
}

private fun getOrCreateKey(): SecretKey {
    getExistingKey()?.let { return it }

    val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
    val spec = KeyGenParameterSpec.Builder(
        KEY_ALIAS,
        KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
    )
        .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
        .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
        .setKeySize(256)
        .build()
    keyGenerator.init(spec)
    return keyGenerator.generateKey()
}
