package com.gymtrack.app.data

import kotlinx.serialization.Serializable

/** Exercício do catálogo (assets/exercises.json). */
@Serializable
data class Exercise(
    val code: String,
    val sourceId: String,
    val name: String,
    val equipment: String,
    val group: String,
    val primaryMuscles: List<String>,
    val secondaryMuscles: List<String>,
    val level: String,
    val mechanic: String,
    val steps: List<String>,
    val tip: String,
    val images: List<String>,
    val defaultSets: Int,
    val defaultReps: Int,
    /** Tipo de equipamento (ex.: "Sem equipamento", "Halteres", "Máquina"). */
    val equipmentType: String = "",
    /** Pode ser feito em casa. */
    val home: Boolean = false,
    /** Força, Alongamento, Pliometria, Cardio. */
    val category: String = "",
    /** Feito por tempo: repetições = segundos. */
    val timed: Boolean = false,
) {
    val imageUrls: List<String>
        get() = images.map { "https://raw.githubusercontent.com/yuhonas/free-exercise-db/main/exercises/$it" }
}

@Serializable
data class Profile(
    val name: String = "",
    val birthDate: String = "",
    val sex: String = "",
    val heightCm: Float? = null,
    val currentWeight: Float? = null,
    val startWeight: Float? = null,
    val goalWeight: Float? = null,
    val biotype: String = "",
    val goal: String = "",
    val activityLevel: String = "Moderado",
    val phone: String = "",
    val email: String = "",
    val gym: String = "",
) {
    val isComplete: Boolean get() = name.isNotBlank() && heightCm != null && currentWeight != null
}

@Serializable
data class WeightEntry(val date: String, val weight: Float)

@Serializable
data class WorkoutItem(
    val id: String,
    val exerciseCode: String,
    val equipmentCode: String,
    val sets: Int,
    val reps: Int,
    val weight: Float,
    val restSec: Int = 60,
    val notes: String = "",
)

/** Ficha de um dia da semana (1 = segunda ... 7 = domingo). */
@Serializable
data class DayPlan(
    val dayOfWeek: Int,
    val title: String = "",
    val items: List<WorkoutItem> = emptyList(),
)

@Serializable
enum class DayStatus { PENDING, DONE, MISSED }

@Serializable
data class DayLog(
    val date: String,
    val status: DayStatus = DayStatus.PENDING,
    val doneItems: Set<String> = emptySet(),
)

/** Poses das fotos de progresso. */
val POSES = listOf("Frente", "Lado", "Costas")

/** Registro de evolução do corpo: fotos + medidas de uma data. */
@Serializable
data class ProgressEntry(
    val id: String,
    val date: String,
    /** pose -> nome do arquivo em filesDir/progress */
    val photos: Map<String, String> = emptyMap(),
    val weight: Float? = null,
    val waist: Float? = null,
    val hip: Float? = null,
    val chest: Float? = null,
    val arm: Float? = null,
    val thigh: Float? = null,
    val bodyFat: Float? = null,
    val notes: String = "",
)

/** Métricas que podem ser exibidas no gráfico de evolução. */
enum class Metric(val label: String, val unit: String, val get: (ProgressEntry) -> Float?) {
    WEIGHT("Peso", "kg", { it.weight }),
    WAIST("Cintura", "cm", { it.waist }),
    HIP("Quadril", "cm", { it.hip }),
    CHEST("Peito", "cm", { it.chest }),
    ARM("Braço", "cm", { it.arm }),
    THIGH("Coxa", "cm", { it.thigh }),
    FAT("% gordura", "%", { it.bodyFat }),
}

/** Um treino realizado (pelo player de treino guiado). */
@Serializable
data class WorkoutSession(
    val id: String,
    val date: String,
    val title: String,
    val durationSec: Int,
    val kcal: Int,
    val exercises: Int,
    val place: String = "Academia",
    /** "programa", "rapido", "ficha" */
    val source: String = "rapido",
)

/** Plano (programa de várias semanas) em andamento. */
@Serializable
data class ProgramProgress(
    val programId: String,
    val startDate: String,
    /** Índices (0..) dos dias concluídos. */
    val done: Set<Int> = emptySet(),
)

/** Dados de um perfil de usuário. */
@Serializable
data class AppData(
    val id: String = "default",
    val profile: Profile = Profile(),
    val weights: List<WeightEntry> = emptyList(),
    val plans: Map<Int, DayPlan> = (1..7).associateWith { DayPlan(it) },
    val logs: Map<String, DayLog> = emptyMap(),
    val trainSaturday: Boolean = true,
    val trainSunday: Boolean = false,
    val progress: List<ProgressEntry> = emptyList(),
    /** "Casa" ou "Academia": onde prefere treinar. */
    val trainPlace: String = "Academia",
    val program: ProgramProgress? = null,
    val sessions: List<WorkoutSession> = emptyList(),
) {
    fun isTrainingDay(day: Int): Boolean = when (day) { 6 -> trainSaturday; 7 -> trainSunday; else -> true }

    /** Ficha efetiva do dia: vazia quando o dia não é de treino (os dados ficam guardados). */
    fun planFor(day: Int): DayPlan = if (isTrainingDay(day)) plans[day] ?: DayPlan(day) else DayPlan(day)

    val trainingDays: List<Int> get() = (1..7).filter { isTrainingDay(it) }
}

@Serializable
enum class ThemeMode(val label: String) { SYSTEM("Sistema"), LIGHT("Claro"), DARK("Escuro") }

/** Tudo o que é salvo no aparelho: vários perfis + preferências gerais. */
@Serializable
data class Store(
    val users: List<AppData> = listOf(AppData()),
    val activeId: String = users.first().id,
    val theme: ThemeMode = ThemeMode.SYSTEM,
) {
    val active: AppData get() = users.firstOrNull { it.id == activeId } ?: users.first()
}
