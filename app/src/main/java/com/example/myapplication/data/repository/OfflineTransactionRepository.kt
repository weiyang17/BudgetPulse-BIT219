package com.example.myapplication.data.repository

import com.example.myapplication.data.local.TransactionDao
import com.example.myapplication.data.local.TransactionEntity
import kotlinx.coroutines.flow.Flow

class OfflineTransactionRepository(
    private val transactionDao: TransactionDao,
) : TransactionRepository {

    override fun getAllTransactions(): Flow<List<TransactionEntity>> =
        transactionDao.getAllTransactions()

    override fun getTransactionById(id: Int): Flow<TransactionEntity?> =
        transactionDao.getTransactionById(id)

    override suspend fun insertTransaction(transaction: TransactionEntity) =
        transactionDao.insertTransaction(transaction)

    override suspend fun updateTransaction(transaction: TransactionEntity) =
        transactionDao.updateTransaction(transaction)

    override suspend fun deleteTransaction(transaction: TransactionEntity) =
        transactionDao.deleteTransaction(transaction)
}
