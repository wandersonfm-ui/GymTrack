package com.gymtrack.app.data

/** Onde o treino é feito. */
enum class Place(val label: String) { CASA("Casa"), ACADEMIA("Academia");
    companion object { fun of(s: String) = entries.firstOrNull { it.label == s } ?: ACADEMIA }
}

/**
 * Um exercício dentro de um treino guiado.
 * [seconds] != null -> feito por tempo; senão [sets] x [reps].
 */
data class Step(
    val code: String,
    val seconds: Int? = null,
    val sets: Int = 1,
    val reps: Int = 0,
    val weight: Float = 0f,
    val note: String = "",
)

data class Workout(
    val id: String,
    val title: String,
    val subtitle: String,
    val place: Place,
    val tags: Set<String>,
    val steps: List<Step>,
    val rounds: Int = 1,
    /** Descanso entre exercícios (treinos por tempo) ou entre séries (treinos por repetição). */
    val restSec: Int = 15,
    val level: String = "Iniciante",
    val heroCode: String = steps.first().code,
) {
    /** Duração estimada em segundos. */
    val estimatedSec: Int get() = rounds * steps.sumOf { s ->
        if (s.seconds != null) s.sets * (s.seconds + restSec) else s.sets * (s.reps * 3 + restSec)
    }
    val minutes: Int get() = maxOf(1, (estimatedSec + 30) / 60)
    val exerciseCount: Int get() = steps.size

    /** Gasto calórico aproximado (MET) por tipo de treino. */
    val met: Double get() = when {
        "hiit" in tags -> 8.0
        "cardio" in tags -> 7.0
        "alongamento" in tags -> 2.5
        "pilates" in tags -> 3.0
        else -> 5.0
    }
}

data class Program(
    val id: String,
    val name: String,
    val subtitle: String,
    val description: String,
    val place: Place,
    val goal: String,
    val weeks: Int,
    val daysPerWeek: Int,
    val minutesPerDay: Int,
    val level: String,
    val badges: List<String>,
    val heroCode: String,
    val days: List<Workout>,
) {
    val totalDays get() = days.size
}

data class FocusArea(val name: String, val highlight: String, val heroCode: String, val home: Workout, val gym: Workout) {
    fun forPlace(p: Place) = if (p == Place.CASA) home else gym
}

data class Category(val name: String, val tag: String)

/** Biblioteca de treinos guiados, planos de várias semanas, áreas de foco e categorias. */
object Library {
    private fun t(code: String, sec: Int = 30, note: String = "") = Step(code, seconds = sec, note = note)
    private fun r(code: String, sets: Int = 3, reps: Int = 12, note: String = "") = Step(code, sets = sets, reps = reps, note = note)

    private fun casa(id: String, title: String, subtitle: String, tags: Set<String>, rounds: Int, rest: Int, level: String, vararg steps: Step, hero: String? = null) =
        Workout(id, title, subtitle, Place.CASA, tags, steps.toList(), rounds, rest, level, hero ?: steps.first().code)

    private fun acad(id: String, title: String, subtitle: String, tags: Set<String>, level: String, vararg steps: Step, rest: Int = 60, hero: String? = null) =
        Workout(id, title, subtitle, Place.ACADEMIA, tags, steps.toList(), 1, rest, level, hero ?: steps.first().code)

    // ------------------------------------------------------------------ Em casa
    val hiitA = casa("casa_hiit", "HIIT queima-gordura", "Sem equipamento · alta intensidade", setOf("hiit", "cardio", "corpo", "sem-eq"), 3, 15, "Intermediário",
        t("CS-20"), t("CS-18"), t("CS-01"), t("CS-17"), t("CS-21"), t("CS-19"), hero = "CS-17")
    val cardioLeve = casa("casa_cardio_leve", "Cardio sem impacto", "Sem saltos · ideal para apartamento", setOf("cardio", "corpo", "sem-eq"), 3, 15, "Iniciante",
        t("CS-20", 40), t("CS-03", 40), t("CS-12", 40), t("CS-01", 40), t("CS-11", 30), t("CS-05", 40), hero = "CS-03")
    val pernasCardio = casa("casa_pernas_cardio", "Pernas + cardio", "Queima calórica com foco em pernas", setOf("cardio", "hiit", "pernas", "sem-eq"), 3, 15, "Intermediário",
        t("CS-01", 40), t("CS-03", 40), t("CS-05", 40), t("CS-02", 30), t("CS-18", 40), t("CS-07", 40))
    val core = casa("casa_core", "Core e abdômen", "Prancha, abdominais e estabilidade", setOf("abdomen", "forca", "sem-eq"), 2, 15, "Iniciante",
        t("CS-12", 40), t("CS-13", 40), t("ABD-02", 40), t("CS-14", 30), t("CS-15", 40), t("CS-11", 30), t("ABD-01", 40), hero = "CS-12")
    val superiores = casa("casa_superiores", "Parte superior", "Peito, braços e costas sem equipamento", setOf("forca", "bracos", "peito", "sem-eq"), 3, 20, "Intermediário",
        t("CS-09", 40), t("PEI-09", 40), t("CS-10", 30), t("TRI-05", 40), t("CS-22", 40), t("ABD-02", 40), hero = "PEI-09")
    val inferiores = casa("casa_inferiores", "Inferiores e glúteos", "Agachamentos, afundos e elevação pélvica", setOf("forca", "pernas", "gluteos", "sem-eq"), 3, 20, "Intermediário",
        t("CS-01", 45), t("CS-04", 45), t("CS-05", 45), t("CS-06", 40), t("CS-07", 40), t("CS-08", 45))
    val corpoInteiro = casa("casa_corpo", "Corpo inteiro sem equipamento", "Treino completo em 25 minutos", setOf("corpo", "forca", "sem-eq"), 3, 20, "Intermediário",
        t("CS-01", 40), t("PEI-09", 40), t("CS-05", 40), t("CS-22", 40), t("CS-03", 40), t("ABD-02", 40), t("CS-17", 30), hero = "CS-01")
    val iniciante = casa("casa_iniciante", "Corpo inteiro — iniciante", "Movimentos simples para começar", setOf("corpo", "forca", "sem-eq"), 2, 25, "Iniciante",
        t("CS-01"), t("CS-09"), t("CS-05"), t("CS-22"), t("CS-16"), t("ABD-02", 20), t("CS-20"))
    val pilatesA = casa("casa_pilates_core", "Pilates — core e postura", "Baixo impacto · colchonete", setOf("pilates", "abdomen", "sem-eq"), 2, 10, "Iniciante",
        t("ALO-11", 40), t("CS-15", 40), t("CS-05", 40), t("CS-11", 30), t("CS-22", 40), t("CS-14", 30), t("ALO-01", 40), hero = "ALO-11")
    val pilatesB = casa("casa_pilates_gluteos", "Pilates — glúteos e pernas", "Tonifica e alonga", setOf("pilates", "gluteos", "pernas", "sem-eq"), 2, 10, "Iniciante",
        t("CS-05", 40), t("CS-06", 40), t("CS-07", 40), t("ALO-11", 40), t("CS-04", 40), t("ALO-05", 40), hero = "CS-06")
    val alongamento = casa("casa_alongamento", "Alongamento completo", "Relaxe e ganhe flexibilidade", setOf("alongamento", "sem-eq"), 1, 5, "Iniciante",
        t("ALO-10", 45), t("ALO-03", 45), t("ALO-04", 45), t("ALO-05", 45), t("ALO-09", 45), t("ALO-07", 45), t("ALO-08", 45), t("ALO-01", 45), t("ALO-02", 45), t("ALO-06", 45),
        hero = "ALO-03")
    val mobilidade = casa("casa_mobilidade", "Mobilidade matinal", "5 minutos para acordar o corpo", setOf("alongamento", "sem-eq"), 1, 5, "Iniciante",
        t("ALO-01", 40), t("ALO-10", 40), t("ALO-03", 40), t("ALO-09", 40), t("ALO-02", 40))
    val abdRapido = casa("casa_abd", "Abdômen em 10 minutos", "Barriga definida sem sair de casa", setOf("abdomen", "hiit", "sem-eq"), 2, 10, "Intermediário",
        t("CS-12", 35), t("CS-13", 35), t("CS-14", 35), t("ABD-02", 35), t("CS-11", 30), t("ABD-01", 35), t("ABD-06", 35), hero = "CS-12")
    val bracosCasa = casa("casa_bracos", "Braços em casa", "Tríceps no banco, flexões e alongamento", setOf("bracos", "forca", "sem-eq"), 3, 20, "Intermediário",
        t("TRI-05", 40), t("CS-10", 30), t("CS-09", 40), t("PEI-09", 30), t("ALO-08", 30), hero = "TRI-05")
    val gluteosCasa = casa("casa_gluteos", "Glúteos em casa", "Elevação pélvica, coice e subida no degrau", setOf("gluteos", "forca", "sem-eq"), 3, 15, "Iniciante",
        t("CS-05", 45), t("CS-07", 40), t("CS-06", 40), t("CS-08", 40), t("CS-04", 40), hero = "CS-05")
    val pernasCasa = casa("casa_pernas", "Pernas em casa", "Agachamento, afundo e saltos", setOf("pernas", "forca", "sem-eq"), 3, 15, "Intermediário",
        t("CS-01", 45), t("CS-03", 45), t("CS-02", 30), t("CS-04", 40), t("CS-08", 40), hero = "CS-03")
    val peitoCasa = casa("casa_peito", "Peito em casa", "Variações de flexão", setOf("peito", "forca", "sem-eq"), 3, 20, "Intermediário",
        t("CS-09", 40), t("PEI-09", 40), t("CS-10", 30), t("ABD-02", 40), hero = "PEI-09")
    val costasCasa = casa("casa_costas", "Costas e postura", "Fortalece a lombar e alivia tensões", setOf("costas", "alongamento", "sem-eq"), 2, 15, "Iniciante",
        t("CS-22", 40), t("CS-15", 40), t("ALO-01", 40), t("ALO-07", 40), t("ALO-02", 40), hero = "CS-22")
    val halteres = Workout("casa_halteres", "Halteres em casa", "Corpo inteiro com um par de halteres", Place.CASA, setOf("halteres", "forca", "corpo"),
        listOf(r("PER-06"), r("PEI-03"), r("COS-05"), r("OMB-01"), r("BIC-02"), r("TRI-04")), 1, 45, "Intermediário", "PEI-03")
    val kettlebell = casa("casa_kettlebell", "Kettlebell total", "Swing, goblet e afundos", setOf("kettlebell", "hiit", "corpo"), 3, 20, "Intermediário",
        t("CS-23", 40), t("PER-08", 40), t("CS-03", 40), t("CS-23", 40), t("CS-12", 40), hero = "CS-23")

    // ------------------------------------------------------------------ Academia
    val acSuperiores = acad("acad_superiores", "Superiores — máquinas", "Peito, costas, ombros e braços", setOf("forca", "corpo", "peito", "costas"), "Iniciante",
        r("PEI-07"), r("COS-01"), r("OMB-02"), r("COS-03"), r("BIC-06"), r("TRI-01"))
    val acInferiores = acad("acad_inferiores", "Inferiores — máquinas", "Quadríceps, posteriores e glúteos", setOf("forca", "pernas", "gluteos"), "Iniciante",
        r("PER-02"), r("PER-03"), r("POS-02"), r("GLU-02"), r("GLU-03"), r("PAN-01", reps = 15))
    val acCardio = acad("acad_cardio", "Cardio + core", "Esteira, bike e abdômen", setOf("cardio", "abdomen"), "Iniciante",
        t("CAR-01", 600), t("CAR-02", 480), r("ABD-05"), t("ABD-02", 40), r("ABD-06"), rest = 45)
    val acA = acad("acad_a", "A — Peito, ombros e tríceps", "Hipertrofia", setOf("forca", "peito", "bracos"), "Intermediário",
        r("PEI-01", 4, 10), r("PEI-02", 3, 10), r("PEI-05"), r("OMB-01"), r("OMB-03"), r("TRI-01"), r("TRI-03"))
    val acB = acad("acad_b", "B — Costas e bíceps", "Hipertrofia", setOf("forca", "costas", "bracos"), "Intermediário",
        r("COS-01", 4, 10), r("COS-03"), r("COS-05"), r("OMB-05"), r("BIC-01"), r("BIC-03"))
    val acC = acad("acad_c", "C — Pernas e abdômen", "Hipertrofia", setOf("forca", "pernas", "gluteos"), "Intermediário",
        r("PER-01", 4, 10), r("PER-02"), r("PER-03"), r("POS-01"), r("PAN-01", reps = 15), r("ABD-01", reps = 20))
    val acForcaA = acad("acad_forca_a", "Força A", "5 séries de 5 · descanso longo", setOf("forca"), "Avançado",
        r("PER-01", 5, 5), r("PEI-01", 5, 5), r("COS-04", 5, 5), t("ABD-02", 45), rest = 150)
    val acForcaB = acad("acad_forca_b", "Força B", "5 séries de 5 · descanso longo", setOf("forca"), "Avançado",
        r("PER-01", 5, 5), r("OMB-08", 5, 5), r("POS-05", 1, 5), r("COS-06", 3, 8), rest = 150)
    val acBarriga = acad("acad_barriga", "Abdômen na academia", "Máquinas e polia", setOf("abdomen"), "Iniciante",
        r("ABD-04", reps = 15), r("ABD-05", reps = 15), r("ABD-03"), t("ABD-02", 45), r("ABD-06", reps = 20), rest = 45)
    val acBracos = acad("acad_bracos", "Braços na academia", "Bíceps e tríceps", setOf("bracos", "forca"), "Intermediário",
        r("BIC-01"), r("TRI-01"), r("BIC-03"), r("TRI-02"), r("BIC-06"), r("TRI-03"), rest = 45)
    val acGluteos = acad("acad_gluteos", "Glúteos na academia", "Elevação pélvica, cabo e abdutora", setOf("gluteos", "forca"), "Intermediário",
        r("GLU-01", 4, 10), r("GLU-04"), r("GLU-02", reps = 15), r("POS-04"), r("PER-07"))
    val acPernas = acad("acad_pernas", "Pernas na academia", "Leg press, extensora e flexora", setOf("pernas", "forca"), "Intermediário",
        r("PER-02"), r("PER-03"), r("POS-02"), r("PER-01", 4, 10), r("PAN-01", reps = 15))
    val acPeito = acad("acad_peito", "Peito na academia", "Supinos e voador", setOf("peito", "forca"), "Intermediário",
        r("PEI-01", 4, 10), r("PEI-02"), r("PEI-05"), r("PEI-07"))
    val acCostas = acad("acad_costas", "Costas e ombros", "Puxadas, remadas e desenvolvimento", setOf("costas", "forca"), "Intermediário",
        r("COS-01"), r("COS-03"), r("COS-05"), r("OMB-02"), r("OMB-03"))

    val workouts: List<Workout> = listOf(
        hiitA, cardioLeve, pernasCardio, core, superiores, inferiores, corpoInteiro, iniciante, pilatesA, pilatesB, alongamento, mobilidade,
        abdRapido, bracosCasa, gluteosCasa, pernasCasa, peitoCasa, costasCasa, halteres, kettlebell,
        acSuperiores, acInferiores, acCardio, acA, acB, acC, acForcaA, acForcaB, acBarriga, acBracos, acGluteos, acPernas, acPeito, acCostas,
    )

    val areas = listOf(
        FocusArea("Barriga", "Abdominal bicicleta", "CS-12", abdRapido, acBarriga),
        FocusArea("Braços", "Tríceps no banco", "TRI-05", bracosCasa, acBracos),
        FocusArea("Glúteos", "Elevação pélvica", "CS-05", gluteosCasa, acGluteos),
        FocusArea("Pernas", "Afundo", "CS-03", pernasCasa, acPernas),
        FocusArea("Peito", "Flexão de braço", "PEI-09", peitoCasa, acPeito),
        FocusArea("Costas", "Super-homem", "CS-22", costasCasa, acCostas),
    )

    val categories = listOf(
        Category("Corpo inteiro", "corpo"), Category("HIIT e cardio", "cardio"), Category("Força", "forca"),
        Category("Alongamento", "alongamento"), Category("Pilates", "pilates"), Category("Sem equipamento", "sem-eq"),
        Category("Halteres", "halteres"), Category("Kettlebell", "kettlebell"),
    )

    fun inCategory(c: Category): List<Workout> = workouts.filter { c.tag in it.tags || (c.tag == "cardio" && "hiit" in it.tags) }.distinctBy { it.id }

    // ------------------------------------------------------------------ Planos
    /** Monta [weeks] semanas repetindo [cycle]; a cada semana os tempos sobem 5 s e as repetições +1. */
    private fun program(id: String, name: String, subtitle: String, description: String, place: Place, goal: String,
                        weeks: Int, level: String, badges: List<String>, hero: String, cycle: List<Workout>): Program {
        val days = (0 until weeks).flatMap { w ->
            cycle.mapIndexed { i, base ->
                base.copy(
                    id = "$id:${w * cycle.size + i}",
                    title = base.title,
                    subtitle = "Semana ${w + 1} · ${base.subtitle}",
                    steps = base.steps.map { s ->
                        if (s.seconds != null) s.copy(seconds = if (s.code.startsWith("CAR-")) s.seconds else s.seconds + 5 * w)
                        else s.copy(reps = s.reps + if (s.reps >= 8) w else 0)
                    },
                )
            }
        }
        val minutes = cycle.map { it.minutes }.average().toInt()
        return Program(id, name, subtitle, description, place, goal, weeks, cycle.size, minutes, level, badges, hero, days)
    }

    val programs: List<Program> = listOf(
        program("perda_casa", "Perda de peso", "Cardio queima-gordura em casa",
            "HIIT, cardio sem impacto e core, 6 dias por semana. Os tempos aumentam a cada semana.", Place.CASA, "Emagrecimento",
            4, "Iniciante", listOf("4 semanas", "15 min/dia"), "CS-17",
            listOf(hiitA, pernasCardio, core, cardioLeve, corpoInteiro, mobilidade)),
        program("musculo_casa", "Ganho muscular", "Força em casa, sem equipamento",
            "Superiores, inferiores e corpo inteiro com o peso do corpo, 4 dias por semana.", Place.CASA, "Hipertrofia",
            4, "Para todos", listOf("4 semanas", "Para todos"), "PEI-09",
            listOf(superiores, inferiores, core, corpoInteiro)),
        program("pilates_casa", "Pilates em casa", "Tonifique, alongue e fortaleça",
            "Exercícios de baixo impacto no colchonete para core, glúteos e postura.", Place.CASA, "Condicionamento",
            4, "Iniciante", listOf("15 min/dia", "Baixo impacto"), "ALO-11",
            listOf(pilatesA, pilatesB, mobilidade, pilatesA, alongamento)),
        program("barriga_casa", "Barriga definida", "Abdômen e cardio em casa",
            "Treinos curtos de abdômen intercalados com cardio, 5 dias por semana.", Place.CASA, "Emagrecimento",
            4, "Intermediário", listOf("4 semanas", "10 min/dia"), "CS-12",
            listOf(abdRapido, cardioLeve, core, hiitA, abdRapido)),
        program("iniciante_casa", "Primeiros passos", "Corpo inteiro para iniciantes",
            "Comece do zero: 3 treinos por semana com movimentos simples.", Place.CASA, "Condicionamento",
            6, "Iniciante", listOf("6 semanas", "3x por semana"), "CS-01",
            listOf(iniciante, mobilidade, iniciante)),
        program("alongamento_casa", "Alongamento diário", "Flexibilidade e mobilidade",
            "Alongamento e mobilidade todos os dias, por 2 semanas.", Place.CASA, "Condicionamento",
            2, "Iniciante", listOf("2 semanas", "10 min/dia"), "ALO-03",
            listOf(mobilidade, alongamento, costasCasa, alongamento, mobilidade, alongamento, costasCasa)),
        program("musculo_acad", "Ganho muscular", "Academia · divisão ABC",
            "Treino ABC com progressão de repetições, 5 dias por semana.", Place.ACADEMIA, "Hipertrofia",
            4, "Intermediário", listOf("4 semanas", "45 min"), "PEI-01",
            listOf(acA, acB, acC, acA, acB)),
        program("perda_acad", "Perda de peso", "Musculação + cardio na academia",
            "Máquinas em circuito e cardio, 5 dias por semana.", Place.ACADEMIA, "Emagrecimento",
            4, "Iniciante", listOf("4 semanas", "40 min"), "CAR-01",
            listOf(acSuperiores, acCardio, acInferiores, acCardio, acSuperiores)),
        program("forca_acad", "Força", "Academia · 5x5",
            "Poucos exercícios, cargas altas: agachamento, supino, remada e terra.", Place.ACADEMIA, "Força",
            6, "Avançado", listOf("6 semanas", "3x por semana"), "PER-01",
            listOf(acForcaA, acForcaB, acForcaA)),
        program("corpo_acad", "Corpo inteiro", "Academia · 3x por semana",
            "Superiores, inferiores e cardio para quem tem pouco tempo.", Place.ACADEMIA, "Condicionamento",
            6, "Iniciante", listOf("6 semanas", "30 min"), "PER-02",
            listOf(acSuperiores, acInferiores, acCardio)),
    )

    fun program(id: String) = programs.firstOrNull { it.id == id }

    /** Treino da biblioteca ou dia de plano ("programa:indice"). */
    fun workout(id: String): Workout? {
        workouts.firstOrNull { it.id == id }?.let { return it }
        val pid = id.substringBefore(':', "")
        return program(pid)?.days?.firstOrNull { it.id == id }
    }

    /** Converte a ficha de um dia em treino guiado (séries x repetições, com carga). */
    fun fromPlan(plan: DayPlan, exercise: (String) -> Exercise?): Workout? {
        val steps = plan.items.mapNotNull { item ->
            val ex = exercise(item.exerciseCode) ?: return@mapNotNull null
            when {
                ex.group == "Cardio" && !ex.timed -> Step(ex.code, seconds = item.reps * 60, note = item.notes)
                ex.timed -> Step(ex.code, seconds = item.reps, sets = maxOf(1, item.sets), note = item.notes)
                else -> Step(ex.code, sets = item.sets, reps = item.reps, weight = item.weight, note = item.notes)
            }
        }
        if (steps.isEmpty()) return null
        return Workout("ficha:${plan.dayOfWeek}", plan.title.ifBlank { "Treino do dia" }, "Sua ficha", Place.ACADEMIA,
            setOf("forca"), steps, 1, plan.items.firstOrNull()?.restSec?.takeIf { it > 0 } ?: 60, "Personalizado")
    }
}
