package com.gymtrack.app.data

import java.time.LocalDate

data class Achievement(val id: String, val title: String, val description: String, val icon: String, val progress: Float) {
    val unlocked get() = progress >= 1f
}

/** Totais da "Minha jornada". */
data class Journey(val kcal: Int, val workouts: Int, val seconds: Int, val streak: Int, val activeDays: Int)

object Achievements {
    fun journey(vm: AppViewModel, d: AppData): Journey {
        val fichaDone = d.logs.values.count { it.status == DayStatus.DONE && d.sessions.none { s -> s.date == it.date && s.source == "ficha" } }
        return Journey(
            kcal = d.sessions.sumOf { it.kcal },
            workouts = d.sessions.size + fichaDone,
            seconds = d.sessions.sumOf { it.durationSec },
            streak = vm.streak(d),
            activeDays = vm.activeDays(d).size,
        )
    }

    /** Minutos de treino por dia da semana atual (segunda a domingo). */
    fun weekMinutes(d: AppData, today: LocalDate = LocalDate.now()): List<Int> {
        val start = today.minusDays((today.dayOfWeek.value - 1).toLong())
        return (0..6).map { i -> d.sessions.filter { it.date == start.plusDays(i.toLong()).toString() }.sumOf { it.durationSec } / 60 }
    }

    fun list(vm: AppViewModel, d: AppData): List<Achievement> {
        val j = journey(vm, d)
        fun p(v: Number, goal: Number) = (v.toFloat() / goal.toFloat()).coerceIn(0f, 1f)
        val programDone = d.program?.let { pp -> Library.program(pp.programId)?.let { pp.done.size >= it.totalDays } } ?: false
        val goalReached = d.profile.goalWeight?.let { g ->
            val cur = d.profile.currentWeight; val start = d.profile.startWeight
            if (cur == null || start == null) false else if (g < start) cur <= g else cur >= g
        } ?: false
        val homeCount = d.sessions.count { it.place == "Casa" }
        return listOf(
            Achievement("first", "Primeiro passo", "Conclua seu primeiro treino", "flag", p(j.workouts, 1)),
            Achievement("w10", "Ritmo", "10 treinos concluídos", "bolt", p(j.workouts, 10)),
            Achievement("w50", "Dedicação", "50 treinos concluídos", "star", p(j.workouts, 50)),
            Achievement("w100", "Lenda da academia", "100 treinos concluídos", "trophy", p(j.workouts, 100)),
            Achievement("s3", "Aquecendo", "3 dias seguidos de treino", "fire", p(j.streak, 3)),
            Achievement("s7", "Semana perfeita", "7 dias seguidos de treino", "fire", p(j.streak, 7)),
            Achievement("s30", "Imparável", "30 dias seguidos de treino", "fire", p(j.streak, 30)),
            Achievement("k1", "Queima inicial", "Gaste 1.000 kcal em treinos guiados", "kcal", p(j.kcal, 1000)),
            Achievement("k10", "Fornalha", "Gaste 10.000 kcal em treinos guiados", "kcal", p(j.kcal, 10000)),
            Achievement("h10", "10 horas", "10 horas de treinos guiados", "timer", p(j.seconds, 36000)),
            Achievement("home", "Academia em casa", "10 treinos em casa", "home", p(homeCount, 10)),
            Achievement("plan", "Plano completo", "Conclua todos os dias de um plano", "plan", if (programDone) 1f else
                d.program?.let { pp -> Library.program(pp.programId)?.let { pp.done.size / it.totalDays.toFloat() } } ?: 0f),
            Achievement("photo", "Antes e depois", "Faça 2 registros de fotos do corpo", "camera", p(d.progress.size, 2)),
            Achievement("goal", "Meta alcançada", "Chegue ao seu peso meta", "target", if (goalReached) 1f else 0f),
        )
    }
}
