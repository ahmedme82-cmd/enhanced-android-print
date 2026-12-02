package com.enhancedprint.app

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.enhancedprint.print.EnhancedPrintHelper
import com.enhancedprint.print.PdfPreview
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Pick or receive a PDF or images, preview them, choose options, print. */
class MainActivity : ComponentActivity() {

    /** What the user wants to print. Null until something is opened. */
    private var document by mutableStateOf<Doc?>(null)
    private var busy by mutableStateOf(false)
    private var message by mutableStateOf<String?>(null)

    private data class Doc(val pdf: Uri, val title: String)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MaterialTheme { Screen() } }
        if (savedInstanceState == null) handle(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handle(intent)
    }

    @Composable
    private fun Screen() {
        val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
            if (uris.isNotEmpty()) open(uris)
        }
        Surface(Modifier.fillMaxSize()) {
            Column(
                Modifier.fillMaxSize().statusBarsPadding().padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text("Enhanced Print", style = MaterialTheme.typography.headlineMedium)
                Text(
                    "Print PDFs and photos. Booklet mode, 2-up/4-up, odd/even, manual two-sided printing. No ads.",
                    style = MaterialTheme.typography.bodyMedium
                )
                Button(
                    onClick = { picker.launch(arrayOf("application/pdf", "image/*")) },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Choose PDF or photos") }

                if (busy) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        CircularProgressIndicator(Modifier.size(24.dp))
                        Text("Preparing...")
                    }
                }
                message?.let { Text(it, color = MaterialTheme.colorScheme.error) }

                document?.let { doc ->
                    Text(doc.title, style = MaterialTheme.typography.titleMedium)
                    PdfPreview(doc.pdf, Modifier.fillMaxWidth())
                    Button(
                        onClick = {
                            EnhancedPrintHelper.showOptionsAndPrint(this@MainActivity, doc.pdf, doc.title)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Print options and print") }
                }
            }
        }
    }

    private fun handle(intent: Intent?) {
        val uris = when (intent?.action) {
            Intent.ACTION_VIEW -> listOfNotNull(intent.data)
            Intent.ACTION_SEND -> listOfNotNull(streamExtra(intent))
            Intent.ACTION_SEND_MULTIPLE -> streamListExtra(intent)
            else -> emptyList()
        }
        if (uris.isNotEmpty()) open(uris)
    }

    @Suppress("DEPRECATION")
    private fun streamExtra(i: Intent): Uri? =
        if (Build.VERSION.SDK_INT >= 33) i.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
        else i.getParcelableExtra(Intent.EXTRA_STREAM)

    @Suppress("DEPRECATION")
    private fun streamListExtra(i: Intent): List<Uri> =
        (if (Build.VERSION.SDK_INT >= 33) i.getParcelableArrayListExtra(Intent.EXTRA_STREAM, Uri::class.java)
        else i.getParcelableArrayListExtra<Uri>(Intent.EXTRA_STREAM)) ?: emptyList()

    /** Turns the chosen items into one PDF Uri. One PDF is used as is. Images become one PDF. */
    private fun open(uris: List<Uri>) {
        busy = true
        message = null
        lifecycleScopeLaunch {
            val result: Result<Pair<Doc, String?>> = withContext(Dispatchers.IO) {
                try {
                    val pdfs = uris.filter { contentResolver.getType(it) == "application/pdf" }
                    val images = uris - pdfs.toSet()
                    when {
                        pdfs.isNotEmpty() -> {
                            val note = if (pdfs.size > 1 || images.isNotEmpty())
                                "Only the first PDF is used. Print one PDF, or only photos, at a time." else null
                            Result.success(Pair<Doc, String?>(Doc(pdfs.first(), displayName(pdfs.first()) ?: "Document"), note))
                        }
                        else -> {
                            val file = ImagesToPdf.convert(this@MainActivity, images)
                            val title = if (images.size == 1) displayName(images.first()) ?: "Photo" else "${images.size} photos"
                            Result.success(Pair<Doc, String?>(Doc(Uri.fromFile(file), title), null))
                        }
                    }
                } catch (e: Exception) {
                    Result.failure(e)
                }
            }
            busy = false
            result.onSuccess { (doc, note) -> document = doc; message = note }
                .onFailure {
                    message = "Could not open this file: ${it.message}"
                    Toast.makeText(this, "Could not open the file", Toast.LENGTH_SHORT).show()
                }
        }
    }

    private fun lifecycleScopeLaunch(block: suspend () -> Unit) {
        lifecycleScope.launch { block() }
    }

    private fun displayName(uri: Uri): String? = try {
        contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
            if (it.moveToFirst()) it.getString(0) else null
        }
    } catch (e: Exception) {
        null
    }
}
