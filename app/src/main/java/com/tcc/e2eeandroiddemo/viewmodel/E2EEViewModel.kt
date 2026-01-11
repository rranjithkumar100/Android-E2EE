package com.tcc.e2eeandroiddemo.viewmodel

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tcc.e2eeandroiddemo.crypto.CryptoManager
import com.tcc.e2eeandroiddemo.crypto.EncryptedData
import com.tcc.e2eeandroiddemo.model.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import javax.crypto.SecretKey

/**
 * ViewModel for the E2EE Demo.
 * 
 * Manages:
 * - File selection and encryption
 * - Key generation and distribution
 * - Decryption for individual users
 * - Temporary file management for viewing
 */
class E2EEViewModel : ViewModel() {
    
    private val _state = MutableStateFlow(E2EEState())
    val state: StateFlow<E2EEState> = _state.asStateFlow()
    
    /**
     * Handles UI events.
     */
    fun onEvent(event: E2EEEvent) {
        when (event) {
            is E2EEEvent.FileSelected -> handleFileSelected(event.file)
            is E2EEEvent.EncryptFile -> handleEncryptFile()
            is E2EEEvent.ShowKeysDialog -> _state.update { it.copy(showKeysDialog = true) }
            is E2EEEvent.DismissKeysDialog -> _state.update { it.copy(showKeysDialog = false) }
            is E2EEEvent.ShowUserKeyDialog -> _state.update { it.copy(showUserKeyDialog = event.receiver) }
            is E2EEEvent.DismissUserKeyDialog -> _state.update { it.copy(showUserKeyDialog = null) }
            is E2EEEvent.DecryptForUser -> { /* Handled by decryptForUser method */ }
            is E2EEEvent.ClearError -> _state.update { it.copy(errorMessage = null) }
            is E2EEEvent.ClearSuccess -> _state.update { it.copy(successMessage = null) }
            is E2EEEvent.Reset -> resetState()
        }
    }
    
    private fun handleFileSelected(file: SelectedFile) {
        _state.update { 
            it.copy(
                selectedFile = file,
                // Clear previous encryption when new file is selected
                encryptedFile = null,
                fileEncryptionKey = null,
                receivers = it.receivers.map { r -> r.copy(userKey = null, encryptedFek = null) }
            )
        }
    }
    
    /**
     * Encrypts the selected file and generates keys for all receivers.
     * 
     * Process:
     * 1. Generate a random File Encryption Key (FEK)
     * 2. Encrypt the file content using FEK
     * 3. For each receiver, generate a User Key
     * 4. Encrypt the FEK separately for each user using their User Key
     */
    private fun handleEncryptFile() {
        val selectedFile = _state.value.selectedFile ?: return
        
        viewModelScope.launch {
            _state.update { it.copy(isEncrypting = true, errorMessage = null) }
            
            try {
                withContext(Dispatchers.Default) {
                    // Step 1: Generate File Encryption Key (FEK)
                    val fek = CryptoManager.generateFileEncryptionKey()
                    
                    // Step 2: Encrypt the file with FEK
                    val encryptedData = CryptoManager.encryptFile(selectedFile.bytes, fek)
                    val encryptedFile = EncryptedFile(
                        originalName = selectedFile.name,
                        originalMimeType = selectedFile.mimeType,
                        encryptedData = encryptedData
                    )
                    
                    // Step 3 & 4: For each receiver, generate user key and encrypt FEK
                    val updatedReceivers = _state.value.receivers.map { receiver ->
                        val userKey = CryptoManager.generateUserKey()
                        val encryptedFek = CryptoManager.encryptFekForUser(fek, userKey)
                        receiver.copy(userKey = userKey, encryptedFek = encryptedFek)
                    }
                    
                    _state.update { 
                        it.copy(
                            encryptedFile = encryptedFile,
                            fileEncryptionKey = fek,
                            receivers = updatedReceivers,
                            isEncrypting = false,
                            successMessage = "File encrypted successfully! Each receiver now has their own decryption key."
                        )
                    }
                }
            } catch (e: Exception) {
                _state.update { 
                    it.copy(
                        isEncrypting = false,
                        errorMessage = "Encryption failed: ${e.message}"
                    )
                }
            }
        }
    }
    
    /**
     * Decrypts the file for a specific user and saves it to a temporary location.
     * 
     * Process:
     * 1. Get the user's encrypted FEK and User Key
     * 2. Decrypt the FEK using the User Key
     * 3. Decrypt the file using the decrypted FEK
     * 4. Save to a temporary file (will be deleted after viewing)
     * 
     * @param context Android context for file operations
     * @param receiverId The ID of the receiver
     * @param onDecrypted Callback with the decrypted file path and mime type
     */
    fun decryptForUser(
        context: Context,
        receiverId: String,
        onDecrypted: (File, String) -> Unit
    ) {
        val currentState = _state.value
        val encryptedFile = currentState.encryptedFile ?: return
        val receiver = currentState.getReceiver(receiverId) ?: return
        val userKey = receiver.userKey ?: return
        val encryptedFek = receiver.encryptedFek ?: return
        
        viewModelScope.launch {
            _state.update { it.copy(isDecrypting = true, decryptingUserId = receiverId) }
            
            try {
                val decryptedBytes = withContext(Dispatchers.Default) {
                    // Step 1: Decrypt the FEK using user's key
                    val fek = CryptoManager.decryptFekWithUserKey(encryptedFek, userKey)
                    
                    // Step 2: Decrypt the file using the FEK
                    CryptoManager.decryptFile(encryptedFile.encryptedData, fek)
                }
                
                // Step 3: Save to temporary file (cache directory)
                val tempFile = withContext(Dispatchers.IO) {
                    val cacheDir = context.cacheDir
                    val tempFile = File(cacheDir, "temp_${System.currentTimeMillis()}_${encryptedFile.originalName}")
                    tempFile.writeBytes(decryptedBytes)
                    tempFile.deleteOnExit() // Mark for deletion when JVM exits
                    tempFile
                }
                
                _state.update { it.copy(isDecrypting = false, decryptingUserId = null) }
                onDecrypted(tempFile, encryptedFile.originalMimeType)
                
            } catch (e: Exception) {
                _state.update { 
                    it.copy(
                        isDecrypting = false,
                        decryptingUserId = null,
                        errorMessage = "Decryption failed: ${e.message}"
                    )
                }
            }
        }
    }
    
    /**
     * Reads a file from a content URI.
     */
    fun readFileFromUri(context: Context, uri: Uri): SelectedFile? {
        return try {
            val contentResolver = context.contentResolver
            val mimeType = contentResolver.getType(uri) ?: "application/octet-stream"
            
            // Get file name
            val cursor = contentResolver.query(uri, null, null, null, null)
            val name = cursor?.use {
                if (it.moveToFirst()) {
                    val nameIndex = it.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                    if (nameIndex >= 0) it.getString(nameIndex) else "unknown"
                } else "unknown"
            } ?: "unknown"
            
            // Read file bytes
            val bytes = contentResolver.openInputStream(uri)?.use { it.readBytes() }
                ?: throw Exception("Could not read file")
            
            SelectedFile(
                name = name,
                size = bytes.size.toLong(),
                mimeType = mimeType,
                bytes = bytes
            )
        } catch (e: Exception) {
            _state.update { it.copy(errorMessage = "Failed to read file: ${e.message}") }
            null
        }
    }
    
    /**
     * Gets the FEK as Base64 for display.
     */
    fun getFekBase64(): String? {
        return _state.value.fileEncryptionKey?.let { CryptoManager.keyToBase64(it) }
    }
    
    /**
     * Gets a user's key as Base64 for display.
     */
    fun getUserKeyBase64(receiverId: String): String? {
        return _state.value.getReceiver(receiverId)?.userKey?.let { CryptoManager.keyToBase64(it) }
    }
    
    /**
     * Gets a user's encrypted FEK as Base64 for display.
     */
    fun getEncryptedFekBase64(receiverId: String): String? {
        return _state.value.getReceiver(receiverId)?.encryptedFek?.let { 
            CryptoManager.encryptedDataToBase64(it) 
        }
    }
    
    private fun resetState() {
        _state.value = E2EEState()
    }
    
    /**
     * Deletes a temporary file after viewing.
     */
    fun deleteTempFile(file: File) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                if (file.exists()) {
                    file.delete()
                }
            } catch (e: Exception) {
                // Ignore deletion errors
            }
        }
    }
}

