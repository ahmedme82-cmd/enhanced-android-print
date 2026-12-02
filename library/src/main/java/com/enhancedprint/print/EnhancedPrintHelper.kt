package com.enhancedprint.print

import android.content.Context
import android.net.Uri
import android.print.PrintAttributes
import android.print.PrintManager
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.activity.ComponentActivity
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.platform.ComposeView

/** Public entry point of the library. */
object EnhancedPrintHelper {

    /** Prints [pdfUri] directly with the given options, no dialog. */
    fun print(context: Context, pdfUri: Uri, jobName: String, options: PrintOptions) {
        val pm = context.getSystemService(Context.PRINT_SERVICE) as PrintManager
        val attrs = PrintAttributes.Builder()
            .setMediaSize(
                if (BookletImposer.isLandscape(options)) paperMedia(options.paper).asLandscape()
                else paperMedia(options.paper)
            )
            .setColorMode(
                if (options.colorMode == ColorMode.MONO) PrintAttributes.COLOR_MODE_MONOCHROME
                else PrintAttributes.COLOR_MODE_COLOR
            )
            .setDuplexMode(
                when {
                    !options.duplex || options.duplexPass != DuplexPass.AUTO -> PrintAttributes.DUPLEX_MODE_NONE
                    // Booklet sheets are landscape and fold on the vertical middle, so flip on the short edge.
                    // Some printers name this differently; see README "Duplex notes".
                    options.booklet -> PrintAttributes.DUPLEX_MODE_SHORT_EDGE
                    else -> PrintAttributes.DUPLEX_MODE_LONG_EDGE
                }
            )
            .build()
        pm.print(jobName, EnhancedPrintDocumentAdapter(context.applicationContext, pdfUri, jobName, options), attrs)
    }

    /** Shows the options sheet, then prints. The activity must be a ComponentActivity. */
    fun showOptionsAndPrint(
        activity: ComponentActivity, pdfUri: Uri, jobName: String,
        initial: PrintOptions = PrintOptions()
    ) {
        val root = activity.findViewById<ViewGroup>(android.R.id.content) as FrameLayout
        val view = ComposeView(activity)
        fun remove() = root.removeView(view)
        view.setContent {
            MaterialTheme {
                PrintOptionsSheet(
                    initial = initial,
                    onDismiss = { remove() },
                    onConfirm = { opts -> remove(); print(activity, pdfUri, jobName, opts) }
                )
            }
        }
        root.addView(view)
    }

    private fun paperMedia(p: PaperSize): PrintAttributes.MediaSize = when (p) {
        PaperSize.A4 -> PrintAttributes.MediaSize.ISO_A4
        PaperSize.A5 -> PrintAttributes.MediaSize.ISO_A5
        PaperSize.LETTER -> PrintAttributes.MediaSize.NA_LETTER
    }
}
