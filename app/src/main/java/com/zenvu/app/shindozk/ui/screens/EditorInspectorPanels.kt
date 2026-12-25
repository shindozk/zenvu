package com.zenvu.app.shindozk.ui.screens

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.GifBox
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zenvu.app.shindozk.data.ColorUtils
import com.zenvu.app.shindozk.data.Config
import com.zenvu.app.shindozk.data.EffectClip
import com.zenvu.app.shindozk.ui.components.LogoCornerPicker
import com.zenvu.app.shindozk.ui.components.ParticleMiniArt
import com.zenvu.app.shindozk.ui.components.RatioMiniIcon
import com.zenvu.app.shindozk.ui.components.StyleMiniArt
import com.zenvu.app.shindozk.ui.theme.InstrumentSerifFont
import com.zenvu.app.shindozk.ui.theme.JetBrainsMonoFont
import com.zenvu.app.shindozk.ui.theme.LocalStudioStrings
import com.zenvu.app.shindozk.ui.theme.PlusJakartaSansFont
import com.zenvu.app.shindozk.ui.theme.SpaceGroteskFont
import com.zenvu.app.shindozk.ui.theme.LocalStudioPalette
import com.zenvu.app.shindozk.ui.viewmodel.ZenvuUiState
import com.zenvu.app.shindozk.ui.viewmodel.ZenvuViewModel
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private object PanelColors {
    val Surface: Color @Composable get() = LocalStudioPalette.current.panelSurface.copy(alpha = 0.85f)
    val Card: Color @Composable get() = LocalStudioPalette.current.panelElevated
    val SearchFill: Color @Composable get() = LocalStudioPalette.current.panelHighest.copy(alpha = 0.72f)
    val Accent: Color @Composable get() = MaterialTheme.colorScheme.primary
    val OnAccent: Color @Composable get() = MaterialTheme.colorScheme.onPrimary
    val TextPrimary: Color @Composable get() = MaterialTheme.colorScheme.onSurface
    val TextSecondary: Color @Composable get() = MaterialTheme.colorScheme.onSurfaceVariant
    val Divider: Color @Composable get() = LocalStudioPalette.current.hairline
    val SelectedStroke: Color @Composable get() = MaterialTheme.colorScheme.primary
}

/**
 * CapCraft / CapCut-styled docked content panel below preview:
 * - Clean search bar pill + checkmark confirm + Tune/Settings button opening ContentSettingsModal
 * - Crisp cyan-underlined horizontal category tabs
 * - 4-column visual square card grids (with None card and white selection border)
 * - Dedicated Text panel matching Templates / Fonts / Styles / Effects / Animations / Position
 */
@Composable
fun DockedInspectorDrawer(
    activeTool: Int,
    state: ZenvuUiState,
    onClose: () -> Unit,
    onOpenSettingsModal: (Int) -> Unit,
    onOpenAudioPicker: () -> Unit,
    onUseBeatDemo: () -> Unit,
    onTrimChange: (Long, Long) -> Unit,
    onOpenEffectLibrary: () -> Unit,
    onAddEffect: (Int, Boolean) -> Unit,
    onClearEffects: () -> Unit,
    onApplyPreset: (Int) -> Unit,
    onRandomizeVisual: () -> Unit,
    onResetVisual: () -> Unit,
    onApplyEffectCombo: (Int) -> Unit,
    onUpdateConfig: (Boolean, (Config) -> Unit) -> Unit,
    onImportBgImage: (Uri) -> Unit,
    onImportBgVideoOrGif: (Uri, Boolean) -> Unit,
    onClearBg: () -> Unit,
    onImportCenterCover: (Uri) -> Unit,
    onClearCenterCover: () -> Unit,
    onImportLogo: (Uri) -> Unit,
    onClearLogo: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(if (activeTool == ZenvuViewModel.TOOL_TEXT) 316.dp else 284.dp)
            .background(PanelColors.Surface)
    ) {
        when (activeTool) {
            ZenvuViewModel.TOOL_EFFECTS -> CapCraftEffectsPanel(
                state = state,
                onClose = onClose,
                onOpenSettings = { onOpenSettingsModal(ZenvuViewModel.TOOL_EFFECTS) },
                onAddEffect = onAddEffect,
                onClearEffects = onClearEffects,
                onApplyEffectCombo = onApplyEffectCombo,
                onOpenFullLibrary = onOpenEffectLibrary
            )
            ZenvuViewModel.TOOL_VISUAL -> CapCraftVisualPanel(
                cfg = state.config,
                onClose = onClose,
                onOpenSettings = { onOpenSettingsModal(ZenvuViewModel.TOOL_VISUAL) },
                onApplyPreset = onApplyPreset,
                onUpdateConfig = onUpdateConfig
            )
            ZenvuViewModel.TOOL_TEXT -> CapCraftTextPanel(
                cfg = state.config,
                onClose = onClose,
                onOpenSettings = { onOpenSettingsModal(ZenvuViewModel.TOOL_TEXT) },
                onUpdateConfig = onUpdateConfig
            )
            ZenvuViewModel.TOOL_AUDIO -> CapCraftAudioPanel(
                state = state,
                onClose = onClose,
                onOpenSettings = { onOpenSettingsModal(ZenvuViewModel.TOOL_AUDIO) },
                onOpenAudioPicker = onOpenAudioPicker,
                onUseBeatDemo = onUseBeatDemo,
                onTrimChange = onTrimChange
            )
            ZenvuViewModel.TOOL_BG -> CapCraftBgPanel(
                cfg = state.config,
                onClose = onClose,
                onOpenSettings = { onOpenSettingsModal(ZenvuViewModel.TOOL_BG) },
                onUpdateConfig = onUpdateConfig,
                onImportBgImage = onImportBgImage,
                onImportBgVideoOrGif = onImportBgVideoOrGif,
                onClearBg = onClearBg,
                onImportCenterCover = onImportCenterCover,
                onClearCenterCover = onClearCenterCover
            )
            ZenvuViewModel.TOOL_LOGO -> CapCraftBrandPanel(
                cfg = state.config,
                onClose = onClose,
                onOpenSettings = { onOpenSettingsModal(ZenvuViewModel.TOOL_LOGO) },
                onUpdateConfig = onUpdateConfig,
                onImportLogo = onImportLogo,
                onClearLogo = onClearLogo
            )
            ZenvuViewModel.TOOL_FORMAT -> CapCraftFormatPanel(
                cfg = state.config,
                onClose = onClose,
                onOpenSettings = { onOpenSettingsModal(ZenvuViewModel.TOOL_FORMAT) },
                onUpdateConfig = onUpdateConfig
            )
        }
    }
}

/**
 * Matches CapCraft Screenshot 1 (`Effects` tab):
 * Search bar pill + Settings button + checkmark ✓
 * Underline category tabs (`All`, `Motion`, `Light`, `Distort`, `Style`)
 * 4-column visual preview grid starting with `None` card
 */
@Composable
private fun CapCraftEffectsPanel(
    state: ZenvuUiState,
    onClose: () -> Unit,
    onOpenSettings: () -> Unit,
    onAddEffect: (Int, Boolean) -> Unit,
    onClearEffects: () -> Unit,
    onApplyEffectCombo: (Int) -> Unit,
    onOpenFullLibrary: () -> Unit
) {
    val s = LocalStudioStrings.current
    var search by remember { mutableStateOf("") }
    var selectedCat by remember { mutableIntStateOf(0) }
    val activeType = state.effectClips.getOrNull(state.selectedEffectIndex)?.type ?: -1

    val itemsList = remember(search, selectedCat) {
        EffectClip.NAMES.indices.filter { idx ->
            val catOk = selectedCat == 0 || EffectClip.EFFECT_CATEGORY[idx] == selectedCat
            val qOk = search.isBlank() || EffectClip.NAMES[idx].contains(search, ignoreCase = true)
            catOk && qOk
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        CapCraftSearchHeader(
            query = search,
            onQueryChange = { search = it },
            placeholder = s.panel.searchEffectsPlaceholder,
            onSettingsClick = onOpenSettings,
            onConfirmClick = onClose
        )

        UnderlineCategoryBar(
            tabs = s.panel.fxCategories,
            selectedIndex = selectedCat,
            leadingIcon = Icons.Rounded.BookmarkBorder,
            onLeadingClick = onOpenFullLibrary,
            onSelect = { selectedCat = it }
        )

        LazyVerticalGrid(
            columns = GridCells.Fixed(4),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            if (search.isBlank() && selectedCat == 0) {
                item(key = "fx_none") {
                    CapCraftSquareTile(
                        label = s.panel.noneLabel,
                        selected = state.effectClips.isEmpty() || activeType < 0,
                        onClick = onClearEffects
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(PanelColors.Card),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Block,
                                contentDescription = s.panel.noneLabel,
                                tint = PanelColors.TextSecondary,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }
            }

            items(itemsList, key = { "fx_$it" }) { effectType ->
                val isSelected = activeType == effectType
                CapCraftSquareTile(
                    label = EffectClip.NAMES[effectType],
                    selected = isSelected,
                    onClick = {
                        if (isSelected) onOpenSettings()
                        else onAddEffect(effectType, false)
                    },
                    modifier = Modifier.testTag("effect_card_$effectType")
                ) {
                    EffectThumbArt(effectType = effectType, snapshot = state.previewSnapshot)
                }
            }
        }
    }
}

/**
 * Matches CapCraft Screenshot 1 style for Visualizer Styles & Palettes.
 */
@Composable
private fun CapCraftVisualPanel(
    cfg: Config,
    onClose: () -> Unit,
    onOpenSettings: () -> Unit,
    onApplyPreset: (Int) -> Unit,
    onUpdateConfig: (Boolean, (Config) -> Unit) -> Unit
) {
    val context = LocalContext.current
    val s = LocalStudioStrings.current
    var search by remember { mutableStateOf("") }
    var tabIdx by remember { mutableIntStateOf(0) } // 0=Styles, 1=Palettes, 2=Presets

    val filteredStyles = remember(search) {
        Config.STYLE_NAMES.indices.filter {
            search.isBlank() || Config.STYLE_NAMES[it].contains(search, ignoreCase = true)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        CapCraftSearchHeader(
            query = search,
            onQueryChange = { search = it },
            placeholder = s.panel.searchStylesPlaceholder,
            onSettingsClick = onOpenSettings,
            onConfirmClick = onClose
        )

        UnderlineCategoryBar(
            tabs = listOf(s.visualizerStyle, s.colorPalette, s.quickPresets),
            selectedIndex = tabIdx,
            leadingIcon = Icons.Rounded.Tune,
            onLeadingClick = onOpenSettings,
            onSelect = { tabIdx = it }
        )

        when (tabIdx) {
            0 -> LazyVerticalGrid(
                columns = GridCells.Fixed(4),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth().weight(1f)
            ) {
                items(filteredStyles, key = { "st_$it" }) { idx ->
                    val selected = cfg.style == idx
                    CapCraftSquareTile(
                        label = Config.STYLE_NAMES[idx],
                        selected = selected,
                        onClick = {
                            if (selected) onOpenSettings()
                            else onUpdateConfig(true) { it.style = idx }
                        }
                    ) {
                        StyleMiniArt(
                            styleIndex = idx,
                            primaryColor = Color(cfg.primaryColor),
                            secondaryColor = Color(cfg.secondaryColor),
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }
            1 -> LazyVerticalGrid(
                columns = GridCells.Fixed(4),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth().weight(1f)
            ) {
                items(Config.PALETTE_NAMES.indices.toList(), key = { "pal_$it" }) { idx ->
                    val selected = cfg.paletteIndex == idx
                    val isDyn = idx == Config.PALETTE_NAMES.lastIndex
                    val c1 = if (isDyn) PanelColors.Accent else Color(Config.PALETTE_PRIMARY[idx])
                    val c2 = if (isDyn) Color(0xFFA78BFA) else Color(Config.PALETTE_SECONDARY[idx])
                    CapCraftSquareTile(
                        label = Config.PALETTE_NAMES[idx],
                        selected = selected,
                        onClick = {
                            val seed = ColorUtils.resolveDynamicSeed(context, 0)
                            onUpdateConfig(true) { it.applyPalette(idx, seed) }
                        }
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Brush.linearGradient(listOf(c1, c2)))
                        )
                    }
                }
            }
            else -> LazyVerticalGrid(
                columns = GridCells.Fixed(4),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth().weight(1f)
            ) {
                val presetNames = listOf("NCS Radial", "TrapNation", "ChillNation", "Orbit")
                items(presetNames.indices.toList(), key = { "pre_$it" }) { idx ->
                    CapCraftSquareTile(
                        label = presetNames[idx],
                        selected = false,
                        onClick = { onApplyPreset(idx) }
                    ) {
                        StyleMiniArt(
                            styleIndex = idx,
                            primaryColor = Color(Config.PALETTE_PRIMARY[idx.coerceAtMost(6)]),
                            secondaryColor = Color(Config.PALETTE_SECONDARY[idx.coerceAtMost(6)]),
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }
        }
    }
}

/**
 * Matches CapCraft Screenshot 2 (`Text` tab) 1:1:
 * 1) Dark rounded `Enter text` field with expand/settings icon inside + checkmark ✓ on the right
 * 2) Centered drag handle
 * 3) Cyan-underlined tabs: `Templates | Fonts | Styles | Effects | Animations | Position`
 * 4) Under Fonts: search icon + category tabs (`All | Clean | Bold | Script | Serif | Mono`)
 *    + 4-column rounded typeface preview tiles with crisp white selection border!
 */
@Composable
private fun CapCraftTextPanel(
    cfg: Config,
    onClose: () -> Unit,
    onOpenSettings: () -> Unit,
    onUpdateConfig: (Boolean, (Config) -> Unit) -> Unit
) {
    val s = LocalStudioStrings.current
    var mainTab by remember { mutableIntStateOf(1) } // Default to Fonts just like Screenshot 2!
    var fontCat by remember { mutableIntStateOf(0) }
    var searchOpen by remember { mutableStateOf(false) }
    var fontSearch by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize()) {
        // 1) Top Input Row: `Enter text` + expand modal icon inside + checkmark ✓
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 6.dp, top = 8.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(42.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(PanelColors.SearchFill)
                    .padding(start = 12.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (cfg.titleText.isEmpty()) {
                        Text(
                            text = s.panel.enterTextPlaceholder,
                            style = MaterialTheme.typography.bodyMedium,
                            color = PanelColors.TextSecondary
                        )
                    }
                    BasicTextField(
                        value = cfg.titleText,
                        onValueChange = { v -> onUpdateConfig(false) { it.titleText = v; it.showText = true } },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = PanelColors.TextPrimary),
                        cursorBrush = SolidColor(PanelColors.Accent),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("text_title_input")
                    )
                }
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.testTag("text_open_settings_modal")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.OpenInFull,
                        contentDescription = s.panel.adjustSettingsCd,
                        tint = PanelColors.TextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            IconButton(
                onClick = onClose,
                modifier = Modifier.testTag("close_inspector_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = s.done,
                    tint = PanelColors.TextPrimary,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        // 2) Subtle centered drag handle
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .width(34.dp)
                    .height(3.dp)
                    .clip(CircleShape)
                    .background(PanelColors.TextSecondary.copy(alpha = 0.35f))
            )
        }

        // 3) Primary Underline Tabs (`Templates | Fonts | Styles | Effects | Animations | Position`)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            s.panel.textTabs.forEachIndexed { idx, label ->
                val selected = mainTab == idx
                Column(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clickable { mainTab = idx }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        color = if (selected) PanelColors.TextPrimary else PanelColors.TextSecondary,
                        maxLines = 1
                    )
                    Box(
                        modifier = Modifier
                            .width(24.dp)
                            .height(2.dp)
                            .clip(CircleShape)
                            .background(if (selected) PanelColors.Accent else Color.Transparent)
                    )
                }
            }
        }

        Box(modifier = Modifier.fillMaxWidth().height(0.6.dp).background(PanelColors.Divider))

        // 4) Tab Content
        when (mainTab) {
            0 -> TextTemplatesGrid(cfg, onUpdateConfig)
            1 -> {
                // Font sub-filter row matching Screenshot 2 (`🔍 | 🔖 | All Clean Bold Script Serif Mono`)
                if (searchOpen) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                            .height(36.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(PanelColors.SearchFill)
                            .padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Rounded.Search, null, tint = PanelColors.TextSecondary, modifier = Modifier.size(16.dp))
                        BasicTextField(
                            value = fontSearch,
                            onValueChange = { fontSearch = it },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodySmall.copy(color = PanelColors.TextPrimary),
                            cursorBrush = SolidColor(PanelColors.Accent),
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { fontSearch = ""; searchOpen = false }) {
                            Icon(Icons.Rounded.Check, s.done, tint = PanelColors.Accent, modifier = Modifier.size(16.dp))
                        }
                    }
                } else {
                    UnderlineCategoryBar(
                        tabs = s.panel.fontCategories,
                        selectedIndex = fontCat,
                        leadingIcon = Icons.Rounded.Search,
                        onLeadingClick = { searchOpen = true },
                        onSelect = { fontCat = it }
                    )
                }

                val fontIndices = remember(fontCat, fontSearch) {
                    Config.TEXT_FONT_NAMES.indices.filter { idx ->
                        val catOk = when (fontCat) {
                            1 -> idx in listOf(0, 1, 2, 11) // Clean
                            2 -> idx in listOf(3, 9) // Bold
                            3 -> idx in listOf(7, 10) // Script/Casual
                            4 -> idx in listOf(4, 5, 8) // Serif
                            5 -> idx in listOf(6, 8) // Mono
                            else -> true
                        }
                        val qOk = fontSearch.isBlank() || Config.TEXT_FONT_NAMES[idx].contains(fontSearch, ignoreCase = true)
                        catOk && qOk
                    }
                }

                LazyVerticalGrid(
                    columns = GridCells.Fixed(4),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth().weight(1f)
                ) {
                    // First utility tile opens Text Settings modal for subtitle, size & position
                    item(key = "font_cfg") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(PanelColors.Card)
                                .border(0.7.dp, PanelColors.Divider, RoundedCornerShape(10.dp))
                                .clickable(onClick = onOpenSettings),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Rounded.Tune, null, tint = PanelColors.TextPrimary, modifier = Modifier.size(14.dp))
                                Text(
                                    text = s.panel.adjustSettingsLabel,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = PanelColors.TextPrimary,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    items(fontIndices, key = { "fnt_$it" }) { idx ->
                        val selected = cfg.textFont == idx
                        val preview = fontPreviewSpec(idx)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(PanelColors.Card)
                                .border(
                                    width = if (selected) 1.8.dp else 0.7.dp,
                                    color = if (selected) PanelColors.SelectedStroke else PanelColors.Divider,
                                    shape = RoundedCornerShape(10.dp)
                                )
                                .clickable { onUpdateConfig(true) { it.textFont = idx; it.showText = true } }
                                .padding(horizontal = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = Config.TEXT_FONT_NAMES[idx],
                                fontFamily = preview.family,
                                fontWeight = preview.weight,
                                fontStyle = preview.style,
                                fontSize = 12.sp,
                                color = PanelColors.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
            2 -> {
                // Styles (`Filled`, `Outline`, `Neon`)
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth().weight(1f)
                ) {
                    items(Config.TEXT_STYLE_NAMES.indices.toList(), key = { "ts_$it" }) { idx ->
                        val selected = cfg.textStyle == idx
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(68.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(PanelColors.Card)
                                .border(
                                    width = if (selected) 1.8.dp else 0.7.dp,
                                    color = if (selected) PanelColors.SelectedStroke else PanelColors.Divider,
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .clickable { onUpdateConfig(true) { it.textStyle = idx; it.showText = true } },
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "Aa",
                                    fontFamily = SpaceGroteskFont,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 22.sp,
                                    color = when (idx) {
                                        1 -> PanelColors.TextSecondary
                                        2 -> PanelColors.Accent
                                        else -> PanelColors.TextPrimary
                                    }
                                )
                                Text(Config.TEXT_STYLE_NAMES[idx], fontSize = 10.sp, color = PanelColors.TextSecondary)
                            }
                        }
                    }
                }
            }
            3 -> {
                // Text Effects (Beat pulse + glow toggle + quick settings modal)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        QuickToggleTile("Beat Pulse", cfg.textBeat, Modifier.weight(1f)) {
                            onUpdateConfig(true) { it.textBeat = !cfg.textBeat }
                        }
                        QuickToggleTile("Visible", cfg.showText, Modifier.weight(1f)) {
                            onUpdateConfig(true) { it.showText = !cfg.showText }
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(PanelColors.Card)
                                .border(0.7.dp, PanelColors.Accent.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                                .clickable(onClick = onOpenSettings),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Icon(Icons.Rounded.Tune, null, tint = PanelColors.Accent, modifier = Modifier.size(15.dp))
                                Text(s.panel.adjustSettingsLabel, fontSize = 11.sp, color = PanelColors.Accent)
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(s.textSizeLabel, fontSize = 12.sp, color = PanelColors.TextSecondary)
                        Text("${(cfg.textSize * 100).roundToInt()}%", fontFamily = JetBrainsMonoFont, fontSize = 11.sp, color = PanelColors.Accent)
                    }
                    Slider(
                        value = cfg.textSize.coerceIn(0.6f, 1.6f),
                        onValueChange = { v -> onUpdateConfig(false) { it.textSize = v } },
                        valueRange = 0.6f..1.6f,
                        colors = SliderDefaults.colors(
                            thumbColor = PanelColors.Accent,
                            activeTrackColor = PanelColors.Accent,
                            inactiveTrackColor = PanelColors.Divider
                        )
                    )
                }
            }
            4 -> {
                // Animations 4-column grid matching Screenshot 2
                LazyVerticalGrid(
                    columns = GridCells.Fixed(4),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth().weight(1f)
                ) {
                    items(Config.TEXT_ANIM_NAMES.indices.toList(), key = { "ta_$it" }) { idx ->
                        val selected = cfg.textAnim == idx
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(PanelColors.Card)
                                .border(
                                    width = if (selected) 1.8.dp else 0.7.dp,
                                    color = if (selected) PanelColors.SelectedStroke else PanelColors.Divider,
                                    shape = RoundedCornerShape(10.dp)
                                )
                                .clickable { onUpdateConfig(true) { it.textAnim = idx; it.showText = true } },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = Config.TEXT_ANIM_NAMES[idx],
                                fontSize = 11.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (selected) PanelColors.TextPrimary else PanelColors.TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
            else -> {
                // Position + Subtitle quick access
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Config.TEXT_POS_NAMES.forEachIndexed { idx, name ->
                            val selected = cfg.textPosition == idx
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(PanelColors.Card)
                                    .border(if (selected) 1.6.dp else 0.7.dp, if (selected) PanelColors.SelectedStroke else PanelColors.Divider, RoundedCornerShape(10.dp))
                                    .clickable { onUpdateConfig(true) { it.textPosition = idx; it.showText = true } },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(name, fontSize = 12.sp, color = if (selected) PanelColors.TextPrimary else PanelColors.TextSecondary)
                            }
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(40.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(PanelColors.SearchFill)
                            .padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            if (cfg.artistText.isEmpty()) {
                                Text(s.subtitleArtistLabel, fontSize = 12.sp, color = PanelColors.TextSecondary)
                            }
                            BasicTextField(
                                value = cfg.artistText,
                                onValueChange = { v -> onUpdateConfig(false) { it.artistText = v; it.showText = true } },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodySmall.copy(color = PanelColors.TextPrimary),
                                cursorBrush = SolidColor(PanelColors.Accent),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("text_artist_input")
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TextTemplatesGrid(
    cfg: Config,
    onUpdateConfig: (Boolean, (Config) -> Unit) -> Unit
) {
    data class TextTpl(val name: String, val font: Int, val style: Int, val anim: Int, val sample: String)
    val templates = remember {
        listOf(
            TextTpl("Neon Drop", 3, 2, 1, "DROP"),
            TextTpl("Minimal", 0, 0, 3, "Clean"),
            TextTpl("Lo-Fi Serif", 4, 0, 3, "Chill"),
            TextTpl("Cyber Mono", 6, 2, 6, "CODE"),
            TextTpl("Trap Bold", 3, 1, 2, "BASS"),
            TextTpl("Wave", 2, 0, 7, "WAVE"),
            TextTpl("Cursive", 10, 0, 4, "Vibe"),
            TextTpl("Outline", 9, 1, 8, "SYNC")
        )
    }
    LazyVerticalGrid(
        columns = GridCells.Fixed(4),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        items(templates, key = { it.name }) { tpl ->
            val selected = cfg.textFont == tpl.font && cfg.textStyle == tpl.style && cfg.textAnim == tpl.anim
            val prev = fontPreviewSpec(tpl.font)
            CapCraftSquareTile(
                label = tpl.name,
                selected = selected,
                onClick = {
                    onUpdateConfig(true) {
                        it.textFont = tpl.font
                        it.textStyle = tpl.style
                        it.textAnim = tpl.anim
                        it.showText = true
                    }
                }
            ) {
                Box(
                    modifier = Modifier.fillMaxSize().background(PanelColors.Card),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = tpl.sample,
                        fontFamily = prev.family,
                        fontWeight = prev.weight,
                        fontStyle = prev.style,
                        fontSize = 15.sp,
                        color = if (tpl.style == 2) PanelColors.Accent else Color.White
                    )
                }
            }
        }
    }
}

@Composable
private fun CapCraftAudioPanel(
    state: ZenvuUiState,
    onClose: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAudioPicker: () -> Unit,
    onUseBeatDemo: () -> Unit,
    onTrimChange: (Long, Long) -> Unit
) {
    val s = LocalStudioStrings.current
    Column(modifier = Modifier.fillMaxSize()) {
        SimplePanelHeader(s.dockTools[0], onOpenSettings, onClose)
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(PanelColors.Card)
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        state.trackTitle.ifBlank { s.noAudioLoaded },
                        style = MaterialTheme.typography.titleSmall,
                        color = PanelColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        if (state.isDemo) s.badgeDemo else if (state.hasAudio) s.badgeLocalAudio else s.badgeNoTrack,
                        style = MaterialTheme.typography.labelSmall,
                        color = PanelColors.Accent
                    )
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ActionCardButton(
                    icon = Icons.Rounded.MusicNote,
                    label = s.chooseAudio,
                    accent = true,
                    onClick = onOpenAudioPicker,
                    modifier = Modifier.weight(1f).testTag("inspector_pick_audio_button")
                )
                ActionCardButton(
                    icon = Icons.Rounded.AutoAwesome,
                    label = "Beat Demo",
                    accent = false,
                    onClick = onUseBeatDemo,
                    modifier = Modifier.weight(1f).testTag("inspector_beat_demo_button")
                )
            }
            if (state.durationMs > 1000L) {
                val endMs = if (state.trimEndMs > 0L) state.trimEndMs else state.durationMs
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ActionCardButton(null, s.startHere, false, { onTrimChange(state.positionMs, endMs) }, Modifier.weight(1f))
                    ActionCardButton(null, s.endHere, false, { onTrimChange(state.trimStartMs, state.positionMs) }, Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun CapCraftBgPanel(
    cfg: Config,
    onClose: () -> Unit,
    onOpenSettings: () -> Unit,
    onUpdateConfig: (Boolean, (Config) -> Unit) -> Unit,
    onImportBgImage: (Uri) -> Unit,
    onImportBgVideoOrGif: (Uri, Boolean) -> Unit,
    onClearBg: () -> Unit,
    onImportCenterCover: (Uri) -> Unit,
    onClearCenterCover: () -> Unit
) {
    val s = LocalStudioStrings.current
    val pickBgImage = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onImportBgImage(uri)
    }
    val pickBgVideo = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onImportBgVideoOrGif(uri, true)
    }
    val pickBgGif = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) onImportBgVideoOrGif(uri, false)
    }
    val pickCenter = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onImportCenterCover(uri)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        SimplePanelHeader(s.dockTools[4], onOpenSettings, onClose)
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ActionCardButton(Icons.Rounded.Image, s.photoLabel, false, {
                    pickBgImage.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                }, Modifier.weight(1f))
                ActionCardButton(Icons.Rounded.Videocam, s.videoLabel, false, {
                    pickBgVideo.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                }, Modifier.weight(1f))
                ActionCardButton(Icons.Rounded.GifBox, s.gifLabel, false, {
                    pickBgGif.launch(arrayOf("image/gif"))
                }, Modifier.weight(1f))
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                QuickToggleTile(s.animatedNebula, cfg.animatedBg, Modifier.weight(1f)) {
                    onUpdateConfig(true) { it.animatedBg = !cfg.animatedBg }
                }
                QuickToggleTile(s.showCenterCover, cfg.showCenterCover, Modifier.weight(1f)) {
                    onUpdateConfig(true) { it.showCenterCover = !cfg.showCenterCover }
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ActionCardButton(null, s.changeCenter, false, {
                    pickCenter.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                }, Modifier.weight(1f))
                if (cfg.bgMediaPath.isNotBlank()) {
                    ActionCardButton(Icons.Rounded.DeleteOutline, s.remove, false, onClearBg, Modifier.weight(1f))
                } else if (cfg.centerImagePath.isNotBlank()) {
                    ActionCardButton(null, s.useDefault, false, onClearCenterCover, Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun CapCraftBrandPanel(
    cfg: Config,
    onClose: () -> Unit,
    onOpenSettings: () -> Unit,
    onUpdateConfig: (Boolean, (Config) -> Unit) -> Unit,
    onImportLogo: (Uri) -> Unit,
    onClearLogo: () -> Unit
) {
    val s = LocalStudioStrings.current
    val pickLogo = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onImportLogo(uri)
    }
    Column(modifier = Modifier.fillMaxSize()) {
        SimplePanelHeader(s.dockTools[5], onOpenSettings, onClose)
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                QuickToggleTile(s.enableWatermark, cfg.logoEnabled, Modifier.weight(1f)) {
                    onUpdateConfig(true) { it.logoEnabled = !cfg.logoEnabled }
                }
                ActionCardButton(
                    icon = Icons.Rounded.Image,
                    label = if (cfg.logoPath.isBlank()) s.chooseLogo else s.changeLogo,
                    accent = true,
                    onClick = { pickLogo.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    modifier = Modifier.weight(1f)
                )
            }
            LogoCornerPicker(
                selectedPosition = cfg.logoPosition,
                onSelect = { pos -> onUpdateConfig(true) { it.logoPosition = pos } }
            )
            if (cfg.logoPath.isNotBlank()) {
                ActionCardButton(Icons.Rounded.DeleteOutline, s.remove, false, onClearLogo, Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
private fun CapCraftFormatPanel(
    cfg: Config,
    onClose: () -> Unit,
    onOpenSettings: () -> Unit,
    onUpdateConfig: (Boolean, (Config) -> Unit) -> Unit
) {
    val s = LocalStudioStrings.current
    Column(modifier = Modifier.fillMaxSize()) {
        SimplePanelHeader(s.dockTools[6], onOpenSettings, onClose)
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Config.RATIO_NAMES.forEachIndexed { idx, label ->
                    val selected = cfg.aspectRatio == idx
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(PanelColors.Card)
                            .border(if (selected) 1.8.dp else 0.7.dp, if (selected) PanelColors.SelectedStroke else PanelColors.Divider, RoundedCornerShape(10.dp))
                            .clickable { onUpdateConfig(true) { it.aspectRatio = idx } }
                            .padding(vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        RatioMiniIcon(idx, selected, Modifier.size(30.dp))
                        Text(label, fontSize = 11.sp, color = if (selected) PanelColors.TextPrimary else PanelColors.TextSecondary)
                    }
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                QuickToggleTile("720p HD", !cfg.export1080p, Modifier.weight(1f)) { onUpdateConfig(true) { it.export1080p = false } }
                QuickToggleTile("1080p FHD", cfg.export1080p, Modifier.weight(1f)) { onUpdateConfig(true) { it.export1080p = true } }
                QuickToggleTile("${if (cfg.exportFps == 60) 60 else 30} fps", cfg.exportFps == 60, Modifier.weight(1f)) {
                    onUpdateConfig(true) { it.exportFps = if (cfg.exportFps == 60) 30 else 60 }
                }
            }
        }
    }
}

@Composable
private fun SimplePanelHeader(
    title: String,
    onOpenSettings: () -> Unit,
    onClose: () -> Unit
) {
    val s = LocalStudioStrings.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 6.dp, top = 4.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = PanelColors.TextPrimary
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onOpenSettings, modifier = Modifier.testTag("panel_open_settings_modal")) {
                Icon(Icons.Rounded.Tune, s.panel.adjustSettingsCd, tint = PanelColors.Accent, modifier = Modifier.size(19.dp))
            }
            IconButton(onClick = onClose, modifier = Modifier.testTag("close_inspector_button")) {
                Icon(Icons.Rounded.Check, s.done, tint = PanelColors.TextPrimary, modifier = Modifier.size(21.dp))
            }
        }
    }
    Box(modifier = Modifier.fillMaxWidth().height(0.6.dp).background(PanelColors.Divider))
}

@Composable
private fun CapCraftSearchHeader(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    onSettingsClick: () -> Unit,
    onConfirmClick: () -> Unit
) {
    val s = LocalStudioStrings.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 12.dp, end = 6.dp, top = 8.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .height(38.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(PanelColors.SearchFill)
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = null,
                tint = PanelColors.TextSecondary,
                modifier = Modifier.size(18.dp)
            )
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                if (query.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.bodyMedium,
                        color = PanelColors.TextSecondary
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = PanelColors.TextPrimary),
                    cursorBrush = SolidColor(PanelColors.Accent),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
        IconButton(onClick = onSettingsClick, modifier = Modifier.testTag("panel_open_settings_modal")) {
            Icon(
                imageVector = Icons.Rounded.Tune,
                contentDescription = s.panel.adjustSettingsCd,
                tint = PanelColors.Accent,
                modifier = Modifier.size(19.dp)
            )
        }
        IconButton(onClick = onConfirmClick, modifier = Modifier.testTag("close_inspector_button")) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = s.done,
                tint = PanelColors.TextPrimary,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
private fun UnderlineCategoryBar(
    tabs: List<String>,
    selectedIndex: Int,
    leadingIcon: androidx.compose.ui.graphics.vector.ImageVector,
    onLeadingClick: () -> Unit,
    onSelect: (Int) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onLeadingClick) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = PanelColors.TextSecondary,
                modifier = Modifier.size(19.dp)
            )
        }
        Box(modifier = Modifier.width(1.dp).height(16.dp).background(PanelColors.Divider))
        Row(
            modifier = Modifier
                .weight(1f)
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            tabs.forEachIndexed { idx, label ->
                val selected = selectedIndex == idx
                Column(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clickable { onSelect(idx) }
                        .padding(horizontal = 9.dp, vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        color = if (selected) PanelColors.TextPrimary else PanelColors.TextSecondary,
                        maxLines = 1
                    )
                    Box(
                        modifier = Modifier
                            .width(20.dp)
                            .height(2.dp)
                            .clip(CircleShape)
                            .background(if (selected) PanelColors.Accent else Color.Transparent)
                    )
                }
            }
        }
    }
    Box(modifier = Modifier.fillMaxWidth().height(0.6.dp).background(PanelColors.Divider))
}

@Composable
private fun CapCraftSquareTile(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(12.dp))
                .border(
                    width = if (selected) 2.dp else 0.7.dp,
                    color = if (selected) PanelColors.SelectedStroke else PanelColors.Divider,
                    shape = RoundedCornerShape(12.dp)
                )
        ) {
            content()
        }
        Text(
            text = label,
            fontSize = 10.5.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = if (selected) PanelColors.TextPrimary else PanelColors.TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun EffectThumbArt(effectType: Int, snapshot: Bitmap?) {
    val accent = Color(EffectClip.COLORS[effectType])
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(PanelColors.Card)
    ) {
        if (snapshot != null && !snapshot.isRecycled) {
            Image(
                bitmap = snapshot.asImageBitmap(),
                contentDescription = EffectClip.NAMES[effectType],
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            drawRect(Brush.verticalGradient(listOf(Color.Transparent, accent.copy(alpha = 0.35f))))
            when (effectType) {
                EffectClip.FLASH -> drawRect(Color.White.copy(alpha = 0.25f))
                EffectClip.CHROMA -> {
                    drawCircle(Color.Cyan.copy(alpha = 0.5f), w * 0.22f, Offset(w * 0.44f, h * 0.5f))
                    drawCircle(Color.Magenta.copy(alpha = 0.5f), w * 0.22f, Offset(w * 0.56f, h * 0.5f))
                }
                EffectClip.BURST -> {
                    for (i in 0 until 8) {
                        val a = i * (Math.PI * 2.0 / 8.0).toFloat()
                        drawCircle(accent, 3f, Offset(w * 0.5f + cos(a) * w * 0.28f, h * 0.5f + sin(a) * h * 0.28f))
                    }
                }
                EffectClip.GLITCH -> {
                    drawRect(Color.Cyan.copy(alpha = 0.6f), Offset(0f, h * 0.38f), androidx.compose.ui.geometry.Size(w, 4f))
                    drawRect(Color.Magenta.copy(alpha = 0.6f), Offset(0f, h * 0.62f), androidx.compose.ui.geometry.Size(w, 4f))
                }
                EffectClip.WAVE -> {
                    drawCircle(accent.copy(alpha = 0.7f), w * 0.30f, Offset(w * 0.5f, h * 0.5f))
                }
                else -> {
                    drawCircle(accent.copy(alpha = 0.85f), w * 0.12f, Offset(w * 0.5f, h * 0.5f))
                }
            }
        }
    }
}

@Composable
private fun QuickToggleTile(
    label: String,
    active: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (active) PanelColors.Accent.copy(alpha = 0.16f) else PanelColors.Card)
            .border(if (active) 1.4.dp else 0.7.dp, if (active) PanelColors.Accent else PanelColors.Divider, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
            color = if (active) PanelColors.Accent else PanelColors.TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ActionCardButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector?,
    label: String,
    accent: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (accent) PanelColors.Accent else PanelColors.Card)
            .border(0.7.dp, if (accent) PanelColors.Accent else PanelColors.Divider, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        if (icon != null) {
            Icon(icon, null, tint = if (accent) PanelColors.OnAccent else PanelColors.TextPrimary, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(5.dp))
        }
        Text(
            text = label,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (accent) PanelColors.OnAccent else PanelColors.TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private data class FontPreviewSpec(
    val family: FontFamily,
    val weight: FontWeight,
    val style: FontStyle = FontStyle.Normal
)

private fun fontPreviewSpec(index: Int): FontPreviewSpec = when (index) {
    0 -> FontPreviewSpec(PlusJakartaSansFont, FontWeight.Normal)
    1 -> FontPreviewSpec(PlusJakartaSansFont, FontWeight.Light)
    2 -> FontPreviewSpec(SpaceGroteskFont, FontWeight.Medium)
    3 -> FontPreviewSpec(SpaceGroteskFont, FontWeight.Bold)
    4 -> FontPreviewSpec(InstrumentSerifFont, FontWeight.Normal)
    5 -> FontPreviewSpec(InstrumentSerifFont, FontWeight.Normal, FontStyle.Italic)
    6 -> FontPreviewSpec(JetBrainsMonoFont, FontWeight.Medium)
    7 -> FontPreviewSpec(FontFamily.Cursive, FontWeight.Normal)
    8 -> FontPreviewSpec(JetBrainsMonoFont, FontWeight.Normal)
    9 -> FontPreviewSpec(SpaceGroteskFont, FontWeight.SemiBold)
    10 -> FontPreviewSpec(FontFamily.Cursive, FontWeight.Bold)
    else -> FontPreviewSpec(PlusJakartaSansFont, FontWeight.Thin)
}
