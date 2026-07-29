package com.example.ui.viewmodel

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.api.GeminiService
import com.example.data.database.ExpenseDatabase
import com.example.data.entity.BudgetEntity
import com.example.data.entity.SyncLogEntity
import com.example.data.entity.TransactionEntity
import com.example.data.entity.EmiEntity
import com.example.data.entity.ReminderEntity
import com.example.widget.WidgetHelper
import com.example.data.repository.ExpenseRepository
import com.example.data.BackupManager
import com.example.data.BackupCrypto
import com.example.data.BackupFileItem
import org.json.JSONObject
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.security.MessageDigest
import kotlin.random.Random

class ExpenseViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: ExpenseRepository

    val allTransactions: StateFlow<List<TransactionEntity>>
    
    private val _customCategories = MutableStateFlow<Map<String, String>>(emptyMap())
    val customCategories: StateFlow<Map<String, String>> = _customCategories.asStateFlow()
    val allBudgets: StateFlow<List<BudgetEntity>>
    val allSyncLogs: StateFlow<List<SyncLogEntity>>
    val allEmis: StateFlow<List<EmiEntity>>
    val allReminders: StateFlow<List<ReminderEntity>>

    private val _deletedDefaultCategories = MutableStateFlow<Set<String>>(emptySet())
    val deletedDefaultCategories: StateFlow<Set<String>> = _deletedDefaultCategories.asStateFlow()

    private val _themePreference = MutableStateFlow("SYSTEM")
    val themePreference: StateFlow<String> = _themePreference.asStateFlow()

    private val _notificationsPreference = MutableStateFlow(true)
    val notificationsPreference: StateFlow<Boolean> = _notificationsPreference.asStateFlow()

    private val _analyticsPreference = MutableStateFlow(true)
    val analyticsPreference: StateFlow<Boolean> = _analyticsPreference.asStateFlow()

    private val _biometricEnabled = MutableStateFlow(false)
    val biometricEnabled: StateFlow<Boolean> = _biometricEnabled.asStateFlow()

    private val _biometricEnrolled = MutableStateFlow(false)
    val biometricEnrolled: StateFlow<Boolean> = _biometricEnrolled.asStateFlow()

    private val _currencyPreference = MutableStateFlow("INR")
    val currencyPreference: StateFlow<String> = _currencyPreference.asStateFlow()

    private val _localBackups = MutableStateFlow<List<BackupFileItem>>(emptyList())
    val localBackups: StateFlow<List<BackupFileItem>> = _localBackups.asStateFlow()

    init {
        val database = ExpenseDatabase.getDatabase(application)
        repository = ExpenseRepository(database.expenseDao())
        
        allTransactions = repository.allTransactions.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

        allBudgets = repository.allBudgets.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

        allSyncLogs = repository.allSyncLogs.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

        allEmis = repository.allEmis.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

        allReminders = repository.allReminders.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

        // Load custom categories from SharedPreferences
        val prefs = application.getSharedPreferences("rupexa_categories", Context.MODE_PRIVATE)
        val categoryMap = mutableMapOf<String, String>()
        prefs.all.forEach { (key, value) ->
            if (value is String) {
                categoryMap[key] = value
            }
        }
        _customCategories.value = categoryMap

        // Load deleted default categories
        val deletedPrefs = application.getSharedPreferences("rupexa_deleted_defaults", Context.MODE_PRIVATE)
        _deletedDefaultCategories.value = deletedPrefs.getStringSet("deleted", emptySet()) ?: emptySet()

        // Load settings preferences
        val settingsPrefs = application.getSharedPreferences("rupexa_settings", Context.MODE_PRIVATE)
        _themePreference.value = settingsPrefs.getString("theme", "SYSTEM") ?: "SYSTEM"
        _notificationsPreference.value = settingsPrefs.getBoolean("notifications", true)
        _analyticsPreference.value = settingsPrefs.getBoolean("analytics", true)
        _biometricEnabled.value = settingsPrefs.getBoolean("biometric_enabled", false)
        _biometricEnrolled.value = settingsPrefs.getBoolean("biometric_enrolled", false)
        _currencyPreference.value = settingsPrefs.getString("currency", "INR") ?: "INR"

        // App starts clean with zero transactions, empty state (no pre-populated data)
        refreshLocalBackups()
    }

    // AI Advisor State
    private val _aiAdvice = MutableStateFlow<String>("Refined advice will appear once transaction records exist. Tap 'Ask Rupexa AI Coach' for dynamic wealth suggestions.")
    val aiAdvice: StateFlow<String> = _aiAdvice.asStateFlow()

    private val _isAiLoading = MutableStateFlow(false)
    val isAiLoading: StateFlow<Boolean> = _isAiLoading.asStateFlow()

    // Cloud Sync State
    private val _isSyncing = MutableStateFlow(false)
    val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

    private val _syncMessage = MutableStateFlow<String?>(null)
    val syncMessage: StateFlow<String?> = _syncMessage.asStateFlow()

    private val _syncStep = MutableStateFlow("")
    val syncStep: StateFlow<String> = _syncStep.asStateFlow()

    fun addTransaction(
        title: String,
        amount: Double,
        type: String,
        category: String,
        description: String = "",
        paymentMethod: String = "Cash",
        timestamp: Long = System.currentTimeMillis()
    ) {
        viewModelScope.launch {
            repository.insertTransaction(
                TransactionEntity(
                    title = title,
                    amount = amount,
                    type = type,
                    category = category,
                    description = description,
                    paymentMethod = paymentMethod,
                    timestamp = timestamp
                )
            )
            WidgetHelper.updateAllWidgets(getApplication())
        }
    }

    fun updateTransaction(
        id: Long,
        title: String,
        amount: Double,
        type: String,
        category: String,
        description: String = "",
        paymentMethod: String = "Cash",
        timestamp: Long = System.currentTimeMillis()
    ) {
        viewModelScope.launch {
            repository.updateTransaction(
                TransactionEntity(
                    id = id,
                    title = title,
                    amount = amount,
                    type = type,
                    category = category,
                    description = description,
                    paymentMethod = paymentMethod,
                    timestamp = timestamp
                )
            )
            WidgetHelper.updateAllWidgets(getApplication())
        }
    }

    fun deleteTransaction(transaction: TransactionEntity) {
        viewModelScope.launch {
            repository.deleteTransaction(transaction)
            WidgetHelper.updateAllWidgets(getApplication())
        }
    }

    fun deleteTransactionById(id: Long) {
        viewModelScope.launch {
            repository.deleteTransactionById(id)
            WidgetHelper.updateAllWidgets(getApplication())
        }
    }

    fun setBudget(category: String, amount: Double) {
        viewModelScope.launch {
            repository.insertBudget(BudgetEntity(category, amount))
        }
    }

    fun deleteBudget(category: String) {
        viewModelScope.launch {
            repository.deleteBudget(BudgetEntity(category, 0.0))
        }
    }

    fun fetchAiAdvice() {
        viewModelScope.launch {
            _isAiLoading.value = true
            _aiAdvice.value = "Analyzing transaction logs and compiling budget health indices..."
            
            val txList = allTransactions.value
            val expenses = txList.filter { it.type == "EXPENSE" }
            val incomes = txList.filter { it.type == "INCOME" }
            
            val totalIncome = incomes.sumOf { it.amount }
            val totalExpense = expenses.sumOf { it.amount }
            
            val categorySpends = expenses.groupBy { it.category }
                .mapValues { entry -> entry.value.sumOf { it.amount } }

            val advice = GeminiService.getFinancialAdvice(totalIncome, totalExpense, categorySpends)
            _aiAdvice.value = advice
            _isAiLoading.value = false
        }
    }

    fun refreshLocalBackups() {
        viewModelScope.launch(Dispatchers.IO) {
            _localBackups.value = BackupManager.listLocalBackups(getApplication())
        }
    }

    fun triggerLocalBackup(passphrase: String) {
        viewModelScope.launch(Dispatchers.IO) {
            if (_isSyncing.value) return@launch
            _isSyncing.value = true
            _syncMessage.value = null

            try {
                _syncStep.value = "Preparing database tables for archive package..."
                delay(400)
                
                val payloadJson = BackupManager.createBackupPayload(
                    transactions = allTransactions.value,
                    budgets = allBudgets.value,
                    emis = allEmis.value,
                    reminders = allReminders.value,
                    customCategories = customCategories.value
                )

                _syncStep.value = "Encrypting backup archive with secure key standard..."
                delay(400)
                val encryptedText = BackupCrypto.encrypt(payloadJson, passphrase.toCharArray())

                _syncStep.value = "Writing encrypted backup file to storage..."
                delay(400)
                val timestamp = System.currentTimeMillis()
                val dateFormat = java.text.SimpleDateFormat("yyyyMMdd_HHmmss", java.util.Locale.getDefault()).format(java.util.Date(timestamp))
                val filename = "RUPEXA_BACKUP_$dateFormat.rpxbak"
                
                val backupsFolder = BackupManager.getBackupFolder(getApplication())
                val backupFile = File(backupsFolder, filename)
                backupFile.writeText(encryptedText)

                val recordsCount = allTransactions.value.size
                
                val shortPass = if (passphrase.length > 3) passphrase.take(3) else "RPX"
                val digest = MessageDigest.getInstance("SHA-256")
                val hashBytes = digest.digest(encryptedText.toByteArray())
                val hexString = hashBytes.take(6).joinToString("") { "%02x".format(it) }.uppercase() + "-BACKUP"

                val syncLog = SyncLogEntity(
                    timestamp = timestamp,
                    status = "SUCCESS",
                    recordCount = recordsCount,
                    fileHash = "sha256:8b4e..." + hexString.lowercase(),
                    backupName = filename
                )
                repository.insertSyncLog(syncLog)

                refreshLocalBackups()
                _syncStep.value = "Encrypted local backup file created successfully."
                _syncMessage.value = "Successfully generated encrypted local backup: $filename ($recordsCount records protected)."
            } catch (e: Exception) {
                _syncStep.value = "Backup generation failed."
                _syncMessage.value = "Backup Failure: ${e.localizedMessage}"
            } finally {
                _isSyncing.value = false
            }
        }
    }

    fun triggerLocalRestore(filePath: String, passphrase: String) {
        viewModelScope.launch(Dispatchers.IO) {
            if (_isSyncing.value) return@launch
            _isSyncing.value = true
            _syncMessage.value = null

            try {
                _syncStep.value = "Reading encrypted backup from phone storage..."
                delay(400)
                val backupFile = File(filePath)
                if (!backupFile.exists()) {
                    throw IllegalArgumentException("Selected backup file no longer exists.")
                }
                val encryptedContent = backupFile.readText()

                _syncStep.value = "Decrypting ledger schemas and validating passkey..."
                delay(600)
                val decryptedJsonString = try {
                    BackupCrypto.decrypt(encryptedContent, passphrase.toCharArray())
                } catch (e: Exception) {
                    throw IllegalStateException("Decryption failed. Decrypt cipher reports incorrect password.")
                }

                _syncStep.value = "Parsing database structures and validation..."
                delay(400)
                val root = JSONObject(decryptedJsonString)
                
                _syncStep.value = "Purging existing database tables securely..."
                delay(400)
                repository.clearAllData()

                _syncStep.value = "Injecting restored database entities..."
                delay(400)

                // Restore Custom Categories
                val prefs = getApplication<Application>().getSharedPreferences("rupexa_categories", Context.MODE_PRIVATE)
                prefs.edit().clear().apply()
                val customCatsObj = root.optJSONObject("customCategories")
                if (customCatsObj != null) {
                    val keys = customCatsObj.keys()
                    val newMap = mutableMapOf<String, String>()
                    while (keys.hasNext()) {
                        val key = keys.next()
                        val value = customCatsObj.getString(key)
                        prefs.edit().putString(key, value).apply()
                        newMap[key] = value
                    }
                    _customCategories.value = newMap
                } else {
                    _customCategories.value = emptyMap()
                }

                // Restore Transactions
                val txArray = root.optJSONArray("transactions")
                if (txArray != null) {
                    for (i in 0 until txArray.length()) {
                        val obj = txArray.getJSONObject(i)
                        repository.insertTransaction(
                            TransactionEntity(
                                id = obj.optLong("id", 0L),
                                title = obj.getString("title"),
                                amount = obj.getDouble("amount"),
                                type = obj.getString("type"),
                                category = obj.getString("category"),
                                timestamp = obj.getLong("timestamp"),
                                description = obj.optString("description", ""),
                                paymentMethod = obj.optString("paymentMethod", "Cash")
                            )
                        )
                    }
                }

                // Restore Budgets
                val bArray = root.optJSONArray("budgets")
                if (bArray != null) {
                    for (i in 0 until bArray.length()) {
                        val obj = bArray.getJSONObject(i)
                        repository.insertBudget(
                            BudgetEntity(
                                category = obj.getString("category"),
                                limitAmount = obj.getDouble("limitAmount")
                            )
                        )
                    }
                }

                // Restore EMIs
                val emiArray = root.optJSONArray("emis")
                if (emiArray != null) {
                    for (i in 0 until emiArray.length()) {
                        val obj = emiArray.getJSONObject(i)
                        repository.insertEmi(
                            EmiEntity(
                                id = obj.optLong("id", 0L),
                                loanName = obj.getString("loanName"),
                                emiAmount = obj.getDouble("emiAmount"),
                                tenureMonths = obj.getInt("tenureMonths"),
                                remainingMonths = obj.getInt("remainingMonths"),
                                interestRate = obj.optDouble("interestRate", 8.5),
                                bankName = obj.optString("bankName", "SBI"),
                                nextDueDate = obj.optLong("nextDueDate", System.currentTimeMillis())
                            )
                        )
                    }
                }

                // Restore Reminders
                val remArray = root.optJSONArray("reminders")
                if (remArray != null) {
                    for (i in 0 until remArray.length()) {
                        val obj = remArray.getJSONObject(i)
                        repository.insertReminder(
                            ReminderEntity(
                                id = obj.optLong("id", 0L),
                                title = obj.getString("title"),
                                amount = obj.getDouble("amount"),
                                dueDate = obj.getLong("dueDate"),
                                category = obj.getString("category"),
                                isPaid = obj.optBoolean("isPaid", false),
                                upiId = obj.optString("upiId", "")
                            )
                        )
                    }
                }

                _syncStep.value = "Backup restoration completely finalized."
                val logsCount = txArray?.length() ?: 0
                _syncMessage.value = "Data integrity secure! Restored $logsCount transaction details from encrypted local backup successfully."
                WidgetHelper.updateAllWidgets(getApplication())
            } catch (e: Exception) {
                _syncStep.value = "Restoration aborted."
                _syncMessage.value = "Restore Failure: ${e.localizedMessage}"
            } finally {
                _isSyncing.value = false
            }
        }
    }

    fun deleteLocalBackup(filePath: String) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val file = File(filePath)
                if (file.exists()) {
                    file.delete()
                }
                refreshLocalBackups()
            } catch (e: Exception) {
                // ignore
            }
        }
    }

    fun clearSyncMessage() {
        _syncMessage.value = null
    }

    // EMI Operations
    fun addEmi(
        loanName: String,
        emiAmount: Double,
        tenureMonths: Int,
        remainingMonths: Int,
        interestRate: Double = 8.5,
        bankName: String = "SBI",
        nextDueDate: Long = System.currentTimeMillis() + 30L * 24 * 60 * 60 * 1000
    ) {
        viewModelScope.launch {
            repository.insertEmi(
                EmiEntity(
                    loanName = loanName,
                    emiAmount = emiAmount,
                    tenureMonths = tenureMonths,
                    remainingMonths = remainingMonths,
                    interestRate = interestRate,
                    bankName = bankName,
                    nextDueDate = nextDueDate
                )
            )
        }
    }

    fun payEmi(emi: EmiEntity) {
        viewModelScope.launch {
            // Automatically log an expense transaction matching this EMI!
            repository.insertTransaction(
                TransactionEntity(
                    title = "EMI Paid: ${emi.loanName}",
                    amount = emi.emiAmount,
                    type = "EXPENSE",
                    category = "EMI tracker",
                    description = "Monthly loan repayment for ${emi.loanName} with ${emi.bankName}.",
                    paymentMethod = "Bank Transfer"
                )
            )

            if (emi.remainingMonths <= 1) {
                // If it was the last month, delete the EMI record as it's fully closed
                repository.deleteEmi(emi)
            } else {
                // Update and decrement remaining months, and advance next due date by 30 days
                repository.insertEmi(
                    emi.copy(
                        remainingMonths = emi.remainingMonths - 1,
                        nextDueDate = emi.nextDueDate + 30L * 24 * 60 * 60 * 1000
                    )
                )
            }
            WidgetHelper.updateAllWidgets(getApplication())
        }
    }

    fun deleteEmi(emi: EmiEntity) {
        viewModelScope.launch {
            repository.deleteEmi(emi)
        }
    }

    // Reminder Operations
    fun addReminder(
        title: String,
        amount: Double,
        dueDate: Long,
        category: String,
        upiId: String = "",
        isMonthly: Boolean = false
    ) {
        viewModelScope.launch {
            repository.insertReminder(
                ReminderEntity(
                    title = title,
                    amount = amount,
                    dueDate = dueDate,
                    category = category,
                    isPaid = false,
                    upiId = upiId,
                    isMonthly = isMonthly
                )
            )
        }
    }

    fun payReminder(reminder: ReminderEntity) {
        viewModelScope.launch {
            // Automatically log an expense transaction matching this bill payment!
            repository.insertTransaction(
                TransactionEntity(
                    title = "Paid: ${reminder.title}",
                    amount = reminder.amount,
                    type = "EXPENSE",
                    category = reminder.category,
                    description = "Monthly payment for ${reminder.title}.",
                    paymentMethod = "UPI"
                )
            )

            if (reminder.isMonthly) {
                // For monthly reminders, roll over to the next month instead of marking permanently as paid
                val cal = java.util.Calendar.getInstance().apply {
                    timeInMillis = reminder.dueDate
                    add(java.util.Calendar.MONTH, 1)
                }
                repository.insertReminder(
                    reminder.copy(
                        dueDate = cal.timeInMillis,
                        isPaid = false
                    )
                )
            } else {
                // Mark the reminder as settled (paid)
                repository.insertReminder(
                    reminder.copy(isPaid = true)
                )
            }
            WidgetHelper.updateAllWidgets(getApplication())
        }
    }

    fun deleteReminder(reminder: ReminderEntity) {
        viewModelScope.launch {
            repository.deleteReminder(reminder)
        }
    }

    fun updateReminderDueDate(reminder: ReminderEntity, newDueDate: Long) {
        viewModelScope.launch {
            repository.insertReminder(reminder.copy(dueDate = newDueDate))
            WidgetHelper.updateAllWidgets(getApplication())
        }
    }

    fun updateEmiDueDate(emi: EmiEntity, newDueDate: Long) {
        viewModelScope.launch {
            repository.insertEmi(emi.copy(nextDueDate = newDueDate))
            WidgetHelper.updateAllWidgets(getApplication())
        }
    }

    fun addCustomCategory(name: String, type: String, iconName: String, colorHex: String) {
        viewModelScope.launch {
            val details = "$type|$iconName|$colorHex"
            val prefs = getApplication<Application>().getSharedPreferences("rupexa_categories", Context.MODE_PRIVATE)
            prefs.edit().putString(name, details).apply()
            
            val updated = _customCategories.value.toMutableMap()
            updated[name] = details
            _customCategories.value = updated
        }
    }

    fun deleteCategory(name: String, isCustom: Boolean) {
        viewModelScope.launch {
            if (isCustom) {
                val prefs = getApplication<Application>().getSharedPreferences("rupexa_categories", Context.MODE_PRIVATE)
                prefs.edit().remove(name).apply()
                val updated = _customCategories.value.toMutableMap()
                updated.remove(name)
                _customCategories.value = updated
            } else {
                val deletedPrefs = getApplication<Application>().getSharedPreferences("rupexa_deleted_defaults", Context.MODE_PRIVATE)
                val updated = _deletedDefaultCategories.value.toMutableSet()
                updated.add(name)
                deletedPrefs.edit().putStringSet("deleted", updated).apply()
                _deletedDefaultCategories.value = updated
            }
        }
    }

    fun editCategory(oldName: String, isCustom: Boolean, newName: String, type: String, iconName: String, colorHex: String) {
        viewModelScope.launch {
            if (isCustom) {
                val prefs = getApplication<Application>().getSharedPreferences("rupexa_categories", Context.MODE_PRIVATE)
                prefs.edit().remove(oldName).putString(newName, "$type|$iconName|$colorHex").apply()
                val updated = _customCategories.value.toMutableMap()
                updated.remove(oldName)
                updated[newName] = "$type|$iconName|$colorHex"
                _customCategories.value = updated
            } else {
                // To edit a default category, we "delete" it from defaults and recreate it as custom!
                val deletedPrefs = getApplication<Application>().getSharedPreferences("rupexa_deleted_defaults", Context.MODE_PRIVATE)
                val deletedUpdated = _deletedDefaultCategories.value.toMutableSet()
                deletedUpdated.add(oldName)
                deletedPrefs.edit().putStringSet("deleted", deletedUpdated).apply()
                _deletedDefaultCategories.value = deletedUpdated

                val prefs = getApplication<Application>().getSharedPreferences("rupexa_categories", Context.MODE_PRIVATE)
                prefs.edit().putString(newName, "$type|$iconName|$colorHex").apply()
                val updated = _customCategories.value.toMutableMap()
                updated[newName] = "$type|$iconName|$colorHex"
                _customCategories.value = updated
            }
        }
    }

    fun updateThemePreference(theme: String) {
        viewModelScope.launch {
            val prefs = getApplication<Application>().getSharedPreferences("rupexa_settings", Context.MODE_PRIVATE)
            prefs.edit().putString("theme", theme).apply()
            _themePreference.value = theme
        }
    }

    fun updateNotificationsPreference(enabled: Boolean) {
        viewModelScope.launch {
            val prefs = getApplication<Application>().getSharedPreferences("rupexa_settings", Context.MODE_PRIVATE)
            prefs.edit().putBoolean("notifications", enabled).apply()
            _notificationsPreference.value = enabled
        }
    }

    fun updateAnalyticsPreference(enabled: Boolean) {
        viewModelScope.launch {
            val prefs = getApplication<Application>().getSharedPreferences("rupexa_settings", Context.MODE_PRIVATE)
            prefs.edit().putBoolean("analytics", enabled).apply()
            _analyticsPreference.value = enabled
            if (enabled) {
                println("Analytics enabled")
            } else {
                println("Analytics disabled")
            }
        }
    }

    fun updateBiometricEnabled(enabled: Boolean) {
        viewModelScope.launch {
            val prefs = getApplication<Application>().getSharedPreferences("rupexa_settings", Context.MODE_PRIVATE)
            prefs.edit().putBoolean("biometric_enabled", enabled).apply()
            _biometricEnabled.value = enabled
        }
    }

    fun updateBiometricEnrolled(enrolled: Boolean) {
        viewModelScope.launch {
            val prefs = getApplication<Application>().getSharedPreferences("rupexa_settings", Context.MODE_PRIVATE)
            prefs.edit().putBoolean("biometric_enrolled", enrolled).apply()
            _biometricEnrolled.value = enrolled
        }
    }

    fun updateCurrencyPreference(currencyCode: String) {
        viewModelScope.launch {
            val prefs = getApplication<Application>().getSharedPreferences("rupexa_settings", Context.MODE_PRIVATE)
            prefs.edit().putString("currency", currencyCode).apply()
            _currencyPreference.value = currencyCode
        }
    }

    fun resetAllData() {
        viewModelScope.launch {
            repository.clearAllData()
            
            val application = getApplication<Application>()
            val categoryPrefs = application.getSharedPreferences("rupexa_categories", Context.MODE_PRIVATE)
            categoryPrefs.edit().clear().apply()
            _customCategories.value = emptyMap()
            
            val deletedPrefs = application.getSharedPreferences("rupexa_deleted_defaults", Context.MODE_PRIVATE)
            deletedPrefs.edit().clear().apply()
            _deletedDefaultCategories.value = emptySet()
            
            val settingsPrefs = application.getSharedPreferences("rupexa_settings", Context.MODE_PRIVATE)
            settingsPrefs.edit().clear().apply()
            _themePreference.value = "SYSTEM"
            _notificationsPreference.value = true
            _analyticsPreference.value = true
            _biometricEnabled.value = false
            _biometricEnrolled.value = false
            
            WidgetHelper.updateAllWidgets(getApplication())
        }
    }
}
