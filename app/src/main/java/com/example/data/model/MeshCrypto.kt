package com.example.data.model

import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * Offline AES-256-GCM encryption for private channel messages and PIN hashing.
 * Zero external servers or keystores required.
 */
object MeshCrypto {
    private const val GCM_TAG_BITS = 128
    private const val IV_LENGTH = 12

    fun hashPin(pin: String, salt: String = "voxmesh_scet_2026"): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val bytes = digest.digest("$salt:$pin".toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }

    private fun deriveKey(passkey: String): SecretKeySpec {
        val digest = MessageDigest.getInstance("SHA-256")
        val keyBytes = digest.digest("voxmesh-ch:$passkey".toByteArray(Charsets.UTF_8))
        return SecretKeySpec(keyBytes, "AES")
    }

    fun encrypt(plainText: String, passkey: String): String {
        if (passkey.isBlank()) return plainText
        return runCatching {
            val iv = ByteArray(IV_LENGTH)
            SecureRandom().nextBytes(iv)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, deriveKey(passkey), GCMParameterSpec(GCM_TAG_BITS, iv))
            val encrypted = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))
            val combined = ByteArray(iv.size + encrypted.size)
            System.arraycopy(iv, 0, combined, 0, iv.size)
            System.arraycopy(encrypted, 0, combined, iv.size, encrypted.size)
            "ENC:" + Base64.encodeToString(combined, Base64.NO_WRAP)
        }.getOrDefault(plainText)
    }

    fun decrypt(payload: String, passkey: String): String {
        if (!payload.startsWith("ENC:")) return payload
        if (passkey.isBlank()) return "[Encrypted message — set channel passkey]"
        return runCatching {
            val raw = Base64.decode(payload.removePrefix("ENC:"), Base64.NO_WRAP)
            if (raw.size <= IV_LENGTH) return "[Malformed ciphertext]"
            val iv = raw.copyOfRange(0, IV_LENGTH)
            val cipherBytes = raw.copyOfRange(IV_LENGTH, raw.size)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, deriveKey(passkey), GCMParameterSpec(GCM_TAG_BITS, iv))
            String(cipher.doFinal(cipherBytes), Charsets.UTF_8)
        }.getOrDefault("[Wrong passkey — unable to decrypt]")
    }

    fun scrambleAudio(pcm: ByteArray, length: Int, passkey: String) {
        if (passkey.isBlank()) return
        val key = deriveKey(passkey).encoded
        for (i in 0 until length) {
            pcm[i] = (pcm[i].toInt() xor key[i % key.size].toInt()).toByte()
        }
    }
}
