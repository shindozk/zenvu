package com.zenvu.app.shindozk.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zenvu.app.shindozk.data.EffectClip
import com.zenvu.app.shindozk.ui.theme.JetBrainsMonoFont
import com.zenvu.app.shindozk.ui.theme.LocalStudioPalette
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToLong

private enum class TimelineDragTarget {
    NONE,
    SCRUB,
    TRIM_LEFT,
    TRIM_RIGHT,
    EFFECT_MOVE,
    EFFECT_LEFT,
    EFFECT_RIGHT
}

@Composable
fun CapCutTimeline(
    durationMs: Long,
    positionMs: Long,
    trimStartMs: Long,
    trimEndMs: Long,
    peaks: FloatArray,
    effectClips: List<EffectClip>,
    selectedEffectIndex: Int,
    zoom: Float,
    heightDp: Float,
    onHeightChange: (Float) -> Unit,
    onSeek: (Long) -> Unit,
    onTrimChange: (Long, Long) -> Unit,
    onSelectEffect: (Int) -> Unit,
    onEffectClipsChange: (List<EffectClip>, Boolean) -> Unit,
    onZoomChange: (Float) -> Unit,
    onAddEffectClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val studio = LocalStudioPalette.current
    val primaryColor = MaterialTheme.colorScheme.primary
    val accentCyan = studio.accentCyan
    val density = LocalDensity.current
    val textMeasurer = rememberTextMeasurer()

    val safeDuration = max(4000L, durationMs)
    val effectiveTrimEnd = if (trimEndMs > trimStartMs + 500L) trimEndMs else safeDuration

    var scrollFraction by remember { mutableFloatStateOf(0f) }
    var dragTarget by remember { mutableStateOf(TimelineDragTarget.NONE) }
    var dragClipIndex by remember { mutableIntStateOf(-1) }
    var initialClipStart by remember { mutableStateOf(0L) }
    var initialClipEnd by remember { mutableStateOf(0L) }
    var totalDragDx by remember { mutableFloatStateOf(0f) }
    var currentClipsBuffer by remember(effectClips) { mutableStateOf(effectClips) }

    val trackPadPx = with(density) { 18.dp.toPx() }
    val handleHitPx = with(density) { 26.dp.toPx() }
    val rulerHeightPx = with(density) { 22.dp.toPx() }
    val audioLaneTopPx = with(density) { 28.dp.toPx() }
    val audioLaneHeightPx = with(density) { 46.dp.toPx() }
    val effectLaneTopPx = with(density) { 82.dp.toPx() }
    val effectLaneHeightPx = with(density) { 30.dp.toPx() }
    val effectLaneGapPx = with(density) { 5.dp.toPx() }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(studio.timelineBg)
    ) {
        // Vertical resize grip bar between transport and timeline
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(18.dp)
                .pointerInput(Unit) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        val deltaDp = dragAmount.y / density.density
                        onHeightChange((heightDp - deltaDp).coerceIn(132f, 240f))
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .width(42.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Color.White.copy(alpha = 0.22f))
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(heightDp.dp)
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("timeline_canvas")
                    .semantics { contentDescription = "Linha do tempo de áudio e efeitos" }
                    .pointerInput(safeDuration, zoom, scrollFraction) {
                        detectTransformGestures { _, pan, gestureZoom, _ ->
                            if (abs(gestureZoom - 1f) > 0.02f) {
                                val nextZoom = (zoom * gestureZoom).coerceIn(1f, 5f)
                                onZoomChange(nextZoom)
                                if (nextZoom <= 1.01f) scrollFraction = 0f
                            } else if (zoom > 1.05f && abs(pan.x) > 1f) {
                                val trackW = max(1f, size.width - trackPadPx * 2f) * zoom
                                val maxScroll = max(0f, 1f - 1f / zoom)
                                val deltaFrac = -pan.x / trackW
                                scrollFraction = (scrollFraction + deltaFrac).coerceIn(0f, maxScroll)
                            }
                        }
                    }
                    .pointerInput(safeDuration, zoom, scrollFraction, effectClips, trimStartMs, effectiveTrimEnd) {
                        detectTapGestures { offset ->
                            val viewW = max(1f, size.width - trackPadPx * 2f)
                            val totalW = viewW * zoom
                            val originX = trackPadPx - scrollFraction * totalW

                            fun xToMs(px: Float): Long {
                                val frac = ((px - originX) / totalW).coerceIn(0f, 1f)
                                return (frac * safeDuration).roundToLong()
                            }

                            val tapMs = xToMs(offset.x)
                            if (offset.y >= effectLaneTopPx) {
                                val lane = ((offset.y - effectLaneTopPx) / (effectLaneHeightPx + effectLaneGapPx)).toInt()
                                val hitIdx = effectClips.indexOfFirst { clip ->
                                    val cIdx = effectClips.indexOf(clip)
                                    val cLane = cIdx % 2
                                    cLane == lane && tapMs in clip.startMs..clip.endMs
                                }
                                if (hitIdx >= 0) {
                                    onSelectEffect(hitIdx)
                                } else {
                                    onSelectEffect(-1)
                                    onSeek(tapMs)
                                }
                            } else {
                                onSelectEffect(-1)
                                onSeek(tapMs)
                            }
                        }
                    }
                    .pointerInput(safeDuration, zoom, scrollFraction, effectClips, trimStartMs, effectiveTrimEnd) {
                        detectDragGestures(
                            onDragStart = { start ->
                                val viewW = max(1f, size.width - trackPadPx * 2f)
                                val totalW = viewW * zoom
                                val originX = trackPadPx - scrollFraction * totalW
                                fun msToX(ms: Long): Float = originX + (ms.toFloat() / safeDuration) * totalW

                                totalDragDx = 0f
                                dragTarget = TimelineDragTarget.SCRUB
                                dragClipIndex = -1
                                currentClipsBuffer = effectClips

                                if (start.y in audioLaneTopPx..(audioLaneTopPx + audioLaneHeightPx)) {
                                    val lx = msToX(trimStartMs)
                                    val rx = msToX(effectiveTrimEnd)
                                    if (abs(start.x - lx) <= handleHitPx) {
                                        dragTarget = TimelineDragTarget.TRIM_LEFT
                                    } else if (abs(start.x - rx) <= handleHitPx) {
                                        dragTarget = TimelineDragTarget.TRIM_RIGHT
                                    }
                                } else if (start.y >= effectLaneTopPx) {
                                    val lane = ((start.y - effectLaneTopPx) / (effectLaneHeightPx + effectLaneGapPx)).toInt()
                                    for (i in effectClips.indices.reversed()) {
                                        if (i % 2 != lane) continue
                                        val c = effectClips[i]
                                        val cx0 = msToX(c.startMs)
                                        val cx1 = msToX(c.endMs)
                                        if (start.x in (cx0 - handleHitPx)..(cx1 + handleHitPx)) {
                                            dragClipIndex = i
                                            initialClipStart = c.startMs
                                            initialClipEnd = c.endMs
                                            onSelectEffect(i)
                                            dragTarget = when {
                                                abs(start.x - cx0) <= handleHitPx * 0.7f -> TimelineDragTarget.EFFECT_LEFT
                                                abs(start.x - cx1) <= handleHitPx * 0.7f -> TimelineDragTarget.EFFECT_RIGHT
                                                else -> TimelineDragTarget.EFFECT_MOVE
                                            }
                                            break
                                        }
                                    }
                                }
                            },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                totalDragDx += dragAmount.x
                                val viewW = max(1f, size.width - trackPadPx * 2f)
                                val totalW = viewW * zoom
                                val originX = trackPadPx - scrollFraction * totalW
                                fun xToMs(px: Float): Long = (((px - originX) / totalW).coerceIn(0f, 1f) * safeDuration).roundToLong()
                                val deltaMs = ((totalDragDx / totalW) * safeDuration).roundToLong()

                                when (dragTarget) {
                                    TimelineDragTarget.SCRUB -> {
                                        onSeek(xToMs(change.position.x))
                                    }
                                    TimelineDragTarget.TRIM_LEFT -> {
                                        val nextStart = xToMs(change.position.x).coerceIn(0L, effectiveTrimEnd - 1500L)
                                        onTrimChange(nextStart, effectiveTrimEnd)
                                    }
                                    TimelineDragTarget.TRIM_RIGHT -> {
                                        val nextEnd = xToMs(change.position.x).coerceIn(trimStartMs + 1500L, safeDuration)
                                        onTrimChange(trimStartMs, nextEnd)
                                    }
                                    TimelineDragTarget.EFFECT_MOVE -> {
                                        if (dragClipIndex in currentClipsBuffer.indices) {
                                            val span = initialClipEnd - initialClipStart
                                            val ns = (initialClipStart + deltaMs).coerceIn(0L, safeDuration - span)
                                            val mutable = currentClipsBuffer.toMutableList()
                                            mutable[dragClipIndex] = mutable[dragClipIndex].copy(startMs = ns, endMs = ns + span)
                                            currentClipsBuffer = mutable
                                            onEffectClipsChange(mutable, false)
                                        }
                                    }
                                    TimelineDragTarget.EFFECT_LEFT -> {
                                        if (dragClipIndex in currentClipsBuffer.indices) {
                                            val ns = (initialClipStart + deltaMs).coerceIn(0L, initialClipEnd - 450L)
                                            val mutable = currentClipsBuffer.toMutableList()
                                            mutable[dragClipIndex] = mutable[dragClipIndex].copy(startMs = ns)
                                            currentClipsBuffer = mutable
                                            onEffectClipsChange(mutable, false)
                                        }
                                    }
                                    TimelineDragTarget.EFFECT_RIGHT -> {
                                        if (dragClipIndex in currentClipsBuffer.indices) {
                                            val ne = (initialClipEnd + deltaMs).coerceIn(initialClipStart + 450L, safeDuration)
                                            val mutable = currentClipsBuffer.toMutableList()
                                            mutable[dragClipIndex] = mutable[dragClipIndex].copy(endMs = ne)
                                            currentClipsBuffer = mutable
                                            onEffectClipsChange(mutable, false)
                                        }
                                    }
                                    TimelineDragTarget.NONE -> Unit
                                }
                            },
                            onDragEnd = {
                                if (dragTarget == TimelineDragTarget.EFFECT_MOVE ||
                                    dragTarget == TimelineDragTarget.EFFECT_LEFT ||
                                    dragTarget == TimelineDragTarget.EFFECT_RIGHT
                                ) {
                                    onEffectClipsChange(currentClipsBuffer, true)
                                }
                                dragTarget = TimelineDragTarget.NONE
                            },
                            onDragCancel = {
                                dragTarget = TimelineDragTarget.NONE
                            }
                        )
                    }
            ) {
                val w = size.width
                val h = size.height
                val viewW = max(1f, w - trackPadPx * 2f)
                val totalW = viewW * zoom
                val originX = trackPadPx - scrollFraction * totalW
                fun msToX(ms: Long): Float = originX + (ms.toFloat() / safeDuration) * totalW

                // Ruler ticks + timestamps
                val stepMs = when {
                    safeDuration / zoom <= 15_000L -> 2_000L
                    safeDuration / zoom <= 45_000L -> 5_000L
                    else -> 10_000L
                }
                var tMs = 0L
                while (tMs <= safeDuration) {
                    val tx = msToX(tMs)
                    if (tx in -30f..(w + 30f)) {
                        drawLine(
                            color = Color.White.copy(alpha = 0.24f),
                            start = Offset(tx, rulerHeightPx - 6f),
                            end = Offset(tx, rulerHeightPx),
                            strokeWidth = 1.5f
                        )
                        val label = formatMmSs(tMs)
                        drawText(
                            textMeasurer = textMeasurer,
                            text = label,
                            topLeft = Offset(tx + 3f, 2f),
                            style = TextStyle(
                                fontFamily = JetBrainsMonoFont,
                                fontSize = 9.sp,
                                color = Color(0xFF8C94A8)
                            )
                        )
                    }
                    tMs += stepMs
                }

                // Audio track background
                val tx0 = msToX(0L)
                val txEnd = msToX(safeDuration)
                drawRoundRect(
                    color = Color(0xFF171A25),
                    topLeft = Offset(tx0, audioLaneTopPx),
                    size = Size(max(10f, txEnd - tx0), audioLaneHeightPx),
                    cornerRadius = CornerRadius(10f, 10f)
                )

                // Active trim highlight
                val trimX0 = msToX(trimStartMs)
                val trimX1 = msToX(effectiveTrimEnd)
                drawRoundRect(
                    color = primaryColor.copy(alpha = 0.16f),
                    topLeft = Offset(trimX0, audioLaneTopPx),
                    size = Size(max(8f, trimX1 - trimX0), audioLaneHeightPx),
                    cornerRadius = CornerRadius(10f, 10f)
                )

                // Waveform peaks
                val nPeaks = peaks.size
                if (nPeaks > 0) {
                    val stepW = totalW / nPeaks
                    val midY = audioLaneTopPx + audioLaneHeightPx * 0.5f
                    val maxAmp = audioLaneHeightPx * 0.42f
                    for (i in 0 until nPeaks) {
                        val px = originX + (i + 0.5f) * stepW
                        if (px < -4f || px > w + 4f) continue
                        val amp = max(0.06f, peaks[i]) * maxAmp
                        val inTrim = px in trimX0..trimX1
                        val passed = px <= msToX(positionMs)
                        val barColor = when {
                            !inTrim -> Color.White.copy(alpha = 0.16f)
                            passed -> accentCyan
                            else -> primaryColor.copy(alpha = 0.65f)
                        }
                        drawLine(
                            color = barColor,
                            start = Offset(px, midY - amp),
                            end = Offset(px, midY + amp),
                            strokeWidth = max(2f, stepW * 0.55f),
                            cap = StrokeCap.Round
                        )
                    }
                }

                // Trim handles
                drawRoundRect(
                    color = primaryColor,
                    topLeft = Offset(trimX0 - 4f, audioLaneTopPx),
                    size = Size(8f, audioLaneHeightPx),
                    cornerRadius = CornerRadius(4f, 4f)
                )
                drawRoundRect(
                    color = primaryColor,
                    topLeft = Offset(trimX1 - 4f, audioLaneTopPx),
                    size = Size(8f, audioLaneHeightPx),
                    cornerRadius = CornerRadius(4f, 4f)
                )

                // Effect clip lanes (2 stacked lanes for visual clarity)
                for (i in effectClips.indices) {
                    val clip = effectClips[i]
                    val lane = i % 2
                    val top = effectLaneTopPx + lane * (effectLaneHeightPx + effectLaneGapPx)
                    val cx0 = msToX(clip.startMs)
                    val cx1 = msToX(clip.endMs)
                    val cw = max(26f, cx1 - cx0)
                    val col = Color(clip.colorInt())
                    val isSelected = i == selectedEffectIndex

                    drawRoundRect(
                        color = col.copy(alpha = if (isSelected) 0.38f else 0.22f),
                        topLeft = Offset(cx0, top),
                        size = Size(cw, effectLaneHeightPx),
                        cornerRadius = CornerRadius(8f, 8f)
                    )
                    drawRoundRect(
                        color = if (isSelected) Color.White else col.copy(alpha = 0.85f),
                        topLeft = Offset(cx0, top),
                        size = Size(cw, effectLaneHeightPx),
                        cornerRadius = CornerRadius(8f, 8f),
                        style = Stroke(width = if (isSelected) 2.5f else 1.2f)
                    )
                    if (cw > 44f) {
                        drawText(
                            textMeasurer = textMeasurer,
                            text = clip.name(),
                            topLeft = Offset(cx0 + 8f, top + 6f),
                            style = TextStyle(
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White
                            )
                        )
                    }
                }

                // Playhead line + top marker
                val playX = msToX(positionMs).coerceIn(trackPadPx * 0.5f, w - trackPadPx * 0.5f)
                drawLine(
                    color = Color.White,
                    start = Offset(playX, rulerHeightPx - 4f),
                    end = Offset(playX, h - 4f),
                    strokeWidth = 2.4f
                )
                val tri = Path().apply {
                    moveTo(playX - 7f, rulerHeightPx - 14f)
                    lineTo(playX + 7f, rulerHeightPx - 14f)
                    lineTo(playX, rulerHeightPx - 3f)
                    close()
                }
                drawPath(tri, Color.White)
            }

            // Quick "+ Efeito" pill when no effect clips exist or at bottom-right of effect track
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 12.dp, bottom = 6.dp)
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.92f))
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(10.dp))
                    .clickable(onClick = onAddEffectClick)
                    .padding(horizontal = 10.dp, vertical = 6.dp)
                    .testTag("timeline_add_effect_chip")
            ) {
                Text(
                    text = if (effectClips.isEmpty()) "+ Efeito na timeline" else "+ Efeito",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

fun formatMmSs(ms: Long): String {
    val totalSec = max(0L, ms / 1000L)
    val min = totalSec / 60L
    val sec = totalSec % 60L
    return String.format(Locale.US, "%d:%02d", min, sec)
}
