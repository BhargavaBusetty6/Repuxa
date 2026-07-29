package com.example.api

import android.util.Log
import com.example.BuildConfig
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit

object GeminiService {
    private const val TAG = "GeminiService"
    private const val MODEL = "gemini-3.5-flash"
    private const val BASE_URL = "https://generativelanguage.googleapis.com/v1beta/models/$MODEL:generateContent"

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    suspend fun getFinancialAdvice(
        totalIncome: Double,
        totalExpense: Double,
        categorySpends: Map<String, Double>
    ): String = withContext(Dispatchers.IO) {
        val apiKey = try {
            BuildConfig.GEMINI_API_KEY
        } catch (e: Exception) {
            ""
        }

        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
            return@withContext "AI Insights are currently offline. Please enter your valid GEMINI_API_KEY inside the Secrets panel in the AI Studio UI to unlock expert wealth management guidance."
        }

        val categoryBreakdown = categorySpends.entries.joinToString("\n") { "- ${it.key}: $${String.format("%.2f", it.value)}" }
        val prompt = """
            You are "Rupexa Personal Finance AI Coach", a brilliant and practical wealth coach.
            Analyze the user's financial ledger records for this cycle:
            - Real Total Income: Rs. ${String.format("%.2f", totalIncome)}
            - Real Total Expenditures: Rs. ${String.format("%.2f", totalExpense)}
            - Net Surplus Savings: Rs. ${String.format("%.2f", totalIncome - totalExpense)}
            - Income-to-Expense Outgoings Ratio: ${if (totalIncome > 0) String.format("%.1f", (totalExpense / totalIncome) * 100) else "0"}%
            
            Current Category Spending Breakdown:
            $categoryBreakdown
            
            Based on these realistic transaction records, active category tags, frequency profiles (recurrent items like EMI track, utilities, rent vs flexible food/shopping outlays), formulate exactly 3 to 5 specific, highly personalized savings optimization tips.
            
            Keep your response incredibly concise (3 to 5 clear bullet points, max 3 lines per tip), actionable, and positive. Avoid greeting introductions or meta-commentary; begin directly with the personalized tips.
        """.trimIndent()

        val mediaType = "application/json; charset=utf-8".toMediaType()
        val escapedPrompt = escapeJsonString(prompt)
        val payload = """
            {
              "contents": [{
                "parts": [{
                  "text": $escapedPrompt
                }]
              }]
            }
        """.trimIndent()

        val requestBody = payload.toRequestBody(mediaType)

        val request = Request.Builder()
            .url("$BASE_URL?key=$apiKey")
            .post(requestBody)
            .build()

        try {
            val response = okHttpClient.newCall(request).execute()
            val responseBody = response.body?.string()
            if (response.isSuccessful && responseBody != null) {
                parseGeminiResponse(responseBody)
            } else {
                Log.e(TAG, "Request failed with code ${response.code}: $responseBody")
                "Unable to retrieve AI analysis. The Cloud synchronizer returned response code ${response.code}."
            }
        } catch (e: Exception) {
            Log.e(TAG, "Exception during API call", e)
            "Rupexa Advisor could not establish secure link tunnels. Please check internet connections."
        }
    }

    private fun escapeJsonString(string: String): String {
        return moshi.adapter(String::class.java).toJson(string)
    }

    private fun parseGeminiResponse(jsonString: String): String {
        return try {
            val adapter = moshi.adapter(Map::class.java)
            val root = adapter.fromJson(jsonString) as? Map<*, *>
            val candidates = root?.get("candidates") as? List<*>
            val firstCandidate = candidates?.firstOrNull() as? Map<*, *>
            val content = firstCandidate?.get("content") as? Map<*, *>
            val parts = content?.get("parts") as? List<*>
            val firstPart = parts?.firstOrNull() as? Map<*, *>
            firstPart?.get("text") as? String ?: "No advisory details returned by server."
        } catch (e: Exception) {
            Log.e(TAG, "Failed parsing json response output", e)
            "Advisory analysis decoding failure. Payload structure has outdated format."
        }
    }
}
