package com.example.coach.data

data class FallbackExercise(
    val nameRu: String,
    val technique: String
)

object ExerciseFallback {
    val map: Map<String, FallbackExercise> = mapOf(
        "Barbell Back Squat" to FallbackExercise(
            nameRu = "Приседания со штангой",
            technique = "Штанга на трапециях, стопы на ширине плеч. На вдохе — таз назад и вниз, колени по носкам, до параллели бедра. На выдохе — вверх через пятки."
        ),
        "Barbell Bench Press" to FallbackExercise(
            nameRu = "Жим лёжа",
            technique = "Лёжа на скамье, лопатки сведены, стопы на полу. Штанга к середине груди, локти ~45°. Жим по дуге к изголовью."
        ),
        "Barbell Deadlift" to FallbackExercise(
            nameRu = "Становая тяга",
            technique = "Штанга над серединой стопы. Наклон с прямой спиной, хват чуть шире плеч. Тяга через ноги и спину, гриф вдоль ног."
        ),
        "Barbell Romanian Deadlift" to FallbackExercise(
            nameRu = "Румынская тяга",
            technique = "Стоя, штанга в руках. Наклон с чуть согнутыми коленями, таз назад, гриф скользит по бёдрам. Растяжение бицепса бедра — стоп."
        ),
        "Barbell Overhead Press" to FallbackExercise(
            nameRu = "Жим стоя",
            technique = "Стоя, штанга на груди. Жим вверх до выпрямления рук, голова слегка отводится. Корпус напряжён."
        ),
        "Barbell Bent Over Row" to FallbackExercise(
            nameRu = "Тяга штанги в наклоне",
            technique = "Наклон ~45°, спина прямая. Тяга к низу живота, локти вдоль тела."
        ),
        "Barbell Row" to FallbackExercise(
            nameRu = "Тяга штанги к поясу",
            technique = "Наклон ~45°, хват шире плеч, локти в стороны. Тяга к верху живота."
        ),
        "Dumbbell Bench Press" to FallbackExercise(
            nameRu = "Жим гантелей лёжа",
            technique = "Лёжа на скамье, гантели над грудью. Опускание до уровня груди, локти ~45°."
        ),
        "Dumbbell Shoulder Press" to FallbackExercise(
            nameRu = "Жим гантелей сидя",
            technique = "Сидя со спинкой, гантели на уровне плеч. Жим вверх, локти под кистями."
        ),
        "Dumbbell Fly" to FallbackExercise(
            nameRu = "Разведения гантелей",
            technique = "Лёжа, гантели над грудью. Разведение в стороны с чуть согнутыми локтями."
        ),
        "Dumbbell Lateral Raise" to FallbackExercise(
            nameRu = "Махи гантелями в стороны",
            technique = "Стоя, гантели в руках. Разведение до уровня плеч, локти чуть согнуты."
        ),
        "Dumbbell Lunge" to FallbackExercise(
            nameRu = "Выпады с гантелями",
            technique = "Гантели в руках. Шаг вперёд, опускание до параллели бедра, толчок передней ногой."
        ),
        "Barbell Curl" to FallbackExercise(
            nameRu = "Подъём на бицепс",
            technique = "Стоя, штанга в руках. Сгибание до полного сокращения, локти прижаты."
        ),
        "Overhead Triceps Extension" to FallbackExercise(
            nameRu = "Французский жим",
            technique = "Лёжа или сидя, снаряд над головой. Сгибание в локтях до касания лба, разгибание за счёт трицепса."
        ),
        "Barbell Shrug" to FallbackExercise(
            nameRu = "Шраги",
            technique = "Стоя с гантелями/штангой. Подъём плеч строго вверх."
        ),
        "Calf Raise" to FallbackExercise(
            nameRu = "Подъём на носки",
            technique = "Стоя, носки на платформе. Подъём на носки с полной амплитудой."
        ),
        "Lying Leg Curl" to FallbackExercise(
            nameRu = "Сгибания ног лёжа",
            technique = "Лёжа в тренажёре, сгибание ног до полного сокращения."
        ),
        "Pull-Up" to FallbackExercise(
            nameRu = "Подтягивания",
            technique = "Вис на перекладине. Тяга — лопатки вниз и к тазу, локти к бокам. Подбородок выше перекладины."
        ),
        "Chest Dip" to FallbackExercise(
            nameRu = "Отжимания на брусьях",
            technique = "Упор на брусьях, наклон вперёд. Опускание до параллели плеча, разгибание за счёт трицепса."
        ),
        "Bench Dips" to FallbackExercise(
            nameRu = "Отжимания от скамьи",
            technique = "Руки на скамье, ноги на полу. Сгибание локтей до 90°, опускание таза, разгибание."
        ),
        "Plank" to FallbackExercise(
            nameRu = "Планка",
            technique = "Упор на предплечья и носки, корпус — прямая линия. Напряжение пресса и ягодиц."
        ),
        "Side Plank" to FallbackExercise(
            nameRu = "Боковая планка",
            technique = "Упор на предплечье и боковую стопу. Корпус — прямая линия. Держать время, сменить сторону."
        ),
        "Wall Sit" to FallbackExercise(
            nameRu = "Стена-сидение",
            technique = "Спина к стене, ноги вместе. Опустись до параллели бёдер. Держать время."
        ),
        "Crunches" to FallbackExercise(
            nameRu = "Скручивания",
            technique = "Лёжа, ноги согнуты. Подъём корпуса за счёт пресса, не за счёт шеи."
        ),
        "Back Extension" to FallbackExercise(
            nameRu = "Гиперэкстензия",
            technique = "В тренажёре, корпус свешен. Разгибание спины до прямой линии."
        ),
        "Leg Press" to FallbackExercise(
            nameRu = "Жим ногами",
            technique = "Сидя в тренажёре, стопы на платформе. Опускание до угла 90° в колене, не выпрямлять до конца."
        ),
        "Lat Pulldown" to FallbackExercise(
            nameRu = "Тяга верхнего блока",
            technique = "Сидя, хват шире плеч. Тяга к груди, лопатки вниз."
        ),
        "Triceps Extension" to FallbackExercise(
            nameRu = "Разгибания на трицепс",
            technique = "Стоя у блока, локти прижаты. Разгибание до полного сокращения."
        ),
        "Bulgarian Split Squat" to FallbackExercise(
            nameRu = "Болгарский присед",
            technique = "Задняя нога на скамье, передняя на расстоянии шага. Присед до параллели, колено не выходит за носок."
        ),
        "Kettlebell Swing" to FallbackExercise(
            nameRu = "Свинг гирей",
            technique = "Гиря между ног, хват двумя руками. Мах назад за счёт таза, резкое разгибание бёдер — гиря до уровня груди."
        ),
        "Goblet Squat" to FallbackExercise(
            nameRu = "Гоблет-приседания",
            technique = "Гиря у груди, хват за дужку. Присед до параллели, локти между коленями."
        ),
        "Kettlebell Overhead Press" to FallbackExercise(
            nameRu = "Жим гири стоя",
            technique = "Гиря на плече. Жим вверх до выпрямления руки, корпус напряжён."
        ),
        "Kettlebell Row" to FallbackExercise(
            nameRu = "Тяга гири к поясу",
            technique = "Наклон с прямой спиной, гиря в одной руке. Тяга к поясу, локоть вдоль тела."
        ),
        "Kettlebell Romanian Deadlift" to FallbackExercise(
            nameRu = "Румынская с гирей",
            technique = "Стоя, гиря в руках. Наклон с чуть согнутыми коленями, таз назад, гиря скользит по бёдрам."
        ),
        "Band Pull Apart" to FallbackExercise(
            nameRu = "Тяга резинки к груди",
            technique = "Резинка перед собой. Разведение рук в стороны, лопатки свести."
        ),
        "Band Lateral Raise" to FallbackExercise(
            nameRu = "Разведение резинки",
            technique = "Резинка под стопами. Разведение рук в стороны до уровня плеч."
        ),
        "Band Squat" to FallbackExercise(
            nameRu = "Приседания с резинкой",
            technique = "Резинка под стопами. Приседания до параллели, колени не заваливаются внутрь."
        ),
        "Band Overhead Press" to FallbackExercise(
            nameRu = "Жим резинки стоя",
            technique = "Резинка под стопами, концы на уровне плеч. Жим вверх до выпрямления рук."
        ),
        "TRX Row" to FallbackExercise(
            nameRu = "Тяга TRX",
            technique = "Возьмись за ручки TRX, корпус отклонён назад. Тяга к груди, локти вдоль тела."
        ),
        "TRX Push Up" to FallbackExercise(
            nameRu = "Отжимания TRX",
            technique = "Ноги в петлях, корпус — прямая линия. Сгибание локтей до 90°, опускание грудью к полу."
        ),
        "TRX Plank" to FallbackExercise(
            nameRu = "Планка TRX",
            technique = "Ноги в петлях, упор на предплечья. Корпус — прямая линия. Держать время."
        ),
        "Battle Rope Waves" to FallbackExercise(
            nameRu = "Волны канатами",
            technique = "Стоя, ноги на ширине плеч. Канаты в руках, создавай волны попеременно правой и левой рукой."
        ),
        "Battle Rope Slams" to FallbackExercise(
            nameRu = "Удары канатами",
            technique = "Стоя, канаты в руках. Поднимай обе руки вверх и резко опускай вниз, создавая удар."
        ),
        "Box Jump" to FallbackExercise(
            nameRu = "Запрыгивания на ящик",
            technique = "Стоя перед ящиком. Присед, резкое выпрыгивание на ящик с мягким приземлением."
        ),
        "Jump Squat" to FallbackExercise(
            nameRu = "Выпрыгивания",
            technique = "Стоя, ноги на ширине плеч. Присед, резкое выпрыгивание вверх. Мягкое приземление."
        ),
        "Burpees" to FallbackExercise(
            nameRu = "Бёрпи",
            technique = "Из положения стоя — упор лёжа, отжимание, прыжок ногами к рукам, выпрыгивание вверх."
        ),
        "Plate Squat" to FallbackExercise(
            nameRu = "Приседания с блином",
            technique = "Блин у груди, хват двумя руками. Приседания до параллели, грудь вперёд, спина прямая."
        ),
        "Russian Twist" to FallbackExercise(
            nameRu = "Русский твист с блином",
            technique = "Сидя, ноги чуть согнуты, блин в руках перед грудью. Повороты корпуса влево-вправо."
        )
    )
}
