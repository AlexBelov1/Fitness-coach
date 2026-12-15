package com.example.coach.domain

object WarmupGenerator {

    private val general = listOf(
        "Суставная гимнастика: круги шеей, плечами, локтями, кистями, тазом, коленями — 2 мин",
        "Наклоны в стороны и вперёд: 10 повторений",
        "Круговые движения руками: 10 в каждую сторону",
        "Лёгкий кардио-разогрев: 3 мин (велотренажёр / быстрая ходьба)"
    )

    private val upperBody = listOf(
        "Разминка плеч: круги вперёд/назад — 10 в каждую сторону",
        "Сведение и разведение лопаток: 15 повторений",
        "Вращения локтями: 10 в каждую сторону",
        "Лёгкий жим пустого грифа или гантелей 2 кг: 2 × 10",
        "Австралийские подтягивания или тяга резинки: 2 × 10"
    )

    private val lowerBody = listOf(
        "Приседания без веса: 15 повторений",
        "Выпады на месте: 10 на каждую ногу",
        "Ягодичный мост: 15 повторений",
        "Махи ногами вперёд/назад: 10 на каждую ногу",
        "Лёгкий присед с пустым грифом: 2 × 10"
    )

    private val core = listOf(
        "Кошка-корова: 10 повторений",
        "Планка 30 сек",
        "Мёртвый жук: 10 повторений",
        "Скручивания: 10 повторений"
    )

    private val specific = mapOf(
        "Приседания со штангой" to listOf(
            "Пустой гриф × 10", "40% рабочего × 8", "60% рабочего × 5"
        ),
        "Жим лёжа" to listOf(
            "Пустой гриф × 10", "40% рабочего × 8", "60% рабочего × 5"
        ),
        "Становая тяга" to listOf(
            "Пустой гриф × 8", "40% рабочего × 5", "60% рабочего × 3"
        ),
        "Жим стоя" to listOf(
            "Пустой гриф × 10", "50% рабочего × 6"
        ),
        "Тяга штанги в наклоне" to listOf(
            "Пустой гриф × 10", "50% рабочего × 6"
        ),
        "Румынская тяга" to listOf(
            "Пустой гриф × 10", "50% рабочего × 6"
        ),
        "Жим ногами" to listOf(
            "50% рабочего × 10", "70% рабочего × 8"
        )
    )

    /**
     * Возвращает разминку под первый (главный) паттерн дня.
     * Автоматически добавляет специфические подходы, если есть.
     */
    fun warmupFor(firstExerciseName: String): List<String> {
        val patternWarmup = when {
            isLowerBodyExercise(firstExerciseName) -> lowerBody
            isUpperBodyExercise(firstExerciseName) -> upperBody
            else -> emptyList()
        }
        val spec = specific[firstExerciseName] ?: emptyList()
        return general + patternWarmup + spec
    }

    private fun isLowerBodyExercise(name: String): Boolean =
        name.contains("Присед", ignoreCase = true) ||
            name.contains("Выпад", ignoreCase = true) ||
            name.contains("Тяга", ignoreCase = true) ||
            name.contains("Болгарский", ignoreCase = true) ||
            name.contains("Жим ногами", ignoreCase = true) ||
            name.contains("Румынская", ignoreCase = true) ||
            name.contains("Становая", ignoreCase = true) ||
            name.contains("Ящик", ignoreCase = true) ||
            name.contains("Выпрыг", ignoreCase = true) ||
            name.contains("Свинг", ignoreCase = true)

    private fun isUpperBodyExercise(name: String): Boolean =
        name.contains("Жим", ignoreCase = true) ||
            name.contains("Подтягивания", ignoreCase = true) ||
            name.contains("Разведен", ignoreCase = true) ||
            name.contains("Тяга", ignoreCase = true) && !name.contains("становая", ignoreCase = true) ||
            name.contains("Махи", ignoreCase = true) ||
            name.contains("Шраги", ignoreCase = true) ||
            name.contains("Бицепс", ignoreCase = true) ||
            name.contains("Трицепс", ignoreCase = true) ||
            name.contains("Французский", ignoreCase = true) ||
            name.contains("Отжимания", ignoreCase = true) ||
            name.contains("Брусьях", ignoreCase = true)

    val cooldown = listOf(
        "Растяжка грудных в дверном проёме: 30 сек × 2",
        "Растяжка квадрицепса стоя: 30 сек × 2 на ногу",
        "Растяжка бицепса бедра: 30 сек × 2 на ногу",
        "Растяжка плеч: 30 сек × 2 на сторону",
        "Кошка-корова (мобилизация позвоночника): 10 повторений",
        "Поза ребёнка: 1 мин",
        "Дыхание 4-4-6 (вдох 4, задержка 4, выдох 6): 1 мин"
    )
}
