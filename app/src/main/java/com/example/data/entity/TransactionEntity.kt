package com.example.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "transactions")
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val amount: Double,
    val type: String, // "INCOME" or "EXPENSE"
    val category: String, // "Food", "Transport", "Shopping", "Entertainment", "Utilities", "Salary", "Investment", "Others"
    val timestamp: Long = System.currentTimeMillis(),
    val description: String = "",
    val paymentMethod: String = "Cash" // "Cash", "Card", "UPI", "Bank Transfer"
)
