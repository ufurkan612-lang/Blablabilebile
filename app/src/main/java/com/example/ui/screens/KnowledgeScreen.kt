package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Help
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.ui.MainViewModel
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.SecondaryCyan

data class QAItem(
    val title: String,
    val summary: String,
    val detail: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KnowledgeScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    var salaryInput by remember { mutableStateOf("") }
    var askedQuestion by remember { mutableStateOf("") }
    val isAiLoading by viewModel.isAiLoading.collectAsState()

    val qaList = remember {
        listOf(
            QAItem(
                title = "50/30/20 Bütçe Kuralı Nedir?",
                summary = "İhtiyaçlar, İstekler ve Birikim dengesi.",
                detail = "Aylık net gelirinizi 3 ana kategoriye bölersiniz: %50 İhtiyaçlar (Kira, faturalar, mutfak), %30 İstekler (Eğlence, hobiler, dışarıda yemek) ve %20 Birikim & Borç Ödeme (Tasarruf, acil durum fonu, yatırımlar)."
            ),
            QAItem(
                title = "Acil Durum Fonu Neden Önemlidir?",
                summary = "Beklenmedik masraflar için güvence.",
                detail = "Acil durum fonu, iş kaybı, sağlık veya büyük tamirat gibi beklenmeyen olaylara karşı 3 ile 6 aylık zorunlu yaşam giderlerinizi içeren likit bir birikimdir."
            ),
            QAItem(
                title = "Gereksiz Harcamalar Nasıl Tespit Edilir?",
                summary = "Abonelikler ve kütüphane yöntemi.",
                detail = "Son 3 ayın kredi kartı ve banka dökümlerini inceleyin. Kullanmadığınız dijital abonelikleri iptal edin. Alışveriş yapmadan önce 24 saat bekleme kuralını uygulayın."
            ),
            QAItem(
                title = "Kart Borçları Nasıl Hızlı Ödenir?",
                summary = "Kartopu ve Çığ yöntemleri.",
                detail = "Çığ yöntemi en yüksek faizli borca odaklanarak toplam faizi azaltır. Kartopu yöntemi ise en küçük borçtan başlayarak psikolojik motivasyon sağlar."
            )
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Bilgilendirme & Finans Rehberi") }
            )
        },
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(vertical = 16.dp)
        ) {
            // Interactive 50/30/20 Calculator Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Calculate, contentDescription = null, tint = PrimaryBlue)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                "50/30/20 Bütçe Hesaplayıcı",
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleMedium
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        OutlinedTextField(
                            value = salaryInput,
                            onValueChange = { salaryInput = it },
                            label = { Text("Aylık Net Gelir (₺)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("input_salary_calc"),
                            singleLine = true
                        )

                        val salary = salaryInput.toDoubleOrNull() ?: 0.0
                        if (salary > 0) {
                            Spacer(modifier = Modifier.height(16.dp))
                            HorizontalDivider()
                            Spacer(modifier = Modifier.height(12.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text("%50 İhtiyaçlar", fontWeight = FontWeight.SemiBold, color = PrimaryBlue)
                                    Text("${(salary * 0.50).toInt()} ₺", style = MaterialTheme.typography.bodyLarge)
                                }
                                Column {
                                    Text("%30 İstekler", fontWeight = FontWeight.SemiBold, color = SecondaryCyan)
                                    Text("${(salary * 0.30).toInt()} ₺", style = MaterialTheme.typography.bodyLarge)
                                }
                                Column {
                                    Text("%20 Birikim", fontWeight = FontWeight.SemiBold, color = IncomeGreen)
                                    Text("${(salary * 0.20).toInt()} ₺", style = MaterialTheme.typography.bodyLarge)
                                }
                            }
                        }
                    }
                }
            }

            // Quick AI Question Ask Section
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Psychology, contentDescription = null, tint = PrimaryBlue)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                "Finansal Soru Sor (Yapay Zeka)",
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleMedium
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        OutlinedTextField(
                            value = askedQuestion,
                            onValueChange = { askedQuestion = it },
                            placeholder = { Text("Örn: Enflasyona karşı birikim nasıl korunur?") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Button(
                            onClick = {
                                if (askedQuestion.isNotBlank()) {
                                    viewModel.sendChatMessage("Finansal Soru: $askedQuestion")
                                    askedQuestion = ""
                                }
                            },
                            enabled = !isAiLoading,
                            modifier = Modifier.align(Alignment.End)
                        ) {
                            Text("Soru Sor & Yanıtla")
                        }
                    }
                }
            }

            // FAQ / QA Accordion Header
            item {
                Text(
                    "Sıkça Sorulan Finansal Sorular",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            items(qaList) { item ->
                QAExpandableCard(item = item)
            }
        }
    }
}

@Composable
fun QAExpandableCard(item: QAItem) {
    var expanded by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { expanded = !expanded },
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        item.title,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.bodyLarge
                    )
                    Text(
                        item.summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                IconButton(onClick = { expanded = !expanded }) {
                    Icon(
                        imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = "Detay"
                    )
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column(modifier = Modifier.padding(top = 12.dp)) {
                    HorizontalDivider()
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        item.detail,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}
