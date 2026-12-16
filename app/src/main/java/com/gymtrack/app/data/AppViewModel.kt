package com.gymtrack.app.data

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import kotlinx.coroutines.flow.StateFlow
import java.time.LocalDate
import java.util.UUID

class AppViewModel(app: Application) : AndroidViewModel(app) {
    val repo = Repository(app)
    val data: StateFlow<AppData> = repo.data
    val exercises get() = repo.exercises

    fun exercise(code: String) = repo.exercise(code)

    // ---------- Perfil ----------
    fun saveProfile(p: Profile) = repo.update { d ->
        val start = p.startWeight ?: d.profile.startWeight ?: p.currentWeight
        var weights = d.weights
        val today = LocalDate.now().toString()
        if (p.currentWeight != null && p.currentWeight != d.profile.currentWeight) {
            weights = weights.filterNot { it.date == today } + WeightEntry(today, p.currentWeight)
        }
        d.copy(profile = p.copy(startWeight = start), weights = weights.sortedBy { it.date })
    }

    fun logWeight(weight: Float, date: LocalDate = LocalDate.now()) = repo.update { d ->
        val ds = date.toString()
        val weights = (d.weights.filterNot { it.date == ds } + WeightEntry(ds, weight)).sortedBy { it.date }
        val latest = weights.last().weight
        d.copy(
            weights = weights,
            profile = d.profile.copy(currentWeight = latest, startWeight = d.profile.startWeight ?: weight),
        )
    }

    fun deleteWeight(entry: WeightEntry) = repo.update { d -> d.copy(weights = d.weights - entry) }

    // ---------- Fichas ----------
    fun plan(day: Int): DayPlan = data.value.plans[day] ?: DayPlan(day)

    private fun updatePlan(day: Int, t: (DayPlan) -> DayPlan) = repo.update { d ->
        d.copy(plans = d.plans + (day to t(d.plans[day] ?: DayPlan(day))))
    }

    fun setPlanTitle(day: Int, title: String) = updatePlan(day) { it.copy(title = title) }

    fun upsertItem(day: Int, item: WorkoutItem) = updatePlan(day) { p ->
        val exists = p.items.any { it.id == item.id }
        p.copy(items = if (exists) p.items.map { if (it.id == item.id) item else it } else p.items + item)
    }

    fun removeItem(day: Int, id: String) = updatePlan(day) { p -> p.copy(items = p.items.filterNot { it.id == id }) }

    fun moveItem(day: Int, id: String, delta: Int) = updatePlan(day) { p ->
        val list = p.items.toMutableList()
        val i = list.indexOfFirst { it.id == id }
        val j = i + delta
        if (i < 0 || j !in list.indices) p else { list.add(j, list.removeAt(i)); p.copy(items = list) }
    }

    fun newItem(ex: Exercise) = WorkoutItem(
        id = UUID.randomUUID().toString(), exerciseCode = ex.code, equipmentCode = ex.code,
        sets = ex.defaultSets, reps = ex.defaultReps, weight = 0f,
        restSec = if (ex.group == "Cardio") 0 else 60,
    )

    fun copyPlan(from: Int, to: Int) = repo.update { d ->
        val src = d.plans[from] ?: return@update d
        d.copy(plans = d.plans + (to to src.copy(dayOfWeek = to, items = src.items.map { it.copy(id = UUID.randomUUID().toString()) })))
    }

    fun clearPlan(day: Int) = updatePlan(day) { DayPlan(day) }

    /** Aplica um modelo de divisão de treino pronto. */
    fun applyTemplate(t: Template) = repo.update { d ->
        val plans = (1..7).associateWith { day ->
            val spec = t.days[day]
            if (spec == null) DayPlan(day, "Descanso")
            else DayPlan(day, spec.first, spec.second.mapNotNull { c -> repo.exercise(c)?.let { newItem(it) } })
        }
        d.copy(plans = plans)
    }

    // ---------- Agenda ----------
    fun log(date: LocalDate): DayLog = data.value.logs[date.toString()] ?: DayLog(date.toString())

    fun setStatus(date: LocalDate, status: DayStatus) = repo.update { d ->
        val k = date.toString()
        val cur = d.logs[k] ?: DayLog(k)
        val items = d.plans[date.dayOfWeek.value]?.items.orEmpty()
        val done = when (status) {
            DayStatus.DONE -> items.map { it.id }.toSet()
            DayStatus.MISSED -> emptySet()
            DayStatus.PENDING -> cur.doneItems
        }
        d.copy(logs = d.logs + (k to cur.copy(status = status, doneItems = done)))
    }

    fun toggleItem(date: LocalDate, itemId: String) = repo.update { d ->
        val k = date.toString()
        val cur = d.logs[k] ?: DayLog(k)
        val done = if (itemId in cur.doneItems) cur.doneItems - itemId else cur.doneItems + itemId
        val items = d.plans[date.dayOfWeek.value]?.items.orEmpty()
        val status = when {
            items.isNotEmpty() && items.all { it.id in done } -> DayStatus.DONE
            done.isNotEmpty() -> DayStatus.PENDING
            else -> if (cur.status == DayStatus.DONE) DayStatus.PENDING else cur.status
        }
        d.copy(logs = d.logs + (k to cur.copy(doneItems = done, status = status)))
    }

    fun hasWorkout(date: LocalDate): Boolean = data.value.plans[date.dayOfWeek.value]?.items?.isNotEmpty() == true

    /** Sequência de dias com treino concluído (ignora dias sem treino programado). */
    fun streak(d: AppData): Int {
        var day = LocalDate.now()
        var count = 0
        if (d.logs[day.toString()]?.status != DayStatus.DONE) day = day.minusDays(1)
        repeat(365) {
            val planned = d.plans[day.dayOfWeek.value]?.items?.isNotEmpty() == true
            val st = d.logs[day.toString()]?.status
            if (st == DayStatus.DONE) count++
            else if (planned) return count
            day = day.minusDays(1)
        }
        return count
    }

    data class Template(val name: String, val description: String, val days: Map<Int, Pair<String, List<String>>>)

    val templates = listOf(
        Template(
            "ABC — Hipertrofia", "Seg/Qui: Peito, ombro e tríceps · Ter/Sex: Costas e bíceps · Qua/Sáb: Pernas",
            mapOf(
                1 to ("A — Peito, Ombros e Tríceps" to listOf("PEI-01", "PEI-02", "PEI-05", "OMB-01", "OMB-03", "TRI-01", "TRI-03")),
                2 to ("B — Costas e Bíceps" to listOf("COS-01", "COS-03", "COS-05", "OMB-05", "BIC-01", "BIC-03")),
                3 to ("C — Pernas e Abdômen" to listOf("PER-01", "PER-02", "PER-03", "POS-01", "PAN-01", "ABD-01")),
                4 to ("A — Peito, Ombros e Tríceps" to listOf("PEI-03", "PEI-04", "PEI-06", "OMB-02", "OMB-04", "TRI-02", "TRI-04")),
                5 to ("B — Costas e Bíceps" to listOf("COS-02", "COS-04", "COS-08", "OMB-07", "BIC-02", "BIC-04")),
                6 to ("C — Pernas e Glúteos" to listOf("PER-04", "GLU-01", "POS-02", "POS-03", "GLU-02", "PAN-02")),
            ),
        ),
        Template(
            "Full body — Iniciante", "3x por semana (Seg/Qua/Sex), corpo inteiro com máquinas",
            mapOf(
                1 to ("Full body A" to listOf("CAR-02", "PEI-07", "COS-01", "PER-02", "OMB-02", "POS-02", "ABD-02")),
                3 to ("Full body B" to listOf("CAR-01", "PEI-05", "COS-03", "PER-03", "BIC-07", "TRI-01", "ABD-01")),
                5 to ("Full body C" to listOf("CAR-03", "PEI-09", "COS-09", "PER-08", "GLU-02", "PAN-03", "ABD-05")),
            ),
        ),
        Template(
            "Emagrecimento — Circuito", "Seg a Sex com cardio + musculação em circuito",
            mapOf(
                1 to ("Superiores + cardio" to listOf("CAR-01", "PEI-07", "COS-01", "OMB-03", "TRI-01", "BIC-06", "ABD-06")),
                2 to ("Inferiores + cardio" to listOf("CAR-02", "PER-08", "PER-02", "POS-02", "GLU-01", "PAN-01")),
                3 to ("Cardio + core" to listOf("CAR-03", "CAR-04", "ABD-02", "ABD-04", "ABD-03")),
                4 to ("Superiores + cardio" to listOf("CAR-01", "PEI-09", "COS-03", "OMB-01", "TRI-02", "BIC-03")),
                5 to ("Inferiores + cardio" to listOf("CAR-02", "PER-06", "PER-03", "POS-01", "GLU-04", "PAN-02")),
            ),
        ),
    )
}
