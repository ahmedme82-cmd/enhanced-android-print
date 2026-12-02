package com.enhancedprint.print

/**
 * One side of a physical sheet. [slots] holds zero-based source page indexes in
 * slot order (row by row, left to right). A null slot is a blank page.
 */
data class SheetSide(val slots: List<Int?>)

/** Pure imposition logic. No Android dependencies, so it is unit-testable on the JVM. */
object BookletImposer {

    /** Applies the odd/even filter. Returns zero-based indexes of source pages to print. */
    fun filterPages(pageCount: Int, filter: PageFilter): List<Int> =
        (0 until pageCount).filter {
            when (filter) {
                PageFilter.ALL -> true
                PageFilter.ODD_ONLY -> (it + 1) % 2 == 1   // 1st, 3rd, ... page
                PageFilter.EVEN_ONLY -> (it + 1) % 2 == 0
            }
        }

    /**
     * Saddle-stitch order for [pages] (already filtered). Each signature is padded with
     * blanks to a multiple of 4. Output is a flat list of sheet sides: front, back, front, back...
     * Each side has two slots: [left, right].
     *
     * For a 4-page signature (a b c d): front = [d, a], back = [b, c].
     */
    fun booklet(pages: List<Int>, signatureSize: Int = 0): List<SheetSide> {
        if (pages.isEmpty()) return emptyList()
        val sigPages = if (signatureSize <= 0) roundUp4(pages.size) else signatureSize
        val sides = ArrayList<SheetSide>()
        var start = 0
        while (start < pages.size) {
            val chunk = pages.subList(start, minOf(start + sigPages, pages.size))
            val n = roundUp4(chunk.size)
            fun page(i: Int): Int? = if (i < chunk.size) chunk[i] else null
            for (s in 0 until n / 4) {
                sides += SheetSide(listOf(page(n - 1 - 2 * s), page(2 * s)))        // front
                sides += SheetSide(listOf(page(2 * s + 1), page(n - 2 - 2 * s)))    // back
            }
            start += sigPages
        }
        return sides
    }

    /**
     * Plain N-up (1, 2 or 4 pages per side), reading order. Blank-padded on the last side.
     * With [duplex] the sides are still listed front, back, front, back in order.
     */
    fun nUp(pages: List<Int>, perSheet: Int): List<SheetSide> {
        require(perSheet in setOf(1, 2, 4))
        return pages.chunked(perSheet).map { chunk ->
            SheetSide(List(perSheet) { chunk.getOrNull(it) })
        }
    }

    /**
     * Manual duplex. [sides] alternate front, back, front, back. FRONTS keeps the fronts in order.
     * BACKS keeps the backs, reversed when [reverseBacks] is true. AUTO returns all sides.
     */
    fun manualPass(sides: List<SheetSide>, pass: DuplexPass, reverseBacks: Boolean): List<SheetSide> = when (pass) {
        DuplexPass.AUTO -> sides
        DuplexPass.MANUAL_FRONTS -> sides.filterIndexed { i, _ -> i % 2 == 0 }
        DuplexPass.MANUAL_BACKS ->
            sides.filterIndexed { i, _ -> i % 2 == 1 }.let { if (reverseBacks) it.reversed() else it }
    }

    /** Entry point that picks the right layout from [options]. */
    fun impose(pageCount: Int, options: PrintOptions): List<SheetSide> {
        val pages = filterPages(pageCount, options.pageFilter)
        val sides = if (options.booklet) booklet(pages, options.signatureSize)
        else nUp(pages, options.pagesPerSheet)
        return manualPass(sides, options.duplexPass, options.reverseBacks)
    }

    /** Slots per side and whether the sheet is landscape, for the given options. */
    fun slotsPerSide(options: PrintOptions): Int = if (options.booklet) 2 else options.pagesPerSheet

    fun isLandscape(options: PrintOptions): Boolean = options.booklet || options.pagesPerSheet == 2

    private fun roundUp4(n: Int) = (n + 3) / 4 * 4
}
