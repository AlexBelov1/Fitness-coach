package com.example.coach.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.coach.data.db.ProfileEntity
import com.example.coach.ui.CoachViewModel
import kotlin.math.roundToInt

@Composable
fun NutritionScreen(vm: CoachViewModel, profile: ProfileEntity) {
    val profileState by vm.profile.collectAsStateWithLifecycle()
    val p = profileState ?: profile

    // Расчёт КБЖУ
    val tdee = vm.estimateTdee(p)
    val calories = vm.targetKcal(tdee, p.goal)

    // Нормы БЖУ (в граммах)
    val proteinG = (p.weightKg * if (p.goal == "FAT_LOSS") 2.0 else 1.8).roundToInt()
    val fatG = (calories * 0.25 / 9.0).roundToInt()
    val carbG = ((calories - (proteinG * 4 + fatG * 9)) / 4.0).roundToInt()

    // Норма воды
    val waterMl = (p.weightKg * 35).roundToInt()

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // --- Дисклеймер ---
        Card(
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.secondaryContainer
            )
        ) {
            Text(
                "⚠️ Это общие рекомендации. Не заменяют консультацию врача или диетолога. " +
                    "При заболеваниях почек, диабете, гипертонии — проконсультируйтесь со специалистом.",
                modifier = Modifier.padding(12.dp),
                style = MaterialTheme.typography.bodySmall
            )
        }

        // --- Калории ---
        Text("Калории", style = MaterialTheme.typography.titleLarge)
        Card(Modifier.fillMaxWidth()) {
            Column(
                Modifier.padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    "$calories",
                    style = MaterialTheme.typography.displayMedium,
                    fontWeight = FontWeight.Bold
                )
                Text("ккал / сутки", style = MaterialTheme.typography.bodyMedium)
                Text(
                    "TDEE: ${tdee.roundToInt()} ккал (поддержание)",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }

        // --- БЖУ ---
        Text("Белки / Жиры / Углеводы", style = MaterialTheme.typography.titleLarge)
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MacroCard("Белки", proteinG, "г", Modifier.weight(1f))
            MacroCard("Жиры", fatG, "г", Modifier.weight(1f))
            MacroCard("Углеводы", carbG, "г", Modifier.weight(1f))
        }

        // --- Вода ---
        Text("Вода", style = MaterialTheme.typography.titleLarge)
        Card(Modifier.fillMaxWidth()) {
            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("💧", style = MaterialTheme.typography.headlineLarge)
                Spacer(Modifier.width(16.dp))
                Column {
                    Text("$waterMl мл / сутки", fontWeight = FontWeight.Bold)
                    Text(
                        "В жару и при тренировках — больше",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }

        // --- Рекомендации по цели ---
        Text("Рекомендации", style = MaterialTheme.typography.titleLarge)
        val tips = when (p.goal) {
            "STRENGTH" -> listOf(
                "🍗 Белок: $proteinG г/сут (${"%.1f".format(proteinG / p.weightKg)} г/кг) — для восстановления.",
                "🍚 Углеводы: $carbG г/сут — основной источник энергии для тяжёлых тренировок.",
                "🥑 Жиры: $fatG г/сут — для гормонального баланса.",
                "⏰ Приём белка каждые 3-4 часа, включая порцию за 1-2 часа до и после тренировки.",
                "💊 Креатин моногидрат 3-5 г/день — самый изученный и безопасный спортпит для силы."
            )
            "HYPERTROPHY" -> listOf(
                "🍗 Белок: $proteinG г/сут (${"%.1f".format(proteinG / p.weightKg)} г/кг) для роста мышц.",
                "🍚 Углеводы: $carbG г/сут — не бойся углеводов, они топливо для объёма.",
                "🥑 Жиры: $fatG г/сут — не снижай ниже 20% калорий, это вредит гормонам.",
                "🍽️ 4-5 приёмов пищи, чтобы набрать калории без тяжести в желудке.",
                "💊 Креатин 3-5 г/день + протеин, если не добираешь белок из еды."
            )
            else -> listOf(
                "🍗 Белок: $proteinG г/сут (${"%.1f".format(proteinG / p.weightKg)} г/кг) — сохраняет мышцы на дефиците.",
                "🍚 Углеводы: $carbG г/сут — выбирай сложные (овсянка, гречка, овощи).",
                "🥑 Жиры: $fatG г/сут — не исключай полностью, нужны для гормонов.",
                "⚖️ Дефицит калорий: $calories ккал (на ${tdee.roundToInt() - calories} ккал меньше TDEE).",
                "🏃 Добавь кардио 2-3 раза в неделю по 20-30 мин для ускорения жиросжигания."
            )
        }
        tips.forEach { tip ->
            Card(Modifier.fillMaxWidth()) {
                Text(tip, Modifier.padding(12.dp), style = MaterialTheme.typography.bodyMedium)
            }
        }

        // --- Дисклеймер по спортпиту ---
        Text(
            "Спортпит: только базовые и безопасные добавки (протеин, креатин, витамин D, омега-3). " +
                "Избегай «жиросжигателей» и «тесто-бустеров» без назначения врача.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error
        )

        Spacer(Modifier.height(16.dp))
    }
}

@Composable
fun MacroCard(name: String, grams: Int, unit: String, modifier: Modifier = Modifier) {
    Card(modifier = modifier) {
        Column(
            Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(name, style = MaterialTheme.typography.labelMedium)
            Text("$grams", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text(unit, style = MaterialTheme.typography.bodySmall)
        }
    }
}
