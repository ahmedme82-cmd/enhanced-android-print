package com.enhancedprint.app

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.RectF
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import java.io.File
import java.io.FileOutputStream

/** Our own image to PDF conversion: one image per page, scaled to fit A4 with a small margin. */
object ImagesToPdf {

    private const val A4_W = 595
    private const val A4_H = 842
    private const val MARGIN = 18f
    private const val MAX_SIDE = 2400 // pixels, keeps memory in check

    /** Returns the new PDF file in the cache folder. Images that cannot be decoded are skipped. */
    fun convert(context: Context, images: List<Uri>): File {
        val out = File.createTempFile("images_", ".pdf", context.cacheDir)
        val doc = PdfDocument()
        var pages = 0
        try {
            images.forEach { uri ->
                val bmp = decode(context, uri) ?: return@forEach
                val landscape = bmp.width > bmp.height
                val pw = if (landscape) A4_H else A4_W
                val ph = if (landscape) A4_W else A4_H
                val page = doc.startPage(PdfDocument.PageInfo.Builder(pw, ph, ++pages).create())
                val c: Canvas = page.canvas
                c.drawColor(android.graphics.Color.WHITE)
                val box = RectF(MARGIN, MARGIN, pw - MARGIN, ph - MARGIN)
                val fit = minOf(box.width() / bmp.width, box.height() / bmp.height)
                val w = bmp.width * fit
                val h = bmp.height * fit
                val l = box.left + (box.width() - w) / 2f
                val t = box.top + (box.height() - h) / 2f
                c.drawBitmap(bmp, null, RectF(l, t, l + w, t + h), null)
                bmp.recycle()
                doc.finishPage(page)
            }
            require(pages > 0) { "No readable images" }
            FileOutputStream(out).use { doc.writeTo(it) }
        } finally {
            doc.close()
        }
        return out
    }

    private fun decode(context: Context, uri: Uri): Bitmap? {
        val resolver = context.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / sample > MAX_SIDE) sample *= 2
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        val raw = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) } ?: return null
        val orientation = try {
            resolver.openInputStream(uri)?.use {
                ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
            } ?: ExifInterface.ORIENTATION_NORMAL
        } catch (e: Exception) {
            ExifInterface.ORIENTATION_NORMAL
        }
        val m = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> m.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> m.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> m.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> m.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> m.postScale(1f, -1f)
            else -> return raw
        }
        val rotated = Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, m, true)
        if (rotated !== raw) raw.recycle()
        return rotated
    }
}
