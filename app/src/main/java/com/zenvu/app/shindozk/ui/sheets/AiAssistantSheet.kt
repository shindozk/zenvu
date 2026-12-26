package com.zenvu.app.shindozk.ui.sheets

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zenvu.app.shindozk.ai.AiAgentPreferences
import com.zenvu.app.shindozk.ai.AiChatMessage
import com.zenvu.app.shindozk.ai.AiChatSession
import com.zenvu.app.shindozk.ai.AiModelInfo
import com.zenvu.app.shindozk.ai.AiProviderKind
import com.zenvu.app.shindozk.ai.AiRole
import com.zenvu.app.shindozk.ai.ProviderModelsUiState
import com.zenvu.app.shindozk.ai.ZenvuAiSkills
import com.zenvu.app.shindozk.ui.theme.JetBrainsMonoFont
import com.zenvu.app.shindozk.ui.theme.LocalStudioStrings
import kotlinx.coroutines.delay

/** Minimalist obsidian surface tokens for the modern AI copilot sheet. */
private object AiSurface {
    val Base = Color(0xFF0D0E12)
    val Elevated = Color(0xFF15171E)
    val SubtlePill = Color(0xFF1C1F28)
    val Hairline = Color(0x18FFFFFF)
    val Accent = Color(0xFF22D3EE)
    val AccentSoft = Color(0x2222D3EE)
    val TextPrimary = Color(0xFFF4F5F7)
    val TextSecondary = Color(0xFF9EA3AE)
    val TextMuted = Color(0xFF6B717D)
    val UserBubble = Color(0xFF232734)
    val CodeBg = Color(0xFF1E2230)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiAssistantSheet(
    aiPrefs: AiAgentPreferences,
    providerModels: Map<AiProviderKind, ProviderModelsUiState> = emptyMap(),
    projectName: String = "",
    sessions: List<AiChatSession> = emptyList(),
    activeSessionId: String = "",
    messages: List<AiChatMessage>,
    draftText: String = "",
    isThinking: Boolean,
    statusText: String,
    onDraftChange: (String) -> Unit = {},
    onSendMessage: (String) -> Unit,
    onCancelAi: () -> Unit,
    onClearChat: () -> Unit,
    onNewSession: () -> Unit = {},
    onSelectSession: (String) -> Unit = {},
    onDeleteSession: (String) -> Unit = {},
    onSaveProviderConfig: (AiProviderKind, String, String, String) -> Unit,
    onFetchProviderModels: (AiProviderKind, String, String, Boolean) -> Unit = { _, _, _, _ -> },
    onDismiss: () -> Unit
) {
    val s = LocalStudioStrings.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showProviders by remember { mutableStateOf(false) }
    var showHistory by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val skills = remember(s.code) { ZenvuAiSkills.skillsFor(s.code) }

    LaunchedEffect(activeSessionId, messages.size, isThinking) {
        if (messages.isNotEmpty() && !showProviders && !showHistory) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = AiSurface.Base,
        contentColor = AiSurface.TextPrimary,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 10.dp, bottom = 6.dp)
                    .width(34.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.18f))
            )
        }
    ) {
        BackHandler(enabled = showProviders || showHistory) {
            showProviders = false
            showHistory = false
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.88f)
                .navigationBarsPadding()
                .imePadding()
        ) {
            MinimalAiHeader(
                aiPrefs = aiPrefs,
                showProviders = showProviders,
                showHistory = showHistory,
                projectName = projectName,
                sessionCount = sessions.size,
                hasMessages = messages.isNotEmpty(),
                onToggleProviders = {
                    showHistory = false
                    showProviders = !showProviders
                },
                onToggleHistory = {
                    showProviders = false
                    showHistory = !showHistory
                },
                onNewSession = {
                    showProviders = false
                    showHistory = false
                    onNewSession()
                },
                onClearChat = onClearChat,
                onDismiss = onDismiss
            )

            HorizontalDivider(color = AiSurface.Hairline, thickness = 0.5.dp)

            if (showProviders) {
                AiProviderConfigPanel(
                    aiPrefs = aiPrefs,
                    providerModels = providerModels,
                    onFetchProviderModels = onFetchProviderModels,
                    onSaveProviderConfig = { kind, key, url, model ->
                        onSaveProviderConfig(kind, key, url, model)
                        showProviders = false
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                )
            } else if (showHistory) {
                AiSessionHistoryPanel(
                    projectName = projectName,
                    sessions = sessions,
                    activeSessionId = activeSessionId,
                    onNewSession = {
                        onNewSession()
                        showHistory = false
                    },
                    onSelectSession = { sid ->
                        onSelectSession(sid)
                        showHistory = false
                    },
                    onDeleteSession = onDeleteSession,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                )
            } else {
                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    if (messages.isEmpty()) {
                        item {
                            MinimalAiWelcome(
                                skills = skills.map { Triple(it.id, it.title, it.prompt) },
                                examples = s.aiExamples,
                                isThinking = isThinking,
                                onSendPrompt = { p -> if (!isThinking) onSendMessage(p) }
                            )
                        }
                    } else {
                        items(messages, key = { it.id }) { msg ->
                            MinimalAiMessageItem(msg = msg)
                        }
                    }

                    if (isThinking) {
                        item {
                            MinimalAiThinkingRow(
                                statusText = statusText.ifBlank { s.aiThinkingDefault }
                            )
                        }
                    }
                }

                // Compact single-line suggestion chips while chatting
                if (messages.isNotEmpty()) {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(skills, key = { it.id }) { skill ->
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(CircleShape)
                                    .background(AiSurface.Elevated)
                                    .border(0.5.dp, AiSurface.Hairline, CircleShape)
                                    .clickable(enabled = !isThinking) { onSendMessage(skill.prompt) }
                                    .padding(horizontal = 12.dp, vertical = 7.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Bolt,
                                        contentDescription = null,
                                        tint = AiSurface.Accent,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = skill.title,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = AiSurface.TextPrimary,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }

                // Sleek floating pill composer
                MinimalAiComposer(
                    value = draftText,
                    onValueChange = onDraftChange,
                    placeholder = s.aiPromptPlaceholder,
                    isThinking = isThinking,
                    onSend = {
                        if (draftText.isNotBlank() && !isThinking) {
                            onSendMessage(draftText)
                        }
                    },
                    onStop = onCancelAi
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiProviderConfigSheet(
    aiPrefs: AiAgentPreferences,
    providerModels: Map<AiProviderKind, ProviderModelsUiState> = emptyMap(),
    onSaveProviderConfig: (AiProviderKind, String, String, String) -> Unit,
    onFetchProviderModels: (AiProviderKind, String, String, Boolean) -> Unit = { _, _, _, _ -> },
    onDismiss: () -> Unit
) {
    val s = LocalStudioStrings.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = AiSurface.Base,
        contentColor = AiSurface.TextPrimary,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 10.dp, bottom = 6.dp)
                    .width(34.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.18f))
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.86f)
                .navigationBarsPadding()
                .imePadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 18.dp, end = 8.dp, top = 2.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        Icons.Rounded.Hub,
                        contentDescription = null,
                        tint = AiSurface.Accent,
                        modifier = Modifier.size(19.dp)
                    )
                    Text(
                        text = s.aiProvidersTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = AiSurface.TextPrimary
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(
                        Icons.Rounded.Close,
                        contentDescription = s.close,
                        tint = AiSurface.TextSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            HorizontalDivider(color = AiSurface.Hairline, thickness = 0.5.dp)
            AiProviderConfigPanel(
                aiPrefs = aiPrefs,
                providerModels = providerModels,
                onFetchProviderModels = onFetchProviderModels,
                onSaveProviderConfig = { kind, key, url, model ->
                    onSaveProviderConfig(kind, key, url, model)
                    onDismiss()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            )
        }
    }
}

@Composable
private fun MinimalAiHeader(
    aiPrefs: AiAgentPreferences,
    showProviders: Boolean,
    showHistory: Boolean,
    projectName: String,
    sessionCount: Int,
    hasMessages: Boolean,
    onToggleProviders: () -> Unit,
    onToggleHistory: () -> Unit,
    onNewSession: () -> Unit,
    onClearChat: () -> Unit,
    onDismiss: () -> Unit
) {
    val s = LocalStudioStrings.current
    val active = aiPrefs.activeProvider
    val activeSettings = aiPrefs.settingsFor(active)
    val shortModel = remember(activeSettings.modelId) {
        activeSettings.modelId.substringAfterLast('/').take(16)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = if (showProviders || showHistory) 6.dp else 18.dp, end = 4.dp, top = 2.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        if (showProviders) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.weight(1f)
            ) {
                IconButton(onClick = onToggleProviders) {
                    Icon(
                        Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = s.back,
                        tint = AiSurface.TextPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column {
                    Text(
                        text = s.connectAiProviderTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = AiSurface.TextPrimary
                    )
                    Text(
                        text = s.openCodeMultiProviderSub,
                        style = MaterialTheme.typography.labelSmall,
                        color = AiSurface.TextMuted
                    )
                }
            }
        } else if (showHistory) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.weight(1f)
            ) {
                IconButton(onClick = onToggleHistory) {
                    Icon(
                        Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = s.back,
                        tint = AiSurface.TextPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column {
                    Text(
                        text = s.panel.chatHistoryTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = AiSurface.TextPrimary
                    )
                    Text(
                        text = projectName.ifBlank { s.panel.chatSavedLocally },
                        style = MaterialTheme.typography.labelSmall,
                        color = AiSurface.TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = AiSurface.Accent,
                    modifier = Modifier.size(19.dp)
                )
                Text(
                    text = s.aiFabIdle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = AiSurface.TextPrimary
                )
                Row(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .background(AiSurface.SubtlePill)
                        .border(0.5.dp, AiSurface.Hairline, CircleShape)
                        .clickable(onClick = onToggleProviders)
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                        .testTag("ai_provider_chip"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(AiSurface.Accent)
                    )
                    Text(
                        text = shortModel.ifBlank { active.displayName },
                        style = MaterialTheme.typography.labelSmall,
                        color = AiSurface.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.widthIn(max = 106.dp)
                    )
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = s.aiProvidersTitle,
                        tint = AiSurface.TextMuted,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            if (!showProviders && !showHistory) {
                IconButton(
                    onClick = onToggleHistory,
                    modifier = Modifier.testTag("ai_history_button")
                ) {
                    Box {
                        Icon(
                            Icons.Rounded.History,
                            contentDescription = s.panel.chatHistoryCd,
                            tint = AiSurface.TextSecondary,
                            modifier = Modifier.size(19.dp)
                        )
                        if (sessionCount > 1) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(AiSurface.Accent)
                            )
                        }
                    }
                }
                if (hasMessages) {
                    IconButton(
                        onClick = onNewSession,
                        modifier = Modifier.testTag("ai_new_chat_button")
                    ) {
                        Icon(
                            Icons.Rounded.Add,
                            contentDescription = s.panel.newChatLabel,
                            tint = AiSurface.TextSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                IconButton(
                    onClick = onToggleProviders,
                    modifier = Modifier.testTag("ai_providers_settings_button")
                ) {
                    Icon(
                        Icons.Rounded.Tune,
                        contentDescription = s.configureAiProviders,
                        tint = AiSurface.TextSecondary,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
            if (showHistory && hasMessages) {
                IconButton(onClick = onClearChat) {
                    Icon(
                        Icons.Rounded.DeleteOutline,
                        contentDescription = s.delete,
                        tint = AiSurface.TextSecondary,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
            IconButton(onClick = onDismiss) {
                Icon(
                    Icons.Rounded.Close,
                    contentDescription = s.close,
                    tint = AiSurface.TextSecondary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun AiSessionHistoryPanel(
    projectName: String,
    sessions: List<AiChatSession>,
    activeSessionId: String,
    onNewSession: () -> Unit,
    onSelectSession: (String) -> Unit,
    onDeleteSession: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val s = LocalStudioStrings.current
    Column(
        modifier = modifier
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(AiSurface.AccentSoft)
                .border(0.6.dp, AiSurface.Accent.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                .clickable(onClick = onNewSession)
                .padding(horizontal = 14.dp, vertical = 12.dp)
                .testTag("ai_history_new_chat_button"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(AiSurface.Accent),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    tint = Color(0xFF0A0D12),
                    modifier = Modifier.size(18.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = s.panel.newChatLabel,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = AiSurface.TextPrimary
                )
                Text(
                    text = s.panel.chatSavedLocally,
                    style = MaterialTheme.typography.labelSmall,
                    color = AiSurface.TextSecondary
                )
            }
        }

        if (sessions.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ChatBubbleOutline,
                        contentDescription = null,
                        tint = AiSurface.TextMuted,
                        modifier = Modifier.size(28.dp)
                    )
                    Text(
                        text = s.panel.noSavedChatsYet,
                        style = MaterialTheme.typography.bodyMedium,
                        color = AiSurface.TextSecondary
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(sessions, key = { it.id }) { session ->
                    val isActive = session.id == activeSessionId
                    val preview = session.messages.lastOrNull()?.text
                        ?.replace(Regex("\\s+"), " ")
                        ?.replace("*", "")
                        ?.replace("`", "")
                        ?.trim()
                        .orEmpty()
                    val relTime = remember(session.updatedAt, s.code) {
                        formatRelativeTime(session.updatedAt, s.now)
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (isActive) AiSurface.SubtlePill else AiSurface.Elevated)
                            .border(
                                width = if (isActive) 1.dp else 0.5.dp,
                                color = if (isActive) AiSurface.Accent.copy(alpha = 0.7f) else AiSurface.Hairline,
                                shape = RoundedCornerShape(14.dp)
                            )
                            .clickable { onSelectSession(session.id) }
                            .padding(start = 14.dp, end = 4.dp, top = 10.dp, bottom = 10.dp)
                            .testTag("ai_session_item_${session.id}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (isActive) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(AiSurface.Accent)
                                    )
                                }
                                Text(
                                    text = session.title.ifBlank { s.panel.defaultChatTitle },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Medium,
                                    color = AiSurface.TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                if (isActive) {
                                    Text(
                                        text = s.panel.chatActiveBadge,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = AiSurface.Accent
                                    )
                                }
                            }
                            if (preview.isNotBlank()) {
                                Text(
                                    text = preview,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = AiSurface.TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = "${s.panel.chatMsgCount(session.messages.size)} · $relTime",
                                style = MaterialTheme.typography.labelSmall,
                                color = AiSurface.TextMuted
                            )
                        }
                        IconButton(
                            onClick = { onDeleteSession(session.id) },
                            modifier = Modifier.testTag("ai_delete_session_${session.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = s.panel.deleteChatCd,
                                tint = AiSurface.TextMuted,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun formatRelativeTime(timestampMs: Long, nowLabel: String): String {
    if (timestampMs <= 0L) return nowLabel
    val diffSec = ((System.currentTimeMillis() - timestampMs) / 1000L).coerceAtLeast(0L)
    return when {
        diffSec < 60L -> nowLabel
        diffSec < 3600L -> "${diffSec / 60L}m"
        diffSec < 86400L -> "${diffSec / 3600L}h"
        diffSec < 604800L -> "${diffSec / 86400L}d"
        else -> {
            java.text.SimpleDateFormat("dd/MM", java.util.Locale.getDefault())
                .format(java.util.Date(timestampMs))
        }
    }
}

@Composable
private fun MinimalAiWelcome(
    skills: List<Triple<String, String, String>>,
    examples: List<String>,
    isThinking: Boolean,
    onSendPrompt: (String) -> Unit
) {
    val s = LocalStudioStrings.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 20.dp, bottom = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(22.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            listOf(Color(0xFF1F2B3E), Color(0xFF161822))
                        )
                    )
                    .border(0.8.dp, AiSurface.Accent.copy(alpha = 0.35f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = AiSurface.Accent,
                    modifier = Modifier.size(24.dp)
                )
            }
            Text(
                text = s.aiWelcomeTitle,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
                color = AiSurface.TextPrimary
            )
            Text(
                text = s.aiWelcomeDesc,
                style = MaterialTheme.typography.bodySmall,
                color = AiSurface.TextSecondary,
                modifier = Modifier.widthIn(max = 290.dp)
            )
        }

        // Clean single-line skill pills
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            skills.forEach { (_, title, prompt) ->
                Row(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .background(AiSurface.Elevated)
                        .border(0.5.dp, AiSurface.Hairline, CircleShape)
                        .clickable(enabled = !isThinking) { onSendPrompt(prompt) }
                        .padding(horizontal = 14.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Bolt,
                        contentDescription = null,
                        tint = AiSurface.Accent,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelLarge,
                        color = AiSurface.TextPrimary,
                        maxLines = 1
                    )
                }
            }
        }

        // Subtle prompt suggestion rows
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            examples.forEach { example ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(AiSurface.Elevated)
                        .border(0.5.dp, AiSurface.Hairline, RoundedCornerShape(14.dp))
                        .clickable(enabled = !isThinking) { onSendPrompt(example) }
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = example,
                        style = MaterialTheme.typography.bodySmall,
                        color = AiSurface.TextSecondary,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null,
                        tint = AiSurface.TextMuted,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MinimalAiMessageItem(msg: AiChatMessage) {
    val isUser = msg.role == AiRole.USER

    if (isUser) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            Box(
                modifier = Modifier
                    .widthIn(max = 285.dp)
                    .clip(RoundedCornerShape(20.dp, 20.dp, 6.dp, 20.dp))
                    .background(AiSurface.UserBubble)
                    .border(0.5.dp, AiSurface.Hairline, RoundedCornerShape(20.dp, 20.dp, 6.dp, 20.dp))
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Text(
                    text = msg.text,
                    style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 20.sp),
                    color = AiSurface.TextPrimary
                )
            }
        }
    } else {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = if (msg.isError) Icons.Rounded.ErrorOutline else Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = if (msg.isError) MaterialTheme.colorScheme.error else AiSurface.Accent,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = msg.providerLabel.ifBlank { "Zenvu AI" },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (msg.isError) MaterialTheme.colorScheme.error else AiSurface.TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (msg.isError) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.25f))
                        .border(0.5.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = msg.text,
                        style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
                        color = MaterialTheme.colorScheme.error
                    )
                }
            } else {
                RichMarkdownBlock(
                    markdown = msg.text,
                    textColor = AiSurface.TextPrimary,
                    mutedColor = AiSurface.TextSecondary,
                    accentColor = AiSurface.Accent
                )
            }

            if (msg.toolCalls.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(top = 2.dp)
                ) {
                    msg.toolCalls.forEach { tool ->
                        Row(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(
                                    if (tool.success) AiSurface.AccentSoft
                                    else MaterialTheme.colorScheme.error.copy(alpha = 0.14f)
                                )
                                .border(
                                    0.5.dp,
                                    if (tool.success) AiSurface.Accent.copy(alpha = 0.28f)
                                    else MaterialTheme.colorScheme.error.copy(alpha = 0.35f),
                                    CircleShape
                                )
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = if (tool.success) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                                contentDescription = null,
                                tint = if (tool.success) AiSurface.Accent else MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = tool.summary,
                                style = MaterialTheme.typography.labelSmall,
                                color = AiSurface.TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Lightweight Compose Markdown renderer eliminating raw `**`, backticks, and heading markers
 * from AI responses for clean editorial readability.
 */
@Composable
private fun RichMarkdownBlock(
    markdown: String,
    textColor: Color,
    mutedColor: Color,
    accentColor: Color
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        val blocks = remember(markdown) {
            val res = mutableListOf<Any>() // String for normal line, List<List<String>> for table
            val lines = markdown.trimEnd().lines()
            var currentTable = mutableListOf<List<String>>()

            fun flush() {
                if (currentTable.isNotEmpty()) {
                    res.add(currentTable.toList())
                    currentTable.clear()
                }
            }

            for (rawLine in lines) {
                val trimmed = rawLine.trim()
                if (trimmed.startsWith("|") && trimmed.endsWith("|")) {
                    if (!trimmed.contains("---")) {
                        val cols = trimmed.split("|").filter { it.isNotBlank() }
                        if (cols.isNotEmpty()) currentTable.add(cols)
                    }
                } else {
                    flush()
                    res.add(rawLine)
                }
            }
            flush()
            res
        }

        blocks.forEach { block ->
            when (block) {
                is List<*> -> {
                    @Suppress("UNCHECKED_CAST")
                    val table = block as List<List<String>>
                    if (table.isNotEmpty()) {
                        val header = table.first()
                        val data = if (table.size > 1) table.drop(1) else emptyList()
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(AiSurface.Elevated)
                                .border(0.5.dp, AiSurface.Hairline, RoundedCornerShape(12.dp))
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                header.forEach { col ->
                                    Text(
                                        text = parseInlineMarkdown(col.trim(), textColor, accentColor),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = accentColor,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                            HorizontalDivider(color = AiSurface.Hairline, thickness = 0.5.dp)
                            data.forEach { row ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    row.forEach { cell ->
                                        Text(
                                            text = parseInlineMarkdown(cell.trim(), mutedColor, accentColor),
                                            style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
                                            color = mutedColor,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                is String -> {
                    val trimmed = block.trim()
                    when {
                        trimmed.isEmpty() -> Spacer(Modifier.height(3.dp))
                        trimmed.startsWith("### ") || trimmed.startsWith("## ") || trimmed.startsWith("# ") -> {
                            val heading = trimmed.trimStart('#').trim()
                            Text(
                                text = parseInlineMarkdown(heading, textColor, accentColor),
                                style = MaterialTheme.typography.titleSmall.copy(lineHeight = 20.sp),
                                fontWeight = FontWeight.SemiBold,
                                color = textColor,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                        trimmed.startsWith("- ") || trimmed.startsWith("* ") || trimmed.startsWith("• ") -> {
                            val body = trimmed.drop(2).trim()
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.Top,
                                modifier = Modifier.padding(start = 2.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .padding(top = 8.dp)
                                        .size(4.5.dp)
                                        .clip(CircleShape)
                                        .background(accentColor.copy(alpha = 0.85f))
                                )
                                Text(
                                    text = parseInlineMarkdown(body, mutedColor, accentColor),
                                    style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 20.sp),
                                    color = mutedColor,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        else -> {
                            Text(
                                text = parseInlineMarkdown(trimmed, textColor, accentColor),
                                style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 21.sp),
                                color = textColor
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun parseInlineMarkdown(
    text: String,
    baseColor: Color,
    accentColor: Color
): AnnotatedString = buildAnnotatedString {
    var i = 0
    while (i < text.length) {
        when {
            text.startsWith("**", i) -> {
                val end = text.indexOf("**", i + 2)
                if (end > i + 2) {
                    val inner = text.substring(i + 2, end).replace("`", "")
                    val startIdx = length
                    append(inner)
                    addStyle(
                        SpanStyle(
                            fontWeight = FontWeight.SemiBold,
                            color = AiSurface.TextPrimary
                        ),
                        startIdx,
                        length
                    )
                    i = end + 2
                } else {
                    append('*')
                    i++
                }
            }
            text[i] == '`' -> {
                val end = text.indexOf('`', i + 1)
                if (end > i + 1) {
                    val code = text.substring(i + 1, end)
                    val startIdx = length
                    append(" $code ")
                    addStyle(
                        SpanStyle(
                            fontFamily = JetBrainsMonoFont,
                            fontSize = 11.5.sp,
                            color = accentColor,
                            background = AiSurface.CodeBg
                        ),
                        startIdx,
                        length
                    )
                    i = end + 1
                } else {
                    append('`')
                    i++
                }
            }
            text[i] == '*' && (i + 1 < text.length && text[i + 1] != ' ') -> {
                val end = text.indexOf('*', i + 1)
                if (end > i + 1) {
                    val inner = text.substring(i + 1, end)
                    val startIdx = length
                    append(inner)
                    addStyle(
                        SpanStyle(fontStyle = FontStyle.Italic, color = baseColor),
                        startIdx,
                        length
                    )
                    i = end + 1
                } else {
                    append('*')
                    i++
                }
            }
            else -> {
                append(text[i])
                i++
            }
        }
    }
}

@Composable
private fun MinimalAiThinkingRow(statusText: String) {
    val inf = rememberInfiniteTransition(label = "ai_dots")
    val d1 by inf.animateFloat(0.25f, 1f, infiniteRepeatable(tween(600), RepeatMode.Reverse), label = "d1")
    val d2 by inf.animateFloat(0.25f, 1f, infiniteRepeatable(tween(600, 180), RepeatMode.Reverse), label = "d2")
    val d3 by inf.animateFloat(0.25f, 1f, infiniteRepeatable(tween(600, 360), RepeatMode.Reverse), label = "d3")

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.padding(vertical = 4.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            listOf(d1, d2, d3).forEach { alpha ->
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .alpha(alpha)
                        .clip(CircleShape)
                        .background(AiSurface.Accent)
                )
            }
        }
        Text(
            text = statusText,
            style = MaterialTheme.typography.bodySmall,
            color = AiSurface.TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun MinimalAiComposer(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    isThinking: Boolean,
    onSend: () -> Unit,
    onStop: () -> Unit
) {
    val canSend = value.isNotBlank() && !isThinking
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(26.dp))
                .background(AiSurface.Elevated)
                .border(0.8.dp, AiSurface.Hairline, RoundedCornerShape(26.dp))
                .padding(start = 18.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                if (value.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.bodyMedium,
                        color = AiSurface.TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = AiSurface.TextPrimary),
                    cursorBrush = SolidColor(AiSurface.Accent),
                    maxLines = 4,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = { if (canSend) onSend() }),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ai_prompt_input")
                )
            }

            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(
                        when {
                            isThinking -> Color.White.copy(alpha = 0.14f)
                            canSend -> AiSurface.Accent
                            else -> AiSurface.SubtlePill
                        }
                    )
                    .clickable(enabled = isThinking || canSend) {
                        if (isThinking) onStop() else onSend()
                    }
                    .testTag("ai_send_button"),
                contentAlignment = Alignment.Center
            ) {
                val strings = LocalStudioStrings.current
                Icon(
                    imageVector = if (isThinking) Icons.Rounded.Stop else Icons.Rounded.ArrowUpward,
                    contentDescription = if (isThinking) strings.stopAi else strings.ai.sendCd,
                    tint = when {
                        isThinking -> AiSurface.TextPrimary
                        canSend -> Color(0xFF0A0D12)
                        else -> AiSurface.TextMuted
                    },
                    modifier = Modifier.size(19.dp)
                )
            }
        }
    }
}

@Composable
private fun AiProviderConfigPanel(
    aiPrefs: AiAgentPreferences,
    providerModels: Map<AiProviderKind, ProviderModelsUiState>,
    onFetchProviderModels: (AiProviderKind, String, String, Boolean) -> Unit,
    onSaveProviderConfig: (AiProviderKind, String, String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val s = LocalStudioStrings.current
    var selectedKind by remember(aiPrefs.activeProvider) { mutableStateOf(aiPrefs.activeProvider) }
    val initialCfg = remember(selectedKind, aiPrefs) { aiPrefs.settingsFor(selectedKind) }
    var apiKeyDraft by remember(selectedKind, aiPrefs) { mutableStateOf(initialCfg.apiKey) }
    var baseUrlDraft by remember(selectedKind, aiPrefs) { mutableStateOf(initialCfg.baseUrl) }
    var modelDraft by remember(selectedKind, aiPrefs) { mutableStateOf(initialCfg.modelId) }
    var modelSearch by remember(selectedKind) { mutableStateOf("") }
    var showKey by remember { mutableStateOf(false) }

    LaunchedEffect(selectedKind, apiKeyDraft) {
        if (selectedKind == AiProviderKind.GEMINI_CLOUD &&
            apiKeyDraft.isNotBlank() &&
            (modelDraft == "gemini-4-hydrogen" || modelDraft == "gemini-3.5-flash-lite")
        ) {
            modelDraft = "gemini-2.5-flash"
        }
    }

    LaunchedEffect(selectedKind, apiKeyDraft, baseUrlDraft) {
        val waitMs = if (apiKeyDraft.isBlank()) 120L else 550L
        delay(waitMs)
        onFetchProviderModels(selectedKind, apiKeyDraft, baseUrlDraft, false)
    }

    val modelState = providerModels[selectedKind] ?: ProviderModelsUiState()
    val liveModels = modelState.models
    val displayModels = remember(liveModels, selectedKind) {
        if (liveModels.isNotEmpty()) {
            liveModels
        } else {
            selectedKind.suggestedModels.map { AiModelInfo(id = it, displayName = it) }
        }
    }
    val filteredModels = remember(displayModels, modelSearch) {
        val q = modelSearch.trim()
        if (q.isBlank()) displayModels
        else displayModels.filter {
            it.id.contains(q, ignoreCase = true) ||
                it.displayName.contains(q, ignoreCase = true) ||
                it.ownedBy.contains(q, ignoreCase = true)
        }
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = AiSurface.Elevated,
        unfocusedContainerColor = AiSurface.Elevated,
        focusedBorderColor = AiSurface.Accent.copy(alpha = 0.7f),
        unfocusedBorderColor = AiSurface.Hairline,
        focusedTextColor = AiSurface.TextPrimary,
        unfocusedTextColor = AiSurface.TextPrimary,
        focusedLabelColor = AiSurface.Accent,
        unfocusedLabelColor = AiSurface.TextMuted,
        cursorColor = AiSurface.Accent
    )

    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = s.aiProviderIntro,
            style = MaterialTheme.typography.bodySmall,
            color = AiSurface.TextSecondary
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AiProviderKind.entries.forEach { kind ->
                val isSelected = selectedKind == kind
                val isActive = aiPrefs.activeProvider == kind
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (isSelected) AiSurface.AccentSoft else AiSurface.Elevated,
                    modifier = Modifier
                        .border(
                            1.dp,
                            if (isSelected) AiSurface.Accent.copy(alpha = 0.8f) else AiSurface.Hairline,
                            RoundedCornerShape(14.dp)
                        )
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { selectedKind = kind }
                        .testTag("provider_card_${kind.id}")
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(
                                text = kind.displayName,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isSelected) AiSurface.Accent else AiSurface.TextPrimary
                            )
                            if (isActive) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(AiSurface.Accent)
                                )
                            }
                        }
                        Text(
                            text = kind.badge,
                            style = MaterialTheme.typography.labelSmall,
                            color = AiSurface.TextMuted
                        )
                    }
                }
            }
        }

        if (selectedKind == AiProviderKind.GEMINI_CLOUD) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(AiSurface.AccentSoft)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Bolt,
                    contentDescription = null,
                    tint = AiSurface.Accent,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = s.geminiKeyHint,
                    style = MaterialTheme.typography.bodySmall,
                    color = AiSurface.TextSecondary
                )
            }
        }

        OutlinedTextField(
            value = baseUrlDraft,
            onValueChange = { baseUrlDraft = it },
            singleLine = true,
            label = { Text(s.apiBaseUrlLabel) },
            colors = fieldColors,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = apiKeyDraft,
            onValueChange = { apiKeyDraft = it },
            singleLine = true,
            label = {
                Text(
                    when {
                        selectedKind == AiProviderKind.GEMINI_CLOUD -> s.apiKeyOptionalGemini
                        selectedKind.requiresKey -> s.apiKeyRequired
                        else -> s.apiKeyOptional
                    }
                )
            },
            visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = {
                IconButton(onClick = { showKey = !showKey }) {
                    Icon(
                        imageVector = if (showKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                        contentDescription = if (selectedKind.requiresKey) s.apiKeyRequired else s.apiKeyOptional,
                        tint = AiSurface.TextMuted
                    )
                }
            },
            colors = fieldColors,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag(if (selectedKind == AiProviderKind.GEMINI_CLOUD) "gemini_api_key_input" else "provider_api_key_input")
        )

        OutlinedTextField(
            value = modelDraft,
            onValueChange = { modelDraft = it },
            singleLine = true,
            label = { Text(s.modelIdLabel) },
            colors = fieldColors,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("provider_model_input")
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = if (liveModels.isNotEmpty()) {
                    s.availableModelsCount(liveModels.size)
                } else {
                    s.suggestedModels
                },
                style = MaterialTheme.typography.labelMedium,
                color = AiSurface.TextSecondary
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (modelState.isLoading) {
                    CircularProgressIndicator(
                        strokeWidth = 2.dp,
                        color = AiSurface.Accent,
                        modifier = Modifier.size(16.dp)
                    )
                }
                IconButton(
                    onClick = { onFetchProviderModels(selectedKind, apiKeyDraft, baseUrlDraft, true) },
                    modifier = Modifier.testTag("refresh_models_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = s.refreshModelsCd,
                        tint = AiSurface.Accent,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        if (modelState.isLoading && liveModels.isEmpty()) {
            Text(s.fetchingModels, style = MaterialTheme.typography.bodySmall, color = AiSurface.Accent)
        } else if (!modelState.error.isNullOrBlank()) {
            Text(
                text = s.modelsFetchFailed(modelState.error),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.error
            )
        } else if (selectedKind.requiresKey && apiKeyDraft.isBlank() && liveModels.isEmpty()) {
            Text(
                text = s.enterKeyToFetchModels,
                style = MaterialTheme.typography.labelSmall,
                color = AiSurface.TextMuted
            )
        }

        if (displayModels.size > 5) {
            OutlinedTextField(
                value = modelSearch,
                onValueChange = { modelSearch = it },
                singleLine = true,
                placeholder = { Text(s.searchModelsPlaceholder, color = AiSurface.TextMuted) },
                leadingIcon = {
                    Icon(Icons.Rounded.Search, contentDescription = null, tint = AiSurface.TextMuted)
                },
                trailingIcon = {
                    if (modelSearch.isNotBlank()) {
                        IconButton(onClick = { modelSearch = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = s.close, tint = AiSurface.TextMuted)
                        }
                    }
                },
                colors = fieldColors,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("provider_model_search_input")
            )
        }

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = AiSurface.Elevated,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp, max = 210.dp)
                .border(0.5.dp, AiSurface.Hairline, RoundedCornerShape(14.dp))
        ) {
            LazyColumn(
                contentPadding = PaddingValues(6.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (filteredModels.size <= 4) (filteredModels.size * 46).coerceAtLeast(56).dp else 196.dp)
            ) {
                items(filteredModels, key = { it.id }) { m ->
                    val isChosen = modelDraft.equals(m.id, ignoreCase = true)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isChosen) AiSurface.AccentSoft else Color.Transparent)
                            .clickable { modelDraft = m.id }
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (m.displayName != m.id) m.displayName else m.id,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (isChosen) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (isChosen) AiSurface.Accent else AiSurface.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (m.displayName != m.id || m.ownedBy.isNotBlank()) {
                                val sub = buildString {
                                    if (m.displayName != m.id) append(m.id)
                                    if (m.ownedBy.isNotBlank()) {
                                        if (isNotEmpty()) append(" · ")
                                        append(m.ownedBy)
                                    }
                                }
                                Text(
                                    text = sub,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AiSurface.TextMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        if (isChosen) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = s.active,
                                tint = AiSurface.Accent,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }

        Button(
            onClick = {
                onSaveProviderConfig(selectedKind, apiKeyDraft, baseUrlDraft, modelDraft)
            },
            colors = ButtonDefaults.buttonColors(
                containerColor = AiSurface.Accent,
                contentColor = Color(0xFF0A0D12)
            ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("save_ai_provider_button")
        ) {
            Text(
                text = s.saveAndActivate(selectedKind.displayName),
                fontWeight = FontWeight.SemiBold
            )
        }
        Spacer(Modifier.height(6.dp))
    }
}
