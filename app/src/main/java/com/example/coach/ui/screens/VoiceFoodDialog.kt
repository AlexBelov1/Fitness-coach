package com.example.coach.ui.screens

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.coach.data.db.FoodEntryEntity
import com.example.coach.ui.CoachViewModel
import kotlinx.coroutines.launch

/**
 * Диалог голосового ввода продукта.
 * Пользователь говорит: "творог 200 грамм" или "куриная грудка 150 г".
 * Программа пытается найти продукт в локальной базе или Open Food Facts.
 * Если не находит — создаёт запись с нулевыми КБЖУ (пользователь может поправить вручную позже).
 */
@Composable
fun VoiceFoodDialog(
    vm: CoachViewModel,
    mealType: String,
    onDismiss: () -> Unit,
    onResult: (FoodEntryEntity) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var recognizedText by remember { mutableStateOf("") }
    var parsing by remember { mutableStateOf(false) }

    val voiceLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val text = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                ?: return@rememberLauncherForActivityResult
            recognizedText = text
            parsing = true

            scope.launch {
                val parsed = parseVoiceFood(text)
                if (parsed == null) {
                    parsing = false
                    Toast.makeText(
                        context,
                        "Не удалось распознать. Скажи: «продукт 200 грамм»",
                        Toast.LENGTH_LONG
                    ).show()
                    return@launch
                }

                val (name, grams) = parsed

                // Ищем продукт в локальной базе
                val localProducts = vm.searchFoodProducts(name)
                val product = localProducts.firstOrNull()

                                if (product != null) {
                    val factor = grams / 100.0
                    val entry = FoodEntryEntity(
                        date = System.currentTimeMillis(),
                        mealType = mealType,
                        productName = product.name,
                        grams = grams,
                        calories = product.caloriesPer100g * factor,
                        proteins = product.proteinsPer100g * factor,
                        fats = product.fatsPer100g * factor,
                        carbs = product.carbsPer100g * factor,
                        barcode = product.barcode,
                        fiber = product.fiberPer100g * factor,
                        salt = product.saltPer100g * factor,
                        sugar = product.sugarPer100g * factor
                    )
                    parsing = false
                    onResult(entry)
                } else {
                    // Продукт не найден — создаём запись с нулевыми КБЖУ
                    val entry = FoodEntryEntity(
                        date = System.currentTimeMillis(),
                        mealType = mealType,
                        productName = name,
                        grams = grams,
                        calories = 0.0,
                        proteins = 0.0,
                        fats = 0.0,
                        carbs = 0.0,
                        barcode = null
                    )
                    parsing = false
                    Toast.makeText(
                        context,
                        "Продукт «$name» не найден в базе. Добавлен с нулевыми КБЖУ — поправь вручную.",
                        Toast.LENGTH_LONG
                    ).show()
                    onResult(entry)
                }
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("🎤 Голосовой ввод") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Скажи название продукта и вес, например: «творог 200 грамм» или «куриная грудка 150 г».",
                    style = MaterialTheme.typography.bodySmall
                )

                if (recognizedText.isNotBlank()) {
                    Text(
                        "Распознано: $recognizedText",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                }

                if (parsing) {
                    Text("Обработка…", style = MaterialTheme.typography.bodySmall)
                }

                Spacer(Modifier.height(8.dp))

                Button(
                    onClick = {
                        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                            putExtra(
                                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                            )
                            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ru-RU")
                            putExtra(RecognizerIntent.EXTRA_PROMPT, "Скажи продукт и вес")
                        }
                        voiceLauncher.launch(intent)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("🎤 Начать говорить") }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Отмена") }
        }
    )
}

/**
 * Парсит строку вида "творог 200 грамм" или "куриная грудка 150 г".
 * Возвращает Pair(название, граммы) или null, если не удалось.
 */
private fun parseVoiceFood(text: String): Pair<String, Double>? {
    val cleaned = text.trim().lowercase()
    // Ищем число + единицу измерения
    val regex = Regex("""(\d+(?:[.,]\d+)?)\s*(г|грамм|грамма|гр|g|grams?)?\b""")
    val match = regex.find(cleaned) ?: return null
    val numberStr = match.groupValues[1].replace(',', '.')
    val grams = numberStr.toDoubleOrNull() ?: return null
    if (grams <= 0) return null

    // Название — всё до числа
    val name = cleaned.substring(0, match.range.first).trim()
    if (name.isBlank()) return null

    return name to grams
}
