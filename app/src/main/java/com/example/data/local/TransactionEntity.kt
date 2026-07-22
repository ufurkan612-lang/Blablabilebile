package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class TransactionType {
    INCOME, EXPENSE
}

@Entity(tableName = "transactions")
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val amount: Double,
    val type: TransactionType,
    val category: String, // e.g. "Gıda", "Ulaşım", "Fatura", "Eğlence", "Maaş", "Tasarruf", "Diğer"
    val date: Long = System.currentTimeMillis(),
    val note: String = ""
)
