package com.example.myapplication.data.repository

import android.util.Log
import com.example.myapplication.data.remote.AiAdvisorApiService
import com.example.myapplication.data.remote.GeminiContent
import com.example.myapplication.data.remote.GeminiPart
import com.example.myapplication.data.remote.GeminiRequest
import retrofit2.HttpException
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max

/**
 * Network-backed [AiAdvisorRepository] that calls the Gemini REST API when an API key is provided,
 * or falls back to the public Advice Slip endpoint combined with topic-aware personal-finance
 * guidance (and optional live financial snapshot analysis).
 */
class NetworkAiAdvisorRepository(
    private val apiService: AiAdvisorApiService,
) : AiAdvisorRepository {

    private enum class AdvisorTopic(val title: String) {
        INVESTING("Investing & Stocks Guidance"),
        DEBT_LOAN("Debt & Loan Repayment Strategy"),
        SAVINGS_EMERGENCY("Savings & Emergency Fund Plan"),
        EXPENSES_BILLS("Expense & Bill Optimization"),
        INCOME_GROWTH("Income & Cash-Flow Strategy"),
        GENERAL("Personal Finance Guidance"),
    }

    override suspend fun getFinancialAdvice(
        userPrompt: String,
        financialContext: String?,
        apiKey: String,
        financialSnapshot: FinancialSnapshot?,
    ): String {
        val trimmedKey = apiKey.trim()
        return if (trimmedKey.isNotEmpty()) {
            requestGeminiAdvice(
                userPrompt = userPrompt,
                financialContext = financialContext,
                apiKey = trimmedKey,
            )
        } else {
            requestFallbackAdvice(
                userPrompt = userPrompt,
                financialContext = financialContext,
                financialSnapshot = financialSnapshot,
            )
        }
    }

    private suspend fun requestGeminiAdvice(
        userPrompt: String,
        financialContext: String?,
        apiKey: String,
    ): String {
        Log.d(TAG, "Sending financial query to Gemini 3.5 Flash endpoint.")
        val combinedPrompt = buildString {
            appendLine(
                "You are BudgetPulse AI, a supportive and practical personal finance advisor. " +
                    "Give concise, actionable advice in clear bullet points tailored to the user's question.",
            )
            if (!financialContext.isNullOrBlank()) {
                appendLine()
                appendLine("User's Current Financial Snapshot:")
                appendLine(financialContext)
            }
            appendLine()
            appendLine("User Question:")
            append(userPrompt.trim())
        }

        val request = GeminiRequest(
            contents = listOf(
                GeminiContent(
                    role = "user",
                    parts = listOf(GeminiPart(text = combinedPrompt)),
                ),
            ),
        )

        val response = try {
            apiService.generateContent(
                apiKey = apiKey,
                request = request,
            )
        } catch (httpException: HttpException) {
            if (httpException.code() == 404) {
                Log.w(
                    TAG,
                    "Primary Gemini model returned HTTP 404; retrying with gemini-3.1-flash-lite.",
                )
                apiService.generateContentFallback(
                    apiKey = apiKey,
                    request = request,
                )
            } else {
                throw httpException
            }
        }

        val reply = response.candidates
            .firstOrNull()
            ?.content
            ?.parts
            ?.mapNotNull { part -> part.text.trim().takeIf { it.isNotEmpty() } }
            ?.joinToString(separator = "\n\n")
            ?.trim()

        if (reply.isNullOrEmpty()) {
            throw IllegalStateException("The AI advisor returned an empty response. Please try again.")
        }

        Log.d(TAG, "Received Gemini advice response (${reply.length} chars).")
        return reply
    }

    private suspend fun requestFallbackAdvice(
        userPrompt: String,
        financialContext: String?,
        financialSnapshot: FinancialSnapshot?,
    ): String {
        Log.d(TAG, "No Gemini API key set; calling public Advice Slip endpoint.")
        val adviceResponse = apiService.getAdvice()
        val liveTip = adviceResponse.slip.advice
            .trim()
            .ifEmpty { "Track every recurring expense regularly to uncover easy monthly savings." }

        Log.d(TAG, "Fetched live advice slip id=${adviceResponse.slip.id}.")

        return buildStructuredFallbackReply(
            userPrompt = userPrompt,
            liveTip = liveTip,
            financialContext = financialContext,
            snapshot = financialSnapshot,
        )
    }

    private fun buildStructuredFallbackReply(
        userPrompt: String,
        liveTip: String,
        financialContext: String?,
        snapshot: FinancialSnapshot?,
    ): String {
        val trimmedPrompt = userPrompt.trim()
        val lowerPrompt = trimmedPrompt.lowercase(Locale.getDefault())
        val topic = detectTopic(lowerPrompt)

        return buildString {
            val headerSuffix = if (snapshot == null && financialContext.isNullOrBlank()) {
                " (Snapshot OFF)"
            } else {
                ""
            }
            appendLine("${topic.title}$headerSuffix")
            appendLine()

            if (snapshot != null) {
                appendSnapshotSummary(snapshot)
                appendLine()
            } else if (!financialContext.isNullOrBlank()) {
                appendLine(financialContext.trim())
                appendLine()
            }

            appendLine("Tailored Guidance:")
            appendTopicGuidance(
                topic = topic,
                trimmedPrompt = trimmedPrompt,
                lowerPrompt = lowerPrompt,
                snapshot = snapshot,
            )

            appendLine()
            appendLine("Live Financial Mindset Tip:")
            appendLine("\"$liveTip\"")
            appendLine()
            append("Hint: Add your free Gemini API key (top-right key icon) for full conversational AI.")
        }
    }

    private fun detectTopic(lowerPrompt: String): AdvisorTopic {
        val investingKeywords = listOf(
            "stock", "stocks", "invest", "investing", "investment", "etf", "etfs",
            "nvidia", "nvda", "share", "shares", "index fund", "portfolio",
            "dividend", "crypto", "bitcoin", "asb", "epf", "kwsp", "market",
        )
        val debtKeywords = listOf(
            "debt", "loan", "loans", "ptptn", "credit card", "credit",
            "mortgage", "installment", "repay", "repayment", "interest rate", "bnpl",
        )
        val savingsKeywords = listOf(
            "emergency", "save", "saving", "savings", "high-yield", "fixed deposit",
            "buffer", "rainy day", "sinking fund",
        )
        val expenseKeywords = listOf(
            "cut", "expense", "expenses", "bill", "bills", "utility", "utilities",
            "subscription", "reduce", "overspend", "spending", "spend", "rent", "groceries",
        )
        val incomeKeywords = listOf(
            "income", "salary", "raise", "freelance", "side hustle", "bonus",
            "earn", "earning", "paycheck", "allowance",
        )

        return when {
            investingKeywords.any { lowerPrompt.contains(it) } -> AdvisorTopic.INVESTING
            debtKeywords.any { lowerPrompt.contains(it) } -> AdvisorTopic.DEBT_LOAN
            expenseKeywords.any { lowerPrompt.contains(it) } -> AdvisorTopic.EXPENSES_BILLS
            savingsKeywords.any { lowerPrompt.contains(it) } -> AdvisorTopic.SAVINGS_EMERGENCY
            incomeKeywords.any { lowerPrompt.contains(it) } -> AdvisorTopic.INCOME_GROWTH
            else -> AdvisorTopic.GENERAL
        }
    }

    private fun StringBuilder.appendSnapshotSummary(snapshot: FinancialSnapshot) {
        val currency = snapshot.currencySymbol
        val budgetUsagePercent = if (snapshot.monthlyBudgetLimit > 0.0) {
            (snapshot.totalExpense / snapshot.monthlyBudgetLimit) * 100.0
        } else {
            0.0
        }
        val remainingBudget = snapshot.monthlyBudgetLimit - snapshot.totalExpense
        val topCategory = snapshot.expenseByCategory.firstOrNull()

        appendLine("Your Current Snapshot:")
        appendLine(
            "• Income vs. Expenses: ${formatAmount(snapshot.totalIncome, currency)} earned vs. " +
                "${formatAmount(snapshot.totalExpense, currency)} spent (Net: ${formatAmount(snapshot.netBalance, currency)}).",
        )
        if (remainingBudget >= 0.0) {
            appendLine(
                "• Monthly Budget: ${"%.0f".format(Locale.US, budgetUsagePercent)}% of " +
                    "${formatAmount(snapshot.monthlyBudgetLimit, currency)} used (${formatAmount(remainingBudget, currency)} remaining).",
            )
        } else {
            appendLine(
                "• Budget Alert: ${formatAmount(abs(remainingBudget), currency)} over your " +
                    "${formatAmount(snapshot.monthlyBudgetLimit, currency)} limit (${"%.0f".format(Locale.US, budgetUsagePercent)}% used).",
            )
        }
        if (topCategory != null && snapshot.totalExpense > 0.0) {
            val topShare = (topCategory.second / snapshot.totalExpense) * 100.0
            appendLine(
                "• Largest Expense: ${topCategory.first} at ${formatAmount(topCategory.second, currency)} " +
                    "(${"%.0f".format(Locale.US, topShare)}% of expenses).",
            )
        }
    }

    private fun StringBuilder.appendTopicGuidance(
        topic: AdvisorTopic,
        trimmedPrompt: String,
        lowerPrompt: String,
        snapshot: FinancialSnapshot?,
    ) {
        when (topic) {
            AdvisorTopic.INVESTING -> {
                val mentionsSingleStock = lowerPrompt.contains("stock") ||
                    lowerPrompt.contains("nvidia") ||
                    lowerPrompt.contains("nvda") ||
                    lowerPrompt.contains("share")
                appendLine("1. Emergency Fund First: Secure 3–6 months of core living expenses in liquid cash before investing in equities or single stocks.")
                if (mentionsSingleStock) {
                    appendLine("2. Watch Single-Stock Concentration: Individual stocks (like high-growth tech/AI names) can swing sharply—cap single-stock positions to a small slice (e.g., 5–10%) of your portfolio and anchor the core in broad, low-cost ETFs/index funds.")
                } else {
                    appendLine("2. Diversify with Low-Cost ETFs: Broad-market index ETFs spread risk across hundreds of companies and keep annual management fees low.")
                }
                appendLine("3. Match Risk Tolerance & Horizon: Only invest funds you will not need for 5+ years, and consider dollar-cost averaging fixed monthly amounts rather than timing the market.")
                if (snapshot != null) {
                    val currency = snapshot.currencySymbol
                    if (snapshot.netBalance > 0.0) {
                        appendLine(
                            "4. Snapshot Check: Your current net surplus is ${formatAmount(snapshot.netBalance, currency)}—confirm your emergency buffer is funded before allocating a portion into investments.",
                        )
                    } else {
                        appendLine(
                            "4. Snapshot Check: With a net balance of ${formatAmount(snapshot.netBalance, currency)}, focus on restoring positive monthly cash flow before taking market risk.",
                        )
                    }
                }
            }

            AdvisorTopic.DEBT_LOAN -> {
                val mentionsPtptn = lowerPrompt.contains("ptptn")
                appendLine("1. Avalanche vs. Snowball Method: Pay minimums on every balance. Use Debt Avalanche (extra payments to the highest interest rate first) to pay the least total interest, or Debt Snowball (smallest balance first) if quick wins help you stay consistent.")
                if (mentionsPtptn) {
                    appendLine("2. PTPTN Repayment Tips: Because PTPTN carries a relatively low administrative rate (Ujrah), clear high-interest credit cards or BNPL balances first. Set up consistent auto-debit/salary deductions and watch for official settlement or lump-sum discount campaigns.")
                } else {
                    appendLine("2. Cut Interest Leakage: Avoid carrying revolving credit card or BNPL balances—even small monthly prepayments directly shrink principal and future interest.")
                }
                appendLine("3. Protect Your Credit Health: Automate minimum due dates so you never trigger late fees or hurt your credit score.")
                if (snapshot != null) {
                    val currency = snapshot.currencySymbol
                    val extraDebtPayment = max(snapshot.netBalance * 0.25, 0.0)
                    if (extraDebtPayment > 0.0) {
                        appendLine(
                            "4. Snapshot Check: Directing ~25% of your current surplus (${formatAmount(extraDebtPayment, currency)}) toward your target loan can accelerate payoff noticeably.",
                        )
                    } else {
                        appendLine(
                            "4. Snapshot Check: Trimming discretionary expenses first will free up dedicated cash for extra principal payments.",
                        )
                    }
                }
            }

            AdvisorTopic.SAVINGS_EMERGENCY -> {
                appendLine("1. Build a Tiered Emergency Fund: Start with a fast 1-month essentials buffer, then grow it toward 3–6 months of core expenses in a separate high-yield savings or cash-management account.")
                appendLine("2. Pay Yourself First: Schedule an automatic transfer on payday before discretionary spending begins so saving never relies on leftover cash.")
                appendLine("3. Use Sinking Funds: Set aside small monthly amounts for predictable non-monthly costs (insurance, car maintenance, annual fees) so they never derail your main savings.")
                if (snapshot != null) {
                    val currency = snapshot.currencySymbol
                    val savingsRate = if (snapshot.totalIncome > 0.0) {
                        (snapshot.netBalance / snapshot.totalIncome) * 100.0
                    } else {
                        0.0
                    }
                    val threeMonthBuffer = snapshot.totalExpense * 3.0
                    appendLine(
                        "4. Snapshot Check: Your current savings rate is ${"%.1f".format(Locale.US, savingsRate)}%. " +
                            if (threeMonthBuffer > 0.0) {
                                "Based on recorded spending, a 3-month emergency fund target is roughly ${formatAmount(threeMonthBuffer, currency)}."
                            } else {
                                "Keep logging monthly expenses to calculate your exact 3–6 month emergency target."
                            },
                    )
                }
            }

            AdvisorTopic.EXPENSES_BILLS -> {
                appendLine("1. Audit Fixed Bills & Subscriptions: Review telco, streaming, cloud, and utility bills—downgrading one unused plan or switching tariffs creates recurring savings every month.")
                appendLine("2. Set Weekly Category Caps: Break variable costs (dining, transport, shopping) into weekly limits rather than one monthly lump sum so overspending is caught early.")
                appendLine("3. Use a 48-Hour Pause Rule: Wait two days before non-essential purchases and compare unit prices on groceries to curb impulse spending.")
                if (snapshot != null) {
                    val currency = snapshot.currencySymbol
                    val topCategory = snapshot.expenseByCategory.firstOrNull()
                    if (topCategory != null) {
                        val fifteenPercentCut = topCategory.second * 0.15
                        appendLine(
                            "4. Snapshot Check: Trimming your top category (${topCategory.first}) by 15% would free up roughly ${formatAmount(fifteenPercentCut, currency)}.",
                        )
                    } else {
                        appendLine("4. Snapshot Check: Record a few everyday expenses so BudgetPulse can pinpoint your biggest cost drivers.")
                    }
                }
            }

            AdvisorTopic.INCOME_GROWTH -> {
                appendLine("1. Guard Against Lifestyle Creep: When your salary, allowance, or side income increases, automatically route at least half of the increase into savings, debt payoff, or investments.")
                appendLine("2. Separate Variable / Freelance Income: Set aside taxes, business tools, and a buffer for slow months before treating side-hustle payouts as spendable cash.")
                appendLine("3. Track Net Hourly Return: Focus extra hours on higher-leverage skills, certifications, or recurring clients rather than low-margin gigs.")
                if (snapshot != null) {
                    val currency = snapshot.currencySymbol
                    val expenseRatio = if (snapshot.totalIncome > 0.0) {
                        (snapshot.totalExpense / snapshot.totalIncome) * 100.0
                    } else {
                        0.0
                    }
                    appendLine(
                        "4. Snapshot Check: Expenses currently represent ${"%.0f".format(Locale.US, expenseRatio)}% of your recorded ${formatAmount(snapshot.totalIncome, currency)} income—keeping this ratio declining builds financial freedom faster.",
                    )
                }
            }

            AdvisorTopic.GENERAL -> {
                appendLine("1. Clarify the Goal & Timeline: For \"$trimmedPrompt\", define whether this decision affects short-term cash flow (<1 year), medium-term plans (1–5 years), or long-term wealth (5+ years).")
                appendLine("2. Check Cash-Flow Impact First: Compare any recurring monthly commitment against your net take-home pay before committing.")
                appendLine("3. Ask by Topic for Deeper Tips: Try mentioning keywords like stocks/ETFs, PTPTN/loans, emergency savings, cutting bills, or growing income—or toggle \"Attach Financial Snapshot: ON\" for personalized totals.")
                if (snapshot != null) {
                    val currency = snapshot.currencySymbol
                    if (snapshot.netBalance >= 0.0) {
                        appendLine(
                            "4. Snapshot Check: You have a positive balance of ${formatAmount(snapshot.netBalance, currency)}—review your Analytics breakdown weekly to keep category spending aligned with your goals.",
                        )
                    } else {
                        appendLine(
                            "4. Snapshot Check: Prioritize closing your ${formatAmount(abs(snapshot.netBalance), currency)} deficit by pausing non-essential purchases this cycle.",
                        )
                    }
                }
            }
        }
    }

    private fun formatAmount(amount: Double, currencySymbol: String): String {
        val formatter = NumberFormat.getNumberInstance(Locale.US).apply {
            minimumFractionDigits = 2
            maximumFractionDigits = 2
        }
        val prefix = if (amount < 0.0) "-" else ""
        return "$prefix$currencySymbol ${formatter.format(abs(amount))}"
    }

    private companion object {
        const val TAG = "NetworkAiAdvisorRepo"
    }
}
