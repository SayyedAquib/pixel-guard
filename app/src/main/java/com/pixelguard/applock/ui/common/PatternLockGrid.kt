package com.pixelguard.applock.ui.common

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.pixelguard.applock.domain.usecase.PatternUtils
import com.pixelguard.applock.ui.theme.semanticColors
import kotlin.math.hypot

/**
 * Reusable Material 3 Expressive 3x3 unlock pattern canvas supporting standard Android
 * auto-connect geometry, stealth path hiding, haptic ticks, and scroll/sheet pointer isolation.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun PatternLockGrid(
    modifier: Modifier = Modifier,
    maxSize: Dp = 276.dp,
    enabled: Boolean = true,
    isHidePath: Boolean = false,
    isHapticsEnabled: Boolean = true,
    isAnimationsEnabled: Boolean = true,
    isError: Boolean = false,
    isSuccess: Boolean = false,
    resetKey: Int = 0,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    dotRestingColor: Color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
    minNodes: Int = PatternUtils.MIN_PATTERN_LENGTH,
    gridContentDescription: String = "Pattern Lock Grid",
    gridTestTag: String = "pattern_lock_grid",
    onPatternStarted: () -> Unit = {},
    onPatternChanged: (String) -> Unit = {},
    onPatternTooShort: () -> Unit = {},
    onPatternCompleted: (String) -> Unit
) {
    val context = LocalContext.current
    val hapticManager = remember(context) { HapticManager(context) }

    val activeNodes = remember { mutableStateListOf<Int>() }
    var retainedNodes by remember { mutableStateOf<List<Int>>(emptyList()) }
    var pointerPosition by remember { mutableStateOf<Offset?>(null) }
    var isDragging by remember { mutableStateOf(false) }

    LaunchedEffect(resetKey) {
        if (!isDragging) {
            activeNodes.clear()
            retainedNodes = emptyList()
            pointerPosition = null
        }
    }

    val currentEnabled by rememberUpdatedState(enabled)
    val currentHaptics by rememberUpdatedState(isHapticsEnabled)
    val currentMinNodes by rememberUpdatedState(minNodes)
    val currentOnStarted by rememberUpdatedState(onPatternStarted)
    val currentOnChanged by rememberUpdatedState(onPatternChanged)
    val currentOnTooShort by rememberUpdatedState(onPatternTooShort)
    val currentOnCompleted by rememberUpdatedState(onPatternCompleted)

    val displayedNodes: List<Int> = if (isDragging || activeNodes.isNotEmpty()) {
        activeNodes
    } else {
        retainedNodes
    }

    val errorColor = MaterialTheme.colorScheme.error
    val successColor = MaterialTheme.semanticColors.success
    val activeStrokeColor = when {
        isError -> errorColor
        isSuccess -> successColor
        else -> accentColor
    }

    val nodeScales = (0 until PatternUtils.NODE_COUNT).map { index ->
        val selected = !isHidePath && displayedNodes.contains(index)
        animateFloatAsState(
            targetValue = if (selected) 1.38f else 1.0f,
            animationSpec = if (isAnimationsEnabled) {
                MaterialTheme.motionScheme.fastSpatialSpec()
            } else {
                snap()
            },
            label = "pattern_node_scale_$index"
        ).value
    }

    BoxWithConstraints(
        modifier = modifier
            .sizeIn(maxWidth = maxSize, maxHeight = maxSize)
            .aspectRatio(1f)
            .testTag(gridTestTag)
            .semantics { contentDescription = gridContentDescription }
    ) {
        val density = LocalDensity.current
        val boxWidthPx = with(density) { maxWidth.toPx() }
        val boxHeightPx = with(density) { maxHeight.toPx() }
        val sidePx = minOf(boxWidthPx, boxHeightPx)
        val paddingPx = sidePx * 0.14f
        val stepPx = ((sidePx - 2f * paddingPx) / 2f).coerceAtLeast(1f)
        val hitRadiusPx = stepPx * 0.40f
        val restingDotRadiusPx = with(density) { 7.dp.toPx() }
        val activeHaloRadiusPx = with(density) { 21.dp.toPx() }
        val lineStrokeWidthPx = with(density) { 4.5.dp.toPx() }

        val nodeCenters = remember(sidePx) {
            List(PatternUtils.NODE_COUNT) { idx ->
                val row = idx / PatternUtils.GRID_SIZE
                val col = idx % PatternUtils.GRID_SIZE
                Offset(
                    x = paddingPx + col * stepPx,
                    y = paddingPx + row * stepPx
                )
            }
        }

        fun findHitNode(point: Offset): Int? {
            for (idx in nodeCenters.indices) {
                val center = nodeCenters[idx]
                if (hypot(point.x - center.x, point.y - center.y) <= hitRadiusPx) {
                    return idx
                }
            }
            return null
        }

        fun appendNode(nodeIndex: Int) {
            if (activeNodes.contains(nodeIndex)) return
            val last = activeNodes.lastOrNull()
            if (last != null) {
                val mid = PatternUtils.resolveIntermediateNode(last, nodeIndex, activeNodes)
                if (mid != null && !activeNodes.contains(mid)) {
                    activeNodes.add(mid)
                    hapticManager.keypadTick(currentHaptics)
                }
            }
            activeNodes.add(nodeIndex)
            hapticManager.keypadTick(currentHaptics)
            currentOnChanged(PatternUtils.encodeNodes(activeNodes))
        }

        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(nodeCenters, hitRadiusPx, enabled) {
                    if (!currentEnabled) return@pointerInput
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        down.consume()

                        retainedNodes = emptyList()
                        activeNodes.clear()
                        isDragging = true
                        pointerPosition = down.position
                        currentOnStarted()

                        findHitNode(down.position)?.let { appendNode(it) }

                        while (isDragging) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id }
                                ?: event.changes.firstOrNull()
                            if (change == null || !change.pressed) {
                                change?.consume()
                                isDragging = false
                            } else {
                                change.consume()
                                pointerPosition = change.position
                                findHitNode(change.position)?.let { appendNode(it) }
                            }
                        }

                        pointerPosition = null
                        val captured = activeNodes.toList()
                        activeNodes.clear()
                        if (captured.isEmpty()) {
                            return@awaitEachGesture
                        }
                        if (captured.size < currentMinNodes) {
                            retainedNodes = emptyList()
                            currentOnTooShort()
                        } else {
                            retainedNodes = captured
                            currentOnCompleted(PatternUtils.encodeNodes(captured))
                        }
                    }
                }
        ) {
            // Draw path lines only when path visibility is enabled
            if (!isHidePath && displayedNodes.isNotEmpty()) {
                val path = Path().apply {
                    val first = nodeCenters[displayedNodes.first()]
                    moveTo(first.x, first.y)
                    for (i in 1 until displayedNodes.size) {
                        val center = nodeCenters[displayedNodes[i]]
                        lineTo(center.x, center.y)
                    }
                    val tail = if (isDragging) pointerPosition else null
                    if (tail != null) {
                        lineTo(tail.x, tail.y)
                    }
                }
                drawPath(
                    path = path,
                    color = activeStrokeColor.copy(alpha = 0.72f),
                    style = Stroke(
                        width = lineStrokeWidthPx,
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )
            }

            // Draw the 3x3 nodes
            for (idx in nodeCenters.indices) {
                val center = nodeCenters[idx]
                val isSelected = !isHidePath && displayedNodes.contains(idx)
                val scale = nodeScales[idx]

                if (isSelected) {
                    drawCircle(
                        color = activeStrokeColor.copy(alpha = 0.22f),
                        radius = activeHaloRadiusPx * scale * 0.82f,
                        center = center
                    )
                }

                drawCircle(
                    color = if (isSelected) activeStrokeColor else dotRestingColor,
                    radius = restingDotRadiusPx * scale,
                    center = center
                )
            }
        }
    }
}
