package com.enhancedprint.print

import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** A lightweight horizontal source-PDF thumbnail preview. */
@Composable
fun PdfPreview(
    pdfUri: android.net.Uri,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var thumbnails by remember(pdfUri) { mutableStateOf<List<Bitmap>>(emptyList()) }
    var pageCount by remember(pdfUri) { mutableStateOf(0) }
    var error by remember(pdfUri) { mutableStateOf<String?>(null) }
    var loading by remember(pdfUri) { mutableStateOf(true) }

    LaunchedEffect(pdfUri) {
        loading = true
        error = null
        thumbnails = emptyList()
        pageCount = 0

        val result = withContext(Dispatchers.IO) {
            try {
                val descriptor = context.contentResolver.openFileDescriptor(pdfUri, "r")
                    ?: return@withContext PreviewResult.Error("Unable to open PDF")

                descriptor.use { fd ->
                    PdfRenderer(fd).use { renderer ->
                        val count = renderer.pageCount
                        val rendered = mutableListOf<Bitmap>()
                        for (index in 0 until count) {
                            renderer.openPage(index).use { page ->
                                val scale = 0.25f
                                val width = (page.width * scale).toInt().coerceAtLeast(1)
                                val height = (page.height * scale).toInt().coerceAtLeast(1)
                                val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                                bitmap.eraseColor(android.graphics.Color.WHITE)
                                page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                                rendered += bitmap
                            }
                        }
                        PreviewResult.Success(count, rendered)
                    }
                }
            } catch (t: Throwable) {
                PreviewResult.Error(t.message ?: "Unable to preview PDF")
            }
        }

        when (result) {
            is PreviewResult.Success -> {
                thumbnails = result.thumbnails
                pageCount = result.pageCount
            }
            is PreviewResult.Error -> error = result.message
        }
        loading = false
    }

    DisposableEffect(pdfUri) {
        onDispose {
            thumbnails.forEach { if (!it.isRecycled) it.recycle() }
        }
    }

    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Preview", style = MaterialTheme.typography.labelLarge)
        Box(
            Modifier
                .fillMaxWidth()
                .height(190.dp),
            contentAlignment = Alignment.Center
        ) {
            when {
                loading -> CircularProgressIndicator()
                error != null -> Text(error!!, style = MaterialTheme.typography.bodySmall)
                thumbnails.isEmpty() -> Text("PDF has no pages", style = MaterialTheme.typography.bodySmall)
                else -> Row(
                    Modifier
                        .fillMaxSize()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    thumbnails.forEachIndexed { index, bitmap ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Image(
                                bitmap = bitmap.asImageBitmap(),
                                contentDescription = "PDF page ${index + 1}",
                                modifier = Modifier.height(160.dp).widthIn(min = 110.dp)
                            )
                            Text("${index + 1} / $pageCount", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }
}

private sealed interface PreviewResult {
    data class Success(val pageCount: Int, val thumbnails: List<Bitmap>) : PreviewResult
    data class Error(val message: String) : PreviewResult
}
