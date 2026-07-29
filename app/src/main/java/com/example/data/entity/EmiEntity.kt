package com.example.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "emis")
data class EmiEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val loanName: String,               // e.g., "HDFC Home Loan"
    val emiAmount: Double,              // Monthly payment
    val tenureMonths: Int,             // Total months
    val remainingMonths: Int,          // Countdown
    val interestRate: Double = 8.5,     // e.g., 8.5%
    val bankName: String = "SBI",       // SBI, HDFC, ICICI, etc.
    val nextDueDate: Long = System.currentTimeMillis() + 30L * 24 * 60 * 60 * 1000 // 1 month from now
)
