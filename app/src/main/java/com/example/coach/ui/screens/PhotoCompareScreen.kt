package com.example.coach.ui.screens

import android.graphics.BitmapFactory
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.coach.data.db.MeasurementEntity
import com.example.coach.ui.CoachViewModel
import com.example.coach.util.PhotoStorage
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun PhotoCompareScreen(vm: CoachViewModel, onBack: () -> Unit) {
    BackHandler { onBack() }

    val measurements by vm.measurements.collectAsStateWithLifecycle()
    val dateFmt = remember { SimpleDateFormat("dd.MM.yyyy", Locale("ru")) }

    // Только замеры с фото, отсортированные от старых к новым
    val withPhotos = remember(measurements) {
        measurements.filter { !it.photoPath.isNullOrBlank() }
            .sortedBy { it.date }
    }

    var beforeId by remember { mutableStateOf<Long?>(withPhotos.firstOrNull()?.id) }
    var afterId by remember { mutableStateOf<Long?>(withPhotos.lastOrNull()?.id) }

    val before = withPhotos.firstOrNull { it.id == beforeId }
    val after = withPhotos.firstOrNull { it.id == afterId }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.Default.ArrowBack, contentDescription = "Назад")
            }
            Text(
                "Сравнение фото",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
        }

        if (withPhotos.size < 2) {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Нужно минимум 2 фото", fontWeight = FontWeight.Medium)
                    Text(
                        "Добавь замеры с фото в разные дни — тогда сможешь сравнить их здесь. " +
                            "Сейчас фото: ${withPhotos.size}.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
            return
        }

        // --- Выбор "до" ---
        Text("До", fontWeight = FontWeight.Medium)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(withPhotos) { m ->
                FilterChip(
                    selected = beforeId == m.id,
                    onClick = { beforeId = m.id },
                    label = {
                        Text(
                            dateFmt.format(Date(m.date)),
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                )
            }
        }

        // --- Выбор "после" ---
        Text("После", fontWeight = FontWeight.Medium)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(withPhotos) { m ->
                FilterChip(
                    selected = afterId == m.id,
                    onClick = { afterId = m.id },
                    label = {
                        Text(
                            dateFmt.format(Date(m.date)),
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                )
            }
        }

        // --- Сравнение бок о бок ---
        if (before != null && after != null && before.id != after.id) {
            val beforeBmp = remember(before.photoPath) {
                before.photoPath?.let { PhotoStorage.decodeSampledBitmap(it, 800) }
            }
            val afterBmp = remember(after.photoPath) {
                after.photoPath?.let { PhotoStorage.decodeSampledBitmap(it, 800) }
            }

            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // ДО
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        dateFmt.format(Date(before.date)),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(4.dp))
                    if (beforeBmp != null) {
                        Image(
                            bitmap = beforeBmp.asImageBitmap(),
                            contentDescription = "До",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxWidth().aspectRatio(0.75f)
                        )
                    } else {
                        Box(
                            Modifier.fillMaxWidth().aspectRatio(0.75f),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Фото недоступно", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }

                // ПОСЛЕ
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        dateFmt.format(Date(after.date)),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.height(4.dp))
                    if (afterBmp != null) {
                        Image(
                            bitmap = afterBmp.asImageBitmap(),
                            contentDescription = "После",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxWidth().aspectRatio(0.75f)
                        )
                    } else {
                        Box(
                            Modifier.fillMaxWidth().aspectRatio(0.75f),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Фото недоступно", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }

            // --- Разница по замерам ---
            Spacer(Modifier.height(8.dp))
            val diffCard = buildDiffCard(before, after)
            if (diffCard.isNotEmpty()) {
                Card(Modifier.fillMaxWidth()) {
                    Column(
                        Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text("📊 Разница", fontWeight = FontWeight.Medium)
                        diffCard.forEach { (label, diff) ->
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(label, style = MaterialTheme.typography.bodySmall)
                                Text(
                                    "%+.1f".format(diff),
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (diff >= 0) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }

            // --- Дни между ---
            val daysBetween = ((after.date - before.date) / (24 * 3600 * 1000L)).toInt()
            Text(
                "Между фото: $daysBetween дн.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center
            )
        } else {
            Text(
                "Выбери два разных замера для сравнения",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center
            )
        }

        Spacer(Modifier.height(24.dp))
    }
}

private fun buildDiffCard(before: MeasurementEntity, after: MeasurementEntity): List<Pair<String, Double>> {
    val result = mutableListOf<Pair<String, Double>>()
    if (before.chestCm != null && after.chestCm != null) {
        result += "Грудь, см" to (after.chestCm - before.chestCm)
    }
    if (before.waistCm != null && after.waistCm != null) {
        result += "Талия, см" to (after.waistCm - before.waistCm)
    }
    if (before.hipCm != null && after.hipCm != null) {
        result += "Бёдра, см" to (after.hipCm - before.hipCm)
    }
    // Бицепс — среднее
    val beforeArm = listOfNotNull(before.leftArmCm, before.rightArmCm).takeIf { it.isNotEmpty() }?.average()
    val afterArm = listOfNotNull(after.leftArmCm, after.rightArmCm).takeIf { it.isNotEmpty() }?.average()
    if (beforeArm != null && afterArm != null) {
        result += "Бицепс, см" to (afterArm - beforeArm)
    }
    val beforeForearm = listOfNotNull(before.leftForearmCm, before.rightForearmCm).takeIf { it.isNotEmpty() }?.average()
    val afterForearm = listOfNotNull(after.leftForearmCm, after.rightForearmCm).takeIf { it.isNotEmpty() }?.average()
    if (beforeForearm != null && afterForearm != null) {
        result += "Предплечье, см" to (afterForearm - beforeForearm)
    }
    val beforeThigh = listOfNotNull(before.leftThighCm, before.rightThighCm).takeIf { it.isNotEmpty() }?.average()
    val afterThigh = listOfNotNull(after.leftThighCm, after.rightThighCm).takeIf { it.isNotEmpty() }?.average()
    if (beforeThigh != null && afterThigh != null) {
        result += "Бедро, см" to (afterThigh - beforeThigh)
    }
    return result
}
