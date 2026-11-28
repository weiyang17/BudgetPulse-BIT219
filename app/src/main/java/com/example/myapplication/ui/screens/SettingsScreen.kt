package com.example.myapplication.ui.screens

import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.myapplication.data.local.UserPreferences
import com.example.myapplication.ui.theme.BudgetPulseTheme
import com.example.myapplication.ui.util.formatCurrency
import com.example.myapplication.ui.viewmodel.BudgetViewModel
import com.example.myapplication.util.CsvExportHelper
import kotlinx.coroutines.launch

private val presetCurrencies = listOf("RM", "$", "€", "£", "¥", "SGD")

@Composable
fun SettingsScreen(
    viewModel: BudgetViewModel,
    windowWidthSizeClass: WindowWidthSizeClass,
    onOpenWelcome: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val userPreferences by viewModel.userPreferences.collectAsStateWithLifecycle()
    val transactions by viewModel.transactions.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val latestTransactions by rememberUpdatedState(transactions)

    val exportCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv"),
    ) { uri ->
        if (uri != null) {
            val transactionsToExport = latestTransactions
            coroutineScope.launch {
                val result = CsvExportHelper.writeCsvToUri(
                    context = context,
                    uri = uri,
                    transactions = transactionsToExport,
                )
                result.fold(
                    onSuccess = { count ->
                        snackbarHostState.showSnackbar(
                            message = "Saved $count ${if (count == 1) "transaction" else "transactions"} to CSV report",
                        )
                    },
                    onFailure = { error ->
                        snackbarHostState.showSnackbar(
                            message = "Export failed: ${error.localizedMessage ?: "Unable to write file"}",
                        )
                    },
                )
            }
        }
    }

    val onExportCsvClick: () -> Unit = {
        if (transactions.isEmpty()) {
            coroutineScope.launch {
                snackbarHostState.showSnackbar(
                    message = "No transactions available to export",
                )
            }
        } else {
            exportCsvLauncher.launch(CsvExportHelper.buildDefaultFileName())
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        SettingsContent(
            userPreferences = userPreferences,
            transactionCount = transactions.size,
            windowWidthSizeClass = windowWidthSizeClass,
            onUserNameChange = viewModel::updateUserName,
            onDarkThemeChange = viewModel::setDarkTheme,
            onDynamicColorChange = viewModel::setUseDynamicColor,
            onCurrencySymbolChange = viewModel::setCurrencySymbol,
            onMonthlyBudgetLimitChange = viewModel::setMonthlyBudgetLimit,
            onExportCsv = onExportCsvClick,
            onOpenWelcome = onOpenWelcome,
        )

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(16.dp),
        )
    }
}

@Composable
fun SettingsContent(
    userPreferences: UserPreferences,
    transactionCount: Int,
    windowWidthSizeClass: WindowWidthSizeClass,
    onUserNameChange: (String) -> Unit,
    onDarkThemeChange: (Boolean) -> Unit,
    onDynamicColorChange: (Boolean) -> Unit,
    onCurrencySymbolChange: (String) -> Unit,
    onMonthlyBudgetLimitChange: (Double) -> Unit,
    onExportCsv: () -> Unit,
    onOpenWelcome: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showAboutDetails by rememberSaveable { mutableStateOf(false) }
    var showBudgetLimitDialog by rememberSaveable { mutableStateOf(false) }
    var showEditNameDialog by rememberSaveable { mutableStateOf(false) }
    val isExpandedLayout = windowWidthSizeClass != WindowWidthSizeClass.Compact

    if (showEditNameDialog) {
        DisplayNameDialog(
            currentName = userPreferences.userName,
            onDismiss = { showEditNameDialog = false },
            onConfirm = { newName ->
                onUserNameChange(newName)
                showEditNameDialog = false
            },
        )
    }

    if (showBudgetLimitDialog) {
        MonthlyBudgetLimitDialog(
            currentLimit = userPreferences.monthlyBudgetLimit,
            currencySymbol = userPreferences.currencySymbol,
            onDismiss = { showBudgetLimitDialog = false },
            onConfirm = { newLimit ->
                onMonthlyBudgetLimitChange(newLimit)
                showBudgetLimitDialog = false
            },
        )
    }

    val openBudgetDialog = {
        showBudgetLimitDialog = true
    }

    val openNameDialog = {
        showEditNameDialog = true
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Column {
                Text(
                    text = "Settings",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = "Profile, appearance, budget preferences & reports",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        item {
            ProfileDisplayNameCard(
                userName = userPreferences.userName,
                onEditDisplayName = openNameDialog,
            )
        }

        if (isExpandedLayout) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        AppearanceSettingsCard(
                            userPreferences = userPreferences,
                            onDarkThemeChange = onDarkThemeChange,
                            onDynamicColorChange = onDynamicColorChange,
                        )
                        ExportReportCard(
                            transactionCount = transactionCount,
                            onExportCsv = onExportCsv,
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        BudgetPreferencesCard(
                            userPreferences = userPreferences,
                            onCurrencySymbolChange = onCurrencySymbolChange,
                            onEditBudgetLimit = openBudgetDialog,
                        )
                        AboutCard(
                            expanded = showAboutDetails,
                            onToggle = { showAboutDetails = !showAboutDetails },
                        )
                        OutlinedButton(
                            onClick = onOpenWelcome,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Replay,
                                contentDescription = "Revisit Welcome screen",
                            )
                            Text(
                                text = "View Welcome Screen",
                                modifier = Modifier.padding(start = 8.dp),
                            )
                        }
                    }
                }
            }
        } else {
            item {
                AppearanceSettingsCard(
                    userPreferences = userPreferences,
                    onDarkThemeChange = onDarkThemeChange,
                    onDynamicColorChange = onDynamicColorChange,
                )
            }

            item {
                BudgetPreferencesCard(
                    userPreferences = userPreferences,
                    onCurrencySymbolChange = onCurrencySymbolChange,
                    onEditBudgetLimit = openBudgetDialog,
                )
            }

            item {
                ExportReportCard(
                    transactionCount = transactionCount,
                    onExportCsv = onExportCsv,
                )
            }

            item {
                AboutCard(
                    expanded = showAboutDetails,
                    onToggle = { showAboutDetails = !showAboutDetails },
                )
            }

            item {
                OutlinedButton(
                    onClick = onOpenWelcome,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Replay,
                        contentDescription = "Revisit Welcome screen",
                    )
                    Text(
                        text = "View Welcome Screen",
                        modifier = Modifier.padding(start = 8.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun AppearanceSettingsCard(
    userPreferences: UserPreferences,
    onDarkThemeChange: (Boolean) -> Unit,
    onDynamicColorChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    ElevatedCard(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Filled.DarkMode,
                        contentDescription = "Dark theme toggle icon",
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Column {
                        Text(
                            text = "Dark Theme",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "Toggle between Light and Dark Material 3 palettes",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Switch(
                    checked = userPreferences.isDarkTheme,
                    onCheckedChange = onDarkThemeChange,
                    modifier = Modifier.semantics {
                        contentDescription = "Toggle Dark Theme"
                    },
                )
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ColorLens,
                            contentDescription = "Dynamic color icon",
                            tint = MaterialTheme.colorScheme.primary,
                        )
                        Column {
                            Text(
                                text = "Dynamic Wallpaper Color",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "Use Android 12+ Material You system colors",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Switch(
                        checked = userPreferences.useDynamicColor,
                        onCheckedChange = onDynamicColorChange,
                    )
                }
            }
        }
    }
}

@Composable
private fun BudgetPreferencesCard(
    userPreferences: UserPreferences,
    onCurrencySymbolChange: (String) -> Unit,
    onEditBudgetLimit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ElevatedCard(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.AttachMoney,
                    contentDescription = "Currency symbol icon",
                    tint = MaterialTheme.colorScheme.primary,
                )
                Column {
                    Text(
                        text = "Currency Symbol",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "Currently using ${userPreferences.currencySymbol}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                presetCurrencies.forEach { symbol ->
                    FilterChip(
                        selected = userPreferences.currencySymbol == symbol,
                        onClick = { onCurrencySymbolChange(symbol) },
                        label = { Text(symbol) },
                    )
                }
            }

            HorizontalDivider()

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onEditBudgetLimit),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Savings,
                        contentDescription = "Monthly budget limit icon",
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Column {
                        Text(
                            text = "Monthly Budget Limit",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = formatCurrency(
                                userPreferences.monthlyBudgetLimit,
                                userPreferences.currencySymbol,
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                IconButton(onClick = onEditBudgetLimit) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Edit monthly budget",
                    )
                }
            }
        }
    }
}

@Composable
private fun ExportReportCard(
    transactionCount: Int,
    onExportCsv: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ElevatedCard(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.TableChart,
                    contentDescription = "Export financial report icon",
                    tint = MaterialTheme.colorScheme.primary,
                )
                Column {
                    Text(
                        text = "Financial Report Export",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = if (transactionCount == 0) {
                            "Add transactions to export an Excel-compatible CSV file"
                        } else {
                            "Export all $transactionCount ${if (transactionCount == 1) "transaction" else "transactions"} as an Excel-compatible .csv spreadsheet"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            FilledTonalButton(
                onClick = onExportCsv,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(
                    imageVector = Icons.Filled.FileDownload,
                    contentDescription = "Export all transactions to Excel CSV",
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = "Export to Excel (.csv)")
            }
        }
    }
}

@Composable
private fun AboutCard(
    expanded: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize()
            .clickable(onClick = onToggle),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Info,
                        contentDescription = "About BudgetPulse icon",
                        tint = MaterialTheme.colorScheme.secondary,
                    )
                    Text(
                        text = "About BudgetPulse",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                Icon(
                    imageVector = if (expanded) {
                        Icons.Filled.ExpandLess
                    } else {
                        Icons.Filled.ExpandMore
                    },
                    contentDescription = if (expanded) {
                        "Collapse about details"
                    } else {
                        "Expand about details"
                    },
                )
            }

            AnimatedVisibility(visible = expanded) {
                Text(
                    text = "BudgetPulse BIT219 — Built with Jetpack Compose, Material 3, Type-Safe Navigation Compose, Adaptive WindowSizeClass layouts, Room Database, and Preferences DataStore.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 10.dp),
                )
            }
        }
    }
}

@Composable
private fun ProfileDisplayNameCard(
    userName: String,
    onEditDisplayName: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ElevatedCard(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onEditDisplayName),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f),
            ) {
                Icon(
                    imageVector = Icons.Default.Person,
                    contentDescription = "Profile display name icon",
                    tint = MaterialTheme.colorScheme.primary,
                )
                Column {
                    Text(
                        text = "Profile / Display Name",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = userName.ifBlank { "Not set — Tap to personalize" },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (userName.isNotBlank()) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                    )
                }
            }
            IconButton(onClick = onEditDisplayName) {
                Icon(
                    imageVector = Icons.Default.Edit,
                    contentDescription = "Edit display name",
                )
            }
        }
    }
}

@Composable
private fun DisplayNameDialog(
    currentName: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var nameDraft by rememberSaveable(currentName) { mutableStateOf(currentName) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Default.Person,
                contentDescription = "Edit display name dialog icon",
            )
        },
        title = {
            Text(text = "Edit Display Name")
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Personalize your Dashboard greeting. Leave blank to use the default BudgetPulse header.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = nameDraft,
                    onValueChange = { nameDraft = it },
                    label = { Text("Display Name") },
                    placeholder = { Text("e.g., Alex") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Done,
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = { onConfirm(nameDraft.trim()) },
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(nameDraft.trim()) }) {
                Text("Save")
            }
        },
        dismissButton = {
            Row {
                if (currentName.isNotBlank()) {
                    TextButton(onClick = { onConfirm("") }) {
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

@Preview(showBackground = true)
@Composable
private fun SettingsScreenPreview() {
    BudgetPulseTheme {
        SettingsContent(
            userPreferences = UserPreferences(),
            transactionCount = 12,
            windowWidthSizeClass = WindowWidthSizeClass.Compact,
            onUserNameChange = {},
            onDarkThemeChange = {},
            onDynamicColorChange = {},
            onCurrencySymbolChange = {},
            onMonthlyBudgetLimitChange = {},
            onExportCsv = {},
            onOpenWelcome = {},
        )
    }
}
