package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

/**
 * Persistent floating draggable chat bubble displaying "Mustafa" inside the badge
 * and "ABI" directly beneath it. Clamps strictly within parent bounds and persists
 * normalized (xFraction, yFraction) coordinates across sessions.
 */
@Composable
fun FloatingMustafaBubble(
    xFraction: Float,
    yFraction: Float,
    onPositionSaved: (xFraction: Float, yFraction: Float) -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val marginPx = with(density) { 10.dp.toPx() }
    val bottomSafePx = with(density) { 92.dp.toPx() }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val parentW = constraints.maxWidth.toFloat()
        val parentH = constraints.maxHeight.toFloat()
        var bubbleW by remember { mutableIntStateOf(with(density) { 64.dp.roundToPx() }) }
        var bubbleH by remember { mutableIntStateOf(with(density) { 80.dp.roundToPx() }) }

        val maxX = (parentW - bubbleW - marginPx).coerceAtLeast(marginPx)
        val maxY = (parentH - bubbleH - bottomSafePx).coerceAtLeast(marginPx)

        var offsetX by remember { mutableFloatStateOf((xFraction.coerceIn(0f, 1f) * maxX).coerceIn(marginPx, maxX)) }
        var offsetY by remember { mutableFloatStateOf((yFraction.coerceIn(0f, 1f) * maxY).coerceIn(marginPx, maxY)) }

        LaunchedEffect(maxX, maxY, xFraction, yFraction) {
            offsetX = (xFraction.coerceIn(0f, 1f) * (maxX - marginPx) + marginPx).coerceIn(marginPx, maxX)
            offsetY = (yFraction.coerceIn(0f, 1f) * (maxY - marginPx) + marginPx).coerceIn(marginPx, maxY)
        }

        Column(
            modifier = Modifier
                .offset { IntOffset(offsetX.roundToInt(), offsetY.roundToInt()) }
                .onSizeChanged {
                    bubbleW = it.width
                    bubbleH = it.height
                }
                .pointerInput(maxX, maxY) {
                    detectDragGestures(
                        onDragEnd = {
                            val normX = if (maxX > marginPx) ((offsetX - marginPx) / (maxX - marginPx)).coerceIn(0f, 1f) else 1f
                            val normY = if (maxY > marginPx) ((offsetY - marginPx) / (maxY - marginPx)).coerceIn(0f, 1f) else 0.78f
                            onPositionSaved(normX, normY)
                        }
                    ) { change, dragAmount ->
                        change.consume()
                        offsetX = (offsetX + dragAmount.x).coerceIn(marginPx, maxX)
                        offsetY = (offsetY + dragAmount.y).coerceIn(marginPx, maxY)
                    }
                }
                .clickable(onClick = onClick)
                .testTag("floating_mustafa_bubble"),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(58.dp)
                    .shadow(8.dp, CircleShape)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            colors = listOf(Color(0xFF064E3B), Color(0xFF0F766E))
                        )
                    )
                    .padding(2.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color.Transparent,
                    border = BorderStroke(1.5.dp, Color(0xFFFDE68A)),
                    modifier = Modifier.fillMaxSize()
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "Mustafa",
                            color = Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            textAlign = TextAlign.Center,
                            maxLines = 1
                        )
                    }
                }
            }
            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                shadowElevation = 2.dp
            ) {
                Text(
                    text = "ABI",
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 1.dp)
                )
            }
        }
    }
}
