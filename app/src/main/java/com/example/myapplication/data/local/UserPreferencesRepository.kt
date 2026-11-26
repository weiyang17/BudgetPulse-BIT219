package com.example.myapplication.data.local

import android.content.Context
import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.IOException

val Context.budgetPulseDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "budget_pulse_preferences",
)

data class UserPreferences(
    val isDarkTheme: Boolean = false,
    val useDynamicColor: Boolean = false,
    val currencySymbol: String = DEFAULT_CURRENCY_SYMBOL,
    val monthlyBudgetLimit: Double = DEFAULT_MONTHLY_BUDGET_LIMIT,
    val hasCompletedOnboarding: Boolean = false,
    val geminiApiKey: String = "",
    val userName: String = "",
    val categoryBudgetsJson: String = DEFAULT_CATEGORY_BUDGETS_JSON,
    val categoryBudgets: Map<String, Double> = emptyMap(),
) {
    companion object {
        const val DEFAULT_CURRENCY_SYMBOL = "RM"
        const val DEFAULT_MONTHLY_BUDGET_LIMIT = 2000.0
        const val DEFAULT_CATEGORY_BUDGETS_JSON = "{}"
    }
}

class UserPreferencesRepository(
    private val dataStore: DataStore<Preferences>,
) {
    private object PreferencesKeys {
        val IS_DARK_THEME = booleanPreferencesKey("is_dark_theme")
        val USE_DYNAMIC_COLOR = booleanPreferencesKey("use_dynamic_color")
        val CURRENCY_SYMBOL = stringPreferencesKey("currency_symbol")
        val MONTHLY_BUDGET_LIMIT = doublePreferencesKey("monthly_budget_limit")
        val HAS_COMPLETED_ONBOARDING = booleanPreferencesKey("has_completed_onboarding")
        val GEMINI_API_KEY = stringPreferencesKey("gemini_api_key")
        val USER_NAME = stringPreferencesKey("user_name")
        val CATEGORY_BUDGETS_JSON = stringPreferencesKey("category_budgets_json")
    }

    private val budgetJson = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    private val safePreferencesFlow: Flow<Preferences> = dataStore.data.catch { exception ->
        if (exception is IOException) {
            Log.e(TAG, "Error reading user preferences from DataStore.", exception)
            emit(emptyPreferences())
        } else {
            throw exception
        }
    }

    val isDarkTheme: Flow<Boolean> = safePreferencesFlow.map { preferences ->
        preferences[PreferencesKeys.IS_DARK_THEME] ?: false
    }

    val useDynamicColor: Flow<Boolean> = safePreferencesFlow.map { preferences ->
        preferences[PreferencesKeys.USE_DYNAMIC_COLOR] ?: false
    }

    val currencySymbol: Flow<String> = safePreferencesFlow.map { preferences ->
        preferences[PreferencesKeys.CURRENCY_SYMBOL] ?: UserPreferences.DEFAULT_CURRENCY_SYMBOL
    }

    val monthlyBudgetLimit: Flow<Double> = safePreferencesFlow.map { preferences ->
        preferences[PreferencesKeys.MONTHLY_BUDGET_LIMIT]
            ?: UserPreferences.DEFAULT_MONTHLY_BUDGET_LIMIT
    }

    val hasCompletedOnboarding: Flow<Boolean> = safePreferencesFlow.map { preferences ->
        preferences[PreferencesKeys.HAS_COMPLETED_ONBOARDING] ?: false
    }

    val geminiApiKey: Flow<String> = safePreferencesFlow.map { preferences ->
        preferences[PreferencesKeys.GEMINI_API_KEY] ?: ""
    }

    val userName: Flow<String> = safePreferencesFlow.map { preferences ->
        preferences[PreferencesKeys.USER_NAME] ?: ""
    }

    val categoryBudgetsJson: Flow<String> = safePreferencesFlow.map { preferences ->
        preferences[PreferencesKeys.CATEGORY_BUDGETS_JSON]
            ?: UserPreferences.DEFAULT_CATEGORY_BUDGETS_JSON
    }

    val categoryBudgets: Flow<Map<String, Double>> = categoryBudgetsJson.map { rawJson ->
        decodeCategoryBudgets(rawJson)
    }

    val userPreferencesFlow: Flow<UserPreferences> = safePreferencesFlow.map { preferences ->
        val rawCategoryBudgetsJson = preferences[PreferencesKeys.CATEGORY_BUDGETS_JSON]
            ?: UserPreferences.DEFAULT_CATEGORY_BUDGETS_JSON
        UserPreferences(
            isDarkTheme = preferences[PreferencesKeys.IS_DARK_THEME] ?: false,
            useDynamicColor = preferences[PreferencesKeys.USE_DYNAMIC_COLOR] ?: false,
            currencySymbol = preferences[PreferencesKeys.CURRENCY_SYMBOL]
                ?: UserPreferences.DEFAULT_CURRENCY_SYMBOL,
            monthlyBudgetLimit = preferences[PreferencesKeys.MONTHLY_BUDGET_LIMIT]
                ?: UserPreferences.DEFAULT_MONTHLY_BUDGET_LIMIT,
            hasCompletedOnboarding = preferences[PreferencesKeys.HAS_COMPLETED_ONBOARDING] ?: false,
            geminiApiKey = preferences[PreferencesKeys.GEMINI_API_KEY] ?: "",
            userName = preferences[PreferencesKeys.USER_NAME] ?: "",
            categoryBudgetsJson = rawCategoryBudgetsJson,
            categoryBudgets = decodeCategoryBudgets(rawCategoryBudgetsJson),
        )
    }

    suspend fun updateDarkTheme(isDarkTheme: Boolean) {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.IS_DARK_THEME] = isDarkTheme
        }
    }

    suspend fun updateUseDynamicColor(useDynamicColor: Boolean) {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.USE_DYNAMIC_COLOR] = useDynamicColor
        }
    }

    suspend fun updateCurrencySymbol(currencySymbol: String) {
        val sanitized = currencySymbol.trim().ifEmpty { UserPreferences.DEFAULT_CURRENCY_SYMBOL }
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.CURRENCY_SYMBOL] = sanitized
        }
    }

    suspend fun updateMonthlyBudgetLimit(limit: Double) {
        val sanitized = if (limit > 0.0) limit else UserPreferences.DEFAULT_MONTHLY_BUDGET_LIMIT
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.MONTHLY_BUDGET_LIMIT] = sanitized
        }
    }

    suspend fun updateHasCompletedOnboarding(completed: Boolean) {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.HAS_COMPLETED_ONBOARDING] = completed
        }
    }

    suspend fun updateGeminiApiKey(apiKey: String) {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.GEMINI_API_KEY] = apiKey.trim()
        }
    }

    suspend fun updateUserName(name: String) {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.USER_NAME] = name.trim()
        }
    }

    suspend fun setCategoryBudget(
        category: String,
        limit: Double,
        syncMonthlyLimit: Boolean = true,
    ) {
        val normalizedCategory = category.trim()
        if (normalizedCategory.isEmpty() || limit <= 0.0) {
            return
        }
        dataStore.edit { preferences ->
            val currentMap = decodeCategoryBudgets(
                preferences[PreferencesKeys.CATEGORY_BUDGETS_JSON]
                    ?: UserPreferences.DEFAULT_CATEGORY_BUDGETS_JSON,
            ).toMutableMap()
            currentMap[normalizedCategory] = limit
            preferences[PreferencesKeys.CATEGORY_BUDGETS_JSON] = encodeCategoryBudgets(currentMap)
            if (syncMonthlyLimit && currentMap.isNotEmpty()) {
                preferences[PreferencesKeys.MONTHLY_BUDGET_LIMIT] = currentMap.values.sum()
            }
        }
    }

    suspend fun removeCategoryBudget(
        category: String,
        syncMonthlyLimit: Boolean = true,
    ) {
        val normalizedCategory = category.trim()
        if (normalizedCategory.isEmpty()) {
            return
        }
        dataStore.edit { preferences ->
            val currentMap = decodeCategoryBudgets(
                preferences[PreferencesKeys.CATEGORY_BUDGETS_JSON]
                    ?: UserPreferences.DEFAULT_CATEGORY_BUDGETS_JSON,
            ).toMutableMap()
            currentMap.remove(normalizedCategory)
            preferences[PreferencesKeys.CATEGORY_BUDGETS_JSON] = encodeCategoryBudgets(currentMap)
            if (syncMonthlyLimit && currentMap.isNotEmpty()) {
                preferences[PreferencesKeys.MONTHLY_BUDGET_LIMIT] = currentMap.values.sum()
            }
        }
    }

    private fun decodeCategoryBudgets(rawJson: String): Map<String, Double> {
        if (rawJson.isBlank()) {
            return emptyMap()
        }
        return runCatching {
            budgetJson.decodeFromString<Map<String, Double>>(rawJson)
                .filterValues { it > 0.0 }
        }.onFailure { exception ->
            Log.e(TAG, "Error decoding category_budgets_json from DataStore.", exception)
        }.getOrDefault(emptyMap())
    }

    private fun encodeCategoryBudgets(budgets: Map<String, Double>): String {
        val sanitized = budgets.filterKeys { it.isNotBlank() }.filterValues { it > 0.0 }
        return if (sanitized.isEmpty()) {
            UserPreferences.DEFAULT_CATEGORY_BUDGETS_JSON
        } else {
            budgetJson.encodeToString(sanitized)
        }
    }

    private companion object {
        const val TAG = "UserPreferencesRepo"
    }
}
