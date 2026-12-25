package com.zenvu.app.shindozk.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.zenvu.app.shindozk.data.Config
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Rich animated artwork for Home screen trending template cards matching the vibrant aesthetic
 * of the reference template cards.
 */
@Composable
fun TemplateArtworkCanvas(
    styleIndex: Int,
    modifier: Modifier = Modifier
) {
    val (c1, c2, c3) = when (styleIndex % 7) {
        0 -> Triple(Color(0xFF1D4ED8), Color(0xFF7C3AED), Color(0xFF38BDF8))
        1 -> Triple(Color(0xFFEC4899), Color(0xFFF59E0B), Color(0xFF7C3AED))
        2 -> Triple(Color(0xFF06B6D4), Color(0xFF6366F1), Color(0xFFF472B6))
        3 -> Triple(Color(0xFF10B981), Color(0xFF0EA5E9), Color(0xFFA3E635))
        4 -> Triple(Color(0xFF8B5CF6), Color(0xFFEC4899), Color(0xFF38BDF8))
        5 -> Triple(Color(0xFFF97316), Color(0xFFEF4444), Color(0xFFFACC15))
        else -> Triple(Color(0xFF3B82F6), Color(0xFF06B6D4), Color(0xFF8B5CF6))
    }

    val inf = rememberInfiniteTransition(label = "tpl_art_$styleIndex")
    val phase by inf.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(3400, easing = LinearEasing), RepeatMode.Restart),
        label = "p"
    )

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w * 0.5f
        val cy = h * 0.48f
        val minDim = min(w, h)

        // Vibrant diagonal base gradient
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(c1, c2, c3.copy(alpha = 0.85f)),
                start = Offset(0f, 0f),
                end = Offset(w, h)
            )
        )

        // Layered soft radial blooms for depth
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color.White.copy(alpha = 0.30f), Color.Transparent),
                center = Offset(w * 0.22f, h * 0.20f),
                radius = minDim * 0.65f
            ),
            radius = minDim * 0.65f,
            center = Offset(w * 0.22f, h * 0.20f)
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(c3.copy(alpha = 0.55f), Color.Transparent),
                center = Offset(w * 0.82f, h * 0.72f),
                radius = minDim * 0.70f
            ),
            radius = minDim * 0.70f,
            center = Offset(w * 0.82f, h * 0.72f)
        )

        // Stylized visualizer geometry
        when (styleIndex % 7) {
            Config.STYLE_NCS -> {
                val rBase = minDim * 0.22f
                val bars = 24
                for (i in 0 until bars) {
                    val a = i * (2f * PI / bars).toFloat() + phase * 0.3f
                    val amp = 0.3f + 0.7f * (0.5f + 0.5f * sin(phase * 2f + i * 0.75f))
                    drawLine(
                        color = Color.White.copy(alpha = 0.90f),
                        start = Offset(cx + cos(a) * rBase, cy + sin(a) * rBase),
                        end = Offset(cx + cos(a) * (rBase + minDim * 0.19f * amp), cy + sin(a) * (rBase + minDim * 0.19f * amp)),
                        strokeWidth = 4f,
                        cap = StrokeCap.Round
                    )
                }
                drawCircle(Color.Black.copy(alpha = 0.32f), rBase * 0.86f, Offset(cx, cy))
                drawCircle(Color.White, rBase * 0.86f, Offset(cx, cy), style = Stroke(3f))
            }
            Config.STYLE_TRAP -> {
                val path = Path()
                val pts = 20
                for (i in 0..pts) {
                    val a = i * (2f * PI / pts).toFloat()
                    val wave = 0.5f + 0.5f * sin(phase * 2.2f + i * 0.9f)
                    val r = minDim * (0.20f + 0.18f * wave)
                    val px = cx + cos(a) * r
                    val py = cy + sin(a) * r
                    if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
                }
                path.close()
                drawPath(path, Color.White.copy(alpha = 0.34f))
                drawPath(path, Color.White, style = Stroke(4f))
                drawCircle(Color.Black.copy(alpha = 0.35f), minDim * 0.17f, Offset(cx, cy))
            }
            Config.STYLE_BARS, Config.STYLE_MIRROR -> {
                val n = 11
                val barW = (w * 0.68f) / n
                val sx = w * 0.16f
                for (i in 0 until n) {
                    val bh = h * (0.12f + 0.36f * (0.5f + 0.5f * sin(phase * 2.2f + i * 0.65f)))
                    val top = if (styleIndex % 7 == Config.STYLE_MIRROR) cy - bh * 0.5f else h * 0.70f - bh
                    drawRoundRect(
                        color = Color.White.copy(alpha = 0.92f),
                        topLeft = Offset(sx + i * barW + 2f, top),
                        size = Size(barW - 4f, bh),
                        cornerRadius = CornerRadius(6f, 6f)
                    )
                }
            }
            else -> {
                for (ring in 1..3) {
                    val pulse = sin(phase * 1.8f + ring * 1.1f) * minDim * 0.03f
                    drawCircle(
                        color = Color.White.copy(alpha = 0.92f - ring * 0.2f),
                        radius = minDim * (0.12f * ring) + pulse,
                        center = Offset(cx, cy),
                        style = Stroke(width = 3.5f)
                    )
                }
                drawCircle(Color.White, minDim * 0.08f, Offset(cx, cy))
            }
        }

        // Bottom readable scrim for template caption
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.68f)),
                startY = h * 0.45f,
                endY = h
            )
        )
    }
}

@Composable
fun StyleMiniArt(
    styleIndex: Int,
    primaryColor: Color,
    secondaryColor: Color,
    modifier: Modifier = Modifier
) {
    val inf = rememberInfiniteTransition(label = "style_art_$styleIndex")
    val phase by inf.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Restart),
        label = "phase"
    )

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w * 0.5f
        val cy = h * 0.5f
        val rMin = min(w, h) * 0.25f

        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(primaryColor.copy(alpha = 0.24f), Color(0xFF0A0C12)),
                center = Offset(cx, cy),
                radius = min(w, h) * 0.78f
            )
        )

        when (styleIndex) {
            Config.STYLE_NCS -> {
                val n = 20
                for (i in 0 until n) {
                    val ang = i * (2f * PI / n).toFloat() + phase * 0.35f
                    val amp = 0.25f + 0.75f * (0.5f + 0.5f * sin(phase * 2f + i * 0.7f))
                    val r0 = rMin * 0.85f
                    val r1 = r0 + rMin * 0.82f * amp
                    val col = if (i % 2 == 0) primaryColor else secondaryColor
                    drawLine(
                        color = col,
                        start = Offset(cx + cos(ang) * r0, cy + sin(ang) * r0),
                        end = Offset(cx + cos(ang) * r1, cy + sin(ang) * r1),
                        strokeWidth = 3f,
                        cap = StrokeCap.Round
                    )
                }
                drawCircle(primaryColor.copy(alpha = 0.85f), rMin * 0.58f, Offset(cx, cy), style = Stroke(2.2f))
            }
            Config.STYLE_TRAP -> {
                val path = Path()
                val pts = 24
                for (i in 0..pts) {
                    val ang = i * (2f * PI / pts).toFloat()
                    val wave = 0.5f + 0.5f * sin(phase * 2.5f + i * 0.9f)
                    val r = rMin * (0.85f + 0.65f * wave)
                    val px = cx + cos(ang) * r
                    val py = cy + sin(ang) * r
                    if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
                }
                path.close()
                drawPath(path, primaryColor.copy(alpha = 0.35f))
                drawPath(path, secondaryColor, style = Stroke(width = 3f))
                drawCircle(Color(0xFF0A0C12), rMin * 0.58f, Offset(cx, cy))
                drawCircle(primaryColor, rMin * 0.58f, Offset(cx, cy), style = Stroke(2.5f))
            }
            Config.STYLE_CHILL -> {
                val path = Path()
                val steps = 28
                for (i in 0..steps) {
                    val u = i / steps.toFloat()
                    val x = w * 0.10f + u * w * 0.80f
                    val y = cy + sin(u * 4f * PI.toFloat() + phase * 1.5f) * h * 0.18f
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                drawPath(path, primaryColor, style = Stroke(width = 3.5f, cap = StrokeCap.Round))
                drawCircle(secondaryColor.copy(alpha = 0.45f), rMin * 0.55f, Offset(cx, cy), style = Stroke(2f))
            }
            Config.STYLE_BARS -> {
                val bars = 12
                val totalW = w * 0.78f
                val step = totalW / bars
                val startX = (w - totalW) * 0.5f
                for (i in 0 until bars) {
                    val bh = h * (0.20f + 0.54f * (0.5f + 0.5f * sin(phase * 2.2f + i * 0.55f)))
                    val col = if (i % 2 == 0) primaryColor else secondaryColor
                    drawRoundRect(
                        color = col,
                        topLeft = Offset(startX + i * step + 1.5f, h * 0.82f - bh),
                        size = Size(step - 3f, bh),
                        cornerRadius = CornerRadius(3f, 3f)
                    )
                }
            }
            Config.STYLE_ORBIT -> {
                drawCircle(primaryColor, rMin * 0.52f, Offset(cx, cy))
                drawCircle(secondaryColor.copy(alpha = 0.5f), rMin * 1.25f, Offset(cx, cy), style = Stroke(2f))
                for (i in 0 until 5) {
                    val a = phase + i * (2f * PI / 5f).toFloat()
                    drawCircle(
                        if (i % 2 == 0) secondaryColor else primaryColor,
                        4.5f,
                        Offset(cx + cos(a) * rMin * 1.25f, cy + sin(a) * rMin * 1.25f)
                    )
                }
            }
            Config.STYLE_MIRROR -> {
                val bars = 11
                val step = (w * 0.78f) / bars
                val startX = w * 0.11f
                for (i in 0 until bars) {
                    val bh = h * (0.14f + 0.34f * (0.5f + 0.5f * sin(phase * 2.3f + i * 0.6f)))
                    drawLine(
                        color = if (i % 2 == 0) primaryColor else secondaryColor,
                        start = Offset(startX + i * step + step * 0.5f, cy - bh),
                        end = Offset(startX + i * step + step * 0.5f, cy + bh),
                        strokeWidth = 3.5f,
                        cap = StrokeCap.Round
                    )
                }
            }
            else -> {
                for (ring in 1..3) {
                    val pulse = 0.15f * sin(phase * 2f + ring)
                    drawCircle(
                        color = if (ring % 2 == 1) primaryColor else secondaryColor,
                        radius = rMin * (0.48f * ring + pulse),
                        center = Offset(cx, cy),
                        style = Stroke(width = 2.6f)
                    )
                }
            }
        }
    }
}

@Composable
fun ParticleMiniArt(
    particleStyle: Int,
    primaryColor: Color,
    secondaryColor: Color,
    modifier: Modifier = Modifier
) {
    val inf = rememberInfiniteTransition(label = "part_$particleStyle")
    val t by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2200, easing = LinearEasing), RepeatMode.Restart),
        label = "t"
    )

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        drawRect(Color(0xFF0A0C12))
        val count = 14
        for (i in 0 until count) {
            val seed = (i * 0.618f) % 1f
            val col = if (i % 2 == 0) primaryColor else secondaryColor
            when (particleStyle) {
                Config.PARTICLE_RAIN -> {
                    val x = w * (0.1f + 0.8f * seed)
                    val y = ((h * (seed + t)) % h)
                    drawLine(col.copy(alpha = 0.8f), Offset(x, y), Offset(x - 3f, y + 10f), strokeWidth = 2.2f)
                }
                Config.PARTICLE_BOKEH -> {
                    val x = w * (0.15f + 0.7f * ((seed + 0.12f * sin(t * 6.28f + i)) % 1f))
                    val y = h * (0.2f + 0.6f * cos(t * 6.28f + i * 0.8f) * 0.5f + 0.3f)
                    drawCircle(col.copy(alpha = 0.35f), 8f + (i % 3) * 3f, Offset(x, y))
                }
                Config.PARTICLE_ORBIT -> {
                    val ang = t * 6.28f + i * 0.45f
                    val r = min(w, h) * (0.16f + 0.22f * seed)
                    drawCircle(col, 3.2f, Offset(w * 0.5f + cos(ang) * r, h * 0.5f + sin(ang) * r))
                }
                else -> {
                    val x = w * (0.1f + 0.8f * seed)
                    val y = h * (0.88f - ((seed * 0.7f + t) % 0.76f))
                    drawCircle(col.copy(alpha = 0.85f), 2.5f + (i % 3), Offset(x, y))
                }
            }
        }
    }
}

@Composable
fun RatioMiniIcon(ratioIndex: Int, active: Boolean, modifier: Modifier = Modifier) {
    val strokeColor = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val (rw, rh) = when (ratioIndex) {
            Config.RATIO_16_9 -> w * 0.82f to h * 0.48f
            Config.RATIO_1_1 -> min(w, h) * 0.64f to min(w, h) * 0.64f
            else -> w * 0.48f to h * 0.84f
        }
        drawRoundRect(
            color = strokeColor.copy(alpha = if (active) 0.22f else 0.08f),
            topLeft = Offset((w - rw) * 0.5f, (h - rh) * 0.5f),
            size = Size(rw, rh),
            cornerRadius = CornerRadius(5f, 5f)
        )
        drawRoundRect(
            color = strokeColor,
            topLeft = Offset((w - rw) * 0.5f, (h - rh) * 0.5f),
            size = Size(rw, rh),
            cornerRadius = CornerRadius(5f, 5f),
            style = Stroke(width = 2.6f)
        )
    }
}

@Composable
fun LogoCornerPicker(
    selectedPosition: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val labels = Config.LOGO_POS_NAMES
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            for (pos in listOf(Config.LOGO_TOP_LEFT, Config.LOGO_TOP_RIGHT)) {
                CornerChip(
                    label = labels[pos],
                    selected = selectedPosition == pos,
                    onClick = { onSelect(pos) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            for (pos in listOf(Config.LOGO_BOTTOM_LEFT, Config.LOGO_BOTTOM_RIGHT)) {
                CornerChip(
                    label = labels[pos],
                    selected = selectedPosition == pos,
                    onClick = { onSelect(pos) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun CornerChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bg = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh
    val border = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
    val fg = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .height(44.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = fg
        )
    }
}
