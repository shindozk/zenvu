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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Brush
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

/**
 * Multi-track color-coded timeline matching the reference dark editor:
 * - Left fixed track icon gutter (♪ Audio, T Texto, ✦ Efeitos, ▣ Visual)
 * - Vivid electric blue audio track pill with live waveform & trim handles
 * - Vivid royal purple text overlay track pill (tap to open Text inspector)
 * - Color-coded effect clip pills + white circular "+" quick-add button
 * - Filmstrip-style visualizer media lane
 */
@Composable
fun CapCutTimeline(
    durationMs: Long,
    positionMs: Long,
    trimStartMs: Long,
    trimEndMs: Long,
    trackLabel: String,
    textOverlayLabel: String,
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
    onTrackTap: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val studio = LocalStudioPalette.current
    val laneAudio = studio.laneAudio
    val laneText = studio.laneText
    val laneFx = studio.laneFx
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

    val trackPadPx = with(density) { 8.dp.toPx() }
    val handleHitPx = with(density) { 24.dp.toPx() }

    val rulerHeightDp = 22f
    val audioTopDp = 28f
    val audioHeightDp = 30f
    val textTopDp = 64f
    val textHeightDp = 28f
    val fxTopDp = 98f
    val fxHeightDp = 28f
    val mediaTopDp = 132f
    val mediaHeightDp = 30f

    val rulerHeightPx = with(density) { rulerHeightDp.dp.toPx() }
    val audioTopPx = with(density) { audioTopDp.dp.toPx() }
    val audioHeightPx = with(density) { audioHeightDp.dp.toPx() }
    val textTopPx = with(density) { textTopDp.dp.toPx() }
    val textHeightPx = with(density) { textHeightDp.dp.toPx() }
    val fxTopPx = with(density) { fxTopDp.dp.toPx() }
    val fxHeightPx = with(density) { fxHeightDp.dp.toPx() }
    val mediaTopPx = with(density) { mediaTopDp.dp.toPx() }
    val mediaHeightPx = with(density) { mediaHeightDp.dp.toPx() }

    val clampedHeightDp = heightDp.coerceAtLeast(168f)
    val trackBgEmpty = MaterialTheme.colorScheme.surfaceContainerHigh
    val rulerTickColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
    val rulerTextColor = MaterialTheme.colorScheme.onSurfaceVariant
    val playheadColor = MaterialTheme.colorScheme.onSurface
    val mediaStartColor = studio.laneMediaStart
    val mediaEndColor = studio.laneMediaEnd
    val audioContent = studio.laneAudioContent
    val textContent = studio.laneTextContent
    val primaryContainerColor = MaterialTheme.colorScheme.primaryContainer
    val onPrimaryContainerColor = MaterialTheme.colorScheme.onPrimaryContainer

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        // Subtle vertical drag handle to expand/shrink timeline deck
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(14.dp)
                .pointerInput(Unit) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        val deltaDp = dragAmount.y / density.density
                        onHeightChange((clampedHeightDp - deltaDp).coerceIn(168f, 232f))
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .width(36.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(MaterialTheme.colorScheme.outlineVariant)
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(clampedHeightDp.dp)
                .padding(horizontal = 8.dp)
        ) {
            // Left fixed track icon gutter (Image 1 signature!)
            Box(
                modifier = Modifier
                    .width(36.dp)
                    .fillMaxHeight()
            ) {
                TrackIconBadge(
                    icon = Icons.Rounded.MusicNote,
                    contentDescription = "Faixa de áudio",
                    activeTint = laneAudio,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = audioTopDp.dp)
                        .clickable { onTrackTap(0) }
                )
                TrackIconBadge(
                    icon = Icons.Rounded.TextFields,
                    contentDescription = "Faixa de texto",
                    activeTint = laneText,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = textTopDp.dp)
                        .clickable { onTrackTap(3) }
                )
                TrackIconBadge(
                    icon = Icons.Rounded.AutoAwesome,
                    contentDescription = "Faixa de efeitos",
                    activeTint = laneFx,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = fxTopDp.dp)
                        .clickable { onTrackTap(2) }
                )
                TrackIconBadge(
                    icon = Icons.Rounded.GraphicEq,
                    contentDescription = "Faixa do visualizer",
                    activeTint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = mediaTopDp.dp)
                        .clickable { onTrackTap(1) }
                )
            }

            // Main scrollable multi-track Canvas
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("timeline_canvas")
                        .semantics { contentDescription = "Linha do tempo multi-faixas" }
                        .pointerInput(safeDuration, zoom, scrollFraction) {
                            detectTransformGestures { _, pan, gestureZoom, _ ->
                                if (abs(gestureZoom - 1f) > 0.02f) {
                                    val nextZoom = (zoom * gestureZoom).coerceIn(1f, 5f)
                                    onZoomChange(nextZoom)
                                    if (nextZoom <= 1.01f) scrollFraction = 0f
                                } else if (zoom > 1.05f && abs(pan.x) > 1f) {
                                    val trackW = max(1f, size.width - trackPadPx * 2f) * zoom
                                    val maxScroll = max(0f, 1f - 1f / zoom)
                                    scrollFraction = (scrollFraction - pan.x / trackW).coerceIn(0f, maxScroll)
                                }
                            }
                        }
                        .pointerInput(safeDuration, zoom, scrollFraction, effectClips) {
                            detectTapGestures { offset ->
                                val viewW = max(1f, size.width - trackPadPx * 2f)
                                val totalW = viewW * zoom
                                val originX = trackPadPx - scrollFraction * totalW
                                fun xToMs(px: Float): Long = (((px - originX) / totalW).coerceIn(0f, 1f) * safeDuration).roundToLong()

                                val tapMs = xToMs(offset.x)
                                when {
                                    offset.y in textTopPx..(textTopPx + textHeightPx) -> {
                                        onTrackTap(3)
                                    }
                                    offset.y in fxTopPx..(fxTopPx + fxHeightPx) -> {
                                        val hitIdx = effectClips.indexOfLast { tapMs in it.startMs..it.endMs }
                                        if (hitIdx >= 0) {
                                            onSelectEffect(hitIdx)
                                        } else {
                                            onSelectEffect(-1)
                                            onSeek(tapMs)
                                        }
                                    }
                                    else -> {
                                        onSelectEffect(-1)
                                        onSeek(tapMs)
                                    }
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

                                    if (start.y in audioTopPx..(audioTopPx + audioHeightPx)) {
                                        val lx = msToX(trimStartMs)
                                        val rx = msToX(effectiveTrimEnd)
                                        if (abs(start.x - lx) <= handleHitPx) {
                                            dragTarget = TimelineDragTarget.TRIM_LEFT
                                        } else if (abs(start.x - rx) <= handleHitPx) {
                                            dragTarget = TimelineDragTarget.TRIM_RIGHT
                                        }
                                    } else if (start.y in fxTopPx..(fxTopPx + fxHeightPx)) {
                                        for (i in effectClips.indices.reversed()) {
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
                                        TimelineDragTarget.SCRUB -> onSeek(xToMs(change.position.x))
                                        TimelineDragTarget.TRIM_LEFT -> {
                                            onTrimChange(xToMs(change.position.x).coerceIn(0L, effectiveTrimEnd - 1500L), effectiveTrimEnd)
                                        }
                                        TimelineDragTarget.TRIM_RIGHT -> {
                                            onTrimChange(trimStartMs, xToMs(change.position.x).coerceIn(trimStartMs + 1500L, safeDuration))
                                        }
                                        TimelineDragTarget.EFFECT_MOVE -> {
                                            if (dragClipIndex in currentClipsBuffer.indices) {
                                                val span = initialClipEnd - initialClipStart
                                                val ns = (initialClipStart + deltaMs).coerceIn(0L, safeDuration - span)
                                                val mut = currentClipsBuffer.toMutableList()
                                                mut[dragClipIndex] = mut[dragClipIndex].copy(startMs = ns, endMs = ns + span)
                                                currentClipsBuffer = mut
                                                onEffectClipsChange(mut, false)
                                            }
                                        }
                                        TimelineDragTarget.EFFECT_LEFT -> {
                                            if (dragClipIndex in currentClipsBuffer.indices) {
                                                val ns = (initialClipStart + deltaMs).coerceIn(0L, initialClipEnd - 450L)
                                                val mut = currentClipsBuffer.toMutableList()
                                                mut[dragClipIndex] = mut[dragClipIndex].copy(startMs = ns)
                                                currentClipsBuffer = mut
                                                onEffectClipsChange(mut, false)
                                            }
                                        }
                                        TimelineDragTarget.EFFECT_RIGHT -> {
                                            if (dragClipIndex in currentClipsBuffer.indices) {
                                                val ne = (initialClipEnd + deltaMs).coerceIn(initialClipStart + 450L, safeDuration)
                                                val mut = currentClipsBuffer.toMutableList()
                                                mut[dragClipIndex] = mut[dragClipIndex].copy(endMs = ne)
                                                currentClipsBuffer = mut
                                                onEffectClipsChange(mut, false)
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
                                onDragCancel = { dragTarget = TimelineDragTarget.NONE }
                            )
                        }
                ) {
                    val w = size.width
                    val h = size.height
                    val viewW = max(1f, w - trackPadPx * 2f)
                    val totalW = viewW * zoom
                    val originX = trackPadPx - scrollFraction * totalW
                    fun msToX(ms: Long): Float = originX + (ms.toFloat() / safeDuration) * totalW

                    // Time ruler (00:00  |  00:05  |  00:10 ...)
                    val stepMs = when {
                        safeDuration / zoom <= 15_000L -> 2_000L
                        safeDuration / zoom <= 45_000L -> 5_000L
                        else -> 10_000L
                    }
                    var tMs = 0L
                    while (tMs <= safeDuration) {
                        val tx = msToX(tMs)
                        if (tx in -24f..(w + 24f)) {
                            drawLine(
                                color = rulerTickColor,
                                start = Offset(tx, rulerHeightPx - 7f),
                                end = Offset(tx, rulerHeightPx - 1f),
                                strokeWidth = 1.4f
                            )
                            drawText(
                                textMeasurer = textMeasurer,
                                text = formatMmSs(tMs),
                                topLeft = Offset(tx + 4f, 1f),
                                style = TextStyle(
                                    fontFamily = JetBrainsMonoFont,
                                    fontSize = 9.sp,
                                    color = rulerTextColor
                                )
                            )
                        }
                        tMs += stepMs
                    }

                    // 1) Audio Track Pill (Material You primary lane)
                    val trimX0 = msToX(trimStartMs)
                    val trimX1 = msToX(effectiveTrimEnd)
                    val audioW = max(18f, trimX1 - trimX0)
                    drawRoundRect(
                        color = trackBgEmpty,
                        topLeft = Offset(msToX(0L), audioTopPx),
                        size = Size(max(12f, msToX(safeDuration) - msToX(0L)), audioHeightPx),
                        cornerRadius = CornerRadius(16f, 16f)
                    )
                    drawRoundRect(
                        color = laneAudio,
                        topLeft = Offset(trimX0, audioTopPx),
                        size = Size(audioW, audioHeightPx),
                        cornerRadius = CornerRadius(16f, 16f)
                    )
                    // Subtle waveform inside the audio pill
                    val nPeaks = peaks.size
                    if (nPeaks > 0) {
                        val stepW = totalW / nPeaks
                        val midY = audioTopPx + audioHeightPx * 0.54f
                        val maxAmp = audioHeightPx * 0.34f
                        for (i in 0 until nPeaks) {
                            val px = originX + (i + 0.5f) * stepW
                            if (px < trimX0 + 6f || px > trimX1 - 6f) continue
                            val amp = max(0.08f, peaks[i]) * maxAmp
                            drawLine(
                                color = audioContent.copy(alpha = 0.38f),
                                start = Offset(px, midY - amp),
                                end = Offset(px, midY + amp),
                                strokeWidth = max(1.6f, stepW * 0.48f),
                                cap = StrokeCap.Round
                            )
                        }
                    }
                    if (audioW > 64f) {
                        drawText(
                            textMeasurer = textMeasurer,
                            text = trackLabel.take(22),
                            topLeft = Offset(trimX0 + 12f, audioTopPx + 7f),
                            style = TextStyle(
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = audioContent
                            )
                        )
                    }
                    // Audio trim handle pips
                    drawRoundRect(audioContent, Offset(trimX0, audioTopPx + 5f), Size(5f, audioHeightPx - 10f), CornerRadius(3f, 3f))
                    drawRoundRect(audioContent, Offset(trimX1 - 5f, audioTopPx + 5f), Size(5f, audioHeightPx - 10f), CornerRadius(3f, 3f))

                    // 2) Text/HUD Track Pill (Material You secondary lane)
                    val fullX0 = msToX(0L)
                    val fullW = max(24f, msToX(safeDuration) - fullX0)
                    drawRoundRect(
                        color = laneText,
                        topLeft = Offset(fullX0, textTopPx),
                        size = Size(fullW * 0.72f, textHeightPx),
                        cornerRadius = CornerRadius(14f, 14f)
                    )
                    if (fullW * 0.72f > 56f) {
                        drawText(
                            textMeasurer = textMeasurer,
                            text = textOverlayLabel.ifBlank { "Título do vídeo" }.take(24),
                            topLeft = Offset(fullX0 + 12f, textTopPx + 6f),
                            style = TextStyle(
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = textContent
                            )
                        )
                    }

                    // 3) Effect Clips Lane (Material You tinted clips)
                    drawRoundRect(
                        color = trackBgEmpty,
                        topLeft = Offset(fullX0, fxTopPx),
                        size = Size(fullW, fxHeightPx),
                        cornerRadius = CornerRadius(14f, 14f)
                    )
                    for (i in effectClips.indices) {
                        val clip = effectClips[i]
                        val cx0 = msToX(clip.startMs)
                        val cx1 = msToX(clip.endMs)
                        val cw = max(28f, cx1 - cx0)
                        val col = Color(clip.colorInt())
                        val isSelected = i == selectedEffectIndex

                        drawRoundRect(
                            color = col,
                            topLeft = Offset(cx0, fxTopPx),
                            size = Size(cw, fxHeightPx),
                            cornerRadius = CornerRadius(14f, 14f)
                        )
                        if (isSelected) {
                            drawRoundRect(
                                color = playheadColor,
                                topLeft = Offset(cx0, fxTopPx),
                                size = Size(cw, fxHeightPx),
                                cornerRadius = CornerRadius(14f, 14f),
                                style = Stroke(width = 2.4f)
                            )
                        }
                        if (cw > 42f) {
                            drawText(
                                textMeasurer = textMeasurer,
                                text = clip.name(),
                                topLeft = Offset(cx0 + 10f, fxTopPx + 6f),
                                style = TextStyle(
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF101218)
                                )
                            )
                        }
                    }

                    // 4) Visual Media Filmstrip Lane (Material You container tonal gradient)
                    val segCount = 6
                    val segW = max(12f, (fullW - (segCount - 1) * 4f) / segCount)
                    for (s in 0 until segCount) {
                        val sx = fullX0 + s * (segW + 4f)
                        val stripBrush = if (s % 2 == 0) {
                            Brush.linearGradient(listOf(mediaStartColor, laneAudio.copy(alpha = 0.72f)))
                        } else {
                            Brush.linearGradient(listOf(mediaEndColor, laneFx.copy(alpha = 0.72f)))
                        }
                        drawRoundRect(
                            brush = stripBrush,
                            topLeft = Offset(sx, mediaTopPx),
                            size = Size(segW, mediaHeightPx),
                            cornerRadius = CornerRadius(8f, 8f)
                        )
                    }

                    // Playhead vertical line + top indicator
                    val playX = msToX(positionMs).coerceIn(trackPadPx * 0.5f, w - trackPadPx * 0.5f)
                    drawLine(
                        color = playheadColor,
                        start = Offset(playX, rulerHeightPx - 2f),
                        end = Offset(playX, minOf(h, mediaTopPx + mediaHeightPx + 6f)),
                        strokeWidth = 2.2f
                    )
                    val tri = Path().apply {
                        moveTo(playX - 6f, rulerHeightPx - 12f)
                        lineTo(playX + 6f, rulerHeightPx - 12f)
                        lineTo(playX, rulerHeightPx - 2f)
                        close()
                    }
                    drawPath(tri, playheadColor)
                }

                // Quick-add "+" pill floating on effects lane (Material You primaryContainer)
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = (fxTopDp - 10f).dp, end = 4.dp)
                        .minimumInteractiveComponentSize()
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(primaryContainerColor)
                        .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f), CircleShape)
                        .clickable(onClick = onAddEffectClick)
                        .testTag("timeline_add_effect_chip"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Adicionar efeito na timeline",
                        tint = onPrimaryContainerColor,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun TrackIconBadge(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    activeTint: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(28.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .border(1.dp, activeTint.copy(alpha = 0.55f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = activeTint,
            modifier = Modifier.size(15.dp)
        )
    }
}

fun formatMmSs(ms: Long): String {
    val totalSec = max(0L, ms / 1000L)
    val min = totalSec / 60L
    val sec = totalSec % 60L
    return String.format(Locale.US, "%d:%02d", min, sec)
}
