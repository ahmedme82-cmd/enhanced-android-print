package com.enhancedprint.print

import android.content.Context
import android.net.Uri
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.concurrent.Executors

/**
 * Prepares the imposed PDF on a background thread, then streams it to the system PrintManager.
 * The imposed file is built once (during onLayout) and deleted in onFinish.
 */
class EnhancedPrintDocumentAdapter(
    private val context: Context,
    private val sourceUri: Uri,
    private val jobName: String,
    private val options: PrintOptions
) : PrintDocumentAdapter() {

    private val executor = Executors.newSingleThreadExecutor()
    private var imposed: File? = null
    private var pageCount = 0

    override fun onLayout(
        oldAttributes: PrintAttributes?, newAttributes: PrintAttributes,
        cancellationSignal: CancellationSignal, callback: LayoutResultCallback, extras: Bundle?
    ) {
        if (cancellationSignal.isCanceled) { callback.onLayoutCancelled(); return }
        if (imposed != null) { finishLayout(callback, changed = false); return }
        executor.execute {
            try {
                val src = File.createTempFile("ep_src", ".pdf", context.cacheDir)
                context.contentResolver.openInputStream(sourceUri)!!.use { input ->
                    FileOutputStream(src).use { input.copyTo(it) }
                }
                val dst = File.createTempFile("ep_out", ".pdf", context.cacheDir)
                PdfImposer.impose(src, dst, options)
                src.delete()
                imposed = dst
                val pfd = ParcelFileDescriptor.open(dst, ParcelFileDescriptor.MODE_READ_ONLY)
                pageCount = android.graphics.pdf.PdfRenderer(pfd).use { it.pageCount }
                pfd.close()
                if (cancellationSignal.isCanceled) callback.onLayoutCancelled()
                else finishLayout(callback, changed = true)
            } catch (e: Exception) {
                callback.onLayoutFailed(e.message ?: "Could not prepare the document")
            }
        }
    }

    private fun finishLayout(callback: LayoutResultCallback, changed: Boolean) {
        val info = PrintDocumentInfo.Builder(jobName)
            .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
            .setPageCount(pageCount)
            .build()
        callback.onLayoutFinished(info, changed)
    }

    override fun onWrite(
        pages: Array<out PageRange>, destination: ParcelFileDescriptor,
        cancellationSignal: CancellationSignal, callback: WriteResultCallback
    ) {
        val file = imposed
        if (file == null) { callback.onWriteFailed("Document not ready"); return }
        executor.execute {
            try {
                FileInputStream(file).use { input ->
                    FileOutputStream(destination.fileDescriptor).use { input.copyTo(it) }
                }
                callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
            } catch (e: Exception) {
                callback.onWriteFailed(e.message)
            }
        }
    }

    override fun onFinish() {
        imposed?.delete()
        imposed = null
        executor.shutdown()
    }
}
