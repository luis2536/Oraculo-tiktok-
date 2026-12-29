package com.example.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.OracleViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ManualAskDialog(
    viewModel: OracleViewModel,
    onDismiss: () -> Unit
) {
    var question by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("Consultante") }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(20.dp),
            elevation = CardDefaults.cardElevation(12.dp)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    "Consulta Manual & Regalos VIP",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
                
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Usuario TikTok", color = Color.White.copy(alpha = 0.8f)) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                
                OutlinedTextField(
                    value = question,
                    onValueChange = { question = it },
                    label = { Text("Pregunta / Intención al Oráculo", color = Color.White.copy(alpha = 0.8f)) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    "Simular Ofrenda / Token TikTok (Prioridad VIP):",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.secondary,
                    fontWeight = FontWeight.SemiBold
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SuggestionChip(
                        onClick = {
                            viewModel.simulateVipGift(username = name, giftName = "Rosa 🌹", tokens = 1)
                            onDismiss()
                        },
                        label = { Text("🌹 Rosa (1T)") }
                    )
                    SuggestionChip(
                        onClick = {
                            viewModel.simulateVipGift(username = name, giftName = "Corazón ❤️", tokens = 5)
                            onDismiss()
                        },
                        label = { Text("❤️ Corazón (5T)") }
                    )
                    SuggestionChip(
                        onClick = {
                            viewModel.simulateVipGift(username = name, giftName = "Donut 🍩", tokens = 30)
                            onDismiss()
                        },
                        label = { Text("🍩 Donut (30T)") }
                    )
                    SuggestionChip(
                        onClick = {
                            viewModel.simulateVipGift(username = name, giftName = "Diamante 💎", tokens = 500)
                            onDismiss()
                        },
                        label = { Text("💎 Diamante (500T)") }
                    )
                }
                
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) { Text("Cancelar") }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = { 
                            if (question.isNotBlank()) {
                                viewModel.manualAsk(username = name, question = question)
                                onDismiss()
                            }
                        },
                        enabled = question.isNotBlank()
                    ) {
                        Text("Preguntar")
                    }
                }
            }
        }
    }
}

