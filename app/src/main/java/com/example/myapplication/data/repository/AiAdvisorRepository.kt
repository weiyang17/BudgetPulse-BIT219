package com.example.myapplication.data.repository

/**
 * Structured representation of the user's current financial totals from Room and DataStore.
 */
data class FinancialSnapshot(
    val currencySymbol: String,
    val totalIncome: Double,
    val totalExpense: Double,
    val netBalance: Double,
    val monthlyBudgetLimit: Double,
    val expenseByCategory: List<Pair<String, Double>>,
)

/**
 * Repository contract for requesting financial guidance over the network.
 */
interface AiAdvisorRepository {
    suspend fun getFinancialAdvice(
        userPrompt: String,
        financialContext: String? = null,
        apiKey: String = "",
        financialSnapshot: FinancialSnapshot? = null,
    ): String
}
