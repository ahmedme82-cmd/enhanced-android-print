package com.enhancedprint.print

/** Which source pages are printed. */
enum class PageFilter { ALL, ODD_ONLY, EVEN_ONLY }

/** Colour handling for the printed job. */
enum class ColorMode { DEFAULT, COLOR, MONO }

/**
 * Duplex handling. AUTO relies on the printer (or the system dialog) to print both sides.
 * For printers without automatic duplex (for example Canon PIXMA G3410) use the manual passes:
 * print FRONTS first, flip the stack, then print BACKS.
 */
enum class DuplexPass { AUTO, MANUAL_FRONTS, MANUAL_BACKS }

/** Paper size used for one physical sheet side (portrait, in 1/72 inch). */
enum class PaperSize(val widthPt: Int, val heightPt: Int) {
    A4(595, 842),
    A5(420, 595),
    LETTER(612, 792)
}

/**
 * All options the enhanced dialog can set.
 *
 * @property booklet Saddle-stitch booklet imposition (2 pages per sheet side, folded in the middle).
 * @property signatureSize Pages per signature, a multiple of 4. 0 = one single signature for the whole document.
 * @property pagesPerSheet N-up for non-booklet mode: 1, 2 or 4. Ignored when [booklet] is true.
 * @property scale Content scale inside each slot, 0.5 to 1.0.
 * @property marginPt Margin around each slot, in points.
 * @property duplex Print on both sides. Booklet needs this to work.
 * @property colorMode Force colour or mono.
 * @property pageFilter Odd or even source pages only.
 * @property paper Paper size of the physical sheet.
 * @property duplexPass AUTO, or one manual pass (fronts, then backs after you flip the stack).
 * @property reverseBacks Manual backs pass: print the back sides in reverse order. Turn off if your
 *   printer stacks output so that the sheets come out already in the right order.
 * @property rotateBacks180 Manual backs pass: rotate back sides 180 degrees. Turn on if the backs come out upside down.
 */
data class PrintOptions(
    val booklet: Boolean = false,
    val signatureSize: Int = 0,
    val pagesPerSheet: Int = 1,
    val scale: Float = 1f,
    val marginPt: Int = 18,
    val duplex: Boolean = true,
    val colorMode: ColorMode = ColorMode.DEFAULT,
    val pageFilter: PageFilter = PageFilter.ALL,
    val paper: PaperSize = PaperSize.A4,
    val duplexPass: DuplexPass = DuplexPass.AUTO,
    val reverseBacks: Boolean = true,
    val rotateBacks180: Boolean = false
) {
    init {
        require(signatureSize == 0 || signatureSize % 4 == 0) { "signatureSize must be 0 or a multiple of 4" }
        require(pagesPerSheet in setOf(1, 2, 4)) { "pagesPerSheet must be 1, 2 or 4" }
        require(scale in 0.5f..1f) { "scale must be within 0.5..1.0" }
        require(marginPt in 0..72) { "marginPt must be within 0..72" }
    }
}
