package com.example.myapplication.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.myapplication.ui.theme.BudgetPulseTheme
import com.example.myapplication.ui.viewmodel.AdvisorNetworkState
import com.example.myapplication.ui.viewmodel.BudgetViewModel
import com.example.myapplication.ui.viewmodel.ChatMessage
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val AI_ADVISOR_AVATAR_URL =
    "https://cdn-icons-png.flaticon.com/512/4712/4712035.png"

private data class AdvisorQuickAction(
    val label: String,
    val prompt: String,
    val forceIncludeFinancialData: Boolean = false,
)

private val DefaultQuickActions = listOf(
    AdvisorQuickAction(
        label = "Share My Budget Summary",
        prompt = "Please review my current budget summary and tell me how my finances are tracking.",
        forceIncludeFinancialData = true,
    ),
    AdvisorQuickAction(
        label = "How can I cut expenses?",
        prompt = "How can I cut expenses and reduce my monthly spending?",
        forceIncludeFinancialData = false,
    ),
    AdvisorQuickAction(
        label = "Savings plan tips",
        prompt = "Give me practical savings plan tips to grow my savings steadily.",
        forceIncludeFinancialData = false,
    ),
)

@Composable
fun AiAdvisorScreen(
    viewModel: BudgetViewModel,
    windowWidthSizeClass: WindowWidthSizeClass,
    modifier: Modifier = Modifier,
) {
    val chatMessages by viewModel.chatMessages.collectAsStateWithLifecycle()
    val advisorNetworkState by viewModel.advisorNetworkState.collectAsStateWithLifecycle()
    val userPreferences by viewModel.userPreferences.collectAsStateWithLifecycle()

    AiAdvisorContent(
        chatMessages = chatMessages,
        advisorNetworkState = advisorNetworkState,
        currentGeminiApiKey = userPreferences.geminiApiKey,
        windowWidthSizeClass = windowWidthSizeClass,
        onSendQuery = viewModel::sendFinancialQuery,
        onRetryLastQuery = viewModel::retryLastQuery,
        onSaveGeminiApiKey = viewModel::setGeminiApiKey,
        modifier = modifier,
    )
}

@Composable
fun AiAdvisorContent(
    chatMessages: List<ChatMessage>,
    advisorNetworkState: AdvisorNetworkState,
    currentGeminiApiKey: String,
    windowWidthSizeClass: WindowWidthSizeClass,
    onSendQuery: (prompt: String, includeUserFinancialData: Boolean) -> Unit,
    onRetryLastQuery: () -> Unit,
    onSaveGeminiApiKey: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var inputText by rememberSaveable { mutableStateOf("") }
    var includeFinancialSnapshot by rememberSaveable { mutableStateOf(true) }
    var showApiKeyDialog by rememberSaveable { mutableStateOf(false) }

    val listState = rememberLazyListState()
    val isLoading = advisorNetworkState is AdvisorNetworkState.Loading
    val isExpandedLayout = windowWidthSizeClass != WindowWidthSizeClass.Compact

    LaunchedEffect(chatMessages.size, advisorNetworkState) {
        val targetIndex = chatMessages.size + if (isLoading) 1 else 0
        if (targetIndex > 0) {
            listState.animateScrollToItem(targetIndex - 1)
        }
    }

    if (showApiKeyDialog) {
        GeminiApiKeyDialog(
            initialKey = currentGeminiApiKey,
            onDismiss = { showApiKeyDialog = false },
            onSave = { newKey ->
                onSaveGeminiApiKey(newKey)
                showApiKeyDialog = false
            },
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .imePadding(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (isExpandedLayout) {
                        Modifier.widthIn(max = 840.dp)
                    } else {
                        Modifier
                    },
                ),
        ) {
            AdvisorHeaderCard(
                hasApiKey = currentGeminiApiKey.isNotBlank(),
                onOpenApiKeyDialog = { showApiKeyDialog = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
            )

            QuickActionChipsRow(
                enabled = !isLoading,
                onSelectAction = { action ->
                    val shouldIncludeSnapshot = if (action.forceIncludeFinancialData) {
                        includeFinancialSnapshot = true
                        true
                    } else {
                        includeFinancialSnapshot
                    }
                    onSendQuery(action.prompt, shouldIncludeSnapshot)
                },
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(modifier = Modifier.height(6.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(
                    items = chatMessages,
                    key = { it.id },
                ) { message ->
                    if (message.isFromUser) {
                        UserChatBubble(message = message)
                    } else {
                        AdvisorResponseCard(message = message)
                    }
                }

                if (isLoading) {
                    item(key = "advisor_loading_indicator") {
                        AdvisorTypingIndicator()
                    }
                }
            }

            if (advisorNetworkState is AdvisorNetworkState.Error) {
                AdvisorErrorBanner(
                    errorMessage = advisorNetworkState.message,
                    onRetry = onRetryLastQuery,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                )
            }

            AdvisorInputBar(
                inputText = inputText,
                onInputTextChange = { inputText = it },
                includeFinancialSnapshot = includeFinancialSnapshot,
                onToggleAttachSnapshot = {
                    includeFinancialSnapshot = !includeFinancialSnapshot
                },
                isLoading = isLoading,
                onSend = {
                    val prompt = inputText.trim()
                    if (prompt.isNotEmpty()) {
                        onSendQuery(prompt, includeFinancialSnapshot)
                        inputText = ""
                    }
                },
            )
        }
    }
}

@Composable
private fun AdvisorHeaderCard(
    hasApiKey: Boolean,
    onOpenApiKeyDialog: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ElevatedCard(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            AdvisorAvatarImage(modifier = Modifier.size(48.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "AI Financial Advisor",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = if (hasApiKey) {
                        "Gemini 3.5 Flash connected"
                    } else {
                        "Live tips & smart budget analysis"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            IconButton(onClick = onOpenApiKeyDialog) {
                Icon(
                    imageVector = Icons.Filled.Key,
                    contentDescription = "Configure Gemini API key",
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
        }
    }
}

@Composable
private fun AdvisorAvatarImage(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val fallbackPainter = rememberVectorPainter(Icons.Filled.SmartToy)
    var imageFailed by remember { mutableStateOf(false) }

    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(6.dp),
            contentAlignment = Alignment.Center,
        ) {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(AI_ADVISOR_AVATAR_URL)
                    .crossfade(true)
                    .build(),
                contentDescription = "AI Financial Advisor Avatar",
                placeholder = fallbackPainter,
                error = fallbackPainter,
                fallback = fallbackPainter,
                onError = { imageFailed = true },
                onSuccess = { imageFailed = false },
                colorFilter = if (imageFailed) {
                    ColorFilter.tint(MaterialTheme.colorScheme.primary)
                } else {
                    null
                },
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape),
            )
        }
    }
}

@Composable
private fun QuickActionChipsRow(
    enabled: Boolean,
    onSelectAction: (AdvisorQuickAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyRow(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(
            items = DefaultQuickActions,
            key = { it.label },
        ) { action ->
            AssistChip(
                onClick = { onSelectAction(action) },
                enabled = enabled,
                label = {
                    Text(
                        text = action.label,
                        style = MaterialTheme.typography.labelMedium,
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = "Quick prompt icon for ${action.label}",
                        modifier = Modifier.size(16.dp),
                    )
                },
            )
        }
    }
}

@Composable
private fun UserChatBubble(
    message: ChatMessage,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End,
    ) {
        Surface(
            modifier = Modifier.widthIn(max = 320.dp),
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = 18.dp,
                bottomEnd = 4.dp,
            ),
            color = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            tonalElevation = 1.dp,
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (!message.attachedSummary.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.16f),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AccountBalanceWallet,
                                    contentDescription = "Financial Snapshot Shared icon",
                                    modifier = Modifier.size(14.dp),
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                )
                                Text(
                                    text = "Financial Snapshot Shared",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                )
                            }
                            Text(
                                text = message.attachedSummary,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f),
                            )
                        }
                    }
                }

                Text(
                    text = message.text,
                    style = MaterialTheme.typography.bodyMedium,
                )

                Text(
                    text = formatChatTimestamp(message.timestamp),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.75f),
                    modifier = Modifier.align(Alignment.End),
                )
            }
        }
    }
}

@Composable
private fun AdvisorResponseCard(
    message: ChatMessage,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Start,
    ) {
        ElevatedCard(
            modifier = Modifier.widthIn(max = 360.dp),
            shape = RoundedCornerShape(
                topStart = 4.dp,
                topEnd = 18.dp,
                bottomStart = 18.dp,
                bottomEnd = 18.dp,
            ),
            colors = CardDefaults.elevatedCardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            ),
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = "AI Advisor badge icon",
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = "BudgetPulse AI",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }

                Text(
                    text = message.text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )

                Text(
                    text = formatChatTimestamp(message.timestamp),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                    modifier = Modifier.align(Alignment.End),
                )
            }
        }
    }
}

@Composable
private fun AdvisorTypingIndicator(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Start,
    ) {
        Card(
            shape = RoundedCornerShape(
                topStart = 4.dp,
                topEnd = 18.dp,
                bottomStart = 18.dp,
                bottomEnd = 18.dp,
            ),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            ),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                )
                Text(
                    text = "AI Advisor is thinking...",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                )
            }
        }
    }
}

@Composable
private fun AdvisorErrorBanner(
    errorMessage: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.errorContainer,
        contentColor = MaterialTheme.colorScheme.onErrorContainer,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = Icons.Filled.ErrorOutline,
                contentDescription = "Network error icon",
                tint = MaterialTheme.colorScheme.error,
            )
            Text(
                text = errorMessage,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.weight(1f),
            )
            FilledTonalButton(
                onClick = onRetry,
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError,
                ),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.Refresh,
                    contentDescription = "Retry sending query",
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "Retry",
                    style = MaterialTheme.typography.labelMedium,
                )
            }
        }
    }
}

@Composable
private fun AdvisorInputBar(
    inputText: String,
    onInputTextChange: (String) -> Unit,
    includeFinancialSnapshot: Boolean,
    onToggleAttachSnapshot: () -> Unit,
    isLoading: Boolean,
    onSend: () -> Unit,
) {
    Surface(
        tonalElevation = 3.dp,
        color = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(
                    selected = includeFinancialSnapshot,
                    onClick = onToggleAttachSnapshot,
                    enabled = !isLoading,
                    shape = RoundedCornerShape(20.dp),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        selectedLeadingIconColor = MaterialTheme.colorScheme.primary,
                        containerColor = MaterialTheme.colorScheme.surface,
                        labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        iconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = !isLoading,
                        selected = includeFinancialSnapshot,
                        borderColor = MaterialTheme.colorScheme.outline,
                        selectedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
                    ),
                    label = {
                        Text(
                            text = if (includeFinancialSnapshot) {
                                "Attach Financial Snapshot: ON"
                            } else {
                                "Attach Financial Snapshot: OFF"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (includeFinancialSnapshot) {
                                FontWeight.SemiBold
                            } else {
                                FontWeight.Normal
                            },
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = if (includeFinancialSnapshot) {
                                Icons.Filled.CheckCircle
                            } else {
                                Icons.Filled.AccountBalanceWallet
                            },
                            contentDescription = if (includeFinancialSnapshot) {
                                "Financial snapshot attached, tap to turn off"
                            } else {
                                "Financial snapshot detached, tap to turn on"
                            },
                            modifier = Modifier.size(18.dp),
                        )
                    },
                    trailingIcon = {
                        Switch(
                            checked = includeFinancialSnapshot,
                            onCheckedChange = null,
                            enabled = !isLoading,
                            modifier = Modifier.scale(0.7f),
                        )
                    },
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = inputText,
                    onValueChange = onInputTextChange,
                    modifier = Modifier.weight(1f),
                    placeholder = {
                        Text("Ask about your budget or type financial details...")
                    },
                    maxLines = 4,
                    enabled = !isLoading,
                    shape = RoundedCornerShape(16.dp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(
                        onSend = {
                            if (inputText.isNotBlank() && !isLoading) {
                                onSend()
                            }
                        },
                    ),
                )

                FilledIconButton(
                    onClick = onSend,
                    enabled = inputText.isNotBlank() && !isLoading,
                    modifier = Modifier.size(48.dp),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Send financial query",
                    )
                }
            }
        }
    }
}

@Composable
private fun GeminiApiKeyDialog(
    initialKey: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    var keyDraft by rememberSaveable(initialKey) { mutableStateOf(initialKey) }
    var showKeyText by rememberSaveable { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Filled.Key,
                contentDescription = "Gemini API Key dialog icon",
            )
        },
        title = {
            Text(text = "Gemini API Key (Optional)")
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Add your Google AI Studio Gemini API key to chat with Gemini 3.5 Flash. Leave blank to use the free public financial tips advisor with structured budget analysis.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = keyDraft,
                    onValueChange = { keyDraft = it },
                    label = { Text("Gemini API Key") },
                    placeholder = { Text("AIza...") },
                    singleLine = true,
                    visualTransformation = if (showKeyText) {
                        VisualTransformation.None
                    } else {
                        PasswordVisualTransformation()
                    },
                    trailingIcon = {
                        IconButton(onClick = { showKeyText = !showKeyText }) {
                            Icon(
                                imageVector = if (showKeyText) {
                                    Icons.Filled.VisibilityOff
                                } else {
                                    Icons.Filled.Visibility
                                },
                                contentDescription = if (showKeyText) {
                                    "Hide API key"
                                } else {
                                    "Show API key"
                                },
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(keyDraft.trim()) }) {
                Text("Save")
            }
        },
        dismissButton = {
            Row {
                if (initialKey.isNotBlank()) {
                    TextButton(onClick = { onSave("") }) {
                        Text("Clear")
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text("Cancel")
                }
            }
        },
    )
}

private fun formatChatTimestamp(timestamp: Long): String {
    val formatter = SimpleDateFormat("HH:mm", Locale.getDefault())
    return formatter.format(Date(timestamp))
}

@Preview(showBackground = true)
@Composable
private fun AiAdvisorScreenPreview() {
    BudgetPulseTheme {
        Box(modifier = Modifier.background(MaterialTheme.colorScheme.background)) {
            AiAdvisorContent(
                chatMessages = listOf(
                    ChatMessage(
                        id = "1",
                        text = "Hi! I'm your BudgetPulse AI Financial Advisor. Share your budget summary or ask a question below.",
                        isFromUser = false,
                    ),
                    ChatMessage(
                        id = "2",
                        text = "How can I cut expenses based on my current spending categories?",
                        isFromUser = true,
                        attachedSummary = "Income: RM 3,500.00 • Expenses: RM 1,420.00 • Balance: RM 2,080.00",
                    ),
                ),
                advisorNetworkState = AdvisorNetworkState.Error(
                    "No internet connection. Please check your network and tap Retry.",
                ),
                currentGeminiApiKey = "",
                windowWidthSizeClass = WindowWidthSizeClass.Compact,
                onSendQuery = { _, _ -> },
                onRetryLastQuery = {},
                onSaveGeminiApiKey = {},
            )
        }
    }
}
