package com.example.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.dao.ExpenseDao
import com.example.data.entity.TransactionEntity
import com.example.data.entity.BudgetEntity
import com.example.data.entity.SyncLogEntity
import com.example.data.entity.EmiEntity
import com.example.data.entity.ReminderEntity

@Database(
    entities = [
        TransactionEntity::class,
        BudgetEntity::class,
        SyncLogEntity::class,
        EmiEntity::class,
        ReminderEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class ExpenseDatabase : RoomDatabase() {
    abstract fun expenseDao(): ExpenseDao

    companion object {
        @Volatile
        private var INSTANCE: ExpenseDatabase? = null

        fun getDatabase(context: Context): ExpenseDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    ExpenseDatabase::class.java,
                    "rupexa_database"
                )
                .fallbackToDestructiveMigration(true)
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
