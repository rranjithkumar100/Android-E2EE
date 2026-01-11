package com.tcc.e2eeandroiddemo

import android.graphics.BitmapFactory
import android.graphics.pdf.PdfRenderer
import android.os.Bundle
import android.os.ParcelFileDescriptor
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tcc.e2eeandroiddemo.ui.theme.E2EEAndroidDemoTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.*

/**
 * FileViewerActivity displays decrypted files with a security watermark overlay.
 * 
 * WATERMARK EXPLANATION:
 * =====================
 * - Watermark is applied at VIEW TIME, not embedded into the file
 * - This ensures the original decrypted data remains unmodified
 * - Watermark includes user name and timestamp for accountability
 * - This is a visual deterrent against unauthorized sharing
 * 
 * SECURITY NOTES:
 * ==============
 * - FLAG_SECURE is set to prevent screenshots (may not work on all devices)
 * - Decrypted file is deleted when activity is destroyed
 * - File is stored in app's private cache directory
 * 
 * KNOWN LIMITATIONS:
 * =================
 * - Screenshots can still be taken on some rooted/modified devices
 * - External cameras can photograph the screen
 * - Screen recording may bypass FLAG_SECURE on some devices
 * - This is inherent to any client-side viewing solution
 */
class FileViewerActivity : ComponentActivity() {
    
    companion object {
        const val EXTRA_FILE_PATH = "file_path"
        const val EXTRA_MIME_TYPE = "mime_type"
        const val EXTRA_USER_NAME = "user_name"
    }
    
    private var tempFilePath: String? = null
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Attempt to prevent screenshots (note: not 100% effective on all devices)
        window.setFlags(
            WindowManager.LayoutParams.FLAG_SECURE,
            WindowManager.LayoutParams.FLAG_SECURE
        )
        
        enableEdgeToEdge()
        
        tempFilePath = intent.getStringExtra(EXTRA_FILE_PATH)
        val mimeType = intent.getStringExtra(EXTRA_MIME_TYPE) ?: ""
        val userName = intent.getStringExtra(EXTRA_USER_NAME) ?: "Unknown User"
        
        if (tempFilePath == null) {
            finish()
            return
        }
        
        val file = File(tempFilePath!!)
        if (!file.exists()) {
            finish()
            return
        }
        
        setContent {
            E2EEAndroidDemoTheme(dynamicColor = false) {
                FileViewerScreen(
                    file = file,
                    mimeType = mimeType,
                    userName = userName,
                    onBack = { finish() }
                )
            }
        }
    }
    
    override fun onDestroy() {
        super.onDestroy()
        // Delete the temporary file when viewer is closed
        tempFilePath?.let { path ->
            try {
                File(path).delete()
            } catch (e: Exception) {
                // Ignore deletion errors
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FileViewerScreen(
    file: File,
    mimeType: String,
    userName: String,
    onBack: () -> Unit
) {
    val timestamp = remember {
        SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date())
    }
    
    val isImage = mimeType.startsWith("image/")
    val isPdf = mimeType == "application/pdf"
    
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            "Secure Viewer",
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        )
                        Text(
                            "Viewing as $userName",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFF0D1B2A)
                )
            )
        },
        containerColor = Color(0xFF1B263B)
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            when {
                isImage -> ImageViewer(file = file)
                isPdf -> PdfViewer(file = file)
                else -> UnsupportedFileMessage()
            }
            
            // Watermark overlay
            WatermarkOverlay(
                userName = userName,
                timestamp = timestamp
            )
        }
    }
}

@Composable
private fun ImageViewer(file: File) {
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    
    val bitmap = remember(file) {
        try {
            BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap()
        } catch (e: Exception) {
            null
        }
    }
    
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
        contentAlignment = Alignment.Center
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = "Decrypted Image",
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer(
                        scaleX = scale,
                        scaleY = scale,
                        translationX = offset.x,
                        translationY = offset.y
                    )
                    .transformable(
                        state = rememberTransformableState { zoomChange, panChange, _ ->
                            scale = (scale * zoomChange).coerceIn(0.5f, 4f)
                            offset = Offset(
                                x = offset.x + panChange.x,
                                y = offset.y + panChange.y
                            )
                        }
                    ),
                contentScale = ContentScale.Fit
            )
        } else {
            Text(
                "Failed to load image",
                color = Color.White
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PdfViewer(file: File) {
    var pageCount by remember { mutableIntStateOf(0) }
    var pdfRenderer by remember { mutableStateOf<PdfRenderer?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    
    // Load PDF
    LaunchedEffect(file) {
        withContext(Dispatchers.IO) {
            try {
                val parcelFileDescriptor = ParcelFileDescriptor.open(
                    file,
                    ParcelFileDescriptor.MODE_READ_ONLY
                )
                val renderer = PdfRenderer(parcelFileDescriptor)
                pdfRenderer = renderer
                pageCount = renderer.pageCount
            } catch (e: Exception) {
                error = "Failed to open PDF: ${e.message}"
            }
        }
    }
    
    DisposableEffect(Unit) {
        onDispose {
            pdfRenderer?.close()
        }
    }
    
    when {
        error != null -> {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text(error!!, color = Color.White)
            }
        }
        pageCount > 0 -> {
            val pagerState = rememberPagerState(pageCount = { pageCount })
            
            Column(modifier = Modifier.fillMaxSize()) {
                // Page indicator
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(8.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = Color(0xFF415A77).copy(alpha = 0.8f)
                    ),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        "Page ${pagerState.currentPage + 1} of $pageCount",
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(8.dp),
                        textAlign = TextAlign.Center,
                        color = Color.White,
                        fontWeight = FontWeight.Medium
                    )
                }
                
                // PDF pages
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxSize()
                ) { pageIndex ->
                    PdfPage(
                        pdfRenderer = pdfRenderer,
                        pageIndex = pageIndex
                    )
                }
            }
        }
        else -> {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = Color.White)
            }
        }
    }
}

@Composable
private fun PdfPage(
    pdfRenderer: PdfRenderer?,
    pageIndex: Int
) {
    val configuration = LocalConfiguration.current
    val density = LocalDensity.current
    
    val screenWidth = with(density) { configuration.screenWidthDp.dp.toPx().toInt() }
    
    var bitmap by remember { mutableStateOf<ImageBitmap?>(null) }
    
    LaunchedEffect(pageIndex, pdfRenderer) {
        withContext(Dispatchers.IO) {
            pdfRenderer?.let { renderer ->
                try {
                    val page = renderer.openPage(pageIndex)
                    
                    // Calculate dimensions maintaining aspect ratio
                    val scale = screenWidth.toFloat() / page.width
                    val width = screenWidth
                    val height = (page.height * scale).toInt()
                    
                    val pageBitmap = android.graphics.Bitmap.createBitmap(
                        width,
                        height,
                        android.graphics.Bitmap.Config.ARGB_8888
                    )
                    
                    // Fill with white background
                    pageBitmap.eraseColor(android.graphics.Color.WHITE)
                    
                    page.render(
                        pageBitmap,
                        null,
                        null,
                        PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY
                    )
                    
                    page.close()
                    
                    bitmap = pageBitmap.asImageBitmap()
                } catch (e: Exception) {
                    // Ignore page render errors
                }
            }
        }
    }
    
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF1B263B)),
        contentAlignment = Alignment.Center
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap!!,
                contentDescription = "PDF Page ${pageIndex + 1}",
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp),
                contentScale = ContentScale.FillWidth
            )
        } else {
            CircularProgressIndicator(color = Color.White)
        }
    }
}

@Composable
private fun UnsupportedFileMessage() {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                "📄",
                fontSize = 48.sp
            )
            Text(
                "Unsupported file format",
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
            Text(
                "Only PDF and image files are supported",
                color = Color.White.copy(alpha = 0.7f),
                fontSize = 14.sp
            )
        }
    }
}

/**
 * Watermark overlay that displays:
 * - User name (who is viewing)
 * - Timestamp (when viewed)
 * - "CONFIDENTIAL" marking
 * 
 * The watermark is semi-transparent and covers the entire viewing area
 * at a diagonal angle to prevent easy removal.
 */
@Composable
private fun WatermarkOverlay(
    userName: String,
    timestamp: String
) {
    val watermarkText = "CONFIDENTIAL\nViewed by: $userName\n$timestamp"
    val watermarkColor = Color.Red.copy(alpha = 0.15f)
    
    Box(modifier = Modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val textPaint = android.graphics.Paint().apply {
                color = android.graphics.Color.argb(40, 255, 0, 0)
                textSize = 42f
                textAlign = android.graphics.Paint.Align.CENTER
                isAntiAlias = true
                typeface = android.graphics.Typeface.DEFAULT_BOLD
            }
            
            val lines = watermarkText.split("\n")
            val lineHeight = 60f
            
            // Draw watermarks in a grid pattern at an angle
            val spacing = 400f
            
            rotate(degrees = -30f) {
                var y = -size.height
                while (y < size.height * 2) {
                    var x = -size.width
                    while (x < size.width * 2) {
                        drawContext.canvas.nativeCanvas.apply {
                            lines.forEachIndexed { index, line ->
                                drawText(
                                    line,
                                    x,
                                    y + (index * lineHeight),
                                    textPaint
                                )
                            }
                        }
                        x += spacing
                    }
                    y += spacing
                }
            }
        }
        
        // Additional corner watermark for visibility
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .background(
                    Color.Red.copy(alpha = 0.8f),
                    RoundedCornerShape(8.dp)
                )
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Column {
                Text(
                    "CONFIDENTIAL",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                )
                Text(
                    "Viewed by: $userName",
                    color = Color.White.copy(alpha = 0.9f),
                    fontSize = 10.sp
                )
                Text(
                    timestamp,
                    color = Color.White.copy(alpha = 0.9f),
                    fontSize = 10.sp
                )
            }
        }
    }
}

