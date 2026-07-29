package com.example.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "reminders")
data class ReminderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,                 // e.g., "LIC Insurance Premium due"
    val amount: Double,                // e.g., 4200.00
    val dueDate: Long,                 // Epoch millisecond timestamp
    val category: String,              // "Insurance", "Health", "Rent", "EMI tracker", "Others"
    val isPaid: Boolean = false,       // Tracks if mark-as-paid is clicked
    val upiId: String = "",            // Indian context UPI payment details
    val isMonthly: Boolean = false     // Repeat monthly on this day of the month
)
