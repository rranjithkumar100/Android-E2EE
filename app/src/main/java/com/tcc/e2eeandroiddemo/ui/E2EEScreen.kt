package com.tcc.e2eeandroiddemo.ui

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.InsertDriveFile
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tcc.e2eeandroiddemo.FileViewerActivity
import com.tcc.e2eeandroiddemo.model.*
import com.tcc.e2eeandroiddemo.viewmodel.E2EEViewModel
import java.io.File

// Custom colors for a more distinctive look
private val DeepNavy = Color(0xFF0D1B2A)
private val MidnightBlue = Color(0xFF1B263B)
private val SlateBlue = Color(0xFF415A77)
private val SteelBlue = Color(0xFF778DA9)
private val LightSteelBlue = Color(0xFFE0E1DD)
private val AccentCyan = Color(0xFF00D9FF)
private val AccentGreen = Color(0xFF00FF87)
private val AccentOrange = Color(0xFFFF6B35)
private val ErrorRed = Color(0xFFFF4757)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun E2EEScreen(
    viewModel: E2EEViewModel = viewModel()
) {
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current
    val scrollState = rememberScrollState()
    
    // File picker launcher
    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        uri?.let {
            val file = viewModel.readFileFromUri(context, it)
            file?.let { selectedFile ->
                viewModel.onEvent(E2EEEvent.FileSelected(selectedFile))
            }
        }
    }
    
    // Function to open file viewer
    val openFileViewer: (File, String, String) -> Unit = { file, mimeType, userName ->
        val intent = Intent(context, FileViewerActivity::class.java).apply {
            putExtra(FileViewerActivity.EXTRA_FILE_PATH, file.absolutePath)
            putExtra(FileViewerActivity.EXTRA_MIME_TYPE, mimeType)
            putExtra(FileViewerActivity.EXTRA_USER_NAME, userName)
        }
        context.startActivity(intent)
    }
    
    // Snackbar host for messages
    val snackbarHostState = remember { SnackbarHostState() }
    
    LaunchedEffect(state.errorMessage) {
        state.errorMessage?.let {
            snackbarHostState.showSnackbar(it, duration = SnackbarDuration.Short)
            viewModel.onEvent(E2EEEvent.ClearError)
        }
    }
    
    LaunchedEffect(state.successMessage) {
        state.successMessage?.let {
            snackbarHostState.showSnackbar(it, duration = SnackbarDuration.Short)
            viewModel.onEvent(E2EEEvent.ClearSuccess)
        }
    }
    
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(DeepNavy, MidnightBlue)
                )
            )
    ) {
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            containerColor = Color.Transparent,
            topBar = {
                CenterAlignedTopAppBar(
                    title = {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                "End-to-End Encrypted File Sharing",
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp,
                                color = LightSteelBlue
                            )
                            Text(
                                "Proof of Concept",
                                fontSize = 12.sp,
                                color = SteelBlue
                            )
                        }
                    },
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                        containerColor = Color.Transparent
                    ),
                    actions = {
                        if (state.isEncrypted) {
                            IconButton(onClick = { viewModel.onEvent(E2EEEvent.Reset) }) {
                                Icon(
                                    Icons.Default.Refresh,
                                    contentDescription = "Reset",
                                    tint = SteelBlue
                                )
                            }
                        }
                    }
                )
            }
        ) { paddingValues ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(horizontal = 16.dp)
                    .verticalScroll(scrollState),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                Spacer(modifier = Modifier.height(8.dp))
                
                // SENDER CARD
                SenderCard(
                    selectedFile = state.selectedFile,
                    isEncrypted = state.isEncrypted,
                    isEncrypting = state.isEncrypting,
                    onPickFile = {
                        filePickerLauncher.launch(arrayOf("image/*", "application/pdf"))
                    },
                    onEncrypt = { viewModel.onEvent(E2EEEvent.EncryptFile) },
                    onViewKeys = { viewModel.onEvent(E2EEEvent.ShowKeysDialog) }
                )
                
                // RECEIVERS CARD
                AnimatedVisibility(
                    visible = state.isEncrypted,
                    enter = fadeIn() + slideInVertically { it / 2 },
                    exit = fadeOut()
                ) {
                    ReceiversCard(
                        receivers = state.receivers,
                        isDecrypting = state.isDecrypting,
                        decryptingUserId = state.decryptingUserId,
                        onShowKey = { receiver -> viewModel.onEvent(E2EEEvent.ShowUserKeyDialog(receiver)) },
                        onDecrypt = { receiverId ->
                            val receiver = state.getReceiver(receiverId)
                            receiver?.let { r ->
                                viewModel.decryptForUser(context, receiverId) { file, mimeType ->
                                    openFileViewer(file, mimeType, r.name)
                                }
                            }
                        }
                    )
                }
                
                // Info section
                AnimatedVisibility(
                    visible = state.isEncrypted,
                    enter = fadeIn() + slideInVertically { it / 2 }
                ) {
                    InfoCard()
                }
                
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
        
        // Keys Dialog
        if (state.showKeysDialog) {
            KeysDialog(
                fekBase64 = viewModel.getFekBase64(),
                receivers = state.receivers,
                getEncryptedFekBase64 = { viewModel.getEncryptedFekBase64(it) },
                onDismiss = { viewModel.onEvent(E2EEEvent.DismissKeysDialog) }
            )
        }
        
        // User Key Dialog
        state.showUserKeyDialog?.let { receiver ->
            UserKeyDialog(
                receiver = receiver,
                userKeyBase64 = viewModel.getUserKeyBase64(receiver.id),
                encryptedFekBase64 = viewModel.getEncryptedFekBase64(receiver.id),
                onDismiss = { viewModel.onEvent(E2EEEvent.DismissUserKeyDialog) }
            )
        }
    }
}

@Composable
private fun SenderCard(
    selectedFile: SelectedFile?,
    isEncrypted: Boolean,
    isEncrypting: Boolean,
    onPickFile: () -> Unit,
    onEncrypt: () -> Unit,
    onViewKeys: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MidnightBlue.copy(alpha = 0.8f)
        ),
        shape = RoundedCornerShape(20.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                colors = listOf(AccentCyan, AccentGreen)
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.Person,
                        contentDescription = null,
                        tint = DeepNavy,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Column {
                    Text(
                        "Sender",
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        color = LightSteelBlue
                    )
                    Text(
                        "Select and encrypt a file",
                        fontSize = 12.sp,
                        color = SteelBlue
                    )
                }
            }
            
            HorizontalDivider(color = SlateBlue.copy(alpha = 0.3f))
            
            // File picker button
            Button(
                onClick = onPickFile,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = SlateBlue
                ),
                shape = RoundedCornerShape(12.dp),
                enabled = !isEncrypted && !isEncrypting
            ) {
                Icon(
                    Icons.Default.Add,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    if (selectedFile != null) "Change File" else "Select File (PDF/Image)",
                    fontWeight = FontWeight.Medium
                )
            }
            
            // Selected file info
            AnimatedVisibility(visible = selectedFile != null) {
                selectedFile?.let { file ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = DeepNavy.copy(alpha = 0.6f)
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                when (file.fileType()) {
                                    FileType.IMAGE -> Icons.Default.Image
                                    FileType.PDF -> Icons.Default.Description
                                    FileType.OTHER -> Icons.AutoMirrored.Filled.InsertDriveFile
                                },
                                contentDescription = null,
                                tint = AccentCyan,
                                modifier = Modifier.size(32.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    file.name,
                                    fontWeight = FontWeight.Medium,
                                    color = LightSteelBlue,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    file.formattedSize(),
                                    fontSize = 12.sp,
                                    color = SteelBlue
                                )
                            }
                            if (isEncrypted) {
                                Icon(
                                    Icons.Default.Lock,
                                    contentDescription = "Encrypted",
                                    tint = AccentGreen,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
            
            // Encrypt button
            AnimatedVisibility(visible = selectedFile != null && !isEncrypted) {
                Button(
                    onClick = onEncrypt,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.Transparent
                    ),
                    contentPadding = PaddingValues(),
                    shape = RoundedCornerShape(12.dp),
                    enabled = !isEncrypting
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(AccentCyan, AccentGreen)
                                ),
                                RoundedCornerShape(12.dp)
                            )
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isEncrypting) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(24.dp),
                                color = DeepNavy,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Row(
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Default.Lock,
                                    contentDescription = null,
                                    tint = DeepNavy,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    "Encrypt & Share File",
                                    fontWeight = FontWeight.Bold,
                                    color = DeepNavy
                                )
                            }
                        }
                    }
                }
            }
            
            // View Keys button
            AnimatedVisibility(visible = isEncrypted) {
                OutlinedButton(
                    onClick = onViewKeys,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = AccentCyan
                    ),
                    border = BorderStroke(
                        width = 1.dp,
                        brush = Brush.linearGradient(
                            colors = listOf(AccentCyan, AccentGreen)
                        )
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(
                        Icons.Default.Key,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("View Keys", fontWeight = FontWeight.Medium)
                }
            }
        }
    }
}

@Composable
private fun ReceiversCard(
    receivers: List<Receiver>,
    isDecrypting: Boolean,
    decryptingUserId: String?,
    onShowKey: (Receiver) -> Unit,
    onDecrypt: (String) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MidnightBlue.copy(alpha = 0.8f)
        ),
        shape = RoundedCornerShape(20.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                colors = listOf(AccentOrange, AccentCyan)
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.Group,
                        contentDescription = null,
                        tint = DeepNavy,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Column {
                    Text(
                        "Receivers",
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        color = LightSteelBlue
                    )
                    Text(
                        "Each has their own decryption key",
                        fontSize = 12.sp,
                        color = SteelBlue
                    )
                }
            }
            
            HorizontalDivider(color = SlateBlue.copy(alpha = 0.3f))
            
            // Receiver rows
            receivers.forEach { receiver ->
                ReceiverRow(
                    receiver = receiver,
                    isDecrypting = isDecrypting && decryptingUserId == receiver.id,
                    onShowKey = { onShowKey(receiver) },
                    onDecrypt = { onDecrypt(receiver.id) }
                )
            }
        }
    }
}

@Composable
private fun ReceiverRow(
    receiver: Receiver,
    isDecrypting: Boolean,
    onShowKey: () -> Unit,
    onDecrypt: () -> Unit
) {
    val colors = listOf(
        AccentCyan to AccentGreen,
        AccentOrange to AccentCyan,
        AccentGreen to AccentOrange
    )
    val colorPair = colors[receiver.id.toIntOrNull()?.minus(1)?.coerceIn(0, 2) ?: 0]
    
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = DeepNavy.copy(alpha = 0.6f)
        ),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Avatar
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            colors = listOf(colorPair.first, colorPair.second)
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    receiver.name.first().toString(),
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = DeepNavy
                )
            }
            
            // Name
            Text(
                receiver.name,
                modifier = Modifier.weight(1f),
                fontWeight = FontWeight.Medium,
                color = LightSteelBlue
            )
            
            // Show Key button
            IconButton(
                onClick = onShowKey,
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    Icons.Default.Key,
                    contentDescription = "Show Key",
                    tint = SteelBlue,
                    modifier = Modifier.size(20.dp)
                )
            }
            
            // Decrypt button
            Button(
                onClick = onDecrypt,
                enabled = !isDecrypting,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.Transparent
                ),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                shape = RoundedCornerShape(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .background(
                            Brush.linearGradient(
                                colors = listOf(colorPair.first, colorPair.second)
                            ),
                            RoundedCornerShape(8.dp)
                        )
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    if (isDecrypting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            color = DeepNavy,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.LockOpen,
                                contentDescription = null,
                                tint = DeepNavy,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                "Decrypt",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = DeepNavy
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InfoCard() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = SlateBlue.copy(alpha = 0.3f)
        ),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    Icons.Default.Info,
                    contentDescription = null,
                    tint = AccentCyan,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    "How E2EE Works",
                    fontWeight = FontWeight.Bold,
                    color = LightSteelBlue
                )
            }
            
            Text(
                "• File is encrypted ONCE with a File Encryption Key (FEK)\n" +
                "• FEK is then encrypted separately for each user\n" +
                "• Each user uses their own key to decrypt the FEK\n" +
                "• Decrypted FEK is then used to decrypt the file\n" +
                "• Decrypted files are temporary and watermarked",
                fontSize = 12.sp,
                color = SteelBlue,
                lineHeight = 18.sp
            )
            
            HorizontalDivider(color = SlateBlue.copy(alpha = 0.5f), modifier = Modifier.padding(vertical = 8.dp))
            
            Text(
                "⚠️ Known Limitations: Screenshots and screen recording cannot be prevented on standard Android devices.",
                fontSize = 11.sp,
                color = AccentOrange.copy(alpha = 0.8f)
            )
        }
    }
}

@Composable
private fun KeysDialog(
    fekBase64: String?,
    receivers: List<Receiver>,
    getEncryptedFekBase64: (String) -> String?,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = MidnightBlue
            ),
            shape = RoundedCornerShape(20.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "🔐 Encryption Keys",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = LightSteelBlue
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = "Close",
                            tint = SteelBlue
                        )
                    }
                }
                
                HorizontalDivider(color = SlateBlue.copy(alpha = 0.3f))
                
                // FEK
                KeyDisplay(
                    title = "File Encryption Key (FEK)",
                    subtitle = "Used to encrypt the file content",
                    keyValue = fekBase64 ?: "N/A",
                    accentColor = AccentGreen
                )
                
                HorizontalDivider(color = SlateBlue.copy(alpha = 0.3f))
                
                Text(
                    "Encrypted FEK per User",
                    fontWeight = FontWeight.Bold,
                    color = LightSteelBlue
                )
                
                Text(
                    "Each user receives the FEK encrypted with their key. Only they can decrypt it.",
                    fontSize = 12.sp,
                    color = SteelBlue
                )
                
                receivers.forEach { receiver ->
                    KeyDisplay(
                        title = receiver.name,
                        subtitle = "Encrypted FEK for this user",
                        keyValue = getEncryptedFekBase64(receiver.id) ?: "N/A",
                        accentColor = AccentCyan
                    )
                }
            }
        }
    }
}

@Composable
private fun UserKeyDialog(
    receiver: Receiver,
    userKeyBase64: String?,
    encryptedFekBase64: String?,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = MidnightBlue
            ),
            shape = RoundedCornerShape(20.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "🔑 ${receiver.name}'s Keys",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = LightSteelBlue
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = "Close",
                            tint = SteelBlue
                        )
                    }
                }
                
                HorizontalDivider(color = SlateBlue.copy(alpha = 0.3f))
                
                // User Key
                KeyDisplay(
                    title = "User Key",
                    subtitle = "This user's secret decryption key",
                    keyValue = userKeyBase64 ?: "N/A",
                    accentColor = AccentOrange
                )
                
                // Encrypted FEK
                KeyDisplay(
                    title = "Encrypted FEK",
                    subtitle = "File key encrypted with this user's key",
                    keyValue = encryptedFekBase64 ?: "N/A",
                    accentColor = AccentCyan
                )
                
                // Explanation
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = SlateBlue.copy(alpha = 0.3f)
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.Info,
                                contentDescription = null,
                                tint = AccentCyan,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                "How Decryption Works",
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = LightSteelBlue
                            )
                        }
                        Text(
                            "This key can decrypt the file key, not the file directly.\n\n" +
                            "1. User Key decrypts the Encrypted FEK\n" +
                            "2. Decrypted FEK decrypts the actual file\n" +
                            "3. This two-layer approach allows different users to have different keys while sharing the same encrypted file.",
                            fontSize = 12.sp,
                            color = SteelBlue,
                            lineHeight = 16.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun KeyDisplay(
    title: String,
    subtitle: String,
    keyValue: String,
    accentColor: Color
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            title,
            fontWeight = FontWeight.Bold,
            color = accentColor
        )
        Text(
            subtitle,
            fontSize = 11.sp,
            color = SteelBlue
        )
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = DeepNavy
            ),
            shape = RoundedCornerShape(8.dp)
        ) {
            Text(
                keyValue,
                modifier = Modifier.padding(8.dp),
                fontSize = 10.sp,
                fontFamily = FontFamily.Monospace,
                color = LightSteelBlue.copy(alpha = 0.9f),
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

