package com.zenvu.app.shindozk.ui.screens

import android.graphics.Bitmap
import android.text.format.DateUtils
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.MovieCreation
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DriveFileRenameOutline
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zenvu.app.shindozk.R
import com.zenvu.app.shindozk.data.Config
import com.zenvu.app.shindozk.data.ProjectStore
import com.zenvu.app.shindozk.ui.components.TemplateArtworkCanvas
import com.zenvu.app.shindozk.ui.components.formatMmSs
import com.zenvu.app.shindozk.ui.theme.LocalStudioPalette
import com.zenvu.app.shindozk.ui.viewmodel.ZenvuUiState
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private data class HomeTemplateItem(
    val title: String,
    val subtitle: String,
    val presetIndex: Int,
    val styleIndex: Int
)

@Composable
fun HomeScreen(
    state: ZenvuUiState,
    onCreateNew: (presetIndex: Int?, beatDemo: Boolean) -> Unit,
    onOpenProject: (ProjectStore.Project) -> Unit,
    onRenameProject: (ProjectStore.Project, String) -> Unit,
    onDuplicateProject: (ProjectStore.Project) -> Unit,
    onDeleteProject: (ProjectStore.Project) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenProfile: () -> Unit
) {
    val studio = LocalStudioPalette.current
    var search by remember { mutableStateOf("") }
    var searchExpanded by remember { mutableStateOf(false) }
    var selectedTab by remember { mutableIntStateOf(0) } // 0=Descobrir, 1=Projetos, 2=Templates, 3=Com áudio
    var activeNav by remember { mutableIntStateOf(0) } // 0=Início, 1=Templates, 3=Efeitos, 4=Perfil
    var renameTarget by remember { mutableStateOf<ProjectStore.Project?>(null) }
    var renameDraft by remember { mutableStateOf("") }

    val templates = remember {
        listOf(
            HomeTemplateItem("NCS Radial", "Energia neon", 0, Config.STYLE_NCS),
            HomeTemplateItem("TrapNation", "Graves fortes", 1, Config.STYLE_TRAP),
            HomeTemplateItem("ChillNation", "Suave lo-fi", 2, Config.STYLE_CHILL),
            HomeTemplateItem("Órbita", "Minimal clean", 3, Config.STYLE_ORBIT),
            HomeTemplateItem("Barras HD", "Espectro puro", 0, Config.STYLE_BARS),
            HomeTemplateItem("Espelho", "Simetria pop", 2, Config.STYLE_MIRROR),
            HomeTemplateItem("Anéis", "Pulso radial", 1, Config.STYLE_RINGS)
        )
    }

    val filteredProjects = remember(state.projects, search, selectedTab) {
        state.projects.filter { p ->
            val tabOk = when (selectedTab) {
                3 -> p.trackUri.isNotBlank()
                else -> true
            }
            val qOk = search.isBlank() ||
                p.name.contains(search, ignoreCase = true) ||
                p.title.contains(search, ignoreCase = true) ||
                p.artist.contains(search, ignoreCase = true)
            tabOk && qOk
        }
    }

    val initials = remember(state.settings.profileName) {
        state.settings.profileName.trim()
            .split(" ")
            .filter { it.isNotEmpty() }
            .take(2)
            .joinToString("") { it.first().uppercase() }
            .ifBlank { "ZV" }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.background)
                    .statusBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // Left circular profile avatar
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer)
                            .border(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f), CircleShape)
                            .clickable(onClick = onOpenProfile)
                            .testTag("home_profile_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = initials,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }

                    // Right circular search & settings buttons (Image 1 signature)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularHeaderButton(
                            icon = if (searchExpanded) Icons.Rounded.Close else Icons.Rounded.Search,
                            contentDescription = "Buscar",
                            onClick = {
                                searchExpanded = !searchExpanded
                                if (!searchExpanded) search = ""
                            },
                            testTag = "home_search_toggle"
                        )
                        CircularHeaderButton(
                            icon = Icons.Rounded.Settings,
                            contentDescription = stringResource(R.string.settings_title),
                            onClick = onOpenSettings,
                            testTag = "home_settings_button"
                        )
                    }
                }

                AnimatedVisibility(visible = searchExpanded) {
                    OutlinedTextField(
                        value = search,
                        onValueChange = { search = it },
                        singleLine = true,
                        placeholder = { Text("Buscar projeto ou template…") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp)
                            .testTag("home_search_field")
                    )
                }
            }
        },
        bottomBar = {
            HomeFloatingBottomBar(
                activeIndex = activeNav,
                onSelectHome = {
                    activeNav = 0
                    selectedTab = 0
                },
                onSelectTemplates = {
                    activeNav = 1
                    selectedTab = 2
                },
                onCreateClick = { onCreateNew(null, false) },
                onSelectEffects = {
                    activeNav = 3
                    onCreateNew(0, true)
                },
                onSelectProfile = onOpenProfile
            )
        }
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            val cols = if (maxWidth >= 680.dp) 3 else 2

            LazyVerticalGrid(
                columns = GridCells.Fixed(cols),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                // Big editorial title + underlined category tabs (Image 1)
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Text(
                            text = "Crie seu\nvisualizer",
                            style = MaterialTheme.typography.displayLarge.copy(
                                fontSize = 33.sp,
                                lineHeight = 36.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.onBackground
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(22.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            listOf("Descobrir", "Projetos", "Templates", "Com áudio").forEachIndexed { idx, label ->
                                val isActive = selectedTab == idx
                                Column(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clickable {
                                            selectedTab = idx
                                            activeNav = if (idx == 2) 1 else 0
                                        }
                                        .padding(vertical = 4.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isActive) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    Box(
                                        modifier = Modifier
                                            .width(if (isActive) 22.dp else 0.dp)
                                            .height(3.dp)
                                            .clip(RoundedCornerShape(2.dp))
                                            .background(MaterialTheme.colorScheme.primary)
                                    )
                                }
                            }
                        }
                    }
                }

                // Hero Card (Image 1 "More inspiration for your editing" + blue "Try now" pill)
                if (selectedTab == 0 || selectedTab == 2) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        InspirationHeroCard(
                            gpuBadge = state.gpuLabel,
                            onTryNow = { onCreateNew(0, true) }
                        )
                    }
                }

                // Quick actions strip (Image 2: Novo, Templates, Música, Efeitos)
                if (selectedTab == 0) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            QuickShortcutItem(
                                icon = Icons.Rounded.Add,
                                label = "Novo",
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                onClick = { onCreateNew(null, false) },
                                testTag = "new_project_button"
                            )
                            QuickShortcutItem(
                                icon = Icons.Outlined.GridView,
                                label = "Templates",
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                onClick = { selectedTab = 2 },
                                testTag = "shortcut_templates"
                            )
                            QuickShortcutItem(
                                icon = Icons.Outlined.LibraryMusic,
                                label = "Beat Demo",
                                containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                onClick = { onCreateNew(1, true) },
                                testTag = "beat_demo_button"
                            )
                            QuickShortcutItem(
                                icon = Icons.Outlined.AutoAwesome,
                                label = "Efeitos",
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                tint = MaterialTheme.colorScheme.primary,
                                onClick = { onCreateNew(2, true) },
                                testTag = "shortcut_effects"
                            )
                        }
                    }
                }

                // Trending Templates horizontal carousel (Image 1)
                if (selectedTab == 0 || selectedTab == 2) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Templates em alta",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                Text(
                                    text = "OpenGL ES 3.0",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }

                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                itemsIndexed(templates) { idx, tpl ->
                                    TrendingTemplateCard(
                                        item = tpl,
                                        onClick = { onCreateNew(tpl.presetIndex, true) },
                                        testTag = "home_preset_$idx"
                                    )
                                }
                            }
                        }
                    }
                }

                // Projects Section Header
                if (selectedTab != 2) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Seus projetos (${filteredProjects.size})",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                            }
                            if (state.projects.isNotEmpty()) {
                                Text(
                                    text = "Recentes",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    if (filteredProjects.isEmpty()) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            EmptyProjectsCard(
                                hasAnyProjects = state.projects.isNotEmpty(),
                                onCreateFirst = { onCreateNew(0, true) }
                            )
                        }
                    } else {
                        items(filteredProjects, key = { it.id }) { proj ->
                            ReferenceProjectCard(
                                project = proj,
                                thumb = state.projectThumbs[proj.id],
                                onOpen = { onOpenProject(proj) },
                                onRename = {
                                    renameTarget = proj
                                    renameDraft = proj.name
                                },
                                onDuplicate = { onDuplicateProject(proj) },
                                onDelete = { onDeleteProject(proj) }
                            )
                        }
                    }
                }
            }
        }
    }

    renameTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            title = { Text("Renomear projeto") },
            text = {
                OutlinedTextField(
                    value = renameDraft,
                    onValueChange = { renameDraft = it },
                    singleLine = true,
                    label = { Text("Nome") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("rename_project_input")
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onRenameProject(target, renameDraft)
                        renameTarget = null
                    },
                    modifier = Modifier.testTag("confirm_rename_button")
                ) {
                    Text("Salvar")
                }
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) {
                    Text("Cancelar")
                }
            }
        )
    }
}

@Composable
private fun CircularHeaderButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    testTag: String
) {
    val studio = LocalStudioPalette.current
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(44.dp)
            .clip(CircleShape)
            .background(studio.circleButton)
            .border(1.dp, studio.hairline, CircleShape)
            .clickable(onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun InspirationHeroCard(
    gpuBadge: String,
    onTryNow: () -> Unit
) {
    val inf = rememberInfiniteTransition(label = "hero_art")
    val phase by inf.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(4200, easing = LinearEasing), RepeatMode.Restart),
        label = "p"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(178.dp)
            .clip(RoundedCornerShape(24.dp))
            .clickable(onClick = onTryNow)
    ) {
        // Rich colorful abstract neon artwork reminiscent of Image 1's hero banner
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            drawRect(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color(0xFF1E3A8A),
                        Color(0xFF7C3AED),
                        Color(0xFFEC4899),
                        Color(0xFFFF7A3D)
                    ),
                    start = Offset(0f, 0f),
                    end = Offset(w, h)
                )
            )
            // Flowing luminous orbs
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Color(0xFF38BDF8).copy(alpha = 0.72f), Color.Transparent),
                    center = Offset(w * (0.28f + 0.08f * sin(phase)), h * 0.25f),
                    radius = w * 0.45f
                ),
                radius = w * 0.45f,
                center = Offset(w * (0.28f + 0.08f * sin(phase)), h * 0.25f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Color(0xFFFDE047).copy(alpha = 0.38f), Color.Transparent),
                    center = Offset(w * 0.85f, h * (0.28f + 0.1f * cos(phase))),
                    radius = w * 0.38f
                ),
                radius = w * 0.38f,
                center = Offset(w * 0.85f, h * (0.28f + 0.1f * cos(phase)))
            )
            // Stylized radial equalizer emblem on the right-center
            val cx = w * 0.72f
            val cy = h * 0.44f
            val rBase = h * 0.18f
            for (i in 0 until 26) {
                val a = i * (2f * PI / 26f).toFloat() + phase * 0.22f
                val amp = 0.25f + 0.75f * (0.5f + 0.5f * sin(phase * 2.5f + i * 0.65f))
                drawLine(
                    color = Color.White.copy(alpha = 0.82f),
                    start = Offset(cx + cos(a) * rBase, cy + sin(a) * rBase),
                    end = Offset(cx + cos(a) * (rBase + h * 0.21f * amp), cy + sin(a) * (rBase + h * 0.21f * amp)),
                    strokeWidth = 3.5f,
                    cap = StrokeCap.Round
                )
            }
            // Readability bottom scrim
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.78f)),
                    startY = h * 0.36f,
                    endY = h
                )
            )
        }

        // Top-left crisp pill tag
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = Color.Black.copy(alpha = 0.42f),
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(14.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    Icons.Rounded.GraphicEq,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = "Beat Demo · 124 BPM",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White
                )
            }
        }

        // Bottom caption + vibrant blue "Testar" pill button (matching Image 1)
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = gpuBadge.take(22),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.78f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Mais inspiração para seu som",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
            Spacer(Modifier.width(10.dp))
            Button(
                onClick = onTryNow,
                shape = RoundedCornerShape(20.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 0.dp),
                modifier = Modifier
                    .height(40.dp)
                    .minimumInteractiveComponentSize()
                    .testTag("hero_try_now_button")
            ) {
                Text("Testar", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun QuickShortcutItem(
    icon: ImageVector,
    label: String,
    containerColor: Color,
    tint: Color,
    onClick: () -> Unit,
    testTag: String
) {
    Column(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .width(74.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp)
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(containerColor),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(22.dp)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1
        )
    }
}

@Composable
private fun TrendingTemplateCard(
    item: HomeTemplateItem,
    onClick: () -> Unit,
    testTag: String
) {
    Box(
        modifier = Modifier
            .width(126.dp)
            .height(142.dp)
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        TemplateArtworkCanvas(
            styleIndex = item.styleIndex,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(8.dp)
                .size(26.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.45f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Rounded.PlayArrow,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(16.dp)
            )
        }
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(10.dp)
        ) {
            Text(
                text = item.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 1
            )
            Text(
                text = item.subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.80f),
                maxLines = 1
            )
        }
    }
}

@Composable
private fun ReferenceProjectCard(
    project: ProjectStore.Project,
    thumb: Bitmap?,
    onOpen: () -> Unit,
    onRename: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit
) {
    val studio = LocalStudioPalette.current
    var menuOpen by remember { mutableStateOf(false) }
    val relTime = remember(project.updatedAt) {
        if (project.updatedAt <= 0L) "Agora"
        else DateUtils.getRelativeTimeSpanString(
            project.updatedAt,
            System.currentTimeMillis(),
            DateUtils.MINUTE_IN_MILLIS
        ).toString()
    }
    val ratioName = Config.RATIO_NAMES[project.aspectRatio.coerceIn(0, Config.RATIO_NAMES.lastIndex)]

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen)
            .testTag("project_card_${project.id}"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1.08f)
                .clip(RoundedCornerShape(18.dp))
                .background(studio.panelElevated)
                .border(1.dp, studio.hairline, RoundedCornerShape(18.dp))
        ) {
            if (thumb != null && !thumb.isRecycled) {
                Image(
                    bitmap = thumb.asImageBitmap(),
                    contentDescription = project.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                TemplateArtworkCanvas(
                    styleIndex = project.style,
                    modifier = Modifier.fillMaxSize()
                )
            }

            // Overflow dots badge on top-right (exact match to Image 2)
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(2.dp)
            ) {
                IconButton(onClick = { menuOpen = true }) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.55f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Rounded.MoreHoriz,
                            contentDescription = "Opções do projeto",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                DropdownMenu(
                    expanded = menuOpen,
                    onDismissRequest = { menuOpen = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("Renomear") },
                        leadingIcon = { Icon(Icons.Rounded.DriveFileRenameOutline, contentDescription = null) },
                        onClick = {
                            menuOpen = false
                            onRename()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Duplicar") },
                        leadingIcon = { Icon(Icons.Rounded.ContentCopy, contentDescription = null) },
                        onClick = {
                            menuOpen = false
                            onDuplicate()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Excluir") },
                        leadingIcon = {
                            Icon(
                                Icons.Rounded.DeleteOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error
                            )
                        },
                        onClick = {
                            menuOpen = false
                            onDelete()
                        }
                    )
                }
            }

            // Duration & Ratio pill bottom-left
            Row(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(8.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color.Black.copy(alpha = 0.62f)
                ) {
                    Text(
                        text = ratioName,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
                if (project.durationMs > 0L) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color.Black.copy(alpha = 0.62f)
                    ) {
                        Text(
                            text = formatMmSs(project.durationMs),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = project.name,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    Icons.Outlined.AccessTime,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = relTime,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun EmptyProjectsCard(
    hasAnyProjects: Boolean,
    onCreateFirst: () -> Unit
) {
    val studio = LocalStudioPalette.current
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, studio.hairline, RoundedCornerShape(24.dp))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.MovieCreation,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(26.dp)
                )
            }
            Text(
                text = if (hasAnyProjects) "Nenhum resultado" else stringResource(R.string.empty_projects_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = if (hasAnyProjects) "Tente outro termo de busca." else stringResource(R.string.empty_projects_desc),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (!hasAnyProjects) {
                Button(
                    onClick = onCreateFirst,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.height(48.dp)
                ) {
                    Text(stringResource(R.string.empty_projects_cta))
                }
            }
        }
    }
}

@Composable
private fun HomeFloatingBottomBar(
    activeIndex: Int,
    onSelectHome: () -> Unit,
    onSelectTemplates: () -> Unit,
    onCreateClick: () -> Unit,
    onSelectEffects: () -> Unit,
    onSelectProfile: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        tonalElevation = 3.dp,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            BottomNavIcon(
                icon = if (activeIndex == 0) Icons.Rounded.Home else Icons.Outlined.Home,
                label = "Início",
                active = activeIndex == 0,
                onClick = onSelectHome
            )
            BottomNavIcon(
                icon = if (activeIndex == 1) Icons.Rounded.GridView else Icons.Outlined.GridView,
                label = "Templates",
                active = activeIndex == 1,
                onClick = onSelectTemplates
            )

            // Material You Floating Action Button in center slot
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .shadow(6.dp, RoundedCornerShape(18.dp))
                    .clip(RoundedCornerShape(18.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer)
                    .clickable(onClick = onCreateClick)
                    .testTag("bottom_nav_create_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = stringResource(R.string.action_create_project),
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(28.dp)
                )
            }

            BottomNavIcon(
                icon = if (activeIndex == 3) Icons.Rounded.AutoAwesome else Icons.Outlined.AutoAwesome,
                label = "Demo",
                active = activeIndex == 3,
                onClick = onSelectEffects
            )
            BottomNavIcon(
                icon = if (activeIndex == 4) Icons.Rounded.Person else Icons.Outlined.Person,
                label = "Perfil",
                active = activeIndex == 4,
                onClick = onSelectProfile
            )
        }
    }
}

@Composable
private fun BottomNavIcon(
    icon: ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit
) {
    val pillBg = if (active) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent
    val tint = if (active) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(16.dp))
            .background(pillBg)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(22.dp)
        )
    }
}
