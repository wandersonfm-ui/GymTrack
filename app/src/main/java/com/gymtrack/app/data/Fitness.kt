package com.gymtrack.app.data

import java.time.LocalDate
import java.time.Period
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

object Fitness {
    val biotypes = listOf(
        Biotype("Ectomorfo", "Corpo longilíneo, ombros estreitos e metabolismo acelerado. Tem dificuldade em ganhar peso e massa muscular.",
            "Priorize exercícios compostos, 6–12 repetições, descansos de 90–120 s e cardio moderado. Superávit calórico com boa ingestão de carboidratos."),
        Biotype("Mesomorfo", "Estrutura atlética, ombros largos e cintura estreita. Ganha músculo com facilidade e mantém gordura sob controle.",
            "Responde bem a volumes variados: 8–12 repetições, mistura de compostos e isolados, cardio 2–3x por semana."),
        Biotype("Endomorfo", "Estrutura mais larga, tendência a acumular gordura e metabolismo mais lento. Ganha força com facilidade.",
            "Treinos com maior densidade: 10–15 repetições, descansos curtos (45–60 s), circuitos e cardio frequente. Controle calórico."),
    )
    val goals = listOf("Hipertrofia", "Emagrecimento", "Condicionamento", "Força", "Saúde")
    val activityLevels = listOf("Sedentário" to 1.2, "Leve" to 1.375, "Moderado" to 1.55, "Intenso" to 1.725, "Atleta" to 1.9)

    private val br: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy")

    fun age(birth: String): Int? = runCatching { Period.between(LocalDate.parse(birth, br), LocalDate.now()).years }.getOrNull()

    fun bmi(p: Profile): Float? {
        val h = p.heightCm ?: return null; val w = p.currentWeight ?: return null
        if (h <= 0) return null
        return w / ((h / 100f) * (h / 100f))
    }

    fun bmiLabel(bmi: Float): String = when {
        bmi < 18.5 -> "Abaixo do peso"
        bmi < 25 -> "Peso normal"
        bmi < 30 -> "Sobrepeso"
        bmi < 35 -> "Obesidade grau I"
        bmi < 40 -> "Obesidade grau II"
        else -> "Obesidade grau III"
    }

    /** Taxa metabólica basal (Mifflin-St Jeor). */
    fun bmr(p: Profile): Int? {
        val h = p.heightCm ?: return null; val w = p.currentWeight ?: return null
        val a = age(p.birthDate) ?: return null
        val base = 10 * w + 6.25 * h - 5 * a
        return (if (p.sex == "Feminino") base - 161 else base + 5).roundToInt()
    }

    fun tdee(p: Profile): Int? {
        val b = bmr(p) ?: return null
        val f = activityLevels.firstOrNull { it.first == p.activityLevel }?.second ?: 1.55
        return (b * f).roundToInt()
    }

    /** Progresso (0..1) do peso inicial até a meta. */
    fun goalProgress(p: Profile): Float? {
        val s = p.startWeight ?: return null; val c = p.currentWeight ?: return null; val g = p.goalWeight ?: return null
        if (s == g) return 1f
        return ((s - c) / (s - g)).coerceIn(0f, 1f)
    }

    fun healthyRange(p: Profile): Pair<Float, Float>? {
        val h = (p.heightCm ?: return null) / 100f
        return 18.5f * h * h to 24.9f * h * h
    }
}

data class Biotype(val name: String, val description: String, val advice: String)
