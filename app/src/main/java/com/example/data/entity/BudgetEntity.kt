package com.example.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "budgets")
data class BudgetEntity(
    @PrimaryKey val category: String, // "Total", "Food", "Transport", "Shopping", "Entertainment", "Utilities", "Others"
    val limitAmount: Double
)
