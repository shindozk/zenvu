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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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

private data class TimelineColors(
    val bed: Color,
    val rulerBg: Color,
    val trackEmpty: Color,
    val trackEmptyBorder: Color,
    val divider: Color,
    val rulerTick: Color,
    val rulerMinor: Color,
    val rulerText: Color,
    val playhead: Color,
    val accent: Color,
    val onAccent: Color,
    val accentContainer: Color,
    val onAccentContainer: Color,
    val audioBg: Color,
    val audioWave: Color,
    val audioText: Color,
    val textBg: Color,
    val textBorder: Color,
    val textContent: Color,
    val mediaStart: Color,
    val mediaMid: Color,
    val mediaEnd: Color,
    val mediaFrameLine: Color,
    val mediaText: Color,
    val bgTrack: Color,
    val bgTrackText: Color,
    val logoTrack: Color,
    val logoTrackText: Color,
    val fxIconTint: Color,
    val gutterChip: Color,
    val mutedIcon: Color,
    val handle: Color,
    val clipText: Color,
    val isDark: Boolean
)

@Composable
private fun rememberTimelineColors(): TimelineColors {
    val cs = MaterialTheme.colorScheme
    val sp = LocalStudioPalette.current
    return remember(cs, sp) {
        TimelineColors(
            bed = sp.timelineBg,
            rulerBg = sp.panelSurface.copy(alpha = 0.72f),
            trackEmpty = sp.panelElevated.copy(alpha = 0.5f),
            trackEmptyBorder = sp.hairlineStrong,
            divider = sp.hairline,
            rulerTick = cs.onSurfaceVariant.copy(alpha = 0.55f),
            rulerMinor = cs.onSurfaceVariant.copy(alpha = 0.24f),
            rulerText = cs.onSurfaceVariant,
            playhead = cs.primary,
            accent = cs.primary,
            onAccent = cs.onPrimary,
            accentContainer = cs.primaryContainer,
            onAccentContainer = cs.onPrimaryContainer,
            audioBg = sp.laneAudio.copy(alpha = if (sp.isDark) 0.22f else 0.16f),
            audioWave = sp.laneAudio,
            audioText = if (sp.isDark) cs.onPrimaryContainer else cs.onSurface,
            textBg = sp.laneText.copy(alpha = if (sp.isDark) 0.26f else 0.18f),
            textBorder = sp.laneText,
            textContent = if (sp.isDark) cs.onSecondaryContainer else cs.onSurface,
            mediaStart = sp.laneMediaStart,
            mediaMid = cs.secondaryContainer,
            mediaEnd = sp.laneMediaEnd,
            mediaFrameLine = cs.onPrimaryContainer.copy(alpha = 0.18f),
            mediaText = cs.onPrimaryContainer,
            bgTrack = cs.tertiaryContainer,
            bgTrackText = cs.onTertiaryContainer,
            logoTrack = cs.secondaryContainer,
            logoTrackText = cs.onSecondaryContainer,
            fxIconTint = sp.laneFx,
            gutterChip = sp.panelElevated,
            mutedIcon = cs.onSurfaceVariant,
            handle = if (sp.isDark) Color.White else cs.primary,
            clipText = if (sp.isDark) Color.White else cs.onSurface,
            isDark = sp.isDark
        )
    }
}

/**
 * CapCut-authentic multi-lane timeline:
 * - Sharp flat obsidian ruler with white playhead marker & continuous scrub line
 * - Distinct horizontal lanes for Visualizer (filmstrip), Audio (cyan waveform), Text (amber),
 *   auto-packed non-overlapping FX lanes (FX 1, FX 2, FX 3...), plus optional Media & Brand tracks
 * - Pinch zoom, horizontal pan, magnetic snap, clip drag/trim handles, and per-clip tap/settings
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
    onTrackTap: (Int) -> Unit,
    onOpenEffectSettings: () -> Unit = {},
    modifier: Modifier = Modifier,
    hasBgMedia: Boolean = false,
    hasLogoWatermark: Boolean = false
) {
    val s = LocalStudioStrings.current
    val density = LocalDensity.current
    val textMeasurer = rememberTextMeasurer()
    val vScrollState = rememberScrollState()

    val safeDuration = max(8000L, durationMs)
    val effectiveTrimEnd = if (hasAudio && trimEndMs > trimStartMs + 500L) trimEndMs else safeDuration

    var scrollFraction by remember { mutableFloatStateOf(0f) }
    var dragTarget by remember { mutableStateOf(TimelineDragTarget.NONE) }
    var dragClipIndex by remember { mutableIntStateOf(-1) }
    var dragClipLane by remember { mutableIntStateOf(-1) }
    var initialClipStart by remember { mutableStateOf(0L) }
    var initialClipEnd by remember { mutableStateOf(0L) }
    var totalDragDx by remember { mutableFloatStateOf(0f) }
    var currentClipsBuffer by remember(effectClips) { mutableStateOf(effectClips) }

    val baseLanes = remember(effectClips) { EffectClip.assignLanes(effectClips) }
    val effectiveLanes = remember(baseLanes, dragClipIndex, dragClipLane) {
        if (dragClipIndex in baseLanes.indices && dragClipLane >= 0) {
            baseLanes.toMutableList().apply { this[dragClipIndex] = dragClipLane }
        } else {
            baseLanes
        }
    }
    val fxLaneCount = remember(effectiveLanes) {
        max(1, (effectiveLanes.maxOrNull() ?: -1) + 1)
    }

    LaunchedEffect(fxLaneCount) {
        if (fxLaneCount > 1) {
            val targetScroll = (vScrollState.maxValue * 0.8f).toInt()
            if (targetScroll > vScrollState.value) {
                vScrollState.animateScrollTo(targetScroll)
            }
        }
    }

    val trackPadPx = with(density) { 8.dp.toPx() }
    val handleHitPx = with(density) { 24.dp.toPx() }

    val rulerHeightDp = 24f
    val rowGapDp = 5f

    val mediaTopDp = 6f
    val mediaHeightDp = 36f

    val audioTopDp = mediaTopDp + mediaHeightDp + rowGapDp
    val audioHeightDp = 28f

    val textTopDp = audioTopDp + audioHeightDp + rowGapDp
    val textHeightDp = 24f

    val fxStartTopDp = textTopDp + textHeightDp + rowGapDp
    val fxHeightDp = 24f
    val fxStrideDp = fxHeightDp + rowGapDp

    var nextTopDp = fxStartTopDp + fxLaneCount * fxStrideDp
    val bgTopDp = if (hasBgMedia) nextTopDp.also { nextTopDp += 22f + rowGapDp } else -1f
    val bgHeightDp = 22f
    val logoTopDp = if (hasLogoWatermark) nextTopDp.also { nextTopDp += 22f + rowGapDp } else -1f
    val logoHeightDp = 22f

    val totalTracksHeightDp = nextTopDp + 10f

    val mediaTopPx = with(density) { mediaTopDp.dp.toPx() }
    val mediaHeightPx = with(density) { mediaHeightDp.dp.toPx() }
    val audioTopPx = with(density) { audioTopDp.dp.toPx() }
    val audioHeightPx = with(density) { audioHeightDp.dp.toPx() }
    val textTopPx = with(density) { textTopDp.dp.toPx() }
    val textHeightPx = with(density) { textHeightDp.dp.toPx() }
    val fxStartTopPx = with(density) { fxStartTopDp.dp.toPx() }
    val fxHeightPx = with(density) { fxHeightDp.dp.toPx() }
    val fxStridePx = with(density) { fxStrideDp.dp.toPx() }
    val bgTopPx = if (hasBgMedia) with(density) { bgTopDp.dp.toPx() } else -1f
    val bgHeightPx = with(density) { bgHeightDp.dp.toPx() }
    val logoTopPx = if (hasLogoWatermark) with(density) { logoTopDp.dp.toPx() } else -1f
    val logoHeightPx = with(density) { logoHeightDp.dp.toPx() }

    val clampedHeightDp = heightDp.coerceAtLeast(168f)
    val dashStroke = remember(density) {
        Stroke(
            width = with(density) { 1.dp.toPx() },
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
        )
    }

    val tc = rememberTimelineColors()
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(tc.bed)
    ) {
        // Slim resize grabber
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .pointerInput(clampedHeightDp) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        val deltaDp = dragAmount.y / density.density
                        onHeightChange((clampedHeightDp - deltaDp).coerceIn(168f, 300f))
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .width(34.dp)
                    .height(3.dp)
                    .clip(CircleShape)
                    .background(tc.rulerTick.copy(alpha = 0.4f))
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(clampedHeightDp.dp)
        ) {
            // 1) Pinned CapCut Ruler Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(rulerHeightDp.dp)
                    .background(tc.rulerBg)
                    .padding(horizontal = 4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .width(46.dp)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = formatMmSs(positionMs),
                        fontFamily = JetBrainsMonoFont,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = tc.accent,
                        maxLines = 1
                    )
                }

                Canvas(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .pointerInput(safeDuration, zoom, scrollFraction) {
                            detectTapGestures { offset ->
                                val viewW = max(1f, size.width - trackPadPx * 2f)
                                val totalW = viewW * zoom
                                val originX = trackPadPx - scrollFraction * totalW
                                val ms = (((offset.x - originX) / totalW).coerceIn(0f, 1f) * safeDuration).roundToLong()
                                onSeek(ms)
                            }
                        }
                        .pointerInput(safeDuration, zoom, scrollFraction) {
                            detectDragGestures { change, _ ->
                                change.consume()
                                val viewW = max(1f, size.width - trackPadPx * 2f)
                                val totalW = viewW * zoom
                                val originX = trackPadPx - scrollFraction * totalW
                                val ms = (((change.position.x - originX) / totalW).coerceIn(0f, 1f) * safeDuration).roundToLong()
                                onSeek(ms)
                            }
                        }
                ) {
                    val w = size.width
                    val h = size.height
                    val viewW = max(1f, w - trackPadPx * 2f)
                    val totalW = viewW * zoom
                    val originX = trackPadPx - scrollFraction * totalW
                    fun msToX(ms: Long): Float = originX + (ms.toFloat() / safeDuration) * totalW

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
                                color = tc.rulerMinor,
                                start = Offset(mtx, h - 5f),
                                end = Offset(mtx, h - 1f),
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
                                color = tc.rulerTick,
                                start = Offset(tx, h - 9f),
                                end = Offset(tx, h - 1f),
                                strokeWidth = 1.2f
                            )
                            drawText(
                                textMeasurer = textMeasurer,
                                text = formatMmSs(tMs),
                                topLeft = Offset(tx + 3f, 2f),
                                style = TextStyle(
                                    fontFamily = JetBrainsMonoFont,
                                    fontSize = 8.5.sp,
                                    color = tc.rulerText
                                )
                            )
                        }
                        tMs += stepMs
                    }
                    drawLine(
                        color = tc.divider,
                        start = Offset(0f, h - 0.5f),
                        end = Offset(w, h - 0.5f),
                        strokeWidth = 1f
                    )

                    // Crisp themed playhead head pill
                    val playX = msToX(positionMs).coerceIn(trackPadPx * 0.5f, w - trackPadPx * 0.5f)
                    drawRoundRect(
                        color = tc.playhead,
                        topLeft = Offset(playX - 4.5f, h - 10f),
                        size = Size(9f, 10f),
                        cornerRadius = CornerRadius(3f, 3f)
                    )
                    val tip = Path().apply {
                        moveTo(playX - 4f, h - 2f)
                        lineTo(playX + 4f, h - 2f)
                        lineTo(playX, h + 1f)
                        close()
                    }
                    drawPath(tip, tc.playhead)
                }
            }

            // 2) Scrollable Track Lanes + Fixed Left Gutter
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 4.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(vScrollState)
                ) {
                    // Left Gutter Icons (46dp wide with full 48dp interactive hit area)
                    Box(
                        modifier = Modifier
                            .width(46.dp)
                            .height(totalTracksHeightDp.dp)
                    ) {
                        CapCutLaneIcon(
                            icon = Icons.Rounded.GraphicEq,
                            contentDescription = s.timelineVisualizerPrefix(styleName),
                            tint = tc.mediaText,
                            chipBg = tc.gutterChip,
                            mutedTint = tc.mutedIcon,
                            badgeTextColor = tc.onAccent,
                            active = true,
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .offset(y = (mediaTopDp - 6f).dp)
                                .minimumInteractiveComponentSize()
                                .clickable { onTrackTap(1) }
                        )
                        CapCutLaneIcon(
                            icon = Icons.Rounded.MusicNote,
                            contentDescription = s.dockTools[0],
                            tint = tc.audioWave,
                            chipBg = tc.gutterChip,
                            mutedTint = tc.mutedIcon,
                            badgeTextColor = tc.onAccent,
                            active = hasAudio,
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .offset(y = (audioTopDp - 10f).dp)
                                .minimumInteractiveComponentSize()
                                .clickable { onTrackTap(0) }
                        )
                        CapCutLaneIcon(
                            icon = Icons.Rounded.TextFields,
                            contentDescription = s.dockTools[3],
                            tint = tc.textBorder,
                            chipBg = tc.gutterChip,
                            mutedTint = tc.mutedIcon,
                            badgeTextColor = tc.onAccent,
                            active = showTextOverlay && textOverlayLabel.isNotBlank(),
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .offset(y = (textTopDp - 12f).dp)
                                .minimumInteractiveComponentSize()
                                .clickable { onTrackTap(3) }
                        )
                        for (laneIdx in 0 until fxLaneCount) {
                            val laneHasClips = effectiveLanes.any { it == laneIdx }
                            CapCutLaneIcon(
                                icon = Icons.Rounded.AutoAwesome,
                                contentDescription = s.dockTools[2],
                                tint = tc.fxIconTint,
                                chipBg = tc.gutterChip,
                                mutedTint = tc.mutedIcon,
                                badgeTextColor = tc.onAccent,
                                active = laneHasClips,
                                badgeText = if (fxLaneCount > 1) "${laneIdx + 1}" else null,
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .offset(y = (fxStartTopDp + laneIdx * fxStrideDp - 12f).dp)
                                    .minimumInteractiveComponentSize()
                                    .clickable { onTrackTap(2) }
                            )
                        }
                        if (hasBgMedia && bgTopDp >= 0f) {
                            CapCutLaneIcon(
                                icon = Icons.Rounded.Image,
                                contentDescription = s.timelineBgLabel,
                                tint = tc.bgTrackText,
                                chipBg = tc.gutterChip,
                                mutedTint = tc.mutedIcon,
                                badgeTextColor = tc.onAccent,
                                active = true,
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .offset(y = (bgTopDp - 13f).dp)
                                    .minimumInteractiveComponentSize()
                                    .clickable { onTrackTap(4) }
                            )
                        }
                        if (hasLogoWatermark && logoTopDp >= 0f) {
                            CapCutLaneIcon(
                                icon = Icons.Rounded.Verified,
                                contentDescription = s.timelineBrandLabel,
                                tint = tc.logoTrackText,
                                chipBg = tc.gutterChip,
                                mutedTint = tc.mutedIcon,
                                badgeTextColor = tc.onAccent,
                                active = true,
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .offset(y = (logoTopDp - 13f).dp)
                                    .minimumInteractiveComponentSize()
                                    .clickable { onTrackTap(5) }
                            )
                        }
                    }

                    // Multi-Lane Canvas
                    Canvas(
                        modifier = Modifier
                            .weight(1f)
                            .height(totalTracksHeightDp.dp)
                            .testTag("timeline_canvas")
                            .semantics { contentDescription = "CapCut multi-lane timeline" }
                            .pointerInput(safeDuration, zoom, scrollFraction) {
                                detectTransformGestures { _, pan, gestureZoom, _ ->
                                    if (abs(gestureZoom - 1f) > 0.02f) {
                                        val nextZoom = (zoom * gestureZoom).coerceIn(0.6f, 5f)
                                        onZoomChange(nextZoom)
                                        if (nextZoom <= 1.01f) scrollFraction = 0f
                                    } else if (zoom > 1.05f && abs(pan.x) > 1f) {
                                        val trackW = max(1f, size.width - trackPadPx * 2f) * zoom
                                        val maxScroll = max(0f, 1f - 1f / zoom)
                                        scrollFraction = (scrollFraction - pan.x / trackW).coerceIn(0f, maxScroll)
                                    }
                                }
                            }
                            .pointerInput(
                                safeDuration, zoom, scrollFraction, effectClips, effectiveLanes,
                                selectedEffectIndex, hasAudio, showTextOverlay, hasBgMedia, hasLogoWatermark, fxLaneCount
                            ) {
                                detectTapGestures { offset ->
                                    val viewW = max(1f, size.width - trackPadPx * 2f)
                                    val totalW = viewW * zoom
                                    val originX = trackPadPx - scrollFraction * totalW
                                    fun xToMs(px: Float): Long = (((px - originX) / totalW).coerceIn(0f, 1f) * safeDuration).roundToLong()

                                    val tapMs = xToMs(offset.x)
                                    val fxEndPx = fxStartTopPx + fxLaneCount * fxStridePx
                                    when {
                                        offset.y in mediaTopPx..(mediaTopPx + mediaHeightPx) -> {
                                            onSelectEffect(-1)
                                            onTrackTap(1)
                                        }
                                        offset.y in audioTopPx..(audioTopPx + audioHeightPx) -> {
                                            onSelectEffect(-1)
                                            onTrackTap(0)
                                        }
                                        offset.y in textTopPx..(textTopPx + textHeightPx) -> {
                                            onSelectEffect(-1)
                                            onTrackTap(3)
                                        }
                                        hasBgMedia && bgTopPx >= 0f && offset.y in bgTopPx..(bgTopPx + bgHeightPx) -> {
                                            onSelectEffect(-1)
                                            onTrackTap(4)
                                        }
                                        hasLogoWatermark && logoTopPx >= 0f && offset.y in logoTopPx..(logoTopPx + logoHeightPx) -> {
                                            onSelectEffect(-1)
                                            onTrackTap(5)
                                        }
                                        offset.y in fxStartTopPx..fxEndPx -> {
                                            val tappedLane = ((offset.y - fxStartTopPx) / fxStridePx)
                                                .toInt()
                                                .coerceIn(0, fxLaneCount - 1)
                                            val hitIdx = effectClips.indices.lastOrNull { idx ->
                                                effectiveLanes.getOrNull(idx) == tappedLane &&
                                                    tapMs in effectClips[idx].startMs..effectClips[idx].endMs
                                            } ?: -1
                                            if (hitIdx >= 0) {
                                                if (hitIdx == selectedEffectIndex) {
                                                    onOpenEffectSettings()
                                                } else {
                                                    onSelectEffect(hitIdx)
                                                }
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
                            .pointerInput(
                                safeDuration, zoom, scrollFraction, effectClips, effectiveLanes,
                                trimStartMs, effectiveTrimEnd, hasAudio, fxLaneCount
                            ) {
                                detectDragGestures(
                                    onDragStart = { start ->
                                        val viewW = max(1f, size.width - trackPadPx * 2f)
                                        val totalW = viewW * zoom
                                        val originX = trackPadPx - scrollFraction * totalW
                                        fun msToX(ms: Long): Float = originX + (ms.toFloat() / safeDuration) * totalW

                                        totalDragDx = 0f
                                        dragTarget = TimelineDragTarget.SCRUB
                                        dragClipIndex = -1
                                        dragClipLane = -1
                                        currentClipsBuffer = effectClips

                                        val fxEndPx = fxStartTopPx + fxLaneCount * fxStridePx
                                        if (hasAudio && start.y in audioTopPx..(audioTopPx + audioHeightPx)) {
                                            val lx = msToX(trimStartMs)
                                            val rx = msToX(effectiveTrimEnd)
                                            if (abs(start.x - lx) <= handleHitPx) {
                                                dragTarget = TimelineDragTarget.TRIM_LEFT
                                            } else if (abs(start.x - rx) <= handleHitPx) {
                                                dragTarget = TimelineDragTarget.TRIM_RIGHT
                                            }
                                        } else if (start.y in fxStartTopPx..fxEndPx) {
                                            val tappedLane = ((start.y - fxStartTopPx) / fxStridePx)
                                                .toInt()
                                                .coerceIn(0, fxLaneCount - 1)
                                            for (i in effectClips.indices.reversed()) {
                                                if (effectiveLanes.getOrNull(i) != tappedLane) continue
                                                val c = effectClips[i]
                                                val cx0 = msToX(c.startMs)
                                                val cx1 = msToX(c.endMs)
                                                if (start.x in (cx0 - handleHitPx)..(cx1 + handleHitPx)) {
                                                    dragClipIndex = i
                                                    dragClipLane = tappedLane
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
                                        dragClipIndex = -1
                                        dragClipLane = -1
                                    },
                                    onDragCancel = {
                                        dragTarget = TimelineDragTarget.NONE
                                        dragClipIndex = -1
                                        dragClipLane = -1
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

                        val fullX0 = msToX(0L)
                        val fullW = max(32f, msToX(safeDuration) - fullX0)
                        val r6 = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                        val r5 = CornerRadius(5.dp.toPx(), 5.dp.toPx())

                        // Row 1: Main Visualizer Filmstrip Track
                        drawRoundRect(
                            brush = Brush.horizontalGradient(
                                listOf(tc.mediaStart, tc.mediaMid, tc.mediaEnd)
                            ),
                            topLeft = Offset(fullX0, mediaTopPx),
                            size = Size(fullW, mediaHeightPx),
                            cornerRadius = r6
                        )
                        // Subtle vertical filmstrip frame dividers across the visualizer strip
                        val frameW = with(density) { 42.dp.toPx() }
                        var fx = fullX0 + frameW
                        while (fx < fullX0 + fullW - 8f) {
                            drawLine(
                                color = tc.mediaFrameLine,
                                start = Offset(fx, mediaTopPx + 3f),
                                end = Offset(fx, mediaTopPx + mediaHeightPx - 3f),
                                strokeWidth = 1f
                            )
                            fx += frameW
                        }
                        drawRoundRect(
                            color = tc.divider,
                            topLeft = Offset(fullX0, mediaTopPx),
                            size = Size(fullW, mediaHeightPx),
                            cornerRadius = r6,
                            style = Stroke(width = 1f)
                        )
                        if (fullW > 80f) {
                            drawRoundRect(
                                color = (if (tc.isDark) Color.Black else Color.White).copy(alpha = 0.35f),
                                topLeft = Offset(fullX0 + 6f, mediaTopPx + 6f),
                                size = Size(minOf(fullW - 12f, 165f), mediaHeightPx - 12f),
                                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                            )
                            drawText(
                                textMeasurer = textMeasurer,
                                text = s.timelineVisualizerPrefix(styleName),
                                topLeft = Offset(fullX0 + 11f, mediaTopPx + 10f),
                                style = TextStyle(
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = tc.mediaText
                                )
                            )
                        }

                        // Row 2: Audio Waveform Track
                        if (hasAudio) {
                            val trimX0 = msToX(trimStartMs)
                            val trimX1 = msToX(effectiveTrimEnd)
                            val audioW = max(18f, trimX1 - trimX0)
                            drawRoundRect(
                                color = tc.trackEmpty,
                                topLeft = Offset(fullX0, audioTopPx),
                                size = Size(fullW, audioHeightPx),
                                cornerRadius = r5
                            )
                            drawRoundRect(
                                color = tc.audioBg,
                                topLeft = Offset(trimX0, audioTopPx),
                                size = Size(audioW, audioHeightPx),
                                cornerRadius = r5
                            )
                            drawRoundRect(
                                color = tc.audioWave.copy(alpha = 0.6f),
                                topLeft = Offset(trimX0, audioTopPx),
                                size = Size(audioW, audioHeightPx),
                                cornerRadius = r5,
                                style = Stroke(width = 1f)
                            )
                            val nPeaks = peaks.size
                            if (nPeaks > 0) {
                                val stepW = totalW / nPeaks
                                val midY = audioTopPx + audioHeightPx * 0.62f
                                val maxAmp = audioHeightPx * 0.28f
                                for (i in 0 until nPeaks) {
                                    val px = originX + (i + 0.5f) * stepW
                                    if (px < trimX0 + 8f || px > trimX1 - 8f) continue
                                    val amp = max(0.1f, peaks[i]) * maxAmp
                                    drawLine(
                                        color = tc.audioWave.copy(alpha = 0.72f),
                                        start = Offset(px, midY - amp),
                                        end = Offset(px, midY + amp),
                                        strokeWidth = max(1.4f, stepW * 0.44f),
                                        cap = StrokeCap.Round
                                    )
                                }
                            }
                            if (audioW > 64f && trackLabel.isNotBlank()) {
                                drawText(
                                    textMeasurer = textMeasurer,
                                    text = trackLabel.take(26),
                                    topLeft = Offset(trimX0 + 10f, audioTopPx + 3f),
                                    style = TextStyle(
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = tc.audioText
                                    )
                                )
                            }
                            drawRoundRect(tc.handle, Offset(trimX0 + 1f, audioTopPx + 4f), Size(3.5f, audioHeightPx - 8f), CornerRadius(2f, 2f))
                            drawRoundRect(tc.handle, Offset(trimX1 - 4.5f, audioTopPx + 4f), Size(3.5f, audioHeightPx - 8f), CornerRadius(2f, 2f))
                        } else {
                            drawRoundRect(tc.trackEmpty, Offset(fullX0, audioTopPx), Size(fullW, audioHeightPx), r5)
                            drawRoundRect(tc.trackEmptyBorder, Offset(fullX0, audioTopPx), Size(fullW, audioHeightPx), r5, style = dashStroke)
                            drawText(
                                textMeasurer = textMeasurer,
                                text = s.timelineAddAudio,
                                topLeft = Offset(fullX0 + 12f, audioTopPx + 6f),
                                style = TextStyle(fontSize = 9.5.sp, fontWeight = FontWeight.Medium, color = tc.mutedIcon)
                            )
                        }

                        // Row 3: Text Track
                        if (showTextOverlay && textOverlayLabel.isNotBlank()) {
                            drawRoundRect(tc.textBg, Offset(fullX0, textTopPx), Size(fullW, textHeightPx), r5)
                            drawRoundRect(tc.textBorder.copy(alpha = 0.65f), Offset(fullX0, textTopPx), Size(fullW, textHeightPx), r5, style = Stroke(1f))
                            if (fullW > 56f) {
                                drawText(
                                    textMeasurer = textMeasurer,
                                    text = textOverlayLabel.take(30),
                                    topLeft = Offset(fullX0 + 10f, textTopPx + 5f),
                                    style = TextStyle(fontSize = 9.5.sp, fontWeight = FontWeight.SemiBold, color = tc.textContent)
                                )
                            }
                        } else {
                            drawRoundRect(tc.trackEmpty, Offset(fullX0, textTopPx), Size(fullW, textHeightPx), r5)
                            drawRoundRect(tc.trackEmptyBorder, Offset(fullX0, textTopPx), Size(fullW, textHeightPx), r5, style = dashStroke)
                            drawText(
                                textMeasurer = textMeasurer,
                                text = s.timelineAddText,
                                topLeft = Offset(fullX0 + 12f, textTopPx + 5f),
                                style = TextStyle(fontSize = 9.5.sp, fontWeight = FontWeight.Medium, color = tc.mutedIcon)
                            )
                        }

                        // Rows 4..N: Strictly Non-Overlapping FX Sub-Lanes
                        for (laneIdx in 0 until fxLaneCount) {
                            val laneTopPx = fxStartTopPx + laneIdx * fxStridePx
                            drawRoundRect(tc.trackEmpty, Offset(fullX0, laneTopPx), Size(fullW, fxHeightPx), r5)
                            if (effectClips.isEmpty() && laneIdx == 0) {
                                drawRoundRect(tc.trackEmptyBorder, Offset(fullX0, laneTopPx), Size(fullW, fxHeightPx), r5, style = dashStroke)
                            } else {
                                drawRoundRect(tc.divider, Offset(fullX0, laneTopPx), Size(fullW, fxHeightPx), r5, style = Stroke(0.8f))
                            }
                        }

                        // Clips drawn on their assigned non-overlapping lane (dragged clip on top)
                        for (pass in 0..1) {
                            for (i in effectClips.indices) {
                                val isDragged = i == dragClipIndex
                                if ((pass == 0 && isDragged) || (pass == 1 && !isDragged)) continue
                                val clip = effectClips[i]
                                val laneIdx = effectiveLanes.getOrElse(i) { 0 }.coerceIn(0, fxLaneCount - 1)
                                val laneTopPx = fxStartTopPx + laneIdx * fxStridePx
                                val cx0 = msToX(clip.startMs)
                                val cx1 = msToX(clip.endMs)
                                val cw = max(24f, cx1 - cx0)
                                val col = Color(clip.colorInt())
                                val isSelected = i == selectedEffectIndex

                                drawRoundRect(
                                    color = col.copy(alpha = if (isSelected) 0.42f else 0.28f),
                                    topLeft = Offset(cx0, laneTopPx),
                                    size = Size(cw, fxHeightPx),
                                    cornerRadius = r5
                                )
                                drawRoundRect(
                                    color = col,
                                    topLeft = Offset(cx0, laneTopPx),
                                    size = Size(4.dp.toPx(), fxHeightPx),
                                    cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                                )
                                if (isSelected) {
                                    drawRoundRect(
                                        color = tc.handle,
                                        topLeft = Offset(cx0, laneTopPx),
                                        size = Size(cw, fxHeightPx),
                                        cornerRadius = r5,
                                        style = Stroke(width = 2.dp.toPx())
                                    )
                                    drawRoundRect(tc.handle, Offset(cx0 + 2f, laneTopPx + 4f), Size(3.dp.toPx(), fxHeightPx - 8f), CornerRadius(2f, 2f))
                                    drawRoundRect(tc.handle, Offset(cx0 + cw - 3.dp.toPx() - 2f, laneTopPx + 4f), Size(3.dp.toPx(), fxHeightPx - 8f), CornerRadius(2f, 2f))
                                } else {
                                    drawRoundRect(
                                        color = col.copy(alpha = 0.65f),
                                        topLeft = Offset(cx0, laneTopPx),
                                        size = Size(cw, fxHeightPx),
                                        cornerRadius = r5,
                                        style = Stroke(width = 0.9f)
                                    )
                                }
                                if (cw > 44f) {
                                    drawText(
                                        textMeasurer = textMeasurer,
                                        text = clip.name(),
                                        topLeft = Offset(cx0 + 9.dp.toPx(), laneTopPx + 4.5f),
                                        style = TextStyle(
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = tc.clipText
                                        )
                                    )
                                }
                            }
                        }

                        // Optional Active Background Media Track
                        if (hasBgMedia && bgTopPx >= 0f) {
                            drawRoundRect(tc.bgTrack, Offset(fullX0, bgTopPx), Size(fullW, bgHeightPx), r5)
                            if (fullW > 56f) {
                                drawText(
                                    textMeasurer = textMeasurer,
                                    text = s.timelineBgLabel,
                                    topLeft = Offset(fullX0 + 10f, bgTopPx + 4f),
                                    style = TextStyle(fontSize = 9.sp, fontWeight = FontWeight.Medium, color = tc.bgTrackText)
                                )
                            }
                        }

                        // Optional Active Watermark / Logo Track
                        if (hasLogoWatermark && logoTopPx >= 0f) {
                            drawRoundRect(tc.logoTrack, Offset(fullX0, logoTopPx), Size(fullW, logoHeightPx), r5)
                            if (fullW > 56f) {
                                drawText(
                                    textMeasurer = textMeasurer,
                                    text = s.timelineBrandLabel,
                                    topLeft = Offset(fullX0 + 10f, logoTopPx + 4f),
                                    style = TextStyle(fontSize = 9.sp, fontWeight = FontWeight.Medium, color = tc.logoTrackText)
                                )
                            }
                        }

                        // Continuous crisp themed playhead line
                        val playX = msToX(positionMs).coerceIn(trackPadPx * 0.5f, w - trackPadPx * 0.5f)
                        drawLine(
                            color = tc.playhead,
                            start = Offset(playX, 0f),
                            end = Offset(playX, h),
                            strokeWidth = 2f
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CapCutLaneIcon(
    icon: ImageVector,
    contentDescription: String,
    tint: Color,
    chipBg: Color,
    mutedTint: Color,
    badgeTextColor: Color,
    active: Boolean,
    badgeText: String? = null,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(24.dp)
                .clip(RoundedCornerShape(7.dp))
                .background(chipBg)
                .border(
                    width = 0.8.dp,
                    color = if (active) tint.copy(alpha = 0.55f) else mutedTint.copy(alpha = 0.22f),
                    shape = RoundedCornerShape(7.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (active) tint else mutedTint,
                modifier = Modifier.size(14.dp)
            )
        }
        if (!badgeText.isNullOrBlank()) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(tint),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = badgeText,
                    fontSize = 7.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = badgeTextColor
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
