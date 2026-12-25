package com.zenvu.app.shindozk.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zenvu.app.shindozk.ui.theme.LocalStudioStrings
import kotlin.math.roundToInt

/**
 * Botão flutuante e móvel de IA (arrastável para qualquer ponto seguro da tela):
 * - Alvo tátil >= 56.dp, gesto de arraste livre com feedback háptico e bordas seguras
 * - Ícone de IA com brilho Material You, micro-selo "IA"/"AI" e anel animado durante execução
 */
@Composable
fun MovableAiButton(
    isThinking: Boolean,
    xFraction: Float,
    yFraction: Float,
    onPositionChange: (Float, Float) -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val s = LocalStudioStrings.current
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current

    val statusTopPx = with(density) { WindowInsets.statusBars.asPaddingValues().calculateTopPadding().toPx() }
    val navBottomPx = with(density) { WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding().toPx() }

    val buttonSizeDp = 58.dp
    val buttonSizePx = with(density) { buttonSizeDp.toPx() }
    val edgeMarginPx = with(density) { 12.dp.toPx() }

    var isDragging by remember { mutableStateOf(false) }
    val dragScale by animateFloatAsState(
        targetValue = if (isDragging) 1.10f else 1f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 420f),
        label = "ai_fab_drag_scale"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "ai_thinking_pulse")
    val thinkingAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1350, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ai_thinking_angle"
    )
    val haloScale by infiniteTransition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.14f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ai_halo_scale"
    )

    val primaryColor = MaterialTheme.colorScheme.primary
    val tertiaryColor = MaterialTheme.colorScheme.tertiary
    val onPrimaryColor = MaterialTheme.colorScheme.onPrimary
    val badgeBg = if (isThinking) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.secondaryContainer
    val badgeFg = if (isThinking) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onSecondaryContainer

    BoxWithConstraints(
        modifier = modifier.fillMaxSize()
    ) {
        val maxW = with(density) { maxWidth.toPx() }
        val maxH = with(density) { maxHeight.toPx() }

        val minX = edgeMarginPx
        val maxX = (maxW - buttonSizePx - edgeMarginPx).coerceAtLeast(minX)
        val minY = statusTopPx + edgeMarginPx
        val maxY = (maxH - buttonSizePx - navBottomPx - edgeMarginPx).coerceAtLeast(minY)

        val rangeX = (maxX - minX).coerceAtLeast(1f)
        val rangeY = (maxY - minY).coerceAtLeast(1f)

        var currentX by remember(xFraction, minX, maxX) {
            mutableFloatStateOf((minX + xFraction.coerceIn(0f, 1f) * rangeX).coerceIn(minX, maxX))
        }
        var currentY by remember(yFraction, minY, maxY) {
            mutableFloatStateOf((minY + yFraction.coerceIn(0f, 1f) * rangeY).coerceIn(minY, maxY))
        }

        Box(
            modifier = Modifier
                .offset { IntOffset(currentX.roundToInt(), currentY.roundToInt()) }
                .size(buttonSizeDp)
                .scale(dragScale)
                .pointerInput(minX, maxX, minY, maxY) {
                    detectDragGestures(
                        onDragStart = {
                            isDragging = true
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            currentX = (currentX + dragAmount.x).coerceIn(minX, maxX)
                            currentY = (currentY + dragAmount.y).coerceIn(minY, maxY)
                        },
                        onDragEnd = {
                            isDragging = false
                            val nextXf = ((currentX - minX) / rangeX).coerceIn(0f, 1f)
                            val nextYf = ((currentY - minY) / rangeY).coerceIn(0f, 1f)
                            onPositionChange(nextXf, nextYf)
                        },
                        onDragCancel = {
                            isDragging = false
                        }
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            if (isThinking) {
                Box(
                    modifier = Modifier
                        .size(buttonSizeDp)
                        .scale(haloScale)
                        .clip(CircleShape)
                        .background(primaryColor.copy(alpha = 0.24f))
                )
            }

            Surface(
                shape = CircleShape,
                color = Color.Transparent,
                shadowElevation = if (isDragging) 12.dp else 7.dp,
                tonalElevation = 4.dp,
                modifier = Modifier
                    .size(54.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            colors = listOf(primaryColor, tertiaryColor)
                        )
                    )
                    .border(
                        width = 1.4.dp,
                        color = onPrimaryColor.copy(alpha = 0.38f),
                        shape = CircleShape
                    )
                    .clickable {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onClick()
                    }
                    .semantics { contentDescription = s.movableAiButtonCd }
                    .testTag("editor_ai_fab")
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    if (isThinking) {
                        Canvas(modifier = Modifier.fillMaxSize().padding(3.dp)) {
                            drawArc(
                                color = onPrimaryColor.copy(alpha = 0.85f),
                                startAngle = thinkingAngle,
                                sweepAngle = 110f,
                                useCenter = false,
                                topLeft = Offset.Zero,
                                size = Size(size.width, size.height),
                                style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round)
                            )
                        }
                    }

                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = onPrimaryColor,
                        modifier = Modifier.size(25.dp)
                    )
                }
            }

            // Crisp micro-badge ("IA" / "AI") in corner for instant AI recognition
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(1.dp)
                    .clip(CircleShape)
                    .background(badgeBg)
                    .border(1.dp, primaryColor.copy(alpha = 0.45f), CircleShape)
                    .padding(horizontal = 5.dp, vertical = 1.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = s.aiFabIdle,
                    fontSize = 8.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = badgeFg
                )
            }
        }
    }
}
