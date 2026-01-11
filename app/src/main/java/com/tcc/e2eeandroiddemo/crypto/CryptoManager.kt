package com.tcc.e2eeandroiddemo.crypto

import android.util.Base64
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * CryptoManager handles all cryptographic operations for the E2EE POC.
 * 
 * ARCHITECTURE EXPLANATION:
 * ========================
 * 
 * WHY THE FILE IS ENCRYPTED ONLY ONCE:
 * - The file is encrypted with a randomly generated File Encryption Key (FEK)
 * - This FEK is then encrypted separately for each recipient using their User Key
 * - This approach is efficient: encrypt once, distribute keys to many
 * - In production systems (like Signal, WhatsApp), this is how group encryption works
 * 
 * WHY EACH USER HAS A DIFFERENT KEY:
 * - Each user has their own User Key (simulating their private key)
 * - The FEK is encrypted with each user's key, creating per-user "wrapped" keys
 * - This allows selective access control - you can revoke one user without affecting others
 * - Each user can only decrypt the FEK using their specific key
 * 
 * WHY THIS IS END-TO-END ENCRYPTED:
 * - The file is encrypted before leaving the sender's control
 * - Only recipients with the correct keys can decrypt
 * - In a real system, the server would never see the unencrypted file or FEK
 * - The server only stores: encrypted file + encrypted FEKs per user
 * 
 * KNOWN LIMITATIONS (POC):
 * - User keys are generated locally (in production: derived from user's password or stored in secure enclave)
 * - No key exchange protocol (in production: use Diffie-Hellman or similar)
 * - Screenshots and screen recording can still capture decrypted content
 * - External cameras can photograph the screen
 * - This is inherent to any client-side viewing solution
 */
object CryptoManager {
    
    private const val AES_ALGORITHM = "AES"
    private const val AES_GCM_TRANSFORMATION = "AES/GCM/NoPadding"
    private const val GCM_TAG_LENGTH = 128 // bits
    private const val GCM_IV_LENGTH = 12 // bytes
    private const val AES_KEY_SIZE = 256 // bits
    
    /**
     * Generates a random AES-256 key for file encryption (FEK).
     * This key will be used to encrypt the actual file content.
     */
    fun generateFileEncryptionKey(): SecretKey {
        val keyGenerator = KeyGenerator.getInstance(AES_ALGORITHM)
        keyGenerator.init(AES_KEY_SIZE, SecureRandom())
        return keyGenerator.generateKey()
    }
    
    /**
     * Generates a random AES-256 key for a user.
     * In production, this would be derived from user credentials or stored securely.
     */
    fun generateUserKey(): SecretKey {
        val keyGenerator = KeyGenerator.getInstance(AES_ALGORITHM)
        keyGenerator.init(AES_KEY_SIZE, SecureRandom())
        return keyGenerator.generateKey()
    }
    
    /**
     * Encrypts file content using the File Encryption Key (FEK).
     * Uses AES-GCM for authenticated encryption.
     * 
     * @param fileBytes The raw file content to encrypt
     * @param fek The File Encryption Key
     * @return EncryptedData containing IV + ciphertext
     */
    fun encryptFile(fileBytes: ByteArray, fek: SecretKey): EncryptedData {
        val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
        
        // Generate random IV for GCM mode
        val iv = ByteArray(GCM_IV_LENGTH)
        SecureRandom().nextBytes(iv)
        
        val gcmSpec = GCMParameterSpec(GCM_TAG_LENGTH, iv)
        cipher.init(Cipher.ENCRYPT_MODE, fek, gcmSpec)
        
        val encryptedBytes = cipher.doFinal(fileBytes)
        
        return EncryptedData(
            iv = iv,
            ciphertext = encryptedBytes
        )
    }
    
    /**
     * Decrypts file content using the File Encryption Key (FEK).
     * 
     * @param encryptedData The encrypted file data (IV + ciphertext)
     * @param fek The File Encryption Key
     * @return Decrypted file bytes
     */
    fun decryptFile(encryptedData: EncryptedData, fek: SecretKey): ByteArray {
        val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
        val gcmSpec = GCMParameterSpec(GCM_TAG_LENGTH, encryptedData.iv)
        cipher.init(Cipher.DECRYPT_MODE, fek, gcmSpec)
        return cipher.doFinal(encryptedData.ciphertext)
    }
    
    /**
     * Encrypts the FEK for a specific user using their User Key.
     * This creates a "wrapped" key that only that user can unwrap.
     * 
     * @param fek The File Encryption Key to wrap
     * @param userKey The user's key to wrap with
     * @return EncryptedData containing the wrapped FEK
     */
    fun encryptFekForUser(fek: SecretKey, userKey: SecretKey): EncryptedData {
        return encryptFile(fek.encoded, userKey)
    }
    
    /**
     * Decrypts (unwraps) the FEK using a user's key.
     * 
     * @param encryptedFek The wrapped FEK
     * @param userKey The user's key
     * @return The original File Encryption Key
     */
    fun decryptFekWithUserKey(encryptedFek: EncryptedData, userKey: SecretKey): SecretKey {
        val fekBytes = decryptFile(encryptedFek, userKey)
        return SecretKeySpec(fekBytes, AES_ALGORITHM)
    }
    
    /**
     * Converts a SecretKey to Base64 string for display purposes.
     */
    fun keyToBase64(key: SecretKey): String {
        return Base64.encodeToString(key.encoded, Base64.NO_WRAP)
    }
    
    /**
     * Converts EncryptedData to a displayable Base64 string.
     * Format: IV:Ciphertext (both Base64 encoded)
     */
    fun encryptedDataToBase64(data: EncryptedData): String {
        val ivBase64 = Base64.encodeToString(data.iv, Base64.NO_WRAP)
        val ciphertextBase64 = Base64.encodeToString(data.ciphertext, Base64.NO_WRAP)
        return "$ivBase64:$ciphertextBase64"
    }
    
    /**
     * Converts Base64 string back to EncryptedData.
     */
    fun base64ToEncryptedData(base64String: String): EncryptedData {
        val parts = base64String.split(":")
        require(parts.size == 2) { "Invalid encrypted data format" }
        return EncryptedData(
            iv = Base64.decode(parts[0], Base64.NO_WRAP),
            ciphertext = Base64.decode(parts[1], Base64.NO_WRAP)
        )
    }
}

/**
 * Data class holding encrypted data with its IV.
 * Both are needed for decryption.
 */
data class EncryptedData(
    val iv: ByteArray,
    val ciphertext: ByteArray
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false
        other as EncryptedData
        return iv.contentEquals(other.iv) && ciphertext.contentEquals(other.ciphertext)
    }
    
    override fun hashCode(): Int {
        var result = iv.contentHashCode()
        result = 31 * result + ciphertext.contentHashCode()
        return result
    }
}

