package com.example.myapplication.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "transactions")
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val title: String,
    val amount: Double,
    val type: String, // "INCOME" or "EXPENSE"
    val category: String,
    val dateTimestamp: Long,
    val notes: String = "",
) {
    val isIncome: Boolean
        get() = type == TYPE_INCOME

    companion object {
        const val TYPE_INCOME = "INCOME"
        const val TYPE_EXPENSE = "EXPENSE"

        const val CATEGORY_OTHER = "Other"
        const val CATEGORY_OTHER_PREFIX = "Other: "

        val INCOME_CATEGORIES = listOf(
            "Salary",
            "Allowance",
            "Freelance",
            "Investment",
            CATEGORY_OTHER,
        )

        val EXPENSE_CATEGORIES = listOf(
            "Food & Dining",
            "Transport",
            "Bills & Utilities",
            "Shopping",
            "Entertainment",
            "Education",
            CATEGORY_OTHER,
        )

        fun categoriesForType(isIncome: Boolean): List<String> =
            if (isIncome) INCOME_CATEGORIES else EXPENSE_CATEGORIES

        fun formatCategoryForStorage(
            selectedCategory: String,
            customCategory: String,
        ): String {
            return if (selectedCategory == CATEGORY_OTHER) {
                val trimmedCustom = customCategory.trim()
                if (trimmedCustom.isNotEmpty()) {
                    "$CATEGORY_OTHER_PREFIX$trimmedCustom"
                } else {
                    CATEGORY_OTHER
                }
            } else {
                selectedCategory.trim().ifEmpty { CATEGORY_OTHER }
            }
        }

        fun parseStoredCategory(
            storedCategory: String,
            isIncome: Boolean,
        ): Pair<String, String> {
            val trimmed = storedCategory.trim()
            val validCategories = categoriesForType(isIncome)
            return when {
                trimmed.startsWith(CATEGORY_OTHER_PREFIX) -> {
                    CATEGORY_OTHER to trimmed.removePrefix(CATEGORY_OTHER_PREFIX).trim()
                }
                trimmed.equals(CATEGORY_OTHER, ignoreCase = true) -> {
                    CATEGORY_OTHER to ""
                }
                trimmed in validCategories -> {
                    trimmed to ""
                }
                trimmed.isEmpty() -> {
                    validCategories.first() to ""
                }
                else -> {
                    CATEGORY_OTHER to trimmed
                }
            }
        }
    }
}
