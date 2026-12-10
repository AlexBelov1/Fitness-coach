package com.example.coach.ui.screens

import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.coach.data.db.MeasurementEntity
import com.example.coach.data.db.ProfileEntity
import com.example.coach.ui.CoachViewModel
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class ChartPoint(val value: Float, val label: String)

@Composable
fun ProgressScreen(vm: CoachViewModel, profile: ProfileEntity) {
    val logs by vm.logs.collectAsStateWithLifecycle()
    val weights by vm.weights.collectAsStateWithLifecycle()
    val measurements by vm.measurements.collectAsStateWithLifecycle()
    val profileState by vm.profile.collectAsStateWithLifecycle()

    var showWeightDialog by remember { mutableStateOf(false) }
    var showMeasurements by remember { mutableStateOf(false) }
    var todayWeight by remember { mutableStateOf<Double?>(null) }
    val dateFmt = remember { SimpleDateFormat("dd.MM", Locale.getDefault()) }

    LaunchedEffect(weights) {
        val cal = Calendar.getInstance()
        cal.set(Calendar.HOUR_OF_DAY, 0); cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0); cal.set(Calendar.MILLISECOND, 0)
        val todayStart = cal.timeInMillis
        todayWeight = weights.firstOrNull { it.date >= todayStart }?.weightKg
    }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Прогресс", style = MaterialTheme.typography.headlineSmall)

        profileState?.let { p ->
            val tdee = vm.estimateTdee(p)
            Card(Modifier.fillMaxWidth()) {
                Row(
                    Modifier.fillMaxWidth().padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StatCell("🔥 Стрик", "${p.streak} / ${p.bestStreak}", Modifier.weight(1f))
                    StatCell("TDEE", "${tdee.toInt()}", Modifier.weight(1f))
                    StatCell("Цель", "${vm.targetKcal(tdee, p.goal)}", Modifier.weight(1f))
                }
            }
        }

        Text("Вес тела", style = MaterialTheme.typography.titleMedium)
        LineChart(
            points = weights.map { ChartPoint(it.weightKg.toFloat(), dateFmt.format(Date(it.date))) },
            modifier = Modifier.fillMaxWidth().height(150.dp),
            yFormatter = { "%.1f".format(it) }
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { showWeightDialog = true }) {
                Text(if (todayWeight != null) "Изменить вес" else "+ Вес")
            }
            OutlinedButton(onClick = { showMeasurements = true }) { Text("Замеры и фото") }
        }
        if (todayWeight != null) {
            Text(
                "Сегодня записан: ${"%.1f".format(todayWeight!!)} кг",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary
            )
        }

        Text("Объём тренировок", style = MaterialTheme.typography.titleMedium)
        LineChart(
            points = logs.filter { it.completed }.takeLast(20).reversed()
                .map { ChartPoint(it.volume.toFloat(), dateFmt.format(Date(it.date))) },
            modifier = Modifier.fillMaxWidth().height(130.dp),
            lineColor = Color(0xFF4CAF50), fillColor = Color(0x224CAF50),
            yFormatter = { "%.0f".format(it) }
        )

        Text("Средний RPE", style = MaterialTheme.typography.titleMedium)
        LineChart(
            points = logs.filter { it.completed }.takeLast(20).reversed()
                .map { ChartPoint(it.rpe.toFloat(), dateFmt.format(Date(it.date))) },
            modifier = Modifier.fillMaxWidth().height(120.dp),
            lineColor = Color(0xFFFF7043), fillColor = Color(0x22FF7043),
            yFormatter = { "%.0f".format(it) }
        )

        if (measurements.isNotEmpty()) {
            Text("Замеры тела", style = MaterialTheme.typography.titleMedium)
            measurements.take(6).forEach { m ->
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(10.dp)) {
                        Text(dateFmt.format(Date(m.date)), style = MaterialTheme.typography.labelMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            m.chestCm?.let { Text("Грудь: $it") }
                            m.waistCm?.let { Text("Талия: $it") }
                            m.hipCm?.let { Text("Бёдра: $it") }
                        }
                        if (m.leftArmCm != null || m.rightArmCm != null) {
                            Text(
                                "Бицепс Л/П: ${m.leftArmCm ?: "—"} / ${m.rightArmCm ?: "—"}",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        if (m.leftForearmCm != null || m.rightForearmCm != null) {
                            Text(
                                "Предплечье Л/П: ${m.leftForearmCm ?: "—"} / ${m.rightForearmCm ?: "—"}",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        if (m.leftThighCm != null || m.rightThighCm != null) {
                            Text(
                                "Бедро Л/П: ${m.leftThighCm ?: "—"} / ${m.rightThighCm ?: "—"}",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        m.photoPath?.let { path ->
                            val bmp = remember(path) {
                                runCatching { BitmapFactory.decodeFile(path) }.getOrNull()
                            }
                            bmp?.let {
                                Image(
                                    bitmap = it.asImageBitmap(),
                                    contentDescription = null,
                                    modifier = Modifier.fillMaxWidth().height(180.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        Box(Modifier.height(24.dp))
    }

    if (showWeightDialog) {
        var txt by remember {
            mutableStateOf(todayWeight?.toString() ?: profile.weightKg.toString())
        }
        AlertDialog(
            onDismissRequest = { showWeightDialog = false },
            title = { Text(if (todayWeight != null) "Изменить вес на сегодня" else "Записать вес") },
            text = {
                Column {
                    if (todayWeight != null) {
                        Text(
                            "Сегодня уже был вес. Новое значение заменит старое.",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                    }
                    OutlinedTextField(
                        value = txt,
                        onValueChange = { txt = it },
                        label = { Text("кг") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    txt.toDoubleOrNull()?.let { vm.addWeight(it) }
                    showWeightDialog = false
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showWeightDialog = false }) { Text("Отмена") }
            }
        )
    }

    if (showMeasurements) {
        MeasurementDialog(onDismiss = { showMeasurements = false }) { m ->
            vm.addMeasurement(m)
            showMeasurements = false
        }
    }
}

@Composable
private fun StatCell(title: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            title, style = MaterialTheme.typography.labelSmall,
            maxLines = 1, softWrap = false,
            overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center
        )
        Text(
            value, style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            maxLines = 1, softWrap = false,
            overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center
        )
    }
}

@Composable
fun MeasurementDialog(onDismiss: () -> Unit, onSave: (MeasurementEntity) -> Unit) {
    var chest by remember { mutableStateOf("") }
    var waist by remember { mutableStateOf("") }
    var hip by remember { mutableStateOf("") }
    var leftArm by remember { mutableStateOf("") }
    var rightArm by remember { mutableStateOf("") }
    var leftForearm by remember { mutableStateOf("") }
    var rightForearm by remember { mutableStateOf("") }
    var leftThigh by remember { mutableStateOf("") }
    var rightThigh by remember { mutableStateOf("") }
    var photoPath by remember { mutableStateOf<String?>(null) }
    val ctx = LocalContext.current

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Новый замер") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(chest, { chest = it }, label = { Text("Грудь, см") }, singleLine = true)
                OutlinedTextField(waist, { waist = it }, label = { Text("Талия, см") }, singleLine = true)
                OutlinedTextField(hip, { hip = it }, label = { Text("Бёдра (обхват), см") }, singleLine = true)

                Text("Бицепс (обхват)", fontWeight = FontWeight.Medium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(leftArm, { leftArm = it }, label = { Text("Лев.") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(rightArm, { rightArm = it }, label = { Text("Прав.") }, singleLine = true, modifier = Modifier.weight(1f))
                }

                Text("Предплечье", fontWeight = FontWeight.Medium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(leftForearm, { leftForearm = it }, label = { Text("Лев.") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(rightForearm, { rightForearm = it }, label = { Text("Прав.") }, singleLine = true, modifier = Modifier.weight(1f))
                }

                Text("Бедро", fontWeight = FontWeight.Medium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(leftThigh, { leftThigh = it }, label = { Text("Лев.") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(rightThigh, { rightThigh = it }, label = { Text("Прав.") }, singleLine = true, modifier = Modifier.weight(1f))
                }

                OutlinedButton(onClick = {
                    val f = java.io.File(ctx.filesDir, "photo_${System.currentTimeMillis()}.jpg")
                    photoPath = f.absolutePath
                }) {
                    Text(if (photoPath == null) "Добавить фото" else "Фото добавлено")
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onSave(
                    MeasurementEntity(
                        date = System.currentTimeMillis(),
                        chestCm = chest.toDoubleOrNull(),
                        waistCm = waist.toDoubleOrNull(),
                        hipCm = hip.toDoubleOrNull(),
                        leftArmCm = leftArm.toDoubleOrNull(),
                        rightArmCm = rightArm.toDoubleOrNull(),
                        leftForearmCm = leftForearm.toDoubleOrNull(),
                        rightForearmCm = rightForearm.toDoubleOrNull(),
                        leftThighCm = leftThigh.toDoubleOrNull(),
                        rightThighCm = rightThigh.toDoubleOrNull(),
                        photoPath = photoPath
                    )
                )
            }) { Text("Сохранить") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } }
    )
}

@Composable
fun LineChart(
    points: List<ChartPoint>,
    modifier: Modifier = Modifier,
    lineColor: Color = Color(0xFF3F51B5),
    fillColor: Color = Color(0x223F51B5),
    yFormatter: (Float) -> String = { "%.0f".format(it) }
) {
    if (points.isEmpty()) {
        Box(modifier, contentAlignment = Alignment.Center) {
            Text("Нет данных", color = Color.Gray)
        }
        return
    }
    val minV = points.minOf { it.value }
    val maxV = points.maxOf { it.value }
    val range = (maxV - minV).takeIf { it > 0f } ?: 1f
    Canvas(modifier) {
        val pl = 44.dp.toPx(); val pr = 8.dp.toPx()
        val pt = 8.dp.toPx(); val pb = 24.dp.toPx()
        val w = size.width - pl - pr; val h = size.height - pt - pb
        val n = points.size
        fun px(i: Int) = if (n <= 1) pl + w / 2f else pl + w * i / (n - 1)
        fun py(v: Float) = pt + h - h * (v - minV) / range
        for (i in 0..3) {
            val y = pt + h * i / 3f
            drawLine(Color(0xFFEEEEEE), Offset(pl, y), Offset(pl + w, y), 1f)
        }
        val path = Path()
        points.forEachIndexed { i, p ->
            val x = px(i); val y = py(p.value)
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        val fill = Path().apply {
            moveTo(px(0), pt + h)
            points.forEachIndexed { i, p -> lineTo(px(i), py(p.value)) }
            lineTo(px(n - 1), pt + h); close()
        }
        drawPath(fill, fillColor)
        drawPath(path, lineColor, style = Stroke(width = 3f))
        points.forEachIndexed { i, p ->
            drawCircle(lineColor, 4f, Offset(px(i), py(p.value)))
        }
    }
}
