package com.example.ui

import android.app.Application
import android.graphics.Bitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.api.ExtractedReceipt
import com.example.data.api.GeminiApiService
import com.example.data.local.AppDatabase
import com.example.data.local.BudgetCategoryEntity
import com.example.data.local.ChatMessageEntity
import com.example.data.local.TransactionEntity
import com.example.data.local.TransactionType
import com.example.data.repository.BudgetRepository
import com.example.utils.VoiceManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getInstance(application)
    private val apiService = GeminiApiService.create()
    val repository = BudgetRepository(db.transactionDao(), db.chatMessageDao(), apiService)
    val voiceManager = VoiceManager(application)

    val transactions: StateFlow<List<TransactionEntity>> = repository.allTransactions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val categoryLimits: StateFlow<List<BudgetCategoryEntity>> = repository.allCategoryLimits
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val chatMessages: StateFlow<List<ChatMessageEntity>> = repository.allChatMessages
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Financial Calculations
    val totalIncome: StateFlow<Double> = transactions.combine(transactions) { list, _ ->
        list.filter { it.type == TransactionType.INCOME }.sumOf { it.amount }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    val totalExpense: StateFlow<Double> = transactions.combine(transactions) { list, _ ->
        list.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amount }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    val netBalance: StateFlow<Double> = combine(totalIncome, totalExpense) { inc, exp ->
        inc - exp
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    // UI States
    private val _isAiLoading = MutableStateFlow(false)
    val isAiLoading: StateFlow<Boolean> = _isAiLoading.asStateFlow()

    private val _aiFinancialAdvice = MutableStateFlow<String?>(null)
    val aiFinancialAdvice: StateFlow<String?> = _aiFinancialAdvice.asStateFlow()

    private val _receiptScanResult = MutableStateFlow<ExtractedReceipt?>(null)
    val receiptScanResult: StateFlow<ExtractedReceipt?> = _receiptScanResult.asStateFlow()

    private val _motionDetectionActive = MutableStateFlow(false)
    val motionDetectionActive: StateFlow<Boolean> = _motionDetectionActive.asStateFlow()

    private val _lastMotionLevel = MutableStateFlow(0f)
    val lastMotionLevel: StateFlow<Float> = _lastMotionLevel.asStateFlow()

    private val _motionLog = MutableStateFlow<List<String>>(emptyList())
    val motionLog: StateFlow<List<String>> = _motionLog.asStateFlow()

    private val _motionSnapshotAnalysis = MutableStateFlow<String?>(null)
    val motionSnapshotAnalysis: StateFlow<String?> = _motionSnapshotAnalysis.asStateFlow()

    private val _speechText = MutableStateFlow("")
    val speechText: StateFlow<String> = _speechText.asStateFlow()

    init {
        // Observe spoken text from VoiceManager
        viewModelScope.launch {
            voiceManager.spokenText.collect { text ->
                if (text.isNotBlank()) {
                    _speechText.value = text
                    sendChatMessage(text)
                }
            }
        }

        // Seed default category limits if empty
        viewModelScope.launch {
            categoryLimits.collect { limits ->
                if (limits.isEmpty()) {
                    repository.addCategoryLimit(BudgetCategoryEntity("Gıda", 5000.0))
                    repository.addCategoryLimit(BudgetCategoryEntity("Ulaşım", 2000.0))
                    repository.addCategoryLimit(BudgetCategoryEntity("Fatura", 3000.0))
                    repository.addCategoryLimit(BudgetCategoryEntity("Eğlence", 1500.0))
                }
            }
        }
    }

    fun addTransaction(title: String, amount: Double, type: TransactionType, category: String, note: String = "") {
        viewModelScope.launch {
            repository.addTransaction(
                TransactionEntity(
                    title = title.ifBlank { "İşlem" },
                    amount = amount,
                    type = type,
                    category = category.ifBlank { "Diğer" },
                    note = note
                )
            )
        }
    }

    fun deleteTransaction(id: Long) {
        viewModelScope.launch {
            repository.deleteTransaction(id)
        }
    }

    fun setCategoryLimit(category: String, limit: Double) {
        viewModelScope.launch {
            repository.addCategoryLimit(BudgetCategoryEntity(category, limit))
        }
    }

    fun sendChatMessage(text: String) {
        if (text.isBlank()) return
        viewModelScope.launch {
            val userMsg = ChatMessageEntity(text = text, isUser = true)
            repository.saveChatMessage(userMsg)

            _isAiLoading.value = true
            val summary = "Toplam Gelir: ${totalIncome.value} TL, Toplam Gider: ${totalExpense.value} TL, Net Bakiye: ${netBalance.value} TL"
            val aiResponseText = repository.askGeminiAssistant(
                userMessage = text,
                recentMessages = chatMessages.value,
                transactionsSummary = summary
            )
            _isAiLoading.value = false

            val aiMsg = ChatMessageEntity(text = aiResponseText, isUser = false)
            repository.saveChatMessage(aiMsg)

            // Speak out loud if voice is ready
            voiceManager.speak(aiResponseText)
        }
    }

    fun clearChatHistory() {
        viewModelScope.launch {
            repository.clearChatHistory()
        }
    }

    fun generateAiFinancialAdvice() {
        viewModelScope.launch {
            _isAiLoading.value = true
            val summary = "Gelir: ${totalIncome.value} TL, Gider: ${totalExpense.value} TL, Bakiye: ${netBalance.value} TL."
            val prompt = "Son bütçe durumuma göre bana 3 maddelik somut ve eyleme dökülebilir aylık finansal tasarruf tavsiyesi ver."
            val response = repository.askGeminiAssistant(prompt, emptyList(), summary)
            _aiFinancialAdvice.value = response
            _isAiLoading.value = false
        }
    }

    fun scanReceiptBitmap(bitmap: Bitmap) {
        viewModelScope.launch {
            _isAiLoading.value = true
            val result = repository.analyzeReceiptImage(bitmap)
            _receiptScanResult.value = result
            _isAiLoading.value = false
        }
    }

    fun clearReceiptScanResult() {
        _receiptScanResult.value = null
    }

    fun setMotionDetectionActive(active: Boolean) {
        _motionDetectionActive.value = active
    }

    fun onMotionDetected(level: Float, bitmap: Bitmap? = null) {
        _lastMotionLevel.value = level
        val timeString = java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.getDefault()).format(java.util.Date())
        val logEntry = "$timeString - Hareket Algılandı! (Şiddet: ${(level * 100).toInt()}%)"
        
        // Add to motion log
        val currentLog = _motionLog.value.toMutableList()
        currentLog.add(0, logEntry)
        if (currentLog.size > 20) currentLog.removeAt(currentLog.size - 1)
        _motionLog.value = currentLog

        // Trigger AI analysis on snapshot if bitmap available and not currently loading
        if (bitmap != null && !_isAiLoading.value) {
            viewModelScope.launch {
                _isAiLoading.value = true
                val analysis = repository.analyzeMotionSnapshot(bitmap)
                _motionSnapshotAnalysis.value = analysis
                _isAiLoading.value = false
                voiceManager.speak("Kamera bir hareket algıladı. $analysis")
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        voiceManager.shutdown()
    }
}
