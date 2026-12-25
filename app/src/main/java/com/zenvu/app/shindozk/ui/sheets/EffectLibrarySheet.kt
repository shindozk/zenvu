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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.zenvu.app.shindozk.data.EffectClip
import com.zenvu.app.shindozk.ui.theme.LocalStudioStrings
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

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
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.22f),
                            MaterialTheme.colorScheme.surfaceContainerLow
                        )
                    )
                )
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = s.effectsLibraryTitle(effectIndices.size),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = if (applyFullTrack) s.fullTrackLabel else s.cursorSpanLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Switch(
                        checked = applyFullTrack,
                        onCheckedChange = { applyFullTrack = it },
                        modifier = Modifier.testTag("effect_full_track_switch")
                    )
                }
            }

            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                singleLine = true,
                placeholder = { Text(s.searchEffectPlaceholder) },
                leadingIcon = {
                    Icon(
                        Icons.Rounded.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("effect_search_field")
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                EffectClip.CATEGORIES.forEachIndexed { idx, label ->
                    FilterChip(
                        selected = selectedCategory == idx,
                        onClick = { selectedCategory = idx },
                        label = { Text(label) }
                    )
                }
            }

            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 200.dp, max = 380.dp),
                contentPadding = PaddingValues(bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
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
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(6.dp)
            .testTag("effect_card_$effectType"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHighest),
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
                drawRect(
                    brush = Brush.verticalGradient(
                        listOf(Color.Transparent, accent.copy(alpha = 0.25f))
                    )
                )
                when (effectType) {
                    EffectClip.FLASH -> {
                        val alpha = (0.35f * (0.5f + 0.5f * sin(phase * 6.28f)))
                        drawRect(Color.White.copy(alpha = alpha))
                    }
                    EffectClip.CHROMA -> {
                        drawCircle(Color.Cyan.copy(alpha = 0.45f), w * 0.22f, Offset(w * 0.46f, h * 0.5f))
                        drawCircle(Color.Magenta.copy(alpha = 0.45f), w * 0.22f, Offset(w * 0.54f, h * 0.5f))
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
                        drawRect(accent.copy(alpha = 0.55f), Offset(0f, yBand), androidx.compose.ui.geometry.Size(w, 6f))
                    }
                    EffectClip.WAVE -> {
                        drawCircle(accent.copy(alpha = 0.65f), w * 0.38f * phase, Offset(w * 0.5f, h * 0.5f))
                    }
                    else -> {
                        drawCircle(accent.copy(alpha = 0.65f), 5f, Offset(w * 0.5f, h * 0.5f))
                    }
                }
            }
        }
        Text(
            text = EffectClip.NAMES[effectType],
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
