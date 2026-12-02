package com.enhancedprint.print

import org.junit.Assert.assertEquals
import org.junit.Test

class BookletImposerTest {

    @Test fun fourPages() {
        val s = BookletImposer.booklet(listOf(0, 1, 2, 3))
        assertEquals(listOf(listOf(3, 0), listOf(1, 2)), s.map { it.slots })
    }

    @Test fun eightPages() {
        val s = BookletImposer.booklet((0..7).toList()).map { it.slots }
        assertEquals(
            listOf(listOf(7, 0), listOf(1, 6), listOf(5, 2), listOf(3, 4)), s
        )
    }

    @Test fun padsToMultipleOfFour() {
        val s = BookletImposer.booklet((0..4).toList()).map { it.slots }  // 5 pages -> padded to 8, so 4 sides
        assertEquals(4, s.size)
        assertEquals(listOf(null, 0), s[0])        // front left is a blank (padding)
        assertEquals(listOf(1, null), s[1])
        assertEquals(listOf(null, 2), s[2])
        assertEquals(listOf(3, 4), s[3])
    }

    @Test fun signaturesAreIndependent() {
        val s = BookletImposer.booklet((0..11).toList(), signatureSize = 8).map { it.slots }
        assertEquals(6, s.size)                    // 8 pages = 4 sides, then 4 pages = 2 sides
        assertEquals(listOf(7, 0), s[0])
        // second signature holds pages 8..11 (4 pages), sides 5 and 6
        assertEquals(listOf(11, 8), s[4])
        assertEquals(listOf(9, 10), s[5])
    }

    @Test fun oddEvenFilter() {
        assertEquals(listOf(0, 2, 4), BookletImposer.filterPages(5, PageFilter.ODD_ONLY))
        assertEquals(listOf(1, 3), BookletImposer.filterPages(5, PageFilter.EVEN_ONLY))
    }

    @Test fun nUp() {
        val s = BookletImposer.nUp((0..4).toList(), 4).map { it.slots }
        assertEquals(listOf(listOf(0, 1, 2, 3), listOf(4, null, null, null)), s)
    }

    @Test fun manualFrontsThenBacks() {
        val sides = BookletImposer.booklet((0..7).toList())
        val fronts = BookletImposer.manualPass(sides, DuplexPass.MANUAL_FRONTS, true).map { it.slots }
        assertEquals(listOf(listOf(7, 0), listOf(5, 2)), fronts)
        val backs = BookletImposer.manualPass(sides, DuplexPass.MANUAL_BACKS, true).map { it.slots }
        assertEquals(listOf(listOf(3, 4), listOf(1, 6)), backs)
        val backsInOrder = BookletImposer.manualPass(sides, DuplexPass.MANUAL_BACKS, false).map { it.slots }
        assertEquals(listOf(listOf(1, 6), listOf(3, 4)), backsInOrder)
    }
}
