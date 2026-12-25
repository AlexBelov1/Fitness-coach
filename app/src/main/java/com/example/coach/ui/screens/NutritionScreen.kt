package com.example.coach.ui.screens

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.coach.data.db.FoodEntryEntity
import com.example.coach.data.db.FoodProductEntity
import com.example.coach.data.db.ProfileEntity
import com.example.coach.domain.DietPlans
import com.example.coach.ui.CoachViewModel
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

data class TemplateItem(
    val name: String,
    val grams: Double,
    val cal: Double,
    val prot: Double,
    val fat: Double,
    val carb: Double,
    val barcode: String?,
    val fiber: Double = 0.0,
    val salt: Double = 0.0,
    val sugar: Double = 0.0
)
@Composable
fun NutritionScreen(vm: CoachViewModel, profile: ProfileEntity) {
    val profileState by vm.profile.collectAsStateWithLifecycle()
    val p = profileState ?: profile
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val dayStart = remember {
        Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }
    val dateFmt = remember { SimpleDateFormat("dd.MM.yyyy", Locale("ru")) }

    val foodEntries by vm.foodEntriesForDay(dayStart)
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val waterLog by vm.waterForDay(dayStart)
        .collectAsStateWithLifecycle(initialValue = null)
    val favorites by vm.favoriteProducts.collectAsStateWithLifecycle()
    val templates by vm.foodTemplates.collectAsStateWithLifecycle()

    val tdee = vm.estimateTdee(p)
    val targetCalories = vm.targetKcal(tdee, p.goal)
    val dietPlan = DietPlans.byCode(p.selectedDiet)
    val dietMacros = DietPlans.calculateMacros(dietPlan, p.weightKg, targetCalories)
    val proteinTarget = dietMacros.proteinG
    val fatTarget = dietMacros.fatG
    val carbTarget = dietMacros.carbG
    
    val totalCal = foodEntries.sumOf { it.calories }
    val totalProt = foodEntries.sumOf { it.proteins }
    val totalFat = foodEntries.sumOf { it.fats }
    val totalCarb = foodEntries.sumOf { it.carbs }
    val totalFiber = foodEntries.sumOf { it.fiber }
    val totalSalt = foodEntries.sumOf { it.salt }
    val totalSugar = foodEntries.sumOf { it.sugar }

    val waterToday = waterLog?.totalMl ?: 0
    val waterGoal = p.waterGoalMl

    var addDialogMeal by remember { mutableStateOf<String?>(null) }
    var showScannerLoading by remember { mutableStateOf(false) }
    var portionProduct by remember { mutableStateOf<FoodProductEntity?>(null) }
    var portionMeal by remember { mutableStateOf("lunch") }
    var showSearchDialog by remember { mutableStateOf(false) }
    var showManualDialog by remember { mutableStateOf(false) }
    var showFavoritesDialog by remember { mutableStateOf(false) }
    var showTemplatesDialog by remember { mutableStateOf(false) }
    var saveTemplateFor by remember { mutableStateOf<String?>(null) }
    var showVoiceDialog by remember { mutableStateOf(false) }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Дневник питания", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text(dateFmt.format(Date(dayStart)), style = MaterialTheme.typography.bodySmall)
        
        // --- Плашка диеты ---
        Card(
            Modifier.fillMaxWidth(),
            colors = androidx.compose.material3.CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.secondaryContainer
            )
        ) {
            Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    "${dietPlan.icon} ${dietPlan.name}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium
                )
                if (dietPlan.hasFastingWindow) {
                    val nowHour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
                    val inWindow = if (p.fastingStartHour <= p.fastingEndHour) {
                        nowHour in p.fastingStartHour..p.fastingEndHour
                    } else {
                        nowHour >= p.fastingStartHour || nowHour <= p.fastingEndHour
                    }
                    Text(
                        "Окно питания: ${p.fastingStartHour}:00 – ${p.fastingEndHour}:00 · " +
                            if (inWindow) "сейчас можно есть" else "сейчас голодание",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (inWindow) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.error
                    )
                }
            }
        }
        // --- ВОДА ---
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("💧 Вода", fontWeight = FontWeight.Medium)
                    Text("$waterToday / $waterGoal мл", style = MaterialTheme.typography.bodySmall)
                }
                val fraction = (waterToday.toFloat() / waterGoal.coerceAtLeast(1)).coerceIn(0f, 1f)
                LinearProgressIndicator(
                    progress = { fraction },
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton({ vm.addWater(dayStart, 250) }, Modifier.weight(1f)) { Text("+250") }
                    OutlinedButton({ vm.addWater(dayStart, 500) }, Modifier.weight(1f)) { Text("+500") }
                    OutlinedButton(
                        onClick = { if (waterToday >= 250) vm.addWater(dayStart, -250) },
                        enabled = waterToday >= 250,
                        modifier = Modifier.weight(1f)
                    ) { Text("−250") }
                }
            }
        }

                // --- СВОДКА ---
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Съедено за день", fontWeight = FontWeight.Medium)
                Text("Калории: ${totalCal.roundToInt()} / $targetCalories")
                Text("Белки: ${totalProt.roundToInt()} / $proteinTarget г")
                Text("Жиры: ${totalFat.roundToInt()} / $fatTarget г")
                Text("Углеводы: ${totalCarb.roundToInt()} / $carbTarget г")
            }
        }

        // --- МИКРОНУТРИЕНТЫ ---
        if (totalFiber > 0 || totalSalt > 0 || totalSugar > 0) {
            Card(Modifier.fillMaxWidth()) {
                Column(
                    Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Микронутриенты", fontWeight = FontWeight.Medium)
                    MicronutrientBar(
                        label = "Клетчатка",
                        current = totalFiber,
                        target = 25.0,
                        unit = "г",
                        color = MaterialTheme.colorScheme.primary
                    )
                    MicronutrientBar(
                        label = "Соль",
                        current = totalSalt,
                        target = 5.0,
                        unit = "г",
                        color = if (totalSalt > 5.0) MaterialTheme.colorScheme.error
                        else MaterialTheme.colorScheme.tertiary,
                        isLimit = true
                    )
                    MicronutrientBar(
                        label = "Сахар",
                        current = totalSugar,
                        target = 50.0,
                        unit = "г",
                        color = if (totalSugar > 50.0) MaterialTheme.colorScheme.error
                        else MaterialTheme.colorScheme.secondary,
                        isLimit = true
                    )
                }
            }
        }
        // --- ПРИЁМЫ ПИЩИ ---
        val mealTypes = listOf(
            "breakfast" to "Завтрак",
            "lunch" to "Обед",
            "dinner" to "Ужин",
            "snack" to "Перекус"
        )
        mealTypes.forEach { (type, label) ->
            val entries = foodEntries.filter { it.mealType == type }
            val mealCal = entries.sumOf { it.calories }
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(label, fontWeight = FontWeight.Medium)
                            Text("${mealCal.roundToInt()} ккал", style = MaterialTheme.typography.bodySmall)
                        }
                        IconButton(onClick = { addDialogMeal = type }) {
                            Icon(Icons.Default.Add, contentDescription = "Добавить")
                        }
                    }
                    entries.forEach { entry ->
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(entry.productName, style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    "${entry.grams.roundToInt()} г · ${entry.calories.roundToInt()} ккал",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            IconButton(onClick = { vm.deleteFoodEntry(entry) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Удалить")
                            }
                        }
                    }
                    if (entries.isNotEmpty()) {
                        TextButton(onClick = { saveTemplateFor = type }) {
                            Text("💾 Сохранить как шаблон", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(24.dp))
    }

    // ============ ДИАЛОГ ВЫБОРА СПОСОБА ============
    if (addDialogMeal != null) {
        val mealType = addDialogMeal!!
        AlertDialog(
            onDismissRequest = { addDialogMeal = null },
            title = { Text("Добавить продукт") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            val meal = mealType
                            addDialogMeal = null
                            showScannerLoading = true
                            val scanner = GmsBarcodeScanning.getClient(context)
                            scanner.startScan()
                                .addOnSuccessListener { barcode ->
                                    val raw = barcode.rawValue
                                    if (raw.isNullOrBlank()) {
                                        showScannerLoading = false
                                        Toast.makeText(context, "Пустой штрих-код", Toast.LENGTH_SHORT).show()
                                        return@addOnSuccessListener
                                    }
                                    scope.launch {
                                        val product = vm.getFoodProductByBarcode(raw)
                                        showScannerLoading = false
                                        if (product != null) {
                                            portionMeal = meal
                                            portionProduct = product
                                        } else {
                                            Toast.makeText(
                                                context,
                                                "Продукт не найден (штрих-код $raw)",
                                                Toast.LENGTH_LONG
                                            ).show()
                                        }
                                    }
                                }
                                .addOnFailureListener { e ->
                                    showScannerLoading = false
                                    Toast.makeText(context, "Ошибка: ${e.message}", Toast.LENGTH_SHORT).show()
                                }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("📷 Сканировать штрих-код") }

                    OutlinedButton(
                        onClick = {
                            addDialogMeal = null
                            portionMeal = mealType
                            showSearchDialog = true
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("🔍 Найти по названию") }

                    OutlinedButton(
                        onClick = {
                            addDialogMeal = null
                            portionMeal = mealType
                            showFavoritesDialog = true
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("⭐ Избранное (${favorites.size})") }

                    if (templates.isNotEmpty()) {
                        OutlinedButton(
                            onClick = {
                                addDialogMeal = null
                                portionMeal = mealType
                                showTemplatesDialog = true
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("📋 Шаблоны (${templates.size})") }
                    }

                    OutlinedButton(
                        onClick = {
                            addDialogMeal = null
                            portionMeal = mealType
                            showVoiceDialog = true
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("🎤 Голосовой ввод") }

                    OutlinedButton(
                        onClick = {
                            addDialogMeal = null
                            portionMeal = mealType
                            showManualDialog = true
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("✏️ Ввести вручную") }
                }
            },
            confirmButton = { TextButton({ addDialogMeal = null }) { Text("Отмена") } }
        )
    }

    // ============ ИНДИКАТОР СКАНЕРА ============
    if (showScannerLoading) {
        AlertDialog(
            onDismissRequest = {},
            title = { Text("Запрос в базу…") },
            text = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator()
                    Spacer(Modifier.width(12.dp))
                    Text("Ищем продукт…")
                }
            },
            confirmButton = {}
        )
    }

    // ============ ПОРЦИЯ ============
    val pp = portionProduct
    if (pp != null) {
        val isFav = favorites.any { it.barcode == pp.barcode }
        PortionDialog(
            product = pp,
            initialGrams = pp.servingSizeG ?: 100.0,
            isFavorite = isFav,
            onToggleFavorite = { vm.setProductFavorite(pp.barcode, !isFav) },
            onDismiss = { portionProduct = null },
                        onConfirm = { grams ->
                val factor = grams / 100.0
                vm.addFoodEntry(
                    FoodEntryEntity(
                        date = System.currentTimeMillis(),
                        mealType = portionMeal,
                        productName = pp.name,
                        grams = grams,
                        calories = pp.caloriesPer100g * factor,
                        proteins = pp.proteinsPer100g * factor,
                        fats = pp.fatsPer100g * factor,
                        carbs = pp.carbsPer100g * factor,
                        barcode = pp.barcode,
                        fiber = pp.fiberPer100g * factor,
                        salt = pp.saltPer100g * factor,
                        sugar = pp.sugarPer100g * factor
                    )
                )
                portionProduct = null
            }
        )
    }

    // ============ ПОИСК (авто) ============
    if (showSearchDialog) {
        SearchFoodDialog(
            vm = vm,
            onDismiss = { showSearchDialog = false },
            onPick = { product ->
                showSearchDialog = false
                portionProduct = product
            }
        )
    }

    // ============ ИЗБРАННЫЕ ============
    if (showFavoritesDialog) {
        AlertDialog(
            onDismissRequest = { showFavoritesDialog = false },
            title = { Text("Избранные продукты") },
            text = {
                if (favorites.isEmpty()) {
                    Text("Пока ничего не добавлено в избранное. Открой любой продукт и нажми ⭐.")
                } else {
                    LazyColumn(Modifier.height(400.dp)) {
                        items(favorites) { product ->
                            Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                                Row(
                                    Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text(product.name, fontWeight = FontWeight.Medium)
                                        Text(
                                            "${product.caloriesPer100g.roundToInt()} ккал/100г",
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                    IconButton(onClick = { vm.setProductFavorite(product.barcode, false) }) {
                                        Icon(Icons.Default.Star, contentDescription = "Убрать")
                                    }
                                }
                                TextButton(onClick = {
                                    showFavoritesDialog = false
                                    portionProduct = product
                                }) { Text("Добавить в приём пищи") }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton({ showFavoritesDialog = false }) { Text("Закрыть") } }
        )
    }

    // ============ ШАБЛОНЫ ============
    if (showTemplatesDialog) {
        AlertDialog(
            onDismissRequest = { showTemplatesDialog = false },
            title = { Text("Шаблоны приёмов пищи") },
            text = {
                if (templates.isEmpty()) {
                    Text("Шаблонов пока нет.")
                } else {
                    LazyColumn(Modifier.height(400.dp)) {
                        items(templates) { template ->
                            val items = parseTemplate(template.itemsJson)
                            val totalCal = items.sumOf { it.cal }
                            Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                                Row(
                                    Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text(template.name, fontWeight = FontWeight.Medium)
                                        Text(
                                            "${items.size} продукт(ов) · ${totalCal.roundToInt()} ккал",
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                    IconButton(onClick = { vm.deleteFoodTemplate(template) }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Удалить")
                                    }
                                }
                                TextButton(onClick = {
                                    showTemplatesDialog = false
                                    val targetMeal = portionMeal
                                    scope.launch {
                                                                            items.forEach { item ->
                                        vm.addFoodEntry(
                                            FoodEntryEntity(
                                                date = System.currentTimeMillis(),
                                                mealType = targetMeal,
                                                productName = item.name,
                                                grams = item.grams,
                                                calories = item.cal,
                                                proteins = item.prot,
                                                fats = item.fat,
                                                carbs = item.carb,
                                                barcode = item.barcode,
                                                fiber = item.fiber,
                                                salt = item.salt,
                                                sugar = item.sugar
                                            )
                                        )
                                    }
                                    }
                                    Toast.makeText(context, "Добавлено ${items.size}", Toast.LENGTH_SHORT).show()
                                }) { Text("Применить") }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton({ showTemplatesDialog = false }) { Text("Закрыть") } }
        )
    }

    // ============ СОХРАНЕНИЕ ШАБЛОНА ============
    val templateMeal = saveTemplateFor
    if (templateMeal != null) {
        SaveTemplateDialog(
            mealEntries = foodEntries.filter { it.mealType == templateMeal },
            onDismiss = { saveTemplateFor = null },
                onSave = { name ->
                val entries = foodEntries.filter { it.mealType == templateMeal }
                val items = entries.map {
                    TemplateItem(
                        name = it.productName, grams = it.grams,
                        cal = it.calories, prot = it.proteins,
                        fat = it.fats, carb = it.carbs, barcode = it.barcode,
                        fiber = it.fiber, salt = it.salt, sugar = it.sugar
                    )
                }
                val json = Gson().toJson(items)
                vm.saveFoodTemplate(name, templateMeal, json)
                Toast.makeText(context, "✅ Шаблон сохранён", Toast.LENGTH_SHORT).show()
                saveTemplateFor = null
            }
        )
    }

    // ============ РУЧНОЙ ВВОД ============
    if (showManualDialog) {
        ManualFoodDialog(
            onDismiss = { showManualDialog = false },
            onSave = { product, grams, saveToFav ->
                val barcode = "manual_${System.currentTimeMillis()}"
                val savedProduct = product.copy(
                    barcode = barcode,
                    isUserCreated = true,
                    isFavorite = saveToFav
                )
                vm.saveUserProduct(savedProduct)

                val factor = grams / 100.0
                vm.addFoodEntry(
                    FoodEntryEntity(
                        date = System.currentTimeMillis(),
                        mealType = portionMeal,
                        productName = savedProduct.name,
                        grams = grams,
                        calories = savedProduct.caloriesPer100g * factor,
                        proteins = savedProduct.proteinsPer100g * factor,
                        fats = savedProduct.fatsPer100g * factor,
                        carbs = savedProduct.carbsPer100g * factor,
                        barcode = barcode
                    )
                )
                showManualDialog = false
            }
        )
    }

    // ============ ГОЛОС ============
    if (showVoiceDialog) {
        VoiceFoodDialog(
            vm = vm,
            mealType = portionMeal,
            onDismiss = { showVoiceDialog = false },
            onResult = { entry ->
                vm.addFoodEntry(entry)
                showVoiceDialog = false
                Toast.makeText(context, "✅ Добавлено: ${entry.productName}", Toast.LENGTH_SHORT).show()
            }
        )
    }
}

private fun parseTemplate(json: String): List<TemplateItem> {
    return try {
        val type = object : TypeToken<List<TemplateItem>>() {}.type
        Gson().fromJson<List<TemplateItem>>(json, type) ?: emptyList()
    } catch (_: Exception) { emptyList() }
}

@Composable
private fun SaveTemplateDialog(
    mealEntries: List<FoodEntryEntity>,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Сохранить как шаблон") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Будут сохранены ${mealEntries.size} продукт(ов) этого приёма пищи.",
                    style = MaterialTheme.typography.bodySmall
                )
                OutlinedTextField(
                    value = name, onValueChange = { name = it },
                    label = { Text("Название шаблона") }, singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { if (name.isNotBlank()) onSave(name.trim()) }) { Text("Сохранить") }
        },
        dismissButton = { TextButton(onDismiss) { Text("Отмена") } }
    )
}

@Composable
fun PortionDialog(
    product: FoodProductEntity,
    initialGrams: Double,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onDismiss: () -> Unit,
    onConfirm: (Double) -> Unit
) {
    var gramsText by remember { mutableStateOf(initialGrams.roundToInt().toString()) }
    val grams = gramsText.toDoubleOrNull() ?: 0.0
    val factor = grams / 100.0

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(product.name, modifier = Modifier.weight(1f))
                IconButton(onClick = onToggleFavorite) {
                    Icon(
                        Icons.Default.Star,
                        contentDescription = "В избранное",
                        tint = if (isFavorite) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                product.brand?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                Text("На 100 г: ${product.caloriesPer100g.roundToInt()} ккал",
                    style = MaterialTheme.typography.bodySmall)

                OutlinedTextField(
                    value = gramsText,
                    onValueChange = { gramsText = it.filter { c -> c.isDigit() || c == '.' } },
                    label = { Text("Порция, г") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )

                Card {
                    Column(Modifier.padding(8.dp)) {
                        Text("На порцию ${grams.roundToInt()} г:")
                        Text("Калории: ${(product.caloriesPer100g * factor).roundToInt()} ккал")
                        Text("Белки: ${"%.1f".format(product.proteinsPer100g * factor)} г")
                        Text("Жиры: ${"%.1f".format(product.fatsPer100g * factor)} г")
                        Text("Углеводы: ${"%.1f".format(product.carbsPer100g * factor)} г")
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { if (grams > 0) onConfirm(grams) }) { Text("Добавить") }
        },
        dismissButton = { TextButton(onDismiss) { Text("Отмена") } }
    )
}

/**
 * Поиск с автоподгрузкой (debounce 400 мс).
 * Показывает результаты сразу по мере ввода, без кнопки "Найти".
 * Большое окно (fillMaxHeight 0.8f).
 */
@Composable
fun SearchFoodDialog(
    vm: CoachViewModel,
    onDismiss: () -> Unit,
    onPick: (FoodProductEntity) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<FoodProductEntity>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(query) {
        if (query.isBlank()) {
            results = emptyList()
            loading = false
            return@LaunchedEffect
        }
        loading = true
        delay(400) // debounce
        try {
            results = vm.searchFoodProducts(query)
        } catch (_: Exception) {
            results = emptyList()
        }
        loading = false
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Поиск продукта") },
        text = {
            Column(
                Modifier.fillMaxHeight(0.8f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text("Название продукта") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (loading) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator()
                        Spacer(Modifier.width(8.dp))
                        Text("Поиск…", style = MaterialTheme.typography.bodySmall)
                    }
                }

                if (results.isNotEmpty()) {
                    LazyColumn(
                        Modifier.fillMaxWidth().weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                                                items(results) { product ->
                            Card(
                                onClick = { onPick(product) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(Modifier.padding(10.dp)) {
                                    Text(product.name, fontWeight = FontWeight.Medium)
                                    Text(
                                        "${product.caloriesPer100g.roundToInt()} ккал/100г" +
                                            (product.brand?.let { " · $it" } ?: ""),
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }
                        }
                    }
                } else if (!loading && query.isNotBlank()) {
                    Text(
                        "Ничего не найдено. Попробуй другое название.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else if (query.isBlank()) {
                    Text(
                        "Введи название продукта — результаты появятся по мере ввода.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        confirmButton = { TextButton(onDismiss) { Text("Закрыть") } }
    )
}

@Composable
fun ManualFoodDialog(
    onDismiss: () -> Unit,
    onSave: (FoodProductEntity, Double, Boolean) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var cal by remember { mutableStateOf("") }
    var prot by remember { mutableStateOf("") }
    var fat by remember { mutableStateOf("") }
    var carb by remember { mutableStateOf("") }
    var grams by remember { mutableStateOf("100") }
    var saveToFav by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Новый продукт") },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OutlinedTextField(name, { name = it }, label = { Text("Название") },
                    singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(cal, { cal = it.filter { c -> c.isDigit() || c == '.' } },
                    label = { Text("Калории на 100 г") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth())
                OutlinedTextField(prot, { prot = it.filter { c -> c.isDigit() || c == '.' } },
                    label = { Text("Белки на 100 г") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth())
                OutlinedTextField(fat, { fat = it.filter { c -> c.isDigit() || c == '.' } },
                    label = { Text("Жиры на 100 г") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth())
                OutlinedTextField(carb, { carb = it.filter { c -> c.isDigit() || c == '.' } },
                    label = { Text("Углеводы на 100 г") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth())
                OutlinedTextField(grams, { grams = it.filter { c -> c.isDigit() || c == '.' } },
                    label = { Text("Порция, г") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth())

                Row(verticalAlignment = Alignment.CenterVertically) {
                    androidx.compose.material3.Checkbox(
                        checked = saveToFav,
                        onCheckedChange = { saveToFav = it }
                    )
                    Text("⭐ Добавить в избранное")
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val n = name.trim()
                val calV = cal.toDoubleOrNull() ?: 0.0
                val protV = prot.toDoubleOrNull() ?: 0.0
                val fatV = fat.toDoubleOrNull() ?: 0.0
                val carbV = carb.toDoubleOrNull() ?: 0.0
                val g = grams.toDoubleOrNull() ?: 100.0
                if (n.isNotEmpty()) {
                    val product = FoodProductEntity(
                        barcode = "",
                        name = n,
                        caloriesPer100g = calV,
                        proteinsPer100g = protV,
                        fatsPer100g = fatV,
                        carbsPer100g = carbV,
                        isUserCreated = true
                    )
                    onSave(product, g, saveToFav)
                }
            }) { Text("Сохранить") }
        },
        dismissButton = { TextButton(onDismiss) { Text("Отмена") } }
    )
}
@Composable
private fun MicronutrientBar(
    label: String,
    current: Double,
    target: Double,
    unit: String,
    color: androidx.compose.ui.graphics.Color,
    isLimit: Boolean = false
) {
    val fraction = (current / target).toFloat().coerceIn(0f, 1.5f)
    val displayFraction = fraction.coerceIn(0f, 1f)
    val exceeded = isLimit && current > target

    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.bodySmall)
            Text(
                "${current.roundToInt()} / ${target.roundToInt()} $unit" +
                    if (exceeded) " ⚠️" else "",
                style = MaterialTheme.typography.bodySmall,
                color = if (exceeded) MaterialTheme.colorScheme.error
                else MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = if (exceeded) FontWeight.Bold else FontWeight.Normal
            )
        }
        LinearProgressIndicator(
            progress = { displayFraction },
            modifier = Modifier.fillMaxWidth().height(6.dp),
            color = color
        )
    }
}
