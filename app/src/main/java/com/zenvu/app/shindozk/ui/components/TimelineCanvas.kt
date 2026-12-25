package com.zenvu.app.shindozk.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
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
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.zenvu.app.shindozk.ui.theme.LocalStudioStrings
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
 * Linha do tempo estilo CapCut limpa por padrão:
 * - Sem clipes ou textos de exemplo pré-preenchidos
 * - Faixas vazias mostram convite sutil ("+ Adicionar áudio", "+ Adicionar texto", "+ Adicionar efeito")
 * - Régua adaptativa com marcações maiores/menores, agulha com cápsula e edição magnética de clipes
 */
@Composable
fun CapCutTimeline(
    durationMs: Long,
    positionMs: Long,
    trimStartMs: Long,
    trimEndMs: Long,
    hasAudio: Boolean,
    showTextOverlay: Boolean,
    trackLabel: String,
    textOverlayLabel: String,
    styleName: String,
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
    val s = LocalStudioStrings.current
    val laneAudio = studio.laneAudio
    val laneText = studio.laneText
    val laneFx = studio.laneFx
    val density = LocalDensity.current
    val textMeasurer = rememberTextMeasurer()

    val safeDuration = max(8000L, durationMs)
    val effectiveTrimEnd = if (hasAudio && trimEndMs > trimStartMs + 500L) trimEndMs else safeDuration

    var scrollFraction by remember { mutableFloatStateOf(0f) }
    var dragTarget by remember { mutableStateOf(TimelineDragTarget.NONE) }
    var dragClipIndex by remember { mutableIntStateOf(-1) }
    var initialClipStart by remember { mutableStateOf(0L) }
    var initialClipEnd by remember { mutableStateOf(0L) }
    var totalDragDx by remember { mutableFloatStateOf(0f) }
    var currentClipsBuffer by remember(effectClips) { mutableStateOf(effectClips) }

    val trackPadPx = with(density) { 8.dp.toPx() }
    val handleHitPx = with(density) { 24.dp.toPx() }

    val rulerHeightDp = 24f
    val mediaTopDp = 30f
    val mediaHeightDp = 32f
    val audioTopDp = 68f
    val audioHeightDp = 30f
    val fxTopDp = 104f
    val fxHeightDp = 28f
    val textTopDp = 138f
    val textHeightDp = 26f

    val rulerHeightPx = with(density) { rulerHeightDp.dp.toPx() }
    val mediaTopPx = with(density) { mediaTopDp.dp.toPx() }
    val mediaHeightPx = with(density) { mediaHeightDp.dp.toPx() }
    val audioTopPx = with(density) { audioTopDp.dp.toPx() }
    val audioHeightPx = with(density) { audioHeightDp.dp.toPx() }
    val fxTopPx = with(density) { fxTopDp.dp.toPx() }
    val fxHeightPx = with(density) { fxHeightDp.dp.toPx() }
    val textTopPx = with(density) { textTopDp.dp.toPx() }
    val textHeightPx = with(density) { textHeightDp.dp.toPx() }

    val clampedHeightDp = heightDp.coerceAtLeast(174f)
    val slotBgEmpty = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.65f)
    val slotBorderEmpty = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
    val slotTextMuted = MaterialTheme.colorScheme.onSurfaceVariant
    val rulerTickColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
    val rulerMinorTickColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.22f)
    val rulerTextColor = MaterialTheme.colorScheme.onSurfaceVariant
    val playheadColor = MaterialTheme.colorScheme.onSurface
    val mediaStartColor = studio.laneMediaStart
    val mediaEndColor = studio.laneMediaEnd
    val mediaContentColor = MaterialTheme.colorScheme.onPrimaryContainer
    val audioContent = studio.laneAudioContent
    val textContent = studio.laneTextContent
    val primaryContainerColor = MaterialTheme.colorScheme.primaryContainer
    val onPrimaryContainerColor = MaterialTheme.colorScheme.onPrimaryContainer

    val dashStroke = remember(density) {
        Stroke(
            width = with(density) { 1.1.dp.toPx() },
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
        )
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(Color.Transparent)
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
                        onHeightChange((clampedHeightDp - deltaDp).coerceIn(174f, 240f))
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
            // Left fixed track icon gutter (ordered like CapCut: Visual -> Audio -> FX -> Text)
            Box(
                modifier = Modifier
                    .width(36.dp)
                    .fillMaxHeight()
            ) {
                TrackIconBadge(
                    icon = Icons.Rounded.GraphicEq,
                    contentDescription = s.timelineVisualizerPrefix(styleName),
                    activeTint = MaterialTheme.colorScheme.primary,
                    active = true,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = (mediaTopDp + 2f).dp)
                        .clickable { onTrackTap(1) }
                )
                TrackIconBadge(
                    icon = Icons.Rounded.MusicNote,
                    contentDescription = s.dockTools[0],
                    activeTint = laneAudio,
                    active = hasAudio,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = (audioTopDp + 1f).dp)
                        .clickable { onTrackTap(0) }
                )
                TrackIconBadge(
                    icon = Icons.Rounded.AutoAwesome,
                    contentDescription = s.dockTools[2],
                    activeTint = laneFx,
                    active = effectClips.isNotEmpty(),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = fxTopDp.dp)
                        .clickable { onTrackTap(2) }
                )
                TrackIconBadge(
                    icon = Icons.Rounded.TextFields,
                    contentDescription = s.dockTools[3],
                    activeTint = laneText,
                    active = showTextOverlay,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = (textTopDp - 1f).dp)
                        .clickable { onTrackTap(3) }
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
                        .semantics { contentDescription = "Linha do tempo estilo CapCut" }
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
                        .pointerInput(safeDuration, zoom, scrollFraction, effectClips, hasAudio, showTextOverlay) {
                            detectTapGestures { offset ->
                                val viewW = max(1f, size.width - trackPadPx * 2f)
                                val totalW = viewW * zoom
                                val originX = trackPadPx - scrollFraction * totalW
                                fun xToMs(px: Float): Long = (((px - originX) / totalW).coerceIn(0f, 1f) * safeDuration).roundToLong()

                                val tapMs = xToMs(offset.x)
                                when {
                                    offset.y in audioTopPx..(audioTopPx + audioHeightPx) && !hasAudio -> {
                                        onTrackTap(0)
                                    }
                                    offset.y in textTopPx..(textTopPx + textHeightPx) -> {
                                        onTrackTap(3)
                                    }
                                    offset.y in fxTopPx..(fxTopPx + fxHeightPx) -> {
                                        val hitIdx = effectClips.indexOfLast { tapMs in it.startMs..it.endMs }
                                        if (hitIdx >= 0) {
                                            onSelectEffect(hitIdx)
                                        } else if (effectClips.isEmpty()) {
                                            onAddEffectClick()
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
                        .pointerInput(safeDuration, zoom, scrollFraction, effectClips, trimStartMs, effectiveTrimEnd, hasAudio) {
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

                                    if (hasAudio && start.y in audioTopPx..(audioTopPx + audioHeightPx)) {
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
                                                var ns = (initialClipStart + deltaMs).coerceIn(0L, safeDuration - span)
                                                // Subtle magnetic snap near current playhead
                                                val snapThresholdMs = (safeDuration / 80L).coerceIn(90L, 450L)
                                                if (abs(ns - positionMs) <= snapThresholdMs) ns = positionMs.coerceIn(0L, safeDuration - span)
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

                    // Crisp Time Ruler with major & minor ticks
                    val visibleSpan = safeDuration / zoom
                    val stepMs = when {
                        visibleSpan <= 12_000L -> 2_000L
                        visibleSpan <= 45_000L -> 5_000L
                        visibleSpan <= 120_000L -> 15_000L
                        else -> 30_000L
                    }
                    val minorStepMs = stepMs / 4L
                    var mt = 0L
                    while (mt <= safeDuration) {
                        val mtx = msToX(mt)
                        if (mtx in -8f..(w + 8f) && mt % stepMs != 0L) {
                            drawLine(
                                color = rulerMinorTickColor,
                                start = Offset(mtx, rulerHeightPx - 4f),
                                end = Offset(mtx, rulerHeightPx - 1f),
                                strokeWidth = 1f
                            )
                        }
                        mt += minorStepMs
                    }

                    var tMs = 0L
                    while (tMs <= safeDuration) {
                        val tx = msToX(tMs)
                        if (tx in -24f..(w + 24f)) {
                            drawLine(
                                color = rulerTickColor,
                                start = Offset(tx, rulerHeightPx - 8f),
                                end = Offset(tx, rulerHeightPx - 1f),
                                strokeWidth = 1.5f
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
                    drawLine(
                        color = rulerMinorTickColor,
                        start = Offset(0f, rulerHeightPx),
                        end = Offset(w, rulerHeightPx),
                        strokeWidth = 1f
                    )

                    val fullX0 = msToX(0L)
                    val fullW = max(32f, msToX(safeDuration) - fullX0)

                    // 1) Main Visualizer / Canvas Track (CapCut primary lane)
                    drawRoundRect(
                        brush = Brush.horizontalGradient(listOf(mediaStartColor, mediaEndColor)),
                        topLeft = Offset(fullX0, mediaTopPx),
                        size = Size(fullW, mediaHeightPx),
                        cornerRadius = CornerRadius(12f, 12f)
                    )
                    if (fullW > 80f) {
                        drawText(
                            textMeasurer = textMeasurer,
                            text = s.timelineVisualizerPrefix(styleName),
                            topLeft = Offset(fullX0 + 12f, mediaTopPx + 7f),
                            style = TextStyle(
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = mediaContentColor
                            )
                        )
                    }

                    // 2) Audio Track: active audio pill OR clean empty CapCut slot
                    if (hasAudio) {
                        val trimX0 = msToX(trimStartMs)
                        val trimX1 = msToX(effectiveTrimEnd)
                        val audioW = max(18f, trimX1 - trimX0)
                        drawRoundRect(
                            color = slotBgEmpty,
                            topLeft = Offset(fullX0, audioTopPx),
                            size = Size(fullW, audioHeightPx),
                            cornerRadius = CornerRadius(12f, 12f)
                        )
                        drawRoundRect(
                            color = laneAudio,
                            topLeft = Offset(trimX0, audioTopPx),
                            size = Size(audioW, audioHeightPx),
                            cornerRadius = CornerRadius(12f, 12f)
                        )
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
                                    color = audioContent.copy(alpha = 0.36f),
                                    start = Offset(px, midY - amp),
                                    end = Offset(px, midY + amp),
                                    strokeWidth = max(1.6f, stepW * 0.48f),
                                    cap = StrokeCap.Round
                                )
                            }
                        }
                        if (audioW > 64f && trackLabel.isNotBlank()) {
                            drawText(
                                textMeasurer = textMeasurer,
                                text = trackLabel.take(24),
                                topLeft = Offset(trimX0 + 12f, audioTopPx + 7f),
                                style = TextStyle(
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = audioContent
                                )
                            )
                        }
                        drawRoundRect(audioContent, Offset(trimX0 + 2f, audioTopPx + 5f), Size(4f, audioHeightPx - 10f), CornerRadius(3f, 3f))
                        drawRoundRect(audioContent, Offset(trimX1 - 6f, audioTopPx + 5f), Size(4f, audioHeightPx - 10f), CornerRadius(3f, 3f))
                    } else {
                        drawRoundRect(
                            color = slotBgEmpty,
                            topLeft = Offset(fullX0, audioTopPx),
                            size = Size(fullW, audioHeightPx),
                            cornerRadius = CornerRadius(12f, 12f)
                        )
                        drawRoundRect(
                            color = slotBorderEmpty,
                            topLeft = Offset(fullX0, audioTopPx),
                            size = Size(fullW, audioHeightPx),
                            cornerRadius = CornerRadius(12f, 12f),
                            style = dashStroke
                        )
                        drawText(
                            textMeasurer = textMeasurer,
                            text = s.timelineAddAudio,
                            topLeft = Offset(fullX0 + 14f, audioTopPx + 7f),
                            style = TextStyle(
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Medium,
                                color = slotTextMuted
                            )
                        )
                    }

                    // 3) Effect Clips Lane: active clips OR clean empty CapCut slot
                    drawRoundRect(
                        color = slotBgEmpty,
                        topLeft = Offset(fullX0, fxTopPx),
                        size = Size(fullW, fxHeightPx),
                        cornerRadius = CornerRadius(12f, 12f)
                    )
                    if (effectClips.isEmpty()) {
                        drawRoundRect(
                            color = slotBorderEmpty,
                            topLeft = Offset(fullX0, fxTopPx),
                            size = Size(fullW, fxHeightPx),
                            cornerRadius = CornerRadius(12f, 12f),
                            style = dashStroke
                        )
                        drawText(
                            textMeasurer = textMeasurer,
                            text = s.timelineAddEffect,
                            topLeft = Offset(fullX0 + 14f, fxTopPx + 6f),
                            style = TextStyle(
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Medium,
                                color = slotTextMuted
                            )
                        )
                    } else {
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
                                cornerRadius = CornerRadius(12f, 12f)
                            )
                            if (isSelected) {
                                drawRoundRect(
                                    color = playheadColor,
                                    topLeft = Offset(cx0, fxTopPx),
                                    size = Size(cw, fxHeightPx),
                                    cornerRadius = CornerRadius(12f, 12f),
                                    style = Stroke(width = 2.4f)
                                )
                                drawRoundRect(playheadColor, Offset(cx0 + 3f, fxTopPx + 5f), Size(3.5f, fxHeightPx - 10f), CornerRadius(2f, 2f))
                                drawRoundRect(playheadColor, Offset(cx0 + cw - 6.5f, fxTopPx + 5f), Size(3.5f, fxHeightPx - 10f), CornerRadius(2f, 2f))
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
                    }

                    // 4) Text Overlay Track: shown ONLY if showTextOverlay is enabled; else clean slot
                    if (showTextOverlay && textOverlayLabel.isNotBlank()) {
                        drawRoundRect(
                            color = laneText,
                            topLeft = Offset(fullX0, textTopPx),
                            size = Size(fullW, textHeightPx),
                            cornerRadius = CornerRadius(12f, 12f)
                        )
                        if (fullW > 56f) {
                            drawText(
                                textMeasurer = textMeasurer,
                                text = textOverlayLabel.take(28),
                                topLeft = Offset(fullX0 + 12f, textTopPx + 5f),
                                style = TextStyle(
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = textContent
                                )
                            )
                        }
                    } else {
                        drawRoundRect(
                            color = slotBgEmpty,
                            topLeft = Offset(fullX0, textTopPx),
                            size = Size(fullW, textHeightPx),
                            cornerRadius = CornerRadius(12f, 12f)
                        )
                        drawRoundRect(
                            color = slotBorderEmpty,
                            topLeft = Offset(fullX0, textTopPx),
                            size = Size(fullW, textHeightPx),
                            cornerRadius = CornerRadius(12f, 12f),
                            style = dashStroke
                        )
                        drawText(
                            textMeasurer = textMeasurer,
                            text = s.timelineAddText,
                            topLeft = Offset(fullX0 + 14f, textTopPx + 5f),
                            style = TextStyle(
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Medium,
                                color = slotTextMuted
                            )
                        )
                    }

                    // Playhead vertical line + crisp top capsule indicator
                    val playX = msToX(positionMs).coerceIn(trackPadPx * 0.5f, w - trackPadPx * 0.5f)
                    drawLine(
                        color = playheadColor,
                        start = Offset(playX, rulerHeightPx - 2f),
                        end = Offset(playX, minOf(h, textTopPx + textHeightPx + 6f)),
                        strokeWidth = 2.4f
                    )
                    val headPath = Path().apply {
                        moveTo(playX - 6f, rulerHeightPx - 12f)
                        lineTo(playX + 6f, rulerHeightPx - 12f)
                        lineTo(playX, rulerHeightPx - 1f)
                        close()
                    }
                    drawPath(headPath, playheadColor)
                }

                // Quick-add "+" pill floating on effects lane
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
                        contentDescription = s.timelineAddEffect,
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
    icon: ImageVector,
    contentDescription: String,
    activeTint: Color,
    active: Boolean,
    modifier: Modifier = Modifier
) {
    val borderColor = if (active) activeTint.copy(alpha = 0.65f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
    val iconColor = if (active) activeTint else MaterialTheme.colorScheme.onSurfaceVariant
    Box(
        modifier = modifier
            .size(28.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .border(1.dp, borderColor, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = iconColor,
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
