# 🔐 End-to-End Encrypted File Sharing - Android POC

A **proof-of-concept** Android application demonstrating end-to-end encryption (E2EE) for secure file sharing with multiple recipients. This app showcases real cryptographic operations, multi-recipient key management, and secure document viewing with watermarks.

---

## 📋 Table of Contents

- [Overview](#overview)
- [Key Features](#key-features)
- [Architecture](#architecture)
- [Encryption Flow](#encryption-flow)
- [Decryption Flow](#decryption-flow)
- [Cryptographic Details](#cryptographic-details)
- [Key Management](#key-management)
- [Security Model](#security-model)
- [Project Structure](#project-structure)
- [How to Build & Run](#how-to-build--run)
- [Known Limitations](#known-limitations)
- [FAQ](#faq)

---

## Overview

This POC demonstrates a secure file sharing system where:

- **One file** is encrypted **once**
- **Multiple receivers** each get their own decryption key
- **File is NOT duplicated** - same encrypted file for all users
- **Decryption happens on-demand** with watermarked viewing
- **Real cryptography** - no fake encryption

```
┌─────────────────────────────────────────────────────────────────┐
│                    E2EE File Sharing Model                      │
├─────────────────────────────────────────────────────────────────┤
│                                                                 │
│   SENDER                          RECEIVERS                     │
│   ┌──────┐                   ┌──────────────────┐              │
│   │ File │──── Encrypt ────▶│  Encrypted File  │              │
│   └──────┘     (once)        │   (ONE copy)     │              │
│                              └────────┬─────────┘              │
│                                       │                         │
│                    ┌──────────────────┼──────────────────┐     │
│                    │                  │                  │     │
│                    ▼                  ▼                  ▼     │
│              ┌──────────┐      ┌──────────┐      ┌──────────┐ │
│              │AbdulAziz │      │Abdulhadi │      │ Raguram  │ │
│              │ (Key 1)  │      │ (Key 2)  │      │ (Key 3)  │ │
│              └──────────┘      └──────────┘      └──────────┘ │
│                                                                 │
└─────────────────────────────────────────────────────────────────┘
```

---

## Key Features

| Feature | Description |
|---------|-------------|
| 🔒 **Real AES-256-GCM Encryption** | Industry-standard authenticated encryption |
| 👥 **Multi-Recipient Support** | 3 users with individual decryption keys |
| 📄 **PDF & Image Support** | View encrypted PDFs and images |
| 🏷️ **Watermarked Viewing** | User name + timestamp on decrypted content |
| 🗑️ **Temporary Decryption** | Decrypted files deleted after viewing |
| 🔑 **Key Transparency** | View all keys for educational purposes |

---

## Architecture

### High-Level Architecture

```
┌─────────────────────────────────────────────────────────────────────────┐
│                              ANDROID APP                                │
├─────────────────────────────────────────────────────────────────────────┤
│                                                                         │
│  ┌─────────────────┐    ┌─────────────────┐    ┌─────────────────┐    │
│  │   UI Layer      │    │  ViewModel      │    │  Crypto Layer   │    │
│  │                 │    │                 │    │                 │    │
│  │  • E2EEScreen   │◄──▶│  E2EEViewModel  │◄──▶│  CryptoManager  │    │
│  │  • Dialogs      │    │                 │    │                 │    │
│  │  • FileViewer   │    │  • State Mgmt   │    │  • AES-256-GCM  │    │
│  │                 │    │  • File I/O     │    │  • Key Gen      │    │
│  └─────────────────┘    └─────────────────┘    └─────────────────┘    │
│                                                                         │
│  ┌─────────────────┐    ┌─────────────────┐                            │
│  │   Data Models   │    │   File Storage  │                            │
│  │                 │    │                 │                            │
│  │  • Receiver     │    │  • Cache Dir    │                            │
│  │  • SelectedFile │    │  • Temp Files   │                            │
│  │  • E2EEState    │    │                 │                            │
│  └─────────────────┘    └─────────────────┘                            │
│                                                                         │
└─────────────────────────────────────────────────────────────────────────┘
```

### Component Diagram

```
┌──────────────────────────────────────────────────────────────────┐
│                         MainActivity                              │
│                              │                                    │
│                              ▼                                    │
│                      ┌───────────────┐                           │
│                      │  E2EEScreen   │                           │
│                      │  (Composable) │                           │
│                      └───────┬───────┘                           │
│                              │                                    │
│              ┌───────────────┼───────────────┐                   │
│              │               │               │                   │
│              ▼               ▼               ▼                   │
│      ┌─────────────┐ ┌─────────────┐ ┌─────────────────┐        │
│      │ SenderCard  │ │ReceiversCard│ │ FileViewerActivity│       │
│      └─────────────┘ └─────────────┘ └─────────────────┘        │
│                              │                                    │
│                              ▼                                    │
│                      ┌───────────────┐                           │
│                      │ E2EEViewModel │                           │
│                      └───────┬───────┘                           │
│                              │                                    │
│                              ▼                                    │
│                      ┌───────────────┐                           │
│                      │ CryptoManager │                           │
│                      └───────────────┘                           │
└──────────────────────────────────────────────────────────────────┘
```

---

## Encryption Flow

### Step-by-Step Encryption Process

```
┌─────────────────────────────────────────────────────────────────────────┐
│                        ENCRYPTION FLOW                                   │
└─────────────────────────────────────────────────────────────────────────┘

Step 1: User Selects File
─────────────────────────
┌──────────────┐
│  User picks  │
│  PDF/Image   │
└──────┬───────┘
       │
       ▼
┌──────────────┐
│ File loaded  │
│ into memory  │
│ (raw bytes)  │
└──────┬───────┘
       │
       ▼
Step 2: Generate File Encryption Key (FEK)
──────────────────────────────────────────
┌────────────────────────────────────────┐
│     KeyGenerator.getInstance("AES")    │
│     keyGenerator.init(256, SecureRandom)│
│                   │                     │
│                   ▼                     │
│          ┌───────────────┐             │
│          │  FEK (256-bit)│             │
│          │  Random Key   │             │
│          └───────────────┘             │
└────────────────────────────────────────┘
       │
       ▼
Step 3: Encrypt File with FEK
─────────────────────────────
┌────────────────────────────────────────────────────────────┐
│                                                            │
│  ┌────────────┐    AES-256-GCM     ┌──────────────────┐  │
│  │ Raw File   │ ─────────────────▶ │  Encrypted File  │  │
│  │ (bytes)    │    + Random IV     │  (IV + Ciphertext)│  │
│  └────────────┘                    └──────────────────┘  │
│                                                            │
│  Cipher: AES/GCM/NoPadding                                │
│  IV Length: 12 bytes (96 bits)                            │
│  Tag Length: 128 bits                                     │
│                                                            │
└────────────────────────────────────────────────────────────┘
       │
       ▼
Step 4: Generate User Keys
──────────────────────────
┌────────────────────────────────────────────────────────────┐
│                                                            │
│  For each receiver (AbdulAziz, Abdulhadi, Raguram):       │
│                                                            │
│  ┌─────────────────────────────────────────────────────┐  │
│  │ UserKey = KeyGenerator.generateKey()                 │  │
│  │ (256-bit AES key from SecureRandom)                  │  │
│  └─────────────────────────────────────────────────────┘  │
│                                                            │
│  Result:                                                   │
│  • UserKey_AbdulAziz  (256-bit)                           │
│  • UserKey_Abdulhadi  (256-bit)                           │
│  • UserKey_Raguram    (256-bit)                           │
│                                                            │
└────────────────────────────────────────────────────────────┘
       │
       ▼
Step 5: Encrypt FEK for Each User
─────────────────────────────────
┌────────────────────────────────────────────────────────────┐
│                                                            │
│  For each user, encrypt the FEK with their UserKey:       │
│                                                            │
│  ┌─────────┐                      ┌───────────────────┐   │
│  │   FEK   │ ──AES-256-GCM──────▶│ EncryptedFEK_User │   │
│  │(256-bit)│   + UserKey          │  (IV + Ciphertext) │   │
│  └─────────┘                      └───────────────────┘   │
│                                                            │
│  Result:                                                   │
│  • EncryptedFEK for AbdulAziz (encrypted with his key)   │
│  • EncryptedFEK for Abdulhadi (encrypted with his key)   │
│  • EncryptedFEK for Raguram   (encrypted with his key)   │
│                                                            │
└────────────────────────────────────────────────────────────┘
       │
       ▼
Step 6: Final State
───────────────────
┌────────────────────────────────────────────────────────────┐
│                                                            │
│  STORED DATA:                                              │
│  ┌──────────────────────────────────────────────────────┐ │
│  │ • Encrypted File (ONE copy)                          │ │
│  │ • FEK (in memory for demo - would NOT be stored     │ │
│  │       in production)                                 │ │
│  │ • For each user:                                     │ │
│  │   - UserKey (their secret)                          │ │
│  │   - EncryptedFEK (FEK wrapped with their key)       │ │
│  └──────────────────────────────────────────────────────┘ │
│                                                            │
└────────────────────────────────────────────────────────────┘
```

### Encryption Code Flow

```kotlin
// Step 1: Generate FEK
val fek = CryptoManager.generateFileEncryptionKey()
// → 256-bit random AES key

// Step 2: Encrypt file
val encryptedData = CryptoManager.encryptFile(fileBytes, fek)
// → Returns: EncryptedData(iv, ciphertext)

// Step 3: For each user
for (receiver in receivers) {
    // Generate user's key
    val userKey = CryptoManager.generateUserKey()
    
    // Encrypt FEK with user's key
    val encryptedFek = CryptoManager.encryptFekForUser(fek, userKey)
    
    // Store: userKey + encryptedFek for this user
}
```

---

## Decryption Flow

### Step-by-Step Decryption Process

```
┌─────────────────────────────────────────────────────────────────────────┐
│                        DECRYPTION FLOW                                   │
└─────────────────────────────────────────────────────────────────────────┘

Step 1: User Clicks "Decrypt"
─────────────────────────────
┌────────────────────────────────────────────────────────────┐
│                                                            │
│  User: AbdulAziz clicks "Decrypt File"                    │
│                                                            │
│  Available to this user:                                   │
│  • EncryptedFile (shared with all users)                  │
│  • UserKey_AbdulAziz (his secret key)                     │
│  • EncryptedFEK_AbdulAziz (FEK encrypted for him)         │
│                                                            │
└────────────────────────────────────────────────────────────┘
       │
       ▼
Step 2: Decrypt FEK Using User's Key
────────────────────────────────────
┌────────────────────────────────────────────────────────────┐
│                                                            │
│  ┌───────────────────┐                   ┌─────────────┐  │
│  │EncryptedFEK_User  │ ──AES-256-GCM───▶│     FEK     │  │
│  │(IV + Ciphertext)  │   + UserKey       │  (256-bit)  │  │
│  └───────────────────┘                   └─────────────┘  │
│                                                            │
│  Code:                                                     │
│  val fek = CryptoManager.decryptFekWithUserKey(           │
│      encryptedFek,                                         │
│      userKey                                               │
│  )                                                         │
│                                                            │
└────────────────────────────────────────────────────────────┘
       │
       ▼
Step 3: Decrypt File Using FEK
──────────────────────────────
┌────────────────────────────────────────────────────────────┐
│                                                            │
│  ┌──────────────────┐                   ┌──────────────┐  │
│  │  Encrypted File  │ ──AES-256-GCM───▶│  Raw File    │  │
│  │ (IV + Ciphertext)│   + FEK           │  (bytes)     │  │
│  └──────────────────┘                   └──────────────┘  │
│                                                            │
│  Code:                                                     │
│  val decryptedBytes = CryptoManager.decryptFile(          │
│      encryptedFile.encryptedData,                          │
│      fek                                                   │
│  )                                                         │
│                                                            │
└────────────────────────────────────────────────────────────┘
       │
       ▼
Step 4: Save to Temporary File
──────────────────────────────
┌────────────────────────────────────────────────────────────┐
│                                                            │
│  val tempFile = File(                                      │
│      context.cacheDir,                                     │
│      "temp_${timestamp}_${filename}"                       │
│  )                                                         │
│  tempFile.writeBytes(decryptedBytes)                       │
│  tempFile.deleteOnExit()  // Mark for auto-deletion       │
│                                                            │
│  Location: /data/data/com.tcc.e2eeandroiddemo/cache/      │
│                                                            │
└────────────────────────────────────────────────────────────┘
       │
       ▼
Step 5: Display with Watermark
──────────────────────────────
┌────────────────────────────────────────────────────────────┐
│                                                            │
│  FileViewerActivity opens with:                            │
│                                                            │
│  ┌──────────────────────────────────────────────────────┐ │
│  │                                                      │ │
│  │    ╔═══════════════════════════════════════════╗    │ │
│  │    ║                                           ║    │ │
│  │    ║  CONFIDENTIAL   CONFIDENTIAL   CONFID...  ║    │ │
│  │    ║     Viewed by: AbdulAziz                  ║    │ │
│  │    ║     2025-01-08 14:30:45                   ║    │ │
│  │    ║                                           ║    │ │
│  │    ║         [DOCUMENT CONTENT]                ║    │ │
│  │    ║                                           ║    │ │
│  │    ║  CONFIDENTIAL   CONFIDENTIAL   CONFID...  ║    │ │
│  │    ║                                           ║    │ │
│  │    ╚═══════════════════════════════════════════╝    │ │
│  │                                                      │ │
│  │  ┌─────────────────────────┐                        │ │
│  │  │ CONFIDENTIAL            │ ◄── Corner badge       │ │
│  │  │ Viewed by: AbdulAziz    │                        │ │
│  │  │ 2025-01-08 14:30:45     │                        │ │
│  │  └─────────────────────────┘                        │ │
│  └──────────────────────────────────────────────────────┘ │
│                                                            │
└────────────────────────────────────────────────────────────┘
       │
       ▼
Step 6: Cleanup on Close
────────────────────────
┌────────────────────────────────────────────────────────────┐
│                                                            │
│  When FileViewerActivity is destroyed:                     │
│                                                            │
│  override fun onDestroy() {                                │
│      tempFilePath?.let { path ->                           │
│          File(path).delete()  // ← Permanent deletion     │
│      }                                                     │
│  }                                                         │
│                                                            │
│  Result: Decrypted file exists ONLY during viewing        │
│                                                            │
└────────────────────────────────────────────────────────────┘
```

---

## Cryptographic Details

### Algorithm: AES-256-GCM

| Parameter | Value | Description |
|-----------|-------|-------------|
| **Algorithm** | AES (Advanced Encryption Standard) | Symmetric block cipher |
| **Mode** | GCM (Galois/Counter Mode) | Authenticated encryption mode |
| **Key Size** | 256 bits | Maximum AES key size |
| **IV Size** | 96 bits (12 bytes) | Recommended for GCM |
| **Tag Size** | 128 bits | Authentication tag |
| **Padding** | NoPadding | GCM doesn't require padding |

### Why AES-256-GCM?

```
┌─────────────────────────────────────────────────────────────────────────┐
│                     AES-GCM Benefits                                     │
├─────────────────────────────────────────────────────────────────────────┤
│                                                                         │
│  1. AUTHENTICATED ENCRYPTION (AEAD)                                     │
│     ─────────────────────────────                                       │
│     • Provides both confidentiality AND integrity                       │
│     • Detects tampering automatically                                   │
│     • No need for separate HMAC                                         │
│                                                                         │
│  2. PERFORMANCE                                                         │
│     ───────────                                                         │
│     • Hardware acceleration on modern devices (AES-NI)                  │
│     • Parallelizable encryption/decryption                              │
│     • Single pass for encryption + authentication                       │
│                                                                         │
│  3. SECURITY                                                            │
│     ────────                                                            │
│     • NIST approved                                                     │
│     • Widely used (TLS 1.3, Signal, WhatsApp)                          │
│     • No known practical attacks on AES-256                             │
│                                                                         │
│  4. IV HANDLING                                                         │
│     ───────────                                                         │
│     • 96-bit IV is sufficient for random generation                     │
│     • IV doesn't need to be secret, just unique                         │
│                                                                         │
└─────────────────────────────────────────────────────────────────────────┘
```

### Encryption Structure

```
┌─────────────────────────────────────────────────────────────────────────┐
│                    ENCRYPTED DATA FORMAT                                 │
├─────────────────────────────────────────────────────────────────────────┤
│                                                                         │
│  ┌─────────────┬────────────────────────────────────────────────────┐  │
│  │     IV      │              CIPHERTEXT + AUTH TAG                 │  │
│  │  (12 bytes) │                                                    │  │
│  └─────────────┴────────────────────────────────────────────────────┘  │
│                                                                         │
│  The EncryptedData class stores:                                        │
│  data class EncryptedData(                                              │
│      val iv: ByteArray,        // 12 bytes, randomly generated         │
│      val ciphertext: ByteArray // Encrypted data + 16-byte auth tag    │
│  )                                                                      │
│                                                                         │
└─────────────────────────────────────────────────────────────────────────┘
```

### Key Generation

```kotlin
// Using Android's built-in cryptographic APIs
// (backed by OpenSSL/BoringSSL)

fun generateFileEncryptionKey(): SecretKey {
    val keyGenerator = KeyGenerator.getInstance("AES")
    keyGenerator.init(
        256,            // Key size in bits
        SecureRandom()  // Cryptographically secure RNG
    )
    return keyGenerator.generateKey()
}
```

### SecureRandom

```
┌─────────────────────────────────────────────────────────────────────────┐
│                    SECURE RANDOM NUMBER GENERATION                       │
├─────────────────────────────────────────────────────────────────────────┤
│                                                                         │
│  Android's SecureRandom sources:                                        │
│                                                                         │
│  ┌────────────────────────────────────────────────────────────────────┐ │
│  │  /dev/urandom  ──▶  Kernel entropy pool ──▶  SecureRandom         │ │
│  └────────────────────────────────────────────────────────────────────┘ │
│                                                                         │
│  Entropy sources on Android:                                            │
│  • Hardware random number generator (if available)                      │
│  • Device sensor data                                                   │
│  • Network timing                                                       │
│  • User input timing                                                    │
│                                                                         │
└─────────────────────────────────────────────────────────────────────────┘
```

---

## Key Management

### Key Hierarchy

```
┌─────────────────────────────────────────────────────────────────────────┐
│                         KEY HIERARCHY                                    │
├─────────────────────────────────────────────────────────────────────────┤
│                                                                         │
│                    ┌─────────────────────────┐                          │
│                    │  File Encryption Key    │  ◄── Encrypts file       │
│                    │        (FEK)            │      content             │
│                    │      256-bit AES        │                          │
│                    └───────────┬─────────────┘                          │
│                                │                                         │
│            ┌───────────────────┼───────────────────┐                    │
│            │                   │                   │                    │
│            ▼                   ▼                   ▼                    │
│   ┌─────────────────┐ ┌─────────────────┐ ┌─────────────────┐          │
│   │  User Key 1     │ │  User Key 2     │ │  User Key 3     │          │
│   │  (AbdulAziz)    │ │  (Abdulhadi)    │ │  (Raguram)      │          │
│   │  256-bit AES    │ │  256-bit AES    │ │  256-bit AES    │          │
│   └────────┬────────┘ └────────┬────────┘ └────────┬────────┘          │
│            │                   │                   │                    │
│            ▼                   ▼                   ▼                    │
│   ┌─────────────────┐ ┌─────────────────┐ ┌─────────────────┐          │
│   │ Encrypted FEK   │ │ Encrypted FEK   │ │ Encrypted FEK   │          │
│   │ for AbdulAziz   │ │ for Abdulhadi   │ │ for Raguram     │          │
│   │ (wrapped key)   │ │ (wrapped key)   │ │ (wrapped key)   │          │
│   └─────────────────┘ └─────────────────┘ └─────────────────┘          │
│                                                                         │
│   This is called "Key Wrapping" or "Key Encapsulation"                 │
│                                                                         │
└─────────────────────────────────────────────────────────────────────────┘
```

### Why This Key Structure?

```
┌─────────────────────────────────────────────────────────────────────────┐
│              BENEFITS OF KEY WRAPPING ARCHITECTURE                       │
├─────────────────────────────────────────────────────────────────────────┤
│                                                                         │
│  1. EFFICIENCY                                                          │
│     ──────────                                                          │
│     • File encrypted only ONCE (regardless of number of recipients)    │
│     • Only small FEK (32 bytes) wrapped per user, not entire file      │
│     • Adding new recipients = wrapping FEK with new key                │
│                                                                         │
│     Example:                                                            │
│     • 100 MB file + 1000 users                                         │
│     • Without wrapping: 100 GB of encrypted copies                     │
│     • With wrapping: 100 MB file + 32 KB of wrapped keys               │
│                                                                         │
│  2. REVOCATION                                                          │
│     ──────────                                                          │
│     • To revoke access: delete user's wrapped FEK                      │
│     • Other users unaffected                                           │
│     • No need to re-encrypt file                                       │
│                                                                         │
│  3. KEY ISOLATION                                                       │
│     ─────────────                                                       │
│     • Each user's key is independent                                   │
│     • Compromising one user doesn't reveal FEK directly                │
│     • Users cannot derive each other's keys                            │
│                                                                         │
│  4. AUDITABILITY                                                        │
│     ────────────                                                        │
│     • Track which users have access                                    │
│     • Log decryption events per user                                   │
│                                                                         │
└─────────────────────────────────────────────────────────────────────────┘
```

### Key Exchange (POC vs Production)

```
┌─────────────────────────────────────────────────────────────────────────┐
│                    KEY EXCHANGE COMPARISON                               │
├────────────────────────────────┬────────────────────────────────────────┤
│         THIS POC               │         PRODUCTION SYSTEM              │
├────────────────────────────────┼────────────────────────────────────────┤
│                                │                                        │
│  Keys generated locally        │  Asymmetric key pairs per user        │
│  on single device              │  (RSA or ECDH)                         │
│                                │                                        │
│  ┌──────────────────────┐     │  ┌──────────────────────────────────┐ │
│  │ All keys in memory   │     │  │ Public keys on server            │ │
│  │ (demonstration only) │     │  │ Private keys on user devices     │ │
│  └──────────────────────┘     │  └──────────────────────────────────┘ │
│                                │                                        │
│  No key exchange protocol      │  Key exchange via:                    │
│                                │  • X3DH (Signal Protocol)             │
│                                │  • ECDH (Elliptic Curve DH)           │
│                                │                                        │
│  UserKeys are symmetric        │  FEK wrapped with user's PUBLIC key  │
│  (AES-256)                     │  (RSA-OAEP or ECIES)                   │
│                                │                                        │
└────────────────────────────────┴────────────────────────────────────────┘
```

### Production Key Exchange Flow (Reference)

```
┌─────────────────────────────────────────────────────────────────────────┐
│             PRODUCTION E2EE KEY EXCHANGE (For Reference)                │
├─────────────────────────────────────────────────────────────────────────┤
│                                                                         │
│  SETUP PHASE (One-time per user):                                       │
│  ───────────────────────────────                                        │
│                                                                         │
│  User Device                           Server                           │
│  ┌─────────────┐                      ┌─────────────┐                  │
│  │ Generate    │                      │             │                  │
│  │ Key Pair:   │   Upload Public Key  │  Store      │                  │
│  │ • Private   │ ────────────────────▶│  Public Key │                  │
│  │ • Public    │                      │             │                  │
│  └─────────────┘                      └─────────────┘                  │
│                                                                         │
│  ENCRYPTION PHASE:                                                      │
│  ─────────────────                                                      │
│                                                                         │
│  Sender                                Server           Recipient       │
│  ┌─────────────┐                      ┌─────────┐     ┌─────────────┐  │
│  │ 1. Get      │  Fetch Public Key    │         │     │             │  │
│  │    Recipient│ ◀────────────────────│ Public  │     │             │  │
│  │    Pub Key  │                      │  Keys   │     │             │  │
│  ├─────────────┤                      │         │     │             │  │
│  │ 2. Generate │                      │         │     │             │  │
│  │    FEK      │                      │         │     │             │  │
│  ├─────────────┤                      │         │     │             │  │
│  │ 3. Encrypt  │                      │         │     │             │  │
│  │    File+FEK │                      │         │     │             │  │
│  ├─────────────┤                      │         │     │             │  │
│  │ 4. Wrap FEK │  Upload Encrypted    │         │     │             │  │
│  │    with Pub │ ────────────────────▶│ Stores  │────▶│ Downloads   │  │
│  │    Key      │                      │         │     │             │  │
│  └─────────────┘                      └─────────┘     └─────────────┘  │
│                                                                         │
│  DECRYPTION PHASE:                                                      │
│  ─────────────────                                                      │
│                                                                         │
│  Recipient uses PRIVATE key to unwrap FEK, then decrypt file           │
│                                                                         │
└─────────────────────────────────────────────────────────────────────────┘
```

---

## Security Model

### What This POC Demonstrates

```
┌─────────────────────────────────────────────────────────────────────────┐
│                     SECURITY PROPERTIES DEMONSTRATED                     │
├─────────────────────────────────────────────────────────────────────────┤
│                                                                         │
│  ✅ CONFIDENTIALITY                                                     │
│     • File content encrypted with AES-256-GCM                          │
│     • Cannot read without correct key                                  │
│                                                                         │
│  ✅ INTEGRITY                                                           │
│     • GCM mode provides authentication                                 │
│     • Tampering detected automatically                                 │
│                                                                         │
│  ✅ ACCESS CONTROL                                                      │
│     • Only designated users can decrypt                                │
│     • Each user needs their specific key                               │
│                                                                         │
│  ✅ ACCOUNTABILITY                                                      │
│     • Watermark shows who viewed                                       │
│     • Timestamp for audit trail                                        │
│                                                                         │
│  ✅ TEMPORARY ACCESS                                                    │
│     • Decrypted file deleted after viewing                             │
│     • No persistent plaintext storage                                  │
│                                                                         │
└─────────────────────────────────────────────────────────────────────────┘
```

### Security Measures

```
┌─────────────────────────────────────────────────────────────────────────┐
│                       SECURITY MEASURES                                  │
├─────────────────────────────────────────────────────────────────────────┤
│                                                                         │
│  1. SCREENSHOT PREVENTION (Best Effort)                                 │
│     ───────────────────────────────────                                 │
│     window.setFlags(                                                    │
│         WindowManager.LayoutParams.FLAG_SECURE,                         │
│         WindowManager.LayoutParams.FLAG_SECURE                          │
│     )                                                                   │
│     Note: May not work on all devices/ROMs                             │
│                                                                         │
│  2. TEMPORARY FILE CLEANUP                                              │
│     ────────────────────────                                            │
│     • Files created in app's private cache directory                   │
│     • Marked with deleteOnExit()                                       │
│     • Explicitly deleted in onDestroy()                                │
│                                                                         │
│  3. MEMORY HANDLING                                                     │
│     ───────────────                                                     │
│     • Keys stored in SecretKey objects (backed by byte arrays)         │
│     • Decrypted bytes processed in memory                              │
│     • Garbage collection handles cleanup                               │
│                                                                         │
│  4. WATERMARKING                                                        │
│     ───────────                                                         │
│     • Visual deterrent against sharing                                 │
│     • Tracks who viewed what and when                                  │
│                                                                         │
└─────────────────────────────────────────────────────────────────────────┘
```

### Known Limitations

```
┌─────────────────────────────────────────────────────────────────────────┐
│                       KNOWN LIMITATIONS                                  │
├─────────────────────────────────────────────────────────────────────────┤
│                                                                         │
│  ⚠️  CANNOT PREVENT:                                                    │
│                                                                         │
│  1. Screenshots on rooted/modified devices                              │
│     • FLAG_SECURE can be bypassed                                      │
│                                                                         │
│  2. External cameras photographing screen                               │
│     • Physical security limitation                                     │
│                                                                         │
│  3. Screen recording on some devices                                    │
│     • Some ROMs ignore FLAG_SECURE                                     │
│                                                                         │
│  4. Memory dumps on rooted devices                                      │
│     • Decrypted data exists in RAM during viewing                      │
│                                                                         │
│  ⚠️  POC LIMITATIONS (vs Production):                                   │
│                                                                         │
│  1. No secure key storage (Android Keystore)                           │
│  2. No key derivation from passwords                                   │
│  3. No asymmetric cryptography for key exchange                        │
│  4. No secure enclave usage                                            │
│  5. No remote attestation                                              │
│  6. No certificate pinning                                             │
│                                                                         │
│  These are acknowledged trade-offs for a demonstration POC             │
│                                                                         │
└─────────────────────────────────────────────────────────────────────────┘
```

---

## Project Structure

```
app/src/main/java/com/tcc/e2eeandroiddemo/
│
├── MainActivity.kt                 # App entry point
│
├── FileViewerActivity.kt           # Secure document viewer
│   │                               # - Displays decrypted files
│   │                               # - Applies watermark overlay
│   │                               # - Deletes temp files on close
│   │
├── crypto/
│   └── CryptoManager.kt            # Cryptographic operations
│       │                           # - AES-256-GCM encryption/decryption
│       │                           # - Key generation (SecureRandom)
│       │                           # - FEK wrapping/unwrapping
│       │
├── model/
│   └── E2EEModels.kt               # Data classes
│       │                           # - Receiver (user info + keys)
│       │                           # - SelectedFile (file metadata)
│       │                           # - EncryptedFile (ciphertext + metadata)
│       │                           # - E2EEState (app state)
│       │                           # - E2EEEvent (UI events)
│       │
├── viewmodel/
│   └── E2EEViewModel.kt            # Business logic
│       │                           # - State management
│       │                           # - Encryption orchestration
│       │                           # - Decryption orchestration
│       │                           # - File I/O
│       │
└── ui/
    ├── E2EEScreen.kt               # Main UI screen
    │   │                           # - SenderCard composable
    │   │                           # - ReceiversCard composable
    │   │                           # - Key dialogs
    │   │
    └── theme/
        ├── Color.kt                # Custom color palette
        ├── Theme.kt                # Material 3 theme
        └── Type.kt                 # Typography
```

---

## How to Build & Run

### Prerequisites

- Android Studio Arctic Fox or later
- JDK 11 or later
- Android SDK 36
- Android device or emulator (API 26+)

### Build Steps

```bash
# Clone/navigate to project
cd /path/to/E2EE_Demo_Android

# Build debug APK
./gradlew assembleDebug

# Install on connected device
./gradlew installDebug

# Or build and install in one command
./gradlew installDebug
```

### APK Location

```
app/build/outputs/apk/debug/app-debug.apk
```

### Testing Flow

1. **Launch app** → See "End-to-End Encrypted File Sharing – POC" title
2. **Select file** → Tap "Select File (PDF/Image)" → Choose a file
3. **Encrypt** → Tap "Encrypt & Share File" → Wait for encryption
4. **View keys** → Tap "View Keys" → See FEK and per-user wrapped keys
5. **Check user key** → Tap key icon next to any user → See their key info
6. **Decrypt** → Tap "Decrypt" for any user → View with watermark
7. **Verify cleanup** → Close viewer → Temp file is deleted

---

## FAQ

### Q: Is this production-ready?

**A:** No. This is a proof-of-concept to demonstrate E2EE concepts. For production, you would need:
- Asymmetric cryptography (RSA/ECDH) for key exchange
- Android Keystore for secure key storage
- Server infrastructure for key distribution
- Proper key derivation from user credentials
- Security audits and penetration testing

### Q: Why not use RSA for encryption?

**A:** RSA is typically used for key exchange, not bulk encryption. AES is much faster for encrypting large files. The common pattern is:
- RSA/ECDH for exchanging the AES key
- AES for encrypting the actual data

### Q: Can users share their keys?

**A:** Yes, in this POC users could share their UserKey. In production, keys would be derived from user credentials and protected by device security (biometrics, PIN).

### Q: Why is the watermark at view time, not embedded?

**A:** Embedding watermarks in files (like PDFs) requires modifying the file format. View-time watermarking:
- Works with any file type
- Includes dynamic info (timestamp)
- Doesn't modify the encrypted file
- Is simpler to implement

### Q: What if someone screenshots?

**A:** FLAG_SECURE provides best-effort protection, but determined users can bypass it. This is a fundamental limitation of client-side viewing. Solutions like DRM have the same limitation. The watermark helps with accountability.

---

## References

- [AES-GCM - NIST SP 800-38D](https://csrc.nist.gov/publications/detail/sp/800-38d/final)
- [Android Cryptography](https://developer.android.com/guide/topics/security/cryptography)
- [Signal Protocol](https://signal.org/docs/)
- [Jetpack Compose](https://developer.android.com/jetpack/compose)

---

## License

This is a proof-of-concept for educational purposes.

---

**Built with ❤️ for demonstrating E2EE concepts on Android**

