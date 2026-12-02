package com.enhancedprint.print

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import java.io.File
import java.io.FileOutputStream

/**
 * Renders a source PDF into a new, imposed PDF using the platform PdfRenderer and PdfDocument.
 * Pages are rasterised at [renderDpi], so output is bitmap-based. 200 dpi is fine for text.
 */
internal object PdfImposer {

    fun impose(source: File, target: File, options: PrintOptions, renderDpi: Int = 200) {
        val pfd = ParcelFileDescriptor.open(source, ParcelFileDescriptor.MODE_READ_ONLY)
        val renderer = PdfRenderer(pfd)
        val out = PdfDocument()
        try {
            val sides = BookletImposer.impose(renderer.pageCount, options)
            val landscape = BookletImposer.isLandscape(options)
            val sheetW = if (landscape) options.paper.heightPt else options.paper.widthPt
            val sheetH = if (landscape) options.paper.widthPt else options.paper.heightPt
            val cols = if (BookletImposer.slotsPerSide(options) == 1) 1 else 2
            val rows = if (BookletImposer.slotsPerSide(options) == 4) 2 else 1
            val slotW = sheetW.toFloat() / cols
            val slotH = sheetH.toFloat() / rows
            val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            if (options.colorMode == ColorMode.MONO) {
                paint.colorFilter = ColorMatrixColorFilter(ColorMatrix().apply { setSaturation(0f) })
            }

            sides.forEachIndexed { sideIndex, side ->
                val info = PdfDocument.PageInfo.Builder(sheetW, sheetH, sideIndex + 1).create()
                val page = out.startPage(info)
                val canvas: Canvas = page.canvas
                canvas.drawColor(android.graphics.Color.WHITE)
                if (options.duplexPass == DuplexPass.MANUAL_BACKS && options.rotateBacks180) {
                    canvas.rotate(180f, sheetW / 2f, sheetH / 2f)
                }
                for ((slot, srcIndex) in side.slots.withIndex()) {
                    if (srcIndex == null) continue
                    val col = slot % cols
                    val row = slot / cols
                    val box = RectF(
                        col * slotW + options.marginPt, row * slotH + options.marginPt,
                        (col + 1) * slotW - options.marginPt, (row + 1) * slotH - options.marginPt
                    )
                    drawPage(renderer, srcIndex, canvas, box, options.scale, renderDpi, paint)
                }
                out.finishPage(page)
            }
            FileOutputStream(target).use { out.writeTo(it) }
        } finally {
            out.close()
            renderer.close()
            pfd.close()
        }
    }

    private fun drawPage(
        renderer: PdfRenderer, index: Int, canvas: Canvas, box: RectF,
        scale: Float, dpi: Int, paint: Paint
    ) {
        val src = renderer.openPage(index)
        try {
            val fit = minOf(box.width() / src.width, box.height() / src.height) * scale
            val w = src.width * fit
            val h = src.height * fit
            val bmpW = (src.width * dpi / 72f * (fit)).toInt().coerceAtLeast(1)
            val bmpH = (src.height * dpi / 72f * (fit)).toInt().coerceAtLeast(1)
            val bmp = Bitmap.createBitmap(bmpW, bmpH, Bitmap.Config.ARGB_8888)
            bmp.eraseColor(android.graphics.Color.WHITE)
            src.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_PRINT)
            val left = box.left + (box.width() - w) / 2f
            val top = box.top + (box.height() - h) / 2f
            canvas.drawBitmap(bmp, null, RectF(left, top, left + w, top + h), paint)
            bmp.recycle()
        } finally {
            src.close()
        }
    }
}
