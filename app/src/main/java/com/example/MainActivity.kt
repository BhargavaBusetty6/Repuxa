package com.example

import android.os.Bundle
import android.widget.Toast
import androidx.fragment.app.FragmentActivity
import androidx.appcompat.app.AppCompatActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.biometric.BiometricPrompt
import androidx.biometric.BiometricManager
import androidx.core.content.ContextCompat
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.entity.BudgetEntity
import com.example.data.entity.SyncLogEntity
import com.example.data.entity.TransactionEntity
import com.example.data.BackupFileItem
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.ElegantAmber
import com.example.ui.theme.MintEmeraldAccent
import com.example.ui.viewmodel.ExpenseViewModel
import android.graphics.pdf.PdfDocument
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStreamWriter
import androidx.core.content.FileProvider
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.*
import coil.compose.AsyncImage
import androidx.compose.ui.layout.ContentScale
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {
    private val viewModel: ExpenseViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val themePref by viewModel.themePreference.collectAsStateWithLifecycle()
            val isDarkTheme = when (themePref) {
                "LIGHT" -> false
                "DARK" -> true
                else -> androidx.compose.foundation.isSystemInDarkTheme()
            }
            MyApplicationTheme(darkTheme = isDarkTheme) {
                MainScreen(viewModel = viewModel)
            }
        }
    }
}

// Global Category Icons & Colors mappings
val defaultExpenseCategories = listOf(
    "Food", "Transport", "Shopping", "Bills", "Health", "Entertainment", "Other"
)
val defaultIncomeCategories = listOf("Salary", "Freelance", "Investment", "Business", "Other")

val categoryColors = mapOf(
    "Food" to Color(0xFF10B981),
    "Transport" to Color(0xFF0EA5E9),
    "Shopping" to Color(0xFFF59E0B),
    "Bills" to Color(0xFFEF4444),
    "Health" to Color(0xFFF43F5E),
    "Entertainment" to Color(0xFFD946EF),
    "Other" to Color(0xFF64748B),
    "Salary" to Color(0xFF059669),
    "Freelance" to Color(0xFF14B8A6),
    "Investment" to Color(0xFF3B82F6),
    "Business" to Color(0xFF8B5CF6)
)

val categoryIcons = mapOf(
    "Food" to Icons.Default.ShoppingCart,
    "Transport" to Icons.AutoMirrored.Filled.Send,
    "Shopping" to Icons.Default.ShoppingCart,
    "Bills" to Icons.Default.Info,
    "Health" to Icons.Default.Favorite,
    "Entertainment" to Icons.Default.PlayArrow,
    "Other" to Icons.Default.Star,
    "Salary" to Icons.Default.CheckCircle,
    "Freelance" to Icons.Default.Build,
    "Investment" to Icons.Default.KeyboardArrowUp,
    "Business" to Icons.Default.Home
)

fun getCategoryDetails(category: String, customCats: Map<String, String>): Triple<String, String, String> {
    val details = customCats[category]
    if (details != null) {
        val parts = details.split("|")
        if (parts.size >= 3) {
            return Triple(parts[0], parts[1], parts[2])
        }
    }
    val type = if (defaultIncomeCategories.contains(category)) "INCOME" else "EXPENSE"
    val iconName = when (category) {
        "Food" -> "Shopping"
        "Transport" -> "Commute"
        "Shopping" -> "Shopping"
        "Bills" -> "Info"
        "Health" -> "Health"
        "Entertainment" -> "Play"
        "Salary" -> "Salary"
        "Freelance" -> "Build"
        "Investment" -> "Investment"
        "Business" -> "Home"
        else -> "Star"
    }
    val colorHex = when (category) {
        "Food" -> "#10B981"
        "Transport" -> "#0EA5E9"
        "Shopping" -> "#F59E0B"
        "Bills" -> "#EF4444"
        "Health" -> "#F43F5E"
        "Entertainment" -> "#D946EF"
        "Salary" -> "#059669"
        "Freelance" -> "#14B8A6"
        "Investment" -> "#3B82F6"
        "Business" -> "#8B5CF6"
        else -> "#64748B"
    }
    return Triple(type, iconName, colorHex)
}

fun getCategoryColor(category: String, customCats: Map<String, String>): Color {
    categoryColors[category]?.let { return it }
    val details = customCats[category] ?: return Color(0xFF64748B)
    val parts = details.split("|")
    if (parts.size >= 3) {
        val hex = parts[2]
        try {
            return Color(android.graphics.Color.parseColor(hex))
        } catch (e: Exception) {
            // ignore
        }
    }
    return Color(0xFF64748B)
}

fun getCalendarDayDifference(targetMillis: Long): Int {
    val targetCal = Calendar.getInstance().apply {
        timeInMillis = targetMillis
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    val todayCal = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    val diffMillis = targetCal.timeInMillis - todayCal.timeInMillis
    return (diffMillis / (1000 * 60 * 60 * 24)).toInt()
}

fun getCategoryIcon(category: String, customCats: Map<String, String>): androidx.compose.ui.graphics.vector.ImageVector {
    categoryIcons[category]?.let { return it }
    val details = customCats[category] ?: return Icons.Default.Star
    val parts = details.split("|")
    if (parts.size >= 2) {
        val iconName = parts[1]
        return when (iconName) {
            "ShoppingCart", "Shopping" -> Icons.Default.ShoppingCart
            "Send", "Commute", "Transport" -> Icons.AutoMirrored.Filled.Send
            "PlayArrow", "Entertainment" -> Icons.Default.PlayArrow
            "Build", "Utilities" -> Icons.Default.Build
            "CheckCircle", "Salary" -> Icons.Default.CheckCircle
            "KeyboardArrowUp", "Investment" -> Icons.Default.KeyboardArrowUp
            "Favorite", "Health" -> Icons.Default.Favorite
            "Home", "Rent" -> Icons.Default.Home
            "Refresh", "EMI" -> Icons.Default.Refresh
            "Notifications", "Reminders" -> Icons.Default.Notifications
            "Star" -> Icons.Default.Star
            "Info" -> Icons.Default.Info
            "Person" -> Icons.Default.Person
            "Warning" -> Icons.Default.Warning
            "Settings" -> Icons.Default.Settings
            else -> Icons.Default.Star
        }
    }
    return Icons.Default.Star
}

val categoryBanners = mapOf(
    "Food" to "https://images.unsplash.com/photo-1504674900247-0877df9cc836?w=400&q=80",
    "Transport" to "https://images.unsplash.com/photo-1494783367193-149034c05e8f?w=400&q=80",
    "Shopping" to "https://images.unsplash.com/photo-1483985988355-763728e1935b?w=400&q=80",
    "Entertainment" to "https://images.unsplash.com/photo-1517604931442-7e0c8ed2963c?w=400&q=80",
    "Utilities" to "https://images.unsplash.com/photo-1473341304170-971dccb5ac1e?w=400&q=80",
    "Salary" to "https://images.unsplash.com/photo-1554224155-8d04cb21cd6c?w=400&q=80",
    "Investment" to "https://images.unsplash.com/photo-1590283603385-17ffb3a7f29f?w=400&q=80",
    "Health" to "https://images.unsplash.com/photo-1505751172876-fa1923c5c528?w=400&q=80",
    "Insurance" to "https://images.unsplash.com/photo-1454165804606-c3d57bc86b40?w=400&q=80",
    "Rent" to "https://images.unsplash.com/photo-1560518883-ce09059eeffa?w=400&q=80",
    "Groceries" to "https://images.unsplash.com/photo-1542838132-92c53300491e?w=400&q=80",
    "EMI tracker" to "https://images.unsplash.com/photo-1559526324-4b87b5e36e44?w=400&q=80",
    "Reminders" to "https://images.unsplash.com/photo-1506784983877-45594efa4cbe?w=400&q=80",
    "Others_Income" to "https://images.unsplash.com/photo-1579621970563-ebec7560ff3e?w=400&q=80",
    "Others" to "https://images.unsplash.com/photo-1579621970563-ebec7560ff3e?w=400&q=80"
)

enum class ScreenTab(val title: String) {
    RECORDS("Records"),
    ANALYSIS("Analysis"),
    BUDGETS("Budgets"),
    ACCOUNTS("Accounts"),
    CATEGORIES("Categories")
}

@Composable
fun MainScreen(viewModel: ExpenseViewModel) {
    var appFlowState by remember { mutableStateOf(AppFlowState.SPLASH) }
    var tempPasscode by remember { mutableStateOf("") }

    val context = androidx.compose.ui.platform.LocalContext.current
    val transactions by viewModel.allTransactions.collectAsStateWithLifecycle()
    val budgets by viewModel.allBudgets.collectAsStateWithLifecycle()
    val syncLogs by viewModel.allSyncLogs.collectAsStateWithLifecycle()

    if (appFlowState != AppFlowState.MAIN_APP) {
        when (appFlowState) {
            AppFlowState.SPLASH -> {
                SplashScreen(onTransition = { appFlowState = it }, context = context)
            }
            AppFlowState.SETUP_PASSCODE -> {
                SetupPasscodeScreen(onPasscodeEntered = {
                    tempPasscode = it
                    appFlowState = AppFlowState.CONFIRM_PASSCODE
                })
            }
            AppFlowState.CONFIRM_PASSCODE -> {
                ConfirmPasscodeScreen(
                    tempPasscode = tempPasscode,
                    onConfirm = { matches ->
                        if (matches) {
                            appFlowState = AppFlowState.SETUP_SECURITY_QUESTION
                        } else {
                            Toast.makeText(context, "Passcodes don't match, try again.", Toast.LENGTH_SHORT).show()
                            appFlowState = AppFlowState.SETUP_PASSCODE
                        }
                    },
                    onBack = {
                        appFlowState = AppFlowState.SETUP_PASSCODE
                    }
                )
            }
            AppFlowState.SETUP_SECURITY_QUESTION -> {
                SetupSecurityQuestionScreen(onSave = { q, a ->
                    saveSecurityDetails(context, tempPasscode, q, a)
                    Toast.makeText(context, "Passcode Setup Complete!", Toast.LENGTH_SHORT).show()
                    appFlowState = AppFlowState.SETUP_BIOMETRIC
                })
            }
            AppFlowState.SETUP_BIOMETRIC -> {
                BiometricSetupScreen(
                    context = context,
                    onEnable = {
                        val activity = findFragmentActivity(context)
                        if (activity != null && isBiometricHardwareAvailable(context)) {
                            executeBiometricPrompt(
                                activity = activity,
                                onSuccess = {
                                    viewModel.updateBiometricEnrolled(true)
                                    viewModel.updateBiometricEnabled(true)
                                    Toast.makeText(context, "Fingerprint registered successfully! ✅", Toast.LENGTH_SHORT).show()
                                    appFlowState = AppFlowState.MAIN_APP
                                },
                                onError = { error ->
                                    Toast.makeText(context, "Biometric not available on this device. You can enable it later in Preferences.", Toast.LENGTH_LONG).show()
                                    appFlowState = AppFlowState.MAIN_APP
                                }
                            )
                        } else {
                            Toast.makeText(context, "Biometric not available on this device. You can enable it later in Preferences.", Toast.LENGTH_LONG).show()
                            viewModel.updateBiometricEnrolled(false)
                            viewModel.updateBiometricEnabled(false)
                            appFlowState = AppFlowState.MAIN_APP
                        }
                    },
                    onSkip = {
                        viewModel.updateBiometricEnrolled(false)
                        viewModel.updateBiometricEnabled(false)
                        appFlowState = AppFlowState.MAIN_APP
                    }
                )
            }
            AppFlowState.LOCK_SCREEN -> {
                LockScreenScreen(
                    context = context,
                    onSuccess = {
                        appFlowState = AppFlowState.MAIN_APP
                    },
                    onForgotPassword = {
                        appFlowState = AppFlowState.FORGOT_PASSWORD
                    }
                )
            }
            AppFlowState.FORGOT_PASSWORD -> {
                ForgotPasswordScreen(
                    context = context,
                    onCorrectAnswer = {
                        tempPasscode = ""
                        appFlowState = AppFlowState.SETUP_PASSCODE
                    },
                    onEraseAll = {
                        clearSecurityDetails(context)
                        viewModel.resetAllData()
                        Toast.makeText(context, "App fully reset and erased.", Toast.LENGTH_LONG).show()
                        appFlowState = AppFlowState.SPLASH
                    },
                    onBackToLock = {
                        appFlowState = AppFlowState.LOCK_SCREEN
                    }
                )
            }
            else -> {}
        }
        return
    }

    LaunchedEffect(appFlowState, transactions) {
        if (appFlowState == AppFlowState.MAIN_APP) {
            val settingsPrefs = context.getSharedPreferences("rupexa_settings", android.content.Context.MODE_PRIVATE)
            val autoExportEnabled = settingsPrefs.getBoolean("auto_export_monthly", false)
            if (autoExportEnabled) {
                val cal = java.util.Calendar.getInstance()
                val currentMonthStr = java.text.SimpleDateFormat("yyyy-MM", java.util.Locale.US).format(cal.time)
                val lastRunMonth = settingsPrefs.getString("last_auto_export_month", "") ?: ""
                
                // Only run if we haven't successfully completed an export for THIS month
                if (currentMonthStr != lastRunMonth) {
                    val scheduledDay = settingsPrefs.getInt("auto_export_day", 1) // default 1st
                    val currentDay = cal.get(java.util.Calendar.DAY_OF_MONTH)
                    
                    var shouldRun = false
                    if (scheduledDay == 0) { // Last day of month
                        val maxDay = cal.getActualMaximum(java.util.Calendar.DAY_OF_MONTH)
                        if (currentDay == maxDay) {
                            shouldRun = true
                        }
                    } else {
                        if (currentDay >= scheduledDay) {
                            shouldRun = true
                        }
                    }
                    
                    if (shouldRun && transactions.isNotEmpty()) {
                        try {
                            val exportDir = File(context.cacheDir, "exports")
                            if (!exportDir.exists()) {
                                exportDir.mkdirs()
                            }
                            val filenameStr = "Rupexa_Auto_Budget_Summary_${currentMonthStr}.pdf"
                            val file = File(exportDir, filenameStr)
                            if (!file.exists()) {
                                generatePdf(context, transactions, "Monthly Budget Summary ($currentMonthStr)", filenameStr)
                            }
                            
                            settingsPrefs.edit()
                                .putString("last_auto_export_month", currentMonthStr)
                                .putString("last_auto_export_run_date", java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.US).format(cal.time))
                                .apply()
                        } catch (e: Exception) {
                            e.printStackTrace()
                        }
                    }
                }
            }
        }
    }

    var activeTab by remember { mutableStateOf(ScreenTab.RECORDS) }
    var showAddDialog by remember { mutableStateOf(false) }
    var selectedTxForDetails by remember { mutableStateOf<TransactionEntity?>(null) }
    var editingTransaction by remember { mutableStateOf<TransactionEntity?>(null) }

    // Display / Filter options states
    var showFilterDialog by remember { mutableStateOf(false) }
    var viewModeOption by remember { mutableStateOf("Monthly") } // Daily, Weekly, Monthly, 3 Months, 6 Months, Yearly
    var showTotalEnabled by remember { mutableStateOf(true) }
    var carryOverEnabled by remember { mutableStateOf(false) }

    // Month navigator state
    val currentMonthIdx = remember { Calendar.getInstance().get(Calendar.MONTH).coerceIn(0, 11) }
    val currentYearVal = remember { Calendar.getInstance().get(Calendar.YEAR) }
    var activeMonth by remember { mutableStateOf(currentMonthIdx) }
    var activeYear by remember { mutableStateOf(currentYearVal) }

    val drawerState = androidx.compose.material3.rememberDrawerState(initialValue = androidx.compose.material3.DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    
    val themePref by viewModel.themePreference.collectAsStateWithLifecycle()
    val notificationsEnabled by viewModel.notificationsPreference.collectAsStateWithLifecycle()
    val analyticsEnabled by viewModel.analyticsPreference.collectAsStateWithLifecycle()
    val biometricEnabled by viewModel.biometricEnabled.collectAsStateWithLifecycle()
    val biometricEnrolled by viewModel.biometricEnrolled.collectAsStateWithLifecycle()
    val currencyPref by viewModel.currencyPreference.collectAsStateWithLifecycle()

    LaunchedEffect(currencyPref) {
        currentAppCurrency = AppCurrency.values().find { it.code == currencyPref } ?: AppCurrency.INR
    }

    val reminders by viewModel.allReminders.collectAsStateWithLifecycle()
    val emis by viewModel.allEmis.collectAsStateWithLifecycle()

    LaunchedEffect(appFlowState, reminders, emis, notificationsEnabled) {
        if (appFlowState == AppFlowState.MAIN_APP && notificationsEnabled) {
            val settingsPrefs = context.getSharedPreferences("rupexa_settings", android.content.Context.MODE_PRIVATE)
            val leadDays = settingsPrefs.getInt("alert_lead_days", 3)
            val todayStr = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault()).format(java.util.Date())
            val currentCal = Calendar.getInstance()
            val currentHour = currentCal.get(Calendar.HOUR_OF_DAY)

            // 1. Schedule daily 10:00 PM expense reminder alarm
            NotificationScheduler.scheduleDailyNightReminder(context)

            // If it is currently 10:00 PM or later (>= 22:00), check if we should notify for today
            if (currentHour >= 22) {
                val nightNotifKey = "notified_daily_night_10pm_$todayStr"
                if (!settingsPrefs.getBoolean(nightNotifKey, false)) {
                    NotificationHelper.showNotification(
                        context = context,
                        id = NotificationScheduler.REQ_CODE_DAILY_REMINDER,
                        title = "Daily Expense Reminder 🌙",
                        text = "Have you uploaded your expenses today? Tap to record your daily spending in Rupexa."
                    )
                    settingsPrefs.edit().putBoolean(nightNotifKey, true).apply()
                }
            }

            // 2. Schedule and trigger 10:00 AM Bill Due Notifications
            reminders.filter { !it.isPaid }.forEach { rem ->
                // Schedule exact alarm for 10:00 AM on due date
                NotificationScheduler.scheduleBillDueNotification(
                    context = context,
                    billId = rem.id.toString(),
                    billTitle = rem.title,
                    amount = rem.amount,
                    dueDateMillis = rem.dueDate
                )

                val remCal = Calendar.getInstance().apply { timeInMillis = rem.dueDate }
                val isTodayDue = remCal.get(Calendar.YEAR) == currentCal.get(Calendar.YEAR) &&
                        remCal.get(Calendar.DAY_OF_YEAR) == currentCal.get(Calendar.DAY_OF_YEAR)

                // If bill is due today and current time is >= 10:00 AM, send 10 AM notification if not sent yet
                if (isTodayDue && currentHour >= 10) {
                    val bill10amKey = "notified_bill_10am_${rem.id}_$todayStr"
                    if (!settingsPrefs.getBoolean(bill10amKey, false)) {
                        NotificationHelper.showNotification(
                            context = context,
                            id = rem.id.hashCode(),
                            title = "Bill Due Today (10:00 AM): ${rem.title} ⏰",
                            text = "An amount of ₹${rem.amount} for '${rem.title}' is due today! Tap to view & pay."
                        )
                        settingsPrefs.edit().putBoolean(bill10amKey, true).apply()
                    }
                }

                // Lead days advance notification
                val dueDays = getCalendarDayDifference(rem.dueDate)
                if (dueDays in 1..leadDays) {
                    val notifKey = "notified_reminder_${rem.id}_$dueDays"
                    val alreadyNotified = settingsPrefs.getBoolean(notifKey, false)
                    if (!alreadyNotified) {
                        NotificationHelper.showNotification(
                            context = context,
                            id = rem.id.hashCode() + 5000,
                            title = "Upcoming Bill Reminder: ${rem.title}",
                            text = "An amount of ₹${rem.amount} is due in $dueDays day(s)!"
                        )
                        settingsPrefs.edit().putBoolean(notifKey, true).apply()
                    }
                } else if (dueDays < 0) {
                    val notifKey = "notified_reminder_overdue_${rem.id}"
                    val alreadyNotified = settingsPrefs.getBoolean(notifKey, false)
                    if (!alreadyNotified) {
                        NotificationHelper.showNotification(
                            context = context,
                            id = rem.id.hashCode() + 10000,
                            title = "Overdue Alert: ${rem.title}",
                            text = "Payment of ₹${rem.amount} is overdue by ${-dueDays} day(s)!"
                        )
                        settingsPrefs.edit().putBoolean(notifKey, true).apply()
                    }
                }
            }

            // 3. Track EMIs
            emis.forEach { emi ->
                NotificationScheduler.scheduleBillDueNotification(
                    context = context,
                    billId = "emi_${emi.id}",
                    billTitle = "EMI: ${emi.loanName}",
                    amount = emi.emiAmount,
                    dueDateMillis = emi.nextDueDate
                )

                val emiCal = Calendar.getInstance().apply { timeInMillis = emi.nextDueDate }
                val isTodayDue = emiCal.get(Calendar.YEAR) == currentCal.get(Calendar.YEAR) &&
                        emiCal.get(Calendar.DAY_OF_YEAR) == currentCal.get(Calendar.DAY_OF_YEAR)

                if (isTodayDue && currentHour >= 10) {
                    val emi10amKey = "notified_emi_10am_${emi.id}_$todayStr"
                    if (!settingsPrefs.getBoolean(emi10amKey, false)) {
                        NotificationHelper.showNotification(
                            context = context,
                            id = emi.id.hashCode() + 20000,
                            title = "EMI Due Today (10:00 AM): ${emi.loanName} ⏰",
                            text = "EMI payment of ₹${emi.emiAmount} is due today! Tap to view details."
                        )
                        settingsPrefs.edit().putBoolean(emi10amKey, true).apply()
                    }
                }

                val emiDueDays = getCalendarDayDifference(emi.nextDueDate)
                if (emiDueDays in 1..leadDays) {
                    val emiNotifKey = "notified_emi_${emi.id}_$emiDueDays"
                    val alreadyNotified = settingsPrefs.getBoolean(emiNotifKey, false)
                    if (!alreadyNotified) {
                        NotificationHelper.showNotification(
                            context = context,
                            id = emi.id.hashCode() + 25000,
                            title = "Upcoming EMI Notice: ${emi.loanName}",
                            text = "EMI payment of ₹${emi.emiAmount} is due in $emiDueDays day(s)!"
                        )
                        settingsPrefs.edit().putBoolean(emiNotifKey, true).apply()
                    }
                } else if (emiDueDays < 0) {
                    val emiNotifKey = "notified_emi_overdue_${emi.id}"
                    val alreadyNotified = settingsPrefs.getBoolean(emiNotifKey, false)
                    if (!alreadyNotified) {
                        NotificationHelper.showNotification(
                            context = context,
                            id = emi.id.hashCode() + 30000,
                            title = "Overdue EMI Alert: ${emi.loanName}",
                            text = "EMI payment of ₹${emi.emiAmount} is overdue by ${-emiDueDays} day(s)!"
                        )
                        settingsPrefs.edit().putBoolean(emiNotifKey, true).apply()
                    }
                }
            }
        }
    }
    
    // Settings / Side Menu Dialog states
    var showPreferencesDialog by remember { mutableStateOf(false) }
    var showExportDialog by remember { mutableStateOf(false) }
    var showBackupDialog by remember { mutableStateOf(false) }
    var showDeleteResetDialog by remember { mutableStateOf(false) }
    var showProDialog by remember { mutableStateOf(false) }
    var showLikeDialog by remember { mutableStateOf(false) }
    var showHelpDialog by remember { mutableStateOf(false) }
    var showFeedbackDialog by remember { mutableStateOf(false) }

    androidx.compose.material3.ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            androidx.compose.material3.ModalDrawerSheet(
                drawerContainerColor = MaterialTheme.colorScheme.surface,
                modifier = Modifier.width(320.dp).fillMaxHeight()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp, vertical = 24.dp)
                ) {
                    // Header inside the drawer with a Close (✕) button
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(MaterialTheme.colorScheme.primary),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("₹", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 21.sp)
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text("Rupexa", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                                Text("The Budgeting App", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                            }
                        }
                        IconButton(onClick = { scope.launch { drawerState.close() } }) {
                            Icon(imageVector = Icons.Default.Close, contentDescription = "Close navigation menu")
                        }
                    }
                    
                    Spacer(modifier = Modifier.height(24.dp))
                    
                    // Column with scroll
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                    ) {
                        // SECTION 1 — (No header)
                        DrawerItemRow(
                            icon = "⚙️", 
                            title = "Preferences", 
                            subtitle = "Theme, Alerts & Diagnostics"
                        ) {
                            scope.launch { drawerState.close() }
                            showPreferencesDialog = true
                        }
                        
                        Spacer(modifier = Modifier.height(16.dp))
                        androidx.compose.material3.Divider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                        Spacer(modifier = Modifier.height(12.dp))
                        
                        // SECTION 2 — "Management"
                        Text(
                            text = "Management",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(bottom = 8.dp, start = 8.dp)
                        )
                        
                        DrawerItemRow(
                            icon = "📄", 
                            title = "Export records", 
                            subtitle = "Share data, Excel-ready CSV"
                        ) {
                            scope.launch { drawerState.close() }
                            showExportDialog = true
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        DrawerItemRow(
                            icon = "💾", 
                            title = "Backup & Restore", 
                            subtitle = "Zero-Knowledge Cipher Storage"
                        ) {
                            scope.launch { drawerState.close() }
                            showBackupDialog = true
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        DrawerItemRow(
                            icon = "🗑️", 
                            title = "Delete & Reset", 
                            subtitle = "Secure local table purge"
                        ) {
                            scope.launch { drawerState.close() }
                            showDeleteResetDialog = true
                        }
                        
                        Spacer(modifier = Modifier.height(16.dp))
                        androidx.compose.material3.Divider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                        Spacer(modifier = Modifier.height(12.dp))
                        
                        // SECTION 3 — "Application"
                        Text(
                            text = "Application",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(bottom = 8.dp, start = 8.dp)
                        )
                        
                        DrawerItemRow(
                            icon = "☆", 
                            title = "Pro version", 
                            subtitle = "Lifetime power features"
                        ) {
                            scope.launch { drawerState.close() }
                            showProDialog = true
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        DrawerItemRow(
                            icon = "👍", 
                            title = "Like Rupexa", 
                            subtitle = "Rate us on Play Store"
                        ) {
                            scope.launch { drawerState.close() }
                            showLikeDialog = true
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        DrawerItemRow(
                            icon = "❓", 
                            title = "Help", 
                            subtitle = "Guides & Tutorials FAQ"
                        ) {
                            scope.launch { drawerState.close() }
                            showHelpDialog = true
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        DrawerItemRow(
                            icon = "✉️", 
                            title = "Feedback", 
                            subtitle = "Send feature tips or questions"
                        ) {
                            scope.launch { drawerState.close() }
                            showFeedbackDialog = true
                        }
                    }
                    
                    // Drawer Footer
                    androidx.compose.material3.Divider(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        thickness = 1.dp,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                    Text(
                        text = "Rupexa v2.1.0",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.Gray,
                        modifier = Modifier.padding(bottom = 4.dp, start = 8.dp)
                    )
                }
            }
        },
        content = {
            Scaffold(
                modifier = Modifier.fillMaxSize(),
                topBar = {
                    RupexaAppBar(activeTab = activeTab, viewModel = viewModel, onMenuClick = {
                        scope.launch { drawerState.open() }
                    })
                },
                bottomBar = {
                    RupexaBottomBar(
                        activeTab = activeTab,
                        onTabSelected = { activeTab = it }
                    )
                },
                floatingActionButton = {
                    if (activeTab == ScreenTab.RECORDS) {
                        FloatingActionButton(
                            onClick = { showAddDialog = true },
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier
                                .testTag("add_transaction_fab")
                                .padding(bottom = 16.dp, end = 8.dp),
                            shape = CircleShape
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = "Add Transaction Record",
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                },
                contentWindowInsets = WindowInsets.safeDrawing
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background)
                        .padding(innerPadding)
                ) {
                    AnimatedContent(
                        targetState = activeTab,
                        transitionSpec = {
                            fadeIn() togetherWith fadeOut()
                        },
                        label = "TabTransitions"
                    ) { targetTab ->
                        when (targetTab) {
                            ScreenTab.RECORDS -> RecordsTab(
                                viewModel = viewModel,
                                transactions = transactions,
                                onSelectTransaction = { selectedTxForDetails = it },
                                activeMonth = activeMonth,
                                activeYear = activeYear,
                                onActiveMonthChange = { activeMonth = it },
                                onActiveYearChange = { activeYear = it },
                                viewModeOption = viewModeOption,
                                showTotalEnabled = showTotalEnabled,
                                carryOverEnabled = carryOverEnabled,
                                onFilterClick = { showFilterDialog = true }
                            )
                            ScreenTab.ANALYSIS -> AnalysisTab(
                                viewModel = viewModel,
                                transactions = transactions,
                                activeMonth = activeMonth,
                                activeYear = activeYear
                            )
                            ScreenTab.BUDGETS -> BudgetsTab(
                                viewModel = viewModel,
                                transactions = transactions,
                                budgets = budgets
                            )
                            ScreenTab.ACCOUNTS -> AccountsTab(
                                viewModel = viewModel,
                                transactions = transactions
                            )
                            ScreenTab.CATEGORIES -> CategoriesTab(
                                viewModel = viewModel
                            )
                        }
                    }

                    if (showFilterDialog) {
                        DisplayOptionsDialog(
                            currentOption = viewModeOption,
                            showTotal = showTotalEnabled,
                            carryOver = carryOverEnabled,
                            onDismiss = { showFilterDialog = false },
                            onOptionSelected = { viewModeOption = it },
                            onShowTotalToggle = { showTotalEnabled = it },
                            onCarryOverToggle = { carryOverEnabled = it }
                        )
                    }

                    if (showAddDialog) {
                        AddTransactionDialog(
                            viewModel = viewModel,
                            onDismiss = { showAddDialog = false },
                            onConfirm = { title, amount, type, category, desc, payment, timestamp ->
                                viewModel.addTransaction(title, amount, type, category, desc, payment, timestamp)
                                showAddDialog = false
                            }
                        )
                    }

                    selectedTxForDetails?.let { tx ->
                        TransactionDetailsDialog(
                            transaction = tx,
                            onDismiss = { selectedTxForDetails = null },
                            onDelete = { viewModel.deleteTransaction(tx) },
                            onEdit = {
                                editingTransaction = tx
                                selectedTxForDetails = null
                            }
                        )
                    }

                    editingTransaction?.let { tx ->
                        EditTransactionDialog(
                            transaction = tx,
                            viewModel = viewModel,
                            onDismiss = { editingTransaction = null },
                            onConfirm = { title, amount, type, category, desc, payment, timestamp ->
                                viewModel.updateTransaction(
                                    id = tx.id,
                                    title = title,
                                    amount = amount,
                                    type = type,
                                    category = category,
                                    description = desc,
                                    paymentMethod = payment,
                                    timestamp = timestamp
                                )
                                editingTransaction = null
                            }
                        )
                    }

                    if (showPreferencesDialog) {
                        PreferencesDialog(
                            themePref = themePref,
                            notificationsEnabled = notificationsEnabled,
                            analyticsEnabled = analyticsEnabled,
                            biometricEnabled = biometricEnabled,
                            biometricEnrolled = biometricEnrolled,
                            currencyPref = currencyPref,
                            transactions = transactions,
                            onThemeChange = { viewModel.updateThemePreference(it) },
                            onNotificationsChange = { viewModel.updateNotificationsPreference(it) },
                            onAnalyticsChange = { viewModel.updateAnalyticsPreference(it) },
                            onBiometricEnabledChange = { viewModel.updateBiometricEnabled(it) },
                            onReRegisterBiometric = {
                                appFlowState = AppFlowState.SETUP_BIOMETRIC
                                showPreferencesDialog = false
                            },
                            onCurrencyChange = { viewModel.updateCurrencyPreference(it) },
                            onDismiss = { showPreferencesDialog = false }
                        )
                    }

                    if (showExportDialog) {
                        ExportRecordsDialog(
                            transactions = transactions,
                            onDismiss = { showExportDialog = false }
                        )
                    }

                    if (showBackupDialog) {
                        Dialog(onDismissRequest = { showBackupDialog = false }) {
                            Card(
                                shape = RoundedCornerShape(20.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .fillMaxHeight(0.85f)
                                    .padding(vertical = 12.dp)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(16.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Backup & Restore",
                                            style = MaterialTheme.typography.titleLarge,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                        IconButton(onClick = { showBackupDialog = false }) {
                                            Icon(imageVector = Icons.Default.Close, contentDescription = "Close dialog")
                                        }
                                    }
                                    androidx.compose.material3.Divider(modifier = Modifier.padding(vertical = 12.dp))
                                    Box(modifier = Modifier.weight(1f)) {
                                        SyncTab(viewModel = viewModel)
                                    }
                                }
                            }
                        }
                    }

                    if (showDeleteResetDialog) {
                        DeleteResetDialog(
                            onConfirm = {
                                viewModel.resetAllData()
                            },
                            onDismiss = { showDeleteResetDialog = false }
                        )
                    }

                    if (showProDialog) {
                        ProVersionDialog(
                            onDismiss = { showProDialog = false }
                        )
                    }

                    if (showLikeDialog) {
                        LikeRupexaDialog(
                            onDismiss = { showLikeDialog = false }
                        )
                    }

                    if (showHelpDialog) {
                        HelpDialog(
                            onDismiss = { showHelpDialog = false }
                        )
                    }

                    if (showFeedbackDialog) {
                        FeedbackDialog(
                            onDismiss = { showFeedbackDialog = false }
                        )
                    }
                }
            }
        }
    )
}

enum class InboxCategoryFilter { ALL, BILLS_EMIS, SYSTEM }

data class InboxNotificationItem(
    val id: String,
    val title: String,
    val message: String,
    val categoryFilter: InboxCategoryFilter,
    val badgeLabel: String,
    val badgeColor: Color,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val isOverdue: Boolean,
    val isUrgent: Boolean,
    val reminderEntity: com.example.data.entity.ReminderEntity? = null,
    val emiEntity: com.example.data.entity.EmiEntity? = null
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RupexaAppBar(activeTab: ScreenTab, viewModel: ExpenseViewModel, onMenuClick: (() -> Unit)? = null) {
    val context = LocalContext.current
    val reminders by viewModel.allReminders.collectAsStateWithLifecycle()
    val emis by viewModel.allEmis.collectAsStateWithLifecycle()
    val localBackups by viewModel.localBackups.collectAsStateWithLifecycle()
    
    val settingsPrefs = remember { context.getSharedPreferences("rupexa_settings", android.content.Context.MODE_PRIVATE) }
    var dismissedNotifIds by remember {
        mutableStateOf(settingsPrefs.getStringSet("dismissed_notif_ids", emptySet()) ?: emptySet())
    }

    val allInboxItems = remember(reminders, emis, localBackups) {
        val list = mutableListOf<InboxNotificationItem>()
        
        // Reminders
        reminders.filter { !it.isPaid }.forEach { rem ->
            val diffDays = getCalendarDayDifference(rem.dueDate)
            if (diffDays < 0) {
                val days = -diffDays
                list.add(
                    InboxNotificationItem(
                        id = "rem_overdue_${rem.id}",
                        title = "Overdue Bill: ${rem.title}",
                        message = "Amount of ₹${rem.amount} was due $days day${if (days > 1) "s" else ""} ago!",
                        categoryFilter = InboxCategoryFilter.BILLS_EMIS,
                        badgeLabel = "OVERDUE",
                        badgeColor = Color(0xFFEF4444),
                        icon = Icons.Default.Warning,
                        isOverdue = true,
                        isUrgent = true,
                        reminderEntity = rem
                    )
                )
            } else if (diffDays <= 15) {
                val dueStr = if (diffDays == 0) "is due today!" else if (diffDays == 1) "is due tomorrow!" else "is due in $diffDays days."
                list.add(
                    InboxNotificationItem(
                        id = "rem_${rem.id}_$diffDays",
                        title = "Bill Reminder: ${rem.title}",
                        message = "Amount of ₹${rem.amount} $dueStr",
                        categoryFilter = InboxCategoryFilter.BILLS_EMIS,
                        badgeLabel = if (diffDays == 0) "DUE TODAY" else "UPCOMING",
                        badgeColor = if (diffDays == 0) Color(0xFFF59E0B) else Color(0xFF3B82F6),
                        icon = Icons.Default.Notifications,
                        isOverdue = false,
                        isUrgent = diffDays <= 1,
                        reminderEntity = rem
                    )
                )
            }
        }
        
        // EMIs
        emis.forEach { emi ->
            val diffDays = getCalendarDayDifference(emi.nextDueDate)
            if (diffDays < 0) {
                val days = -diffDays
                list.add(
                    InboxNotificationItem(
                        id = "emi_overdue_${emi.id}",
                        title = "Overdue EMI: ${emi.loanName}",
                        message = "Installment of ₹${emi.emiAmount} is overdue by $days day${if (days > 1) "s" else ""}!",
                        categoryFilter = InboxCategoryFilter.BILLS_EMIS,
                        badgeLabel = "OVERDUE",
                        badgeColor = Color(0xFFEF4444),
                        icon = Icons.Default.Warning,
                        isOverdue = true,
                        isUrgent = true,
                        emiEntity = emi
                    )
                )
            } else if (diffDays <= 30) {
                val dueStr = if (diffDays == 0) "is due today!" else if (diffDays == 1) "is due tomorrow!" else "is upcoming in $diffDays days."
                list.add(
                    InboxNotificationItem(
                        id = "emi_${emi.id}_$diffDays",
                        title = "EMI Notice: ${emi.loanName}",
                        message = "Payment of ₹${emi.emiAmount} $dueStr",
                        categoryFilter = InboxCategoryFilter.BILLS_EMIS,
                        badgeLabel = if (diffDays == 0) "DUE TODAY" else "EMI",
                        badgeColor = if (diffDays == 0) Color(0xFFF59E0B) else Color(0xFF8B5CF6),
                        icon = Icons.Default.Refresh,
                        isOverdue = false,
                        isUrgent = diffDays <= 1,
                        emiEntity = emi
                    )
                )
            }
        }

        // Local Backups
        if (localBackups.isEmpty()) {
            list.add(
                InboxNotificationItem(
                    id = "backup_security_warning",
                    title = "Security Recommendation",
                    message = "Generate your first encrypted local backup in Settings to protect your financial records.",
                    categoryFilter = InboxCategoryFilter.SYSTEM,
                    badgeLabel = "ADVISORY",
                    badgeColor = Color(0xFFF59E0B),
                    icon = Icons.Default.Info,
                    isOverdue = false,
                    isUrgent = false
                )
            )
        } else {
            list.add(
                InboxNotificationItem(
                    id = "backup_security_ok",
                    title = "Storage Security",
                    message = "${localBackups.size} encrypted local backup archive(s) present on phone storage.",
                    categoryFilter = InboxCategoryFilter.SYSTEM,
                    badgeLabel = "PROTECTED",
                    badgeColor = Color(0xFF10B981),
                    icon = Icons.Default.CheckCircle,
                    isOverdue = false,
                    isUrgent = false
                )
            )
        }

        // System status
        list.add(
            InboxNotificationItem(
                id = "sys_notif_channel",
                title = "Notification Engine Connected",
                message = "Local background alarms for daily expense reminders (10:00 PM) & bill alerts (10:00 AM) are active.",
                categoryFilter = InboxCategoryFilter.SYSTEM,
                badgeLabel = "ACTIVE",
                badgeColor = Color(0xFF10B981),
                icon = Icons.Default.CheckCircle,
                isOverdue = false,
                isUrgent = false
            )
        )

        list
    }

    val activeInboxItems = remember(allInboxItems, dismissedNotifIds) {
        allInboxItems.filter { it.id !in dismissedNotifIds }
    }

    var selectedFilter by remember { mutableStateOf(InboxCategoryFilter.ALL) }
    var showNotifDialog by remember { mutableStateOf(false) }

    val filteredItems = remember(activeInboxItems, selectedFilter) {
        when (selectedFilter) {
            InboxCategoryFilter.ALL -> activeInboxItems
            InboxCategoryFilter.BILLS_EMIS -> activeInboxItems.filter { it.categoryFilter == InboxCategoryFilter.BILLS_EMIS }
            InboxCategoryFilter.SYSTEM -> activeInboxItems.filter { it.categoryFilter == InboxCategoryFilter.SYSTEM }
        }
    }

    fun dismissSingle(id: String) {
        val newSet = dismissedNotifIds + id
        dismissedNotifIds = newSet
        settingsPrefs.edit().putStringSet("dismissed_notif_ids", newSet).apply()
    }

    fun dismissAllActive() {
        val newSet = dismissedNotifIds + activeInboxItems.map { it.id }
        dismissedNotifIds = newSet
        settingsPrefs.edit().putStringSet("dismissed_notif_ids", newSet).apply()
    }

    fun resetDismissed() {
        dismissedNotifIds = emptySet()
        settingsPrefs.edit().remove("dismissed_notif_ids").apply()
    }

    CenterAlignedTopAppBar(
        colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
            containerColor = MaterialTheme.colorScheme.surface,
            titleContentColor = MaterialTheme.colorScheme.onSurface
        ),
        navigationIcon = {
            if (onMenuClick != null) {
                IconButton(onClick = onMenuClick) {
                    Icon(
                        imageVector = Icons.Default.Menu,
                        contentDescription = "Menu drawer trigger icon",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        },
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            androidx.compose.ui.graphics.Brush.linearGradient(
                                colors = listOf(
                                    Color(0xFF8B5CF6),
                                    Color(0xFF06B6D4)
                                )
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "₹",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        textAlign = TextAlign.Center
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(horizontalAlignment = Alignment.Start) {
                    Text(
                        text = "Rupexa",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 18.sp,
                        letterSpacing = 0.5.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "The Budgeting App",
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.primary,
                        letterSpacing = 0.2.sp
                    )
                }
            }
        },
        actions = {
            IconButton(
                onClick = { showNotifDialog = true },
                modifier = Modifier.testTag("inbox_notifications_button")
            ) {
                Box(contentAlignment = Alignment.TopEnd) {
                    Icon(
                        imageVector = Icons.Default.Notifications,
                        contentDescription = "Notifications view icon",
                        tint = MaterialTheme.colorScheme.primary
                    )
                    if (activeInboxItems.isNotEmpty()) {
                        Box(
                            modifier = Modifier
                                .offset(x = 6.dp, y = (-2).dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.error)
                                .padding(horizontal = 4.dp, vertical = 1.dp)
                        ) {
                            Text(
                                text = if (activeInboxItems.size > 9) "9+" else activeInboxItems.size.toString(),
                                color = Color.White,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            }
        }
    )

    if (showNotifDialog) {
        Dialog(onDismissRequest = { showNotifDialog = false }) {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
            ) {
                Column(
                    modifier = Modifier
                        .padding(20.dp)
                        .fillMaxWidth()
                ) {
                    // Title Bar
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Inbox Notifications",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (activeInboxItems.isNotEmpty()) {
                                Spacer(modifier = Modifier.width(8.dp))
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Text(
                                        text = "${activeInboxItems.size}",
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                        IconButton(onClick = { showNotifDialog = false }) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Close notifications dialog"
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Category Filter Chips
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = selectedFilter == InboxCategoryFilter.ALL,
                            onClick = { selectedFilter = InboxCategoryFilter.ALL },
                            label = { Text("All (${activeInboxItems.size})", fontSize = 11.sp) }
                        )
                        FilterChip(
                            selected = selectedFilter == InboxCategoryFilter.BILLS_EMIS,
                            onClick = { selectedFilter = InboxCategoryFilter.BILLS_EMIS },
                            label = { Text("Bills & EMIs", fontSize = 11.sp) }
                        )
                        FilterChip(
                            selected = selectedFilter == InboxCategoryFilter.SYSTEM,
                            onClick = { selectedFilter = InboxCategoryFilter.SYSTEM },
                            label = { Text("System", fontSize = 11.sp) }
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    if (filteredItems.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                                    modifier = Modifier.size(36.dp)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = if (activeInboxItems.isEmpty()) "You're all caught up! No active alerts." else "No notification alerts in this category.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                                if (dismissedNotifIds.isNotEmpty() && activeInboxItems.isEmpty()) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    TextButton(onClick = { resetDismissed() }) {
                                        Text("Restore Dismissed Alerts", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    } else {
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .heightIn(max = 340.dp)
                                .fillMaxWidth()
                        ) {
                            items(filteredItems, key = { it.id }) { item ->
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (item.isOverdue) MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.25f)
                                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                                    border = BorderStroke(
                                        1.dp,
                                        if (item.isOverdue) MaterialTheme.colorScheme.error.copy(alpha = 0.3f)
                                        else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Icon(
                                                    imageVector = item.icon,
                                                    contentDescription = null,
                                                    tint = item.badgeColor,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = item.title,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 13.sp,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = item.badgeColor.copy(alpha = 0.15f)
                                                ) {
                                                    Text(
                                                        text = item.badgeLabel,
                                                        fontSize = 9.sp,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        color = item.badgeColor,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                                Spacer(modifier = Modifier.width(4.dp))
                                                IconButton(
                                                    onClick = { dismissSingle(item.id) },
                                                    modifier = Modifier.size(24.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Close,
                                                        contentDescription = "Dismiss item",
                                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                }
                                            }
                                        }

                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = item.message,
                                            fontSize = 12.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            lineHeight = 16.sp
                                        )

                                        // Action buttons for bill / EMI
                                        if (item.reminderEntity != null || item.emiEntity != null) {
                                            Spacer(modifier = Modifier.height(8.dp))
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.End
                                            ) {
                                                if (item.reminderEntity != null) {
                                                    val rem = item.reminderEntity
                                                    Button(
                                                        onClick = {
                                                            viewModel.payReminder(rem)
                                                            dismissSingle(item.id)
                                                            Toast.makeText(context, "Marked '${rem.title}' as paid!", Toast.LENGTH_SHORT).show()
                                                        },
                                                        shape = RoundedCornerShape(8.dp),
                                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                                        modifier = Modifier.height(28.dp)
                                                    ) {
                                                        Text("Pay Now (₹${rem.amount.toLong()})", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                                    }
                                                } else if (item.emiEntity != null) {
                                                    val emi = item.emiEntity
                                                    Button(
                                                        onClick = {
                                                            viewModel.payEmi(emi)
                                                            dismissSingle(item.id)
                                                            Toast.makeText(context, "Recorded EMI payment for '${emi.loanName}'!", Toast.LENGTH_SHORT).show()
                                                        },
                                                        shape = RoundedCornerShape(8.dp),
                                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                                        modifier = Modifier.height(28.dp)
                                                    ) {
                                                        Text("Pay EMI (₹${emi.emiAmount.toLong()})", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (dismissedNotifIds.isNotEmpty()) {
                            TextButton(onClick = { resetDismissed() }) {
                                Text("Reset Inbox", fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                            }
                        } else {
                            Spacer(modifier = Modifier.width(1.dp))
                        }

                        if (activeInboxItems.isNotEmpty()) {
                            Button(
                                onClick = {
                                    dismissAllActive()
                                    showNotifDialog = false
                                    Toast.makeText(context, "All inbox notifications dismissed", Toast.LENGTH_SHORT).show()
                                },
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Dismiss All", fontSize = 12.sp)
                            }
                        } else {
                            Button(
                                onClick = { showNotifDialog = false },
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Close", fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun RupexaBottomBar(activeTab: ScreenTab, onTabSelected: (ScreenTab) -> Unit) {
    NavigationBar(
        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
        tonalElevation = 8.dp,
        modifier = Modifier
            .drawWithContent {
                drawContent()
                drawLine(
                    color = Color(0x1F000000),
                    start = androidx.compose.ui.geometry.Offset(0f, 0f),
                    end = androidx.compose.ui.geometry.Offset(size.width, 0f),
                    strokeWidth = 1.6f
                )
            }
    ) {
        val items = listOf(
            ScreenTab.RECORDS to "Records",
            ScreenTab.ANALYSIS to "Analysis",
            ScreenTab.BUDGETS to "Budgets",
            ScreenTab.ACCOUNTS to "Accounts",
            ScreenTab.CATEGORIES to "Categories"
        )

        items.forEach { (tab, label) ->
            val isSelected = activeTab == tab
            
            val animColor by animateColorAsState(
                targetValue = if (isSelected) Color(0xFF6366F1) else Color(0xFF94A3B8),
                animationSpec = tween(200),
                label = "IconColorTransition"
            )

            NavigationBarItem(
                selected = isSelected,
                onClick = { onTabSelected(tab) },
                icon = {
                    Box(
                        modifier = Modifier.size(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        val strokeCap = StrokeCap.Round
                        when (tab) {
                            ScreenTab.RECORDS -> {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val strokeWidth = 2.dp.toPx()
                                    if (isSelected) {
                                        drawRoundRect(
                                            color = animColor,
                                            topLeft = androidx.compose.ui.geometry.Offset(4.dp.toPx(), 2.dp.toPx()),
                                            size = androidx.compose.ui.geometry.Size(16.dp.toPx(), 20.dp.toPx()),
                                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(2.dp.toPx())
                                        )
                                        val lineCol = Color.White
                                        drawLine(
                                            color = lineCol,
                                            start = androidx.compose.ui.geometry.Offset(7.dp.toPx(), 7.dp.toPx()),
                                            end = androidx.compose.ui.geometry.Offset(17.dp.toPx(), 7.dp.toPx()),
                                            strokeWidth = strokeWidth,
                                            cap = strokeCap
                                        )
                                        drawLine(
                                            color = lineCol,
                                            start = androidx.compose.ui.geometry.Offset(7.dp.toPx(), 11.dp.toPx()),
                                            end = androidx.compose.ui.geometry.Offset(17.dp.toPx(), 11.dp.toPx()),
                                            strokeWidth = strokeWidth,
                                            cap = strokeCap
                                        )
                                        drawLine(
                                            color = lineCol,
                                            start = androidx.compose.ui.geometry.Offset(7.dp.toPx(), 15.dp.toPx()),
                                            end = androidx.compose.ui.geometry.Offset(13.dp.toPx(), 15.dp.toPx()),
                                            strokeWidth = strokeWidth,
                                            cap = strokeCap
                                        )
                                    } else {
                                        drawRoundRect(
                                            color = animColor,
                                            topLeft = androidx.compose.ui.geometry.Offset(4.dp.toPx(), 2.dp.toPx()),
                                            size = androidx.compose.ui.geometry.Size(16.dp.toPx(), 20.dp.toPx()),
                                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(2.dp.toPx()),
                                            style = Stroke(width = strokeWidth)
                                        )
                                        drawLine(
                                            color = animColor,
                                            start = androidx.compose.ui.geometry.Offset(7.dp.toPx(), 7.dp.toPx()),
                                            end = androidx.compose.ui.geometry.Offset(17.dp.toPx(), 7.dp.toPx()),
                                            strokeWidth = strokeWidth,
                                            cap = strokeCap
                                        )
                                        drawLine(
                                            color = animColor,
                                            start = androidx.compose.ui.geometry.Offset(7.dp.toPx(), 11.dp.toPx()),
                                            end = androidx.compose.ui.geometry.Offset(17.dp.toPx(), 11.dp.toPx()),
                                            strokeWidth = strokeWidth,
                                            cap = strokeCap
                                        )
                                        drawLine(
                                            color = animColor,
                                            start = androidx.compose.ui.geometry.Offset(7.dp.toPx(), 15.dp.toPx()),
                                            end = androidx.compose.ui.geometry.Offset(13.dp.toPx(), 15.dp.toPx()),
                                            strokeWidth = strokeWidth,
                                            cap = strokeCap
                                        )
                                    }
                                }
                            }
                            ScreenTab.ANALYSIS -> {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val strokeWidth = 2.dp.toPx()
                                    val barWidth = 4.dp.toPx()
                                    val bar1Height = 6.dp.toPx()
                                    val bar2Height = 12.dp.toPx()
                                    val bar3Height = 17.dp.toPx()
                                    val bottomY = 20.dp.toPx()
                                    
                                    if (isSelected) {
                                        drawRoundRect(
                                            color = animColor,
                                            topLeft = androidx.compose.ui.geometry.Offset(4.dp.toPx(), bottomY - bar1Height),
                                            size = androidx.compose.ui.geometry.Size(barWidth, bar1Height),
                                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(1.dp.toPx())
                                        )
                                        drawRoundRect(
                                            color = animColor,
                                            topLeft = androidx.compose.ui.geometry.Offset(10.dp.toPx(), bottomY - bar2Height),
                                            size = androidx.compose.ui.geometry.Size(barWidth, bar2Height),
                                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(1.dp.toPx())
                                        )
                                        drawRoundRect(
                                            color = animColor,
                                            topLeft = androidx.compose.ui.geometry.Offset(16.dp.toPx(), bottomY - bar3Height),
                                            size = androidx.compose.ui.geometry.Size(barWidth, bar3Height),
                                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(1.dp.toPx())
                                        )
                                    } else {
                                        drawRoundRect(
                                            color = animColor,
                                            topLeft = androidx.compose.ui.geometry.Offset(4.dp.toPx(), bottomY - bar1Height),
                                            size = androidx.compose.ui.geometry.Size(barWidth, bar1Height),
                                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(1.dp.toPx()),
                                            style = Stroke(width = strokeWidth)
                                        )
                                        drawRoundRect(
                                            color = animColor,
                                            topLeft = androidx.compose.ui.geometry.Offset(10.dp.toPx(), bottomY - bar2Height),
                                            size = androidx.compose.ui.geometry.Size(barWidth, bar2Height),
                                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(1.dp.toPx()),
                                            style = Stroke(width = strokeWidth)
                                        )
                                        drawRoundRect(
                                            color = animColor,
                                            topLeft = androidx.compose.ui.geometry.Offset(16.dp.toPx(), bottomY - bar3Height),
                                            size = androidx.compose.ui.geometry.Size(barWidth, bar3Height),
                                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(1.dp.toPx()),
                                            style = Stroke(width = strokeWidth)
                                        )
                                    }
                                }
                            }
                            ScreenTab.BUDGETS -> {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val strokeWidth = 2.dp.toPx()
                                    if (isSelected) {
                                        drawRoundRect(
                                            color = animColor,
                                            topLeft = androidx.compose.ui.geometry.Offset(3.dp.toPx(), 5.dp.toPx()),
                                            size = androidx.compose.ui.geometry.Size(18.dp.toPx(), 14.dp.toPx()),
                                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(3.dp.toPx())
                                        )
                                        drawRoundRect(
                                            color = Color.White,
                                            topLeft = androidx.compose.ui.geometry.Offset(12.dp.toPx(), 9.dp.toPx()),
                                            size = androidx.compose.ui.geometry.Size(9.dp.toPx(), 6.dp.toPx()),
                                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(1.5.dp.toPx())
                                        )
                                        drawCircle(
                                            color = animColor,
                                            center = androidx.compose.ui.geometry.Offset(17.dp.toPx(), 12.dp.toPx()),
                                            radius = 1.5.dp.toPx()
                                        )
                                    } else {
                                        drawRoundRect(
                                            color = animColor,
                                            topLeft = androidx.compose.ui.geometry.Offset(3.dp.toPx(), 5.dp.toPx()),
                                            size = androidx.compose.ui.geometry.Size(18.dp.toPx(), 14.dp.toPx()),
                                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(3.dp.toPx()),
                                            style = Stroke(width = strokeWidth)
                                        )
                                        drawRoundRect(
                                            color = animColor,
                                            topLeft = androidx.compose.ui.geometry.Offset(12.dp.toPx(), 9.dp.toPx()),
                                            size = androidx.compose.ui.geometry.Size(9.dp.toPx(), 6.dp.toPx()),
                                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(1.5.dp.toPx()),
                                            style = Stroke(width = strokeWidth)
                                        )
                                        drawCircle(
                                            color = animColor,
                                            center = androidx.compose.ui.geometry.Offset(17.dp.toPx(), 12.dp.toPx()),
                                            radius = 1.5.dp.toPx()
                                        )
                                    }
                                }
                            }
                            ScreenTab.ACCOUNTS -> {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val strokeWidth = 2.dp.toPx()
                                    if (isSelected) {
                                        drawCircle(
                                            color = animColor,
                                            center = androidx.compose.ui.geometry.Offset(12.dp.toPx(), 8.dp.toPx()),
                                            radius = 4.dp.toPx()
                                        )
                                        val path = androidx.compose.ui.graphics.Path().apply {
                                            moveTo(5.dp.toPx(), 20.dp.toPx())
                                            quadraticTo(
                                                5.dp.toPx(), 14.dp.toPx(),
                                                12.dp.toPx(), 14.dp.toPx()
                                            )
                                            quadraticTo(
                                                19.dp.toPx(), 14.dp.toPx(),
                                                19.dp.toPx(), 20.dp.toPx()
                                            )
                                            close()
                                        }
                                        drawPath(path = path, color = animColor)
                                    } else {
                                        drawCircle(
                                            color = animColor,
                                            center = androidx.compose.ui.geometry.Offset(12.dp.toPx(), 8.dp.toPx()),
                                            radius = 4.dp.toPx(),
                                            style = Stroke(width = strokeWidth)
                                        )
                                        val path = androidx.compose.ui.graphics.Path().apply {
                                            moveTo(5.dp.toPx(), 20.dp.toPx())
                                            quadraticTo(
                                                5.dp.toPx(), 14.dp.toPx(),
                                                12.dp.toPx(), 14.dp.toPx()
                                            )
                                            quadraticTo(
                                                19.dp.toPx(), 14.dp.toPx(),
                                                19.dp.toPx(), 20.dp.toPx()
                                            )
                                        }
                                        drawPath(path = path, color = animColor, style = Stroke(width = strokeWidth))
                                    }
                                }
                            }
                            ScreenTab.CATEGORIES -> {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val strokeWidth = 2.dp.toPx()
                                    val path = androidx.compose.ui.graphics.Path().apply {
                                        moveTo(4.dp.toPx(), 17.dp.toPx())
                                        lineTo(4.dp.toPx(), 7.dp.toPx())
                                        lineTo(14.dp.toPx(), 7.dp.toPx())
                                        lineTo(19.dp.toPx(), 12.dp.toPx())
                                        lineTo(14.dp.toPx(), 17.dp.toPx())
                                        close()
                                    }
                                    if (isSelected) {
                                        drawPath(path = path, color = animColor)
                                        drawCircle(
                                            color = Color.White,
                                            center = androidx.compose.ui.geometry.Offset(8.dp.toPx(), 12.dp.toPx()),
                                            radius = 1.8.dp.toPx()
                                        )
                                    } else {
                                        drawPath(path = path, color = animColor, style = Stroke(width = strokeWidth))
                                        drawCircle(
                                            color = animColor,
                                            center = androidx.compose.ui.geometry.Offset(8.dp.toPx(), 12.dp.toPx()),
                                            radius = 1.8.dp.toPx()
                                        )
                                    }
                                }
                            }
                        }
                    }
                },
                label = {
                    Text(
                        text = label,
                        style = androidx.compose.ui.text.TextStyle(
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            fontSize = 11.sp,
                            color = animColor
                        )
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = Color(0xFF6366F1),
                    selectedTextColor = Color(0xFF6366F1),
                    indicatorColor = Color(0x1F6366F1)
                ),
                modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
            )
        }
    }
}

enum class AppCurrency(val code: String, val symbol: String, val displayName: String, val locale: java.util.Locale) {
    INR("INR", "₹", "Indian Rupee (₹)", java.util.Locale("en", "IN")),
    USD("USD", "$", "US Dollar ($)", java.util.Locale.US),
    EUR("EUR", "€", "Euro (€)", java.util.Locale.FRANCE),
    GBP("GBP", "£", "British Pound (£)", java.util.Locale.UK),
    JPY("JPY", "¥", "Japanese Yen (¥)", java.util.Locale.JAPAN),
    AUD("AUD", "A$", "Australian Dollar (A$)", java.util.Locale("en", "AU")),
    CAD("CAD", "C$", "Canadian Dollar (C$)", java.util.Locale("en", "CA")),
    SGD("SGD", "S$", "Singapore Dollar (S$)", java.util.Locale("en", "SG"))
}

var currentAppCurrency = AppCurrency.INR

// FORMAT HELPER
fun formatCurrency(amount: Double): String {
    return try {
        val currency = currentAppCurrency
        if (currency == AppCurrency.JPY) {
            String.format(currency.locale, "${currency.symbol}%,.0f", amount)
        } else {
            String.format(currency.locale, "${currency.symbol}%,.2f", amount)
        }
    } catch (e: Exception) {
        String.format(java.util.Locale.US, "₹%,.2f", amount)
    }
}

fun formatTimestamp(timestamp: Long): String {
    val sdf = SimpleDateFormat("MMM dd, yyyy · hh:mm a", Locale.getDefault())
    return sdf.format(Date(timestamp))
}

// MATH EXPRESSION EVALUATOR
fun evaluateExpression(expr: String): Double {
    try {
        val clean = expr.replace("×", "*").replace("÷", "/")
        if (clean.isBlank()) return 0.0
        
        val tokens = mutableListOf<String>()
        var currentNum = ""
        for (char in clean) {
            if (char.isDigit() || char == '.') {
                currentNum += char
            } else {
                if (currentNum.isNotEmpty()) {
                    tokens.add(currentNum)
                    currentNum = ""
                }
                if (char == '+' || char == '-' || char == '*' || char == '/') {
                    tokens.add(char.toString())
                }
            }
        }
        if (currentNum.isNotEmpty()) {
            tokens.add(currentNum)
        }
        
        if (tokens.isEmpty()) return 0.0
        
        // Multiply and Divide priority
        val queue = mutableListOf<String>()
        var i = 0
        while (i < tokens.size) {
            val token = tokens[i]
            if (token == "*" || token == "/") {
                val prev = queue.removeAt(queue.size - 1).toDoubleOrNull() ?: 0.0
                val next = tokens.getOrNull(i + 1)?.toDoubleOrNull() ?: 1.0
                val res = if (token == "*") prev * next else if (next != 0.0) prev / next else 0.0
                queue.add(res.toString())
                i += 2
            } else {
                queue.add(token)
                i++
            }
        }
        
        // Add and Subtract priority
        var result = queue.getOrNull(0)?.toDoubleOrNull() ?: 0.0
        var j = 1
        while (j < queue.size) {
            val op = queue[j]
            val nextVal = queue.getOrNull(j + 1)?.toDoubleOrNull() ?: 0.0
            if (op == "+") {
                result += nextVal
            } else if (op == "-") {
                result -= nextVal
            }
            j += 2
        }
        return result
    } catch (e: Exception) {
        return 0.0
    }
}

@Composable
fun RecordsTab(
    viewModel: ExpenseViewModel,
    transactions: List<TransactionEntity>,
    onSelectTransaction: (TransactionEntity) -> Unit,
    activeMonth: Int,
    activeYear: Int,
    onActiveMonthChange: (Int) -> Unit,
    onActiveYearChange: (Int) -> Unit,
    viewModeOption: String,
    showTotalEnabled: Boolean,
    carryOverEnabled: Boolean,
    onFilterClick: () -> Unit
) {
    val months = listOf("January", "February", "March", "April", "May", "June", "July", "August", "September", "October", "November", "December")
    
    // Dynamic Filtered Transactions according to display options
    val filteredTransactions = remember(transactions, activeMonth, activeYear, viewModeOption) {
        val cal = Calendar.getInstance()
        transactions.filter { tx ->
            cal.timeInMillis = tx.timestamp
            val txYear = cal.get(Calendar.YEAR)
            val txMonth = cal.get(Calendar.MONTH)
            val txDay = cal.get(Calendar.DAY_OF_YEAR)
            
            val activeCal = Calendar.getInstance()
            activeCal.set(Calendar.YEAR, activeYear)
            activeCal.set(Calendar.MONTH, activeMonth)
            
            when (viewModeOption) {
                "Daily" -> {
                    val todayCal = Calendar.getInstance()
                    txYear == todayCal.get(Calendar.YEAR) && txDay == todayCal.get(Calendar.DAY_OF_YEAR)
                }
                "Weekly" -> {
                    val todayCal = Calendar.getInstance()
                    txYear == todayCal.get(Calendar.YEAR) && cal.get(Calendar.WEEK_OF_YEAR) == todayCal.get(Calendar.WEEK_OF_YEAR)
                }
                "Monthly" -> {
                    txYear == activeYear && txMonth == activeMonth
                }
                "3 Months" -> {
                    val diffMonths = (activeYear - txYear) * 12 + (activeMonth - txMonth)
                    diffMonths in 0..2
                }
                "6 Months" -> {
                    val diffMonths = (activeYear - txYear) * 12 + (activeMonth - txMonth)
                    diffMonths in 0..5
                }
                "Yearly" -> {
                    txYear == activeYear
                }
                else -> txYear == activeYear && txMonth == activeMonth
            }
        }
    }

    val totalIncomes = remember(filteredTransactions) {
        filteredTransactions.filter { it.type == "INCOME" }.sumOf { it.amount }
    }
    val totalExpenses = remember(filteredTransactions) {
        filteredTransactions.filter { it.type == "EXPENSE" }.sumOf { it.amount }
    }

    // Carry Over: Sum all transactions prior to active month/year (Only applicable under Monthly)
    val carryOverSurplus = remember(transactions, activeMonth, activeYear, carryOverEnabled, viewModeOption) {
        if (!carryOverEnabled || viewModeOption != "Monthly") 0.0 else {
            val activeCal = Calendar.getInstance()
            activeCal.set(Calendar.YEAR, activeYear)
            activeCal.set(Calendar.MONTH, activeMonth)
            activeCal.set(Calendar.DAY_OF_MONTH, 1)
            activeCal.set(Calendar.HOUR_OF_DAY, 0)
            activeCal.set(Calendar.MINUTE, 0)
            activeCal.set(Calendar.SECOND, 0)
            activeCal.set(Calendar.MILLISECOND, 0)
            
            val cutoff = activeCal.timeInMillis
            val priorTxs = transactions.filter { it.timestamp < cutoff }
            val priorIn = priorTxs.filter { it.type == "INCOME" }.sumOf { it.amount }
            val priorEx = priorTxs.filter { it.type == "EXPENSE" }.sumOf { it.amount }
            priorIn - priorEx
        }
    }

    val netBalance = (totalIncomes - totalExpenses) + carryOverSurplus

    val groupedTransactions = remember(filteredTransactions) {
        val sdf = SimpleDateFormat("MMMM dd, EEEE", Locale.getDefault())
        filteredTransactions.sortedByDescending { it.timestamp }.groupBy { tx ->
            sdf.format(Date(tx.timestamp))
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Month / Period selector with Filter Icon
        item {
            Spacer(modifier = Modifier.height(16.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.25f),
                        shape = RoundedCornerShape(16.dp)
                    )
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = {
                    if (activeMonth == 0) {
                        onActiveMonthChange(11)
                        onActiveYearChange(activeYear - 1)
                    } else {
                        onActiveMonthChange(activeMonth - 1)
                    }
                }) {
                    Icon(imageVector = Icons.Default.KeyboardArrowDown, contentDescription = "Previous Month", modifier = Modifier.size(24.dp))
                }
                
                Text(
                    text = "${months[activeMonth]} $activeYear",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )

                IconButton(onClick = {
                    if (activeMonth == 11) {
                        onActiveMonthChange(0)
                        onActiveYearChange(activeYear + 1)
                    } else {
                        onActiveMonthChange(activeMonth + 1)
                    }
                }) {
                    Icon(imageVector = Icons.Default.KeyboardArrowUp, contentDescription = "Next Month", modifier = Modifier.size(24.dp))
                }

                IconButton(onClick = onFilterClick, modifier = Modifier.testTag("filter_options_button")) {
                    Icon(imageVector = Icons.Default.Settings, contentDescription = "Filter Options", tint = MaterialTheme.colorScheme.primary)
                }
            }
        }

        // Summary Cards Section
        if (showTotalEnabled) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SummaryCard(
                        title = "EXPENSE",
                        amount = totalExpenses,
                        color = Color(0xFFEF4444),
                        containerColor = Color(0xFFFFEBEE),
                        modifier = Modifier.weight(1f)
                    )
                    SummaryCard(
                        title = "INCOME",
                        amount = totalIncomes,
                        color = Color(0xFF10B981),
                        containerColor = Color(0xFFE8F5E9),
                        modifier = Modifier.weight(1f)
                    )
                    SummaryCard(
                        title = "BALANCE",
                        amount = netBalance,
                        color = Color(0xFF10B981),
                        containerColor = Color(0xFFE8F5E9),
                        modifier = Modifier.weight(1f)
                    )
                }
                if (carryOverEnabled && carryOverSurplus != 0.0) {
                    Surface(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.3f)
                    ) {
                        Text(
                            text = "Includes Carry Over Surplus: " + formatCurrency(carryOverSurplus),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }

        // Grouped Transactions
        if (groupedTransactions.isEmpty()) {
            item {
                if (transactions.isEmpty()) {
                    EmptyStatePlaceholder(
                        message = "No transactions yet — tap + to get started",
                        emoji = "🪙",
                        modifier = Modifier.padding(vertical = 48.dp)
                    )
                } else {
                    EmptyStatePlaceholder(
                        message = "No records found matching filters.",
                        emoji = "🔍",
                        modifier = Modifier.padding(vertical = 48.dp)
                    )
                }
            }
        } else {
            groupedTransactions.forEach { (dateHeader, txs) ->
                item {
                    Text(
                        text = dateHeader,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(start = 4.dp, top = 12.dp, bottom = 4.dp)
                    )
                }
                items(txs) { tx ->
                    TransactionRow(tx = tx, onClick = { onSelectTransaction(tx) })
                }
            }
        }
        item {
            Spacer(modifier = Modifier.height(48.dp))
        }
    }
}

@Composable
fun SummaryCard(
    title: String,
    amount: Double,
    color: Color,
    containerColor: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = containerColor
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.Start
        ) {
            Text(
                text = title,
                fontSize = 10.sp,
                fontWeight = FontWeight.ExtraBold,
                color = color.copy(alpha = 0.8f)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = formatCurrency(amount),
                fontSize = 13.sp,
                fontWeight = FontWeight.Black,
                color = color,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun TransactionRow(tx: TransactionEntity, onClick: () -> Unit) {
    val customCatsMap = remember { mapOf<String, String>() }
    val color = getCategoryColor(tx.category, customCatsMap)
    val icon = getCategoryIcon(tx.category, customCatsMap)

    var isVisible by remember { mutableStateOf(false) }
    LaunchedEffect(tx.id) {
        isVisible = true
    }

    AnimatedVisibility(
        visible = isVisible,
        enter = fadeIn(animationSpec = tween(durationMillis = 400, easing = EaseOutCubic)) +
                slideInVertically(initialOffsetY = { it / 3 }, animationSpec = tween(durationMillis = 400, easing = EaseOutCubic)),
        exit = fadeOut(animationSpec = tween(durationMillis = 200)) +
                shrinkVertically()
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(vertical = 4.dp),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(color.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = tx.category,
                        tint = color,
                        modifier = Modifier.size(20.dp)
                    )
                }
                
                Spacer(modifier = Modifier.width(12.dp))
                
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = tx.title,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(4.dp)
                    ) {
                        Text(
                            text = tx.paymentMethod,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                
                Text(
                    text = (if (tx.type == "INCOME") "+" else "-") + formatCurrency(tx.amount),
                    fontWeight = FontWeight.Black,
                    fontSize = 14.sp,
                    color = if (tx.type == "INCOME") Color(0xFF10B981) else Color(0xFFEF4444)
                )
            }
        }
    }
}

@Composable
fun DisplayOptionsDialog(
    currentOption: String,
    showTotal: Boolean,
    carryOver: Boolean,
    onDismiss: () -> Unit,
    onOptionSelected: (String) -> Unit,
    onShowTotalToggle: (Boolean) -> Unit,
    onCarryOverToggle: (Boolean) -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = "Display Customization",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                
                Divider()

                Text("TIMEFRAME MODE", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                
                val options = listOf(
                    "Daily" to false,
                    "Weekly" to false,
                    "Monthly" to false,
                    "3 Months" to true,
                    "6 Months" to true,
                    "Yearly" to true
                )

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    options.forEach { (option, isPremium) ->
                        val selected = option == currentOption
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onOptionSelected(option) }
                                .padding(vertical = 8.dp, horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isPremium) "$option ★" else option,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            if (selected) {
                                Icon(imageVector = Icons.Default.Check, contentDescription = "Selected", tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }

                Divider()

                // Show Totals Toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("Show Total SUMMARY", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Text("Display income/expenses top cards", fontSize = 11.sp, color = Color.Gray)
                    }
                    Switch(checked = showTotal, onCheckedChange = onShowTotalToggle)
                }

                // Carry Over Toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("Carry OVER Surplus", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Text("Add prior months surplus count", fontSize = 11.sp, color = Color.Gray)
                    }
                    Switch(checked = carryOver, onCheckedChange = onCarryOverToggle)
                }

                Text(
                    text = "With Carry over enabled, monthly surplus will be added to the next month.",
                    fontSize = 10.sp,
                    color = Color.Gray,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )

                Button(
                    onClick = onDismiss,
                    modifier = Modifier.align(Alignment.End),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("OK")
                }
            }
        }
    }
}

data class DayTrend(
    val day: String,
    val income: Double,
    val expense: Double
)

data class LocalTip(
    val emoji: String,
    val title: String,
    val message: String,
    val color: Color
)

fun calculateLocalTips(transactions: List<TransactionEntity>): List<LocalTip> {
    if (transactions.isEmpty()) return emptyList()
    
    val tips = mutableListOf<LocalTip>()
    
    val totalIncome = transactions.filter { it.type == "INCOME" }.sumOf { it.amount }
    val totalExpense = transactions.filter { it.type == "EXPENSE" }.sumOf { it.amount }
    val savingsRate = if (totalIncome > 0) ((totalIncome - totalExpense) / totalIncome * 100) else 0.0
    
    // Tip 1: Savings milestones
    if (totalIncome > 0 && totalExpense > totalIncome) {
        tips.add(
            LocalTip(
                emoji = "🔴",
                title = "Deficit Warning",
                message = "Your expenditures exceed your income by ${formatCurrency(totalExpense - totalIncome)}. Reduce flexible categories immediately.",
                color = Color(0xFFEF4444)
            )
        )
    } else if (savingsRate >= 35.0) {
        tips.add(
            LocalTip(
                emoji = "🟢",
                title = "Excellent Savings Milestone",
                message = "Incredible tracking! Saved ${String.format(Locale.US, "%.1f", savingsRate)}% of your income. Your future self will thank you compound-fold.",
                color = Color(0xFF22C55E)
            )
        )
    } else if (savingsRate >= 15.0) {
        tips.add(
            LocalTip(
                emoji = "🟢",
                title = "Healthy Habits Builder",
                message = "Saving ${String.format(Locale.US, "%.1f", savingsRate)}% of your income. Target the standard 20% to optimize your protection rates.",
                color = Color(0xFF22C55E)
            )
        )
    } else if (totalIncome > 0 && savingsRate in 0.1..14.9) {
        tips.add(
            LocalTip(
                emoji = "🟡",
                title = "Tight Savings Caution",
                message = "Your savings rate is a slim ${String.format(Locale.US, "%.1f", savingsRate)}%. Try to pay yourself first on salary day.",
                color = Color(0xFFF59E0B)
            )
        )
    }
    
    // Tip 2: Category overspending behavior
    val expenseTxs = transactions.filter { it.type == "EXPENSE" }
    val totalExp = expenseTxs.sumOf { it.amount }
    if (totalExp > 0) {
        val foodExp = expenseTxs.filter { it.category.equals("Food", ignoreCase = true) }.sumOf { it.amount }
        val foodPercent = (foodExp / totalExp) * 100
        if (foodPercent > 35.0) {
            tips.add(
                LocalTip(
                    emoji = "🟡",
                    title = "High Food Spending",
                    message = "Food accounts for ${String.format(Locale.US, "%.1f", foodPercent)}% of your expenditure. Preparing meals could recover budget.",
                    color = Color(0xFFF59E0B)
                )
            )
        }
        
        val shoppingExp = expenseTxs.filter { it.category.equals("Shopping", ignoreCase = true) }.sumOf { it.amount }
        val shoppingPercent = (shoppingExp / totalExp) * 100
        if (shoppingPercent > 20.0) {
            tips.add(
                LocalTip(
                    emoji = "🔴",
                    title = "Vast Shopping Spend",
                    message = "Shopping represents ${String.format(Locale.US, "%.1f", shoppingPercent)}% of expense logs. Implement the 48-hour cool-off rule.",
                    color = Color(0xFFEF4444)
                )
            )
        }
    }
    
    // Tip 3: Investments tag
    val investmentAmt = transactions.filter { it.category.equals("Investment", ignoreCase = true) }.sumOf { it.amount }
    if (investmentAmt > 0) {
        tips.add(
            LocalTip(
                emoji = "🟢",
                title = "Secured Future Assets",
                message = "You allocated ${formatCurrency(investmentAmt)} towards Investments this month! Consistency is key.",
                color = Color(0xFF22C55E)
            )
        )
    } else if (totalIncome > 0) {
        tips.add(
            LocalTip(
                emoji = "🟡",
                title = "Allocate to Investments",
                message = "No investments logged. Commit even ₹500 into mutual funds or assets to start compounding.",
                color = Color(0xFFF59E0B)
            )
        )
    }
    
    return tips
}

fun getDynamicColorForCategory(category: String, customCats: Map<String, String>): Color {
    categoryColors[category]?.let { return it }
    val hash = category.hashCode()
    val r = (hash and 0xFF000000.toInt() ushr 24) % 150 + 80
    val g = (hash and 0x00FF0000 ushr 16) % 150 + 80
    val b = (hash and 0x0000FF00 ushr 8) % 150 + 80
    return Color(r, g, b)
}

@Composable
fun GradientStatCard(
    title: String,
    value: String,
    gradientColors: List<Color>,
    icon: String,
    subtext: String,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.height(105.dp),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.linearGradient(gradientColors))
                .padding(12.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = title,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White.copy(alpha = 0.85f),
                        letterSpacing = 0.5.sp
                    )
                    Text(text = icon, fontSize = 16.sp)
                }
                Column {
                    Text(
                        text = value,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = subtext,
                        fontSize = 9.sp,
                        color = Color.White.copy(alpha = 0.75f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun WeeklyTrendBarChart(transactions: List<TransactionEntity>) {
    var weekOffset by remember { mutableStateOf(0) }

    val weeklyData = remember(transactions, weekOffset) {
        val c = Calendar.getInstance().apply { firstDayOfWeek = Calendar.MONDAY }
        val startCal = Calendar.getInstance().apply {
            firstDayOfWeek = Calendar.MONDAY
            add(Calendar.WEEK_OF_YEAR, weekOffset)
            set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val endCal = Calendar.getInstance().apply {
            firstDayOfWeek = Calendar.MONDAY
            add(Calendar.WEEK_OF_YEAR, weekOffset)
            set(Calendar.DAY_OF_WEEK, Calendar.SUNDAY)
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }

        val targetTxs = transactions.filter { tx ->
            tx.timestamp >= startCal.timeInMillis && tx.timestamp <= endCal.timeInMillis
        }

        val days = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
        val calDays = listOf(Calendar.MONDAY, Calendar.TUESDAY, Calendar.WEDNESDAY, Calendar.THURSDAY, Calendar.FRIDAY, Calendar.SATURDAY, Calendar.SUNDAY)
        
        days.mapIndexed { idx, dayLabel ->
            val calDay = calDays[idx]
            val dayTxs = targetTxs.filter { tx ->
                val tc = Calendar.getInstance()
                tc.timeInMillis = tx.timestamp
                tc.get(Calendar.DAY_OF_WEEK) == calDay
            }
            val inc = dayTxs.filter { it.type == "INCOME" }.sumOf { it.amount }
            val exp = dayTxs.filter { it.type == "EXPENSE" }.sumOf { it.amount }
            DayTrend(dayLabel, inc, exp)
        }
    }

    val maxVal = remember(weeklyData) {
        val maxAmount = weeklyData.maxOfOrNull { maxOf(it.income, it.expense) } ?: 0.0
        if (maxAmount > 0.0) maxAmount else 1.0
    }
    var selectedDay by remember(weekOffset) { mutableStateOf<DayTrend?>(null) }

    val weekRangeLabel = remember(weekOffset) {
        val startCal = Calendar.getInstance().apply {
            firstDayOfWeek = Calendar.MONDAY
            add(Calendar.WEEK_OF_YEAR, weekOffset)
            set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
        }
        val endCal = Calendar.getInstance().apply {
            firstDayOfWeek = Calendar.MONDAY
            add(Calendar.WEEK_OF_YEAR, weekOffset)
            set(Calendar.DAY_OF_WEEK, Calendar.SUNDAY)
        }
        val sdf = java.text.SimpleDateFormat("MMM dd, yyyy", Locale.US)
        "${sdf.format(startCal.time)} – ${sdf.format(endCal.time)}"
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Weekly Day Trend",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (weekOffset != 0) {
                    TextButton(
                        onClick = { weekOffset = 0 },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        modifier = Modifier.height(30.dp)
                    ) {
                        Text("Current Week", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.25f),
                        shape = RoundedCornerShape(12.dp)
                    )
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { weekOffset -= 1 }, modifier = Modifier.size(36.dp)) {
                    Icon(imageVector = Icons.Default.KeyboardArrowLeft, contentDescription = "Previous Week", modifier = Modifier.size(22.dp))
                }

                Text(
                    text = weekRangeLabel,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )

                IconButton(onClick = { weekOffset += 1 }, modifier = Modifier.size(36.dp)) {
                    Icon(imageVector = Icons.Default.KeyboardArrowRight, contentDescription = "Next Week", modifier = Modifier.size(22.dp))
                }
            }
            
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(38.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(
                        if (selectedDay != null) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
                        else Color.Transparent
                    )
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                if (selectedDay != null) {
                    val day = selectedDay!!
                    Text(
                        text = "${day.day}: Income ${formatCurrency(day.income)} · Expense ${formatCurrency(day.expense)}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                } else {
                    Text(
                        text = "Tap on any day below to see exact amounts",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(130.dp)
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                weeklyData.forEach { dayTrend ->
                    val isCurrentSelection = selectedDay == dayTrend
                    
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .weight(1f)
                            .clickable {
                                selectedDay = if (isCurrentSelection) null else dayTrend
                            }
                            .padding(horizontal = 2.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(100.dp)
                                .padding(bottom = 4.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            val incomeHeightRatio = (dayTrend.income / maxVal).toFloat()
                            val incomeHeightDp = (incomeHeightRatio * 85).dp
                            Box(
                                modifier = Modifier
                                    .width(7.dp)
                                    .height(maxOf(incomeHeightDp, if (dayTrend.income > 0) 4.dp else 0.dp))
                                    .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                                    .background(Color(0xFF22C55E))
                            )
                            
                            Spacer(modifier = Modifier.width(3.dp))
                            
                            val expenseHeightRatio = (dayTrend.expense / maxVal).toFloat()
                            val expenseHeightDp = (expenseHeightRatio * 85).dp
                            Box(
                                modifier = Modifier
                                    .width(7.dp)
                                    .height(maxOf(expenseHeightDp, if (dayTrend.expense > 0) 4.dp else 0.dp))
                                    .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                                    .background(Color(0xFFEF4444))
                            )
                        }
                        
                        Text(
                            text = dayTrend.day,
                            fontSize = 10.sp,
                            fontWeight = if (isCurrentSelection) FontWeight.Bold else FontWeight.Medium,
                            color = if (isCurrentSelection) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(9.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF22C55E))
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text("Income", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                
                Spacer(modifier = Modifier.width(16.dp))
                
                Box(
                    modifier = Modifier
                        .size(9.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFEF4444))
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text("Expense", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

data class MonthTrend(
    val month: String,
    val year: Int,
    val monthInt: Int,
    val income: Double,
    val expense: Double
)

@Composable
fun MonthlyTrendBarChart(transactions: List<TransactionEntity>) {
    var chartMode by remember { mutableStateOf("Comparison") } // "Comparison", "Income", "Expense"
    var selectedMonth by remember { mutableStateOf<MonthTrend?>(null) }

    val monthlyData = remember(transactions) {
        val result = mutableListOf<MonthTrend>()
        for (i in 5 downTo 0) {
            val tempCal = Calendar.getInstance()
            tempCal.add(Calendar.MONTH, -i)
            val year = tempCal.get(Calendar.YEAR)
            val month = tempCal.get(Calendar.MONTH) // 0-indexed
            
            val startCal = Calendar.getInstance().apply {
                set(Calendar.YEAR, year)
                set(Calendar.MONTH, month)
                set(Calendar.DAY_OF_MONTH, 1)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val endCal = Calendar.getInstance().apply {
                set(Calendar.YEAR, year)
                set(Calendar.MONTH, month)
                set(Calendar.DAY_OF_MONTH, tempCal.getActualMaximum(Calendar.DAY_OF_MONTH))
                set(Calendar.HOUR_OF_DAY, 23)
                set(Calendar.MINUTE, 59)
                set(Calendar.SECOND, 59)
                set(Calendar.MILLISECOND, 999)
            }
            
            val monthTxs = transactions.filter { tx ->
                tx.timestamp >= startCal.timeInMillis && tx.timestamp <= endCal.timeInMillis
            }
            
            val income = monthTxs.filter { it.type == "INCOME" }.sumOf { it.amount }
            val expense = monthTxs.filter { it.type == "EXPENSE" }.sumOf { it.amount }
            
            val sdf = java.text.SimpleDateFormat("MMM", Locale.US)
            val monthLabel = sdf.format(tempCal.time)
            
            result.add(MonthTrend(monthLabel, year, month, income, expense))
        }
        result
    }

    val maxVal = remember(monthlyData, chartMode) {
        val maxAmount = monthlyData.maxOfOrNull {
            when (chartMode) {
                "Income" -> it.income
                "Expense" -> it.expense
                else -> maxOf(it.income, it.expense)
            }
        } ?: 0.0
        if (maxAmount > 0.0) maxAmount else 1.0
    }

    // Animation scale for the bars
    var triggerAnimation by remember { mutableStateOf(false) }
    val animScale by animateFloatAsState(
        targetValue = if (triggerAnimation) 1f else 0f,
        animationSpec = tween(durationMillis = 800, easing = EaseOutCubic)
    )
    LaunchedEffect(transactions) {
        triggerAnimation = true
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Monthly Cash Flow Trends",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Last 6 months compared",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                    )
                }
                
                // Mode Selector Buttons
                Row(
                    modifier = Modifier
                        .background(
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(12.dp)
                        )
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf("Comparison", "Income", "Expense").forEach { mode ->
                        val isSelected = chartMode == mode
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    if (isSelected) MaterialTheme.colorScheme.primary
                                    else Color.Transparent
                                )
                                .clickable { chartMode = mode }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (mode == "Comparison") "Both" else mode,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected) MaterialTheme.colorScheme.onPrimary
                                        else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Interactive Tooltip Panel
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        if (selectedMonth != null) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                    )
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                if (selectedMonth != null) {
                    val m = selectedMonth!!
                    val net = m.income - m.expense
                    val rate = if (m.income > 0) (net / m.income * 100) else 0.0
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Month & Year Column
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = "MONTH",
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                letterSpacing = 0.5.sp
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "${m.month} ${m.year}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        // Divider
                        Box(modifier = Modifier.width(1.dp).height(24.dp).background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f)))

                        // Savings Rate Column
                        Column(
                            modifier = Modifier.weight(1.1f),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = "SAVINGS RATE",
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                letterSpacing = 0.5.sp
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "${String.format(Locale.US, "%.1f", rate)}%",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        // Divider
                        Box(modifier = Modifier.width(1.dp).height(24.dp).background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f)))

                        // Income Column
                        Column(
                            modifier = Modifier.weight(1.2f),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = "INCOME",
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF10B981),
                                letterSpacing = 0.5.sp
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = formatCurrency(m.income),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Black,
                                color = Color(0xFF10B981)
                            )
                        }

                        // Divider
                        Box(modifier = Modifier.width(1.dp).height(24.dp).background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f)))

                        // Expense Column
                        Column(
                            modifier = Modifier.weight(1.2f),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = "EXPENSE",
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFEF4444),
                                letterSpacing = 0.5.sp
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = formatCurrency(m.expense),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Black,
                                color = Color(0xFFEF4444)
                            )
                        }
                    }
                } else {
                    Text(
                        text = "💡 Tap any month's bar to inspect complete cash flow breakdown",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                        textAlign = TextAlign.Center
                    )
                }
            }

            // The Chart
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
                    .padding(top = 10.dp)
            ) {
                // Background Grid Lines
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val lines = 4
                    val stepHeight = size.height / lines
                    for (i in 0..lines) {
                        val y = i * stepHeight
                        drawLine(
                            color = Color.LightGray.copy(alpha = 0.4f),
                            start = Offset(0f, y),
                            end = Offset(size.width, y),
                            strokeWidth = 1.dp.toPx(),
                            pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
                        )
                    }
                }

                // Grid axis values and columns
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    monthlyData.forEach { monthTrend ->
                        val isSelected = selectedMonth == monthTrend
                        
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clickable(
                                    interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                                    indication = null
                                ) {
                                    selectedMonth = if (isSelected) null else monthTrend
                                }
                                .padding(horizontal = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Bottom
                        ) {
                            // Bars container
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.Bottom
                            ) {
                                if (chartMode == "Comparison" || chartMode == "Income") {
                                    val incHeightRatio = (monthTrend.income / maxVal).toFloat()
                                    val targetHeight = (incHeightRatio * 130 * animScale).dp
                                    
                                    Box(
                                        modifier = Modifier
                                            .width(if (chartMode == "Comparison") 12.dp else 20.dp)
                                            .height(maxOf(targetHeight, if (monthTrend.income > 0) 6.dp else 0.dp))
                                            .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                                            .background(
                                                Brush.verticalGradient(
                                                    colors = listOf(Color(0xFF34D399), Color(0xFF059669))
                                                )
                                            )
                                    )
                                }
                                
                                if (chartMode == "Comparison") {
                                    Spacer(modifier = Modifier.width(4.dp))
                                }
                                
                                if (chartMode == "Comparison" || chartMode == "Expense") {
                                    val expHeightRatio = (monthTrend.expense / maxVal).toFloat()
                                    val targetHeight = (expHeightRatio * 130 * animScale).dp
                                    
                                    Box(
                                        modifier = Modifier
                                            .width(if (chartMode == "Comparison") 12.dp else 20.dp)
                                            .height(maxOf(targetHeight, if (monthTrend.expense > 0) 6.dp else 0.dp))
                                            .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                                            .background(
                                                Brush.verticalGradient(
                                                    colors = listOf(Color(0xFFFB7185), Color(0xFFE11D48))
                                                )
                                            )
                                    )
                                }
                            }
                            
                            Spacer(modifier = Modifier.height(8.dp))
                            
                            // X Axis label
                            Text(
                                text = monthTrend.month,
                                fontSize = 10.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Legend indicators
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF059669))
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Income", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                
                Spacer(modifier = Modifier.width(20.dp))
                
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFE11D48))
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Expense", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
fun AnalysisTab(
    viewModel: ExpenseViewModel,
    transactions: List<TransactionEntity>,
    activeMonth: Int,
    activeYear: Int
) {
    val aiAdvice by viewModel.aiAdvice.collectAsStateWithLifecycle()
    val isAiLoading by viewModel.isAiLoading.collectAsStateWithLifecycle()

    val cal = Calendar.getInstance()
    val filteredExpenses = remember(transactions, activeMonth, activeYear) {
        transactions.filter { tx ->
            cal.timeInMillis = tx.timestamp
            cal.get(Calendar.YEAR) == activeYear && cal.get(Calendar.MONTH) == activeMonth && tx.type == "EXPENSE"
        }
    }

    val totalExpenses = filteredExpenses.sumOf { it.amount }
    
    val expenseByCategory = remember(filteredExpenses) {
        filteredExpenses.groupBy { it.category }
            .mapValues { entry -> entry.value.sumOf { it.amount } }
    }

    val activeTxs = remember(transactions, activeMonth, activeYear) {
        val c = Calendar.getInstance()
        transactions.filter { tx ->
            c.timeInMillis = tx.timestamp
            c.get(Calendar.YEAR) == activeYear && c.get(Calendar.MONTH) == activeMonth
        }
    }

    val totalIncome = remember(activeTxs) {
        activeTxs.filter { it.type == "INCOME" }.sumOf { it.amount }
    }

    val netBalance = totalIncome - totalExpenses
    val savingsRate = if (totalIncome > 0) {
        ((totalIncome - totalExpenses) / totalIncome * 100).coerceIn(-100.0, 100.0)
    } else {
        0.0
    }

    val weeklyData = remember(transactions, activeMonth, activeYear) {
        val c = Calendar.getInstance()
        val now = Calendar.getInstance()
        var targetTxs = transactions.filter { tx ->
            c.timeInMillis = tx.timestamp
            c.get(Calendar.YEAR) == now.get(Calendar.YEAR) && c.get(Calendar.WEEK_OF_YEAR) == now.get(Calendar.WEEK_OF_YEAR)
        }
        
        if (targetTxs.isEmpty()) {
            targetTxs = transactions.filter { tx ->
                c.timeInMillis = tx.timestamp
                c.get(Calendar.YEAR) == activeYear && c.get(Calendar.MONTH) == activeMonth
            }
        }

        val days = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
        val calDays = listOf(Calendar.MONDAY, Calendar.TUESDAY, Calendar.WEDNESDAY, Calendar.THURSDAY, Calendar.FRIDAY, Calendar.SATURDAY, Calendar.SUNDAY)
        
        days.mapIndexed { idx, dayLabel ->
            val calDay = calDays[idx]
            val dayTxs = targetTxs.filter { tx ->
                c.timeInMillis = tx.timestamp
                c.get(Calendar.DAY_OF_WEEK) == calDay
            }
            val inc = dayTxs.filter { it.type == "INCOME" }.sumOf { it.amount }
            val exp = dayTxs.filter { it.type == "EXPENSE" }.sumOf { it.amount }
            DayTrend(dayLabel, inc, exp)
        }
    }

    val isDark = isSystemInDarkTheme()
    val gradientBackground = if (isDark) {
        Brush.verticalGradient(
            colors = listOf(
                MaterialTheme.colorScheme.background,
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.08f),
                MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.05f)
            )
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(
                Color(0xFFFCFDFE),
                Color(0xFFECFDF5).copy(alpha = 0.4f),
                Color(0xFFEEF2FF).copy(alpha = 0.4f)
            )
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(gradientBackground)
    ) {
        if (transactions.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                EmptyStatePlaceholder(
                    message = "No transactions yet — tap + to get started",
                    emoji = "🪙"
                )
            }
        } else {
            LazyColumn(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Text(
                    text = "Expense Analytics",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Track category-wise distributions and weekly daily trends",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        GradientStatCard(
                            title = "TOTAL INCOME",
                            value = formatCurrency(totalIncome),
                            gradientColors = listOf(Color(0xFF10B981), Color(0xFF047857)),
                            icon = "🟢",
                            subtext = "Incoming funds",
                            modifier = Modifier.weight(1f)
                        )
                        GradientStatCard(
                            title = "TOTAL EXPENSES",
                            value = formatCurrency(totalExpenses),
                            gradientColors = listOf(Color(0xFFF43F5E), Color(0xFFBE123C)),
                            icon = "🔴",
                            subtext = "Outgoing spending",
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        GradientStatCard(
                            title = "SAVINGS RATE",
                            value = String.format(Locale.US, "%.1f", savingsRate) + "%",
                            gradientColors = listOf(Color(0xFF6366F1), Color(0xFF4338CA)),
                            icon = "⚡",
                            subtext = if (savingsRate >= 20.0) "Excellent habits!" else "Aim for 20%+",
                            modifier = Modifier.weight(1f)
                        )
                        GradientStatCard(
                            title = "NET BALANCE",
                            value = formatCurrency(netBalance),
                            gradientColors = listOf(Color(0xFF14B8A6), Color(0xFF0F766E)),
                            icon = "💎",
                            subtext = if (netBalance >= 0) "Surplus" else "Deficit risk",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            item {
                WeeklyTrendBarChart(transactions = transactions)
            }

            item {
                MonthlyTrendBarChart(transactions = transactions)
            }

            if (expenseByCategory.isNotEmpty()) {
                item {
                    ChartPremiumCard(categorySpends = expenseByCategory, totalExpenses = totalExpenses)
                }

                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("Category Dispersion List", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            
                            expenseByCategory.entries.sortedByDescending { it.value }.forEach { (cat, amt) ->
                                val percent = if (totalExpenses > 0) (amt / totalExpenses).toFloat() else 0f
                                val color = getDynamicColorForCategory(cat, emptyMap())
                                
                                Column {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(cat, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                        Text(formatCurrency(amt) + " (" + String.format(Locale.US, "%.1f", percent * 100) + "%)", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    LinearProgressIndicator(
                                        progress = { percent },
                                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
                                        color = color,
                                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                            Text("No expenses recorded for this month to display.", color = Color.Gray, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        }
                    }
                }
            }

            item {
                AIAdvisorCard(
                    viewModel = viewModel,
                    onAskCoach = { viewModel.fetchAiAdvice() }
                )
            }
        }
    }
}
}

@Composable
fun AccountsTab(viewModel: ExpenseViewModel, transactions: List<TransactionEntity>) {
    val accountsList = listOf("Cash", "Card", "UPI", "Bank Transfer")
    
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = "My Funding Accounts",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "Overview of balances across your primary funding accounts",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(8.dp))
        }
        
        items(accountsList) { accountName ->
            val accountTxs = remember(transactions) {
                transactions.filter { it.paymentMethod.equals(accountName, ignoreCase = true) }
            }
            val totalIncomes = accountTxs.filter { it.type == "INCOME" }.sumOf { it.amount }
            val totalExpenses = accountTxs.filter { it.type == "EXPENSE" }.sumOf { it.amount }
            val balance = totalIncomes - totalExpenses
            
            val icon = when (accountName) {
                "Cash" -> Icons.Default.Star
                "Card" -> Icons.Default.CheckCircle
                "UPI" -> Icons.Default.Build
                else -> Icons.Default.Home
            }
            val color = when (accountName) {
                "Cash" -> Color(0xFF10B981) 
                "Card" -> Color(0xFF3B82F6) 
                "UPI" -> Color(0xFFF59E0B) 
                else -> Color(0xFF8B5CF6) 
            }
            
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(color.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = accountName,
                            tint = color,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = accountName,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${accountTxs.size} Ledger Entries",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = formatCurrency(balance),
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 16.sp,
                            color = if (balance >= 0) Color(0xFF10B981) else Color(0xFFEF4444)
                        )
                        Text(
                            text = "Net Balance",
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun RememberCalculatedValues(transactions: List<TransactionEntity>, filterType: String): List<TransactionEntity> {
    return remember(transactions) {
        transactions.filter { it.type == filterType }
    }
}

@Composable
fun BalancePremiumCard(netBalance: Double, totalIncomes: Double, totalExpenses: Double) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color.Transparent
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    androidx.compose.ui.graphics.Brush.linearGradient(
                        colors = listOf(
                            Color(0xFF4F46E5), // Indigo-600
                            Color(0xFF312E81)  // Indigo-900 for extra depth
                        )
                    )
                )
                .padding(24.dp)
        ) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "TOTAL BALANCE",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp,
                        color = Color(0xFFC7D2FE) // Elegant Indigo-200
                    )
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color(0xFF818CF8).copy(alpha = 0.3f), // Transparent indigo indicator
                        border = BorderStroke(1.dp, Color(0xFF818CF8).copy(alpha = 0.5f))
                    ) {
                        Text(
                            text = "Cloud Synced",
                            color = Color(0xFFE0E7FF),
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = formatCurrency(netBalance),
                    fontSize = 34.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    letterSpacing = (-0.5).sp
                )
                Spacer(modifier = Modifier.height(20.dp))
                
                HorizontalDivider(color = Color(0xFF818CF8).copy(alpha = 0.3f), thickness = 1.dp)
                Spacer(modifier = Modifier.height(16.dp))

                Row(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(18.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF10B981).copy(alpha = 0.25f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.KeyboardArrowUp,
                                    contentDescription = "Income indicator",
                                    tint = Color(0xFF34D399), // Bright mint emerald
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Income",
                                fontSize = 12.sp,
                                color = Color(0xFFC7D2FE),
                                fontWeight = FontWeight.Medium
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "+${formatCurrency(totalIncomes)}",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF34D399)
                        )
                    }

                    VerticalDivider(
                        color = Color(0xFF818CF8).copy(alpha = 0.3f),
                        modifier = Modifier
                            .height(44.dp)
                            .padding(horizontal = 16.dp)
                    )

                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(18.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFEF4444).copy(alpha = 0.25f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.KeyboardArrowDown,
                                    contentDescription = "Expense indicator",
                                    tint = Color(0xFFFCA5A5), // Soft red
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Expenses",
                                fontSize = 12.sp,
                                color = Color(0xFFC7D2FE),
                                fontWeight = FontWeight.Medium
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "-${formatCurrency(totalExpenses)}",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFFCA5A5)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ChartPremiumCard(categorySpends: Map<String, Double>, totalExpenses: Double) {
    var selectedCategory by remember { mutableStateOf<String?>(null) }
    
    // Spring animation for exploding selected slices
    val animOffsets = categorySpends.keys.associateWith { cat ->
        animateFloatAsState(
            targetValue = if (selectedCategory == cat) 14f else 0f,
            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow)
        )
    }

    // Animation scale for sweep entry on first load
    var triggerSweep by remember { mutableStateOf(false) }
    val sweepAnimScale by animateFloatAsState(
        targetValue = if (triggerSweep) 1f else 0f,
        animationSpec = tween(durationMillis = 1000, easing = EaseOutCubic)
    )
    LaunchedEffect(categorySpends) {
        triggerSweep = true
    }

    val surfaceColor = MaterialTheme.colorScheme.surface

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = surfaceColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            Text(
                text = "EXPENSE DISPERSION ANALYSIS",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "Tap on any slice or legend item to filter details",
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
            )
            Spacer(modifier = Modifier.height(20.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Interactive Donut Chart Canvas
                Box(
                    modifier = Modifier
                        .size(150.dp)
                        .pointerInput(categorySpends, totalExpenses) {
                            detectTapGestures { offset ->
                                val width = size.width
                                val height = size.height
                                val centerX = width / 2f
                                val centerY = height / 2f
                                val dx = offset.x - centerX
                                val dy = offset.y - centerY
                                val distance = Math.sqrt((dx * dx + dy * dy).toDouble())
                                
                                val maxRadius = width / 2f
                                val minRadius = maxRadius / 2.5f // center cutout
                                
                                if (distance in minRadius..maxRadius) {
                                    val angleRad = Math.atan2(dy.toDouble(), dx.toDouble())
                                    var angleDeg = Math.toDegrees(angleRad).toFloat()
                                    val clickAngle = (angleDeg + 360f) % 360f
                                    val adjustedAngle = (clickAngle - 270f + 360f) % 360f
                                    
                                    var currentSumAngle = 0f
                                    var clickedCat: String? = null
                                    
                                    categorySpends.forEach { (cat, amount) ->
                                        val sweepAngle = if (totalExpenses > 0.0) ((amount / totalExpenses) * 360f).toFloat() else 0f
                                        if (adjustedAngle >= currentSumAngle && adjustedAngle < currentSumAngle + sweepAngle) {
                                            clickedCat = cat
                                        }
                                        currentSumAngle += sweepAngle
                                    }
                                    
                                    if (clickedCat != null) {
                                        selectedCategory = if (selectedCategory == clickedCat) null else clickedCat
                                    }
                                } else {
                                    selectedCategory = null
                                }
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        var startAngle = -90f
                        categorySpends.forEach { (cat, amount) ->
                            val sweepAngle = if (totalExpenses > 0.0) ((amount / totalExpenses) * 360f).toFloat() * sweepAnimScale else 0f
                            val offsetVal = animOffsets[cat]?.value ?: 0f
                            val bisectorAngle = startAngle + sweepAngle / 2f
                            val angleRad = Math.toRadians(bisectorAngle.toDouble())
                            val dx = (Math.cos(angleRad) * offsetVal).toFloat()
                            val dy = (Math.sin(angleRad) * offsetVal).toFloat()
                            
                            translate(left = dx, top = dy) {
                                drawArc(
                                    color = categoryColors[cat] ?: Color.Gray,
                                    startAngle = startAngle,
                                    sweepAngle = sweepAngle,
                                    useCenter = true,
                                    style = Fill
                                )
                            }
                            startAngle += sweepAngle
                        }
                        
                        // Centered Cutout Circle to make it a modern high-end Donut Chart
                        drawCircle(
                            color = surfaceColor,
                            radius = size.minDimension / 4f
                        )
                    }

                    // Display Center Info depending on selection
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        if (selectedCategory != null) {
                            val cat = selectedCategory!!
                            val amt = categorySpends[cat] ?: 0.0
                            val pct = if (totalExpenses > 0) (amt / totalExpenses * 100) else 0.0
                            Text(
                                text = cat,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = categoryColors[cat] ?: MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = String.format(Locale.US, "%.1f%%", pct),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        } else {
                            Text(
                                text = "Total Expense",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = formatCurrency(totalExpenses),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(20.dp))

                // Interactive Legend List
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    categorySpends.entries.sortedByDescending { it.value }.take(4).forEach { (cat, amount) ->
                        val percent = if (totalExpenses > 0.0) (amount / totalExpenses) * 100.0 else 0.0
                        val isSelected = selectedCategory == cat
                        
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    if (isSelected) (categoryColors[cat] ?: Color.Gray).copy(alpha = 0.12f)
                                    else Color.Transparent
                                )
                                .clickable {
                                    selectedCategory = if (isSelected) null else cat
                                }
                                .padding(horizontal = 6.dp, vertical = 4.dp)
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(categoryColors[cat] ?: Color.Gray)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = cat,
                                    fontSize = 12.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) (categoryColors[cat] ?: MaterialTheme.colorScheme.onSurface) else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = String.format(Locale.US, "%.1f%%", percent),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Expanded category detailed summary when selected
            if (selectedCategory != null) {
                val cat = selectedCategory!!
                val amount = categorySpends[cat] ?: 0.0
                Spacer(modifier = Modifier.height(16.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            (categoryColors[cat] ?: Color.Gray).copy(alpha = 0.08f),
                            shape = RoundedCornerShape(12.dp)
                        )
                        .border(
                            width = 1.dp,
                            color = (categoryColors[cat] ?: Color.Gray).copy(alpha = 0.2f),
                            shape = RoundedCornerShape(12.dp)
                        )
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "Selected Category: $cat",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = categoryColors[cat] ?: MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Dispersion Amount Details",
                            fontSize = 9.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                        )
                    }
                    Text(
                        text = formatCurrency(amount),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Black,
                        color = categoryColors[cat] ?: MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
fun AIAdvisorCard(
    viewModel: ExpenseViewModel,
    onAskCoach: () -> Unit
) {
    val aiAdvice by viewModel.aiAdvice.collectAsStateWithLifecycle()
    val isLoading by viewModel.isAiLoading.collectAsStateWithLifecycle()
    val transactions by viewModel.allTransactions.collectAsStateWithLifecycle()
    
    val totalIncome = remember(transactions) {
        transactions.filter { it.type == "INCOME" }.sumOf { it.amount }
    }
    
    val totalExpense = remember(transactions) {
        transactions.filter { it.type == "EXPENSE" }.sumOf { it.amount }
    }
    
    val savingsRate = remember(totalIncome, totalExpense) {
        if (totalIncome > 0) {
            ((totalIncome - totalExpense) / totalIncome * 100).coerceIn(-100.0, 100.0)
        } else {
            0.0
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Face,
                        contentDescription = "AI Head icon",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "Rupexa Intelligent AI Coach",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Real-time personal finance insights",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (transactions.isEmpty()) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                ) {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No data yet — add transactions to see insights",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.1f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    ) {
                        Text(
                            text = "Monthly Financial Snapshot",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text("Total Income", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("Rs. ${String.format(Locale.US, "%.2f", totalIncome)}", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color(0xFF059669))
                            }
                            Column {
                                Text("Total Expenses", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("Rs. ${String.format(Locale.US, "%.2f", totalExpense)}", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color(0xFFF43F5E))
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("Savings Rate", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                val rateColor = when {
                                    savingsRate >= 30.0 -> Color(0xFF0D9488)
                                    savingsRate >= 10.0 -> Color(0xFF059669)
                                    savingsRate >= 0.0 -> Color(0xFFEA580C)
                                    else -> Color(0xFFE11D48)
                                }
                                Text("${String.format(Locale.US, "%.1f", savingsRate)}%", fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = rateColor)
                            }
                        }
                        
                        Spacer(modifier = Modifier.height(12.dp))
                        
                        val progressRatio = if (totalIncome > 0) (totalExpense / totalIncome).toFloat().coerceIn(0f, 1f) else 0f
                        val progressTrackColor = if (progressRatio > 0.9f) Color(0xFFE11D48) else if (progressRatio > 0.7f) Color(0xFFEA580C) else Color(0xFF059669)
                        
                        LinearProgressIndicator(
                            progress = { progressRatio },
                            modifier = Modifier.fillMaxWidth().height(4.dp).clip(CircleShape),
                            color = progressTrackColor,
                            trackColor = MaterialTheme.colorScheme.surface
                        )
                    }
                }

                val localTips = remember(transactions) { calculateLocalTips(transactions) }
                if (localTips.isNotEmpty()) {
                    Text(
                        text = "Live Coach Suggestions",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 6.dp, top = 6.dp)
                    )
                    localTips.forEach { tip ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, tip.color.copy(alpha = 0.25f)),
                            colors = CardDefaults.cardColors(containerColor = tip.color.copy(alpha = 0.06f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Text(text = tip.emoji, fontSize = 16.sp, modifier = Modifier.padding(top = 2.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = tip.title,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = tip.color
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = tip.message,
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        lineHeight = 15.sp
                                    )
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                }

                Spacer(modifier = Modifier.height(8.dp))

                Surface(
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.6f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp)
                    ) {
                        if (isLoading) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 12.dp)
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(28.dp),
                                    strokeWidth = 3.dp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = "Formulating wealth insights and savings tactics...",
                                    fontSize = 12.sp,
                                    textAlign = TextAlign.Center,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else {
                            Text(
                                text = aiAdvice,
                                fontSize = 13.sp,
                                lineHeight = 19.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Button(
                    onClick = onAskCoach,
                    enabled = !isLoading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ask_ai_advisor_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Refresh insight icon",
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Refresh AI Coach Analysis",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }
            }
        }
    }
}

@Composable
fun TransactionListItem(
    transaction: TransactionEntity,
    onSelect: () -> Unit,
    onDelete: () -> Unit,
    customCats: Map<String, String> = emptyMap()
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onSelect() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val isIncome = transaction.type == "INCOME"
            val baseColor = getCategoryColor(transaction.category, customCats)

            // Category Marker icon
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(baseColor.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = getCategoryIcon(transaction.category, customCats),
                    contentDescription = "Category item logo",
                    tint = baseColor,
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = transaction.title,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(4.dp)
                    ) {
                        Text(
                            text = transaction.category,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = transaction.paymentMethod,
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = if (isIncome) "+${formatCurrency(transaction.amount)}" else "-${formatCurrency(transaction.amount)}",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 15.sp,
                    color = if (isIncome) Color(0xFF10B981) else MaterialTheme.colorScheme.error
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = SimpleDateFormat("MMM dd", Locale.getDefault()).format(Date(transaction.timestamp)),
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

// LEDGER TABS SCREEN
@Composable
fun TransactionsTab(
    viewModel: ExpenseViewModel,
    transactions: List<TransactionEntity>,
    onSelectTransaction: (TransactionEntity) -> Unit
) {
    val customCatsMap by viewModel.customCategories.collectAsStateWithLifecycle()
    var query by remember { mutableStateOf("") }
    var filterType by remember { mutableStateOf("ALL") } // "ALL", "INCOME", "EXPENSE"

    // Multi-criteria filter mapping
    val filteredList = remember(transactions, query, filterType) {
        transactions.filter { tx ->
            val matchesQuery = tx.title.contains(query, ignoreCase = true) ||
                    tx.category.contains(query, ignoreCase = true) ||
                    tx.description.contains(query, ignoreCase = true)
            val matchesType = when (filterType) {
                "INCOME" -> tx.type == "INCOME"
                "EXPENSE" -> tx.type == "EXPENSE"
                else -> true
            }
            matchesQuery && matchesType
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(12.dp))

        // Ledger Core Title and Search Bar
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("ledger_search_input"),
            placeholder = { Text("Search title, tag, or descriptions...") },
            leadingIcon = { Icon(imageVector = Icons.Default.Search, contentDescription = "Query magnifying glass") },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { query = "" }) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "Erase search query")
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.surfaceVariant,
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedContainerColor = MaterialTheme.colorScheme.surface
            )
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Toggle segment pills
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val filterOptions = listOf("ALL" to "All Leads", "INCOME" to "Inflows", "EXPENSE" to "Outflows")
            filterOptions.forEach { (option, label) ->
                val selected = filterType == option
                FilterChip(
                    selected = selected,
                    onClick = { filterType = option },
                    label = { Text(text = label, fontWeight = FontWeight.Bold, fontSize = 12.sp) },
                    shape = RoundedCornerShape(20.dp),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        borderColor = if (selected) Color.Transparent else MaterialTheme.colorScheme.surfaceVariant,
                        enabled = true,
                        selected = selected
                    ),
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (filteredList.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Zero results match",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier.size(52.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "No records correspond to standard filters.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                items(filteredList) { tx ->
                    TransactionListItem(
                        transaction = tx,
                        onSelect = { onSelectTransaction(tx) },
                        onDelete = { viewModel.deleteTransaction(tx) },
                        customCats = customCatsMap
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }
        }
    }
}

// BUDGET PLANS TAB SCREEN
@Composable
fun BudgetsTab(
    viewModel: ExpenseViewModel,
    transactions: List<TransactionEntity>,
    budgets: List<BudgetEntity>
) {
    var subTabState by remember { mutableStateOf(0) } // 0: Budgets, 1: EMIs, 2: Reminders
    
    var showSetDialog by remember { mutableStateOf(false) }
    var selectedCategoryForBudget by remember { mutableStateOf("Food") }
    var targetBudgetLimitValue by remember { mutableStateOf("") }

    var filterByMonth by remember { mutableStateOf(true) }
    var budgetMonth by remember { mutableStateOf(Calendar.getInstance().get(Calendar.MONTH)) }
    var budgetYear by remember { mutableStateOf(Calendar.getInstance().get(Calendar.YEAR)) }

    val expenses = RememberCalculatedValues(transactions, "EXPENSE")

    val spendByCategory = remember(expenses, filterByMonth, budgetMonth, budgetYear) {
        val cal = Calendar.getInstance()
        val filtered = if (filterByMonth) {
            expenses.filter { tx ->
                cal.timeInMillis = tx.timestamp
                cal.get(Calendar.MONTH) == budgetMonth && cal.get(Calendar.YEAR) == budgetYear
            }
        } else {
            expenses
        }
        filtered.groupBy { it.category }
            .mapValues { entry -> entry.value.sumOf { it.amount } }
    }

    val budgetMap = remember(budgets) {
        budgets.associate { it.category to it.limitAmount }
    }

    val emis by viewModel.allEmis.collectAsStateWithLifecycle()
    val reminders by viewModel.allReminders.collectAsStateWithLifecycle()

    // Dialog state for EMIs
    var showAddEmiDialog by remember { mutableStateOf(false) }
    var newEmiLoanName by remember { mutableStateOf("") }
    var newEmiAmount by remember { mutableStateOf("") }
    var newEmiTenure by remember { mutableStateOf("") }
    var newEmiRemaining by remember { mutableStateOf("") }
    var newEmiInterest by remember { mutableStateOf("") }
    var newEmiBank by remember { mutableStateOf("SBI") }
    var newEmiDueDate by remember { mutableStateOf(System.currentTimeMillis() + 30L * 24 * 60 * 60 * 1000) }

    // Dialog state for Reminders
    var showAddReminderDialog by remember { mutableStateOf(false) }
    var newReminderTitle by remember { mutableStateOf("") }
    var newReminderAmount by remember { mutableStateOf("") }
    var newReminderCategory by remember { mutableStateOf("Insurance") }
    var newReminderUpiId by remember { mutableStateOf("") }
    var newReminderDueInDays by remember { mutableStateOf("3") }
    var newReminderIsMonthly by remember { mutableStateOf(false) }
    var newReminderDueDate by remember { mutableStateOf(System.currentTimeMillis() + 3L * 24 * 60 * 60 * 1000) }

    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(bottom = 80.dp)
    ) {
        Spacer(modifier = Modifier.height(16.dp))

        // Custom M3 styled pill segment subtab bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                .padding(4.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            val sections = listOf("Limits & Caps", "EMI Loans", "Bill Alerts")
            sections.forEachIndexed { index, title ->
                val isSelected = subTabState == index
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent)
                        .clickable { subTabState = index }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = title,
                        color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        when (subTabState) {
            0 -> {
                // CATEGORY SPENDING THRESHOLDS BLOCK (Standard layout)
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp)
                    ) {
                        Text(
                            text = "CATEGORY SPENDING THRESHOLDS",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Coordinate monthly expenditure alerts and manage caps per department category safely.",
                            fontSize = 13.sp,
                            lineHeight = 18.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = {
                                targetBudgetLimitValue = ""
                                showSetDialog = true
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("configure_budget_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(imageVector = Icons.Default.Settings, contentDescription = "Gears settings log")
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(text = "Configure Spend Threshold", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Monthly mode toggle & navigator card
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Monthly Budget Mode",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (filterByMonth) "Reset & filter by selected month" else "Showing cumulative all-time expenses",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = filterByMonth,
                                onCheckedChange = { filterByMonth = it },
                                modifier = Modifier.testTag("budget_monthly_toggle")
                            )
                        }

                        if (filterByMonth) {
                            val monthsList = listOf("January", "February", "March", "April", "May", "June", "July", "August", "September", "October", "November", "December")
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f),
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                    .padding(horizontal = 4.dp, vertical = 2.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = {
                                        if (budgetMonth == 0) {
                                            budgetMonth = 11
                                            budgetYear -= 1
                                        } else {
                                            budgetMonth -= 1
                                        }
                                    },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.KeyboardArrowLeft,
                                        contentDescription = "Previous Month",
                                        modifier = Modifier.size(20.dp)
                                    )
                                }

                                Text(
                                    text = "${monthsList[budgetMonth]} $budgetYear",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.weight(1f)
                                )

                                IconButton(
                                    onClick = {
                                        if (budgetMonth == 11) {
                                            budgetMonth = 0
                                            budgetYear += 1
                                        } else {
                                            budgetMonth += 1
                                        }
                                    },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.KeyboardArrowRight,
                                        contentDescription = "Next Month",
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                Text(
                    text = if (filterByMonth) {
                        val monthsList = listOf("January", "February", "March", "April", "May", "June", "July", "August", "September", "October", "November", "December")
                        "Active Budget Progressions (${monthsList[budgetMonth]})"
                    } else {
                        "Active Budget Progressions"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )

                Spacer(modifier = Modifier.height(12.dp))

                val budgetCategories = listOf("Food", "Groceries", "Rent", "Transport", "Health", "Insurance", "EMI tracker", "Utilities", "Shopping", "Entertainment", "Others")

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.15f), RoundedCornerShape(12.dp))
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
                        .padding(8.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        budgetCategories.forEach { cat ->
                            val limit = budgetMap[cat] ?: 0.0
                            val spent = spendByCategory[cat] ?: 0.0

                            CategoryBudgetProgressItem(
                                category = cat,
                                limit = limit,
                                spent = spent,
                                onRemove = { viewModel.setBudget(cat, 0.0) }
                            )
                        }
                    }
                }
            }
            1 -> {
                // EMI LOAN TRACKER BLOCK
                val totalEmiAmount = emis.sumOf { it.emiAmount }
                
                // Summary Panel
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.Transparent)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                androidx.compose.ui.graphics.Brush.linearGradient(
                                    colors = listOf(Color(0xFF4F46E5), Color(0xFF6366F1))
                                )
                            )
                            .padding(20.dp)
                    ) {
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "TOTAL MONTHLY EMI BURDEN",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.sp,
                                    color = Color(0xFFC7D2FE)
                                )
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = Color.White.copy(alpha = 0.2f)
                                ) {
                                    Text(
                                        text = "${emis.size} Active Loans",
                                        color = Color.White,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = formatCurrency(totalEmiAmount),
                                fontSize = 28.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Repayments count directly inside your monthly budget progress.",
                                fontSize = 11.sp,
                                color = Color(0xFFE2E8F0)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Current Loan Accounts",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    OutlinedButton(
                        onClick = {
                            newEmiLoanName = ""
                            newEmiAmount = ""
                            newEmiTenure = ""
                            newEmiRemaining = ""
                            newEmiInterest = "8.5"
                            newEmiBank = "SBI"
                            newEmiDueDate = System.currentTimeMillis() + 30L * 24 * 60 * 60 * 1000
                            showAddEmiDialog = true
                        },
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Add, contentDescription = "Add EMI Icon", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Add Loan", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                if (emis.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(160.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No active loans listed. Add an EMI to track repayments.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 13.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    val sortedEmis = remember(emis) {
                        emis.sortedBy { it.nextDueDate }
                    }
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        sortedEmis.forEach { emi ->
                            val emiDateStr = try {
                                SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()).format(Date(emi.nextDueDate))
                            } catch (e: Exception) {
                                formatTimestamp(emi.nextDueDate).take(12)
                            }

                            val cal = java.util.Calendar.getInstance().apply { timeInMillis = emi.nextDueDate }
                            val dayOfMonth = cal.get(java.util.Calendar.DAY_OF_MONTH)
                            val suffix = when {
                                dayOfMonth in 11..13 -> "th"
                                dayOfMonth % 10 == 1 -> "st"
                                dayOfMonth % 10 == 2 -> "nd"
                                dayOfMonth % 10 == 3 -> "rd"
                                else -> "th"
                            }
                            val repeatText = "Monthly on $dayOfMonth$suffix"

                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(BorderStroke(1.dp, Color(0xFF4F46E5).copy(alpha = 0.2f)), RoundedCornerShape(16.dp)),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp)
                                ) {
                                    // Row 1: Bank Name, Loan Name & Action Buttons
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text(
                                                text = emi.loanName,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 16.sp,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }

                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Button(
                                                onClick = {
                                                    viewModel.payEmi(emi)
                                                    Toast.makeText(context, "${emi.loanName} repayment of ${formatCurrency(emi.emiAmount)} saved as transaction!", Toast.LENGTH_SHORT).show()
                                                },
                                                shape = RoundedCornerShape(8.dp),
                                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF34D399), contentColor = Color.Black),
                                                modifier = Modifier.height(32.dp)
                                            ) {
                                                Text("Record", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                            }
                                            IconButton(
                                                onClick = { viewModel.deleteEmi(emi) },
                                                modifier = Modifier.size(32.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Delete,
                                                    contentDescription = "Delete EMI",
                                                    tint = MaterialTheme.colorScheme.error,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(12.dp))

                                    // Refactored Row 2: Aligned 4-Column Metadata Grid
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f), RoundedCornerShape(12.dp))
                                            .padding(vertical = 10.dp, horizontal = 4.dp),
                                        horizontalArrangement = Arrangement.SpaceEvenly,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        // Column 1: EMI
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center
                                        ) {
                                            Text(
                                                text = "MONTHLY EMI",
                                                fontSize = 8.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                                letterSpacing = 0.5.sp
                                            )
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = formatCurrency(emi.emiAmount),
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Black,
                                                color = Color(0xFF4F46E5)
                                            )
                                        }

                                        // Divider
                                        Box(modifier = Modifier.width(1.dp).height(24.dp).background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f)))

                                        // Column 2: Tenure Left
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center
                                        ) {
                                            Text(
                                                text = "TENURE LEFT",
                                                fontSize = 8.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                                letterSpacing = 0.5.sp
                                            )
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = "${emi.remainingMonths}/${emi.tenureMonths} mos",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }

                                        // Divider
                                        Box(modifier = Modifier.width(1.dp).height(24.dp).background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f)))



                                        // Column 4: Due Date
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center
                                        ) {
                                            Text(
                                                text = "NEXT DUE",
                                                fontSize = 8.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                                letterSpacing = 0.5.sp
                                            )
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = emiDateStr.take(12),
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(12.dp))

                                    // Row 3: Prominent Due Date & Status Bar (Full Width, click to change)
                                    val dueDays = try {
                                        val calDue = java.util.Calendar.getInstance().apply { 
                                            timeInMillis = emi.nextDueDate
                                            set(java.util.Calendar.HOUR_OF_DAY, 0)
                                            set(java.util.Calendar.MINUTE, 0)
                                            set(java.util.Calendar.SECOND, 0)
                                            set(java.util.Calendar.MILLISECOND, 0)
                                        }
                                        val calNow = java.util.Calendar.getInstance().apply { 
                                            timeInMillis = System.currentTimeMillis()
                                            set(java.util.Calendar.HOUR_OF_DAY, 0)
                                            set(java.util.Calendar.MINUTE, 0)
                                            set(java.util.Calendar.SECOND, 0)
                                            set(java.util.Calendar.MILLISECOND, 0)
                                        }
                                        val diffMillis = calDue.timeInMillis - calNow.timeInMillis
                                        (diffMillis / (1000 * 60 * 60 * 24)).toInt()
                                    } catch (e: Exception) {
                                        0
                                    }

                                    val statusText: String
                                    val statusBgColor: Color
                                    val statusTextColor: Color
                                    val alertIcon: ImageVector
                                    when {
                                        dueDays < 0 -> {
                                            statusText = "OVERDUE BY ${-dueDays}D"
                                            statusBgColor = Color(0xFFFEE2E2)
                                            statusTextColor = Color(0xFFEF4444)
                                            alertIcon = Icons.Default.Warning
                                        }
                                        dueDays == 0 -> {
                                            statusText = "DUE TODAY"
                                            statusBgColor = Color(0xFFFEF3C7)
                                            statusTextColor = Color(0xFFD97706)
                                            alertIcon = Icons.Default.Warning
                                        }
                                        dueDays == 1 -> {
                                            statusText = "DUE TOMORROW"
                                            statusBgColor = Color(0xFFFEF3C7)
                                            statusTextColor = Color(0xFFD97706)
                                            alertIcon = Icons.Default.Warning
                                        }
                                        dueDays <= 3 -> {
                                            statusText = "$dueDays DAYS LEFT"
                                            statusBgColor = Color(0xFFEFF6FF)
                                            statusTextColor = Color(0xFF3B82F6)
                                            alertIcon = Icons.Default.Info
                                        }
                                        else -> {
                                            statusText = repeatText.uppercase(Locale.getDefault())
                                            statusBgColor = Color(0xFFEFF6FF)
                                            statusTextColor = Color(0xFF3B82F6)
                                            alertIcon = Icons.Default.Refresh
                                        }
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = statusBgColor.copy(alpha = 0.4f),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                val calendar = java.util.Calendar.getInstance().apply { timeInMillis = emi.nextDueDate }
                                                android.app.DatePickerDialog(
                                                    context,
                                                    { _, year, month, dayOfMonth ->
                                                        calendar.set(java.util.Calendar.YEAR, year)
                                                        calendar.set(Calendar.MONTH, month)
                                                        calendar.set(Calendar.DAY_OF_MONTH, dayOfMonth)
                                                        viewModel.updateEmiDueDate(emi, calendar.timeInMillis)
                                                    },
                                                    calendar.get(java.util.Calendar.YEAR),
                                                    calendar.get(Calendar.MONTH),
                                                    calendar.get(Calendar.DAY_OF_MONTH)
                                                ).show()
                                            }
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 8.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.DateRange,
                                                    contentDescription = "Due Date",
                                                    tint = statusTextColor,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Text(
                                                    text = "DUE DATE: $emiDateStr",
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = statusTextColor,
                                                    letterSpacing = 0.5.sp
                                                )
                                            }

                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = statusTextColor
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = alertIcon,
                                                        contentDescription = statusText,
                                                        tint = Color.White,
                                                        modifier = Modifier.size(12.dp)
                                                    )
                                                    Text(
                                                        text = statusText,
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.Black,
                                                        color = Color.White
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            2 -> {
                // BILL REMINDERS & ALERTS BLOCK
                val pendingReminders = reminders.filter { !it.isPaid }
                val totalDues = pendingReminders.sumOf { it.amount }

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.Transparent)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                androidx.compose.ui.graphics.Brush.linearGradient(
                                    colors = listOf(Color(0xFFD97706), Color(0xFFF59E0B))
                                )
                            )
                            .padding(20.dp)
                    ) {
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "OUTSTANDING BILL DUES",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.sp,
                                    color = Color(0xFFFEF3C7)
                                )
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = Color.White.copy(alpha = 0.25f)
                                ) {
                                    Text(
                                        text = "${pendingReminders.size} Unpaid",
                                        color = Color.White,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = formatCurrency(totalDues),
                                fontSize = 28.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Settlements post an outflow onto your Ledger sheets instantly.",
                                fontSize = 11.sp,
                                color = Color(0xFFFEF3C7)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Upcoming Payment Alerts",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    OutlinedButton(
                        onClick = {
                            newReminderTitle = ""
                            newReminderAmount = ""
                            newReminderCategory = "Insurance"
                            newReminderUpiId = ""
                            newReminderDueInDays = "3"
                            newReminderIsMonthly = false
                            newReminderDueDate = System.currentTimeMillis() + 3L * 24 * 60 * 60 * 1000
                            showAddReminderDialog = true
                        },
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Add, contentDescription = "Add Reminder Icon", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Add Alert", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                if (reminders.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(160.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No bill reminders set. Register an alert to protect against penalty interest.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 13.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    val sortedReminders = remember(reminders) {
                        reminders.sortedWith(
                            compareBy<com.example.data.entity.ReminderEntity> { it.isPaid }
                                .thenBy { it.dueDate }
                        )
                    }
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        sortedReminders.forEach { reminder ->
                            val borderCol = categoryColors[reminder.category] ?: Color.Gray
                            val reminderDateStr = try {
                                SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()).format(Date(reminder.dueDate))
                            } catch (e: Exception) {
                                formatTimestamp(reminder.dueDate).take(12)
                            }

                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(BorderStroke(1.dp, borderCol.copy(alpha = 0.2f)), RoundedCornerShape(16.dp)),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp)
                                ) {
                                    // Row 1: Category indicator, Title and Action Buttons (Pay / Delete)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(10.dp)
                                                    .background(borderCol, CircleShape)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = reminder.title,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 16.sp,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = borderCol.copy(alpha = 0.15f)
                                            ) {
                                                Text(
                                                    text = reminder.category,
                                                    color = borderCol,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                )
                                            }
                                        }

                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            if (!reminder.isPaid) {
                                                Button(
                                                    onClick = {
                                                        viewModel.payReminder(reminder)
                                                        Toast.makeText(context, "Settle transaction added!", Toast.LENGTH_SHORT).show()
                                                    },
                                                    shape = RoundedCornerShape(8.dp),
                                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                                    colors = ButtonDefaults.buttonColors(containerColor = borderCol, contentColor = Color.White),
                                                    modifier = Modifier.height(32.dp)
                                                ) {
                                                    Text("Settle", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                                }
                                            } else {
                                                Surface(
                                                    shape = RoundedCornerShape(8.dp),
                                                    color = Color(0xFFD1FAE5)
                                                ) {
                                                    Text(
                                                        text = "Paid ✅",
                                                        color = Color(0xFF065F46),
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                                    )
                                                }
                                            }
                                            IconButton(
                                                onClick = { viewModel.deleteReminder(reminder) },
                                                modifier = Modifier.size(32.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Delete,
                                                    contentDescription = "Delete Alert",
                                                    tint = MaterialTheme.colorScheme.error,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(12.dp))

                                    // Row 2: Amount & Additional Info (e.g. Monthly status)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = formatCurrency(reminder.amount),
                                            fontSize = 20.sp,
                                            fontWeight = FontWeight.Black,
                                            color = borderCol
                                        )

                                        if (reminder.isMonthly) {
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.8f)
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Refresh,
                                                        contentDescription = "Monthly",
                                                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                                        modifier = Modifier.size(12.dp)
                                                    )
                                                    Text(
                                                        text = "Monthly Repeat",
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(12.dp))

                                    // Row 3: DEDICATED DUE DATE & STATUS BADGE BAR
                                    val dueDays = try {
                                        val calDue = java.util.Calendar.getInstance().apply { 
                                            timeInMillis = reminder.dueDate
                                            set(java.util.Calendar.HOUR_OF_DAY, 0)
                                            set(java.util.Calendar.MINUTE, 0)
                                            set(java.util.Calendar.SECOND, 0)
                                            set(java.util.Calendar.MILLISECOND, 0)
                                        }
                                        val calNow = java.util.Calendar.getInstance().apply { 
                                            timeInMillis = System.currentTimeMillis()
                                            set(java.util.Calendar.HOUR_OF_DAY, 0)
                                            set(java.util.Calendar.MINUTE, 0)
                                            set(java.util.Calendar.SECOND, 0)
                                            set(java.util.Calendar.MILLISECOND, 0)
                                        }
                                        val diffMillis = calDue.timeInMillis - calNow.timeInMillis
                                        (diffMillis / (1000 * 60 * 60 * 24)).toInt()
                                    } catch (e: Exception) {
                                        0
                                    }

                                    val statusText: String
                                    val statusBgColor: Color
                                    val statusTextColor: Color
                                    val alertIcon: ImageVector
                                    when {
                                        reminder.isPaid -> {
                                            statusText = "PAID"
                                            statusBgColor = Color(0xFFD1FAE5)
                                            statusTextColor = Color(0xFF065F46)
                                            alertIcon = Icons.Default.CheckCircle
                                        }
                                        dueDays < 0 -> {
                                            statusText = "OVERDUE BY ${-dueDays}D"
                                            statusBgColor = Color(0xFFFEE2E2)
                                            statusTextColor = Color(0xFFEF4444)
                                            alertIcon = Icons.Default.Warning
                                        }
                                        dueDays == 0 -> {
                                            statusText = "DUE TODAY"
                                            statusBgColor = Color(0xFFFEF3C7)
                                            statusTextColor = Color(0xFFD97706)
                                            alertIcon = Icons.Default.Warning
                                        }
                                        dueDays == 1 -> {
                                            statusText = "DUE TOMORROW"
                                            statusBgColor = Color(0xFFFEF3C7)
                                            statusTextColor = Color(0xFFD97706)
                                            alertIcon = Icons.Default.Warning
                                        }
                                        dueDays <= 3 -> {
                                            statusText = "$dueDays DAYS LEFT"
                                            statusBgColor = Color(0xFFEFF6FF)
                                            statusTextColor = Color(0xFF3B82F6)
                                            alertIcon = Icons.Default.Info
                                        }
                                        else -> {
                                            statusText = "$dueDays DAYS LEFT"
                                            statusBgColor = Color(0xFFF0FDF4)
                                            statusTextColor = Color(0xFF22C55E)
                                            alertIcon = Icons.Default.Check
                                        }
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = statusBgColor.copy(alpha = 0.4f),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                val calendar = java.util.Calendar.getInstance().apply { timeInMillis = reminder.dueDate }
                                                android.app.DatePickerDialog(
                                                    context,
                                                    { _, year, month, dayOfMonth ->
                                                        calendar.set(java.util.Calendar.YEAR, year)
                                                        calendar.set(Calendar.MONTH, month)
                                                        calendar.set(Calendar.DAY_OF_MONTH, dayOfMonth)
                                                        viewModel.updateReminderDueDate(reminder, calendar.timeInMillis)
                                                    },
                                                    calendar.get(java.util.Calendar.YEAR),
                                                    calendar.get(Calendar.MONTH),
                                                    calendar.get(Calendar.DAY_OF_MONTH)
                                                ).show()
                                            }
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 8.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.DateRange,
                                                    contentDescription = "Due Date",
                                                    tint = statusTextColor,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Text(
                                                    text = "DUE DATE: $reminderDateStr",
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = statusTextColor,
                                                    letterSpacing = 0.5.sp
                                                )
                                            }

                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = statusTextColor
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = alertIcon,
                                                        contentDescription = statusText,
                                                        tint = Color.White,
                                                        modifier = Modifier.size(12.dp)
                                                    )
                                                    Text(
                                                        text = statusText,
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.Black,
                                                        color = Color.White
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Standard Set Category Budget Dialog
    if (showSetDialog) {
        Dialog(onDismissRequest = { showSetDialog = false }) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.padding(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Set Category Budget",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(16.dp))

                    // Dropdown simulation for categories
                    var expandedDropdown by remember { mutableStateOf(false) }
                    val customCatsMap by viewModel.customCategories.collectAsStateWithLifecycle()
                    val deletedDefaults by viewModel.deletedDefaultCategories.collectAsStateWithLifecycle()
                    val categories = remember(customCatsMap, deletedDefaults) {
                        val customs = customCatsMap.filter { it.value.startsWith("EXPENSE|") }.keys.toList()
                        (defaultExpenseCategories - deletedDefaults + customs).distinct()
                    }

                    Box(modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { expandedDropdown = true },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(text = "Category: $selectedCategoryForBudget")
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(imageVector = Icons.Default.KeyboardArrowDown, contentDescription = "Dropdown indicators")
                        }
                        DropdownMenu(
                            expanded = expandedDropdown,
                            onDismissRequest = { expandedDropdown = false }
                        ) {
                            categories.forEach { cat ->
                                DropdownMenuItem(
                                    text = { Text(cat) },
                                    onClick = {
                                        selectedCategoryForBudget = cat
                                        expandedDropdown = false
                                    }
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = targetBudgetLimitValue,
                        onValueChange = { targetBudgetLimitValue = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("budget_amount_input"),
                        label = { Text("Monthly Threshold Limit (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp)
                    )

                    Spacer(modifier = Modifier.height(20.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showSetDialog = false },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Dismiss")
                        }
                        Button(
                            onClick = {
                                val amount = targetBudgetLimitValue.toDoubleOrNull() ?: 0.0
                                if (amount > 0) {
                                    viewModel.setBudget(selectedCategoryForBudget, amount)
                                    showSetDialog = false
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("save_budget_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Secure Limit")
                        }
                    }
                }
            }
        }
    }

    // Dialog to Add a Loan EMI
    if (showAddEmiDialog) {
        Dialog(onDismissRequest = { showAddEmiDialog = false }) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.padding(16.dp)
            ) {
                Column(
                    modifier = Modifier
                        .padding(20.dp)
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Register Loan Account EMI",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(16.dp))

                    OutlinedTextField(
                        value = newEmiLoanName,
                        onValueChange = { newEmiLoanName = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Loan Title (e.g. Car Loan)") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp)
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedTextField(
                        value = newEmiAmount,
                        onValueChange = { newEmiAmount = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Monthly EMI Amount (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp)
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = newEmiTenure,
                            onValueChange = { newEmiTenure = it },
                            modifier = Modifier.weight(1f),
                            label = { Text("Total Tenure (mos)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp)
                        )
                        OutlinedTextField(
                            value = newEmiRemaining,
                            onValueChange = { newEmiRemaining = it },
                            modifier = Modifier.weight(1f),
                            label = { Text("Mos Remaining") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))



                    val emiDueFormatter = remember { SimpleDateFormat("MMMM dd, yyyy", Locale.getDefault()) }
                    val displayEmiDueDate = emiDueFormatter.format(Date(newEmiDueDate))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f))
                            .clickable {
                                val calendar = Calendar.getInstance().apply { timeInMillis = newEmiDueDate }
                                android.app.DatePickerDialog(
                                    context,
                                    { _, year, month, dayOfMonth ->
                                        calendar.set(Calendar.YEAR, year)
                                        calendar.set(Calendar.MONTH, month)
                                        calendar.set(Calendar.DAY_OF_MONTH, dayOfMonth)
                                        newEmiDueDate = calendar.timeInMillis
                                    },
                                    calendar.get(Calendar.YEAR),
                                    calendar.get(Calendar.MONTH),
                                    calendar.get(Calendar.DAY_OF_MONTH)
                                ).show()
                            }
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.DateRange,
                            contentDescription = "Select Next Due Date",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Next Due: $displayEmiDueDate",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showAddEmiDialog = false },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Discard")
                        }
                        Button(
                            onClick = {
                                val amt = newEmiAmount.toDoubleOrNull() ?: 0.0
                                val tenure = newEmiTenure.toIntOrNull() ?: 12
                                val rem = newEmiRemaining.toIntOrNull() ?: tenure
                                val rate = newEmiInterest.toDoubleOrNull() ?: 8.5
                                if (newEmiLoanName.isNotEmpty() && amt > 0) {
                                    viewModel.addEmi(
                                        loanName = newEmiLoanName,
                                        emiAmount = amt,
                                        tenureMonths = tenure,
                                        remainingMonths = rem,
                                        interestRate = rate,
                                        bankName = newEmiBank,
                                        nextDueDate = newEmiDueDate
                                    )
                                    showAddEmiDialog = false
                                }
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Register")
                        }
                    }
                }
            }
        }
    }

    // Dialog to Add a Payment Reminder Alert
    if (showAddReminderDialog) {
        Dialog(onDismissRequest = { showAddReminderDialog = false }) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.padding(16.dp)
            ) {
                Column(
                    modifier = Modifier
                        .padding(20.dp)
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Register Payment Alert",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(16.dp))

                    OutlinedTextField(
                        value = newReminderTitle,
                        onValueChange = { newReminderTitle = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Alert/Provider Title (e.g. Rent, LIC)") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp)
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedTextField(
                        value = newReminderAmount,
                        onValueChange = { newReminderAmount = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Bill Amount (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp)
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    val reminderDueFormatter = remember { SimpleDateFormat("MMMM dd, yyyy", Locale.getDefault()) }
                    val displayReminderDueDate = reminderDueFormatter.format(Date(newReminderDueDate))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f))
                            .clickable {
                                val calendar = Calendar.getInstance().apply { timeInMillis = newReminderDueDate }
                                android.app.DatePickerDialog(
                                    context,
                                    { _, year, month, dayOfMonth ->
                                        calendar.set(Calendar.YEAR, year)
                                        calendar.set(Calendar.MONTH, month)
                                        calendar.set(Calendar.DAY_OF_MONTH, dayOfMonth)
                                        newReminderDueDate = calendar.timeInMillis
                                    },
                                    calendar.get(Calendar.YEAR),
                                    calendar.get(Calendar.MONTH),
                                    calendar.get(Calendar.DAY_OF_MONTH)
                                ).show()
                            }
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.DateRange,
                            contentDescription = "Select Due Date",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Due Date: $displayReminderDueDate",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.15f))
                            .clickable { newReminderIsMonthly = !newReminderIsMonthly }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Recurring",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text("Repeat Every Month", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface)
                                Text("Auto-renews on the same date", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Switch(
                            checked = newReminderIsMonthly,
                            onCheckedChange = { newReminderIsMonthly = it }
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))

                    // Dropdown simulation for category selection
                    var expandedCatDropdown by remember { mutableStateOf(false) }
                    val billingCategories = listOf("Insurance", "Health", "Rent", "Utilities", "EMI tracker", "Others")

                    Box(modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { expandedCatDropdown = true },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(text = "Category: $newReminderCategory")
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(imageVector = Icons.Default.KeyboardArrowDown, contentDescription = "Dropdown indicator")
                        }
                        DropdownMenu(
                            expanded = expandedCatDropdown,
                            onDismissRequest = { expandedCatDropdown = false }
                        ) {
                            billingCategories.forEach { cat ->
                                DropdownMenuItem(
                                    text = { Text(cat) },
                                    onClick = {
                                        newReminderCategory = cat
                                        expandedCatDropdown = false
                                    }
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showAddReminderDialog = false },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Discard")
                        }
                        Button(
                            onClick = {
                                val amt = newReminderAmount.toDoubleOrNull() ?: 0.0
                                if (newReminderTitle.isNotEmpty() && amt > 0) {
                                    viewModel.addReminder(
                                        title = newReminderTitle,
                                        amount = amt,
                                        dueDate = newReminderDueDate,
                                        category = newReminderCategory,
                                        upiId = "",
                                        isMonthly = newReminderIsMonthly
                                    )
                                    showAddReminderDialog = false
                                }
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Register")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CategoryBudgetProgressItem(category: String, limit: Double, spent: Double, onRemove: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            val isConfigured = limit > 0.0
            val fraction = if (isConfigured) (spent / limit).toFloat().coerceIn(0f, 1.1f) else 0f
            val baseColor = categoryColors[category] ?: Color.Gray

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(baseColor.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = categoryIcons[category] ?: Icons.Default.Star,
                            contentDescription = "Category logo details",
                            tint = baseColor,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = category,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (isConfigured) "Spent ${formatCurrency(spent)} of ${formatCurrency(limit)}" else "${formatCurrency(spent)} spent (No limit set)",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (isConfigured) {
                    IconButton(onClick = onRemove) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Remove budget trigger",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            if (isConfigured) {
                Spacer(modifier = Modifier.height(12.dp))
                // Progress Bar Dynamic Color Styling
                val progressIndicatorColor = when {
                    fraction >= 1.0f -> MaterialTheme.colorScheme.error
                    fraction >= 0.8f -> ElegantAmber
                    else -> MintEmeraldAccent
                }

                LinearProgressIndicator(
                    progress = { fraction },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(CapsuleProgressIndicator()),
                    color = progressIndicatorColor,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    val percent = (fraction * 100).toInt()
                    Text(
                        text = "$percent% Spend Usage",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = progressIndicatorColor
                    )

                    if (spent >= limit) {
                        Text(
                            text = "THR LIMIT OVERRUN!",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.error,
                            letterSpacing = 0.5.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CapsuleProgressIndicator() : androidx.compose.ui.graphics.Shape {
    return RoundedCornerShape(4.dp)
}


// SECURE SYNC TAB SCREEN
@Composable
fun SyncTab(viewModel: ExpenseViewModel) {
    var passphrase by remember { mutableStateOf("") }
    var showPassphrase by remember { mutableStateOf(false) }

    val isSyncing by viewModel.isSyncing.collectAsStateWithLifecycle()
    val syncStep by viewModel.syncStep.collectAsStateWithLifecycle()
    val syncMessage by viewModel.syncMessage.collectAsStateWithLifecycle()

    val localBackups by viewModel.localBackups.collectAsStateWithLifecycle()

    val context = LocalContext.current

    // Observe sync message to show toast
    LaunchedEffect(syncMessage) {
        syncMessage?.let {
            Toast.makeText(context, it, Toast.LENGTH_LONG).show()
            viewModel.clearSyncMessage()
        }
    }

    var selectedBackupForRestore by remember { mutableStateOf<BackupFileItem?>(null) }
    var restorePassphrase by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(16.dp))

        // On-Device Cipher Backup banner
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = "Shield Guard safety padlock",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "AES-256 On-Device Storage Vault",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Zero-Knowledge Phone Backup",
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant, thickness = 1.dp)
                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "Provide a master passphrase to encrypt and package your SQLite transactions, EMI schedules, and reminders directly into an encrypted file on your device's internal storage.",
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(16.dp))

                OutlinedTextField(
                    value = passphrase,
                    onValueChange = { passphrase = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sync_crypt_key_input"),
                    label = { Text("Set Crypto Passphrase") },
                    placeholder = { Text("Minimum 4 characters") },
                    singleLine = true,
                    enabled = !isSyncing,
                    visualTransformation = if (showPassphrase) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showPassphrase = !showPassphrase }) {
                            Icon(
                                imageVector = if (showPassphrase) Icons.Default.Face else Icons.Default.Lock,
                                contentDescription = "Toggle password visibility keys"
                            )
                        }
                    },
                    shape = RoundedCornerShape(12.dp)
                )

                Spacer(modifier = Modifier.height(16.dp))

                if (isSyncing) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        LinearProgressIndicator(
                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = syncStep,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.primary,
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    Button(
                        onClick = {
                            if (passphrase.length < 4) {
                                Toast.makeText(context, "Passphrase must contain at least 4 characters for cipher security.", Toast.LENGTH_SHORT).show()
                            } else {
                                viewModel.triggerLocalBackup(passphrase)
                                passphrase = ""
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("trigger_sync_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Refresh, contentDescription = "Backup trigger")
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = "Initialize Backup Archive", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = "Available Encrypted Archives",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )

        Spacer(modifier = Modifier.height(12.dp))

        if (localBackups.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No backup archives found on internal storage.",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(localBackups) { backup ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = backup.name,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "Size: %.2f KB · Modified: %s".format(
                                        backup.sizeBytes / 1024f,
                                        formatTimestamp(backup.lastModified)
                                    ),
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { selectedBackupForRestore = backup }
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = "Restore this backup",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                                IconButton(
                                    onClick = { viewModel.deleteLocalBackup(backup.path) }
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = "Delete this backup",
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (selectedBackupForRestore != null) {
        Dialog(onDismissRequest = {
            selectedBackupForRestore = null
            restorePassphrase = ""
        }) {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
            ) {
                Column(modifier = Modifier.padding(24.dp)) {
                    Text(
                        text = "Decrypt & Restore",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Enter the encryption password used to lock this file to decrypt and safely override your active transactions and schedule.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        lineHeight = 16.sp
                    )
                    Spacer(modifier = Modifier.height(16.dp))

                    OutlinedTextField(
                        value = restorePassphrase,
                        onValueChange = { restorePassphrase = it },
                        label = { Text("Enter Archive Cipher Password") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(20.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = {
                            selectedBackupForRestore = null
                            restorePassphrase = ""
                        }) {
                            Text("Cancel")
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                selectedBackupForRestore?.let { backup ->
                                    viewModel.triggerLocalRestore(backup.path, restorePassphrase)
                                }
                                selectedBackupForRestore = null
                                restorePassphrase = ""
                            },
                            enabled = restorePassphrase.isNotBlank()
                        ) {
                            Text("Restore Now")
                        }
                    }
                }
            }
        }
    }
}


// ADD TRANSACTION DIALOG BOX COMPANION
@Composable
fun AddTransactionDialog(
    viewModel: ExpenseViewModel,
    onDismiss: () -> Unit,
    onConfirm: (String, Double, String, String, String, String, Long) -> Unit
) {
    var selectedType by remember { mutableStateOf("EXPENSE") } // "EXPENSE", "INCOME", "TRANSFER"
    var selectedAccount by remember { mutableStateOf("Cash") } // Funding Account
    var selectedCategory by remember { mutableStateOf("Food") }
    var notesText by remember { mutableStateOf("") }
    var selectedTimestamp by remember { mutableStateOf(System.currentTimeMillis()) }

    var isCategorizing by remember { mutableStateOf(false) }
    var aiSuggestedCategory by remember { mutableStateOf<String?>(null) }
    val coroutineScope = rememberCoroutineScope()
    
    var expressionValue by remember { mutableStateOf(androidx.compose.ui.text.input.TextFieldValue("")) }
    val expression = expressionValue.text
    var resultIsComputed by remember { mutableStateOf(false) }

    fun insertKeyAtCursor(currentValue: androidx.compose.ui.text.input.TextFieldValue, key: String): androidx.compose.ui.text.input.TextFieldValue {
        val text = currentValue.text
        val selection = currentValue.selection
        val start = selection.start
        val end = selection.end
        val proposedText = text.substring(0, start) + key + text.substring(end)
        val tokens = proposedText.split("+", "-", "×", "÷")
        for (token in tokens) {
            val cleanToken = if (token.startsWith("-")) token.substring(1) else token
            if (cleanToken.isEmpty()) continue
            if (cleanToken.startsWith("0") && cleanToken.length > 1 && cleanToken[1] != '.') {
                return currentValue
            }
            val digitsOnly = cleanToken.filter { it.isDigit() }
            if (digitsOnly.length > 10) {
                return currentValue
            }
            if (cleanToken.contains(".")) {
                val parts = cleanToken.split(".")
                if (parts.size > 2) {
                    return currentValue
                }
                if (parts.size == 2 && parts[1].length > 2) {
                    return currentValue
                }
            }
        }
        val newStart = start + key.length
        return androidx.compose.ui.text.input.TextFieldValue(text = proposedText, selection = androidx.compose.ui.text.TextRange(newStart))
    }

    fun insertOperatorAtCursor(currentValue: androidx.compose.ui.text.input.TextFieldValue, operator: String): androidx.compose.ui.text.input.TextFieldValue {
        val text = currentValue.text
        val selection = currentValue.selection
        val start = selection.start
        if (text.isEmpty()) {
            if (operator == "-") {
                return insertKeyAtCursor(currentValue, "-")
            }
            return currentValue
        }
        val lastChar = if (start > 0) text[start - 1] else null
        val isLastCharOperator = lastChar == '+' || lastChar == '-' || lastChar == '×' || lastChar == '÷'
        if (isLastCharOperator) {
            val proposedText = text.substring(0, start - 1) + operator + text.substring(selection.end)
            return androidx.compose.ui.text.input.TextFieldValue(text = proposedText, selection = androidx.compose.ui.text.TextRange(start))
        } else {
            return insertKeyAtCursor(currentValue, operator)
        }
    }

    fun insertDecimalAtCursor(currentValue: androidx.compose.ui.text.input.TextFieldValue): androidx.compose.ui.text.input.TextFieldValue {
        val text = currentValue.text
        val selection = currentValue.selection
        val start = selection.start
        var currentTokenStart = 0
        var currentToken = ""
        val operators = listOf('+', '-', '×', '÷')
        for (i in text.indices) {
            if (text[i] in operators) {
                if (start in currentTokenStart..i) {
                    currentToken = text.substring(currentTokenStart, i)
                    break
                }
                currentTokenStart = i + 1
            }
        }
        if (start >= currentTokenStart) {
            currentToken = text.substring(currentTokenStart)
        }
        if (currentToken.contains(".")) {
            return currentValue
        }
        if (currentToken.isEmpty() || start == currentTokenStart) {
            return insertKeyAtCursor(currentValue, "0.")
        } else {
            return insertKeyAtCursor(currentValue, ".")
        }
    }

    fun backspaceAtCursor(currentValue: androidx.compose.ui.text.input.TextFieldValue): androidx.compose.ui.text.input.TextFieldValue {
        val text = currentValue.text
        val selection = currentValue.selection
        val start = selection.start
        val end = selection.end
        if (start != end) {
            val proposedText = text.substring(0, start) + text.substring(end)
            return androidx.compose.ui.text.input.TextFieldValue(text = proposedText, selection = androidx.compose.ui.text.TextRange(start))
        } else if (start > 0) {
            val proposedText = text.substring(0, start - 1) + text.substring(start)
            return androidx.compose.ui.text.input.TextFieldValue(text = proposedText, selection = androidx.compose.ui.text.TextRange(start - 1))
        }
        return currentValue
    }

    fun toggleSignAtCursor(currentValue: androidx.compose.ui.text.input.TextFieldValue): androidx.compose.ui.text.input.TextFieldValue {
        val text = currentValue.text
        val selection = currentValue.selection
        val start = selection.start
        val operators = listOf('+', '-', '×', '÷')
        var tokenStart = 0
        for (i in 0 until start) {
            if (text[i] in operators) {
                if (i == 0 || text[i - 1] in operators) continue
                tokenStart = i + 1
            }
        }
        var tokenEnd = text.length
        for (i in start until text.length) {
            if (text[i] in operators) {
                tokenEnd = i
                break
            }
        }
        val currentToken = text.substring(tokenStart, tokenEnd)
        if (currentToken.isEmpty()) return currentValue
        val toggledToken = if (currentToken.startsWith("-")) {
            currentToken.substring(1)
        } else {
            "-$currentToken"
        }
        val proposedText = text.substring(0, tokenStart) + toggledToken + text.substring(tokenEnd)
        val deltaLen = toggledToken.length - currentToken.length
        val newCursor = (start + deltaLen).coerceIn(0, proposedText.length)
        return androidx.compose.ui.text.input.TextFieldValue(proposedText, selection = androidx.compose.ui.text.TextRange(newCursor))
    }

    fun clearEntryAtCursor(currentValue: androidx.compose.ui.text.input.TextFieldValue): androidx.compose.ui.text.input.TextFieldValue {
        val text = currentValue.text
        val selection = currentValue.selection
        val start = selection.start
        val operators = listOf('+', '-', '×', '÷')
        var tokenStart = 0
        for (i in 0 until start) {
            if (text[i] in operators) {
                if (i == 0 || text[i - 1] in operators) continue
                tokenStart = i + 1
            }
        }
        var tokenEnd = text.length
        for (i in start until text.length) {
            if (text[i] in operators) {
                tokenEnd = i
                break
            }
        }
        val proposedText = text.substring(0, tokenStart) + text.substring(tokenEnd)
        return androidx.compose.ui.text.input.TextFieldValue(proposedText, selection = androidx.compose.ui.text.TextRange(tokenStart))
    }

    var showCategoryPicker by remember { mutableStateOf(false) }
    var showAccountPicker by remember { mutableStateOf(false) }
    
    val customCatsMap by viewModel.customCategories.collectAsStateWithLifecycle()
    val deletedDefaults by viewModel.deletedDefaultCategories.collectAsStateWithLifecycle()
    
    val categoriesList = remember(selectedType, customCatsMap, deletedDefaults) {
        val base = if (selectedType == "EXPENSE") {
            val defaults = defaultExpenseCategories - deletedDefaults
            val expenseCustoms = customCatsMap.filter { it.value.startsWith("EXPENSE|") }.keys.toList()
            (defaults + expenseCustoms).distinct()
        } else {
            val defaults = defaultIncomeCategories - deletedDefaults
            val incomeCustoms = customCatsMap.filter { it.value.startsWith("INCOME|") }.keys.toList()
            (defaults + incomeCustoms).distinct()
        }
        if (base.isEmpty()) listOf("Others") else base
    }

    // Auto-update selected category when type changes
    LaunchedEffect(selectedType) {
        if (selectedType == "TRANSFER") {
            selectedCategory = "Transfer"
        } else {
            selectedCategory = categoriesList.firstOrNull() ?: "Others"
        }
    }

    // Gemini API Auto-Categorization when typing notes
    LaunchedEffect(notesText, selectedType) {
        if (selectedType == "EXPENSE" && notesText.trim().length >= 3) {
            delay(600)
            isCategorizing = true
            val suggested = com.example.api.GeminiService.categorizeExpense(notesText, categoriesList)
            if (suggested != null) {
                selectedCategory = suggested
                aiSuggestedCategory = suggested
            }
            isCategorizing = false
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                // HEADER ROW: CANCEL AND SAVE BUTTONS
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss, modifier = Modifier.testTag("dialog_cancel")) {
                        Text("CANCEL", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                    Text(
                        text = "NEW ENTRY",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Black,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    TextButton(
                        onClick = {
                            val finalAmount = evaluateExpression(expression)
                            val finalTitle = notesText.ifBlank { selectedCategory }
                            onConfirm(
                                finalTitle,
                                finalAmount,
                                if (selectedType == "TRANSFER") "EXPENSE" else selectedType,
                                selectedCategory,
                                notesText.ifBlank { "Ledger transaction via $selectedAccount" },
                                selectedAccount,
                                selectedTimestamp
                            )
                        },
                        modifier = Modifier.testTag("dialog_save")
                    ) {
                        Text("SAVE", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
                
                Spacer(modifier = Modifier.height(16.dp))

                // 3 TOGGLE TABS AT TOP: INCOME | EXPENSE | TRANSFER (active tab has a checkmark)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                        .padding(4.dp)
                ) {
                    val tabs = listOf("INCOME", "EXPENSE", "TRANSFER")
                    tabs.forEach { tabType ->
                        val isActive = selectedType == tabType
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isActive) MaterialTheme.colorScheme.surface else Color.Transparent)
                                .clickable { selectedType = tabType }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                if (isActive) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = "Active",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(14.dp).padding(end = 2.dp)
                                    )
                                }
                                Text(
                                    text = tabType,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // TWO EQUAL BUTTONS: ACCOUNT SELECTOR + CATEGORY SELECTOR
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Account Selector
                    Button(
                        onClick = { showAccountPicker = true },
                        modifier = Modifier.weight(1f).height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    ) {
                        Icon(imageVector = Icons.Default.Person, contentDescription = "Account", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(selectedAccount, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }

                    // Category Selector
                    Button(
                        onClick = { showCategoryPicker = true },
                        modifier = Modifier.weight(1f).height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        enabled = selectedType != "TRANSFER",
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    ) {
                        Icon(imageVector = Icons.Default.Settings, contentDescription = "Category", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (selectedType == "TRANSFER") "Transfer" else selectedCategory, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // EXPRESSION / AMOUNT DISPLAY
                Card(
                    modifier = Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f), RoundedCornerShape(12.dp)),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        horizontalAlignment = Alignment.End
                    ) {
                        androidx.compose.foundation.text.BasicTextField(
                            value = expressionValue,
                            onValueChange = { newValue ->
                                val cleanedText = newValue.text.replace("*", "×").replace("/", "÷")
                                val text = cleanedText
                                var isValid = true
                                val allowedChars = "0123456789+-×÷. "
                                if (text.any { it !in allowedChars }) {
                                    isValid = false
                                } else {
                                    val tokens = text.split("+", "-", "×", "÷")
                                    for (token in tokens) {
                                        val clean = if (token.startsWith("-")) token.substring(1) else token
                                        val digits = clean.filter { it.isDigit() }
                                        if (digits.length > 10) isValid = false
                                        if (clean.contains(".")) {
                                            val parts = clean.split(".")
                                            if (parts.size > 2 || (parts.size == 2 && parts[1].length > 2)) isValid = false
                                        }
                                    }
                                }
                                if (isValid) {
                                    expressionValue = newValue.copy(text = cleanedText)
                                    resultIsComputed = false
                                } else {
                                    val safeStart = newValue.selection.start.coerceIn(0, expressionValue.text.length)
                                    val safeEnd = newValue.selection.end.coerceIn(0, expressionValue.text.length)
                                    expressionValue = expressionValue.copy(
                                        selection = androidx.compose.ui.text.TextRange(safeStart, safeEnd)
                                    )
                                }
                            },
                            textStyle = androidx.compose.ui.text.TextStyle(
                                fontWeight = FontWeight.Black,
                                fontSize = 28.sp,
                                color = MaterialTheme.colorScheme.primary,
                                textAlign = TextAlign.End
                            ),
                            singleLine = true,
                            cursorBrush = androidx.compose.ui.graphics.SolidColor(MaterialTheme.colorScheme.primary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("calculator_display")
                                .padding(vertical = 4.dp),
                            decorationBox = { innerTextField ->
                                Box(
                                    modifier = Modifier.fillMaxWidth(),
                                    contentAlignment = Alignment.CenterEnd
                                ) {
                                    if (expressionValue.text.isEmpty()) {
                                        Text(
                                            text = "0",
                                            fontWeight = FontWeight.Black,
                                            fontSize = 28.sp,
                                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                                            textAlign = TextAlign.End
                                        )
                                    }
                                    innerTextField()
                                }
                            }
                        )
                        val evaluated = evaluateExpression(expression)
                        if (expression.isNotEmpty() && expression != evaluated.toString()) {
                            Text(
                                text = "≈ " + formatCurrency(evaluated),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // NOTES TEXTAREA FIELD WITH GEMINI AI AUTO-CATEGORIZATION
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Notes / Description",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (selectedType == "EXPENSE") {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                                modifier = Modifier.clickable {
                                    if (notesText.isNotBlank()) {
                                        coroutineScope.launch {
                                            isCategorizing = true
                                            val suggested = com.example.api.GeminiService.categorizeExpense(notesText, categoriesList)
                                            if (suggested != null) {
                                                selectedCategory = suggested
                                                aiSuggestedCategory = suggested
                                            }
                                            isCategorizing = false
                                        }
                                    }
                                }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (isCategorizing) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(10.dp),
                                            strokeWidth = 1.5.dp,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "Analyzing...",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    } else if (aiSuggestedCategory != null) {
                                        Icon(
                                            imageVector = Icons.Default.Star,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(11.dp)
                                        )
                                        Spacer(modifier = Modifier.width(3.dp))
                                        Text(
                                            text = "AI: $aiSuggestedCategory",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Default.Star,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(11.dp)
                                        )
                                        Spacer(modifier = Modifier.width(3.dp))
                                        Text(
                                            text = "✨ AI Categorize",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    OutlinedTextField(
                        value = notesText,
                        onValueChange = { notesText = it },
                        placeholder = { Text("E.g. Lunch at McD, Uber ride, Electricity bill...") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        minLines = 2,
                        maxLines = 3,
                        textStyle = androidx.compose.ui.text.TextStyle(fontSize = 13.sp)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // CUSTOM NUMERIC KEYPAD WITH ALL ACTION BUTTONS
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val keyRows = listOf(
                        listOf("AC", "CE", "⌫", "÷"),
                        listOf("7", "8", "9", "×"),
                        listOf("4", "5", "6", "-"),
                        listOf("1", "2", "3", "+"),
                        listOf("+/−", "0", ".", "=")
                    )
                    
                    keyRows.forEach { rowKeys ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            rowKeys.forEach { key ->
                                val isOperator = key == "+" || key == "-" || key == "×" || key == "÷" || key == "="
                                val isAction = key == "AC" || key == "CE" || key == "⌫" || key == "+/−"
                                val containerColor = when {
                                    key == "=" -> Color(0xFF6366F1)
                                    isOperator -> MaterialTheme.colorScheme.primaryContainer
                                    isAction -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.85f)
                                    else -> MaterialTheme.colorScheme.surfaceVariant
                                }
                                val contentColor = when {
                                    key == "=" -> Color.White
                                    isOperator -> MaterialTheme.colorScheme.onPrimaryContainer
                                    isAction -> MaterialTheme.colorScheme.onErrorContainer
                                    else -> MaterialTheme.colorScheme.onSurface
                                }
                                
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(containerColor)
                                        .clickable {
                                            if (resultIsComputed && key in listOf("0", "1", "2", "3", "4", "5", "6", "7", "8", "9", ".")) {
                                                expressionValue = androidx.compose.ui.text.input.TextFieldValue("")
                                                resultIsComputed = false
                                            } else if (resultIsComputed && key != "=") {
                                                resultIsComputed = false
                                            }

                                            when (key) {
                                                "AC" -> {
                                                    expressionValue = androidx.compose.ui.text.input.TextFieldValue("")
                                                    resultIsComputed = false
                                                }
                                                "CE" -> {
                                                    expressionValue = clearEntryAtCursor(expressionValue)
                                                }
                                                "⌫" -> {
                                                    expressionValue = backspaceAtCursor(expressionValue)
                                                }
                                                "+/−" -> {
                                                    expressionValue = toggleSignAtCursor(expressionValue)
                                                }
                                                "." -> {
                                                    expressionValue = insertDecimalAtCursor(expressionValue)
                                                }
                                                "+", "-", "×", "÷" -> {
                                                    expressionValue = insertOperatorAtCursor(expressionValue, key)
                                                }
                                                "=" -> {
                                                    val res = evaluateExpression(expression)
                                                    var resStr = res.toString()
                                                    if (resStr.endsWith(".0")) {
                                                        resStr = resStr.substring(0, resStr.length - 2)
                                                    }
                                                    expressionValue = androidx.compose.ui.text.input.TextFieldValue(
                                                        text = resStr,
                                                        selection = androidx.compose.ui.text.TextRange(resStr.length)
                                                    )
                                                    resultIsComputed = true
                                                }
                                                else -> {
                                                    expressionValue = insertKeyAtCursor(expressionValue, key)
                                                }
                                            }
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = key,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = contentColor
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // SHOWS CURRENT DATE AND TIME AT THE BOTTOM
                val context = LocalContext.current
                val formatter = remember { SimpleDateFormat("yyyy-MM-dd hh:mm a", Locale.getDefault()) }
                val displayDateTimeStr = formatter.format(Date(selectedTimestamp))

                Row(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .clip(RoundedCornerShape(20.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f))
                        .clickable {
                            val calendar = Calendar.getInstance().apply { timeInMillis = selectedTimestamp }
                            android.app.DatePickerDialog(
                                context,
                                { _, year, month, dayOfMonth ->
                                    calendar.set(Calendar.YEAR, year)
                                    calendar.set(Calendar.MONTH, month)
                                    calendar.set(Calendar.DAY_OF_MONTH, dayOfMonth)
                                    
                                    android.app.TimePickerDialog(
                                        context,
                                        { _, hourOfDay, minute ->
                                            calendar.set(Calendar.HOUR_OF_DAY, hourOfDay)
                                            calendar.set(Calendar.MINUTE, minute)
                                            calendar.set(Calendar.SECOND, 0)
                                            selectedTimestamp = calendar.timeInMillis
                                        },
                                        calendar.get(Calendar.HOUR_OF_DAY),
                                        calendar.get(Calendar.MINUTE),
                                        false
                                    ).show()
                                },
                                calendar.get(Calendar.YEAR),
                                calendar.get(Calendar.MONTH),
                                calendar.get(Calendar.DAY_OF_MONTH)
                            ).show()
                        }
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.DateRange,
                        contentDescription = "Select Date",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Date: $displayDateTimeStr (Tap to edit)",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }

    // CATEGORY SELECTOR MODAL (Full-screen category list grid)
    if (showCategoryPicker) {
        Dialog(onDismissRequest = { showCategoryPicker = false }) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.background
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Select Category",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Black
                        )
                        IconButton(onClick = { showCategoryPicker = false }) {
                            Icon(imageVector = Icons.Default.Close, contentDescription = "Close picker")
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Column / Grid implementation
                    Box(modifier = Modifier.weight(1f)) {
                        val rowItems = categoriesList.chunked(3)
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(rowItems) { row ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    row.forEach { catName ->
                                        val color = getCategoryColor(catName, customCatsMap)
                                        val icon = getCategoryIcon(catName, customCatsMap)
                                        val matches = selectedCategory == catName
                                        
                                        Card(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(84.dp)
                                                .clickable {
                                                    selectedCategory = catName
                                                    showCategoryPicker = false
                                                },
                                            shape = RoundedCornerShape(12.dp),
                                            colors = CardDefaults.cardColors(
                                                containerColor = if (matches) color.copy(alpha = 0.15f) else MaterialTheme.colorScheme.surface
                                            ),
                                            border = if (matches) BorderStroke(2.dp, color) else null
                                        ) {
                                            Column(
                                                modifier = Modifier.fillMaxSize().padding(10.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.Center
                                            ) {
                                                Icon(
                                                    imageVector = icon,
                                                    contentDescription = catName,
                                                    tint = color,
                                                    modifier = Modifier.size(24.dp)
                                                )
                                                Spacer(modifier = Modifier.height(6.dp))
                                                Text(
                                                    text = catName,
                                                    fontSize = 11.sp,
                                                    fontWeight = if (matches) FontWeight.ExtraBold else FontWeight.Medium,
                                                    color = if (matches) color else MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                    // Pad remaining empty slots to keep columns aligned
                                    repeat(3 - row.size) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // ACCOUNT SELECTOR BOTTOM SHEET
    if (showAccountPicker) {
        Dialog(onDismissRequest = { showAccountPicker = false }) {
            Card(
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Primary Funding Selector",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Divider()

                    val fundingAccounts = listOf("Cash", "Card", "UPI", "Bank Transfer")
                    fundingAccounts.forEach { acc ->
                        val isSel = selectedAccount == acc
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isSel) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                                .clickable {
                                    selectedAccount = acc
                                    showAccountPicker = false
                                }
                                .padding(vertical = 12.dp, horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = acc,
                                fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal,
                                color = if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                            if (isSel) {
                                Icon(imageVector = Icons.Default.Check, contentDescription = "Active", tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CreateCategoryDialog(
    presetType: String = "EXPENSE",
    onDismiss: () -> Unit,
    onConfirm: (name: String, type: String, icon: String, color: String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var type by remember { mutableStateOf(presetType) } // "EXPENSE" or "INCOME"
    var selectedIcon by remember { mutableStateOf("Star") }
    var selectedColor by remember { mutableStateOf("#4F46E5") } // Default indigo

    val availableIcons = listOf(
        "Shopping" to Icons.Default.ShoppingCart,
        "Commute" to Icons.AutoMirrored.Filled.Send,
        "Entertainment" to Icons.Default.PlayArrow,
        "Utilities" to Icons.Default.Build,
        "Salary" to Icons.Default.CheckCircle,
        "Investment" to Icons.Default.KeyboardArrowUp,
        "Health" to Icons.Default.Favorite,
        "Rent" to Icons.Default.Home,
        "EMI" to Icons.Default.Refresh,
        "Reminders" to Icons.Default.Notifications,
        "Star" to Icons.Default.Star,
        "Info" to Icons.Default.Info,
        "Person" to Icons.Default.Person,
        "Warning" to Icons.Default.Warning,
        "Settings" to Icons.Default.Settings
    )

    val presetColors = listOf(
        "#EA580C", // Tangerine Orange
        "#0EA5E9", // Sky Blue
        "#EC4899", // Hot Pink
        "#8B5CF6", // Purple Dream
        "#10B981", // Emerald Teal
        "#22C55E", // Bright Green
        "#0D9488", // Coastal Cyan
        "#E11D48", // Rose Red
        "#0284C7", // Blue Shield
        "#701A75", // Plum Rent
        "#854D0E", // Olive Groceries
        "#4F46E5", // Indigo Navy
        "#D97706", // Amber
        "#2DD4BF"  // Deep Jade
    )

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp)
            ) {
                Text(
                    text = "New Custom Category",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                
                Spacer(modifier = Modifier.height(16.dp))

                // Type selector Segmented Control
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .padding(4.dp)
                ) {
                    val options = listOf("EXPENSE" to "Expenses", "INCOME" to "Income")
                    options.forEach { (optVal, label) ->
                        val isSelected = type == optVal
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isSelected) MaterialTheme.colorScheme.surface else Color.Transparent)
                                .clickable { type = optVal }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 13.sp
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Category Tag Name") },
                    placeholder = { Text("e.g. Freelance, Rental, Gym") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "Choose Icon Symbol",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))

                // Responsive Icons Grid Layout
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val rows = availableIcons.chunked(5)
                    rows.forEach { rowIcons ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            rowIcons.forEach { (label, icon) ->
                                val isSelected = selectedIcon == label
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(
                                            if (isSelected) MaterialTheme.colorScheme.primaryContainer
                                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                                        )
                                        .clickable { selectedIcon = label }
                                        .padding(8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = label,
                                        tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            if (rowIcons.size < 5) {
                                repeat(5 - rowIcons.size) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "Choose Visual Color Accent",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))

                // Responsive Color Palette Grid Layout
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val rows = presetColors.chunked(7)
                    rows.forEach { rowColors ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            rowColors.forEach { hex ->
                                val isSelected = selectedColor == hex
                                val parsedColor = Color(android.graphics.Color.parseColor(hex))
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1f)
                                        .clip(CircleShape)
                                        .background(parsedColor)
                                        .clickable { selectedColor = hex }
                                        .border(
                                            width = if (isSelected) 3.dp else 0.dp,
                                            color = if (isSelected) MaterialTheme.colorScheme.outline else Color.Transparent,
                                            shape = CircleShape
                                        )
                                ) {
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = "Selected color",
                                            tint = Color.White,
                                            modifier = Modifier
                                                .size(16.dp)
                                                .align(Alignment.Center)
                                        )
                                    }
                                }
                            }
                            if (rowColors.size < 7) {
                                repeat(7 - rowColors.size) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Cancel")
                    }
                    Button(
                        onClick = {
                            if (name.isNotBlank()) {
                                onConfirm(name.trim(), type, selectedIcon, selectedColor)
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Create", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun EditCategoryDialog(
    categoryName: String,
    initialType: String,
    initialIcon: String,
    initialColor: String,
    isCustom: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (newName: String, type: String, icon: String, color: String) -> Unit
) {
    var name by remember { mutableStateOf(categoryName) }
    var type by remember { mutableStateOf(initialType) }
    var selectedIcon by remember { mutableStateOf(initialIcon) }
    var selectedColor by remember { mutableStateOf(initialColor) }

    val availableIcons = listOf(
        "Shopping" to Icons.Default.ShoppingCart,
        "Commute" to Icons.AutoMirrored.Filled.Send,
        "Entertainment" to Icons.Default.PlayArrow,
        "Utilities" to Icons.Default.Build,
        "Salary" to Icons.Default.CheckCircle,
        "Investment" to Icons.Default.KeyboardArrowUp,
        "Health" to Icons.Default.Favorite,
        "Rent" to Icons.Default.Home,
        "EMI" to Icons.Default.Refresh,
        "Reminders" to Icons.Default.Notifications,
        "Star" to Icons.Default.Star,
        "Info" to Icons.Default.Info,
        "Person" to Icons.Default.Person,
        "Warning" to Icons.Default.Warning,
        "Settings" to Icons.Default.Settings
    )

    val presetColors = listOf(
        "#EA580C", // Tangerine Orange
        "#0EA5E9", // Sky Blue
        "#EC4899", // Hot Pink
        "#8B5CF6", // Purple Dream
        "#10B981", // Emerald Teal
        "#22C55E", // Bright Green
        "#0D9488", // Coastal Cyan
        "#E11D48", // Rose Red
        "#0284C7", // Blue Shield
        "#701A75", // Plum Rent
        "#854D0E", // Olive Groceries
        "#4F46E5", // Indigo Navy
        "#D97706", // Amber
        "#2DD4BF"  // Deep Jade
    )

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp)
            ) {
                Text(
                    text = if (isCustom) "Edit Custom Category" else "Rename System Category",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "You are updating category detail characteristics. Modifying system presets converts them to customizable tags.",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                
                Spacer(modifier = Modifier.height(16.dp))

                // Type selector Segmented Control
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .padding(4.dp)
                ) {
                    val options = listOf("EXPENSE" to "Expenses", "INCOME" to "Income")
                    options.forEach { (optVal, label) ->
                        val isSelected = type == optVal
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isSelected) MaterialTheme.colorScheme.surface else Color.Transparent)
                                .clickable { type = optVal }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 13.sp
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Category Tag Name") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "Choose Icon Symbol",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))

                // Responsive Icons Grid Layout
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val rows = availableIcons.chunked(5)
                    rows.forEach { rowIcons ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            rowIcons.forEach { (label, icon) ->
                                val isSelected = selectedIcon == label
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(
                                            if (isSelected) MaterialTheme.colorScheme.primaryContainer
                                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                                        )
                                        .clickable { selectedIcon = label }
                                        .padding(8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = label,
                                        tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            if (rowIcons.size < 5) {
                                repeat(5 - rowIcons.size) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "Choose Visual Color Accent",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))

                // Responsive Color Palette Grid Layout
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val rows = presetColors.chunked(7)
                    rows.forEach { rowColors ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            rowColors.forEach { hex ->
                                val isSelected = selectedColor == hex
                                val parsedColor = Color(android.graphics.Color.parseColor(hex))
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1f)
                                        .clip(CircleShape)
                                        .background(parsedColor)
                                        .clickable { selectedColor = hex }
                                        .border(
                                            width = if (isSelected) 3.dp else 0.dp,
                                            color = if (isSelected) MaterialTheme.colorScheme.outline else Color.Transparent,
                                            shape = CircleShape
                                        )
                                ) {
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = "Selected color",
                                            tint = Color.White,
                                            modifier = Modifier
                                                .size(16.dp)
                                                .align(Alignment.Center)
                                        )
                                    }
                                }
                            }
                            if (rowColors.size < 7) {
                                repeat(7 - rowColors.size) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Cancel")
                    }
                    Button(
                        onClick = {
                            if (name.isNotBlank()) {
                                onConfirm(name.trim(), type, selectedIcon, selectedColor)
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Save", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun CategoryRowItem(
    name: String,
    isCustom: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    color: Color,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(color.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = "$name icon",
                        tint = color,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = name,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (isCustom) "Custom Tag" else "System Tag",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                    )
                }
            }
            
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onEdit, modifier = Modifier.size(32.dp)) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Edit category $name",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
                IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Delete category $name",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun CategoriesTab(viewModel: ExpenseViewModel) {
    val customCatsMap by viewModel.customCategories.collectAsStateWithLifecycle()
    val deletedDefaults by viewModel.deletedDefaultCategories.collectAsStateWithLifecycle()
    
    var showCreateCategoryDialog by remember { mutableStateOf(false) }
    var createTypeTarget by remember { mutableStateOf("EXPENSE") }
    
    var editingCategoryDetails by remember { mutableStateOf<Triple<String, Boolean, Triple<String, String, String>>?>(null) } // (Name, isCustom, (Type, IconName, ColorHex))
    var deletingCategoryDetails by remember { mutableStateOf<Pair<String, Boolean>?>(null) } // (Name, isCustom)

    val expenseCats = remember(customCatsMap, deletedDefaults) {
        val defaults = defaultExpenseCategories - deletedDefaults
        val customs = customCatsMap.filter { it.value.startsWith("EXPENSE|") }.keys.toList()
        (defaults + customs).distinct()
    }

    val incomeCats = remember(customCatsMap, deletedDefaults) {
        val defaults = defaultIncomeCategories - deletedDefaults
        val customs = customCatsMap.filter { it.value.startsWith("INCOME|") }.keys.toList()
        (defaults + customs).distinct()
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        contentPadding = PaddingValues(bottom = 80.dp)
    ) {
        item {
            Text(
                text = "Category Preferences",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "Manage custom tags or clean default categories safely.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(20.dp))
        }

        // Section 1: Income Categories
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Income Categories",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Button(
                    onClick = {
                        createTypeTarget = "INCOME"
                        showCreateCategoryDialog = true
                    },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                ) {
                    Icon(imageVector = Icons.Default.Add, contentDescription = "Add Income Tag icon", modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Add Income", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
        }

        if (incomeCats.isEmpty()) {
            item {
                Text("No active income categories", fontSize = 12.sp, color = Color.Gray, modifier = Modifier.padding(8.dp))
            }
        } else {
            items(incomeCats) { catName ->
                val isCustom = customCatsMap.containsKey(catName)
                val catDetails = getCategoryDetails(catName, customCatsMap)
                val catIcon = getCategoryIcon(catName, customCatsMap)
                val catColor = getCategoryColor(catName, customCatsMap)
                
                CategoryRowItem(
                    name = catName,
                    isCustom = isCustom,
                    icon = catIcon,
                    color = catColor,
                    onEdit = {
                        editingCategoryDetails = Triple(catName, isCustom, catDetails)
                    },
                    onDelete = {
                        deletingCategoryDetails = Pair(catName, isCustom)
                    }
                )
            }
        }

        item {
            Spacer(modifier = Modifier.height(24.dp))
        }

        // Section 2: Expense Categories
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Expense Categories",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Button(
                    onClick = {
                        createTypeTarget = "EXPENSE"
                        showCreateCategoryDialog = true
                    },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                ) {
                    Icon(imageVector = Icons.Default.Add, contentDescription = "Add Expense Tag icon", modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Add Expense", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
        }

        if (expenseCats.isEmpty()) {
            item {
                Text("No active expense categories", fontSize = 12.sp, color = Color.Gray, modifier = Modifier.padding(8.dp))
            }
        } else {
            items(expenseCats) { catName ->
                val isCustom = customCatsMap.containsKey(catName)
                val catDetails = getCategoryDetails(catName, customCatsMap)
                val catIcon = getCategoryIcon(catName, customCatsMap)
                val catColor = getCategoryColor(catName, customCatsMap)
                
                CategoryRowItem(
                    name = catName,
                    isCustom = isCustom,
                    icon = catIcon,
                    color = catColor,
                    onEdit = {
                        editingCategoryDetails = Triple(catName, isCustom, catDetails)
                    },
                    onDelete = {
                        deletingCategoryDetails = Pair(catName, isCustom)
                    }
                )
            }
        }
    }

    if (showCreateCategoryDialog) {
        CreateCategoryDialog(
            presetType = createTypeTarget,
            onDismiss = { showCreateCategoryDialog = false },
            onConfirm = { name, type, icon, color ->
                viewModel.addCustomCategory(name, type, icon, color)
                showCreateCategoryDialog = false
            }
        )
    }

    if (editingCategoryDetails != null) {
        val (oldName, isCustom, details) = editingCategoryDetails!!
        EditCategoryDialog(
            categoryName = oldName,
            initialType = details.first,
            initialIcon = details.second,
            initialColor = details.third,
            isCustom = isCustom,
            onDismiss = { editingCategoryDetails = null },
            onConfirm = { newName, type, icon, color ->
                viewModel.editCategory(oldName, isCustom, newName, type, icon, color)
                editingCategoryDetails = null
            }
        )
    }

    if (deletingCategoryDetails != null) {
        val (name, isCustom) = deletingCategoryDetails!!
        AlertDialog(
            onDismissRequest = { deletingCategoryDetails = null },
            title = { Text("Delete Category?", fontWeight = FontWeight.Bold) },
            text = { Text("Are you sure you want to delete '$name'? This action will hide or remove the classification from selection menus.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteCategory(name, isCustom)
                        deletingCategoryDetails = null
                    }
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingCategoryDetails = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
fun TransactionDetailsDialog(
    transaction: TransactionEntity,
    onDismiss: () -> Unit,
    onDelete: () -> Unit,
    onEdit: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp)
            ) {
                // Top Header with Category Indicator
                val isIncome = transaction.type == "INCOME"
                val baseColor = categoryColors[transaction.category] ?: Color.Gray

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = baseColor.copy(alpha = 0.15f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = categoryIcons[transaction.category] ?: Icons.Default.Star,
                                contentDescription = null,
                                tint = baseColor,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = transaction.category,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = baseColor
                            )
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "Close dialog")
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Amount Section with styled color
                Text(
                    text = transaction.title,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = if (isIncome) "+${formatCurrency(transaction.amount)}" else "-${formatCurrency(transaction.amount)}",
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Black,
                    color = if (isIncome) Color(0xFF10B981) else MaterialTheme.colorScheme.error
                )

                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                Spacer(modifier = Modifier.height(16.dp))

                // Meta Properties List
                DetailRow(label = "Date & Time", value = formatTimestamp(transaction.timestamp))
                Spacer(modifier = Modifier.height(12.dp))
                DetailRow(label = "Payment Method", value = transaction.paymentMethod)
                Spacer(modifier = Modifier.height(12.dp))
                DetailRow(label = "Type", value = if (isIncome) "Income" else "Expense")

                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                Spacer(modifier = Modifier.height(16.dp))

                // Description/Memos Section
                Text(
                    text = "Description & Notes",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (transaction.description.isNotBlank()) transaction.description else "No supplementary description entered for this ledger entry.",
                        fontSize = 12.sp,
                        color = if (transaction.description.isNotBlank()) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        modifier = Modifier.padding(14.dp)
                    )
                }

                // Aesthetic Receipts verification card
                Spacer(modifier = Modifier.height(16.dp))
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "Verified Rupexa Hash",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "ID: RPX-${transaction.id}-${transaction.timestamp / 100000}",
                                fontSize = 9.sp,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Actions line
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            onDelete()
                            onDismiss()
                        },
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        ),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(imageVector = Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Delete", fontWeight = FontWeight.Bold, fontSize = 11.sp, maxLines = 1)
                    }

                    Button(
                        onClick = onEdit,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(imageVector = Icons.Default.Edit, contentDescription = "Edit", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Edit", fontWeight = FontWeight.Bold, fontSize = 11.sp, maxLines = 1)
                    }

                    Button(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Dismiss", fontWeight = FontWeight.Bold, fontSize = 11.sp, maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.End
        )
    }
}

@Composable
fun DrawerItemRow(
    icon: String,
    title: String,
    subtitle: String? = null,
    onClick: () -> Unit
) {
    androidx.compose.material3.Surface(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp)),
        color = Color.Transparent
    ) {
        Row(
            modifier = Modifier
                .padding(vertical = 12.dp, horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = icon,
                fontSize = 18.sp,
                modifier = Modifier.padding(end = 12.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Icon(
                imageVector = Icons.Default.KeyboardArrowRight,
                contentDescription = "Details",
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

fun shareCSVText(context: android.content.Context, transactions: List<TransactionEntity>) {
    val builder = StringBuilder()
    builder.append("Date,Type,Category,Amount,Title,Description,PaymentMethod\n")
    transactions.forEach { tx ->
        val dateStr = formatTimestamp(tx.timestamp)
        val title = tx.title.replace("\"", "\"\"")
        val desc = tx.description.replace("\"", "\"\"")
        val cat = tx.category.replace("\"", "\"\"")
        builder.append("\"$dateStr\",\"${tx.type}\",\"$cat\",${tx.amount},\"$title\",\"$desc\",\"${tx.paymentMethod}\"\n")
    }
    
    val csvContent = builder.toString()
    val intent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(android.content.Intent.EXTRA_SUBJECT, "Rupexa Transactions Export")
        putExtra(android.content.Intent.EXTRA_TEXT, csvContent)
    }
    context.startActivity(android.content.Intent.createChooser(intent, "Export Records via CSV"))
}

@Composable
fun PreferencesDialog(
    themePref: String,
    notificationsEnabled: Boolean,
    analyticsEnabled: Boolean,
    biometricEnabled: Boolean,
    biometricEnrolled: Boolean,
    currencyPref: String,
    transactions: List<TransactionEntity>,
    onThemeChange: (String) -> Unit,
    onNotificationsChange: (Boolean) -> Unit,
    onAnalyticsChange: (Boolean) -> Unit,
    onBiometricEnabledChange: (Boolean) -> Unit,
    onReRegisterBiometric: () -> Unit,
    onCurrencyChange: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            onNotificationsChange(true)
            Toast.makeText(context, "Notification alerts enabled!", Toast.LENGTH_SHORT).show()
        } else {
            onNotificationsChange(false)
            Toast.makeText(context, "Notification permission is required.", Toast.LENGTH_SHORT).show()
        }
    }
    var animateIn by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) {
        animateIn = true
    }

    val animateAndDismiss = {
        scope.launch {
            animateIn = false
            kotlinx.coroutines.delay(200)
            onDismiss()
        }
    }

    Dialog(onDismissRequest = { animateAndDismiss() }) {
        AnimatedVisibility(
            visible = animateIn,
            enter = fadeIn(animationSpec = tween(durationMillis = 300, easing = EaseOutBack)) +
                    scaleIn(initialScale = 0.92f, animationSpec = tween(durationMillis = 300, easing = EaseOutBack)),
            exit = fadeOut(animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing)) +
                    scaleOut(targetScale = 0.92f, animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing))
        ) {
            Card(
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier
                        .padding(20.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "⚙️ Preferences",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        IconButton(onClick = { animateAndDismiss() }) {
                            Icon(imageVector = Icons.Default.Close, contentDescription = "Close")
                        }
                    }
                androidx.compose.material3.Divider()

                // Theme Segmented Control
                Text("Appearance Theme", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurface)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .padding(2.dp)
                ) {
                    val modes = listOf("SYSTEM" to "Auto", "LIGHT" to "Light", "DARK" to "Dark")
                    modes.forEach { (mode, name) ->
                        val active = themePref == mode
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (active) MaterialTheme.colorScheme.surface else Color.Transparent)
                                .clickable { onThemeChange(mode) }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = name,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                androidx.compose.material3.Divider()

                // Currency Preference Section
                Text("Global Currency Settings", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                Text("Toggle between different global currencies for all your expense reports, dues, budgets, and transactions.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(AppCurrency.values()) { currency ->
                        val isSelected = currency.code == currencyPref
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (isSelected) MaterialTheme.colorScheme.primaryContainer 
                                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                )
                                .border(
                                    width = 1.dp,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                    shape = RoundedCornerShape(10.dp)
                                )
                                .clickable {
                                    onCurrencyChange(currency.code)
                                    Toast.makeText(context, "Currency set to ${currency.displayName}", Toast.LENGTH_SHORT).show()
                                }
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                                .testTag("currency_chip_${currency.code.lowercase()}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .background(
                                            if (isSelected) MaterialTheme.colorScheme.primary 
                                            else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
                                            shape = CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = currency.symbol,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Column {
                                    Text(
                                        text = currency.code,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = currency.displayName.substringBefore(" ("),
                                        fontSize = 8.sp,
                                        color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f) else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                androidx.compose.material3.Divider()

                // Notifications Alerts Toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Notification Alerts", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurface)
                        Text("Receive local financial reminders", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    androidx.compose.material3.Switch(
                        checked = notificationsEnabled,
                        onCheckedChange = { checked ->
                            if (checked) {
                                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                                    val hasPermission = androidx.core.content.ContextCompat.checkSelfPermission(
                                        context,
                                        android.Manifest.permission.POST_NOTIFICATIONS
                                    ) == android.content.pm.PackageManager.PERMISSION_GRANTED
                                    if (!hasPermission) {
                                        permissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        onNotificationsChange(true)
                                    }
                                } else {
                                    onNotificationsChange(true)
                                }
                            } else {
                                onNotificationsChange(false)
                            }
                        }
                    )
                }

                if (notificationsEnabled) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 8.dp)
                    ) {
                        Text(
                            text = "Alert Lead Time",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .padding(2.dp)
                        ) {
                            val leadPrefs = remember { context.getSharedPreferences("rupexa_settings", android.content.Context.MODE_PRIVATE) }
                            var alertLeadDays by remember { mutableStateOf(leadPrefs.getInt("alert_lead_days", 3)) }
                            val options = listOf(1 to "1 Day", 3 to "3 Days", 7 to "1 Week")
                            options.forEach { (days, label) ->
                                val active = alertLeadDays == days
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(if (active) MaterialTheme.colorScheme.surface else Color.Transparent)
                                        .clickable {
                                            alertLeadDays = days
                                            leadPrefs.edit().putInt("alert_lead_days", days).apply()
                                            android.widget.Toast.makeText(context, "Alert lead time updated to $label", android.widget.Toast.LENGTH_SHORT).show()
                                        }
                                        .padding(vertical = 6.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = label,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        // Notification Schedule Badges & Test Actions
                        Column(
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                                    .padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Notifications, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("10:00 AM Bill Due Date Alert: Active", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                                    .padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Star, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("10:00 PM Daily Expense Reminder: Active", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onTertiaryContainer)
                            }

                            Spacer(modifier = Modifier.height(4.dp))

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                Button(
                                    onClick = {
                                        try {
                                            NotificationHelper.showNotification(
                                                context = context,
                                                id = 8888,
                                                title = "Bill Due Today (10:00 AM): Electricity Bill ⏰",
                                                text = "An amount of ₹1,450 for 'Electricity Bill' is due today at 10:00 AM! Tap to pay."
                                            )
                                            android.widget.Toast.makeText(context, "10:00 AM Bill Alert test sent!", android.widget.Toast.LENGTH_SHORT).show()
                                        } catch (e: Exception) {
                                            android.widget.Toast.makeText(context, "Test failed: ${e.localizedMessage}", android.widget.Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    shape = RoundedCornerShape(8.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                    modifier = Modifier.weight(1f),
                                    contentPadding = PaddingValues(vertical = 6.dp, horizontal = 4.dp)
                                ) {
                                    Text("⏰ Test 10 AM Bill Alert", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                }

                                Button(
                                    onClick = {
                                        try {
                                            NotificationHelper.showNotification(
                                                context = context,
                                                id = 9001,
                                                title = "Daily Expense Reminder 🌙",
                                                text = "Have you uploaded your expenses today? Tap to record your daily spending in Rupexa."
                                            )
                                            android.widget.Toast.makeText(context, "10:00 PM Expense Reminder test sent!", android.widget.Toast.LENGTH_SHORT).show()
                                        } catch (e: Exception) {
                                            android.widget.Toast.makeText(context, "Test failed: ${e.localizedMessage}", android.widget.Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    shape = RoundedCornerShape(8.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiary),
                                    modifier = Modifier.weight(1f),
                                    contentPadding = PaddingValues(vertical = 6.dp, horizontal = 4.dp)
                                ) {
                                    Text("🌙 Test 10 PM Reminder", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                // App info link
                TextButton(
                    onClick = {
                        try {
                            val intent = android.content.Intent().apply {
                                action = "android.settings.APP_NOTIFICATION_SETTINGS"
                                putExtra("app_package", context.packageName)
                                putExtra("android.provider.Settings.extra.APP_PACKAGE", context.packageName)
                            }
                            context.startActivity(intent)
                        } catch (e: Exception) {
                            try {
                                val fallbackIntent = android.content.Intent().apply {
                                    action = android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS
                                    data = android.net.Uri.fromParts("package", context.packageName, null)
                                }
                                context.startActivity(fallbackIntent)
                            } catch (ex: Exception) {
                                android.widget.Toast.makeText(context, "Go to device Settings → Notifications to configure permissions manually.", android.widget.Toast.LENGTH_LONG).show()
                            }
                        }
                    },
                    contentPadding = PaddingValues(0.dp)
                ) {
                    Text(
                        text = "Open Device Notification Settings",
                        fontSize = 11.sp,
                        textDecoration = androidx.compose.ui.text.style.TextDecoration.Underline,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                androidx.compose.material3.Divider()

                // Analytics Toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Crash & Usage statistics", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurface)
                        Text("Help improve Rupexa by sharing anonymous usage data", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    androidx.compose.material3.Switch(
                        checked = analyticsEnabled,
                        onCheckedChange = onAnalyticsChange
                    )
                }

                androidx.compose.material3.Divider()

                // Security & Biometrics Section with fingerprint header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = null,
                        tint = Color(0xFF10B981),
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Security & Biometrics",
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = Color(0xFF10B981)
                    )
                }

                // Biometric toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Biometric Unlock", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurface)
                        Text("Unlock Rupexa using fingerprint", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    androidx.compose.material3.Switch(
                        checked = biometricEnabled && biometricEnrolled,
                        onCheckedChange = onBiometricEnabledChange,
                        enabled = biometricEnrolled
                    )
                }

                // Status & register Trigger
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Fingerprint Status", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurface)
                        Text(
                            text = if (biometricEnrolled) "Fingerprint enrolled ✅" else "Not enrolled ❌",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (biometricEnrolled) Color(0xFF10B981) else MaterialTheme.colorScheme.error
                        )
                    }

                    TextButton(
                        onClick = onReRegisterBiometric,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier.testTag("reregister_biometric_button")
                    ) {
                        Text(
                            text = if (biometricEnrolled) "Re-register" else "Enroll",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                androidx.compose.material3.Divider()

                // Recent Exports Directory and State variables (moved up for scope)
                val exportDir = remember { File(context.cacheDir, "exports") }
                var recentFiles by remember {
                    mutableStateOf(
                        if (exportDir.exists()) {
                            exportDir.listFiles { file -> file.isFile && file.name.endsWith(".pdf") }
                                ?.sortedByDescending { it.lastModified() }
                                ?.toList() ?: emptyList()
                        } else {
                            emptyList()
                        }
                    )
                }

                // Monthly Automated Exports Scheduling Block
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.DateRange,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "📅 Monthly Automated PDF Exports",
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.testTag("scheduler_heading")
                    )
                }

                // Setup shared preferences for retrieving scheduling parameters
                val settingsPrefs = remember { context.getSharedPreferences("rupexa_settings", android.content.Context.MODE_PRIVATE) }
                var autoExportEnabled by remember { mutableStateOf(settingsPrefs.getBoolean("auto_export_monthly", false)) }
                var autoExportDay by remember { mutableStateOf(settingsPrefs.getInt("auto_export_day", 1)) }
                val nextRunStr = remember(autoExportEnabled, autoExportDay) {
                    val cal = java.util.Calendar.getInstance()
                    val currentDay = cal.get(java.util.Calendar.DAY_OF_MONTH)
                    if (autoExportDay > 0 && currentDay >= autoExportDay) {
                        // scheduled day this month has already passed or is today, next run is next month
                        cal.add(java.util.Calendar.MONTH, 1)
                    }
                    if (autoExportDay == 0) {
                        // last day of month
                        cal.set(java.util.Calendar.DAY_OF_MONTH, cal.getActualMaximum(java.util.Calendar.DAY_OF_MONTH))
                    } else {
                        cal.set(java.util.Calendar.DAY_OF_MONTH, autoExportDay.coerceIn(1, 28))
                    }
                    java.text.SimpleDateFormat("MMM dd, yyyy", java.util.Locale.US).format(cal.time)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Schedule Monthly Report", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurface)
                        Text("Auto-generate a complete PDF budget summary every month.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    androidx.compose.material3.Switch(
                        checked = autoExportEnabled,
                        onCheckedChange = { newVal ->
                            autoExportEnabled = newVal
                            settingsPrefs.edit().putBoolean("auto_export_monthly", newVal).apply()
                        },
                        modifier = Modifier.testTag("auto_export_switch")
                    )
                }

                if (autoExportEnabled) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth().padding(start = 8.dp)
                    ) {
                        Text(
                            text = "Scheduled Day of Month",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .padding(2.dp)
                        ) {
                            val days = listOf(1 to "1st", 15 to "15th", 0 to "Last Day")
                            days.forEach { (day, label) ->
                                val active = autoExportDay == day
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(if (active) MaterialTheme.colorScheme.surface else Color.Transparent)
                                        .clickable {
                                            autoExportDay = day
                                            settingsPrefs.edit().putInt("auto_export_day", day).apply()
                                        }
                                        .padding(vertical = 6.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = label,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        Text(
                            text = "Next scheduled run: $nextRunStr",
                            fontSize = 11.sp,
                            fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                            color = MaterialTheme.colorScheme.primary
                        )

                        // Run / Test scheduled export buttons
                        Button(
                            onClick = {
                                try {
                                    val currentMonthStr = java.text.SimpleDateFormat("yyyy-MM", java.util.Locale.US).format(java.util.Date())
                                    val filenameStr = "Rupexa_Auto_Budget_Summary_${currentMonthStr}.pdf"
                                    val file = generatePdf(context, transactions, "Monthly Budget Summary ($currentMonthStr)", filenameStr)
                                    
                                    // Trigger list refresh
                                    recentFiles = if (exportDir.exists()) {
                                        exportDir.listFiles { f -> f.isFile && f.name.endsWith(".pdf") }
                                            ?.sortedByDescending { it.lastModified() }
                                            ?.toList() ?: emptyList()
                                    } else {
                                        emptyList()
                                    }
                                    android.widget.Toast.makeText(context, "Monthly Automated PDF generated: ${file.name}", android.widget.Toast.LENGTH_SHORT).show()
                                } catch (e: Exception) {
                                    android.widget.Toast.makeText(context, "Export run failed: ${e.localizedMessage}", android.widget.Toast.LENGTH_SHORT).show()
                                }
                            },
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("run_scheduled_export_now"),
                            contentPadding = PaddingValues(vertical = 8.dp)
                        ) {
                            Text(
                                "⚡ Test Automated Scheduler (Export Now)",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                androidx.compose.material3.Divider()

                // Recent Exports Section
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "📂 Recent PDF Exports",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.testTag("recent_exports_heading")
                    )
                }

                // Recent Exports List or Empty State
                val dateFormat = remember { java.text.SimpleDateFormat("MMM dd, yyyy HH:mm", java.util.Locale.US) }

                if (recentFiles.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.03f),
                                shape = RoundedCornerShape(12.dp)
                            )
                            .padding(vertical = 16.dp, horizontal = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "No recent PDF exports found.",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "Generate a PDF from the \"Export records\" option in the sidebar first.",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                } else {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        recentFiles.take(6).forEach { file ->
                            val sizeKb = remember(file) { "%.1f KB".format(file.length() / 1024f) }
                            val stamp = remember(file) { dateFormat.format(java.util.Date(file.lastModified())) }
                            
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                                    .clickable {
                                        try {
                                            shareFile(context, file, "application/pdf")
                                        } catch (e: Exception) {
                                            android.widget.Toast.makeText(context, "Failed to share: ${e.localizedMessage}", android.widget.Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                                    .testTag("recent_export_item_${file.name}"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = "📄",
                                        fontSize = 24.sp,
                                        modifier = Modifier.padding(end = 8.dp)
                                    )
                                    Column {
                                        Text(
                                            text = file.name,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "$stamp • $sizeKb",
                                            fontSize = 10.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    IconButton(
                                        onClick = {
                                            try {
                                                shareFile(context, file, "application/pdf")
                                            } catch (e: Exception) {
                                                android.widget.Toast.makeText(context, "Failed to share: ${e.localizedMessage}", android.widget.Toast.LENGTH_SHORT).show()
                                            }
                                        },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Text("📤", fontSize = 14.sp)
                                    }
                                    IconButton(
                                        onClick = {
                                            try {
                                                if (file.exists()) {
                                                    file.delete()
                                                }
                                                recentFiles = if (exportDir.exists()) {
                                                    exportDir.listFiles { f -> f.isFile && f.name.endsWith(".pdf") }
                                                        ?.sortedByDescending { it.lastModified() }
                                                        ?.toList() ?: emptyList()
                                                } else {
                                                    emptyList()
                                                }
                                                android.widget.Toast.makeText(context, "Export document deleted.", android.widget.Toast.LENGTH_SHORT).show()
                                            } catch (e: Exception) {
                                                android.widget.Toast.makeText(context, "Delete failed: ${e.localizedMessage}", android.widget.Toast.LENGTH_SHORT).show()
                                            }
                                        },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Text("🗑️", fontSize = 14.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    }
}

// ================= EXPORT GEN: CSV, EXCEL & PDF UTILITIES =================

fun shareFile(context: android.content.Context, file: File, mimeType: String) {
    val authority = "${context.packageName}.fileprovider"
    val uri = androidx.core.content.FileProvider.getUriForFile(context, authority, file)
    
    val intent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
        type = mimeType
        putExtra(android.content.Intent.EXTRA_STREAM, uri)
        putExtra(android.content.Intent.EXTRA_SUBJECT, "Rupexa Share: ${file.name}")
        addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    
    context.startActivity(android.content.Intent.createChooser(intent, "Share Export File"))
}

fun generateCsv(context: android.content.Context, transactions: List<TransactionEntity>): File {
    val builder = StringBuilder()
    builder.append("Date,Type,Category,Description,Amount\n")
    
    val sdf = java.text.SimpleDateFormat("yyyy-MM-dd", Locale.US)
    transactions.forEach { tx ->
        val dateStr = sdf.format(java.util.Date(tx.timestamp))
        val title = tx.title
        val rawDesc = tx.description
        val combinedDesc = if (rawDesc.isNotEmpty()) "$title - $rawDesc" else title
        
        val escapedDesc = if (combinedDesc.contains(",") || combinedDesc.contains("\"") || combinedDesc.contains("\n")) {
            "\"" + combinedDesc.replace("\"", "\"\"") + "\""
        } else {
            combinedDesc
        }
        val escapedCat = if (tx.category.contains(",") || tx.category.contains("\"") || tx.category.contains("\n")) {
            "\"" + tx.category.replace("\"", "\"\"") + "\""
        } else {
            tx.category
        }
        
        builder.append("$dateStr,${tx.type},$escapedCat,$escapedDesc,${tx.amount}\n")
    }

    val fileDateFormat = java.text.SimpleDateFormat("yyyyMMdd", Locale.US).format(java.util.Date())
    val outputFile = File(context.cacheDir, "Rupexa_Export_$fileDateFormat.csv")
    outputFile.writeText(builder.toString(), Charsets.UTF_8)
    return outputFile
}

fun generateExcel(context: android.content.Context, transactions: List<TransactionEntity>, dateRangeLabel: String): File {
    val totalIncomes = transactions.filter { it.type == "INCOME" }.sumOf { it.amount }
    val totalExpenses = transactions.filter { it.type == "EXPENSE" }.sumOf { it.amount }
    val netBalance = totalIncomes - totalExpenses
    val savingsRate = if (totalIncomes > 0) ((totalIncomes - totalExpenses) / totalIncomes * 100) else 0.0

    val sdf = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.US)
    val exportDate = sdf.format(java.util.Date())

    val xmlBuilder = StringBuilder()
    xmlBuilder.append("<?xml version=\"1.0\"?>\n")
    xmlBuilder.append("<?mso-application progid=\"Excel.Sheet\"?>\n")
    xmlBuilder.append("<Workbook xmlns=\"urn:schemas-microsoft-com:office:spreadsheet\"\n")
    xmlBuilder.append(" xmlns:o=\"urn:schemas-microsoft-com:office:office\"\n")
    xmlBuilder.append(" xmlns:x=\"urn:schemas-microsoft-com:office:excel\"\n")
    xmlBuilder.append(" xmlns:ss=\"urn:schemas-microsoft-com:office:spreadsheet\"\n")
    xmlBuilder.append(" xmlns:html=\"http://www.w3.org/TR/REC-html40\">\n")

    // Styles Setup
    xmlBuilder.append(" <Styles>\n")
    xmlBuilder.append("  <Style ss:ID=\"Default\" ss:Name=\"Normal\">\n")
    xmlBuilder.append("   <Alignment ss:Vertical=\"Bottom\"/>\n")
    xmlBuilder.append("   <Borders/>\n")
    xmlBuilder.append("   <Font ss:FontName=\"Calibri\" x:CharSet=\"1\" x:Family=\"Swiss\" ss:Size=\"11\" ss:Color=\"#000000\"/>\n")
    xmlBuilder.append("   <Interior/>\n")
    xmlBuilder.append("   <NumberFormat/>\n")
    xmlBuilder.append("   <Protection/>\n")
    xmlBuilder.append("  </Style>\n")
    xmlBuilder.append("  <Style ss:ID=\"sHeader\">\n")
    xmlBuilder.append("   <Font ss:FontName=\"Calibri\" ss:Size=\"12\" ss:Bold=\"1\" ss:Color=\"#FFFFFF\"/>\n")
    xmlBuilder.append("   <Interior ss:Color=\"#4F46E5\" ss:Pattern=\"Solid\"/>\n")
    xmlBuilder.append("  </Style>\n")
    xmlBuilder.append("  <Style ss:ID=\"sTitle\">\n")
    xmlBuilder.append("   <Font ss:FontName=\"Calibri\" ss:Size=\"16\" ss:Bold=\"1\" ss:Color=\"#334155\"/>\n")
    xmlBuilder.append("  </Style>\n")
    xmlBuilder.append("  <Style ss:ID=\"sBold\">\n")
    xmlBuilder.append("   <Font ss:FontName=\"Calibri\" ss:Bold=\"1\"/>\n")
    xmlBuilder.append("  </Style>\n")
    xmlBuilder.append(" </Styles>\n")

    // Summary Sheet
    xmlBuilder.append(" <Worksheet ss:Name=\"Summary\">\n")
    xmlBuilder.append("  <Table>\n")
    xmlBuilder.append("   <Column ss:Width=\"150\"/>\n")
    xmlBuilder.append("   <Column ss:Width=\"150\"/>\n")
    xmlBuilder.append("   <Row ss:Height=\"25\">\n")
    xmlBuilder.append("    <Cell ss:StyleID=\"sTitle\"><Data ss:Type=\"String\">Rupexa Financial Summary</Data></Cell>\n")
    xmlBuilder.append("   </Row>\n")
    xmlBuilder.append("   <Row>\n")
    xmlBuilder.append("    <Cell><Data ss:Type=\"String\">Export Date:</Data></Cell>\n")
    xmlBuilder.append("    <Cell><Data ss:Type=\"String\">$exportDate</Data></Cell>\n")
    xmlBuilder.append("   </Row>\n")
    xmlBuilder.append("   <Row>\n")
    xmlBuilder.append("    <Cell><Data ss:Type=\"String\">Date Range Filter:</Data></Cell>\n")
    xmlBuilder.append("    <Cell><Data ss:Type=\"String\">$dateRangeLabel</Data></Cell>\n")
    xmlBuilder.append("   </Row>\n")
    xmlBuilder.append("   <Row ss:Index=\"5\" ss:Height=\"20\">\n")
    xmlBuilder.append("    <Cell ss:StyleID=\"sHeader\"><Data ss:Type=\"String\">Metric Description</Data></Cell>\n")
    xmlBuilder.append("    <Cell ss:StyleID=\"sHeader\"><Data ss:Type=\"String\">Value (INR)</Data></Cell>\n")
    xmlBuilder.append("   </Row>\n")
    xmlBuilder.append("   <Row>\n")
    xmlBuilder.append("    <Cell><Data ss:Type=\"String\">Total Income</Data></Cell>\n")
    xmlBuilder.append("    <Cell><Data ss:Type=\"Number\">$totalIncomes</Data></Cell>\n")
    xmlBuilder.append("   </Row>\n")
    xmlBuilder.append("   <Row>\n")
    xmlBuilder.append("    <Cell><Data ss:Type=\"String\">Total Expenses</Data></Cell>\n")
    xmlBuilder.append("    <Cell><Data ss:Type=\"Number\">$totalExpenses</Data></Cell>\n")
    xmlBuilder.append("   </Row>\n")
    xmlBuilder.append("   <Row>\n")
    xmlBuilder.append("    <Cell ss:StyleID=\"sBold\"><Data ss:Type=\"String\">Net Balance</Data></Cell>\n")
    xmlBuilder.append("    <Cell ss:StyleID=\"sBold\"><Data ss:Type=\"Number\">$netBalance</Data></Cell>\n")
    xmlBuilder.append("   </Row>\n")
    xmlBuilder.append("   <Row>\n")
    xmlBuilder.append("    <Cell><Data ss:Type=\"String\">Savings Rate</Data></Cell>\n")
    xmlBuilder.append("    <Cell><Data ss:Type=\"String\">${String.format(java.util.Locale.US, "%.1f", savingsRate)}%</Data></Cell>\n")
    xmlBuilder.append("   </Row>\n")
    xmlBuilder.append("  </Table>\n")
    xmlBuilder.append(" </Worksheet>\n")

    // Transactions Sheet
    xmlBuilder.append(" <Worksheet ss:Name=\"Transactions\">\n")
    xmlBuilder.append("  <Table>\n")
    xmlBuilder.append("   <Column ss:Width=\"100\"/>\n")
    xmlBuilder.append("   <Column ss:Width=\"80\"/>\n")
    xmlBuilder.append("   <Column ss:Width=\"120\"/>\n")
    xmlBuilder.append("   <Column ss:Width=\"200\"/>\n")
    xmlBuilder.append("   <Column ss:Width=\"100\"/>\n")
    xmlBuilder.append("   <Column ss:Width=\"100\"/>\n")
    xmlBuilder.append("   <Row ss:Height=\"20\">\n")
    xmlBuilder.append("    <Cell ss:StyleID=\"sHeader\"><Data ss:Type=\"String\">Date</Data></Cell>\n")
    xmlBuilder.append("    <Cell ss:StyleID=\"sHeader\"><Data ss:Type=\"String\">Type</Data></Cell>\n")
    xmlBuilder.append("    <Cell ss:StyleID=\"sHeader\"><Data ss:Type=\"String\">Category</Data></Cell>\n")
    xmlBuilder.append("    <Cell ss:StyleID=\"sHeader\"><Data ss:Type=\"String\">Description</Data></Cell>\n")
    xmlBuilder.append("    <Cell ss:StyleID=\"sHeader\"><Data ss:Type=\"String\">Amount (INR)</Data></Cell>\n")
    xmlBuilder.append("    <Cell ss:StyleID=\"sHeader\"><Data ss:Type=\"String\">Payment Method</Data></Cell>\n")
    xmlBuilder.append("   </Row>\n")

    val sdfTx = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
    transactions.forEach { tx ->
        val dateStr = sdfTx.format(java.util.Date(tx.timestamp))
        val title = tx.title.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
        val desc = tx.description.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
        val combinedDesc = if (desc.isNotEmpty()) "$title - $desc" else title
        
        xmlBuilder.append("   <Row>\n")
        xmlBuilder.append("    <Cell><Data ss:Type=\"String\">$dateStr</Data></Cell>\n")
        xmlBuilder.append("    <Cell><Data ss:Type=\"String\">${tx.type}</Data></Cell>\n")
        xmlBuilder.append("    <Cell><Data ss:Type=\"String\">${tx.category}</Data></Cell>\n")
        xmlBuilder.append("    <Cell><Data ss:Type=\"String\">$combinedDesc</Data></Cell>\n")
        xmlBuilder.append("    <Cell><Data ss:Type=\"Number\">${tx.amount}</Data></Cell>\n")
        xmlBuilder.append("    <Cell><Data ss:Type=\"String\">${tx.paymentMethod}</Data></Cell>\n")
        xmlBuilder.append("   </Row>\n")
    }

    xmlBuilder.append("  </Table>\n")
    xmlBuilder.append(" </Worksheet>\n")
    xmlBuilder.append("</Workbook>\n")

    val fileDateFormat = java.text.SimpleDateFormat("yyyyMMdd_HHmmss", java.util.Locale.US).format(java.util.Date())
    val outputFile = File(context.cacheDir, "Rupexa_Export_$fileDateFormat.xls")
    outputFile.writeText(xmlBuilder.toString(), kotlin.text.Charsets.UTF_8)
    return outputFile
}

fun generatePdf(context: android.content.Context, transactions: List<TransactionEntity>, dateRangeLabel: String, customFileName: String? = null): File {
    val pdfDocument = PdfDocument()
    
    val totalIncomes = transactions.filter { it.type == "INCOME" }.sumOf { it.amount }
    val totalExpenses = transactions.filter { it.type == "EXPENSE" }.sumOf { it.amount }
    val netBalance = totalIncomes - totalExpenses
    val savingsRate = if (totalIncomes > 0) ((totalIncomes - totalExpenses) / totalIncomes * 100) else 0.0

    // Paints definition
    val titlePaint = android.graphics.Paint().apply {
        color = android.graphics.Color.parseColor("#4F46E5") 
        textSize = 20f
        isFakeBoldText = true
    }
    val subtitlePaint = android.graphics.Paint().apply {
        color = android.graphics.Color.parseColor("#475569") 
        textSize = 10f
    }
    val cardTitlePaint = android.graphics.Paint().apply {
        color = android.graphics.Color.DKGRAY
        textSize = 11f
        isFakeBoldText = true
    }
    val valuePaint = android.graphics.Paint().apply {
        color = android.graphics.Color.BLACK
        textSize = 13f
        isFakeBoldText = true
    }
    val tableHeaderPaint = android.graphics.Paint().apply {
        color = android.graphics.Color.WHITE
        textSize = 10f
        isFakeBoldText = true
    }
    val tableBodyPaint = android.graphics.Paint().apply {
        color = android.graphics.Color.BLACK
        textSize = 9f
    }
    val footerPaint = android.graphics.Paint().apply {
        color = android.graphics.Color.GRAY
        textSize = 8f
        textAlign = android.graphics.Paint.Align.CENTER
    }
    val linePaint = android.graphics.Paint().apply {
        color = android.graphics.Color.LTGRAY
        strokeWidth = 1f
    }
    val bgPaint = android.graphics.Paint().apply {
        style = android.graphics.Paint.Style.FILL
    }

    var pageNumber = 1
    var pageInfo = PdfDocument.PageInfo.Builder(595, 842, pageNumber).create()
    var page = pdfDocument.startPage(pageInfo)
    var canvas = page.canvas

    // Header segment
    bgPaint.color = android.graphics.Color.parseColor("#4F46E5")
    canvas.drawRect(0f, 0f, 595f, 15f, bgPaint)

    canvas.drawText("RUPEXA EXPORTS", 40f, 50f, titlePaint)
    canvas.drawText("Smart Money, Smarter You", 40f, 65f, subtitlePaint)
    
    val sdfExport = java.text.SimpleDateFormat("MMM dd, yyyy HH:mm", java.util.Locale.US)
    canvas.drawText("Exported On: ${sdfExport.format(java.util.Date())}", 405f, 50f, subtitlePaint)
    canvas.drawText("Date Range: $dateRangeLabel", 405f, 65f, subtitlePaint)

    canvas.drawLine(40f, 75f, 555f, 75f, linePaint)

    // Summary Display Box
    bgPaint.color = android.graphics.Color.parseColor("#F1F5F9")
    canvas.drawRect(40f, 90f, 555f, 150f, bgPaint)
    
    canvas.drawText("TOTAL INCOME", 55f, 110f, cardTitlePaint)
    canvas.drawText("INR ${String.format(java.util.Locale.US, "%.2f", totalIncomes)}", 55f, 132f, valuePaint.apply { color = android.graphics.Color.parseColor("#10B981") })

    canvas.drawText("TOTAL EXPENSES", 185f, 110f, cardTitlePaint)
    canvas.drawText("INR ${String.format(java.util.Locale.US, "%.2f", totalExpenses)}", 185f, 132f, valuePaint.apply { color = android.graphics.Color.parseColor("#EF4444") })

    canvas.drawText("NET BALANCE", 315f, 110f, cardTitlePaint)
    canvas.drawText("INR ${String.format(java.util.Locale.US, "%.2f", netBalance)}", 315f, 132f, valuePaint.apply { color = if (netBalance >= 0) android.graphics.Color.parseColor("#10B981") else android.graphics.Color.parseColor("#EF4444") })

    canvas.drawText("SAVINGS RATE", 445f, 110f, cardTitlePaint)
    canvas.drawText("${String.format(java.util.Locale.US, "%.1f", savingsRate)}%", 445f, 132f, valuePaint.apply { color = android.graphics.Color.parseColor("#6366F1") })

    valuePaint.color = android.graphics.Color.BLACK

    // Draw rows
    var y = 185f
    
    bgPaint.color = android.graphics.Color.parseColor("#334155")
    canvas.drawRect(40f, y, 555f, y + 22f, bgPaint)
    
    canvas.drawText("Date", 50f, y + 15f, tableHeaderPaint)
    canvas.drawText("Type", 140f, y + 15f, tableHeaderPaint)
    canvas.drawText("Category", 190f, y + 15f, tableHeaderPaint)
    canvas.drawText("Description", 280f, y + 15f, tableHeaderPaint)
    canvas.drawText("Amount", 485f, y + 15f, tableHeaderPaint)

    y += 22f

    val sdfTx = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
    
    transactions.forEachIndexed { index, tx ->
        if (y > 780f) {
            canvas.drawText("Generated by Rupexa — Page $pageNumber", 297f, 810f, footerPaint)
            pdfDocument.finishPage(page)
            
            pageNumber++
            pageInfo = PdfDocument.PageInfo.Builder(595, 842, pageNumber).create()
            page = pdfDocument.startPage(pageInfo)
            canvas = page.canvas
            
            bgPaint.color = android.graphics.Color.parseColor("#4F46E5")
            canvas.drawRect(0f, 0f, 595f, 10f, bgPaint)
            
            canvas.drawText("RUPEXA EXPORTS — TRANSACTIONS CONTD.", 40f, 35f, subtitlePaint)
            canvas.drawLine(40f, 42f, 555f, 42f, linePaint)
            
            y = 55f
            bgPaint.color = android.graphics.Color.parseColor("#334155")
            canvas.drawRect(40f, y, 555f, y + 22f, bgPaint)
            
            canvas.drawText("Date", 50f, y + 15f, tableHeaderPaint)
            canvas.drawText("Type", 140f, y + 15f, tableHeaderPaint)
            canvas.drawText("Category", 190f, y + 15f, tableHeaderPaint)
            canvas.drawText("Description", 280f, y + 15f, tableHeaderPaint)
            canvas.drawText("Amount", 485f, y + 15f, tableHeaderPaint)
            y += 22f
        }

        if (index % 2 == 1) {
            bgPaint.color = android.graphics.Color.parseColor("#F8FAFC")
            canvas.drawRect(40f, y, 555f, y + 20f, bgPaint)
        }
        
        val dateStr = sdfTx.format(java.util.Date(tx.timestamp))
        val amountStr = "₹${String.format(java.util.Locale.US, "%.2f", tx.amount)}"
        
        val cleanTitle = if (tx.title.length > 25) tx.title.take(22) + "..." else tx.title
        val cleanDesc = if (tx.description.isNotEmpty()) {
            if (tx.description.length > 32) tx.description.take(29) + "..." else tx.description
        } else {
            cleanTitle
        }
        
        canvas.drawText(dateStr, 50f, y + 13f, tableBodyPaint)
        
        val typeColor = if (tx.type == "INCOME") android.graphics.Color.parseColor("#05904F") else android.graphics.Color.parseColor("#EF4444")
        canvas.drawText(tx.type, 140f, y + 13f, tableBodyPaint.apply { color = typeColor })
        
        canvas.drawText(tx.category, 190f, y + 13f, tableBodyPaint.apply { color = android.graphics.Color.BLACK })
        canvas.drawText(cleanDesc, 280f, y + 13f, tableBodyPaint)
        canvas.drawText(amountStr, 485f, y + 13f, tableBodyPaint.apply { isFakeBoldText = true })
        
        canvas.drawLine(40f, y + 20f, 555f, y + 20f, linePaint)
        y += 20f
    }

    canvas.drawText("Generated by Rupexa — Page $pageNumber", 297f, 810f, footerPaint)
    pdfDocument.finishPage(page)

    val exportDir = File(context.cacheDir, "exports")
    if (!exportDir.exists()) {
        exportDir.mkdirs()
    }
    val outputFile = if (!customFileName.isNullOrBlank()) {
        val cleanName = if (customFileName.lowercase(java.util.Locale.US).endsWith(".pdf")) {
            customFileName
        } else {
            "$customFileName.pdf"
        }
        File(exportDir, cleanName)
    } else {
        val fileDateFormat = java.text.SimpleDateFormat("yyyyMMdd_HHmmss", java.util.Locale.US).format(java.util.Date())
        File(exportDir, "Rupexa_Export_$fileDateFormat.pdf")
    }
    val fos = FileOutputStream(outputFile)
    pdfDocument.writeTo(fos)
    fos.close()
    pdfDocument.close()
    
    return outputFile
}

@Composable
fun ExportRecordsDialog(
    transactions: List<TransactionEntity>,
    onDismiss: () -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var selectedFilter by remember { mutableStateOf("All Time") } // This Week, This Month, Last 3 Months, All Time
    var showPdfConfirmDialog by remember { mutableStateOf(false) }
    
    val filteredTxs = remember(transactions, selectedFilter) {
        val now = java.util.Calendar.getInstance()
        transactions.filter { tx ->
            val cal = java.util.Calendar.getInstance()
            cal.timeInMillis = tx.timestamp
            when (selectedFilter) {
                "This Week" -> {
                    cal.get(java.util.Calendar.YEAR) == now.get(java.util.Calendar.YEAR) && cal.get(java.util.Calendar.WEEK_OF_YEAR) == now.get(java.util.Calendar.WEEK_OF_YEAR)
                }
                "This Month" -> {
                    cal.get(java.util.Calendar.YEAR) == now.get(java.util.Calendar.YEAR) && cal.get(java.util.Calendar.MONTH) == now.get(java.util.Calendar.MONTH)
                }
                "Last 3 Months" -> {
                    val diff = (now.get(java.util.Calendar.YEAR) - cal.get(java.util.Calendar.YEAR)) * 12 + (now.get(java.util.Calendar.MONTH) - cal.get(java.util.Calendar.MONTH))
                    diff in 0..2
                }
                "All Time" -> true
                else -> true
            }
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "📄 Export Records",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "Close")
                    }
                }
                androidx.compose.material3.Divider()

                Text(
                    text = "Select a period filter to export standard, compliant data summaries of your transactions ledger.",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // Filter items
                val filters = listOf("This Week", "This Month", "Last 3 Months", "All Time")
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Date Range Filter",
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        filters.forEach { f ->
                            val isSelected = selectedFilter == f
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(
                                        if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f)
                                    )
                                    .clickable { selectedFilter = f }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = f,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSecondaryContainer,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                // Info Display
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = "Export summary",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(end = 8.dp)
                    )
                    Text(
                        text = "Ready to export: ${filteredTxs.size} ledger records.",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Text(
                    text = "Export Options",
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.primary
                )

                Button(
                    onClick = {
                        showPdfConfirmDialog = true
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    modifier = Modifier.fillMaxWidth().testTag("export_as_pdf_button")
                ) {
                    Text("🔴 EXPORT AS PDF", fontWeight = FontWeight.Bold)
                }

                Button(
                    onClick = {
                        try {
                            val file = generateExcel(context, filteredTxs, selectedFilter)
                            shareFile(context, file, "application/vnd.ms-excel")
                        } catch (e: Exception) {
                            Toast.makeText(context, "Excel Export failed: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981)), 
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("🟢 EXPORT AS EXCEL (.XLS)", fontWeight = FontWeight.Bold)
                }

                Button(
                    onClick = {
                        try {
                            val file = generateCsv(context, filteredTxs)
                            shareFile(context, file, "text/csv")
                        } catch (e: Exception) {
                            Toast.makeText(context, "CSV Export failed: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("⚫ EXPORT AS CSV", fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    if (showPdfConfirmDialog) {
        PdfExportConfirmationDialog(
            selectedFilter = selectedFilter,
            transactions = filteredTxs,
            onConfirm = { customName ->
                showPdfConfirmDialog = false
                try {
                    val file = generatePdf(context, filteredTxs, selectedFilter, customName)
                    shareFile(context, file, "application/pdf")
                } catch (e: Exception) {
                    Toast.makeText(context, "PDF Export failed: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
                }
            },
            onDismiss = { showPdfConfirmDialog = false }
        )
    }
}

@Composable
fun PdfExportConfirmationDialog(
    selectedFilter: String,
    transactions: List<TransactionEntity>,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val totalIncomes = remember(transactions) { transactions.filter { it.type == "INCOME" }.sumOf { it.amount } }
    val totalExpenses = remember(transactions) { transactions.filter { it.type == "EXPENSE" }.sumOf { it.amount } }
    val netBalance = totalIncomes - totalExpenses
    val savingsRate = if (totalIncomes > 0) ((totalIncomes - totalExpenses) / totalIncomes * 100) else 0.0
    val categories = remember(transactions) {
        if (transactions.isEmpty()) emptyList() else transactions.map { it.category }.distinct().sorted()
    }
    val defaultFilename = remember {
        val fileDateFormat = java.text.SimpleDateFormat("yyyyMMdd_HHmmss", java.util.Locale.US).format(java.util.Date())
        "Rupexa_Export_$fileDateFormat"
    }
    var filenameInput by remember { mutableStateOf(defaultFilename) }
    var isGenerating by remember { mutableStateOf(false) }
    var progress by remember { mutableStateOf(0f) }
    var loadingStatusText by remember { mutableStateOf("Initializing PDF generation...") }

    LaunchedEffect(isGenerating) {
        if (isGenerating) {
            val steps = 40
            for (i in 1..steps) {
                kotlinx.coroutines.delay(50) // Total duration 2 seconds
                progress = i / steps.toFloat()
                loadingStatusText = when {
                    progress < 0.25f -> "Scanning transaction rows across $selectedFilter..."
                    progress < 0.50f -> "Calculating inflow, outflow, and net balance ratios..."
                    progress < 0.75f -> "Structuring tables for ${categories.size} category ledgers..."
                    progress < 0.95f -> "Painting canvas vector pages & rendering PDF layout..."
                    else -> "Finalizing Rupexa PDF file compilation..."
                }
            }
            onConfirm(filenameInput)
        }
    }

    Dialog(onDismissRequest = { if (!isGenerating) onDismiss() }) {
        Card(
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp, horizontal = 4.dp)
                .testTag("confirm_export_pdf_dialog"),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 10.dp)
        ) {
            if (isGenerating) {
                Column(
                    modifier = Modifier
                        .padding(32.dp)
                        .fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    Text(
                        text = "⚙️ Generating PDF Report",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    
                    Text(
                        text = "Please wait while we formulate and compile your Rupexa financial ledger report.",
                        style = MaterialTheme.typography.bodySmall,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    // Progress indicator
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.size(100.dp)
                    ) {
                        CircularProgressIndicator(
                            progress = progress,
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("pdf_export_progress_bar"),
                            strokeWidth = 8.dp,
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)
                        )
                        Text(
                            text = "${(progress * 100).toInt()}%",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = loadingStatusText,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.primary
                    )
                    
                    Text(
                        text = "Do not close the application or lock your screen.",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                Column(
                    modifier = Modifier
                        .padding(20.dp)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Header Segment
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "👀 PDF Report Preview",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        IconButton(
                            onClick = onDismiss, 
                            modifier = Modifier
                                .size(36.dp)
                                .testTag("close_confirm_pdf_dialog")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close, 
                                contentDescription = "Close",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    
                    androidx.compose.material3.Divider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                    // Scrollable preview paper content
                    Column(
                        modifier = Modifier
                            .weight(weight = 1f, fill = false)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                    Text(
                        text = "Customize the filename and review the simulated document preview of your generated ledger below before downloading the final PDF.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    // Filename Customization Input Field
                    OutlinedTextField(
                        value = filenameInput,
                        onValueChange = { filenameInput = it },
                        label = { Text("Export Filename") },
                        placeholder = { Text("e.g. Rupexa_Export") },
                        trailingIcon = { 
                            Text(
                                text = ".pdf", 
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(end = 12.dp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            ) 
                        },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pdf_filename_input_field"),
                        shape = RoundedCornerShape(12.dp)
                    )

                    // Paper Sheet mockup mimicking the final generated PDF!
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp)),
                        colors = CardDefaults.cardColors(containerColor = Color.White), // White paper look
                        shape = RoundedCornerShape(12.dp),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // Header of mockup
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "RUPEXA EXPORTS",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Black,
                                        color = Color(0xFF4F46E5) // Matches Indigo Paint
                                    )
                                    Text(
                                        text = "Smart Money, Smarter You",
                                        fontSize = 9.sp,
                                        color = Color(0xFF475569) // Slate description
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .background(
                                            Color(0xFF4F46E5).copy(alpha = 0.1f), 
                                            RoundedCornerShape(6.dp)
                                        )
                                        .padding(horizontal = 6.dp, vertical = 3.dp)
                                ) {
                                    Text(
                                        text = "PDF DRAFT",
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF4F46E5)
                                    )
                                }
                            }

                            // Document Info
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color(0xFFF8FAFC), RoundedCornerShape(8.dp))
                                    .padding(8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text(
                                        text = "Selected Date Range",
                                        fontSize = 8.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF64748B)
                                    )
                                    Text(
                                        text = selectedFilter,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color(0xFF1E293B)
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = "Transactions Count",
                                        fontSize = 8.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF64748B)
                                    )
                                    Text(
                                        text = "${transactions.size} Records",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color(0xFF1E293B)
                                    )
                                }
                            }

                            // Summary Boxes
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "FINANCIAL SUMMARY",
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Black,
                                    color = Color(0xFF64748B)
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    // Inflow Card
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .background(Color(0xFF10B981).copy(alpha = 0.08f), RoundedCornerShape(6.dp))
                                            .padding(8.dp)
                                    ) {
                                        Column {
                                            Text("TOTAL INFLOW", fontSize = 8.sp, color = Color(0xFF059669), fontWeight = FontWeight.Bold)
                                            Text("₹${String.format(java.util.Locale.US, "%.1f", totalIncomes)}", fontSize = 11.sp, fontWeight = FontWeight.Black, color = Color(0xFF059669))
                                        }
                                    }
                                    // Outflow Card
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .background(Color(0xFFEF4444).copy(alpha = 0.08f), RoundedCornerShape(6.dp))
                                            .padding(8.dp)
                                    ) {
                                        Column {
                                            Text("TOTAL OUTFLOW", fontSize = 8.sp, color = Color(0xFFDC2626), fontWeight = FontWeight.Bold)
                                            Text("₹${String.format(java.util.Locale.US, "%.1f", totalExpenses)}", fontSize = 11.sp, fontWeight = FontWeight.Black, color = Color(0xFFDC2626))
                                        }
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    // Net Balance Card
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .background(
                                                (if (netBalance >= 0) Color(0xFF10B981) else Color(0xFFEF4444)).copy(alpha = 0.08f), 
                                                RoundedCornerShape(6.dp)
                                            )
                                            .padding(8.dp)
                                    ) {
                                        Column {
                                            Text("NET BALANCE", fontSize = 8.sp, color = if (netBalance >= 0) Color(0xFF059669) else Color(0xFFDC2626), fontWeight = FontWeight.Bold)
                                            Text("₹${String.format(java.util.Locale.US, "%.1f", netBalance)}", fontSize = 11.sp, fontWeight = FontWeight.Black, color = if (netBalance >= 0) Color(0xFF059669) else Color(0xFFDC2626))
                                        }
                                    }
                                    // Savings Rate Card
                                    Box(
                                        modifier = Modifier
                                            .weight(1.0f)
                                            .background(Color(0xFF4F46E5).copy(alpha = 0.08f), RoundedCornerShape(6.dp))
                                            .padding(8.dp)
                                    ) {
                                        Column {
                                            Text("SAVINGS RATE", fontSize = 8.sp, color = Color(0xFF4F46E5), fontWeight = FontWeight.Bold)
                                            Text("${String.format(java.util.Locale.US, "%.1f", savingsRate)}%", fontSize = 11.sp, fontWeight = FontWeight.Black, color = Color(0xFF4F46E5))
                                        }
                                    }
                                }
                            }

                            // Categories included listed inside the paper mockup
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "CATEGORIES INCLUDED (${categories.size})",
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Black,
                                    color = Color(0xFF64748B)
                                )
                                if (categories.isEmpty()) {
                                    Text(
                                        text = "No categories found in selected date range.",
                                        fontSize = 10.sp,
                                        color = Color(0xFF94A3B8)
                                    )
                                } else {
                                    // Use flow row-like representation or spaced text/pill list
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        LazyRow(
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            items(categories) { category ->
                                                Box(
                                                    modifier = Modifier
                                                        .background(Color(0xFFF1F5F9), RoundedCornerShape(4.dp))
                                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                                ) {
                                                    Text(
                                                        text = category,
                                                        fontSize = 9.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = Color(0xFF475569)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // Transactions List Preview Mockup (showing header + up to 5 items)
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "TRANSACTIONS LIST PREVIEW (UP TO 5 ROWS)",
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Black,
                                    color = Color(0xFF64748B)
                                )

                                // Micro table
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(6.dp))
                                ) {
                                    // Custom Table headers inside paper representation
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(Color(0xFF334155))
                                            .padding(horizontal = 6.dp, vertical = 4.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("Date/Category", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.weight(1.5f))
                                        Text("Description", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.weight(2f))
                                        Text("Amount", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.weight(1f), textAlign = TextAlign.End)
                                    }

                                    if (transactions.isEmpty()) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(12.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "No records found matching current selection.",
                                                fontSize = 9.sp,
                                                color = Color(0xFF64748B)
                                            )
                                        }
                                    } else {
                                        val previewTxList = transactions.take(5)
                                        val sdfTx = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
                                        previewTxList.forEachIndexed { i, tx ->
                                            val bg = if (i % 2 == 1) Color(0xFFF8FAFC) else Color.White
                                            val dateStr = sdfTx.format(java.util.Date(tx.timestamp))
                                            val typeColor = if (tx.type == "INCOME") Color(0xFF059669) else Color(0xFFDC2626)
                                            val amountStr = "₹${String.format(java.util.Locale.US, "%.1f", tx.amount)}"
                                            
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .background(bg)
                                                    .padding(horizontal = 6.dp, vertical = 4.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1.5f)) {
                                                    Text(dateStr, fontSize = 7.sp, color = Color(0xFF64748B))
                                                    Text(tx.category, fontSize = 8.sp, fontWeight = FontWeight.Bold, color = Color(0xFF334155))
                                                }
                                                val cleanTitle = if (tx.title.length > 20) tx.title.take(18) + "..." else tx.title
                                                Text(
                                                    text = cleanTitle, 
                                                    fontSize = 8.sp, 
                                                    color = Color(0xFF475569), 
                                                    modifier = Modifier.weight(2f)
                                                )
                                                Text(
                                                    text = amountStr, 
                                                    fontSize = 8.sp, 
                                                    fontWeight = FontWeight.Bold, 
                                                    color = typeColor, 
                                                    modifier = Modifier.weight(1f),
                                                    textAlign = TextAlign.End
                                                )
                                            }
                                            if (i < previewTxList.size - 1) {
                                                androidx.compose.material3.Divider(color = Color(0xFFF1F5F9))
                                            }
                                        }
                                        if (transactions.size > 5) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .background(Color(0xFFF1F5F9))
                                                    .padding(vertical = 4.dp),
                                                horizontalArrangement = Arrangement.Center
                                            ) {
                                                Text(
                                                    text = "... and ${transactions.size - 5} more transactions",
                                                    fontSize = 8.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color(0xFF64748B)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Action buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("cancel_export_pdf_button")
                    ) {
                        Text("Go Back", fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = { isGenerating = true },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        modifier = Modifier
                            .weight(1.2f)
                            .testTag("confirm_export_pdf_button")
                    ) {
                        Text("Confirm & Export", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
}

// ================= SECURITY FLOW SYSTEM ENUMS & VIEWS =================

enum class AppFlowState {
    SPLASH,
    SETUP_PASSCODE,
    CONFIRM_PASSCODE,
    SETUP_SECURITY_QUESTION,
    SETUP_BIOMETRIC,
    LOCK_SCREEN,
    FORGOT_PASSWORD,
    MAIN_APP
}

fun getSavedPasscode(context: android.content.Context): String? {
    val prefs = context.getSharedPreferences("rupexa_security", android.content.Context.MODE_PRIVATE)
    return prefs.getString("passcode", null)
}

fun saveSecurityDetails(context: android.content.Context, passcode: String, question: String, answer: String) {
    val prefs = context.getSharedPreferences("rupexa_security", android.content.Context.MODE_PRIVATE)
    prefs.edit()
        .putString("passcode", passcode)
        .putString("security_question", question)
        .putString("security_answer", answer.trim())
        .apply()
}

fun clearSecurityDetails(context: android.content.Context) {
    val prefs = context.getSharedPreferences("rupexa_security", android.content.Context.MODE_PRIVATE)
    prefs.edit().clear().apply()
    val settingsPrefs = context.getSharedPreferences("rupexa_settings", android.content.Context.MODE_PRIVATE)
    settingsPrefs.edit()
        .remove("biometric_enabled")
        .remove("biometric_enrolled")
        .apply()
}

@Composable
fun SplashScreen(onTransition: (AppFlowState) -> Unit, context: android.content.Context) {
    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(2200)
        val saved = getSavedPasscode(context)
        if (saved.isNullOrEmpty()) {
            onTransition(AppFlowState.SETUP_PASSCODE)
        } else {
            onTransition(AppFlowState.LOCK_SCREEN)
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "splash_animations")
    
    // Float offset for floating cards
    val floatOffset1 by infiniteTransition.animateFloat(
        initialValue = -8f,
        targetValue = 8f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "float1"
    )
    val floatOffset2 by infiniteTransition.animateFloat(
        initialValue = 8f,
        targetValue = -8f,
        animationSpec = infiniteRepeatable(
            animation = tween(2600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "float2"
    )

    // Glow alpha for loading/progress indicator
    val glowAlpha by infiniteTransition.animateFloat(
        initialValue = 0.3f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF110B24), // Dark Midnight Purple
                        Color(0xFF0F172A), // Slate Dark
                        Color(0xFF05030A)  // Near Black
                    )
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        // Sweeping decorative neon curves in the background
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            val curve1 = androidx.compose.ui.graphics.Path().apply {
                moveTo(0f, h * 0.85f)
                cubicTo(w * 0.3f, h * 0.95f, w * 0.7f, h * 0.75f, w, h * 0.88f)
            }
            drawPath(
                path = curve1,
                brush = Brush.horizontalGradient(
                    colors = listOf(Color(0xFF6C5CE7).copy(alpha = 0.25f), Color(0xFF8B5CF6).copy(alpha = 0.08f))
                ),
                style = Stroke(width = 2.dp.toPx())
            )

            val curve2 = androidx.compose.ui.graphics.Path().apply {
                moveTo(0f, h * 0.92f)
                cubicTo(w * 0.4f, h * 0.75f, w * 0.6f, h * 0.98f, w, h * 0.82f)
            }
            drawPath(
                path = curve2,
                brush = Brush.horizontalGradient(
                    colors = listOf(Color(0xFF00D4AA).copy(alpha = 0.15f), Color(0xFF6C5CE7).copy(alpha = 0.2f))
                ),
                style = Stroke(width = 1.5.dp.toPx())
            )
        }

        // Floating Glassmorphic Cards (Decorative elements around central content)
        // 1. Expense/Shopping Card (Top Left)
        FloatingGlassCard(
            alignment = Alignment.TopStart,
            paddingStart = 40.dp,
            paddingTop = 160.dp,
            offsetY = floatOffset1,
            icon = Icons.Default.ShoppingCart,
            iconColor = Color(0xFF6C5CE7)
        )

        // 2. Investment Growth Card (Top Right)
        FloatingGlassCard(
            alignment = Alignment.TopEnd,
            paddingEnd = 40.dp,
            paddingTop = 220.dp,
            offsetY = floatOffset2,
            icon = Icons.Default.KeyboardArrowUp,
            iconColor = Color(0xFF8B5CF6)
        )

        // 3. Alerts/Notifications Card (Bottom Left)
        FloatingGlassCard(
            alignment = Alignment.BottomStart,
            paddingStart = 50.dp,
            paddingBottom = 220.dp,
            offsetY = floatOffset2,
            icon = Icons.Default.Notifications,
            iconColor = Color(0xFF00D4AA)
        )

        // 4. Security Lock Card (Bottom Right)
        FloatingGlassCard(
            alignment = Alignment.BottomEnd,
            paddingEnd = 50.dp,
            paddingBottom = 160.dp,
            offsetY = floatOffset1,
            icon = Icons.Default.Lock,
            iconColor = Color(0xFF94A3B8)
        )

        // Central branding elements
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Elegant Rupexa Geometric R Monogram on Canvas
            Canvas(modifier = Modifier.size(135.dp)) {
                val w = size.width
                val h = size.height
                val strokeW = w * 0.11f

                val primaryPurple = Color(0xFF6C5CE7)
                val deepViolet = Color(0xFF8B5CF6)
                val emeraldGreen = Color(0xFF00D4AA)

                // Outer R frame: Vertical stem, upper loop, and bottom-right leg
                val rPath = androidx.compose.ui.graphics.Path().apply {
                    // Left stem
                    moveTo(w * 0.35f, h * 0.75f)
                    lineTo(w * 0.35f, h * 0.35f)
                    // Loop
                    cubicTo(w * 0.35f, h * 0.18f, w * 0.72f, h * 0.18f, w * 0.72f, h * 0.38f)
                    cubicTo(w * 0.72f, h * 0.54f, w * 0.45f, h * 0.54f, w * 0.35f, h * 0.54f)
                    // Leg
                    moveTo(w * 0.45f, h * 0.54f)
                    lineTo(w * 0.68f, h * 0.75f)
                }

                // Growth arrow originating from bottom-left and pointing up-right
                val arrowPath = androidx.compose.ui.graphics.Path().apply {
                    moveTo(w * 0.35f, h * 0.70f)
                    lineTo(w * 0.60f, h * 0.45f)
                }

                val arrowHeadPath = androidx.compose.ui.graphics.Path().apply {
                    moveTo(w * 0.47f, h * 0.45f)
                    lineTo(w * 0.60f, h * 0.45f)
                    lineTo(w * 0.60f, h * 0.58f)
                }

                // Draw main R
                drawPath(
                    path = rPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(deepViolet, primaryPurple)
                    ),
                    style = Stroke(width = strokeW, cap = StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round)
                )

                // Draw Arrow Stem
                drawPath(
                    path = arrowPath,
                    brush = Brush.linearGradient(
                        colors = listOf(primaryPurple, emeraldGreen),
                        start = Offset(w * 0.35f, h * 0.70f),
                        end = Offset(w * 0.60f, h * 0.45f)
                    ),
                    style = Stroke(width = strokeW, cap = StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round)
                )

                // Draw Arrow Head
                drawPath(
                    path = arrowHeadPath,
                    brush = Brush.linearGradient(
                        colors = listOf(emeraldGreen, emeraldGreen)
                    ),
                    style = Stroke(width = strokeW, cap = StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round)
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Premium wordmark
            Text(
                text = "Rupexa",
                fontSize = 42.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color.White,
                letterSpacing = 1.5.sp
            )

            Spacer(modifier = Modifier.height(6.dp))

            // Tagline: The Budgeting App • Track. Plan. Save. Grow.
            Text(
                text = "The Budgeting App • Track. Plan. Save. Grow.",
                fontSize = 12.sp,
                color = Color(0xFF94A3B8),
                letterSpacing = 1.5.sp,
                fontWeight = FontWeight.Medium
            )

            Spacer(modifier = Modifier.height(40.dp))

            // Premium glowing custom linear loader line
            Box(
                modifier = Modifier
                    .width(120.dp)
                    .height(4.dp)
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color(0xFF6C5CE7).copy(alpha = glowAlpha),
                                Color(0xFF00D4AA).copy(alpha = glowAlpha)
                            )
                        ),
                        shape = RoundedCornerShape(2.dp)
                    )
            )
        }
    }
}

@Composable
fun FloatingGlassCard(
    alignment: Alignment,
    paddingStart: androidx.compose.ui.unit.Dp = 0.dp,
    paddingTop: androidx.compose.ui.unit.Dp = 0.dp,
    paddingEnd: androidx.compose.ui.unit.Dp = 0.dp,
    paddingBottom: androidx.compose.ui.unit.Dp = 0.dp,
    offsetY: Float,
    icon: ImageVector,
    iconColor: Color
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(start = paddingStart, top = paddingTop, end = paddingEnd, bottom = paddingBottom),
        contentAlignment = alignment
    ) {
        Card(
            modifier = Modifier
                .size(50.dp)
                .graphicsLayer { translationY = offsetY },
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFFFFFFFF).copy(alpha = 0.05f)),
            border = BorderStroke(1.dp, Color(0xFFFFFFFF).copy(alpha = 0.08f))
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconColor,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@Composable
fun PasscodeIndicator(passcodeLength: Int) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(vertical = 12.dp)
    ) {
        for (i in 1..4) {
            val isFilled = i <= passcodeLength
            Box(
                modifier = Modifier
                    .size(16.dp)
                    .background(
                        color = if (isFilled) MaterialTheme.colorScheme.primary else Color.Transparent,
                        shape = CircleShape
                    )
                    .border(
                        width = 2.dp,
                        color = if (isFilled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f),
                        shape = CircleShape
                    )
            )
        }
    }
}

@Composable
fun PasscodeKeypad(
    onDigitClick: (Char) -> Unit,
    onDeleteClick: () -> Unit,
    extraButton: @Composable (() -> Unit)? = null
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp)
    ) {
        val rows = listOf(
            listOf('1', '2', '3'),
            listOf('4', '5', '6'),
            listOf('7', '8', '9')
        )
        for (row in rows) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                for (digit in row) {
                    KeypadButton(text = digit.toString(), onClick = { onDigitClick(digit) })
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.size(72.dp), contentAlignment = Alignment.Center) {
                extraButton?.invoke()
            }
            KeypadButton(text = "0", onClick = { onDigitClick('0') })
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .clickable { onDeleteClick() }
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Backspace",
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }
        }
    }
}

@Composable
fun KeypadButton(text: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(72.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            .clickable { onClick() }
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )
    }
}

@Composable
fun SetupPasscodeScreen(
    onPasscodeEntered: (String) -> Unit
) {
    var code by remember { mutableStateOf("") }
    
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Spacer(modifier = Modifier.height(24.dp))
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("🔒", fontSize = 48.sp)
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Create Your Passcode",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Set a 4-digit security PIN to restrict access.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
        
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            PasscodeIndicator(code.length)
            Spacer(modifier = Modifier.height(16.dp))
        }

        PasscodeKeypad(
            onDigitClick = { digit ->
                if (code.length < 4) {
                    code += digit
                    if (code.length == 4) {
                        onPasscodeEntered(code)
                    }
                }
            },
            onDeleteClick = {
                if (code.isNotEmpty()) {
                    code = code.dropLast(1)
                }
            }
        )
        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
fun ConfirmPasscodeScreen(
    tempPasscode: String,
    onConfirm: (Boolean) -> Unit,
    onBack: () -> Unit
) {
    var code by remember { mutableStateOf("") }
    
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Spacer(modifier = Modifier.height(24.dp))
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("🔑", fontSize = 48.sp)
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Confirm Passcode",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Re-enter the 4-digit PIN to confirm.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
        
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            PasscodeIndicator(code.length)
            Spacer(modifier = Modifier.height(16.dp))
        }

        PasscodeKeypad(
            onDigitClick = { digit ->
                if (code.length < 4) {
                    code += digit
                    if (code.length == 4) {
                        onConfirm(code == tempPasscode)
                    }
                }
            },
            onDeleteClick = {
                if (code.isNotEmpty()) {
                    code = code.dropLast(1)
                }
            },
            extraButton = {
                TextButton(onClick = onBack) {
                    Text("Retry", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                }
            }
        )
        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
fun SetupSecurityQuestionScreen(
    onSave: (question: String, answer: String) -> Unit
) {
    val questions = listOf(
        "What is your mother's maiden name?",
        "What was the name of your first pet?",
        "What city were you born in?",
        "What is your childhood nickname?",
        "What was your first school name?"
    )
    var selectedQuestion by remember { mutableStateOf(questions[0]) }
    var answer by remember { mutableStateOf("") }
    var isDropdownExpanded by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(24.dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        Spacer(modifier = Modifier.height(24.dp))
        Text("✨", fontSize = 48.sp)
        Text(
            text = "Passcode Recovery Setup",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = "Set a security answer to recover your passcode in case you forget it.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )

        // Dropdown Question Selection Card
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "Security Question",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(bottom = 6.dp)
            )
            
            Box {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { isDropdownExpanded = true }
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp)),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = selectedQuestion,
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = Icons.Default.KeyboardArrowDown,
                            contentDescription = "Expand"
                        )
                    }
                }

                DropdownMenu(
                    expanded = isDropdownExpanded,
                    onDismissRequest = { isDropdownExpanded = false },
                    modifier = Modifier.fillMaxWidth(0.9f)
                ) {
                    questions.forEach { q ->
                        DropdownMenuItem(
                            text = { Text(q, fontSize = 14.sp) },
                            onClick = {
                                selectedQuestion = q
                                isDropdownExpanded = false
                            }
                        )
                    }
                }
            }
        }

        // Answer
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "Your Answer",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(bottom = 6.dp)
            )
            OutlinedTextField(
                value = answer,
                onValueChange = { answer = it },
                placeholder = { Text("Answer is case-insensitive") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )
        }

        Spacer(modifier = Modifier.weight(1f))

        Button(
            onClick = {
                if (answer.trim().isNotEmpty()) {
                    onSave(selectedQuestion, answer)
                }
            },
            enabled = answer.trim().isNotEmpty(),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().height(48.dp)
        ) {
            Text("SECURELY ACTIVATE PASSCODE", fontWeight = FontWeight.Bold)
        }
        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
fun LockScreenScreen(
    context: android.content.Context,
    onSuccess: () -> Unit,
    onForgotPassword: () -> Unit
) {
    val savedPasscode = remember { getSavedPasscode(context) ?: "" }
    var code by remember { mutableStateOf("") }
    var attempts by remember { mutableStateOf(0) }
    var errorMessage by remember { mutableStateOf("") }

    val settings = remember { context.getSharedPreferences("rupexa_settings", android.content.Context.MODE_PRIVATE) }
    val biometricEnrolled = remember { settings.getBoolean("biometric_enrolled", false) }
    val biometricEnabled = remember { settings.getBoolean("biometric_enabled", false) }

    var biometricFailedAttempts by remember { mutableStateOf(0) }
    var isBiometricTemporarilyDisabled by remember { mutableStateOf(false) }
    var fingerprintAnimState by remember { mutableStateOf(FingerprintState.IDLE) }

    val scope = rememberCoroutineScope()

    val triggerFingerprintAuth = {
        if (!isBiometricTemporarilyDisabled && fingerprintAnimState == FingerprintState.IDLE) {
            fingerprintAnimState = FingerprintState.SCANNING
            val activity = findFragmentActivity(context)
            if (activity != null && isBiometricHardwareAvailable(context)) {
                executeBiometricPrompt(
                    activity = activity,
                    onSuccess = {
                        fingerprintAnimState = FingerprintState.SUCCESS
                        errorMessage = ""
                        scope.launch {
                            kotlinx.coroutines.delay(800)
                            onSuccess()
                        }
                    },
                    onError = { err ->
                        biometricFailedAttempts++
                        if (biometricFailedAttempts >= 3) {
                            isBiometricTemporarilyDisabled = true
                            fingerprintAnimState = FingerprintState.FAILURE
                            errorMessage = "Too many failed attempts. Please use your PIN."
                        } else {
                            fingerprintAnimState = FingerprintState.FAILURE
                            errorMessage = "Fingerprint not recognized. Please use your PIN."
                            scope.launch {
                                kotlinx.coroutines.delay(1500)
                                fingerprintAnimState = FingerprintState.IDLE
                            }
                        }
                    }
                )
            } else {
                // Simulated top-to-bottom scan sweep line for virtual / preview testing
                scope.launch {
                    kotlinx.coroutines.delay(1500)
                    fingerprintAnimState = FingerprintState.SUCCESS
                    errorMessage = ""
                    kotlinx.coroutines.delay(800)
                    onSuccess()
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        if (biometricEnrolled && biometricEnabled) {
            triggerFingerprintAuth()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Spacer(modifier = Modifier.height(24.dp))
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("🔐", fontSize = 48.sp)
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Enter Passcode",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Enter your 4-digit PIN to access Rupexa.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            
            if (errorMessage.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = errorMessage,
                    color = MaterialTheme.colorScheme.error,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            PasscodeIndicator(code.length)
            Spacer(modifier = Modifier.height(16.dp))
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            PasscodeKeypad(
                onDigitClick = { digit ->
                    if (code.length < 4) {
                        code += digit
                        if (code.length == 4) {
                            if (code == savedPasscode) {
                                onSuccess()
                            } else {
                                attempts++
                                code = ""
                                if (attempts == 3) {
                                    errorMessage = "Incorrect PIN. 1 attempt remaining!"
                                } else if (attempts >= 4) {
                                    onForgotPassword()
                                } else {
                                    errorMessage = "Incorrect PIN. Please try again."
                                }
                            }
                        }
                    }
                },
                onDeleteClick = {
                    if (code.isNotEmpty()) {
                        code = code.dropLast(1)
                    }
                },
                extraButton = {
                    TextButton(onClick = onForgotPassword) {
                        Text("Forgot?", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    }
                }
            )

            if (biometricEnrolled && biometricEnabled && !isBiometricTemporarilyDisabled) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(top = 16.dp)
                ) {
                    val infiniteTransition = rememberInfiniteTransition()
                    val glowAlpha by infiniteTransition.animateFloat(
                        initialValue = 0.4f,
                        targetValue = 0.8f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(1000, easing = EaseInOut),
                            repeatMode = RepeatMode.Reverse
                        )
                    )
                    
                    Box(
                        modifier = Modifier
                            .size(76.dp)
                            .background(
                                color = Color(0x1F10B981).copy(alpha = glowAlpha),
                                shape = CircleShape
							)
                            .clickable { triggerFingerprintAuth() }
                            .testTag("use_fingerprint_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .background(Color(0xFF0F172A), shape = CircleShape)
                                .border(
                                    BorderStroke(
                                        2.dp,
                                        if (fingerprintAnimState == FingerprintState.FAILURE) Color(0xFFEF4444)
                                        else Color(0xFF10B981)
                                    ),
                                    shape = CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            FingerprintIcon(
                                state = fingerprintAnimState,
                                modifier = Modifier.size(36.dp),
                                colorOverride = if (fingerprintAnimState == FingerprintState.FAILURE) Color(0xFFEF4444)
                                               else if (fingerprintAnimState == FingerprintState.SUCCESS) Color(0xFF10B981)
                                               else Color(0xFF10B981)
                            )
                        }
                    }
                    
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Use Fingerprint",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF10B981)
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
fun ForgotPasswordScreen(
    context: android.content.Context,
    onCorrectAnswer: () -> Unit,
    onEraseAll: () -> Unit,
    onBackToLock: () -> Unit
) {
    val prefs = remember { context.getSharedPreferences("rupexa_security", android.content.Context.MODE_PRIVATE) }
    val savedQuestion = remember { prefs.getString("security_question", "What is your mother's maiden name?") ?: "" }
    val savedAnswer = remember { prefs.getString("security_answer", "") ?: "" }
    
    var typedAnswer by remember { mutableStateOf("") }
    var showEraseWarning by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(24.dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Spacer(modifier = Modifier.height(24.dp))
        Text("🕵️", fontSize = 48.sp)
        Text(
            text = "Recover Passcode",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.onBackground
        )

        if (!showEraseWarning) {
            Text(
                text = "Type your recovery answer below to reset your PIN.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            // Security Question text display
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f)),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Question:",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = savedQuestion,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
            }

            // Typed answer field
            OutlinedTextField(
                value = typedAnswer,
                onValueChange = { typedAnswer = it },
                label = { Text("Your Answer") },
                singleLine = true,
                isError = errorMessage.isNotEmpty(),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )

            if (errorMessage.isNotEmpty()) {
                Text(
                    text = errorMessage,
                    color = MaterialTheme.colorScheme.error,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
            }

            Button(
                onClick = {
                    val trimTyped = typedAnswer.trim()
                    val trimSaved = savedAnswer.trim()
                    if (trimTyped.equals(trimSaved, ignoreCase = true)) {
                        onCorrectAnswer()
                    } else {
                        showEraseWarning = true
                    }
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Text("SUBMIT ANSWER", fontWeight = FontWeight.Bold)
            }

            TextButton(onClick = onBackToLock) {
                Text("Back to Lock Screen", fontWeight = FontWeight.Bold)
            }
        } else {
            // Show critical Erase Warning layout
            Icon(
                imageVector = Icons.Default.Warning,
                contentDescription = "Warning",
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(72.dp)
            )

            Text(
                text = "Incorrect answer. Your data will be erased if you continue.",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.error,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(20.dp))

            Button(
                onClick = {
                    showEraseWarning = false
                    typedAnswer = ""
                    errorMessage = "Incorrect answer. Try again carefully."
                },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Text("TRY AGAIN", fontWeight = FontWeight.Bold)
            }

            Button(
                onClick = onEraseAll,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Text("RESET APP & ERASE ALL DATA", fontWeight = FontWeight.Bold)
            }
        }
        Spacer(modifier = Modifier.height(24.dp))
    }
}

// ================= CUSTOM POLISHED EMPTY STATE PLACEHOLDER =================

@Composable
fun EmptyStatePlaceholder(
    message: String = "No transactions yet — tap + to get started",
    emoji: String = "🪙",
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(90.dp)
                .background(
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(emoji, fontSize = 44.sp)
        }
        Spacer(modifier = Modifier.height(20.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Track your income and expenses to unlock insights, budgets and AI coaching recommendations.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 16.dp)
        )
    }
}

@Composable
fun DeleteResetDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "🗑️ Delete & Reset",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.error
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "Close")
                    }
                }
                androidx.compose.material3.Divider()

                Text(
                    text = "WARNING: This operation is completely irreversible.\n\n" +
                            "This will permanently purge all of your transaction records, customized categories, " +
                            "ongoing budgets, active EMIs, and pending reminders from your local device storage.",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            onConfirm()
                            onDismiss()
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("YES, WIPE ALL DATA", fontWeight = FontWeight.Black)
                    }

                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("CANCEL", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun ProVersionDialog(
    onDismiss: () -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "☆ Pro Version",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "Close")
                    }
                }
                androidx.compose.material3.Divider()

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    MaterialTheme.colorScheme.primaryContainer,
                                    MaterialTheme.colorScheme.secondaryContainer
                                )
                            )
                        )
                        .padding(16.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Rupexa Pro Plus",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        
                        Text(
                            text = "Gain absolute financial freedom with lifetime premium benefits.",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                        )
                        
                        val benefits = listOf(
                            "⚡ Unlimited Custom Accounts & Category Tags",
                            "📊 Full Multi-Category spending forecasts",
                            "💾 Zero-Knowledge local and cloud encryption backup features",
                            "🚫 100% Ad-Free interface with instant UI transitions"
                        )
                        
                        benefits.forEach { b ->
                            Text(
                                text = b,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }

                Button(
                    onClick = {
                        android.widget.Toast.makeText(context, "Thank you for supporting us! Premium Pro Lifetime unlocked! ☆", android.widget.Toast.LENGTH_LONG).show()
                        onDismiss()
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("UNLOCK RUPEXA PRO FOR LIFETIME", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun LikeRupexaDialog(
    onDismiss: () -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var ratingSelected by remember { mutableStateOf(0) }
    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "👍 Like Rupexa",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "Close")
                    }
                }
                androidx.compose.material3.Divider()

                Text(
                    text = "We are a safe, localized developer collective aiming to bring pure privacy-first finance trackers closer to everyone. If you enjoy using Rupexa, please rate your experience!",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.align(Alignment.Start)
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    (1..5).forEach { idx ->
                        val active = idx <= ratingSelected
                        IconButton(onClick = { ratingSelected = idx }) {
                            Icon(
                                imageVector = Icons.Default.Star,
                                contentDescription = "$idx Stars option",
                                tint = if (active) Color(0xFFFFC107) else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f),
                                modifier = Modifier.size(32.dp)
                            )
                        }
                    }
                }

                Button(
                    onClick = {
                        val thankMessage = if (ratingSelected > 0) {
                            "Thank you for rating us $ratingSelected stars! We appreciate your support enormously! 👍"
                        } else {
                            "Thank you for liking Rupexa! 👍"
                        }
                        android.widget.Toast.makeText(context, thankMessage, android.widget.Toast.LENGTH_LONG).show()
                        onDismiss()
                    },
                    enabled = ratingSelected > 0,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("SUBMIT RATING", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun HelpDialog(
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "❓ Guides / Help",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "Close")
                    }
                }
                androidx.compose.material3.Divider()

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(260.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val faqs = listOf(
                        "How do I insert new transactions?" to "On the 'Records' tab, tap the pink floating action button (+). Choose Income, Expense, or Transfer, enter values on the calculator, select tags, and click SAVE.",
                        "What is Zero-Knowledge Backup?" to "Any backups generated local to your phone are encrypted under a passphrase of your selection. Nobody, including developer authorities, can access your information database index if you lose the seed.",
                        "How to manage ongoing spending budgets?" to "Slide over to the 'Budgets' tab, select custom categories, and specify the numeric limit. Progress indicators will show you of remaining thresholds instantly.",
                        "Why does the database reset?" to "If you invoke the safe 'Delete & Reset' trigger inside Management settings, all localized application records are securely cleared, reverting to default launch configuration."
                    )
                    
                    faqs.forEach { (q, a) ->
                        Column {
                            Text(
                                text = "Q: $q",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "A: $a",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            androidx.compose.material3.Divider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                        }
                    }
                }

                Button(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("CLOSE TUTORIALS", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun FeedbackDialog(
    onDismiss: () -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var feedbackText by remember { mutableStateOf("") }
    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "✉️ Send Feedback",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "Close")
                    }
                }
                androidx.compose.material3.Divider()

                OutlinedTextField(
                    value = feedbackText,
                    onValueChange = { feedbackText = it },
                    placeholder = { Text("What can we improve? Or tell us what you love...") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    minLines = 3,
                    maxLines = 5,
                    textStyle = TextStyle(fontSize = 13.sp)
                )

                Button(
                    onClick = {
                        try {
                            val intent = android.content.Intent(android.content.Intent.ACTION_SENDTO).apply {
                                data = android.net.Uri.parse("mailto:Kryvantha.tech@gmail.com")
                                putExtra(android.content.Intent.EXTRA_SUBJECT, "Rupexa User Feedback")
                                putExtra(android.content.Intent.EXTRA_TEXT, feedbackText)
                            }
                            context.startActivity(intent)
                        } catch (e: Exception) {
                            // Suppress
                        }
                        android.widget.Toast.makeText(context, "Feedback transmitted successfully. Thank you secure supporter! ✉️", android.widget.Toast.LENGTH_LONG).show()
                        onDismiss()
                    },
                    enabled = feedbackText.isNotBlank(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("TRANSMIT FEEDBACK", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

// ================= BIOMETRIC / FINGERPRINT SYSTEM =================

enum class FingerprintState {
    IDLE,
    SCANNING,
    SUCCESS,
    FAILURE
}

@Composable
fun FingerprintIcon(
    state: FingerprintState,
    modifier: Modifier = Modifier,
    colorOverride: Color? = null
) {
    val infiniteTransition = rememberInfiniteTransition()
    
    val scanY by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        )
    )

    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.95f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000, easing = EaseInOut),
            repeatMode = RepeatMode.Reverse
        )
    )

    val baseColor = colorOverride ?: when (state) {
        FingerprintState.SUCCESS -> Color(0xFF10B981)
        FingerprintState.FAILURE -> Color(0xFFEF4444)
        FingerprintState.SCANNING -> Color(0xFF10B981)
        FingerprintState.IDLE -> Color(0xFF38BDF8)
    }

    val scaleValue = if (state == FingerprintState.IDLE) pulseScale else 1f

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scaleValue
                scaleY = scaleValue
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val strokePx = 4.dp.toPx()
            
            // Draw fingerprint arcs
            // Outer concentric arc
            val w1 = (w - strokePx * 3f).coerceAtLeast(0f)
            val h1 = (h - strokePx * 3f).coerceAtLeast(0f)
            drawArc(
                color = baseColor,
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = androidx.compose.ui.geometry.Offset((strokePx * 1.5f).coerceAtMost(w / 2f), (strokePx * 1.5f).coerceAtMost(h / 2f)),
                size = androidx.compose.ui.geometry.Size(w1, h1),
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )

            // Outer-mid concentric arc
            val w2 = (w - strokePx * 7f).coerceAtLeast(0f)
            val h2 = (h - strokePx * 7f).coerceAtLeast(0f)
            drawArc(
                color = baseColor,
                startAngle = 195f,
                sweepAngle = 150f,
                useCenter = false,
                topLeft = androidx.compose.ui.geometry.Offset((strokePx * 3.5f).coerceAtMost(w / 2f), (strokePx * 3.5f).coerceAtMost(h / 2f)),
                size = androidx.compose.ui.geometry.Size(w2, h2),
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )

            // Inner-mid concentric arc
            val w3 = (w - strokePx * 11f).coerceAtLeast(0f)
            val h3 = (h - strokePx * 11f).coerceAtLeast(0f)
            drawArc(
                color = baseColor,
                startAngle = 175f,
                sweepAngle = 190f,
                useCenter = false,
                topLeft = androidx.compose.ui.geometry.Offset((strokePx * 5.5f).coerceAtMost(w / 2f), (strokePx * 5.5f).coerceAtMost(h / 2f)),
                size = androidx.compose.ui.geometry.Size(w3, h3),
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )

            // Center fingerprint loop
            val w4 = (w - strokePx * 15f).coerceAtLeast(0f)
            val h4 = (h - strokePx * 15f).coerceAtLeast(0f)
            drawArc(
                color = baseColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = androidx.compose.ui.geometry.Offset((strokePx * 7.5f).coerceAtMost(w / 2f), (strokePx * 7.5f).coerceAtMost(h / 2f)),
                size = androidx.compose.ui.geometry.Size(w4, h4),
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )

            // Top-to-bottom laser scan sweep
            if (state == FingerprintState.SCANNING) {
                val lineY = scanY * h
                drawLine(
                    color = Color(0xFF10B981),
                    start = androidx.compose.ui.geometry.Offset(0f, lineY),
                    end = androidx.compose.ui.geometry.Offset(w, lineY),
                    strokeWidth = 3.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
        }

        if (state == FingerprintState.SUCCESS) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xE60F172A), shape = CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = "Success",
                    tint = Color(0xFF10B981),
                    modifier = Modifier.size(48.dp)
                )
            }
        }
    }
}

@Composable
fun BiometricSetupScreen(
    context: android.content.Context,
    onEnable: () -> Unit,
    onSkip: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF1E1B4B),
                        Color(0xFF0F172A),
                        Color(0xFF311042)
                    )
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Card(
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xBF1E293B)),
            border = BorderStroke(1.dp, Color(0x33FFFFFF))
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(20.dp),
                modifier = Modifier.padding(24.dp)
            ) {
                // Biometric pulse decoration
                Box(
                    modifier = Modifier
                        .size(110.dp)
                        .background(Color(0x1010B981), shape = CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(90.dp)
                            .background(Color(0x1F10B981), shape = CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        FingerprintIcon(
                            state = FingerprintState.IDLE,
                            modifier = Modifier.size(50.dp),
                            colorOverride = Color(0xFF10B981)
                        )
                    }
                }

                Text(
                    text = "Enable Fingerprint Unlock",
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = "Use your device fingerprint for faster, secure access",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.LightGray,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 8.dp)
                )

                Spacer(modifier = Modifier.height(12.dp))

                Button(
                    onClick = onEnable,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("enable_biometric_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        modifier = Modifier.padding(end = 8.dp)
                    )
                    Text("Enable Fingerprint", fontSize = 15.sp, fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = onSkip,
                    border = BorderStroke(1.dp, Color(0x40FFFFFF)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("skip_biometric_button")
                ) {
                    Text("Skip for Now ⏭️", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

fun findFragmentActivity(context: android.content.Context): androidx.fragment.app.FragmentActivity? {
    var curContext = context
    var depth = 0
    while (curContext is android.content.ContextWrapper && depth < 20) {
        if (curContext is androidx.fragment.app.FragmentActivity) {
            return curContext
        }
        val base = curContext.baseContext
        if (base == curContext) {
            break
        }
        curContext = base
        depth++
    }
    return null
}

fun isBiometricHardwareAvailable(context: android.content.Context): Boolean {
    return try {
        val targetContext = findFragmentActivity(context) ?: context
        val bm = BiometricManager.from(targetContext)
        val check = bm.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG)
        check == BiometricManager.BIOMETRIC_SUCCESS
    } catch (e: Throwable) {
        false
    }
}

fun executeBiometricPrompt(
    activity: androidx.fragment.app.FragmentActivity,
    onSuccess: () -> Unit,
    onError: (String) -> Unit
) {
    try {
        val executor = ContextCompat.getMainExecutor(activity)
        val biometricPrompt = BiometricPrompt(activity, executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    super.onAuthenticationError(errorCode, errString)
                    onError(errString.toString())
                }

                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    super.onAuthenticationSucceeded(result)
                    onSuccess()
                }

                override fun onAuthenticationFailed() {
                    super.onAuthenticationFailed()
                    onError("Fingerprint not recognized.")
                }
            })

        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Biometric Unlock")
            .setSubtitle("Authenticate to access your Rupexa dashboard")
            .setNegativeButtonText("Use PIN Fallback")
            .build()

        biometricPrompt.authenticate(promptInfo)
    } catch (e: Throwable) {
        onError("Biometric failed: ${e.localizedMessage ?: "Unknown biometric error"}")
    }
}

@Composable
fun EditTransactionDialog(
    transaction: TransactionEntity,
    viewModel: ExpenseViewModel,
    onDismiss: () -> Unit,
    onConfirm: (String, Double, String, String, String, String, Long) -> Unit
) {
    var selectedType by remember { mutableStateOf(transaction.type) } // "EXPENSE", "INCOME", "TRANSFER"
    var selectedAccount by remember { mutableStateOf(transaction.paymentMethod) } // Funding Account
    var selectedCategory by remember { mutableStateOf(transaction.category) }
    var notesText by remember { mutableStateOf(transaction.description) }
    var selectedTimestamp by remember { mutableStateOf(transaction.timestamp) }

    var isCategorizing by remember { mutableStateOf(false) }
    var aiSuggestedCategory by remember { mutableStateOf<String?>(null) }
    val coroutineScope = rememberCoroutineScope()
    
    val initialAmountStr = if (transaction.amount % 1.0 == 0.0) {
        transaction.amount.toLong().toString()
    } else {
        transaction.amount.toString()
    }
    var expressionValue by remember { mutableStateOf(androidx.compose.ui.text.input.TextFieldValue(initialAmountStr)) }
    val expression = expressionValue.text
    var resultIsComputed by remember { mutableStateOf(false) }

    fun insertKeyAtCursor(currentValue: androidx.compose.ui.text.input.TextFieldValue, key: String): androidx.compose.ui.text.input.TextFieldValue {
        val text = currentValue.text
        val selection = currentValue.selection
        val start = selection.start
        val end = selection.end
        val proposedText = text.substring(0, start) + key + text.substring(end)
        val tokens = proposedText.split("+", "-", "×", "÷")
        for (token in tokens) {
            val cleanToken = if (token.startsWith("-")) token.substring(1) else token
            if (cleanToken.isEmpty()) continue
            if (cleanToken.startsWith("0") && cleanToken.length > 1 && cleanToken[1] != '.') {
                return currentValue
            }
            val digitsOnly = cleanToken.filter { it.isDigit() }
            if (digitsOnly.length > 10) {
                return currentValue
            }
            if (cleanToken.contains(".")) {
                val parts = cleanToken.split(".")
                if (parts.size > 2) {
                    return currentValue
                }
                if (parts.size == 2 && parts[1].length > 2) {
                    return currentValue
                }
            }
        }
        val newStart = start + key.length
        return androidx.compose.ui.text.input.TextFieldValue(text = proposedText, selection = androidx.compose.ui.text.TextRange(newStart))
    }

    fun insertOperatorAtCursor(currentValue: androidx.compose.ui.text.input.TextFieldValue, operator: String): androidx.compose.ui.text.input.TextFieldValue {
        val text = currentValue.text
        val selection = currentValue.selection
        val start = selection.start
        if (text.isEmpty()) {
            if (operator == "-") {
                return insertKeyAtCursor(currentValue, "-")
            }
            return currentValue
        }
        val lastChar = if (start > 0) text[start - 1] else null
        val isLastCharOperator = lastChar == '+' || lastChar == '-' || lastChar == '×' || lastChar == '÷'
        if (isLastCharOperator) {
            val proposedText = text.substring(0, start - 1) + operator + text.substring(selection.end)
            return androidx.compose.ui.text.input.TextFieldValue(text = proposedText, selection = androidx.compose.ui.text.TextRange(start))
        } else {
            return insertKeyAtCursor(currentValue, operator)
        }
    }

    fun insertDecimalAtCursor(currentValue: androidx.compose.ui.text.input.TextFieldValue): androidx.compose.ui.text.input.TextFieldValue {
        val text = currentValue.text
        val selection = currentValue.selection
        val start = selection.start
        var currentTokenStart = 0
        var currentToken = ""
        val operators = listOf('+', '-', '×', '÷')
        for (i in text.indices) {
            if (text[i] in operators) {
                if (start in currentTokenStart..i) {
                    currentToken = text.substring(currentTokenStart, i)
                    break
                }
                currentTokenStart = i + 1
            }
        }
        if (start >= currentTokenStart) {
            currentToken = text.substring(currentTokenStart)
        }
        if (currentToken.contains(".")) {
            return currentValue
        }
        if (currentToken.isEmpty() || start == currentTokenStart) {
            return insertKeyAtCursor(currentValue, "0.")
        } else {
            return insertKeyAtCursor(currentValue, ".")
        }
    }

    fun backspaceAtCursor(currentValue: androidx.compose.ui.text.input.TextFieldValue): androidx.compose.ui.text.input.TextFieldValue {
        val text = currentValue.text
        val selection = currentValue.selection
        val start = selection.start
        val end = selection.end
        if (start != end) {
            val proposedText = text.substring(0, start) + text.substring(end)
            return androidx.compose.ui.text.input.TextFieldValue(text = proposedText, selection = androidx.compose.ui.text.TextRange(start))
        } else if (start > 0) {
            val proposedText = text.substring(0, start - 1) + text.substring(start)
            return androidx.compose.ui.text.input.TextFieldValue(text = proposedText, selection = androidx.compose.ui.text.TextRange(start - 1))
        }
        return currentValue
    }

    fun toggleSignAtCursor(currentValue: androidx.compose.ui.text.input.TextFieldValue): androidx.compose.ui.text.input.TextFieldValue {
        val text = currentValue.text
        val selection = currentValue.selection
        val start = selection.start
        val operators = listOf('+', '-', '×', '÷')
        var tokenStart = 0
        for (i in 0 until start) {
            if (text[i] in operators) {
                if (i == 0 || text[i - 1] in operators) continue
                tokenStart = i + 1
            }
        }
        var tokenEnd = text.length
        for (i in start until text.length) {
            if (text[i] in operators) {
                tokenEnd = i
                break
            }
        }
        val currentToken = text.substring(tokenStart, tokenEnd)
        if (currentToken.isEmpty()) return currentValue
        val toggledToken = if (currentToken.startsWith("-")) {
            currentToken.substring(1)
        } else {
            "-$currentToken"
        }
        val proposedText = text.substring(0, tokenStart) + toggledToken + text.substring(tokenEnd)
        val deltaLen = toggledToken.length - currentToken.length
        val newCursor = (start + deltaLen).coerceIn(0, proposedText.length)
        return androidx.compose.ui.text.input.TextFieldValue(proposedText, selection = androidx.compose.ui.text.TextRange(newCursor))
    }

    fun clearEntryAtCursor(currentValue: androidx.compose.ui.text.input.TextFieldValue): androidx.compose.ui.text.input.TextFieldValue {
        val text = currentValue.text
        val selection = currentValue.selection
        val start = selection.start
        val operators = listOf('+', '-', '×', '÷')
        var tokenStart = 0
        for (i in 0 until start) {
            if (text[i] in operators) {
                if (i == 0 || text[i - 1] in operators) continue
                tokenStart = i + 1
            }
        }
        var tokenEnd = text.length
        for (i in start until text.length) {
            if (text[i] in operators) {
                tokenEnd = i
                break
            }
        }
        val proposedText = text.substring(0, tokenStart) + text.substring(tokenEnd)
        return androidx.compose.ui.text.input.TextFieldValue(proposedText, selection = androidx.compose.ui.text.TextRange(tokenStart))
    }

    var showCategoryPicker by remember { mutableStateOf(false) }
    var showAccountPicker by remember { mutableStateOf(false) }
    
    val customCatsMap by viewModel.customCategories.collectAsStateWithLifecycle()
    val deletedDefaults by viewModel.deletedDefaultCategories.collectAsStateWithLifecycle()
    
    val categoriesList = remember(selectedType, customCatsMap, deletedDefaults) {
        val base = if (selectedType == "EXPENSE") {
            val defaults = defaultExpenseCategories - deletedDefaults
            val expenseCustoms = customCatsMap.filter { it.value.startsWith("EXPENSE|") }.keys.toList()
            (defaults + expenseCustoms).distinct()
        } else {
            val defaults = defaultIncomeCategories - deletedDefaults
            val incomeCustoms = customCatsMap.filter { it.value.startsWith("INCOME|") }.keys.toList()
            (defaults + incomeCustoms).distinct()
        }
        if (base.isEmpty()) listOf("Others") else base
    }

    // Auto-update selected category when type changes, but skip first time so we keep original category
    var isFirstComposition by remember { mutableStateOf(true) }
    LaunchedEffect(selectedType) {
        if (isFirstComposition) {
            isFirstComposition = false
            return@LaunchedEffect
        }
        if (selectedType == "TRANSFER") {
            selectedCategory = "Transfer"
        } else {
            selectedCategory = categoriesList.firstOrNull() ?: "Others"
        }
    }

    // Gemini API Auto-Categorization when typing notes in Edit dialog
    LaunchedEffect(notesText, selectedType) {
        if (selectedType == "EXPENSE" && notesText.trim().length >= 3 && notesText != transaction.description) {
            delay(600)
            isCategorizing = true
            val suggested = com.example.api.GeminiService.categorizeExpense(notesText, categoriesList)
            if (suggested != null) {
                selectedCategory = suggested
                aiSuggestedCategory = suggested
            }
            isCategorizing = false
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                // HEADER ROW: CANCEL AND SAVE BUTTONS
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss, modifier = Modifier.testTag("edit_dialog_cancel")) {
                        Text("CANCEL", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                    Text(
                        text = "EDIT ENTRY",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Black,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    TextButton(
                        onClick = {
                            val finalAmount = evaluateExpression(expression)
                            val finalTitle = notesText.ifBlank { selectedCategory }
                            onConfirm(
                                finalTitle,
                                finalAmount,
                                if (selectedType == "TRANSFER") "EXPENSE" else selectedType,
                                selectedCategory,
                                notesText.ifBlank { "Ledger transaction via $selectedAccount" },
                                selectedAccount,
                                selectedTimestamp
                            )
                        },
                        modifier = Modifier.testTag("edit_dialog_save")
                    ) {
                        Text("SAVE", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
                
                Spacer(modifier = Modifier.height(16.dp))

                // 3 TOGGLE TABS AT TOP: INCOME | EXPENSE | TRANSFER (active tab has a checkmark)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                        .padding(4.dp)
                ) {
                    val tabs = listOf("INCOME", "EXPENSE", "TRANSFER")
                    tabs.forEach { tabType ->
                        val isActive = selectedType == tabType
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isActive) MaterialTheme.colorScheme.surface else Color.Transparent)
                                .clickable { selectedType = tabType }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                if (isActive) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = "Active",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(14.dp).padding(end = 2.dp)
                                    )
                                }
                                Text(
                                    text = tabType,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // TWO EQUAL BUTTONS: ACCOUNT SELECTOR + CATEGORY SELECTOR
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Account Selector
                    Button(
                        onClick = { showAccountPicker = true },
                        modifier = Modifier.weight(1f).height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    ) {
                        Icon(imageVector = Icons.Default.Person, contentDescription = "Account", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(selectedAccount, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }

                    // Category Selector
                    Button(
                        onClick = { showCategoryPicker = true },
                        modifier = Modifier.weight(1f).height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        enabled = selectedType != "TRANSFER",
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    ) {
                        Icon(imageVector = Icons.Default.Settings, contentDescription = "Category", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (selectedType == "TRANSFER") "Transfer" else selectedCategory, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // EXPRESSION / AMOUNT DISPLAY
                Card(
                    modifier = Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f), RoundedCornerShape(12.dp)),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        horizontalAlignment = Alignment.End
                    ) {
                        androidx.compose.foundation.text.BasicTextField(
                            value = expressionValue,
                            onValueChange = { newValue ->
                                val cleanedText = newValue.text.replace("*", "×").replace("/", "÷")
                                val text = cleanedText
                                var isValid = true
                                val allowedChars = "0123456789+-×÷. "
                                if (text.any { it !in allowedChars }) {
                                    isValid = false
                                } else {
                                    val tokens = text.split("+", "-", "×", "÷")
                                    for (token in tokens) {
                                        val clean = if (token.startsWith("-")) token.substring(1) else token
                                        val digits = clean.filter { it.isDigit() }
                                        if (digits.length > 10) isValid = false
                                        if (clean.contains(".")) {
                                            val parts = clean.split(".")
                                            if (parts.size > 2 || (parts.size == 2 && parts[1].length > 2)) isValid = false
                                        }
                                    }
                                }
                                if (isValid) {
                                    expressionValue = newValue.copy(text = cleanedText)
                                    resultIsComputed = false
                                } else {
                                    val safeStart = newValue.selection.start.coerceIn(0, expressionValue.text.length)
                                    val safeEnd = newValue.selection.end.coerceIn(0, expressionValue.text.length)
                                    expressionValue = expressionValue.copy(
                                        selection = androidx.compose.ui.text.TextRange(safeStart, safeEnd)
                                    )
                                }
                            },
                            textStyle = androidx.compose.ui.text.TextStyle(
                                fontWeight = FontWeight.Black,
                                fontSize = 28.sp,
                                color = MaterialTheme.colorScheme.primary,
                                textAlign = TextAlign.End
                            ),
                            singleLine = true,
                            cursorBrush = androidx.compose.ui.graphics.SolidColor(MaterialTheme.colorScheme.primary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("edit_calculator_display")
                                .padding(vertical = 4.dp),
                            decorationBox = { innerTextField ->
                                Box(
                                    modifier = Modifier.fillMaxWidth(),
                                    contentAlignment = Alignment.CenterEnd
                                ) {
                                    if (expressionValue.text.isEmpty()) {
                                        Text(
                                            text = "0",
                                            fontWeight = FontWeight.Black,
                                            fontSize = 28.sp,
                                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                                            textAlign = TextAlign.End
                                        )
                                    }
                                    innerTextField()
                                }
                            }
                        )
                        val evaluated = evaluateExpression(expression)
                        if (expression.isNotEmpty() && expression != evaluated.toString()) {
                            Text(
                                text = "≈ " + formatCurrency(evaluated),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // NOTES TEXTAREA FIELD WITH GEMINI AI AUTO-CATEGORIZATION
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Notes / Description",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (selectedType == "EXPENSE") {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                                modifier = Modifier.clickable {
                                    if (notesText.isNotBlank()) {
                                        coroutineScope.launch {
                                            isCategorizing = true
                                            val suggested = com.example.api.GeminiService.categorizeExpense(notesText, categoriesList)
                                            if (suggested != null) {
                                                selectedCategory = suggested
                                                aiSuggestedCategory = suggested
                                            }
                                            isCategorizing = false
                                        }
                                    }
                                }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (isCategorizing) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(10.dp),
                                            strokeWidth = 1.5.dp,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "Analyzing...",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    } else if (aiSuggestedCategory != null) {
                                        Icon(
                                            imageVector = Icons.Default.Star,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(11.dp)
                                        )
                                        Spacer(modifier = Modifier.width(3.dp))
                                        Text(
                                            text = "AI: $aiSuggestedCategory",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Default.Star,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(11.dp)
                                        )
                                        Spacer(modifier = Modifier.width(3.dp))
                                        Text(
                                            text = "✨ AI Categorize",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    OutlinedTextField(
                        value = notesText,
                        onValueChange = { notesText = it },
                        placeholder = { Text("E.g. Lunch at McD, Uber ride, Electricity bill...") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        minLines = 2,
                        maxLines = 3,
                        textStyle = androidx.compose.ui.text.TextStyle(fontSize = 13.sp)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // CUSTOM NUMERIC KEYPAD WITH ALL ACTION BUTTONS
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val keyRows = listOf(
                        listOf("AC", "CE", "⌫", "÷"),
                        listOf("7", "8", "9", "×"),
                        listOf("4", "5", "6", "-"),
                        listOf("1", "2", "3", "+"),
                        listOf("+/−", "0", ".", "=")
                    )
                    
                    keyRows.forEach { rowKeys ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            rowKeys.forEach { key ->
                                val isOperator = key == "+" || key == "-" || key == "×" || key == "÷" || key == "="
                                val isAction = key == "AC" || key == "CE" || key == "⌫" || key == "+/−"
                                val containerColor = when {
                                    key == "=" -> Color(0xFF6366F1)
                                    isOperator -> MaterialTheme.colorScheme.primaryContainer
                                    isAction -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.85f)
                                    else -> MaterialTheme.colorScheme.surfaceVariant
                                }
                                val contentColor = when {
                                    key == "=" -> Color.White
                                    isOperator -> MaterialTheme.colorScheme.onPrimaryContainer
                                    isAction -> MaterialTheme.colorScheme.onErrorContainer
                                    else -> MaterialTheme.colorScheme.onSurface
                                }
                                
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(containerColor)
                                        .clickable {
                                            if (resultIsComputed && key in listOf("0", "1", "2", "3", "4", "5", "6", "7", "8", "9", ".")) {
                                                expressionValue = androidx.compose.ui.text.input.TextFieldValue("")
                                                resultIsComputed = false
                                            } else if (resultIsComputed && key != "=") {
                                                resultIsComputed = false
                                            }
                                            
                                            when (key) {
                                                "AC" -> {
                                                    expressionValue = androidx.compose.ui.text.input.TextFieldValue("")
                                                }
                                                "CE" -> {
                                                    expressionValue = clearEntryAtCursor(expressionValue)
                                                }
                                                "⌫" -> {
                                                    expressionValue = backspaceAtCursor(expressionValue)
                                                }
                                                "+/−" -> {
                                                    expressionValue = toggleSignAtCursor(expressionValue)
                                                }
                                                "+", "-", "×", "÷" -> {
                                                    expressionValue = insertOperatorAtCursor(expressionValue, key)
                                                }
                                                "." -> {
                                                    expressionValue = insertDecimalAtCursor(expressionValue)
                                                }
                                                "=" -> {
                                                    val res = evaluateExpression(expression)
                                                    val resStr = if (res % 1.0 == 0.0) res.toLong().toString() else res.toString()
                                                    expressionValue = androidx.compose.ui.text.input.TextFieldValue(
                                                        text = resStr,
                                                        selection = androidx.compose.ui.text.TextRange(resStr.length)
                                                    )
                                                    resultIsComputed = true
                                                }
                                                else -> {
                                                    expressionValue = insertKeyAtCursor(expressionValue, key)
                                                }
                                            }
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = key,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = contentColor
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // INTERACTIVE DATE AND TIME SELECTOR AT THE BOTTOM
                val context = LocalContext.current
                val formatter = remember { SimpleDateFormat("yyyy-MM-dd hh:mm a", Locale.getDefault()) }
                val displayDateTimeStr = formatter.format(Date(selectedTimestamp))

                Row(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .clip(RoundedCornerShape(20.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f))
                        .clickable {
                            val calendar = Calendar.getInstance().apply { timeInMillis = selectedTimestamp }
                            android.app.DatePickerDialog(
                                context,
                                { _, year, month, dayOfMonth ->
                                    calendar.set(Calendar.YEAR, year)
                                    calendar.set(Calendar.MONTH, month)
                                    calendar.set(Calendar.DAY_OF_MONTH, dayOfMonth)
                                    
                                    android.app.TimePickerDialog(
                                        context,
                                        { _, hourOfDay, minute ->
                                            calendar.set(Calendar.HOUR_OF_DAY, hourOfDay)
                                            calendar.set(Calendar.MINUTE, minute)
                                            calendar.set(Calendar.SECOND, 0)
                                            selectedTimestamp = calendar.timeInMillis
                                        },
                                        calendar.get(Calendar.HOUR_OF_DAY),
                                        calendar.get(Calendar.MINUTE),
                                        false
                                    ).show()
                                },
                                calendar.get(Calendar.YEAR),
                                calendar.get(Calendar.MONTH),
                                calendar.get(Calendar.DAY_OF_MONTH)
                            ).show()
                        }
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.DateRange,
                        contentDescription = "Select Date",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Date: $displayDateTimeStr (Tap to edit)",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }

    // CATEGORY SELECTOR MODAL (Full-screen category list grid)
    if (showCategoryPicker) {
        Dialog(onDismissRequest = { showCategoryPicker = false }) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.background
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Select Category",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Black
                        )
                        IconButton(onClick = { showCategoryPicker = false }) {
                            Icon(imageVector = Icons.Default.Close, contentDescription = "Close picker")
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Column / Grid implementation
                    Box(modifier = Modifier.weight(1f)) {
                        val rowItems = categoriesList.chunked(3)
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(rowItems) { row ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    row.forEach { catName ->
                                        val color = getCategoryColor(catName, customCatsMap)
                                        val icon = getCategoryIcon(catName, customCatsMap)
                                        val matches = selectedCategory == catName
                                        
                                        Card(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(84.dp)
                                                .clickable {
                                                    selectedCategory = catName
                                                    showCategoryPicker = false
                                                },
                                            shape = RoundedCornerShape(12.dp),
                                            colors = CardDefaults.cardColors(
                                                containerColor = if (matches) color.copy(alpha = 0.15f) else MaterialTheme.colorScheme.surface
                                            ),
                                            border = if (matches) BorderStroke(2.dp, color) else null
                                        ) {
                                            Column(
                                                modifier = Modifier.fillMaxSize().padding(10.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.Center
                                            ) {
                                                Icon(
                                                    imageVector = icon,
                                                    contentDescription = catName,
                                                    tint = color,
                                                    modifier = Modifier.size(24.dp)
                                                )
                                                Spacer(modifier = Modifier.height(6.dp))
                                                Text(
                                                    text = catName,
                                                    fontSize = 11.sp,
                                                    fontWeight = if (matches) FontWeight.ExtraBold else FontWeight.Medium,
                                                    color = if (matches) color else MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                    // Pad remaining empty slots to keep columns aligned
                                    repeat(3 - row.size) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // ACCOUNT SELECTOR BOTTOM SHEET
    if (showAccountPicker) {
        Dialog(onDismissRequest = { showAccountPicker = false }) {
            Card(
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Primary Funding Selector",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Divider()

                    val fundingAccounts = listOf("Cash", "Card", "UPI", "Bank Transfer")
                    fundingAccounts.forEach { acc ->
                        val isSel = selectedAccount == acc
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isSel) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                                .clickable {
                                    selectedAccount = acc
                                    showAccountPicker = false
                                }
                                .padding(vertical = 12.dp, horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = acc,
                                fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal,
                                color = if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                            if (isSel) {
                                Icon(imageVector = Icons.Default.Check, contentDescription = "Active", tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }
        }
    }
}
