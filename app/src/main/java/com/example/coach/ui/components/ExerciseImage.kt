package com.example.coach.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import com.example.coach.data.ExerciseLibrary
import com.example.coach.data.MediaResolver

/**
 * Картинка упражнения — GIF (если есть), иначе статичная миниатюра,
 * иначе заглушка 🏋️.
 */
@Composable
fun ExerciseImage(
    exerciseName: String,
    modifier: Modifier = Modifier,
    size: Int = 80
) {
    val info = remember(exerciseName) { ExerciseLibrary.info(exerciseName) }
    val gifModel = remember(info) {
        MediaResolver.resolveAssetPath(info?.gifUrl)
    }
    val imageModel = remember(info) {
        MediaResolver.resolveAssetPath(info?.imageUrl)
    }
    val model = gifModel ?: imageModel

    if (model != null) {
        SubcomposeAsyncImage(
            model = model,
            contentDescription = exerciseName,
            contentScale = ContentScale.Fit,
            modifier = modifier.size(size.dp),
            loading = {
                Box(Modifier.size(size.dp), Alignment.Center) { Text("⏳") }
            },
            error = {
                Box(Modifier.size(size.dp), Alignment.Center) {
                    Text("🏋️", style = MaterialTheme.typography.headlineMedium)
                }
            }
        )
    } else {
        Box(Modifier.size(size.dp), Alignment.Center) {
            Text("🏋️", style = MaterialTheme.typography.headlineMedium)
        }
    }
}

/**
 * Ряд «иконок» мышц.
 * Восстановлен как fallback: показывает компактные текстовые «чипы» с названиями мышц.
 * Старые иконки из RepDB (images/muscles/) больше не используются — их заменил новый датасет.
 */
@Composable
fun MuscleIconsRow(
    muscles: List<String>,
    modifier: Modifier = Modifier,
    iconSize: Int = 22
) {
    if (muscles.isEmpty()) return
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        muscles.take(3).forEach { muscle ->
            Surface(
                shape = RoundedCornerShape(4.dp),
                color = MaterialTheme.colorScheme.surfaceVariant
            ) {
                Text(
                    text = muscle.take(12),
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }
    }
}

/**
 * Заглушка для иконки инвентаря.
 * Старые иконки из RepDB (images/equipment/) больше не используются.
 * Функция оставлена, чтобы не ломать экраны — рендерит пустое место.
 */
@Composable
fun EquipmentIcon(
    flagName: String,
    modifier: Modifier = Modifier,
    size: Int = 24
) {
    // Пустая заглушка — ничего не рисует.
    // Можно заменить на эмодзи, если нужна визуализация:
    // Text(text = emojiFor(flagName), modifier = modifier, style = ...)
}
