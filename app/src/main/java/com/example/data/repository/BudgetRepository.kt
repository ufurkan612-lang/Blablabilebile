package com.example.data.repository

import android.graphics.Bitmap
import android.util.Base64
import com.example.BuildConfig
import com.example.data.api.Content
import com.example.data.api.ExtractedReceipt
import com.example.data.api.GeminiApiService
import com.example.data.api.GenerateContentRequest
import com.example.data.api.GenerationConfig
import com.example.data.api.InlineData
import com.example.data.api.Part
import com.example.data.local.BudgetCategoryEntity
import com.example.data.local.ChatMessageDao
import com.example.data.local.ChatMessageEntity
import com.example.data.local.TransactionDao
import com.example.data.local.TransactionEntity
import com.example.data.local.TransactionType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.ByteArrayOutputStream

class BudgetRepository(
    private val transactionDao: TransactionDao,
    private val chatMessageDao: ChatMessageDao,
    private val geminiApiService: GeminiApiService
) {
    val allTransactions: Flow<List<TransactionEntity>> = transactionDao.getAllTransactions()
    val allCategoryLimits: Flow<List<BudgetCategoryEntity>> = transactionDao.getAllCategoryLimits()
    val allChatMessages: Flow<List<ChatMessageEntity>> = chatMessageDao.getAllMessages()

    suspend fun addTransaction(transaction: TransactionEntity) = withContext(Dispatchers.IO) {
        transactionDao.insertTransaction(transaction)
    }

    suspend fun deleteTransaction(id: Long) = withContext(Dispatchers.IO) {
        transactionDao.deleteTransaction(id)
    }

    suspend fun addCategoryLimit(categoryLimit: BudgetCategoryEntity) = withContext(Dispatchers.IO) {
        transactionDao.insertCategoryLimit(categoryLimit)
    }

    suspend fun saveChatMessage(message: ChatMessageEntity) = withContext(Dispatchers.IO) {
        chatMessageDao.insertMessage(message)
    }

    suspend fun clearChatHistory() = withContext(Dispatchers.IO) {
        chatMessageDao.clearHistory()
    }

    // --- Gemini AI Features ---

    suspend fun askGeminiAssistant(
        userMessage: String,
        recentMessages: List<ChatMessageEntity>,
        transactionsSummary: String
    ): String = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isBlank() || apiKey == "MY_GEMINI_API_KEY") {
            return@withContext "Lütfen Gemini API anahtarınızı AI Studio 'Secrets' panelinden ayarlayın."
        }

        val systemPrompt = """
            Sen BütçeAI adında akıllı, yardımsever ve dost canlısı bir Finansal Asistan ve Yapay Zekasın.
            Görevin: Kullanıcıya bütçe yönetimi, tasarruf, finansal okuryazarlık konularında tavsiye vermek, harcamalarını analiz etmek ve genel sorularına açıklayıcı, Türkçe yanıtlar sunmaktır.
            Kullanıcının Mevcut Bütçe Özeti:
            $transactionsSummary
            
            Yanıtlarını kibar, anlaşılır, madde işaretleri veya kısa paragraflar halinde yaz.
        """.trimIndent()

        val contentsList = mutableListOf<Content>()
        recentMessages.takeLast(6).forEach { msg ->
            val role = if (msg.isUser) "user" else "model"
            contentsList.add(Content(parts = listOf(Part(text = msg.text)), role = role))
        }
        contentsList.add(Content(parts = listOf(Part(text = userMessage)), role = "user"))

        val request = GenerateContentRequest(
            contents = contentsList,
            systemInstruction = Content(parts = listOf(Part(text = systemPrompt)))
        )

        try {
            val response = geminiApiService.generateContent(apiKey, request)
            response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
                ?: "Cevap üretilemedi, lütfen tekrar deneyin."
        } catch (e: Exception) {
            "Yapay zeka yanıt oluştururken hata oluştu: ${e.localizedMessage}"
        }
    }

    suspend fun analyzeReceiptImage(bitmap: Bitmap): ExtractedReceipt = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.GEMINI_API_KEY
        val base64Image = bitmap.toBase64()

        val prompt = """
            Bu görseldeki fiş, fatura veya alışveriş belgesini analiz et.
            Aşağıdaki JSON formatında yanıt ver (sadece geçerli JSON, kod bloğu veya ekstra metin olmadan):
            {
              "title": "Mağaza veya Fiş Başlığı (örn: Migros, Shell)",
              "amount": 150.50,
              "category": "Gıda" (Gıda, Ulaşım, Fatura, Eğlence, Diğer seçeneklerinden biri),
              "note": "Kısa açıklama veya tarih"
            }
        """.trimIndent()

        val request = GenerateContentRequest(
            contents = listOf(
                Content(
                    parts = listOf(
                        Part(text = prompt),
                        Part(inlineData = InlineData(mimeType = "image/jpeg", data = base64Image))
                    )
                )
            )
        )

        try {
            val response = geminiApiService.generateContent(apiKey, request)
            val rawText = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text ?: ""
            val cleanJson = rawText.replace("```json", "").replace("```", "").trim()
            val jsonObject = JSONObject(cleanJson)

            ExtractedReceipt(
                title = jsonObject.optString("title", "Alışveriş Fişi"),
                amount = jsonObject.optDouble("amount", 0.0),
                category = jsonObject.optString("category", "Gıda"),
                note = jsonObject.optString("note", "Fiş Taraması")
            )
        } catch (e: Exception) {
            ExtractedReceipt("Fiş Taraması", 0.0, "Diğer", "Analiz hatası: ${e.localizedMessage}")
        }
    }

    suspend fun analyzeMotionSnapshot(bitmap: Bitmap): String = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.GEMINI_API_KEY
        val base64Image = bitmap.toBase64()

        val prompt = "Kamera hareket algıladı ve bu kareyi yakaladı. Görselde ne olduğunu, hareket eden nesneyi veya kişiyi ve ortam durumunu Türkçe 2-3 cümle ile özetle."

        val request = GenerateContentRequest(
            contents = listOf(
                Content(
                    parts = listOf(
                        Part(text = prompt),
                        Part(inlineData = InlineData(mimeType = "image/jpeg", data = base64Image))
                    )
                )
            )
        )

        try {
            val response = geminiApiService.generateContent(apiKey, request)
            response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
                ?: "Hareket algılandı fakat görsel analiz edilemedi."
        } catch (e: Exception) {
            "Hareket görsel analizi hatası: ${e.localizedMessage}"
        }
    }

    private fun Bitmap.toBase64(): String {
        val outputStream = ByteArrayOutputStream()
        compress(Bitmap.CompressFormat.JPEG, 75, outputStream)
        return Base64.encodeToString(outputStream.toByteArray(), Base64.NO_WRAP)
    }
}
