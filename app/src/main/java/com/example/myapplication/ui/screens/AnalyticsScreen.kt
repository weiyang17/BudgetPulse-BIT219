package com.example.myapplication.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EventBusy
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.myapplication.data.local.TransactionEntity
import com.example.myapplication.ui.theme.BudgetPulseTheme
import com.example.myapplication.ui.theme.LocalBudgetPulseColors
import com.example.myapplication.ui.util.categoryIconAndDescription
import com.example.myapplication.ui.util.formatAnalyticsPeriodLabel
import com.example.myapplication.ui.util.isCurrentAnalyticsPeriod
import com.example.myapplication.ui.viewmodel.AnalyticsPeriod
import com.example.myapplication.ui.viewmodel.BudgetViewModel
import com.example.myapplication.ui.viewmodel.CategoryBreakdown
import com.example.myapplication.util.CsvExportHelper
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.abs

@Composable
fun AnalyticsScreen(
    viewModel: BudgetViewModel,
    windowWidthSizeClass: WindowWidthSizeClass,
    modifier: Modifier = Modifier,
) {
    val selectedPeriod by viewModel.selectedPeriod.collectAsStateWithLifecycle()
    val selectedDateMillis by viewModel.selectedDateMillis.collectAsStateWithLifecycle()
    val filteredTransactions by viewModel.filteredTransactions.collectAsStateWithLifecycle()
    val periodIncome by viewModel.periodIncome.collectAsStateWithLifecycle()
    val periodExpense by viewModel.periodExpense.collectAsStateWithLifecycle()
    val periodNetBalance by viewModel.periodNetBalance.collectAsStateWithLifecycle()
    val expenseByCategory by viewModel.expenseByCategory.collectAsStateWithLifecycle()
    val incomeByCategory by viewModel.incomeByCategory.collectAsStateWithLifecycle()
    val categoryBudgets by viewModel.categoryBudgets.collectAsStateWithLifecycle()
    val totalCategoryBudget by viewModel.totalCategoryBudget.collectAsStateWithLifecycle()
    val userPreferences by viewModel.userPreferences.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val latestTransactions by rememberUpdatedState(filteredTransactions)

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
        if (filteredTransactions.isEmpty()) {
            coroutineScope.launch {
                snackbarHostState.showSnackbar(
                    message = "No transactions in this period to export",
                )
            }
        } else {
            val defaultFileName = CsvExportHelper.buildDefaultFileName(
                period = selectedPeriod,
                dateMillis = selectedDateMillis,
            )
            exportCsvLauncher.launch(defaultFileName)
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        AnalyticsContent(
            selectedPeriod = selectedPeriod,
            selectedDateMillis = selectedDateMillis,
            transactionCount = filteredTransactions.size,
            periodIncome = periodIncome,
            periodExpense = periodExpense,
            periodNetBalance = periodNetBalance,
            expenseByCategory = expenseByCategory,
            incomeByCategory = incomeByCategory,
            categoryBudgets = categoryBudgets,
            totalCategoryBudget = totalCategoryBudget,
            currencySymbol = userPreferences.currencySymbol,
            windowWidthSizeClass = windowWidthSizeClass,
            onSelectPeriod = viewModel::selectAnalyticsPeriod,
            onPreviousPeriod = viewModel::previousAnalyticsPeriod,
            onNextPeriod = viewModel::nextAnalyticsPeriod,
            onResetToToday = viewModel::resetAnalyticsDateToToday,
            onSetCategoryBudget = viewModel::setCategoryBudget,
            onRemoveCategoryBudget = viewModel::removeCategoryBudget,
            onExportCsv = onExportCsvClick,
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
fun AnalyticsContent(
    selectedPeriod: AnalyticsPeriod,
    selectedDateMillis: Long,
    transactionCount: Int,
    periodIncome: Double,
    periodExpense: Double,
    periodNetBalance: Double,
    expenseByCategory: List<CategoryBreakdown>,
    incomeByCategory: List<CategoryBreakdown>,
    currencySymbol: String,
    windowWidthSizeClass: WindowWidthSizeClass,
    onSelectPeriod: (AnalyticsPeriod) -> Unit,
    onPreviousPeriod: () -> Unit,
    onNextPeriod: () -> Unit,
    onResetToToday: () -> Unit,
    onExportCsv: () -> Unit,
    modifier: Modifier = Modifier,
    categoryBudgets: Map<String, Double> = emptyMap(),
    totalCategoryBudget: Double = categoryBudgets.values.sum(),
    onSetCategoryBudget: (category: String, limit: Double) -> Unit = { _, _ -> },
    onRemoveCategoryBudget: (category: String) -> Unit = {},
) {
    var overviewMode by rememberSaveable { mutableStateOf(AnalyticsOverviewMode.EXPENSE) }
    var editingBudgetCategory by rememberSaveable { mutableStateOf<String?>(null) }
    val isTwoPaneLayout = windowWidthSizeClass != WindowWidthSizeClass.Compact

    val periodLabel = remember(selectedPeriod, selectedDateMillis) {
        formatAnalyticsPeriodLabel(selectedPeriod, selectedDateMillis)
    }
    val isCurrentPeriod = remember(selectedPeriod, selectedDateMillis) {
        isCurrentAnalyticsPeriod(selectedPeriod, selectedDateMillis)
    }

    val activeBreakdowns = when (overviewMode) {
        AnalyticsOverviewMode.EXPENSE -> expenseByCategory
        AnalyticsOverviewMode.INCOME -> incomeByCategory
        AnalyticsOverviewMode.BUDGET -> expenseByCategory
    }
    val activeTotal = when (overviewMode) {
        AnalyticsOverviewMode.EXPENSE -> periodExpense
        AnalyticsOverviewMode.INCOME -> periodIncome
        AnalyticsOverviewMode.BUDGET -> periodExpense
    }
    val alternateMode = when (overviewMode) {
        AnalyticsOverviewMode.EXPENSE -> AnalyticsOverviewMode.INCOME
        AnalyticsOverviewMode.INCOME -> AnalyticsOverviewMode.EXPENSE
        AnalyticsOverviewMode.BUDGET -> AnalyticsOverviewMode.EXPENSE
    }
    val hasAlternateData = when (alternateMode) {
        AnalyticsOverviewMode.EXPENSE -> expenseByCategory.isNotEmpty()
        AnalyticsOverviewMode.INCOME -> incomeByCategory.isNotEmpty()
        AnalyticsOverviewMode.BUDGET -> categoryBudgets.isNotEmpty()
    }
    val animationKey = remember(selectedPeriod, selectedDateMillis, overviewMode) {
        Triple(selectedPeriod, selectedDateMillis, overviewMode)
    }

    val budgetedEntries = remember(categoryBudgets) {
        val fixedOrder = TransactionEntity.EXPENSE_CATEGORIES
        val fixedBudgeted = fixedOrder.mapNotNull { category ->
            categoryBudgets[category]?.let { limit -> category to limit }
        }
        val extraBudgeted = categoryBudgets.entries
            .filter { (category, _) -> category !in fixedOrder }
            .map { it.key to it.value }
            .sortedBy { it.first }
        fixedBudgeted + extraBudgeted
    }
    val unbudgetedCategories = remember(categoryBudgets) {
        TransactionEntity.EXPENSE_CATEGORIES.filter { category ->
            !categoryBudgets.containsKey(category)
        }
    }

    editingBudgetCategory?.let { categoryToEdit ->
        CategoryBudgetDialog(
            category = categoryToEdit,
            currentLimit = categoryBudgets[categoryToEdit],
            currencySymbol = currencySymbol,
            onDismiss = { editingBudgetCategory = null },
            onConfirm = { newLimit ->
                onSetCategoryBudget(categoryToEdit, newLimit)
                editingBudgetCategory = null
            },
        )
    }

    if (isTwoPaneLayout) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            AnalyticsHeaderSection(
                selectedPeriod = selectedPeriod,
                periodLabel = periodLabel,
                isCurrentPeriod = isCurrentPeriod,
                periodExpense = periodExpense,
                periodIncome = periodIncome,
                periodNetBalance = periodNetBalance,
                totalCategoryBudget = totalCategoryBudget,
                currencySymbol = currencySymbol,
                overviewMode = overviewMode,
                onSelectPeriod = onSelectPeriod,
                onPreviousPeriod = onPreviousPeriod,
                onNextPeriod = onNextPeriod,
                onResetToToday = onResetToToday,
                onSelectOverviewMode = { overviewMode = it },
                onExportCsv = onExportCsv,
            )

            when {
                overviewMode == AnalyticsOverviewMode.BUDGET -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(20.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        LazyColumn(
                            modifier = Modifier
                                .weight(1.15f)
                                .fillMaxHeight(),
                            contentPadding = PaddingValues(bottom = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            item {
                                BudgetedCategoriesSectionCard(
                                    budgetedEntries = budgetedEntries,
                                    expenseByCategory = expenseByCategory,
                                    currencySymbol = currencySymbol,
                                    onEditCategoryBudget = { editingBudgetCategory = it },
                                    onRemoveCategoryBudget = onRemoveCategoryBudget,
                                )
                            }
                        }

                        LazyColumn(
                            modifier = Modifier
                                .weight(0.95f)
                                .fillMaxHeight(),
                            contentPadding = PaddingValues(bottom = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            item {
                                UnbudgetedCategoriesSectionCard(
                                    unbudgetedCategories = unbudgetedCategories,
                                    expenseByCategory = expenseByCategory,
                                    currencySymbol = currencySymbol,
                                    onSetBudgetClick = { editingBudgetCategory = it },
                                )
                            }
                        }
                    }
                }

                transactionCount == 0 -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.TopCenter,
                    ) {
                        PeriodEmptyStateCard(
                            periodLabel = periodLabel,
                            modifier = Modifier.fillMaxWidth(0.75f),
                        )
                    }
                }

                activeBreakdowns.isEmpty() -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.TopCenter,
                    ) {
                        ModeEmptyStateCard(
                            periodLabel = periodLabel,
                            overviewMode = overviewMode,
                            alternateMode = alternateMode,
                            hasAlternateData = hasAlternateData,
                            onSwitchToAlternate = { overviewMode = alternateMode },
                            modifier = Modifier.fillMaxWidth(0.75f),
                        )
                    }
                }

                else -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(20.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            DonutChartWithLegendCard(
                                breakdowns = activeBreakdowns,
                                totalAmount = activeTotal,
                                overviewMode = overviewMode,
                                currencySymbol = currencySymbol,
                                animationKey = animationKey,
                                donutDiameter = 172.dp,
                                strokeWidth = 24.dp,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }

                        ElevatedCard(
                            modifier = Modifier
                                .weight(1.15f)
                                .fillMaxHeight(),
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.elevatedCardColors(
                                containerColor = MaterialTheme.colorScheme.surface,
                            ),
                            elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp),
                        ) {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                            ) {
                                item {
                                    BreakdownSectionHeader(
                                        overviewMode = overviewMode,
                                        categoryCount = activeBreakdowns.size,
                                    )
                                }
                                itemsIndexed(
                                    items = activeBreakdowns,
                                    key = { _, item -> item.category },
                                ) { index, breakdown ->
                                    CategoryBreakdownRow(
                                        breakdown = breakdown,
                                        totalAmount = activeTotal,
                                        isIncome = overviewMode.isIncome,
                                        currencySymbol = currencySymbol,
                                        animationKey = animationKey,
                                    )
                                    if (index < activeBreakdowns.lastIndex) {
                                        HorizontalDivider(
                                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    } else {
        LazyColumn(
            modifier = modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                AnalyticsHeaderSection(
                    selectedPeriod = selectedPeriod,
                    periodLabel = periodLabel,
                    isCurrentPeriod = isCurrentPeriod,
                    periodExpense = periodExpense,
                    periodIncome = periodIncome,
                    periodNetBalance = periodNetBalance,
                    totalCategoryBudget = totalCategoryBudget,
                    currencySymbol = currencySymbol,
                    overviewMode = overviewMode,
                    onSelectPeriod = onSelectPeriod,
                    onPreviousPeriod = onPreviousPeriod,
                    onNextPeriod = onNextPeriod,
                    onResetToToday = onResetToToday,
                    onSelectOverviewMode = { overviewMode = it },
                    onExportCsv = onExportCsv,
                )
            }

            when {
                overviewMode == AnalyticsOverviewMode.BUDGET -> {
                    item {
                        BudgetedCategoriesSectionCard(
                            budgetedEntries = budgetedEntries,
                            expenseByCategory = expenseByCategory,
                            currencySymbol = currencySymbol,
                            onEditCategoryBudget = { editingBudgetCategory = it },
                            onRemoveCategoryBudget = onRemoveCategoryBudget,
                        )
                    }

                    item {
                        UnbudgetedCategoriesSectionCard(
                            unbudgetedCategories = unbudgetedCategories,
                            expenseByCategory = expenseByCategory,
                            currencySymbol = currencySymbol,
                            onSetBudgetClick = { editingBudgetCategory = it },
                        )
                    }
                }

                transactionCount == 0 -> {
                    item {
                        PeriodEmptyStateCard(
                            periodLabel = periodLabel,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }

                activeBreakdowns.isEmpty() -> {
                    item {
                        ModeEmptyStateCard(
                            periodLabel = periodLabel,
                            overviewMode = overviewMode,
                            alternateMode = alternateMode,
                            hasAlternateData = hasAlternateData,
                            onSwitchToAlternate = { overviewMode = alternateMode },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }

                else -> {
                    item {
                        DonutChartWithLegendCard(
                            breakdowns = activeBreakdowns,
                            totalAmount = activeTotal,
                            overviewMode = overviewMode,
                            currencySymbol = currencySymbol,
                            animationKey = animationKey,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    item {
                        ElevatedCard(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.elevatedCardColors(
                                containerColor = MaterialTheme.colorScheme.surface,
                            ),
                            elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                            ) {
                                BreakdownSectionHeader(
                                    overviewMode = overviewMode,
                                    categoryCount = activeBreakdowns.size,
                                )
                                activeBreakdowns.forEachIndexed { index, breakdown ->
                                    CategoryBreakdownRow(
                                        breakdown = breakdown,
                                        totalAmount = activeTotal,
                                        isIncome = overviewMode.isIncome,
                                        currencySymbol = currencySymbol,
                                        animationKey = animationKey,
                                    )
                                    if (index < activeBreakdowns.lastIndex) {
                                        HorizontalDivider(
                                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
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
}

@Composable
private fun AnalyticsHeaderSection(
    selectedPeriod: AnalyticsPeriod,
    periodLabel: String,
    isCurrentPeriod: Boolean,
    periodExpense: Double,
    periodIncome: Double,
    periodNetBalance: Double,
    totalCategoryBudget: Double,
    currencySymbol: String,
    overviewMode: AnalyticsOverviewMode,
    onSelectPeriod: (AnalyticsPeriod) -> Unit,
    onPreviousPeriod: () -> Unit,
    onNextPeriod: () -> Unit,
    onResetToToday: () -> Unit,
    onSelectOverviewMode: (AnalyticsOverviewMode) -> Unit,
    onExportCsv: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        AnalyticsTopBar(
            selectedPeriod = selectedPeriod,
            onSelectPeriod = onSelectPeriod,
            onExportCsv = onExportCsv,
        )

        DateNavigatorBar(
            period = selectedPeriod,
            periodLabel = periodLabel,
            isCurrentPeriod = isCurrentPeriod,
            onPreviousPeriod = onPreviousPeriod,
            onNextPeriod = onNextPeriod,
            onResetToToday = onResetToToday,
        )

        FinancialSummaryStrip(
            overviewMode = overviewMode,
            periodExpense = periodExpense,
            periodIncome = periodIncome,
            periodNetBalance = periodNetBalance,
            totalCategoryBudget = totalCategoryBudget,
            currencySymbol = currencySymbol,
        )

        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center,
        ) {
            OverviewModeDropdownPill(
                selectedMode = overviewMode,
                onSelectMode = onSelectOverviewMode,
            )
        }
    }
}

@Composable
private fun AnalyticsTopBar(
    selectedPeriod: AnalyticsPeriod,
    onSelectPeriod: (AnalyticsPeriod) -> Unit,
    onExportCsv: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = "Analytics",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )

        CompactPeriodModeSelector(
            selectedPeriod = selectedPeriod,
            onSelectPeriod = onSelectPeriod,
        )

        IconButton(
            onClick = onExportCsv,
            modifier = Modifier.size(40.dp),
        ) {
            Icon(
                imageVector = Icons.Default.FileDownload,
                contentDescription = "Export financial report to CSV",
                tint = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
private fun CompactPeriodModeSelector(
    selectedPeriod: AnalyticsPeriod,
    onSelectPeriod: (AnalyticsPeriod) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
    ) {
        Row(
            modifier = Modifier.padding(3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            AnalyticsPeriod.entries.forEach { period ->
                val isSelected = period == selectedPeriod
                val containerColor = if (isSelected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    Color.Transparent
                }
                val textColor = if (isSelected) {
                    MaterialTheme.colorScheme.onPrimary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }

                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(containerColor)
                        .clickable { onSelectPeriod(period) }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = period.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                        color = textColor,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun DateNavigatorBar(
    period: AnalyticsPeriod,
    periodLabel: String,
    isCurrentPeriod: Boolean,
    onPreviousPeriod: () -> Unit,
    onNextPeriod: () -> Unit,
    onResetToToday: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val unitLabel = when (period) {
        AnalyticsPeriod.DAILY -> "day"
        AnalyticsPeriod.MONTHLY -> "month"
        AnalyticsPeriod.YEARLY -> "year"
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            IconButton(onClick = onPreviousPeriod) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = "Previous $unitLabel",
                    tint = MaterialTheme.colorScheme.onBackground,
                )
            }

            Text(
                text = periodLabel,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 12.dp),
            )

            IconButton(onClick = onNextPeriod) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = "Next $unitLabel",
                    tint = MaterialTheme.colorScheme.onBackground,
                )
            }
        }

        if (!isCurrentPeriod) {
            TextButton(
                onClick = onResetToToday,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                modifier = Modifier.height(24.dp),
            ) {
                Text(
                    text = "Back to current $unitLabel",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

@Composable
private fun FinancialSummaryStrip(
    overviewMode: AnalyticsOverviewMode,
    periodExpense: Double,
    periodIncome: Double,
    periodNetBalance: Double,
    totalCategoryBudget: Double,
    currencySymbol: String,
    modifier: Modifier = Modifier,
) {
    val semanticColors = LocalBudgetPulseColors.current
    val isBudgetMode = overviewMode == AnalyticsOverviewMode.BUDGET
    val remainingBudget = totalCategoryBudget - periodExpense

    val firstLabel = if (isBudgetMode) "TOTAL BUDGET" else "EXPENSE"
    val firstValue = if (isBudgetMode) {
        formatAnalyticsCurrency(totalCategoryBudget, currencySymbol)
    } else {
        formatAnalyticsCurrency(periodExpense, currencySymbol)
    }
    val firstColor = if (isBudgetMode) MaterialTheme.colorScheme.primary else semanticColors.expense

    val secondLabel = if (isBudgetMode) "TOTAL SPENT" else "INCOME"
    val secondValue = if (isBudgetMode) {
        formatAnalyticsCurrency(periodExpense, currencySymbol)
    } else {
        formatAnalyticsCurrency(periodIncome, currencySymbol)
    }
    val secondColor = if (isBudgetMode) semanticColors.expense else semanticColors.income

    val thirdLabel = if (isBudgetMode) "REMAINING" else "TOTAL"
    val thirdAmount = if (isBudgetMode) remainingBudget else periodNetBalance
    val thirdValue = formatAnalyticsCurrency(thirdAmount, currencySymbol)
    val thirdColor = if (thirdAmount >= 0.0) semanticColors.income else semanticColors.expense

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f),
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp, horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SummaryMetricColumn(
                label = firstLabel,
                formattedValue = firstValue,
                valueColor = firstColor,
                modifier = Modifier.weight(1f),
            )

            VerticalDivider(
                modifier = Modifier.height(34.dp),
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
            )

            SummaryMetricColumn(
                label = secondLabel,
                formattedValue = secondValue,
                valueColor = secondColor,
                modifier = Modifier.weight(1f),
            )

            VerticalDivider(
                modifier = Modifier.height(34.dp),
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
            )

            SummaryMetricColumn(
                label = thirdLabel,
                formattedValue = thirdValue,
                valueColor = thirdColor,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun SummaryMetricColumn(
    label: String,
    formattedValue: String,
    valueColor: Color,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.padding(horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
        Text(
            text = formattedValue,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = valueColor,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun OverviewModeDropdownPill(
    selectedMode: AnalyticsOverviewMode,
    onSelectMode: (AnalyticsOverviewMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val semanticColors = LocalBudgetPulseColors.current

    Box(modifier = modifier) {
        Surface(
            onClick = { menuExpanded = true },
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f),
            ),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.KeyboardArrowDown,
                    contentDescription = "Switch analytics overview mode",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = selectedMode.pillLabel,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }

        DropdownMenu(
            expanded = menuExpanded,
            onDismissRequest = { menuExpanded = false },
        ) {
            AnalyticsOverviewMode.entries.forEach { mode ->
                val isSelected = mode == selectedMode
                val dotColor = when (mode) {
                    AnalyticsOverviewMode.EXPENSE -> semanticColors.expense
                    AnalyticsOverviewMode.INCOME -> semanticColors.income
                    AnalyticsOverviewMode.BUDGET -> MaterialTheme.colorScheme.primary
                }

                DropdownMenuItem(
                    text = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(dotColor),
                            )
                            Text(
                                text = mode.menuLabel,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                            )
                        }
                    },
                    trailingIcon = if (isSelected) {
                        {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = "Selected overview mode",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    } else {
                        null
                    },
                    onClick = {
                        menuExpanded = false
                        onSelectMode(mode)
                    },
                )
            }
        }
    }
}

@Composable
private fun BreakdownSectionHeader(
    overviewMode: AnalyticsOverviewMode,
    categoryCount: Int,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "${overviewMode.centerLabel} Breakdown",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = "$categoryCount ${if (categoryCount == 1) "category" else "categories"}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun PeriodEmptyStateCard(
    periodLabel: String,
    modifier: Modifier = Modifier,
) {
    ElevatedCard(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surface,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 36.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(64.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.EventBusy,
                        contentDescription = "No transactions in selected period",
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(32.dp),
                    )
                }
            }
            Text(
                text = "No transactions in $periodLabel",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            Text(
                text = "Switch between Daily, Monthly, or Yearly views, use the date arrows above to explore other periods, or record a new transaction.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun ModeEmptyStateCard(
    periodLabel: String,
    overviewMode: AnalyticsOverviewMode,
    alternateMode: AnalyticsOverviewMode,
    hasAlternateData: Boolean,
    onSwitchToAlternate: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ElevatedCard(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surface,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.secondaryContainer,
                modifier = Modifier.size(56.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.EventBusy,
                        contentDescription = "No ${overviewMode.centerLabel.lowercase()} recorded",
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(28.dp),
                    )
                }
            }
            Text(
                text = "No ${overviewMode.centerLabel.lowercase()} in $periodLabel",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            Text(
                text = "Record a ${overviewMode.centerLabel.lowercase()} transaction or switch overview mode to inspect other activity.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            if (hasAlternateData) {
                FilledTonalButton(onClick = onSwitchToAlternate) {
                    Text(text = "View ${alternateMode.menuLabel}")
                }
            }
        }
    }
}

@Composable
private fun BudgetedCategoriesSectionCard(
    budgetedEntries: List<Pair<String, Double>>,
    expenseByCategory: List<CategoryBreakdown>,
    currencySymbol: String,
    onEditCategoryBudget: (String) -> Unit,
    onRemoveCategoryBudget: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    ElevatedCard(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surface,
        ),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Budgeted Categories",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "${budgetedEntries.size} ${if (budgetedEntries.size == 1) "category" else "categories"}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (budgetedEntries.isEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(40.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.AccountBalanceWallet,
                                contentDescription = "No category budgets configured",
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                    Text(
                        text = "No category budgets set yet. Tap Set Budget on any category below to track monthly limits.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                }
            } else {
                budgetedEntries.forEachIndexed { index, (category, limit) ->
                    val spent = spentAmountForBudgetCategory(category, expenseByCategory)
                    BudgetedCategoryItem(
                        category = category,
                        limit = limit,
                        spent = spent,
                        currencySymbol = currencySymbol,
                        onEditClick = { onEditCategoryBudget(category) },
                        onDeleteClick = { onRemoveCategoryBudget(category) },
                    )
                    if (index < budgetedEntries.lastIndex) {
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BudgetedCategoryItem(
    category: String,
    limit: Double,
    spent: Double,
    currencySymbol: String,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val semanticColors = LocalBudgetPulseColors.current
    val categoryColor = analyticsCategoryColor(category)
    val (icon, iconDescription) = categoryIconAndDescription(category = category, isIncome = false)

    val remaining = limit - spent
    val isOverspent = spent > limit
    val targetProgress = if (limit > 0.0) {
        (spent / limit).toFloat().coerceIn(0f, 1f)
    } else {
        0f
    }
    val animatedProgress by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = tween(durationMillis = 550, easing = FastOutSlowInEasing),
        label = "categoryBudgetProgress_$category",
    )
    val progressBarColor = if (isOverspent) MaterialTheme.colorScheme.error else categoryColor
    val pillContainerColor = if (isOverspent) {
        MaterialTheme.colorScheme.errorContainer
    } else {
        semanticColors.income.copy(alpha = 0.14f)
    }
    val pillContentColor = if (isOverspent) {
        MaterialTheme.colorScheme.onErrorContainer
    } else {
        semanticColors.income
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f),
            ) {
                Surface(
                    shape = CircleShape,
                    color = categoryColor.copy(alpha = 0.16f),
                    modifier = Modifier.size(38.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = iconDescription,
                            tint = categoryColor,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = category,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "Limit: ${formatAnalyticsCurrency(limit, currencySymbol)}  •  Spent: ${formatAnalyticsCurrency(spent, currencySymbol)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onEditClick,
                    modifier = Modifier.size(32.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Edit budget for $category",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
                IconButton(
                    onClick = onDeleteClick,
                    modifier = Modifier.size(32.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = "Remove budget for $category",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }

        LinearProgressIndicator(
            progress = { animatedProgress },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp)),
            color = progressBarColor,
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
            strokeCap = StrokeCap.Round,
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val usedPercent = if (limit > 0.0) ((spent / limit) * 100.0).toInt() else 0
            Text(
                text = "$usedPercent% used",
                style = MaterialTheme.typography.labelSmall,
                color = if (isOverspent) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                fontWeight = if (isOverspent) FontWeight.SemiBold else FontWeight.Medium,
            )

            Surface(
                shape = CircleShape,
                color = pillContainerColor,
            ) {
                Text(
                    text = if (isOverspent) {
                        "Over by ${formatAnalyticsCurrency(abs(remaining), currencySymbol)}"
                    } else {
                        "Remaining ${formatAnalyticsCurrency(remaining, currencySymbol)}"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = pillContentColor,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
        }
    }
}

@Composable
private fun UnbudgetedCategoriesSectionCard(
    unbudgetedCategories: List<String>,
    expenseByCategory: List<CategoryBreakdown>,
    currencySymbol: String,
    onSetBudgetClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    ElevatedCard(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surface,
        ),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Not Budgeted Yet",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "${unbudgetedCategories.size} remaining",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (unbudgetedCategories.isEmpty()) {
                Text(
                    text = "All fixed expense categories have monthly budgets configured.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 6.dp),
                )
            } else {
                unbudgetedCategories.forEachIndexed { index, category ->
                    val categoryColor = analyticsCategoryColor(category)
                    val (icon, iconDescription) = categoryIconAndDescription(
                        category = category,
                        isIncome = false,
                    )
                    val spent = spentAmountForBudgetCategory(category, expenseByCategory)

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = categoryColor.copy(alpha = 0.14f),
                                modifier = Modifier.size(36.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = iconDescription,
                                        tint = categoryColor,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = category,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = if (spent > 0.0) {
                                        "Spent: ${formatAnalyticsCurrency(spent, currencySymbol)}"
                                    } else {
                                        "No limit set"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        OutlinedButton(
                            onClick = { onSetBudgetClick(category) },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        ) {
                            Text(
                                text = "Set Budget",
                                style = MaterialTheme.typography.labelMedium,
                            )
                        }
                    }

                    if (index < unbudgetedCategories.lastIndex) {
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryBudgetDialog(
    category: String,
    currentLimit: Double?,
    currencySymbol: String,
    onDismiss: () -> Unit,
    onConfirm: (Double) -> Unit,
) {
    val initialInput = remember(category, currentLimit) {
        if (currentLimit != null && currentLimit > 0.0) {
            if (currentLimit % 1.0 == 0.0) {
                currentLimit.toLong().toString()
            } else {
                "%.2f".format(Locale.US, currentLimit)
            }
        } else {
            ""
        }
    }
    var amountText by rememberSaveable(category, currentLimit) { mutableStateOf(initialInput) }
    var showError by rememberSaveable(category, currentLimit) { mutableStateOf(false) }

    val trySubmit = {
        val parsed = amountText.trim().toDoubleOrNull()
        if (parsed != null && parsed > 0.0) {
            onConfirm(parsed)
        } else {
            showError = true
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Filled.AccountBalanceWallet,
                contentDescription = "Set category budget dialog icon",
            )
        },
        title = {
            Text(
                text = if (currentLimit != null) {
                    "Edit $category Budget"
                } else {
                    "Set $category Budget"
                },
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Enter your target spending limit for $category.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { updated ->
                        amountText = updated
                        showError = false
                    },
                    label = { Text("Budget Limit ($currencySymbol)") },
                    prefix = { Text("$currencySymbol ") },
                    placeholder = { Text("e.g., 500") },
                    singleLine = true,
                    isError = showError,
                    supportingText = if (showError) {
                        { Text("Please enter an amount greater than 0") }
                    } else {
                        null
                    },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Decimal,
                        imeAction = ImeAction.Done,
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = { trySubmit() },
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = trySubmit) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}

private fun spentAmountForBudgetCategory(
    category: String,
    expenseByCategory: List<CategoryBreakdown>,
): Double {
    val normalizedTarget = category.trim().lowercase(Locale.getDefault())
    val otherPrefix = TransactionEntity.CATEGORY_OTHER_PREFIX.lowercase(Locale.getDefault())
    return expenseByCategory
        .filter { breakdown ->
            val normalizedBreakdown = breakdown.category.trim().lowercase(Locale.getDefault())
            if (normalizedTarget == TransactionEntity.CATEGORY_OTHER.lowercase(Locale.getDefault())) {
                normalizedBreakdown == normalizedTarget ||
                    normalizedBreakdown.startsWith(otherPrefix)
            } else {
                normalizedBreakdown == normalizedTarget
            }
        }
        .sumOf { it.amount }
}

@Preview(showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun AnalyticsScreenCompactPreview() {
    BudgetPulseTheme {
        AnalyticsContent(
            selectedPeriod = AnalyticsPeriod.MONTHLY,
            selectedDateMillis = System.currentTimeMillis(),
            transactionCount = 8,
            periodIncome = 3450.0,
            periodExpense = 1179.48,
            periodNetBalance = 2270.52,
            expenseByCategory = listOf(
                CategoryBreakdown("Bills & Utilities", 800.0, 0.6783f),
                CategoryBreakdown("Food & Dining", 219.48, 0.1861f),
                CategoryBreakdown("Transport", 95.0, 0.0805f),
                CategoryBreakdown("Other: Pet Care", 65.0, 0.0551f),
            ),
            incomeByCategory = listOf(
                CategoryBreakdown("Salary", 3000.0, 0.8696f),
                CategoryBreakdown("Freelance", 450.0, 0.1304f),
            ),
            categoryBudgets = mapOf(
                "Bills & Utilities" to 750.0,
                "Food & Dining" to 500.0,
            ),
            currencySymbol = "RM",
            windowWidthSizeClass = WindowWidthSizeClass.Compact,
            onSelectPeriod = {},
            onPreviousPeriod = {},
            onNextPeriod = {},
            onResetToToday = {},
            onExportCsv = {},
        )
    }
}

@Preview(showBackground = true, widthDp = 840, heightDp = 640)
@Composable
private fun AnalyticsScreenExpandedPreview() {
    BudgetPulseTheme(darkTheme = true) {
        Surface(color = MaterialTheme.colorScheme.background) {
            AnalyticsContent(
                selectedPeriod = AnalyticsPeriod.MONTHLY,
                selectedDateMillis = System.currentTimeMillis(),
                transactionCount = 8,
                periodIncome = 3450.0,
                periodExpense = 1179.48,
                periodNetBalance = 2270.52,
                expenseByCategory = listOf(
                    CategoryBreakdown("Bills & Utilities", 800.0, 0.6783f),
                    CategoryBreakdown("Food & Dining", 219.48, 0.1861f),
                    CategoryBreakdown("Transport", 95.0, 0.0805f),
                    CategoryBreakdown("Other: Pet Care", 65.0, 0.0551f),
                ),
                incomeByCategory = listOf(
                    CategoryBreakdown("Salary", 3000.0, 0.8696f),
                    CategoryBreakdown("Freelance", 450.0, 0.1304f),
                ),
                categoryBudgets = mapOf(
                    "Bills & Utilities" to 750.0,
                    "Food & Dining" to 500.0,
                ),
                currencySymbol = "RM",
                windowWidthSizeClass = WindowWidthSizeClass.Expanded,
                onSelectPeriod = {},
                onPreviousPeriod = {},
                onNextPeriod = {},
                onResetToToday = {},
                onExportCsv = {},
            )
        }
    }
}
