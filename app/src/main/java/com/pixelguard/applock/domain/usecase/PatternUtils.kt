package com.pixelguard.applock.domain.usecase

/**
 * Geometry and validation rules for the standard Android 3x3 (0..8 row-major) unlock pattern.
 */
object PatternUtils {
    const val GRID_SIZE = 3
    const val NODE_COUNT = GRID_SIZE * GRID_SIZE
    const val MIN_PATTERN_LENGTH = 4

    /**
     * Validates a canonical pattern string: 4 to 9 distinct node indices in `'0'..'8'`.
     */
    fun isValidPattern(pattern: String): Boolean {
        if (pattern.length !in MIN_PATTERN_LENGTH..NODE_COUNT) return false
        if (!pattern.all { it in '0'..'8' }) return false
        return pattern.toSet().size == pattern.length
    }

    /**
     * Returns the unvisited colinear midpoint node between [from] and [to] on a 3x3 grid,
     * following standard Android pattern auto-connect behavior (e.g., 0->2 includes 1 unless
     * 1 was already visited earlier in [visited]).
     */
    fun resolveIntermediateNode(from: Int, to: Int, visited: List<Int>): Int? {
        if (from !in 0 until NODE_COUNT || to !in 0 until NODE_COUNT || from == to) return null
        val rowA = from / GRID_SIZE
        val colA = from % GRID_SIZE
        val rowB = to / GRID_SIZE
        val colB = to % GRID_SIZE

        if ((rowA + rowB) % 2 != 0 || (colA + colB) % 2 != 0) return null
        val midRow = (rowA + rowB) / 2
        val midCol = (colA + colB) / 2
        val mid = midRow * GRID_SIZE + midCol
        return if (mid != from && mid != to && !visited.contains(mid)) mid else null
    }

    /**
     * Encodes an ordered list of 0..8 node indices into its canonical string representation.
     */
    fun encodeNodes(nodes: List<Int>): String = nodes.joinToString(separator = "")
}
