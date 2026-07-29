package com.example.data.repository

import com.example.data.dao.ExpenseDao
import com.example.data.entity.TransactionEntity
import com.example.data.entity.BudgetEntity
import com.example.data.entity.SyncLogEntity
import com.example.data.entity.EmiEntity
import com.example.data.entity.ReminderEntity
import kotlinx.coroutines.flow.Flow

class ExpenseRepository(private val expenseDao: ExpenseDao) {
    val allTransactions: Flow<List<TransactionEntity>> = expenseDao.getAllTransactions()
    val allBudgets: Flow<List<BudgetEntity>> = expenseDao.getAllBudgets()
    val allSyncLogs: Flow<List<SyncLogEntity>> = expenseDao.getAllSyncLogs()
    
    val allEmis: Flow<List<EmiEntity>> = expenseDao.getAllEmis()
    val allReminders: Flow<List<ReminderEntity>> = expenseDao.getAllReminders()

    fun getTransactionsByCategory(category: String): Flow<List<TransactionEntity>> =
        expenseDao.getTransactionsByCategory(category)

    suspend fun insertTransaction(transaction: TransactionEntity) =
        expenseDao.insertTransaction(transaction)

    suspend fun updateTransaction(transaction: TransactionEntity) =
        expenseDao.updateTransaction(transaction)

    suspend fun deleteTransaction(transaction: TransactionEntity) =
        expenseDao.deleteTransaction(transaction)

    suspend fun deleteTransactionById(id: Long) =
        expenseDao.deleteTransactionById(id)

    suspend fun insertBudget(budget: BudgetEntity) =
        expenseDao.insertBudget(budget)

    suspend fun deleteBudget(budget: BudgetEntity) =
        expenseDao.deleteBudget(budget)

    suspend fun insertSyncLog(syncLog: SyncLogEntity) =
        expenseDao.insertSyncLog(syncLog)

    // EMI mutations
    suspend fun insertEmi(emi: EmiEntity) =
        expenseDao.insertEmi(emi)

    suspend fun deleteEmi(emi: EmiEntity) =
        expenseDao.deleteEmi(emi)

    // Reminder mutations
    suspend fun insertReminder(reminder: ReminderEntity) =
        expenseDao.insertReminder(reminder)

    suspend fun deleteReminder(reminder: ReminderEntity) =
        expenseDao.deleteReminder(reminder)

    suspend fun clearAllData() {
        expenseDao.clearTransactions()
        expenseDao.clearBudgets()
        expenseDao.clearEmis()
        expenseDao.clearReminders()
    }
}
