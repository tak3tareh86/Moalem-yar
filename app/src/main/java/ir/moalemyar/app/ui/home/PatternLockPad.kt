package ir.moalemyar.app.ui.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import ir.moalemyar.app.ui.theme.MoalemYarColors
import kotlin.math.hypot

@Composable
internal fun PatternLockPad(
    isError: Boolean = false,
    enabled: Boolean = true,
    onPatternStarted: () -> Unit = {},
    onPatternCompleted: (List<Int>) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    val selectedNodes = remember { mutableStateListOf<Int>() }
    var currentFinger by remember { mutableStateOf<Offset?>(null) }

    val lineColor = if (isError) Color(0xFFFF6B6B) else MoalemYarColors.Gold
    val activeNodeColor = if (isError) Color(0xFFFF6B6B) else MoalemYarColors.GoldLight
    val idleDotColor = MoalemYarColors.Ivory.copy(alpha = 0.45f)
    val idleRingColor = MoalemYarColors.Gold.copy(alpha = 0.25f)

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .testTag("pattern_lock_pad")
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                val w = size.width.toFloat()
                val h = size.height.toFloat()
                val stepX = w / 3f
                val stepY = h / 3f
                val hitRadius = minOf(stepX, stepY) * 0.34f

                fun centerOf(index: Int): Offset {
                    val row = index / 3
                    val col = index % 3
                    return Offset(col * stepX + stepX / 2f, row * stepY + stepY / 2f)
                }

                fun findHitNode(pos: Offset): Int? {
                    for (idx in 0..8) {
                        val c = centerOf(idx)
                        if (hypot(pos.x - c.x, pos.y - c.y) <= hitRadius) return idx
                    }
                    return null
                }

                fun addNodeWithBridge(nextIdx: Int) {
                    if (nextIdx in selectedNodes) return
                    val lastIdx = selectedNodes.lastOrNull()
                    if (lastIdx != null) {
                        val r1 = lastIdx / 3
                        val c1 = lastIdx % 3
                        val r2 = nextIdx / 3
                        val c2 = nextIdx % 3
                        if ((r1 + r2) % 2 == 0 && (c1 + c2) % 2 == 0) {
                            val midIdx = ((r1 + r2) / 2) * 3 + ((c1 + c2) / 2)
                            if (midIdx !in selectedNodes) {
                                selectedNodes.add(midIdx)
                            }
                        }
                    }
                    selectedNodes.add(nextIdx)
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }

                detectDragGestures(
                    onDragStart = { startOffset ->
                        selectedNodes.clear()
                        currentFinger = startOffset
                        onPatternStarted()
                        findHitNode(startOffset)?.let { addNodeWithBridge(it) }
                    },
                    onDrag = { change, _ ->
                        change.consume()
                        currentFinger = change.position
                        findHitNode(change.position)?.let { addNodeWithBridge(it) }
                    },
                    onDragEnd = {
                        currentFinger = null
                        val result = selectedNodes.toList()
                        selectedNodes.clear()
                        if (result.isNotEmpty()) {
                            onPatternCompleted(result)
                        }
                    },
                    onDragCancel = {
                        currentFinger = null
                        selectedNodes.clear()
                    }
                )
            }
    ) {
        val stepX = size.width / 3f
        val stepY = size.height / 3f
        val centers = List(9) { idx ->
            val r = idx / 3
            val c = idx % 3
            Offset(c * stepX + stepX / 2f, r * stepY + stepY / 2f)
        }

        // رسم خطوط متصل بین نقاط انتخاب‌شده
        for (i in 0 until selectedNodes.size - 1) {
            drawLine(
                color = lineColor.copy(alpha = 0.85f),
                start = centers[selectedNodes[i]],
                end = centers[selectedNodes[i + 1]],
                strokeWidth = 5.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
        val lastSelected = selectedNodes.lastOrNull()
        val finger = currentFinger
        if (lastSelected != null && finger != null) {
            drawLine(
                color = lineColor.copy(alpha = 0.55f),
                start = centers[lastSelected],
                end = finger,
                strokeWidth = 4.dp.toPx(),
                cap = StrokeCap.Round
            )
        }

        // رسم ۹ نقطه شبکه
        for (idx in 0..8) {
            val c = centers[idx]
            val active = idx in selectedNodes
            drawCircle(
                color = if (active) lineColor.copy(alpha = 0.24f) else idleRingColor,
                radius = if (active) 24.dp.toPx() else 18.dp.toPx(),
                center = c
            )
            drawCircle(
                color = if (active) activeNodeColor else idleDotColor,
                radius = if (active) 9.dp.toPx() else 6.dp.toPx(),
                center = c
            )
        }
    }
}
