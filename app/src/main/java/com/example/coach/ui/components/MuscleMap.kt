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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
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

    val all = listOf(
        CHEST, BACK, SHOULDERS, BICEPS, TRICEPS, ABS,
        QUADS, GLUTES, HAMSTRINGS, CALVES, CORE, FOREARMS
    )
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
            Column(
                Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("Перед", style = MaterialTheme.typography.labelSmall)
                Canvas(
                    Modifier
                        .fillMaxWidth()
                        .height(280.dp)
                ) {
                    drawFrontBody(loadByGroup, maxLoad)
                }
            }
            Column(
                Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("Спина", style = MaterialTheme.typography.labelSmall)
                Canvas(
                    Modifier
                        .fillMaxWidth()
                        .height(280.dp)
                ) {
                    drawBackBody(loadByGroup, maxLoad)
                }
            }
        }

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

private fun intensityColor(fraction: Float): Color {
    val f = fraction.coerceIn(0f, 1f)
    val base = Color(0xFFE0E0E0)
    val target = Color(0xFF1E88E5)
    return Color(
        red = base.red + (target.red - base.red) * f,
        green = base.green + (target.green - base.green) * f,
        blue = base.blue + (target.blue - base.blue) * f,
        alpha = 1f
    )
}

private fun DrawScope.drawFrontBody(load: Map<String, Float>, maxLoad: Float) {
    val w = size.width
    val h = size.height

    val headR = w * 0.12f
    val headY = h * 0.10f
    val neckY = headY + headR * 1.2f
    val shoulderY = neckY + h * 0.02f
    val chestY = shoulderY + h * 0.04f
    val absY = chestY + h * 0.16f
    val quadY = absY + h * 0.16f
    val calfY = quadY + h * 0.24f

    drawCircle(Color(0xFFBDBDBD), headR, Offset(w / 2, headY))
    drawRect(
        Color(0xFFBDBDBD),
        topLeft = Offset(w * 0.42f, neckY),
        size = Size(w * 0.16f, h * 0.04f)
    )

    // Грудь
    val chestColor = colorFor(load[MuscleGroups.CHEST], maxLoad)
    drawRoundRect(
        chestColor,
        topLeft = Offset(w * 0.30f, chestY),
        size = Size(w * 0.18f, h * 0.12f),
        cornerRadius = CornerRadius(8f, 8f)
    )
    drawRoundRect(
        chestColor,
        topLeft = Offset(w * 0.54f, chestY),
        size = Size(w * 0.18f, h * 0.12f),
        cornerRadius = CornerRadius(8f, 8f)
    )

    // Плечи
    val shoulderColor = colorFor(load[MuscleGroups.SHOULDERS], maxLoad)
    drawRoundRect(
        shoulderColor,
        topLeft = Offset(w * 0.18f, shoulderY),
        size = Size(w * 0.14f, h * 0.07f),
        cornerRadius = CornerRadius(10f, 10f)
    )
    drawRoundRect(
        shoulderColor,
        topLeft = Offset(w * 0.68f, shoulderY),
        size = Size(w * 0.14f, h * 0.07f),
        cornerRadius = CornerRadius(10f, 10f)
    )

    // Бицепс
    val bicepsColor = colorFor(load[MuscleGroups.BICEPS], maxLoad)
    drawRoundRect(
        bicepsColor,
        topLeft = Offset(w * 0.16f, shoulderY + h * 0.08f),
        size = Size(w * 0.10f, h * 0.14f),
        cornerRadius = CornerRadius(6f, 6f)
    )
    drawRoundRect(
        bicepsColor,
        topLeft = Offset(w * 0.74f, shoulderY + h * 0.08f),
        size = Size(w * 0.10f, h * 0.14f),
        cornerRadius = CornerRadius(6f, 6f)
    )

    // Пресс
    val absColor = colorFor(load[MuscleGroups.ABS], maxLoad)
    drawRoundRect(
        absColor,
        topLeft = Offset(w * 0.40f, absY),
        size = Size(w * 0.20f, h * 0.14f),
        cornerRadius = CornerRadius(6f, 6f)
    )

    // Квадрицепс
    val quadColor = colorFor(load[MuscleGroups.QUADS], maxLoad)
    drawRoundRect(
        quadColor,
        topLeft = Offset(w * 0.32f, quadY),
        size = Size(w * 0.16f, h * 0.22f),
        cornerRadius = CornerRadius(10f, 10f)
    )
    drawRoundRect(
        quadColor,
        topLeft = Offset(w * 0.52f, quadY),
        size = Size(w * 0.16f, h * 0.22f),
        cornerRadius = CornerRadius(10f, 10f)
    )

    // Голень
    val calfColor = colorFor(load[MuscleGroups.CALVES], maxLoad)
    drawRoundRect(
        calfColor,
        topLeft = Offset(w * 0.36f, calfY),
        size = Size(w * 0.10f, h * 0.14f),
        cornerRadius = CornerRadius(6f, 6f)
    )
    drawRoundRect(
        calfColor,
        topLeft = Offset(w * 0.54f, calfY),
        size = Size(w * 0.10f, h * 0.14f),
        cornerRadius = CornerRadius(6f, 6f)
    )
}

private fun DrawScope.drawBackBody(load: Map<String, Float>, maxLoad: Float) {
    val w = size.width
    val h = size.height

    val headR = w * 0.12f
    val headY = h * 0.10f
    val neckY = headY + headR * 1.2f
    val shoulderY = neckY + h * 0.02f
    val backY = shoulderY + h * 0.04f
    val gluteY = backY + h * 0.26f
    val hamY = gluteY + h * 0.10f
    val calfY = hamY + h * 0.18f

    drawCircle(Color(0xFFBDBDBD), headR, Offset(w / 2, headY))
    drawRect(
        Color(0xFFBDBDBD),
        topLeft = Offset(w * 0.42f, neckY),
        size = Size(w * 0.16f, h * 0.04f)
    )

    // Спина
    val backColor = colorFor(load[MuscleGroups.BACK], maxLoad)
    drawRoundRect(
        backColor,
        topLeft = Offset(w * 0.28f, backY),
        size = Size(w * 0.44f, h * 0.22f),
        cornerRadius = CornerRadius(10f, 10f)
    )

    // Плечи
    val shoulderColor = colorFor(load[MuscleGroups.SHOULDERS], maxLoad)
    drawRoundRect(
        shoulderColor,
        topLeft = Offset(w * 0.18f, shoulderY),
        size = Size(w * 0.14f, h * 0.07f),
        cornerRadius = CornerRadius(10f, 10f)
    )
    drawRoundRect(
        shoulderColor,
        topLeft = Offset(w * 0.68f, shoulderY),
        size = Size(w * 0.14f, h * 0.07f),
        cornerRadius = CornerRadius(10f, 10f)
    )

    // Трицепс
    val tricepsColor = colorFor(load[MuscleGroups.TRICEPS], maxLoad)
    drawRoundRect(
        tricepsColor,
        topLeft = Offset(w * 0.16f, shoulderY + h * 0.08f),
        size = Size(w * 0.10f, h * 0.14f),
        cornerRadius = CornerRadius(6f, 6f)
    )
    drawRoundRect(
        tricepsColor,
        topLeft = Offset(w * 0.74f, shoulderY + h * 0.08f),
        size = Size(w * 0.10f, h * 0.14f),
        cornerRadius = CornerRadius(6f, 6f)
    )

    // Ягодицы
    val gluteColor = colorFor(load[MuscleGroups.GLUTES], maxLoad)
    drawRoundRect(
        gluteColor,
        topLeft = Offset(w * 0.32f, gluteY),
        size = Size(w * 0.16f, h * 0.12f),
        cornerRadius = CornerRadius(10f, 10f)
    )
    drawRoundRect(
        gluteColor,
        topLeft = Offset(w * 0.52f, gluteY),
        size = Size(w * 0.16f, h * 0.12f),
        cornerRadius = CornerRadius(10f, 10f)
    )

    // Бицепс бедра
    val hamColor = colorFor(load[MuscleGroups.HAMSTRINGS], maxLoad)
    drawRoundRect(
        hamColor,
        topLeft = Offset(w * 0.34f, hamY),
        size = Size(w * 0.14f, h * 0.16f),
        cornerRadius = CornerRadius(8f, 8f)
    )
    drawRoundRect(
        hamColor,
        topLeft = Offset(w * 0.52f, hamY),
        size = Size(w * 0.14f, h * 0.16f),
        cornerRadius = CornerRadius(8f, 8f)
    )

    // Голень
    val calfColor = colorFor(load[MuscleGroups.CALVES], maxLoad)
    drawRoundRect(
        calfColor,
        topLeft = Offset(w * 0.36f, calfY),
        size = Size(w * 0.10f, h * 0.14f),
        cornerRadius = CornerRadius(6f, 6f)
    )
    drawRoundRect(
        calfColor,
        topLeft = Offset(w * 0.54f, calfY),
        size = Size(w * 0.10f, h * 0.14f),
        cornerRadius = CornerRadius(6f, 6f)
    )
}

private fun colorFor(load: Float?, maxLoad: Float): Color {
    if (load == null || load <= 0f) return Color(0xFFE0E0E0)
    val fraction = (load / maxLoad).coerceIn(0f, 1f)
    return intensityColor(fraction)
}
