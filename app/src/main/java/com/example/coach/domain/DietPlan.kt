package com.example.coach.domain

data class DietPlan(
    val code: String,
    val name: String,
    val shortDescription: String,
    val description: String,
    val icon: String,
    val proteinPercent: Int,        // % от калорий
    val fatPercent: Int,
    val carbPercent: Int,
    val proteinGramsPerKg: Double? = null,  // если задано — приоритет над %
    val rules: List<String>,
    val hasFastingWindow: Boolean = false
)

data class DietMacros(
    val proteinG: Int,
    val fatG: Int,
    val carbG: Int
)

object DietPlans {

    val all: List<DietPlan> = listOf(
        DietPlan(
            code = "BALANCED",
            name = "Сбалансированная",
            shortDescription = "30 / 30 / 40 Б/Ж/У — универсальный вариант",
            description = "Классическое соотношение макронутриентов. Подходит большинству людей " +
                "для поддержания формы и набора массы. Не требует жёстких ограничений.",
            icon = "⚖️",
            proteinPercent = 30,
            fatPercent = 30,
            carbPercent = 40,
            rules = listOf(
                "Белок в каждом приёме пищи — 25–35 г",
                "Углеводы — преимущественно сложные (овсянка, гречка, бурый рис)",
                "Жиры — не менее 20% калорий, для гормонального баланса",
                "4–5 приёмов пищи, без длительных перерывов"
            )
        ),
        DietPlan(
            code = "KETO",
            name = "Кето",
            shortDescription = "5 / 70 / 25 У/Ж/Б — низкоуглеводная, высокожировая",
            description = "Кетогенная диета: организм переключается на жиры как основной источник " +
                "энергии. Требует строгого контроля углеводов (<20–30 г/день) и достаточного " +
                "количества электролитов. Не рекомендуется при заболеваниях почек, печени, " +
                "щитовидной железы, диабете 1 типа — консультация врача обязательна.",
            icon = "🥑",
            proteinPercent = 25,
            fatPercent = 70,
            carbPercent = 5,
            rules = listOf(
                "Углеводы < 20–30 г/день — только овощи, зелень, ягоды (умеренно)",
                "Жиры 60–75% калорий: авокадо, оливковое масло, орехи, жирная рыба",
                "Белок умеренный — не более 1.6–2.0 г/кг, избыток белка мешает кетозу",
                "Соль/калий/магний — следи за электролитами, пей больше воды",
                "Адаптация 1–2 недели: возможны слабость, головная боль — норма"
            )
        ),
        DietPlan(
            code = "MEDITERRANEAN",
            name = "Средиземноморская",
            shortDescription = "25 / 35 / 40 Б/Ж/У — рыба, овощи, оливковое масло",
            description = "Признана одной из самых здоровых диет в мире. Акцент на рыбу, овощи, " +
                "фрукты, оливковое масло, орехи, цельнозерновые продукты. Много клетчатки и " +
                "полезных жиров. Подходит для долгосрочного поддержания здоровья.",
            icon = "🐟",
            proteinPercent = 25,
            fatPercent = 35,
            carbPercent = 40,
            rules = listOf(
                "Рыба 2–3 раза в неделю (лосось, скумбрия, сардины)",
                "Оливковое масло как основной жир, авокадо, орехи",
                "Овощи и фрукты — 5+ порций в день",
                "Цельнозерновые — вместо белого хлеба/риса",
                "Красное мясо — 1–2 раза в месяц"
            )
        ),
        DietPlan(
            code = "HIGH_PROTEIN",
            name = "Высокобелковая",
            shortDescription = "2.2 г/кг белка — для роста и сохранения мышц",
            description = "Повышенное содержание белка для роста мышц и сохранения массы на дефиците. " +
                "Особенно эффективна при тренировках с отягощениями и в период сушки.",
            icon = "🥩",
            proteinPercent = 40,
            fatPercent = 25,
            carbPercent = 35,
            proteinGramsPerKg = 2.2,
            rules = listOf(
                "Белок 2.2 г/кг массы тела — курица, рыба, яйца, творог, протеин",
                "Равномерное распределение белка по приёмам (4–5)",
                "Порция белка (25–40 г) после тренировки",
                "Углеводы — для энергии, особенно до/после тренировки",
                "Пей достаточно воды — больше белка = больше нагрузки на почки"
            )
        ),
        DietPlan(
            code = "LOW_CARB",
            name = "Низкоуглеводная",
            shortDescription = "30 / 40 / 30 Б/Ж/У — умеренные углеводы",
            description = "Мягкий вариант снижения углеводов: 30% калорий из углеводов (90–150 г/день). " +
                "Менее строгая, чем кето, но даёт хороший эффект для жиросжигания без полного " +
                "отказа от углеводов.",
            icon = "🥗",
            proteinPercent = 30,
            fatPercent = 40,
            carbPercent = 30,
            rules = listOf(
                "Углеводы 90–150 г/день — овощи, зелень, немного фруктов, крупы (умеренно)",
                "Источники углеводов — в первой половине дня и вокруг тренировки",
                "Белок и жиры — основа рациона",
                "Овощи 400+ г в день для клетчатки"
            )
        ),
        DietPlan(
            code = "IF_16_8",
            name = "Интервальное голодание 16:8",
            shortDescription = "Окно питания 8 часов, 16 часов — голод",
            description = "Метод периодического голодания: 16 часов без еды и 8-часовое окно питания. " +
                "Не является диетой в классическом смысле — КБЖУ остаются стандартными. " +
                "Помогает контролировать аппетит и облегчает соблюдение калорийности. " +
                "Не рекомендуется при сахарном диабете 1 типа, беременности, расстройствах " +
                "пищевого поведения.",
            icon = "⏱️",
            proteinPercent = 30,
            fatPercent = 30,
            carbPercent = 40,
            hasFastingWindow = true,
            rules = listOf(
                "16 часов — без еды (вода, чай, кофе без сахара — можно)",
                "8 часов окно питания (например, 12:00–20:00)",
                "КБЖУ стандартные — не меняются",
                "Начни с 12:12 (легче) и постепенно переходи к 16:8",
                "Не голодай перед тяжёлыми тренировками — ешь за 1–2 часа до"
            )
        )
    )

    fun byCode(code: String): DietPlan =
        all.firstOrNull { it.code == code } ?: all.first()

    /**
     * Пересчёт БЖУ под диету.
     * Если у диеты задан proteinGramsPerKg — он приоритетнее процентов.
     */
    fun calculateMacros(
        plan: DietPlan,
        weightKg: Double,
        targetCalories: Int
    ): DietMacros {
        return if (plan.proteinGramsPerKg != null) {
            val proteinG = (weightKg * plan.proteinGramsPerKg).toInt()
            val fatG = (targetCalories * plan.fatPercent / 100.0 / 9.0).toInt()
            val carbG = ((targetCalories - proteinG * 4 - fatG * 9) / 4.0).toInt().coerceAtLeast(0)
            DietMacros(proteinG, fatG, carbG)
        } else {
            val proteinG = (targetCalories * plan.proteinPercent / 100.0 / 4.0).toInt()
            val fatG = (targetCalories * plan.fatPercent / 100.0 / 9.0).toInt()
            val carbG = (targetCalories * plan.carbPercent / 100.0 / 4.0).toInt()
            DietMacros(proteinG, fatG, carbG)
        }
    }
}
