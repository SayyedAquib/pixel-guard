package com.pixelguard.applock.domain.usecase

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PatternUtilsTest {

    @Test
    fun isValidPattern_accepts4To9DistinctNodes() {
        assertTrue(PatternUtils.isValidPattern("0125"))
        assertTrue(PatternUtils.isValidPattern("012587634"))
        assertTrue(PatternUtils.isValidPattern("0486"))
    }

    @Test
    fun isValidPattern_rejectsTooShortDuplicatesAndOutOfRange() {
        assertFalse(PatternUtils.isValidPattern(""))
        assertFalse(PatternUtils.isValidPattern("012"))
        assertFalse(PatternUtils.isValidPattern("0120")) // Duplicate node 0
        assertFalse(PatternUtils.isValidPattern("0129")) // Out of range 0..8
        assertFalse(PatternUtils.isValidPattern("012a")) // Non-digit
        assertFalse(PatternUtils.isValidPattern("0123456780")) // > 9 nodes
    }

    @Test
    fun resolveIntermediateNode_autoConnectsUnvisitedColinearMidpoints() {
        // Horizontal: 0 -> 2 crosses 1; 6 -> 8 crosses 7
        assertEquals(1, PatternUtils.resolveIntermediateNode(0, 2, listOf(0)))
        assertEquals(7, PatternUtils.resolveIntermediateNode(8, 6, listOf(8)))

        // Vertical: 0 -> 6 crosses 3; 1 -> 7 crosses 4
        assertEquals(3, PatternUtils.resolveIntermediateNode(0, 6, listOf(0)))
        assertEquals(4, PatternUtils.resolveIntermediateNode(1, 7, listOf(1)))

        // Diagonal: 0 -> 8 crosses 4; 2 -> 6 crosses 4
        assertEquals(4, PatternUtils.resolveIntermediateNode(0, 8, listOf(0)))
        assertEquals(4, PatternUtils.resolveIntermediateNode(2, 6, listOf(2)))
    }

    @Test
    fun resolveIntermediateNode_skipsAlreadyVisitedMidpointAndNonColinearMoves() {
        // 1 was already visited earlier (1 -> 0 -> 2): do not return 1 again
        assertNull(PatternUtils.resolveIntermediateNode(0, 2, listOf(1, 0)))
        // Knight moves have no midpoint
        assertNull(PatternUtils.resolveIntermediateNode(0, 5, listOf(0)))
        assertNull(PatternUtils.resolveIntermediateNode(1, 6, listOf(1)))
        // Adjacent nodes have no midpoint
        assertNull(PatternUtils.resolveIntermediateNode(0, 1, listOf(0)))
    }
}
