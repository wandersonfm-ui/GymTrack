package com.gymtrack.app.data

/** Uma etapa do treino guiado. */
sealed class Phase {
    abstract val seconds: Int?

    /** Contagem inicial antes do primeiro exercício. */
    data class Prepare(override val seconds: Int, val next: Step) : Phase()

    /** Exercício: por tempo ([seconds]) ou por repetições ([seconds] == null, o usuário toca em "Feito"). */
    data class Work(val step: Step, val segment: Int, val set: Int, val sets: Int, val round: Int, val rounds: Int) : Phase() {
        override val seconds: Int? get() = step.seconds
    }

    data class Rest(override val seconds: Int, val next: Step, val nextSet: Int, val nextSets: Int) : Phase()
}

/**
 * Motor do treino guiado (sem interface, fácil de testar).
 * Chame [tick] a cada segundo enquanto não estiver pausado.
 */
class PlayerEngine(val workout: Workout, prepareSec: Int = 10) {
    val phases: List<Phase>
    /** Número de segmentos da barra de progresso (um por exercício de cada rodada). */
    val segments: Int

    init {
        val list = mutableListOf<Phase>()
        list += Phase.Prepare(prepareSec, workout.steps.first())
        var seg = 0
        val flat = (1..workout.rounds).flatMap { r -> workout.steps.map { r to it } }
        flat.forEachIndexed { i, (round, step) ->
            for (set in 1..step.sets) {
                list += Phase.Work(step, seg, set, step.sets, round, workout.rounds)
                val lastOverall = i == flat.lastIndex && set == step.sets
                if (!lastOverall && workout.restSec > 0) {
                    val (nextStep, nextSet) = if (set < step.sets) step to set + 1 else flat[i + 1].second to 1
                    list += Phase.Rest(workout.restSec, nextStep, nextSet, nextStep.sets)
                }
            }
            seg++
        }
        phases = list
        segments = seg
    }

    var index = 0; private set
    var remaining: Int = phases[0].seconds ?: 0; private set
    var elapsed = 0; private set
    var paused = false
    var finished = false; private set
    /** Segundos efetivamente em exercício (sem descanso nem preparação). */
    var activeSec = 0; private set

    val phase: Phase get() = phases[index]

    /** Segmentos completos (para a barra de progresso). */
    val doneSegments: Int get() = when (val p = phase) {
        is Phase.Work -> p.segment
        else -> phases.take(index + 1).filterIsInstance<Phase.Work>().lastOrNull()?.let { it.segment + 1 } ?: 0
    }

    val exercisesDone: Int get() = phases.take(index).filterIsInstance<Phase.Work>().map { it.segment }.distinct().size +
        (if (finished) 1 else 0)

    /** Avança 1 segundo. Retorna true se mudou de etapa. */
    fun tick(): Boolean {
        if (finished || paused) return false
        elapsed++
        if (phase is Phase.Work) activeSec++
        val secs = phase.seconds ?: return false
        remaining--
        if (remaining <= 0) { next(); return true }
        return false
    }

    fun next() {
        if (index >= phases.lastIndex) { finished = true; return }
        go(index + 1)
    }

    fun previous() {
        // Volta para o exercício anterior (pulando descansos)
        var i = index - 1
        while (i > 0 && phases[i] !is Phase.Work) i--
        if (i < 0) i = 0
        go(i)
    }

    /** Pula o descanso/preparação atual. */
    fun skipRest() { if (phase !is Phase.Work) next() }

    fun addRest(sec: Int = 20) { if (phase is Phase.Rest || phase is Phase.Prepare) remaining += sec }

    fun finishNow() { finished = true }

    private fun go(i: Int) {
        index = i
        remaining = phases[i].seconds ?: 0
    }

    fun kcal(weightKg: Float): Int = (workout.met * weightKg * elapsed / 3600.0).toInt()
}
