package com.zenvu.app.shindozk.ui.sheets

import android.graphics.Bitmap
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zenvu.app.shindozk.data.EffectClip
import com.zenvu.app.shindozk.ui.theme.LocalStudioPalette
import com.zenvu.app.shindozk.ui.theme.LocalStudioStrings
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private object FxSheetColors {
    val Base: Color @Composable get() = LocalStudioPalette.current.panelSurface
    val Card: Color @Composable get() = LocalStudioPalette.current.panelElevated
    val SearchFill: Color @Composable get() = LocalStudioPalette.current.panelHighest.copy(alpha = 0.72f)
    val Accent: Color @Composable get() = MaterialTheme.colorScheme.primary
    val OnAccent: Color @Composable get() = MaterialTheme.colorScheme.onPrimary
    val Divider: Color @Composable get() = LocalStudioPalette.current.hairline
    val TextPrimary: Color @Composable get() = MaterialTheme.colorScheme.onSurface
    val TextSecondary: Color @Composable get() = MaterialTheme.colorScheme.onSurfaceVariant
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EffectLibrarySheet(
    previewSnapshot: Bitmap?,
    onAddEffect: (effectType: Int, fullTrack: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val s = LocalStudioStrings.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var search by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableIntStateOf(0) }
    var applyFullTrack by remember { mutableStateOf(false) }

    val effectIndices = remember(search, selectedCategory) {
        EffectClip.NAMES.indices.filter { idx ->
            val catMatch = selectedCategory == 0 || EffectClip.EFFECT_CATEGORY[idx] == selectedCategory
            val textMatch = search.isBlank() || EffectClip.NAMES[idx].contains(search, ignoreCase = true)
            catMatch && textMatch
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = FxSheetColors.Base,
        contentColor = FxSheetColors.TextPrimary,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 10.dp, bottom = 4.dp)
                    .width(34.dp)
                    .height(3.dp)
                    .clip(CircleShape)
                    .background(FxSheetColors.TextSecondary.copy(alpha = 0.35f))
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 12.dp, top = 2.dp, bottom = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = s.effectsLibraryTitle(effectIndices.size),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = FxSheetColors.TextPrimary
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = if (applyFullTrack) s.fullTrackLabel else s.cursorSpanLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = FxSheetColors.TextSecondary
                    )
                    Switch(
                        checked = applyFullTrack,
                        onCheckedChange = { applyFullTrack = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = FxSheetColors.OnAccent,
                            checkedTrackColor = FxSheetColors.Accent
                        ),
                        modifier = Modifier.testTag("effect_full_track_switch")
                    )
                }
            }

            // CapCraft Search Bar Pill + Checkmark
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(FxSheetColors.SearchFill)
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.Search, null, tint = FxSheetColors.TextSecondary, modifier = Modifier.size(18.dp))
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                        if (search.isEmpty()) {
                            Text(s.panel.searchEffectsPlaceholder, style = MaterialTheme.typography.bodyMedium, color = FxSheetColors.TextSecondary)
                        }
                        BasicTextField(
                            value = search,
                            onValueChange = { search = it },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = FxSheetColors.TextPrimary),
                            cursorBrush = SolidColor(FxSheetColors.Accent),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("effect_search_field")
                        )
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Check, s.done, tint = FxSheetColors.TextPrimary, modifier = Modifier.size(22.dp))
                }
            }

            // Underline Category Tabs
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Rounded.BookmarkBorder,
                    contentDescription = null,
                    tint = FxSheetColors.TextSecondary,
                    modifier = Modifier.padding(horizontal = 12.dp).size(18.dp)
                )
                Box(modifier = Modifier.width(1.dp).height(16.dp).background(FxSheetColors.Divider))
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    s.panel.fxCategories.forEachIndexed { idx, label ->
                        val selected = selectedCategory == idx
                        Column(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clickable { selectedCategory = idx }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (selected) FxSheetColors.TextPrimary else FxSheetColors.TextSecondary,
                                maxLines = 1
                            )
                            Box(
                                modifier = Modifier
                                    .width(20.dp)
                                    .height(2.dp)
                                    .clip(CircleShape)
                                    .background(if (selected) FxSheetColors.Accent else Color.Transparent)
                            )
                        }
                    }
                }
            }
            Box(modifier = Modifier.fillMaxWidth().height(0.6.dp).background(FxSheetColors.Divider))

            LazyVerticalGrid(
                columns = GridCells.Fixed(4),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 210.dp, max = 380.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(effectIndices, key = { it }) { effectType ->
                    EffectGridCard(
                        effectType = effectType,
                        snapshot = previewSnapshot,
                        onClick = {
                            onAddEffect(effectType, applyFullTrack)
                            onDismiss()
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun EffectGridCard(
    effectType: Int,
    snapshot: Bitmap?,
    onClick: () -> Unit
) {
    val accent = Color(EffectClip.COLORS[effectType])
    val inf = rememberInfiniteTransition(label = "fx_$effectType")
    val phase by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1700, easing = LinearEasing), RepeatMode.Restart),
        label = "p"
    )
    val scaleAnim = when (effectType) {
        EffectClip.ZOOM, EffectClip.DOLLY -> 1f + 0.12f * sin(phase * 2f * PI.toFloat())
        else -> 1f
    }
    val rotAnim = when (effectType) {
        EffectClip.SPIN -> phase * 24f - 12f
        else -> 0f
    }
    val txAnim = when (effectType) {
        EffectClip.SHAKE -> sin(phase * 12f * PI.toFloat()) * 4f
        else -> 0f
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("effect_card_$effectType"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(10.dp))
                .background(FxSheetColors.Card)
                .border(0.7.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center
        ) {
            if (snapshot != null && !snapshot.isRecycled) {
                Image(
                    bitmap = snapshot.asImageBitmap(),
                    contentDescription = EffectClip.NAMES[effectType],
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = scaleAnim
                            scaleY = scaleAnim
                            rotationZ = rotAnim
                            translationX = txAnim
                        }
                )
            }
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                drawRect(Brush.verticalGradient(listOf(Color.Transparent, accent.copy(alpha = 0.30f))))
                when (effectType) {
                    EffectClip.FLASH -> {
                        val alpha = (0.35f * (0.5f + 0.5f * sin(phase * 6.28f)))
                        drawRect(Color.White.copy(alpha = alpha))
                    }
                    EffectClip.CHROMA -> {
                        drawCircle(Color.Cyan.copy(alpha = 0.45f), w * 0.22f, Offset(w * 0.45f, h * 0.5f))
                        drawCircle(Color.Magenta.copy(alpha = 0.45f), w * 0.22f, Offset(w * 0.55f, h * 0.5f))
                    }
                    EffectClip.BURST -> {
                        for (i in 0 until 8) {
                            val ang = i * (2f * PI / 8f).toFloat()
                            val r = w * 0.35f * phase
                            drawCircle(accent, 3f, Offset(w * 0.5f + cos(ang) * r, h * 0.5f + sin(ang) * r))
                        }
                    }
                    EffectClip.GLITCH -> {
                        val yBand = h * ((phase * 1.4f) % 1f)
                        drawRect(accent.copy(alpha = 0.55f), Offset(0f, yBand), androidx.compose.ui.geometry.Size(w, 5f))
                    }
                    EffectClip.WAVE -> {
                        drawCircle(accent.copy(alpha = 0.65f), w * 0.38f * phase, Offset(w * 0.5f, h * 0.5f))
                    }
                    else -> {
                        drawCircle(accent.copy(alpha = 0.7f), 4.5f, Offset(w * 0.5f, h * 0.5f))
                    }
                }
            }
        }
        Text(
            text = EffectClip.NAMES[effectType],
            fontSize = 10.5.sp,
            color = FxSheetColors.TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
