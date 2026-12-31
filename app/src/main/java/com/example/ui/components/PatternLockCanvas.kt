package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.theme.StudioAccent
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioDanger
import com.example.ui.theme.StudioInk
import com.example.ui.theme.StudioSurface
import kotlin.math.hypot

@Composable
fun PatternLockCanvas(
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isError: Boolean = false,
    onPatternComplete: (String) -> Unit
) {
    val haptics = LocalHapticFeedback.current
    var selectedIndices by remember { mutableStateOf(listOf<Int>()) }
    var currentFinger by remember { mutableStateOf<Offset?>(null) }

    val lineColor = if (isError) StudioDanger else StudioAccent
    val activeDotColor = if (isError) StudioDanger else StudioAccent
    val idleDotColor = StudioBorder
    val idleCoreColor = StudioInk.copy(alpha = 0.25f)
    val surfaceColor = StudioSurface

    Box(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 264.dp)
            .aspectRatio(1f)
            .clip(RoundedCornerShape(16.dp))
            .background(surfaceColor)
            .border(1.dp, if (isError) StudioDanger else StudioBorder, RoundedCornerShape(16.dp))
            .testTag("pattern_lock_canvas")
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                detectDragGestures(
                    onDragStart = { startOffset ->
                        selectedIndices = emptyList()
                        currentFinger = startOffset
                        val hit = hitTestDot(startOffset, size.width.toFloat(), size.height.toFloat())
                        if (hit != null) {
                            selectedIndices = listOf(hit)
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                    },
                    onDrag = { change, _ ->
                        change.consume()
                        val pos = change.position
                        currentFinger = pos
                        val hit = hitTestDot(pos, size.width.toFloat(), size.height.toFloat())
                        if (hit != null && hit !in selectedIndices) {
                            selectedIndices = selectedIndices + hit
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                    },
                    onDragEnd = {
                        currentFinger = null
                        if (selectedIndices.isNotEmpty()) {
                            onPatternComplete(selectedIndices.joinToString("-"))
                        }
                        selectedIndices = emptyList()
                    },
                    onDragCancel = {
                        currentFinger = null
                        selectedIndices = emptyList()
                    }
                )
            }
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                detectTapGestures { tapOffset ->
                    val hit = hitTestDot(tapOffset, size.width.toFloat(), size.height.toFloat())
                    if (hit != null) {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val centers = computeDotCenters(size.width, size.height)
            val outerRadius = size.minDimension * 0.088f
            val innerRadius = size.minDimension * 0.032f
            val strokeWidth = size.minDimension * 0.024f

            for (i in 0 until selectedIndices.size - 1) {
                val from = centers[selectedIndices[i]]
                val to = centers[selectedIndices[i + 1]]
                drawLine(
                    color = lineColor,
                    start = from,
                    end = to,
                    strokeWidth = strokeWidth,
                    cap = StrokeCap.Round
                )
            }

            val activeEnd = currentFinger
            if (activeEnd != null && selectedIndices.isNotEmpty()) {
                val last = centers[selectedIndices.last()]
                drawLine(
                    color = lineColor.copy(alpha = 0.55f),
                    start = last,
                    end = activeEnd,
                    strokeWidth = strokeWidth * 0.75f,
                    cap = StrokeCap.Round
                )
            }

            centers.forEachIndexed { idx, center ->
                val isSelected = idx in selectedIndices
                drawCircle(
                    color = if (isSelected) activeDotColor.copy(alpha = 0.14f) else surfaceColor,
                    radius = outerRadius,
                    center = center
                )
                drawCircle(
                    color = if (isSelected) activeDotColor else idleDotColor,
                    radius = outerRadius,
                    center = center,
                    style = Stroke(width = if (isSelected) 2.5.dp.toPx() else 1.5.dp.toPx())
                )
                drawCircle(
                    color = if (isSelected) activeDotColor else idleCoreColor,
                    radius = if (isSelected) innerRadius * 1.25f else innerRadius,
                    center = center
                )
            }
        }
    }
}

private fun computeDotCenters(width: Float, height: Float): List<Offset> {
    val paddingX = width * 0.18f
    val paddingY = height * 0.18f
    val stepX = (width - paddingX * 2f) / 2f
    val stepY = (height - paddingY * 2f) / 2f
    val points = mutableListOf<Offset>()
    for (row in 0..2) {
        for (col in 0..2) {
            points.add(Offset(paddingX + col * stepX, paddingY + row * stepY))
        }
    }
    return points
}

private fun hitTestDot(pos: Offset, width: Float, height: Float): Int? {
    val centers = computeDotCenters(width, height)
    val hitRadius = minOf(width, height) * 0.145f
    for (i in centers.indices) {
        val c = centers[i]
        if (hypot(pos.x - c.x, pos.y - c.y) <= hitRadius) return i
    }
    return null
}
