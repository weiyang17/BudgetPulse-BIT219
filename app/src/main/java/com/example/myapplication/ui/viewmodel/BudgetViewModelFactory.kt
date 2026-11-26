package com.example.myapplication.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.myapplication.data.local.UserPreferencesRepository
import com.example.myapplication.data.repository.AiAdvisorRepository
import com.example.myapplication.data.repository.TransactionRepository

class BudgetViewModelFactory(
    private val transactionRepository: TransactionRepository,
    private val userPreferencesRepository: UserPreferencesRepository,
    private val aiAdvisorRepository: AiAdvisorRepository,
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(BudgetViewModel::class.java)) {
            return BudgetViewModel(
                transactionRepository = transactionRepository,
                userPreferencesRepository = userPreferencesRepository,
                aiAdvisorRepository = aiAdvisorRepository,
            ) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
