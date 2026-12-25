package com.zenvu.app.shindozk.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.text.format.DateUtils
import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudQueue
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.zenvu.app.shindozk.R
import com.zenvu.app.shindozk.cloud.CloudProject
import com.zenvu.app.shindozk.data.Config
import com.zenvu.app.shindozk.ui.components.formatMmSs
import com.zenvu.app.shindozk.ui.theme.LocalStudioStrings
import com.zenvu.app.shindozk.ui.theme.ZenvuGradientBackdrop
import com.zenvu.app.shindozk.ui.viewmodel.ZenvuSettings
import com.zenvu.app.shindozk.ui.viewmodel.ZenvuUiState

@Composable
fun ProfileScreen(
    state: ZenvuUiState,
    aiChatSessionCount: Int = 0,
    aiChatStorageBytes: Long = 0L,
    onSignInGoogle: (Context) -> Unit,
    onSignOut: (Context) -> Unit,
    onSyncAllCloud: () -> Unit,
    onRestoreCloudProject: (CloudProject) -> Unit,
    onDeleteCloudProject: (String) -> Unit,
    onSaveProfile: (String, String) -> Unit,
    onUpdateSettings: ((ZenvuSettings) -> ZenvuSettings) -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onClearAuthMessages: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val s = LocalStudioStrings.current
    val ps = s.profile
    val cs = MaterialTheme.colorScheme
    val settings = state.settings

    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Account, 1 = Cloud, 2 = Privacy & Data
    var nameDraft by remember(settings.profileName) { mutableStateOf(settings.profileName) }
    var bioDraft by remember(settings.profileBio) { mutableStateOf(settings.profileBio) }

    val isLoggedIn = state.authUser != null
    val displayName = state.authUser?.displayName?.takeIf { it.isNotBlank() }
        ?: nameDraft.ifBlank { ps.defaultCreatorName }
    val initials = remember(displayName) {
        displayName.trim()
            .split(" ")
            .filter { it.isNotEmpty() }
            .take(2)
            .joinToString("") { it.first().uppercase() }
            .ifBlank { "ZV" }
    }

    val totalDurationMs = remember(state.projects) {
        state.projects.sumOf { it.durationMs.coerceAtLeast(0L) }
    }
    val topStyleName = remember(state.projects) {
        if (state.projects.isEmpty()) null
        else {
            val idx = state.projects.groupingBy { it.style }.eachCount().maxByOrNull { it.value }?.key ?: 0
            Config.STYLE_NAMES.getOrElse(idx) { "NCS Radial" }
        }
    }
    val topRatioName = remember(state.projects) {
        if (state.projects.isEmpty()) null
        else {
            val idx = state.projects.groupingBy { it.aspectRatio }.eachCount().maxByOrNull { it.value }?.key ?: 0
            Config.RATIO_NAMES.getOrElse(idx) { "9:16" }
        }
    }

    ZenvuGradientBackdrop(intense = true) {
        Scaffold(
            containerColor = Color.Transparent,
            contentColor = cs.onBackground,
            topBar = {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onBack, modifier = Modifier.testTag("profile_back_button")) {
                            Icon(
                                Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = s.back,
                                tint = cs.onBackground
                            )
                        }
                        Text(
                            text = ps.profileTitle,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = cs.onBackground
                        )
                    }
                    IconButton(onClick = onOpenSettings) {
                        Icon(
                            Icons.Rounded.Settings,
                            contentDescription = s.settings.settingsTitle,
                            tint = cs.onBackground
                        )
                    }
                }
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Hero Creator Card
                val heroGradient = if (isLoggedIn) {
                    Brush.linearGradient(
                        listOf(
                            cs.primaryContainer.copy(alpha = 0.94f),
                            cs.tertiaryContainer.copy(alpha = 0.84f),
                            cs.secondaryContainer.copy(alpha = 0.72f)
                        )
                    )
                } else {
                    Brush.linearGradient(
                        listOf(
                            cs.primaryContainer.copy(alpha = 0.78f),
                            cs.surfaceContainerHigh.copy(alpha = 0.88f)
                        )
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(28.dp))
                        .background(heroGradient)
                        .border(
                            width = if (isLoggedIn) 1.5.dp else 1.dp,
                            color = if (isLoggedIn) cs.primary.copy(alpha = 0.55f) else cs.outlineVariant,
                            shape = RoundedCornerShape(28.dp)
                        )
                        .padding(20.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Box(contentAlignment = Alignment.BottomEnd) {
                                val ringModifier = if (isLoggedIn) {
                                    Modifier
                                        .size(76.dp)
                                        .clip(CircleShape)
                                        .background(
                                            Brush.sweepGradient(
                                                listOf(cs.primary, cs.tertiary, cs.secondary, cs.primary)
                                            )
                                        )
                                        .padding(3.dp)
                                } else {
                                    Modifier
                                        .size(72.dp)
                                        .clip(CircleShape)
                                        .border(2.dp, cs.outlineVariant, CircleShape)
                                        .padding(2.dp)
                                }
                                Box(modifier = ringModifier, contentAlignment = Alignment.Center) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(CircleShape)
                                            .background(cs.primary),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        val avatarBmp = state.authAvatarBitmap
                                        if (isLoggedIn && avatarBmp != null && !avatarBmp.isRecycled) {
                                            Image(
                                                bitmap = avatarBmp.asImageBitmap(),
                                                contentDescription = displayName,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        } else {
                                            Text(
                                                text = initials,
                                                style = MaterialTheme.typography.headlineSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = cs.onPrimary
                                            )
                                        }
                                    }
                                }
                                Image(
                                    painter = painterResource(R.drawable.logo_zenvu),
                                    contentDescription = "Zenvu",
                                    modifier = Modifier
                                        .size(26.dp)
                                        .clip(CircleShape)
                                        .border(2.dp, cs.surfaceContainerLowest, CircleShape)
                                )
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = displayName,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = cs.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (isLoggedIn && !state.authUser?.email.isNullOrBlank()) {
                                    Text(
                                        text = state.authUser!!.email,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = cs.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Surface(
                                    shape = CircleShape,
                                    color = if (isLoggedIn) cs.primary.copy(alpha = 0.16f) else cs.surfaceContainerHighest.copy(alpha = 0.78f),
                                    modifier = Modifier.border(
                                        1.dp,
                                        if (isLoggedIn) cs.primary.copy(alpha = 0.42f) else cs.outlineVariant,
                                        CircleShape
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (isLoggedIn) Icons.Rounded.Verified else Icons.Rounded.Shield,
                                            contentDescription = null,
                                            tint = if (isLoggedIn) cs.primary else cs.onSurfaceVariant,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = if (isLoggedIn) ps.verifiedCloudSyncChip else ps.localOnlyModeChip,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (isLoggedIn) cs.primary else cs.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }

                        if (bioDraft.isNotBlank()) {
                            Text(
                                text = bioDraft.trim(),
                                style = MaterialTheme.typography.bodySmall,
                                fontStyle = FontStyle.Italic,
                                color = cs.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        // Compact 2x2 Studio Metrics
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ProfileStatTile(
                                    value = state.projects.size.toString(),
                                    label = ps.statLocalProjects,
                                    icon = Icons.Rounded.MovieCreation,
                                    accent = cs.primary,
                                    modifier = Modifier.weight(1f)
                                )
                                ProfileStatTile(
                                    value = state.cloudProjects.size.toString(),
                                    label = ps.statCloudBackups,
                                    icon = Icons.Rounded.CloudDone,
                                    accent = cs.tertiary,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ProfileStatTile(
                                    value = formatMmSs(totalDurationMs),
                                    label = ps.statTotalTime,
                                    icon = Icons.Rounded.Schedule,
                                    accent = cs.secondary,
                                    modifier = Modifier.weight(1f)
                                )
                                ProfileStatTile(
                                    value = aiChatSessionCount.toString(),
                                    label = ps.statAiChats,
                                    icon = Icons.Rounded.AutoAwesome,
                                    accent = cs.primary,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }

                // Segmented 3-Tab Switcher
                Surface(
                    shape = CircleShape,
                    color = cs.surfaceContainerHigh.copy(alpha = 0.85f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, cs.outlineVariant.copy(alpha = 0.6f), CircleShape)
                        .padding(4.dp)
                ) {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        val tabs = listOf(ps.tabAccount, ps.tabCloud, ps.tabData)
                        tabs.forEachIndexed { idx, label ->
                            val active = selectedTab == idx
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(42.dp)
                                    .clip(CircleShape)
                                    .background(if (active) cs.primary else Color.Transparent)
                                    .clickable { selectedTab = idx }
                                    .testTag("profile_tab_$idx"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    color = if (active) cs.onPrimary else cs.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 6.dp)
                                )
                            }
                        }
                    }
                }

                // Tab Content
                AnimatedContent(
                    targetState = selectedTab,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "profile_tab_swap"
                ) { tab ->
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        when (tab) {
                            0 -> {
                                // Account & Identity
                                SettingsSectionCard(
                                    title = ps.creatorIdentitySection,
                                    icon = Icons.Rounded.Person,
                                    iconTint = cs.primary
                                ) {
                                    OutlinedTextField(
                                        value = nameDraft,
                                        onValueChange = { nameDraft = it },
                                        singleLine = true,
                                        label = { Text(ps.displayNameLabel) },
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    OutlinedTextField(
                                        value = bioDraft,
                                        onValueChange = { bioDraft = it },
                                        singleLine = false,
                                        maxLines = 3,
                                        label = { Text(ps.bioLabel) },
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Button(
                                        onClick = {
                                            val safeName = nameDraft.trim().ifBlank { ps.defaultCreatorName }
                                            val safeBio = bioDraft.trim()
                                            onSaveProfile(safeName, safeBio)
                                            Toast.makeText(context, ps.profileUpdatedToast, Toast.LENGTH_SHORT).show()
                                        },
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("save_profile_button")
                                    ) {
                                        Text(ps.saveChanges)
                                    }
                                }

                                // Studio Insights computed from real projects
                                SettingsSectionCard(
                                    title = ps.insightsSection,
                                    icon = Icons.Rounded.GraphicEq,
                                    iconTint = cs.tertiary
                                ) {
                                    if (state.projects.isEmpty()) {
                                        Text(
                                            text = ps.noProjectsInsight,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = cs.onSurfaceVariant
                                        )
                                    } else {
                                        InsightRow(
                                            icon = Icons.Rounded.GraphicEq,
                                            label = ps.favoriteStyleLabel,
                                            value = topStyleName ?: "-"
                                        )
                                        SettingsDivider()
                                        InsightRow(
                                            icon = Icons.Rounded.AspectRatio,
                                            label = ps.favoriteRatioLabel,
                                            value = topRatioName ?: "-"
                                        )
                                    }
                                }
                            }

                            1 -> {
                                // Google Account & Cloud Sync
                                SettingsSectionCard(
                                    title = ps.googleCloudSection,
                                    icon = Icons.Rounded.CloudDone,
                                    iconTint = cs.primary
                                ) {
                                    if (!state.authError.isNullOrBlank()) {
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = cs.errorContainer,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(
                                                    text = state.authError,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = cs.onErrorContainer,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                TextButton(onClick = onClearAuthMessages) {
                                                    Text(s.ok)
                                                }
                                            }
                                        }
                                    }

                                    if (!state.cloudStatusMessage.isNullOrBlank()) {
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = cs.secondaryContainer,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Icon(
                                                    Icons.Rounded.CloudDone,
                                                    contentDescription = null,
                                                    tint = cs.onSecondaryContainer,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Text(
                                                    text = state.cloudStatusMessage,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = cs.onSecondaryContainer,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                TextButton(onClick = onClearAuthMessages) {
                                                    Text(s.ok)
                                                }
                                            }
                                        }
                                    }

                                    if (state.authUser == null) {
                                        Text(
                                            text = ps.googleSignInDesc,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = cs.onSurfaceVariant
                                        )
                                        Button(
                                            onClick = { onSignInGoogle(context) },
                                            enabled = !state.isAuthLoading,
                                            shape = RoundedCornerShape(16.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(48.dp)
                                                .testTag("google_sign_in_button")
                                        ) {
                                            if (state.isAuthLoading) {
                                                CircularProgressIndicator(
                                                    strokeWidth = 2.dp,
                                                    color = cs.onPrimary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Spacer(Modifier.size(8.dp))
                                                Text(ps.connecting)
                                            } else {
                                                Icon(Icons.AutoMirrored.Rounded.Login, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(Modifier.size(8.dp))
                                                Text(ps.signInWithGoogle)
                                            }
                                        }
                                    } else {
                                        Text(
                                            text = ps.connectedAs(state.authUser.displayName.ifBlank { state.authUser.email }),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = cs.onSurfaceVariant
                                        )
                                        SettingsDivider()
                                        SettingsSwitchRow(
                                            title = ps.autoSyncToggleTitle,
                                            subtitle = ps.autoSyncToggleSub,
                                            checked = settings.autoCloudSync,
                                            onCheckedChange = { v -> onUpdateSettings { it.copy(autoCloudSync = v) } }
                                        )
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Button(
                                                onClick = onSyncAllCloud,
                                                enabled = !state.isSyncingCloud,
                                                shape = RoundedCornerShape(16.dp),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(48.dp)
                                                    .testTag("sync_cloud_button")
                                            ) {
                                                if (state.isSyncingCloud) {
                                                    CircularProgressIndicator(
                                                        strokeWidth = 2.dp,
                                                        color = cs.onPrimary,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                } else {
                                                    Icon(Icons.Rounded.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                                                }
                                                Spacer(Modifier.size(6.dp))
                                                Text(if (state.isSyncingCloud) ps.syncing else ps.syncNow)
                                            }

                                            OutlinedButton(
                                                onClick = { onSignOut(context) },
                                                shape = RoundedCornerShape(16.dp),
                                                modifier = Modifier
                                                    .height(48.dp)
                                                    .testTag("sign_out_button")
                                            ) {
                                                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(Modifier.size(6.dp))
                                                Text(ps.signOut)
                                            }
                                        }
                                    }
                                }

                                if (state.authUser != null) {
                                    SettingsSectionCard(
                                        title = ps.cloudBackupsCount(state.cloudProjects.size),
                                        icon = Icons.Rounded.CloudQueue,
                                        iconTint = cs.tertiary
                                    ) {
                                        if (state.cloudProjects.isEmpty()) {
                                            Text(
                                                text = ps.noCloudBackupsYet,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = cs.onSurfaceVariant
                                            )
                                        } else {
                                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                                state.cloudProjects.forEach { cloud ->
                                                    CloudProjectRow(
                                                        project = cloud,
                                                        restoreLabel = ps.restore,
                                                        deleteCd = ps.removeCloudBackupCd,
                                                        onRestore = {
                                                            onRestoreCloudProject(cloud)
                                                            Toast.makeText(context, ps.restoredToast(cloud.name), Toast.LENGTH_SHORT).show()
                                                        },
                                                        onDelete = { onDeleteCloudProject(cloud.id) }
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            else -> {
                                // Privacy & Device Data
                                SettingsSectionCard(
                                    title = ps.devicePrivacySection,
                                    icon = Icons.Rounded.Badge,
                                    iconTint = cs.secondary
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(cs.surfaceContainerHigh.copy(alpha = 0.88f))
                                            .clickable {
                                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                                cm?.setPrimaryClip(ClipData.newPlainText("Zenvu ID", settings.profileId))
                                                Toast.makeText(context, ps.idCopiedToast, Toast.LENGTH_SHORT).show()
                                            }
                                            .padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column {
                                            Text(ps.localStudioIdLabel, style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
                                            Text(settings.profileId, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = cs.onSurface)
                                        }
                                        Icon(
                                            Icons.Rounded.ContentCopy,
                                            contentDescription = ps.localStudioIdLabel,
                                            tint = cs.onSurfaceVariant
                                        )
                                    }

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(Icons.Rounded.Storage, contentDescription = null, tint = cs.primary)
                                        Text(
                                            text = ps.localProcessingPrivacy,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = cs.onSurfaceVariant
                                        )
                                    }

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(Icons.Rounded.Shield, contentDescription = null, tint = cs.secondary)
                                        Text(
                                            text = ps.cloudPrivacyNote,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = cs.onSurfaceVariant
                                        )
                                    }

                                    SettingsDivider()

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = cs.tertiary)
                                        Text(
                                            text = ps.aiChatsStoredLine(aiChatSessionCount, formatStorageSize(aiChatStorageBytes)),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = cs.onSurfaceVariant
                                        )
                                    }

                                    OutlinedButton(
                                        onClick = onOpenSettings,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                    ) {
                                        Icon(Icons.Rounded.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text(ps.manageStorageInSettings)
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun InsightRow(
    icon: ImageVector,
    label: String,
    value: String
) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(icon, contentDescription = null, tint = cs.primary, modifier = Modifier.size(18.dp))
            Text(label, style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant)
        }
        Surface(
            shape = CircleShape,
            color = cs.primaryContainer
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = cs.onPrimaryContainer,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }
    }
}

@Composable
private fun ProfileStatTile(
    value: String,
    label: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = cs.surfaceContainerLowest.copy(alpha = 0.65f),
        contentColor = cs.onSurface,
        modifier = modifier.border(
            1.dp,
            cs.outlineVariant.copy(alpha = 0.55f),
            RoundedCornerShape(16.dp)
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(18.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = cs.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = cs.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun CloudProjectRow(
    project: CloudProject,
    restoreLabel: String,
    deleteCd: String,
    onRestore: () -> Unit,
    onDelete: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val styleName = Config.STYLE_NAMES.getOrElse(project.style) { "NCS Radial" }
    val ratioName = Config.RATIO_NAMES.getOrElse(project.aspectRatio) { "9:16" }
    val updatedMs = project.updatedAt?.toDate()?.time ?: 0L
    val rel = if (updatedMs > 0L) {
        DateUtils.getRelativeTimeSpanString(updatedMs, System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS).toString()
    } else "Cloud"

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = cs.surfaceContainerHigh.copy(alpha = 0.88f),
        contentColor = cs.onSurface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = project.name.ifBlank { "Cloud Project" },
                    style = MaterialTheme.typography.titleSmall,
                    color = cs.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "$styleName · $ratioName · ${formatMmSs(project.durationMs)} · $rel",
                    style = MaterialTheme.typography.labelSmall,
                    color = cs.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            OutlinedButton(
                onClick = onRestore,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.height(48.dp)
            ) {
                Icon(Icons.Rounded.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.size(4.dp))
                Text(restoreLabel, style = MaterialTheme.typography.labelMedium)
            }
            IconButton(onClick = onDelete) {
                Icon(
                    Icons.Rounded.DeleteOutline,
                    contentDescription = deleteCd,
                    tint = cs.error
                )
            }
        }
    }
}
