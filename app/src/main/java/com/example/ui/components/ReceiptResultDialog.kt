package com.example.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.api.ExtractedReceipt
import com.example.data.local.TransactionType

@Composable
fun ReceiptResultDialog(
    receipt: ExtractedReceipt,
    onDismiss: () -> Unit,
    onSave: (title: String, amount: Double, type: TransactionType, category: String, note: String) -> Unit
) {
    var title by remember { mutableStateOf(receipt.title) }
    var amountText by remember { mutableStateOf(receipt.amount.toString()) }
    var category by remember { mutableStateOf(receipt.category) }
    var note by remember { mutableStateOf(receipt.note) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Yapay Zeka Fiş Analiz Sonucu") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "Görsel taranarak tespit edilen bilgiler aşağıdadır. İsterseniz düzenleyip onaylayabilirsiniz:",
                    style = MaterialTheme.typography.bodyMedium
                )

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("İşlem / Mağaza") },
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text("Tespit Edilen Tutar (₺)") },
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = category,
                    onValueChange = { category = it },
                    label = { Text("Kategori") },
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Açıklama / Tarih") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = amountText.toDoubleOrNull() ?: receipt.amount
                    onSave(title, amt, TransactionType.EXPENSE, category, note)
                    onDismiss()
                },
                modifier = Modifier.testTag("btn_save_receipt")
            ) {
                Text("Bütçeye Ekle")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Vazgeç")
            }
        }
    )
}
