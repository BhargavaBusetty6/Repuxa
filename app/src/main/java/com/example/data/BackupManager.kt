package com.example.data

import android.content.Context
import android.util.Base64
import com.example.data.entity.BudgetEntity
import com.example.data.entity.EmiEntity
import com.example.data.entity.ReminderEntity
import com.example.data.entity.TransactionEntity
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

object BackupCrypto {
    private const val ITERATION_COUNT = 1000
    private const val KEY_LENGTH = 256
    private const val SALT_LENGTH = 16
    private const val IV_LENGTH = 16

    fun encrypt(plainText: String, password: CharArray): String {
        val random = SecureRandom()
        val salt = ByteArray(SALT_LENGTH)
        random.nextBytes(salt)

        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA1")
        val spec = PBEKeySpec(password, salt, ITERATION_COUNT, KEY_LENGTH)
        val tmp = factory.generateSecret(spec)
        val secret = SecretKeySpec(tmp.encoded, "AES")

        val cipher = Cipher.getInstance("AES/CBC/PKCS5Padding")
        cipher.init(Cipher.ENCRYPT_MODE, secret)
        val iv = cipher.iv

        val encryptedTextBytes = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))

        val combined = ByteArray(SALT_LENGTH + IV_LENGTH + encryptedTextBytes.size)
        System.arraycopy(salt, 0, combined, 0, SALT_LENGTH)
        System.arraycopy(iv, 0, combined, SALT_LENGTH, IV_LENGTH)
        System.arraycopy(encryptedTextBytes, 0, combined, SALT_LENGTH + IV_LENGTH, encryptedTextBytes.size)

        return Base64.encodeToString(combined, Base64.DEFAULT)
    }

    fun decrypt(cipherTextB64: String, password: CharArray): String {
        val combined = Base64.decode(cipherTextB64, Base64.DEFAULT)
        if (combined.size < SALT_LENGTH + IV_LENGTH) {
            throw IllegalArgumentException("Malformed security backup size check failed.")
        }

        val salt = ByteArray(SALT_LENGTH)
        val iv = ByteArray(IV_LENGTH)
        val cipherTextSize = combined.size - SALT_LENGTH - IV_LENGTH
        val encryptedTextBytes = ByteArray(cipherTextSize)

        System.arraycopy(combined, 0, salt, 0, SALT_LENGTH)
        System.arraycopy(combined, SALT_LENGTH, iv, 0, IV_LENGTH)
        System.arraycopy(combined, SALT_LENGTH + IV_LENGTH, encryptedTextBytes, 0, cipherTextSize)

        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA1")
        val spec = PBEKeySpec(password, salt, ITERATION_COUNT, KEY_LENGTH)
        val tmp = factory.generateSecret(spec)
        val secret = SecretKeySpec(tmp.encoded, "AES")

        val cipher = Cipher.getInstance("AES/CBC/PKCS5Padding")
        cipher.init(Cipher.DECRYPT_MODE, secret, IvParameterSpec(iv))

        val decryptedTextBytes = cipher.doFinal(encryptedTextBytes)
        return String(decryptedTextBytes, Charsets.UTF_8)
    }
}

object BackupManager {
    fun createBackupPayload(
        transactions: List<TransactionEntity>,
        budgets: List<BudgetEntity>,
        emis: List<EmiEntity>,
        reminders: List<ReminderEntity>,
        customCategories: Map<String, String>
    ): String {
        val root = JSONObject()
        root.put("version", 1)

        // Transactions
        val txArray = JSONArray()
        transactions.forEach { tx ->
            val obj = JSONObject().apply {
                put("id", tx.id)
                put("title", tx.title)
                put("amount", tx.amount)
                put("type", tx.type)
                put("category", tx.category)
                put("timestamp", tx.timestamp)
                put("description", tx.description)
                put("paymentMethod", tx.paymentMethod)
            }
            txArray.put(obj)
        }
        root.put("transactions", txArray)

        // Budgets
        val bArray = JSONArray()
        budgets.forEach { b ->
            val obj = JSONObject().apply {
                put("category", b.category)
                put("limitAmount", b.limitAmount)
            }
            bArray.put(obj)
        }
        root.put("budgets", bArray)

        // EMIs
        val emiArray = JSONArray()
        emis.forEach { emi ->
            val obj = JSONObject().apply {
                put("id", emi.id)
                put("loanName", emi.loanName)
                put("emiAmount", emi.emiAmount)
                put("tenureMonths", emi.tenureMonths)
                put("remainingMonths", emi.remainingMonths)
                put("interestRate", emi.interestRate)
                put("bankName", emi.bankName)
                put("nextDueDate", emi.nextDueDate)
            }
            emiArray.put(obj)
        }
        root.put("emis", emiArray)

        // Reminders
        val remArray = JSONArray()
        reminders.forEach { rem ->
            val obj = JSONObject().apply {
                put("id", rem.id)
                put("title", rem.title)
                put("amount", rem.amount)
                put("dueDate", rem.dueDate)
                put("category", rem.category)
                put("isPaid", rem.isPaid)
                put("upiId", rem.upiId)
            }
            remArray.put(obj)
        }
        root.put("reminders", remArray)

        // Custom Categories
        val catsObj = JSONObject()
        customCategories.forEach { (k, v) ->
            catsObj.put(k, v)
        }
        root.put("customCategories", catsObj)

        return root.toString()
    }

    fun getBackupFolder(context: Context): File {
        val baseDir = context.getExternalFilesDir(null) ?: context.filesDir
        val folder = File(baseDir, "Backups")
        if (!folder.exists()) {
            folder.mkdirs()
        }
        return folder
    }

    fun listLocalBackups(context: Context): List<BackupFileItem> {
        val folder = getBackupFolder(context)
        val files = folder.listFiles { _, name -> name.endsWith(".rpxbak") } ?: emptyArray()
        return files.map { file ->
            BackupFileItem(
                name = file.name,
                path = file.absolutePath,
                sizeBytes = file.length(),
                lastModified = file.lastModified()
            )
        }.sortedByDescending { it.lastModified }
    }
}

data class BackupFileItem(
    val name: String,
    val path: String,
    val sizeBytes: Long,
    val lastModified: Long
)
