package com.tcc.e2eeandroiddemo.model

import com.tcc.e2eeandroiddemo.crypto.EncryptedData
import javax.crypto.SecretKey

/**
 * Represents a receiver/user in the E2EE system.
 * Each user has their own key and receives a wrapped copy of the FEK.
 */
data class Receiver(
    val id: String,
    val name: String,
    val userKey: SecretKey? = null,           // The user's secret key
    val encryptedFek: EncryptedData? = null   // FEK encrypted with this user's key
)

/**
 * Represents a selected file before encryption.
 */
data class SelectedFile(
    val name: String,
    val size: Long,
    val mimeType: String,
    val bytes: ByteArray
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false
        other as SelectedFile
        return name == other.name && size == other.size && mimeType == other.mimeType
    }
    
    override fun hashCode(): Int {
        var result = name.hashCode()
        result = 31 * result + size.hashCode()
        result = 31 * result + mimeType.hashCode()
        return result
    }
    
    /**
     * Returns a human-readable file size.
     */
    fun formattedSize(): String {
        return when {
            size < 1024 -> "$size B"
            size < 1024 * 1024 -> "${size / 1024} KB"
            else -> "${size / (1024 * 1024)} MB"
        }
    }
    
    /**
     * Determines the file type for display.
     */
    fun fileType(): FileType {
        return when {
            mimeType.startsWith("image/") -> FileType.IMAGE
            mimeType == "application/pdf" -> FileType.PDF
            else -> FileType.OTHER
        }
    }
}

enum class FileType {
    IMAGE, PDF, OTHER
}

/**
 * Represents the encrypted file stored in the system.
 * Only ONE copy exists - shared across all receivers.
 */
data class EncryptedFile(
    val originalName: String,
    val originalMimeType: String,
    val encryptedData: EncryptedData
)

/**
 * Main state class for the E2EE demo.
 */
data class E2EEState(
    // Sender state
    val selectedFile: SelectedFile? = null,
    val encryptedFile: EncryptedFile? = null,
    val fileEncryptionKey: SecretKey? = null,
    
    // Receivers with their keys
    val receivers: List<Receiver> = listOf(
        Receiver(id = "1", name = "AbdulAziz"),
        Receiver(id = "2", name = "Abdulhadi"),
        Receiver(id = "3", name = "Raguram")
    ),
    
    // UI state
    val isEncrypting: Boolean = false,
    val isDecrypting: Boolean = false,
    val decryptingUserId: String? = null,
    val showKeysDialog: Boolean = false,
    val showUserKeyDialog: Receiver? = null,
    val errorMessage: String? = null,
    val successMessage: String? = null
) {
    /**
     * Checks if encryption has been performed.
     */
    val isEncrypted: Boolean
        get() = encryptedFile != null && fileEncryptionKey != null
    
    /**
     * Gets a receiver by ID.
     */
    fun getReceiver(id: String): Receiver? = receivers.find { it.id == id }
}

/**
 * Events that can be triggered in the UI.
 */
sealed class E2EEEvent {
    data class FileSelected(val file: SelectedFile) : E2EEEvent()
    data object EncryptFile : E2EEEvent()
    data object ShowKeysDialog : E2EEEvent()
    data object DismissKeysDialog : E2EEEvent()
    data class ShowUserKeyDialog(val receiver: Receiver) : E2EEEvent()
    data object DismissUserKeyDialog : E2EEEvent()
    data class DecryptForUser(val receiverId: String) : E2EEEvent()
    data object ClearError : E2EEEvent()
    data object ClearSuccess : E2EEEvent()
    data object Reset : E2EEEvent()
}

