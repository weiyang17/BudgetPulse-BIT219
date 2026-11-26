package com.example.myapplication.di

import android.content.Context
import com.example.myapplication.data.local.BudgetPulseDatabase
import com.example.myapplication.data.local.UserPreferencesRepository
import com.example.myapplication.data.local.budgetPulseDataStore
import com.example.myapplication.data.remote.AiAdvisorApiService
import com.example.myapplication.data.repository.AiAdvisorRepository
import com.example.myapplication.data.repository.NetworkAiAdvisorRepository
import com.example.myapplication.data.repository.OfflineTransactionRepository
import com.example.myapplication.data.repository.TransactionRepository
import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import java.util.concurrent.TimeUnit

interface AppContainer {
    val okHttpClient: OkHttpClient
    val retrofit: Retrofit
    val transactionRepository: TransactionRepository
    val userPreferencesRepository: UserPreferencesRepository
    val aiAdvisorRepository: AiAdvisorRepository
}

class DefaultAppContainer(private val context: Context) : AppContainer {

    private val networkJson: Json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        encodeDefaults = true
        explicitNulls = false
    }

    override val okHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(NETWORK_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .readTimeout(NETWORK_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .writeTimeout(NETWORK_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .build()
    }

    override val retrofit: Retrofit by lazy {
        Retrofit.Builder()
            .baseUrl(GEMINI_BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(
                networkJson.asConverterFactory("application/json".toMediaType()),
            )
            .build()
    }

    private val aiAdvisorApiService: AiAdvisorApiService by lazy {
        retrofit.create(AiAdvisorApiService::class.java)
    }

    override val transactionRepository: TransactionRepository by lazy {
        OfflineTransactionRepository(
            BudgetPulseDatabase.getDatabase(context).transactionDao(),
        )
    }

    override val userPreferencesRepository: UserPreferencesRepository by lazy {
        UserPreferencesRepository(context.budgetPulseDataStore)
    }

    override val aiAdvisorRepository: AiAdvisorRepository by lazy {
        NetworkAiAdvisorRepository(aiAdvisorApiService)
    }

    private companion object {
        const val GEMINI_BASE_URL = "https://generativelanguage.googleapis.com/"
        const val NETWORK_TIMEOUT_SECONDS = 30L
    }
}
