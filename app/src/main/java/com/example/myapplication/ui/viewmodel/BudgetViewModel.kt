package com.example.myapplication.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.myapplication.data.local.TransactionEntity
import com.example.myapplication.data.local.UserPreferences
import com.example.myapplication.data.local.UserPreferencesRepository
import com.example.myapplication.data.repository.AiAdvisorRepository
import com.example.myapplication.data.repository.FinancialSnapshot
import com.example.myapplication.data.repository.TransactionRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import retrofit2.HttpException
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.text.NumberFormat
import java.time.Instant
import java.time.ZoneId
import java.util.Calendar
import java.util.Locale
import java.util.UUID
import kotlin.math.abs

enum class AnalyticsPeriod(val label: String) {
    DAILY("Daily"),
    MONTHLY("Monthly"),
    YEARLY("Yearly"),
}

data class CategoryBreakdown(
    val category: String,
    val amount: Double,
    val ratio: Float,
)

data class ChatMessage(
    val id: String,
    val text: String,
    val isFromUser: Boolean,
    val attachedSummary: String? = null,
    val timestamp: Long = System.currentTimeMillis(),
)

sealed interface AdvisorNetworkState {
    data object Idle : AdvisorNetworkState
    data object Loading : AdvisorNetworkState
    data object Success : AdvisorNetworkState
    data class Error(val message: String) : AdvisorNetworkState
}

private data class PendingAdvisorQuery(
    val userPrompt: String,
    val includeUserFinancialData: Boolean,
)

class BudgetViewModel(
    private val transactionRepository: TransactionRepository,
    private val userPreferencesRepository: UserPreferencesRepository,
    private val aiAdvisorRepository: AiAdvisorRepository,
) : ViewModel() {

    val transactions: StateFlow<List<TransactionEntity>> =
        transactionRepository.getAllTransactions()
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = emptyList(),
            )

    private val _selectedPeriod = MutableStateFlow(AnalyticsPeriod.MONTHLY)
    val selectedPeriod: StateFlow<AnalyticsPeriod> = _selectedPeriod.asStateFlow()

    private val _selectedDateMillis = MutableStateFlow(System.currentTimeMillis())
    val selectedDateMillis: StateFlow<Long> = _selectedDateMillis.asStateFlow()

    val filteredTransactions: StateFlow<List<TransactionEntity>> =
        combine(transactions, selectedPeriod, selectedDateMillis) { list, period, dateMillis ->
            filterTransactionsByPeriod(
                transactions = list,
                period = period,
                selectedDateMillis = dateMillis,
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptyList(),
        )

    val periodIncome: StateFlow<Double> = filteredTransactions
        .map { list ->
            list.filter { it.type == TransactionEntity.TYPE_INCOME }
                .sumOf { it.amount }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = 0.0,
        )

    val periodExpense: StateFlow<Double> = filteredTransactions
        .map { list ->
            list.filter { it.type == TransactionEntity.TYPE_EXPENSE }
                .sumOf { it.amount }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = 0.0,
        )

    val periodNetBalance: StateFlow<Double> =
        combine(periodIncome, periodExpense) { income, expense ->
            income - expense
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = 0.0,
        )

    val expenseByCategory: StateFlow<List<CategoryBreakdown>> = filteredTransactions
        .map { list -> computeCategoryBreakdowns(list, TransactionEntity.TYPE_EXPENSE) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptyList(),
        )

    val incomeByCategory: StateFlow<List<CategoryBreakdown>> = filteredTransactions
        .map { list -> computeCategoryBreakdowns(list, TransactionEntity.TYPE_INCOME) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptyList(),
        )

    val totalIncome: StateFlow<Double> = transactions
        .map { list ->
            list.filter { it.type == TransactionEntity.TYPE_INCOME }
                .sumOf { it.amount }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = 0.0,
        )

    val totalExpenses: StateFlow<Double> = transactions
        .map { list ->
            list.filter { it.type == TransactionEntity.TYPE_EXPENSE }
                .sumOf { it.amount }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = 0.0,
        )

    val currentMonthExpenses: StateFlow<Double> = transactions
        .map { list -> computeCurrentMonthExpenses(list) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = 0.0,
        )

    val totalBalance: StateFlow<Double> =
        combine(totalIncome, totalExpenses) { income, expenses ->
            income - expenses
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = 0.0,
        )

    val categoryBreakdowns: StateFlow<List<CategoryBreakdown>> = transactions
        .map { list -> computeCategoryBreakdowns(list, TransactionEntity.TYPE_EXPENSE) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptyList(),
        )

    private val loadedUserPreferences: StateFlow<UserPreferences?> =
        userPreferencesRepository.userPreferencesFlow
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.Eagerly,
                initialValue = null,
            )

    val isPreferencesLoaded: StateFlow<Boolean> = loadedUserPreferences
        .map { it != null }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = false,
        )

    val userPreferences: StateFlow<UserPreferences> = loadedUserPreferences
        .map { it ?: UserPreferences() }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = UserPreferences(),
        )

    val categoryBudgets: StateFlow<Map<String, Double>> = userPreferences
        .map { it.categoryBudgets }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = emptyMap(),
        )

    val totalCategoryBudget: StateFlow<Double> = categoryBudgets
        .map { budgets -> budgets.values.sum() }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = 0.0,
        )

    val effectiveMonthlyBudgetLimit: StateFlow<Double> =
        combine(totalCategoryBudget, userPreferences) { categoryTotal, prefs ->
            if (categoryTotal > 0.0) categoryTotal else prefs.monthlyBudgetLimit
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = UserPreferences.DEFAULT_MONTHLY_BUDGET_LIMIT,
        )

    private val _chatMessages = MutableStateFlow(
        listOf(
            ChatMessage(
                id = "welcome_advisor_msg",
                text = "Hi! I'm your BudgetPulse AI Financial Advisor. " +
                    "Tap a quick-action chip below to share your live budget summary, or type any money question to get personalized tips.",
                isFromUser = false,
            ),
        ),
    )
    val chatMessages: StateFlow<List<ChatMessage>> = _chatMessages.asStateFlow()

    private val _advisorNetworkState = MutableStateFlow<AdvisorNetworkState>(AdvisorNetworkState.Idle)
    val advisorNetworkState: StateFlow<AdvisorNetworkState> = _advisorNetworkState.asStateFlow()

    private var lastAdvisorQuery: PendingAdvisorQuery? = null

    fun sendFinancialQuery(
        userPrompt: String,
        includeUserFinancialData: Boolean,
    ) {
        val trimmedPrompt = userPrompt.trim()
        if (trimmedPrompt.isEmpty() || _advisorNetworkState.value is AdvisorNetworkState.Loading) {
            return
        }

        lastAdvisorQuery = PendingAdvisorQuery(
            userPrompt = trimmedPrompt,
            includeUserFinancialData = includeUserFinancialData,
        )

        viewModelScope.launch {
            val snapshotData = if (includeUserFinancialData) {
                buildCurrentFinancialSnapshot()
            } else {
                null
            }

            val userMessage = ChatMessage(
                id = UUID.randomUUID().toString(),
                text = trimmedPrompt,
                isFromUser = true,
                attachedSummary = snapshotData?.badgeSummary,
            )
            _chatMessages.update { it + userMessage }

            executeAdvisorRequest(
                userPrompt = trimmedPrompt,
                snapshotData = snapshotData,
                includeUserFinancialData = includeUserFinancialData,
            )
        }
    }

    fun retryLastQuery() {
        val pending = lastAdvisorQuery ?: return
        if (_advisorNetworkState.value is AdvisorNetworkState.Loading) {
            return
        }

        viewModelScope.launch {
            val snapshotData = if (pending.includeUserFinancialData) {
                buildCurrentFinancialSnapshot()
            } else {
                null
            }

            executeAdvisorRequest(
                userPrompt = pending.userPrompt,
                snapshotData = snapshotData,
                includeUserFinancialData = pending.includeUserFinancialData,
            )
        }
    }

    private suspend fun executeAdvisorRequest(
        userPrompt: String,
        snapshotData: BuiltFinancialSnapshot?,
        includeUserFinancialData: Boolean = snapshotData != null,
    ) {
        _advisorNetworkState.value = AdvisorNetworkState.Loading
        try {
            val apiKey = userPreferences.value.geminiApiKey
            val reply = aiAdvisorRepository.getFinancialAdvice(
                userPrompt = userPrompt,
                financialContext = snapshotData?.detailedContext,
                apiKey = apiKey,
                financialSnapshot = snapshotData?.snapshot,
            )
            val advisorMessage = ChatMessage(
                id = UUID.randomUUID().toString(),
                text = reply,
                isFromUser = false,
            )
            _chatMessages.update { it + advisorMessage }
            _advisorNetworkState.value = AdvisorNetworkState.Success
            Log.d(
                "BudgetPulse_Weiyang",
                "AI Advisor API -> includeSnapshot=$includeUserFinancialData, status=SUCCESS, replyLength=${reply.length}",
            )
            Log.d(TAG, "AI advisor responded successfully.")
        } catch (cancellationException: CancellationException) {
            throw cancellationException
        } catch (exception: Exception) {
            Log.e(
                "BudgetPulse_Weiyang",
                "AI Advisor API -> includeSnapshot=$includeUserFinancialData, status=ERROR, error=${exception.message}",
                exception,
            )
            Log.e(TAG, "Failed to fetch financial advice from network.", exception)
            _advisorNetworkState.value = AdvisorNetworkState.Error(
                message = mapAdvisorErrorMessage(exception),
            )
        }
    }

    private suspend fun buildCurrentFinancialSnapshot(): BuiltFinancialSnapshot {
        val allTransactions = transactionRepository.getAllTransactions().first()
        val prefs = userPreferences.value
        val currency = prefs.currencySymbol

        val income = allTransactions
            .filter { it.type == TransactionEntity.TYPE_INCOME }
            .sumOf { it.amount }
        val expense = allTransactions
            .filter { it.type == TransactionEntity.TYPE_EXPENSE }
            .sumOf { it.amount }
        val netBalance = income - expense
        val monthlyBudgetLimit = prefs.monthlyBudgetLimit
        val expenseBreakdowns = computeCategoryBreakdowns(
            transactions = allTransactions,
            type = TransactionEntity.TYPE_EXPENSE,
        )

        val snapshot = FinancialSnapshot(
            currencySymbol = currency,
            totalIncome = income,
            totalExpense = expense,
            netBalance = netBalance,
            monthlyBudgetLimit = monthlyBudgetLimit,
            expenseByCategory = expenseBreakdowns.map { it.category to it.amount },
        )

        val detailedContext = buildFinancialContextString(
            currencySymbol = currency,
            totalIncome = income,
            totalExpense = expense,
            netBalance = netBalance,
            monthlyBudgetLimit = monthlyBudgetLimit,
            expenseByCategory = expenseBreakdowns,
        )

        val badgeSummary = "Income: ${formatMoney(income, currency)} • " +
            "Expenses: ${formatMoney(expense, currency)} • " +
            "Balance: ${formatMoney(netBalance, currency)}"

        return BuiltFinancialSnapshot(
            snapshot = snapshot,
            detailedContext = detailedContext,
            badgeSummary = badgeSummary,
        )
    }

    private fun mapAdvisorErrorMessage(exception: Exception): String {
        return when (exception) {
            is UnknownHostException ->
                "No internet connection. Please check your network and tap Retry."
            is SocketTimeoutException ->
                "The advisor request timed out. Please try again."
            is HttpException -> when (exception.code()) {
                400, 401, 403 ->
                    "API key rejected (HTTP ${exception.code()}). Check your Gemini API key or clear it to use the free tip advisor."
                429 ->
                    "Rate limit reached (HTTP 429). Please wait a moment and tap Retry."
                else ->
                    "Server error (HTTP ${exception.code()}). Please try again shortly."
            }
            is IOException ->
                "Network error while contacting the AI advisor. Please check your connection and retry."
            else ->
                exception.localizedMessage?.takeIf { it.isNotBlank() }
                    ?: "Unable to reach the AI Financial Advisor right now. Please try again."
        }
    }

    fun selectAnalyticsPeriod(period: AnalyticsPeriod) {
        if (_selectedPeriod.value != period) {
            _selectedPeriod.value = period
            Log.d(TAG, "Selected analytics period: $period")
        }
    }

    fun navigateAnalyticsPeriod(step: Int) {
        val zoneId = ZoneId.systemDefault()
        val currentLocalDate = Instant.ofEpochMilli(_selectedDateMillis.value)
            .atZone(zoneId)
            .toLocalDate()
        val updatedLocalDate = when (_selectedPeriod.value) {
            AnalyticsPeriod.DAILY -> currentLocalDate.plusDays(step.toLong())
            AnalyticsPeriod.MONTHLY -> currentLocalDate.plusMonths(step.toLong())
            AnalyticsPeriod.YEARLY -> currentLocalDate.plusYears(step.toLong())
        }
        _selectedDateMillis.value = updatedLocalDate
            .atTime(12, 0)
            .atZone(zoneId)
            .toInstant()
            .toEpochMilli()
        Log.d(TAG, "Navigated analytics date (${_selectedPeriod.value}, step=$step) -> $updatedLocalDate")
    }

    fun previousAnalyticsPeriod() = navigateAnalyticsPeriod(-1)

    fun nextAnalyticsPeriod() = navigateAnalyticsPeriod(1)

    fun resetAnalyticsDateToToday() {
        _selectedDateMillis.value = System.currentTimeMillis()
        Log.d(TAG, "Reset analytics date to today")
    }

    fun getTransactionById(id: Int): Flow<TransactionEntity?> =
        transactionRepository.getTransactionById(id)

    fun addTransaction(
        title: String,
        amount: Double,
        type: String,
        category: String,
        dateTimestamp: Long = System.currentTimeMillis(),
        notes: String = "",
    ) {
        viewModelScope.launch {
            val normalizedType = if (type == TransactionEntity.TYPE_INCOME) {
                TransactionEntity.TYPE_INCOME
            } else {
                TransactionEntity.TYPE_EXPENSE
            }
            val tx = TransactionEntity(
                title = title.trim(),
                amount = amount,
                type = normalizedType,
                category = category.trim().ifEmpty { TransactionEntity.CATEGORY_OTHER },
                dateTimestamp = dateTimestamp,
                notes = notes.trim(),
            )
            transactionRepository.insertTransaction(tx)
            Log.d(
                "BudgetPulse_Weiyang",
                "Room DB Save -> title=${tx.title}, type=${tx.type}, category=${tx.category}, amount=${tx.amount}",
            )
            Log.d(TAG, "Inserted transaction: ${tx.title} (${tx.type}, ${tx.amount})")
        }
    }

    fun updateTransaction(transaction: TransactionEntity) {
        viewModelScope.launch {
            val tx = transaction.copy(
                title = transaction.title.trim(),
                category = transaction.category.trim().ifEmpty { TransactionEntity.CATEGORY_OTHER },
                notes = transaction.notes.trim(),
            )
            transactionRepository.updateTransaction(tx)
            Log.d(
                "BudgetPulse_Weiyang",
                "Room DB Save -> title=${tx.title}, type=${tx.type}, category=${tx.category}, amount=${tx.amount}",
            )
            Log.d(TAG, "Updated transaction id=${tx.id}: ${tx.title}")
        }
    }

    fun deleteTransaction(transaction: TransactionEntity) {
        viewModelScope.launch {
            val tx = transaction
            transactionRepository.deleteTransaction(tx)
            Log.d(
                "BudgetPulse_Melvin",
                "Room DB Delete -> id=${tx.id}, title=${tx.title}, amount=${tx.amount}",
            )
            Log.d(TAG, "Deleted transaction id=${tx.id}: ${tx.title}")
        }
    }

    fun setDarkTheme(isDarkTheme: Boolean) {
        viewModelScope.launch {
            userPreferencesRepository.updateDarkTheme(isDarkTheme)
            val currency = userPreferences.value.currencySymbol
            val isDarkMode = isDarkTheme
            Log.d(
                "BudgetPulse_Melvin",
                "Settings Update -> currency=$currency, isDarkMode=$isDarkMode",
            )
            Log.d(TAG, "Updated isDarkTheme=$isDarkTheme")
        }
    }

    fun setUseDynamicColor(useDynamicColor: Boolean) {
        viewModelScope.launch {
            userPreferencesRepository.updateUseDynamicColor(useDynamicColor)
            Log.d(TAG, "Updated useDynamicColor=$useDynamicColor")
        }
    }

    fun setCurrencySymbol(currencySymbol: String) {
        viewModelScope.launch {
            userPreferencesRepository.updateCurrencySymbol(currencySymbol)
            val currency = currencySymbol.trim().ifEmpty { UserPreferences.DEFAULT_CURRENCY_SYMBOL }
            val isDarkMode = userPreferences.value.isDarkTheme
            Log.d(
                "BudgetPulse_Melvin",
                "Settings Update -> currency=$currency, isDarkMode=$isDarkMode",
            )
            Log.d(TAG, "Updated currencySymbol=$currencySymbol")
        }
    }

    fun setMonthlyBudgetLimit(limit: Double) {
        viewModelScope.launch {
            userPreferencesRepository.updateMonthlyBudgetLimit(limit)
            Log.d(TAG, "Updated monthlyBudgetLimit=$limit")
        }
    }

    fun setHasCompletedOnboarding(completed: Boolean) {
        viewModelScope.launch {
            userPreferencesRepository.updateHasCompletedOnboarding(completed)
            Log.d(TAG, "Updated hasCompletedOnboarding=$completed")
        }
    }

    fun setGeminiApiKey(apiKey: String) {
        viewModelScope.launch {
            userPreferencesRepository.updateGeminiApiKey(apiKey)
            Log.d(TAG, "Updated Gemini API key configured=${apiKey.isNotBlank()}")
        }
    }

    fun updateUserName(name: String) {
        viewModelScope.launch {
            val trimmed = name.trim()
            userPreferencesRepository.updateUserName(trimmed)
            Log.d(TAG, "Updated userName configured=${trimmed.isNotEmpty()}")
        }
    }

    fun setCategoryBudget(category: String, limit: Double) {
        viewModelScope.launch {
            userPreferencesRepository.setCategoryBudget(category = category, limit = limit)
            Log.d(TAG, "Set category budget: $category = $limit")
        }
    }

    fun removeCategoryBudget(category: String) {
        viewModelScope.launch {
            userPreferencesRepository.removeCategoryBudget(category = category)
            Log.d(TAG, "Removed category budget: $category")
        }
    }

    private data class BuiltFinancialSnapshot(
        val snapshot: FinancialSnapshot,
        val detailedContext: String,
        val badgeSummary: String,
    )

    companion object {
        private const val TAG = "BudgetViewModel"
        private const val STOP_TIMEOUT_MILLIS = 5_000L

        internal fun buildFinancialContextString(
            currencySymbol: String,
            totalIncome: Double,
            totalExpense: Double,
            netBalance: Double,
            monthlyBudgetLimit: Double,
            expenseByCategory: List<CategoryBreakdown>,
        ): String {
            return buildString {
                appendLine("Total Income: ${formatMoney(totalIncome, currencySymbol)}")
                appendLine("Total Expenses: ${formatMoney(totalExpense, currencySymbol)}")
                appendLine("Net Balance: ${formatMoney(netBalance, currencySymbol)}")
                appendLine("Monthly Budget Limit: ${formatMoney(monthlyBudgetLimit, currencySymbol)}")
                if (expenseByCategory.isNotEmpty()) {
                    appendLine("Expenses by Category:")
                    expenseByCategory.forEach { breakdown ->
                        val percentage = "%.1f".format(Locale.US, breakdown.ratio * 100f)
                        appendLine(
                            "- ${breakdown.category}: ${formatMoney(breakdown.amount, currencySymbol)} ($percentage%)",
                        )
                    }
                } else {
                    appendLine("Expenses by Category: None recorded yet.")
                }
            }.trim()
        }

        private fun formatMoney(amount: Double, currencySymbol: String): String {
            val formatter = NumberFormat.getNumberInstance(Locale.US).apply {
                minimumFractionDigits = 2
                maximumFractionDigits = 2
            }
            val sign = if (amount < 0.0) "-" else ""
            return "$sign$currencySymbol ${formatter.format(abs(amount))}"
        }

        internal fun computeCurrentMonthExpenses(
            transactions: List<TransactionEntity>,
            nowMillis: Long = System.currentTimeMillis(),
        ): Double {
            val currentCal = Calendar.getInstance().apply {
                timeInMillis = nowMillis
            }
            val currentMonth = currentCal.get(Calendar.MONTH)
            val currentYear = currentCal.get(Calendar.YEAR)
            val txCal = Calendar.getInstance()

            return transactions
                .filter { tx ->
                    if (tx.type != TransactionEntity.TYPE_EXPENSE) {
                        false
                    } else {
                        txCal.timeInMillis = tx.dateTimestamp
                        txCal.get(Calendar.MONTH) == currentMonth &&
                            txCal.get(Calendar.YEAR) == currentYear
                    }
                }
                .sumOf { it.amount }
        }

        internal fun filterTransactionsByPeriod(
            transactions: List<TransactionEntity>,
            period: AnalyticsPeriod,
            selectedDateMillis: Long,
            zoneId: ZoneId = ZoneId.systemDefault(),
        ): List<TransactionEntity> {
            val targetDate = Instant.ofEpochMilli(selectedDateMillis)
                .atZone(zoneId)
                .toLocalDate()
            return transactions.filter { transaction ->
                val txDate = Instant.ofEpochMilli(transaction.dateTimestamp)
                    .atZone(zoneId)
                    .toLocalDate()
                when (period) {
                    AnalyticsPeriod.DAILY -> txDate == targetDate
                    AnalyticsPeriod.MONTHLY ->
                        txDate.year == targetDate.year && txDate.month == targetDate.month
                    AnalyticsPeriod.YEARLY -> txDate.year == targetDate.year
                }
            }
        }

        internal fun computeCategoryBreakdowns(
            transactions: List<TransactionEntity>,
            type: String,
        ): List<CategoryBreakdown> {
            val matching = transactions.filter { it.type == type }
            val totalAmount = matching.sumOf { it.amount }
            if (totalAmount <= 0.0) {
                return emptyList()
            }
            return matching
                .groupBy { it.category.trim().ifEmpty { TransactionEntity.CATEGORY_OTHER } }
                .map { (category, categoryTransactions) ->
                    val categorySum = categoryTransactions.sumOf { it.amount }
                    CategoryBreakdown(
                        category = category,
                        amount = categorySum,
                        ratio = (categorySum / totalAmount).toFloat().coerceIn(0f, 1f),
                    )
                }
                .sortedByDescending { it.amount }
        }
        internal fun calculateNetBalance(transactions: List<TransactionEntity>): Double {
            val totalIncome = transactions
                .filter { it.type == TransactionEntity.TYPE_INCOME }
                .sumOf { it.amount }
            val totalExpense = transactions
                .filter { it.type == TransactionEntity.TYPE_EXPENSE }
                .sumOf { it.amount }
            return totalIncome - totalExpense
        }

        internal data class MonthlyBudgetProgress(
            val usagePercentage: Double,
            val remainingBudget: Double,
        )

        internal fun calculateMonthlyBudgetProgress(
            monthlyExpenses: Double,
            monthlyBudgetLimit: Double,
        ): MonthlyBudgetProgress {
            val usagePercentage = if (monthlyBudgetLimit > 0.0) {
                (monthlyExpenses / monthlyBudgetLimit) * 100.0
            } else {
                0.0
            }
            val remainingBudget = monthlyBudgetLimit - monthlyExpenses
            return MonthlyBudgetProgress(
                usagePercentage = usagePercentage,
                remainingBudget = remainingBudget,
            )
        }
    }
}
