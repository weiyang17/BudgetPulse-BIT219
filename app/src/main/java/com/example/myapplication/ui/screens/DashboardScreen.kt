package com.example.myapplication.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.myapplication.data.local.TransactionEntity
import com.example.myapplication.data.model.FinancialBanner
import com.example.myapplication.data.model.FinancialBannerCatalog
import com.example.myapplication.ui.theme.BudgetPulseTheme
import com.example.myapplication.ui.theme.LocalBudgetPulseColors
import com.example.myapplication.ui.util.categoryIconAndDescription
import com.example.myapplication.ui.util.formatCurrency
import com.example.myapplication.ui.util.formatTransactionDate
import com.example.myapplication.ui.viewmodel.BudgetViewModel
import com.example.myapplication.ui.viewmodel.CategoryBreakdown

@Composable
fun DashboardScreen(
    viewModel: BudgetViewModel,
    windowWidthSizeClass: WindowWidthSizeClass,
    onAddTransaction: () -> Unit,
    onEditTransaction: (Int) -> Unit,
    onViewAllTransactions: () -> Unit,
    modifier: Modifier = Modifier,
    onAskAiAdvisor: (String) -> Unit = {},
) {
    val transactions by viewModel.transactions.collectAsStateWithLifecycle()
    val totalBalance by viewModel.totalBalance.collectAsStateWithLifecycle()
    val totalIncome by viewModel.totalIncome.collectAsStateWithLifecycle()
    val totalExpenses by viewModel.totalExpenses.collectAsStateWithLifecycle()
    val currentMonthExpenses by viewModel.currentMonthExpenses.collectAsStateWithLifecycle()
    val effectiveMonthlyBudgetLimit by viewModel.effectiveMonthlyBudgetLimit.collectAsStateWithLifecycle()
    val categoryBreakdowns by viewModel.categoryBreakdowns.collectAsStateWithLifecycle()
    val userPreferences by viewModel.userPreferences.collectAsStateWithLifecycle()

    DashboardContent(
        transactions = transactions,
        totalBalance = totalBalance,
        totalIncome = totalIncome,
        totalExpenses = totalExpenses,
        currentMonthExpenses = currentMonthExpenses,
        monthlyBudgetLimit = effectiveMonthlyBudgetLimit,
        currencySymbol = userPreferences.currencySymbol,
        userName = userPreferences.userName,
        categoryBreakdowns = categoryBreakdowns,
        windowWidthSizeClass = windowWidthSizeClass,
        onAddTransaction = onAddTransaction,
        onEditTransaction = onEditTransaction,
        onViewAllTransactions = onViewAllTransactions,
        onMonthlyBudgetLimitChange = viewModel::setMonthlyBudgetLimit,
        modifier = modifier,
        onAskAiAdvisor = onAskAiAdvisor,
    )
}

@Composable
fun DashboardContent(
    transactions: List<TransactionEntity>,
    totalBalance: Double,
    totalIncome: Double,
    totalExpenses: Double,
    monthlyBudgetLimit: Double,
    currencySymbol: String,
    categoryBreakdowns: List<CategoryBreakdown>,
    windowWidthSizeClass: WindowWidthSizeClass,
    onAddTransaction: () -> Unit,
    onEditTransaction: (Int) -> Unit,
    onViewAllTransactions: () -> Unit,
    onMonthlyBudgetLimitChange: (Double) -> Unit,
    modifier: Modifier = Modifier,
    userName: String = "",
    currentMonthExpenses: Double = totalExpenses,
    onAskAiAdvisor: (String) -> Unit = {},
    banners: List<FinancialBanner> = FinancialBannerCatalog.defaultBanners,
) {
    var budgetExpanded by rememberSaveable { mutableStateOf(false) }
    var showEditBudgetDialog by rememberSaveable { mutableStateOf(false) }
    var selectedBanner by remember { mutableStateOf<FinancialBanner?>(null) }
    val isExpandedLayout = windowWidthSizeClass != WindowWidthSizeClass.Compact
    val recentTransactions = transactions.take(5)

    if (showEditBudgetDialog) {
        MonthlyBudgetLimitDialog(
            currentLimit = monthlyBudgetLimit,
            currencySymbol = currencySymbol,
            onDismiss = { showEditBudgetDialog = false },
            onConfirm = { newLimit ->
                onMonthlyBudgetLimitChange(newLimit)
                showEditBudgetDialog = false
            },
        )
    }

    selectedBanner?.let { banner ->
        FinancialBannerDetailDialog(
            banner = banner,
            onDismiss = { selectedBanner = null },
            onAskAiAdvisor = {
                selectedBanner = null
                onAskAiAdvisor(banner.promptTopic)
            },
        )
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val trimmedName = userName.trim()
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (trimmedName.isNotEmpty()) {
                            "Hi, $trimmedName"
                        } else {
                            "BudgetPulse"
                        },
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = if (trimmedName.isNotEmpty()) {
                            "BudgetPulse Overview"
                        } else {
                            "${transactions.size} recorded transactions"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                FilledTonalButton(onClick = onAddTransaction) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = "Add new transaction",
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.size(6.dp))
                    Text("Add")
                }
            }
        }

        item {
            if (isExpandedLayout) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    BalanceSummaryCard(
                        totalBalance = totalBalance,
                        currentMonthExpenses = currentMonthExpenses,
                        monthlyBudgetLimit = monthlyBudgetLimit,
                        currencySymbol = currencySymbol,
                        categoryBreakdowns = categoryBreakdowns,
                        budgetExpanded = budgetExpanded,
                        onToggleExpand = { budgetExpanded = !budgetExpanded },
                        onEditMonthlyBudget = { showEditBudgetDialog = true },
                        modifier = Modifier.weight(1.3f),
                    )
                    IncomeExpenseSummaryColumn(
                        totalIncome = totalIncome,
                        totalExpenses = totalExpenses,
                        currencySymbol = currencySymbol,
                        modifier = Modifier.weight(1f),
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    BalanceSummaryCard(
                        totalBalance = totalBalance,
                        currentMonthExpenses = currentMonthExpenses,
                        monthlyBudgetLimit = monthlyBudgetLimit,
                        currencySymbol = currencySymbol,
                        categoryBreakdowns = categoryBreakdowns,
                        budgetExpanded = budgetExpanded,
                        onToggleExpand = { budgetExpanded = !budgetExpanded },
                        onEditMonthlyBudget = { showEditBudgetDialog = true },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        MetricCard(
                            label = "Income",
                            amount = formatCurrency(totalIncome, currencySymbol),
                            isIncome = true,
                            modifier = Modifier.weight(1f),
                        )
                        MetricCard(
                            label = "Expenses",
                            amount = formatCurrency(totalExpenses, currencySymbol),
                            isIncome = false,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }

        item {
            FinancialBannersSection(
                banners = banners,
                onBannerClick = { selectedBanner = it },
                modifier = Modifier.fillMaxWidth(),
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Recent Transactions",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                TextButton(onClick = onViewAllTransactions) {
                    Text("See All")
                }
            }
        }

        if (recentTransactions.isEmpty()) {
            item {
                EmptyDashboardTransactionsCard(onAddTransaction = onAddTransaction)
            }
        } else {
            items(recentTransactions, key = { it.id }) { transaction ->
                DashboardTransactionRow(
                    transaction = transaction,
                    currencySymbol = currencySymbol,
                    onClick = { onEditTransaction(transaction.id) },
                )
            }
        }
    }
}

@Composable
private fun BalanceSummaryCard(
    totalBalance: Double,
    currentMonthExpenses: Double,
    monthlyBudgetLimit: Double,
    currencySymbol: String,
    categoryBreakdowns: List<CategoryBreakdown>,
    budgetExpanded: Boolean,
    onToggleExpand: () -> Unit,
    onEditMonthlyBudget: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val budgetRatio = if (monthlyBudgetLimit > 0.0) {
        (currentMonthExpenses / monthlyBudgetLimit).toFloat().coerceIn(0f, 1f)
    } else {
        0f
    }
    val budgetPercentage = if (monthlyBudgetLimit > 0.0) {
        ((currentMonthExpenses / monthlyBudgetLimit) * 100).toInt()
    } else {
        0
    }
    val isOverBudget = monthlyBudgetLimit > 0.0 && currentMonthExpenses > monthlyBudgetLimit

    ElevatedCard(
        modifier = modifier
            .animateContentSize()
            .clickable(onClick = onToggleExpand),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
        ),
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.AccountBalance,
                        contentDescription = "Total balance icon",
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                    Text(
                        text = "Net Balance",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
                Icon(
                    imageVector = if (budgetExpanded) {
                        Icons.Filled.ExpandLess
                    } else {
                        Icons.Filled.ExpandMore
                    },
                    contentDescription = if (budgetExpanded) {
                        "Collapse budget breakdown"
                    } else {
                        "Expand budget breakdown"
                    },
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = formatCurrency(totalBalance, currencySymbol),
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Monthly budget used: $budgetPercentage% (${formatCurrency(currentMonthExpenses, currencySymbol)} / ${formatCurrency(monthlyBudgetLimit, currencySymbol)})",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isOverBudget) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    },
                    modifier = Modifier.weight(1f),
                )
                IconButton(
                    onClick = onEditMonthlyBudget,
                    modifier = Modifier.size(32.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Edit monthly budget",
                        tint = if (isOverBudget) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        },
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            LinearProgressIndicator(
                progress = { budgetRatio },
                modifier = Modifier.fillMaxWidth(),
                color = if (isOverBudget) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.primary
                },
                trackColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.5f),
            )

            AnimatedVisibility(
                visible = budgetExpanded,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically(),
            ) {
                Column(
                    modifier = Modifier.padding(top = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.2f),
                    )
                    Text(
                        text = "Expense Breakdown by Category",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                    if (categoryBreakdowns.isEmpty()) {
                        Text(
                            text = "No expenses recorded yet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    } else {
                        categoryBreakdowns.take(5).forEach { breakdown ->
                            val percent = (breakdown.ratio * 100).toInt()
                            Text(
                                text = "• ${breakdown.category}: ${formatCurrency(breakdown.amount, currencySymbol)} ($percent%)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun IncomeExpenseSummaryColumn(
    totalIncome: Double,
    totalExpenses: Double,
    currencySymbol: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        MetricCard(
            label = "Income",
            amount = formatCurrency(totalIncome, currencySymbol),
            isIncome = true,
            modifier = Modifier.fillMaxWidth(),
        )
        MetricCard(
            label = "Expenses",
            amount = formatCurrency(totalExpenses, currencySymbol),
            isIncome = false,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun MetricCard(
    label: String,
    amount: String,
    isIncome: Boolean,
    modifier: Modifier = Modifier,
) {
    val semanticColors = LocalBudgetPulseColors.current
    val accentColor = if (isIncome) semanticColors.income else semanticColors.expense

    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        ),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = if (isIncome) {
                        Icons.AutoMirrored.Filled.TrendingUp
                    } else {
                        Icons.AutoMirrored.Filled.TrendingDown
                    },
                    contentDescription = if (isIncome) "Income trend icon" else "Expense trend icon",
                    tint = accentColor,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = amount,
                style = MaterialTheme.typography.titleLarge,
                color = accentColor,
            )
        }
    }
}

@Composable
private fun DashboardTransactionRow(
    transaction: TransactionEntity,
    currencySymbol: String,
    onClick: () -> Unit,
) {
    val semanticColors = LocalBudgetPulseColors.current
    val amountColor = if (transaction.isIncome) semanticColors.income else semanticColors.expense
    val (icon, iconDescription) = categoryIconAndDescription(
        category = transaction.category,
        isIncome = transaction.isIncome,
    )

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f),
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.size(40.dp),
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = iconDescription,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(8.dp),
                    )
                }
                Column {
                    Text(
                        text = transaction.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "${transaction.category} • ${formatTransactionDate(transaction.dateTimestamp)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(modifier = Modifier.size(8.dp))
            Text(
                text = formatCurrency(
                    amount = transaction.amount,
                    currencySymbol = currencySymbol,
                    showSign = true,
                    isIncome = transaction.isIncome,
                ),
                style = MaterialTheme.typography.titleSmall,
                color = amountColor,
            )
        }
    }
}

@Composable
private fun EmptyDashboardTransactionsCard(
    onAddTransaction: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ReceiptLong,
                contentDescription = "No transactions recorded icon",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(36.dp),
            )
            Text(
                text = "No transactions yet",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = "Start tracking your earnings and spending by adding your first transaction.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Button(onClick = onAddTransaction) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = "Add first transaction icon",
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.size(6.dp))
                Text("Add Transaction")
            }
        }
    }
}

@Composable
private fun FinancialBannersSection(
    banners: List<FinancialBanner>,
    onBannerClick: (FinancialBanner) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = "Financial Tips & Offers",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
        )

        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(
                items = banners,
                key = { it.id },
            ) { banner ->
                FinancialBannerCard(
                    banner = banner,
                    onClick = { onBannerClick(banner) },
                )
            }
        }
    }
}

@Composable
private fun FinancialBannerCard(
    banner: FinancialBanner,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val fallbackGradient = Brush.linearGradient(
        colors = listOf(
            MaterialTheme.colorScheme.primary,
            MaterialTheme.colorScheme.tertiary,
        ),
    )
    val darkScrimGradient = Brush.verticalGradient(
        colors = listOf(
            Color.Black.copy(alpha = 0.25f),
            Color.Black.copy(alpha = 0.55f),
            Color.Black.copy(alpha = 0.85f),
        ),
    )

    ElevatedCard(
        modifier = modifier
            .width(260.dp)
            .height(130.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 3.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(fallbackGradient),
        ) {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(banner.imageUrl)
                    .crossfade(true)
                    .build(),
                contentDescription = banner.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(darkScrimGradient),
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(14.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color.Black.copy(alpha = 0.55f),
                ) {
                    Text(
                        text = banner.tag,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = banner.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = banner.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.92f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun FinancialBannerDetailDialog(
    banner: FinancialBanner,
    onDismiss: () -> Unit,
    onAskAiAdvisor: () -> Unit,
) {
    val context = LocalContext.current
    val fallbackGradient = Brush.linearGradient(
        colors = listOf(
            MaterialTheme.colorScheme.primary,
            MaterialTheme.colorScheme.tertiary,
        ),
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                ) {
                    Text(
                        text = banner.tag,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
                Text(
                    text = banner.title,
                    style = MaterialTheme.typography.titleLarge,
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(fallbackGradient),
                ) {
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(banner.imageUrl)
                            .crossfade(true)
                            .build(),
                        contentDescription = banner.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                Text(
                    text = banner.subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            FilledTonalButton(onClick = onAskAiAdvisor) {
                Icon(
                    imageVector = Icons.Filled.AutoAwesome,
                    contentDescription = "Ask AI Advisor icon",
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.size(6.dp))
                Text("Ask AI Advisor")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        },
    )
}

@Preview(showBackground = true)
@Composable
private fun DashboardScreenPreview() {
    BudgetPulseTheme {
        DashboardContent(
            transactions = listOf(
                TransactionEntity(
                    id = 1,
                    title = "Monthly Salary",
                    amount = 3200.0,
                    type = TransactionEntity.TYPE_INCOME,
                    category = "Salary",
                    dateTimestamp = 1732500000000L,
                ),
                TransactionEntity(
                    id = 2,
                    title = "Groceries & Market",
                    amount = 84.50,
                    type = TransactionEntity.TYPE_EXPENSE,
                    category = "Food",
                    dateTimestamp = 1732400000000L,
                ),
            ),
            totalBalance = 3115.50,
            totalIncome = 3200.0,
            totalExpenses = 84.50,
            monthlyBudgetLimit = 2000.0,
            currencySymbol = "RM",
            categoryBreakdowns = listOf(
                CategoryBreakdown("Food", 84.50, 1.0f),
            ),
            windowWidthSizeClass = WindowWidthSizeClass.Compact,
            onAddTransaction = {},
            onEditTransaction = {},
            onViewAllTransactions = {},
            onMonthlyBudgetLimitChange = {},
            onAskAiAdvisor = {},
        )
    }
}
