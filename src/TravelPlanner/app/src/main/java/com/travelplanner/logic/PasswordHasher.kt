package com.travelplanner.logic

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

// NFR-14: passwords and security answers are stored only as salted PBKDF2 hashes.
// A hash can't be turned back into the password; to check a sign-in we hash what was typed
// with the same salt and compare the two hashes.
object PasswordHasher {

    private const val ITERATIONS = 20_000
    private const val KEY_BITS = 256

    fun newSalt(): String {
        val bytes = ByteArray(16)
        SecureRandom().nextBytes(bytes)
        return Base64.getEncoder().encodeToString(bytes)
    }

    fun hash(secret: String, salt: String): String {
        val spec = PBEKeySpec(secret.toCharArray(), Base64.getDecoder().decode(salt), ITERATIONS, KEY_BITS)
        val key = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        return Base64.getEncoder().encodeToString(key)
    }

    // Compares in constant time, so timing can't reveal how close a guess was.
    fun matches(secret: String, salt: String, expectedHash: String): Boolean =
        MessageDigest.isEqual(hash(secret, salt).toByteArray(), expectedHash.toByteArray())

    // Security answers ignore case and extra spaces: "Max " and "max" are the same answer.
    fun normalizeAnswer(answer: String): String = answer.trim().lowercase().replace(Regex("\\s+"), " ")
}
