package com.zenvu.app.shindozk.ui.sheets

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.zenvu.app.shindozk.R
import com.zenvu.app.shindozk.ai.AiAgentPreferences
import com.zenvu.app.shindozk.ai.AiChatMessage
import com.zenvu.app.shindozk.ai.AiModelInfo
import com.zenvu.app.shindozk.ai.AiProviderKind
import com.zenvu.app.shindozk.ai.AiRole
import com.zenvu.app.shindozk.ai.ProviderModelsUiState
import com.zenvu.app.shindozk.ai.ZenvuAiSkills
import com.zenvu.app.shindozk.ui.theme.LocalStudioPalette
import com.zenvu.app.shindozk.ui.theme.LocalStudioStrings
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiAssistantSheet(
    aiPrefs: AiAgentPreferences,
    providerModels: Map<AiProviderKind, ProviderModelsUiState> = emptyMap(),
    messages: List<AiChatMessage>,
    isThinking: Boolean,
    statusText: String,
    onSendMessage: (String) -> Unit,
    onCancelAi: () -> Unit,
    onClearChat: () -> Unit,
    onSaveProviderConfig: (AiProviderKind, String, String, String) -> Unit,
    onFetchProviderModels: (AiProviderKind, String, String, Boolean) -> Unit = { _, _, _, _ -> },
    onDismiss: () -> Unit
) {
    val s = LocalStudioStrings.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showProviders by remember { mutableStateOf(false) }
    var promptDraft by remember { mutableStateOf("") }
    val listState = rememberLazyListState()
    val skills = remember(s.code) { ZenvuAiSkills.skillsFor(s.code) }

    LaunchedEffect(messages.size, isThinking) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        BackHandler(enabled = showProviders) {
            showProviders = false
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.86f)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f),
                            MaterialTheme.colorScheme.surfaceContainerLow,
                            MaterialTheme.colorScheme.surfaceContainerLow
                        )
                    )
                )
                .navigationBarsPadding()
                .imePadding()
        ) {
            AiSheetHeader(
                aiPrefs = aiPrefs,
                showProviders = showProviders,
                hasMessages = messages.isNotEmpty(),
                onToggleProviders = { showProviders = !showProviders },
                onClearChat = onClearChat,
                onDismiss = onDismiss
            )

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
            } else {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(skills, key = { it.id }) { skill ->
                        SkillQuickChip(
                            title = skill.title,
                            subtitle = skill.subtitle,
                            enabled = !isThinking,
                            onClick = { onSendMessage(skill.prompt) }
                        )
                    }
                }

                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    if (messages.isEmpty()) {
                        item {
                            AiEmptyWelcomeCard(
                                onQuickPrompt = { p -> if (!isThinking) onSendMessage(p) }
                            )
                        }
                    } else {
                        items(messages, key = { it.id }) { msg ->
                            AiMessageBubble(msg = msg)
                        }
                    }

                    if (isThinking) {
                        item {
                            AiThinkingRow(
                                statusText = statusText.ifBlank { s.aiThinkingDefault },
                                onCancel = onCancelAi
                            )
                        }
                    }
                }

                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    tonalElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = promptDraft,
                            onValueChange = { promptDraft = it },
                            placeholder = {
                                Text(
                                    text = s.aiPromptPlaceholder,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            singleLine = false,
                            maxLines = 3,
                            shape = RoundedCornerShape(22.dp),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                            keyboardActions = KeyboardActions(
                                onSend = {
                                    if (promptDraft.isNotBlank() && !isThinking) {
                                        onSendMessage(promptDraft)
                                        promptDraft = ""
                                    }
                                }
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("ai_prompt_input")
                        )

                        FilledIconButton(
                            onClick = {
                                if (promptDraft.isNotBlank() && !isThinking) {
                                    onSendMessage(promptDraft)
                                    promptDraft = ""
                                }
                            },
                            enabled = promptDraft.isNotBlank() && !isThinking,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("ai_send_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Send,
                                contentDescription = s.aiCopilotTitle
                            )
                        }
                    }
                }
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
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.84f)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f),
                            MaterialTheme.colorScheme.surfaceContainerLow
                        )
                    )
                )
                .navigationBarsPadding()
                .imePadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.Hub, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text(
                        text = s.aiProvidersTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(
                        Icons.Rounded.Close,
                        contentDescription = s.close,
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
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
private fun AiSheetHeader(
    aiPrefs: AiAgentPreferences,
    showProviders: Boolean,
    hasMessages: Boolean,
    onToggleProviders: () -> Unit,
    onClearChat: () -> Unit,
    onDismiss: () -> Unit
) {
    val studio = LocalStudioPalette.current
    val s = LocalStudioStrings.current
    val active = aiPrefs.activeProvider
    val activeSettings = aiPrefs.settingsFor(active)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f)
        ) {
            if (showProviders) {
                IconButton(onClick = onToggleProviders) {
                    Icon(
                        Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = s.back,
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
                Column {
                    Text(
                        text = s.connectAiProviderTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = s.openCodeMultiProviderSub,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = s.aiCopilotTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            .border(1.dp, studio.hairline, RoundedCornerShape(10.dp))
                            .clickable(onClick = onToggleProviders)
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                            .testTag("ai_provider_chip"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "${active.displayName} · ${activeSettings.modelId}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.widthIn(max = 180.dp)
                        )
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = s.aiProvidersTitle,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            if (!showProviders) {
                IconButton(
                    onClick = onToggleProviders,
                    modifier = Modifier.testTag("ai_providers_settings_button")
                ) {
                    Icon(
                        Icons.Rounded.Tune,
                        contentDescription = s.configureAiProviders,
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
                if (hasMessages) {
                    IconButton(onClick = onClearChat) {
                        Icon(
                            Icons.Rounded.DeleteSweep,
                            contentDescription = s.delete,
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
            IconButton(onClick = onDismiss) {
                Icon(
                    Icons.Rounded.Close,
                    contentDescription = s.close,
                    tint = MaterialTheme.colorScheme.onSurface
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
    val studio = LocalStudioPalette.current
    val s = LocalStudioStrings.current
    var selectedKind by remember(aiPrefs.activeProvider) { mutableStateOf(aiPrefs.activeProvider) }
    val initialCfg = remember(selectedKind, aiPrefs) { aiPrefs.settingsFor(selectedKind) }
    var apiKeyDraft by remember(selectedKind, aiPrefs) { mutableStateOf(initialCfg.apiKey) }
    var baseUrlDraft by remember(selectedKind, aiPrefs) { mutableStateOf(initialCfg.baseUrl) }
    var modelDraft by remember(selectedKind, aiPrefs) { mutableStateOf(initialCfg.modelId) }
    var modelSearch by remember(selectedKind) { mutableStateOf("") }
    var showKey by remember { mutableStateOf(false) }

    // Switch Gemini placeholder model automatically when user provides an OpenAI-compatible Gemini API Key
    LaunchedEffect(selectedKind, apiKeyDraft) {
        if (selectedKind == AiProviderKind.GEMINI_CLOUD &&
            apiKeyDraft.isNotBlank() &&
            (modelDraft == "gemini-4-hydrogen" || modelDraft == "gemini-3.5-flash-lite")
        ) {
            modelDraft = "gemini-2.5-flash"
        }
    }

    // Automatically fetch live models from provider whenever provider, API key, or Base URL changes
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

    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = s.aiProviderIntro,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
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
                    shape = RoundedCornerShape(16.dp),
                    color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier
                        .border(
                            1.5.dp,
                            if (isSelected) MaterialTheme.colorScheme.primary else studio.hairline,
                            RoundedCornerShape(16.dp)
                        )
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { selectedKind = kind }
                        .testTag("provider_card_${kind.id}")
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = kind.displayName,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                            )
                            if (isActive) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = s.active,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                        Text(
                            text = kind.badge,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            contentColor = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, studio.hairline, RoundedCornerShape(18.dp))
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = s.providerConfigTitle(selectedKind.displayName),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                if (selectedKind == AiProviderKind.GEMINI_CLOUD) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Bolt,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Text(
                                text = s.geminiKeyHint,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                }

                // Unified OpenAI-compatible Base URL & API Key fields across all providers
                OutlinedTextField(
                    value = baseUrlDraft,
                    onValueChange = { baseUrlDraft = it },
                    singleLine = true,
                    label = { Text(s.apiBaseUrlLabel) },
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
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag(if (selectedKind == AiProviderKind.GEMINI_CLOUD) "gemini_api_key_input" else "provider_api_key_input")
                )

                // Active / Custom Model ID input
                OutlinedTextField(
                    value = modelDraft,
                    onValueChange = { modelDraft = it },
                    singleLine = true,
                    label = { Text(s.modelIdLabel) },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("provider_model_input")
                )

                // Auto-fetched Provider Models Section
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
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (modelState.isLoading) {
                            CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        IconButton(
                            onClick = {
                                onFetchProviderModels(selectedKind, apiKeyDraft, baseUrlDraft, true)
                            },
                            modifier = Modifier.testTag("refresh_models_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = s.refreshModelsCd,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                if (modelState.isLoading && liveModels.isEmpty()) {
                    Text(
                        text = s.fetchingModels,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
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
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (displayModels.size > 5) {
                    OutlinedTextField(
                        value = modelSearch,
                        onValueChange = { modelSearch = it },
                        singleLine = true,
                        placeholder = { Text(s.searchModelsPlaceholder) },
                        leadingIcon = {
                            Icon(
                                Icons.Rounded.Search,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        },
                        trailingIcon = {
                            if (modelSearch.isNotBlank()) {
                                IconButton(onClick = { modelSearch = "" }) {
                                    Icon(
                                        Icons.Rounded.Close,
                                        contentDescription = s.close,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("provider_model_search_input")
                    )
                }

                if (displayModels.size <= 5) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        filteredModels.forEach { m ->
                            FilterChip(
                                selected = modelDraft == m.id,
                                onClick = { modelDraft = m.id },
                                label = { Text(m.id, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 64.dp, max = 210.dp)
                            .border(1.dp, studio.hairline, RoundedCornerShape(14.dp))
                    ) {
                        LazyColumn(
                            contentPadding = PaddingValues(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(200.dp)
                        ) {
                            items(filteredModels, key = { it.id }) { m ->
                                val isChosen = modelDraft.equals(m.id, ignoreCase = true)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(
                                            if (isChosen) MaterialTheme.colorScheme.primaryContainer
                                            else Color.Transparent
                                        )
                                        .clickable { modelDraft = m.id }
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (m.displayName != m.id) m.displayName else m.id,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = if (isChosen) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isChosen) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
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
                                                color = if (isChosen) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f) else MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    if (isChosen) {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = s.active,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Button(
                    onClick = {
                        onSaveProviderConfig(
                            selectedKind,
                            apiKeyDraft,
                            baseUrlDraft,
                            modelDraft
                        )
                    },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("save_ai_provider_button")
                ) {
                    Text(s.saveAndActivate(selectedKind.displayName))
                }
            }
        }
    }
}

@Composable
private fun SkillQuickChip(
    title: String,
    subtitle: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val studio = LocalStudioPalette.current
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .border(1.dp, studio.hairline, RoundedCornerShape(16.dp))
            .clip(RoundedCornerShape(16.dp))
            .clickable(enabled = enabled, onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Bolt,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun AiEmptyWelcomeCard(
    onQuickPrompt: (String) -> Unit
) {
    val studio = LocalStudioPalette.current
    val s = LocalStudioStrings.current
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, studio.hairline, RoundedCornerShape(20.dp))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Image(
                    painter = painterResource(R.drawable.logo_zenvu),
                    contentDescription = "Zenvu Logo",
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                )
                Column {
                    Text(
                        text = s.aiWelcomeTitle,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = s.aiWelcomeDesc,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            s.aiExamples.forEach { example ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onQuickPrompt(example) }
                ) {
                    Text(
                        text = "“$example”",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AiMessageBubble(msg: AiChatMessage) {
    val isUser = msg.role == AiRole.USER
    val bgColor = when {
        isUser -> MaterialTheme.colorScheme.primaryContainer
        msg.isError -> MaterialTheme.colorScheme.errorContainer
        else -> MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val textColor = when {
        isUser -> MaterialTheme.colorScheme.onPrimaryContainer
        msg.isError -> MaterialTheme.colorScheme.onErrorContainer
        else -> MaterialTheme.colorScheme.onSurface
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = if (isUser) 18.dp else 4.dp,
                bottomEnd = if (isUser) 4.dp else 18.dp
            ),
            color = bgColor,
            modifier = Modifier.widthIn(max = 310.dp)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (!isUser && msg.providerLabel.isNotBlank()) {
                    Text(
                        text = msg.providerLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Text(
                    text = msg.text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = textColor
                )
                if (msg.toolCalls.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        msg.toolCalls.forEach { tool ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.72f),
                                contentColor = MaterialTheme.colorScheme.onSurface
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = if (tool.success) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = tool.summary,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AiThinkingRow(
    statusText: String,
    onCancel: () -> Unit
) {
    val s = LocalStudioStrings.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f)
        ) {
            CircularProgressIndicator(
                strokeWidth = 2.2.dp,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = statusText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        TextButton(onClick = onCancel) {
            Text(s.stopAi)
        }
    }
}
