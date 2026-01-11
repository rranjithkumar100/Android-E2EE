package com.tcc.e2eeandroiddemo

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.tcc.e2eeandroiddemo.ui.E2EEScreen
import com.tcc.e2eeandroiddemo.ui.theme.E2EEAndroidDemoTheme

/**
 * Main entry point for the E2EE File Sharing POC.
 * 
 * This demo showcases:
 * - End-to-End Encryption of files
 * - Multi-recipient key management
 * - On-demand decryption
 * - Watermarked viewing
 * 
 * ARCHITECTURE OVERVIEW:
 * =====================
 * 
 * 1. SENDER WORKFLOW:
 *    - User selects a file (PDF/Image)
 *    - App generates a random File Encryption Key (FEK)
 *    - File is encrypted ONCE using AES-256-GCM
 *    - FEK is then encrypted separately for each recipient
 *    - Each recipient gets: their own User Key + encrypted FEK
 * 
 * 2. RECEIVER WORKFLOW:
 *    - User clicks "Decrypt"
 *    - App decrypts FEK using user's User Key
 *    - App decrypts file using decrypted FEK
 *    - File is displayed with watermark overlay
 *    - Temporary file is deleted when viewer closes
 * 
 * WHY THIS IS E2EE:
 * ================
 * - File is encrypted before "sending" (in this POC, before storage)
 * - Only designated recipients can decrypt
 * - In production, server would store encrypted file + encrypted FEKs
 * - Server never sees plaintext file or raw FEK
 * 
 * SECURITY MODEL:
 * ==============
 * - AES-256-GCM for symmetric encryption
 * - Random IV for each encryption operation
 * - Keys are generated using SecureRandom
 * - Temporary files are deleted after viewing
 * - FLAG_SECURE attempts to prevent screenshots
 * 
 * KNOWN LIMITATIONS (acknowledged for POC):
 * ========================================
 * - No key exchange protocol (keys generated locally)
 * - No key derivation from passwords (keys are random)
 * - Screenshots may still be possible on some devices
 * - Screen recording/external cameras cannot be prevented
 * - No revocation mechanism demonstrated
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            E2EEAndroidDemoTheme(dynamicColor = false) {
                E2EEScreen()
            }
        }
    }
}
