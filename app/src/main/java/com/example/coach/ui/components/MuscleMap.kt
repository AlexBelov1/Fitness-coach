package com.example.coach.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

object MuscleGroups {
    const val CHEST = "грудь"
    const val BACK = "спина"
    const val SHOULDERS = "плечи"
    const val BICEPS = "бицепс"
    const val TRICEPS = "трицепс"
    const val ABS = "пресс"
    const val QUADS = "квадрицепс"
    const val GLUTES = "ягодицы"
    const val HAMSTRINGS = "бицепс бедра"
    const val CALVES = "голень"
    const val CORE = "кор"
    const val FOREARMS = "предплечье"
}

@Composable
fun MuscleMap(
    loadByGroup: Map<String, Float>,
    modifier: Modifier = Modifier
) {
    val maxLoad = loadByGroup.values.maxOrNull()?.takeIf { it > 0f } ?: 1f

    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            "Карта нагрузки",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(bottom = 8.dp)
        )

        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Передняя часть тела
            Column(
                Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("Перед", style = MaterialTheme.typography.labelSmall)
                Canvas(
                    Modifier
                        .fillMaxWidth()
                        .height(300.dp)
                ) {
                    drawFrontBody(loadByGroup, maxLoad)
                }
            }
            // Задняя часть тела
            Column(
                Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("Спина", style = MaterialTheme.typography.labelSmall)
                Canvas(
                    Modifier
                        .fillMaxWidth()
                        .height(300.dp)
                ) {
                    drawBackBody(loadByGroup, maxLoad)
                }
            }
        }

        // Легенда: серый → жёлтый → оранжевый → красный
        Row(
            Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("меньше", style = MaterialTheme.typography.labelSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                for (i in 0..4) {
                    val color = intensityColor(i / 4f)
                    Box(
                        Modifier
                            .height(12.dp)
                            .padding(horizontal = 2.dp)
                            .background(color, RoundedCornerShape(2.dp))
                    )
                }
            }
            Text("больше", style = MaterialTheme.typography.labelSmall)
        }
    }
}

/**
 * Цветовая шкала: серый → жёлтый → оранжевый → красный.
 * 0 = нет нагрузки (серый), 1 = максимальная (красный).
 */
private fun intensityColor(fraction: Float): Color {
    val f = fraction.coerceIn(0f, 1f)
    return when {
        f < 0.25f -> lerp(Color(0xFFBDBDBD), Color(0xFFFFEB3B), f / 0.25f)
        f < 0.5f -> lerp(Color(0xFFFFEB3B), Color(0xFFFF9800), (f - 0.25f) / 0.25f)
        f < 0.75f -> lerp(Color(0xFFFF9800), Color(0xFFF44336), (f - 0.5f) / 0.25f)
        else -> lerp(Color(0xFFF44336), Color(0xFFB71C1C), (f - 0.75f) / 0.25f)
    }
}

private fun lerp(a: Color, b: Color, t: Float): Color {
    val f = t.coerceIn(0f, 1f)
    return Color(
        red = a.red + (b.red - a.red) * f,
        green = a.green + (b.green - a.green) * f,
        blue = a.blue + (b.blue - a.blue) * f,
        alpha = 1f
    )
}

private fun DrawScope.drawFrontBody(load: Map<String, Float>, maxLoad: Float) {
    val w = size.width
    val h = size.height

    // ---- Голова и шея (без нагрузки) ----
    drawOval(
        Color(0xFFBDBDBD),
        topLeft = Offset(w * 0.38f, h * 0.02f),
        size = Size(w * 0.24f, h * 0.14f)
    )
    drawRect(
        Color(0xFFBDBDBD),
        topLeft = Offset(w * 0.44f, h * 0.15f),
        size = Size(w * 0.12f, h * 0.05f)
    )

    // ---- Грудь (две половины, овалы) ----
    val chestColor = colorFor(load[MuscleGroups.CHEST], maxLoad)
    drawOval(
        chestColor,
        topLeft = Offset(w * 0.28f, h * 0.22f),
        size = Size(w * 0.20f, h * 0.14f)
    )
    drawOval(
        chestColor,
        topLeft = Offset(w * 0.52f, h * 0.22f),
        size = Size(w * 0.20f, h * 0.14f)
    )

    // ---- Плечи (две дельты, овалы) ----
    val shoulderColor = colorFor(load[MuscleGroups.SHOULDERS], maxLoad)
    drawOval(
        shoulderColor,
        topLeft = Offset(w * 0.14f, h * 0.20f),
        size = Size(w * 0.16f, h * 0.10f)
    )
    drawOval(
        shoulderColor,
        topLeft = Offset(w * 0.70f, h * 0.20f),
        size = Size(w * 0.16f, h * 0.10f)
    )

    // ---- Бицепс (два, овалы) ----
    val bicepsColor = colorFor(load[MuscleGroups.BICEPS], maxLoad)
    drawOval(
        bicepsColor,
        topLeft = Offset(w * 0.14f, h * 0.30f),
        size = Size(w * 0.10f, h * 0.16f)
    )
    drawOval(
        bicepsColor,
        topLeft = Offset(w * 0.76f, h * 0.30f),
        size = Size(w * 0.10f, h * 0.16f)
    )

    // ---- Пресс (овал) ----
    val absColor = colorFor(load[MuscleGroups.ABS], maxLoad)
    drawOval(
        absColor,
        topLeft = Offset(w * 0.38f, h * 0.38f),
        size = Size(w * 0.24f, h * 0.18f)
    )

    // ---- Квадрицепс (два, овалы) ----
    val quadColor = colorFor(load[MuscleGroups.QUADS], maxLoad)
    drawOval(
        quadColor,
        topLeft = Offset(w * 0.30f, h * 0.58f),
        size = Size(w * 0.16f, h * 0.24f)
    )
    drawOval(
        quadColor,
        topLeft = Offset(w * 0.54f, h * 0.58f),
        size = Size(w * 0.16f, h * 0.24f)
    )

    // ---- Голень (два, овалы) ----
    val calfColor = colorFor(load[MuscleGroups.CALVES], maxLoad)
    drawOval(
        calfColor,
        topLeft = Offset(w * 0.34f, h * 0.84f),
        size = Size(w * 0.10f, h * 0.14f)
    )
    drawOval(
        calfColor,
        topLeft = Offset(w * 0.56f, h * 0.84f),
        size = Size(w * 0.10f, h * 0.14f)
    )
}

private fun DrawScope.drawBackBody(load: Map<String, Float>, maxLoad: Float) {
    val w = size.width
    val h = size.height

    // ---- Голова и шея ----
    drawOval(
        Color(0xFFBDBDBD),
        topLeft = Offset(w * 0.38f, h * 0.02f),
        size = Size(w * 0.24f, h * 0.14f)
    )
    drawRect(
        Color(0xFFBDBDBD),
        topLeft = Offset(w * 0.44f, h * 0.15f),
        size = Size(w * 0.12f, h * 0.05f)
    )

    // ---- Спина (широчайшие, большой овал) ----
    val backColor = colorFor(load[MuscleGroups.BACK], maxLoad)
    drawOval(
        backColor,
        topLeft = Offset(w * 0.26f, h * 0.22f),
        size = Size(w * 0.48f, h * 0.28f)
    )

    // ---- Плечи (задние дельты) ----
    val shoulderColor = colorFor(load[MuscleGroups.SHOULDERS], maxLoad)
    drawOval(
        shoulderColor,
        topLeft = Offset(w * 0.14f, h * 0.20f),
        size = Size(w * 0.16f, h * 0.10f)
    )
    drawOval(
        shoulderColor,
        topLeft = Offset(w * 0.70f, h * 0.20f),
        size = Size(w * 0.16f, h * 0.10f)
    )

    // ---- Трицепс (два, овалы) ----
    val tricepsColor = colorFor(load[MuscleGroups.TRICEPS], maxLoad)
    drawOval(
        tricepsColor,
        topLeft = Offset(w * 0.14f, h * 0.30f),
        size = Size(w * 0.10f, h * 0.16f)
    )
    drawOval(
        tricepsColor,
        topLeft = Offset(w * 0.76f, h * 0.30f),
        size = Size(w * 0.10f, h * 0.16f)
    )

    // ---- Ягодицы (два, овалы) ----
    val gluteColor = colorFor(load[MuscleGroups.GLUTES], maxLoad)
    drawOval(
        gluteColor,
        topLeft = Offset(w * 0.30f, h * 0.52f),
        size = Size(w * 0.18f, h * 0.14f)
    )
    drawOval(
        gluteColor,
        topLeft = Offset(w * 0.52f, h * 0.52f),
        size = Size(w * 0.18f, h * 0.14f)
    )

    // ---- Бицепс бедра (два, овалы) ----
    val hamColor = colorFor(load[MuscleGroups.HAMSTRINGS], maxLoad)
    drawOval(
        hamColor,
        topLeft = Offset(w * 0.32f, h * 0.68f),
        size = Size(w * 0.14f, h * 0.18f)
    )
    drawOval(
        hamColor,
        topLeft = Offset(w * 0.54f, h * 0.68f),
        size = Size(w * 0.14f, h * 0.18f)
    )

    // ---- Голень (два, овалы) ----
    val calfColor = colorFor(load[MuscleGroups.CALVES], maxLoad)
    drawOval(
        calfColor,
        topLeft = Offset(w * 0.34f, h * 0.84f),
        size = Size(w * 0.10f, h * 0.14f)
    )
    drawOval(
        calfColor,
        topLeft = Offset(w * 0.56f, h * 0.84f),
        size = Size(w * 0.10f, h * 0.14f)
    )
}

private fun colorFor(load: Float?, maxLoad: Float): Color {
    if (load == null || load <= 0f) return Color(0xFFBDBDBD)
    val fraction = (load / maxLoad).coerceIn(0f, 1f)
    return intensityColor(fraction)
}
