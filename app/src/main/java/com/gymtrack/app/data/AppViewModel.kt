package com.gymtrack.app.data

import android.app.Activity
import android.app.Application
import androidx.lifecycle.viewModelScope
import com.gymtrack.app.data.cloud.*
import kotlinx.coroutines.launch
import androidx.lifecycle.AndroidViewModel
import kotlinx.coroutines.flow.StateFlow
import java.time.LocalDate
import java.util.UUID

class AppViewModel(app: Application) : AndroidViewModel(app) {
    val repo = Repository(app)
    val store: StateFlow<Store> = repo.store
    val data: StateFlow<AppData> = repo.data
    val exercises get() = repo.exercises

    fun exercise(code: String) = repo.exercise(code)

    val photos = PhotoStore(app)

    // ---------- Conta Google e nuvem ----------
    /** null quando o app foi compilado sem o projeto Firebase (só dados locais). */
    val cloud: CloudSync? = if (CloudConfig.isConfigured(app)) CloudSync(
        repo, photos, FirestoreRemote(), app.getSharedPreferences("gymtrack-sync", android.content.Context.MODE_PRIVATE), viewModelScope,
    ) else null

    init {
        repo.onLocalChange = { cloud?.onLocalChange() }
        cloud?.let { c -> GoogleAuth.current?.let { u -> viewModelScope.launch { c.start(u.toCloudUser()) } } }
    }

    fun signIn(activity: Activity) {
        val c = cloud ?: return
        c.setSigningIn(true)
        viewModelScope.launch {
            try {
                val u = GoogleAuth.signIn(activity)
                c.start(u.toCloudUser())
            } catch (e: kotlinx.coroutines.CancellationException) { throw e } catch (e: Exception) {
                c.setSigningIn(false, (e as? GoogleAuth.SignInError)?.message ?: "Não foi possível entrar: ${e.message}")
            }
        }
    }

    private val syncPrefs = app.getSharedPreferences("gymtrack-sync", android.content.Context.MODE_PRIVATE)
    var cloudBannerDismissed: Boolean
        get() = syncPrefs.getBoolean("bannerDismissed", false)
        set(v) = syncPrefs.edit().putBoolean("bannerDismissed", v).apply()

    fun signOut() {
        val c = cloud ?: return
        c.signOut()
        viewModelScope.launch { runCatching { GoogleAuth.signOut(getApplication()) } }
    }

    // ---------- Perfis de usuário ----------
    fun switchUser(id: String) = repo.updateStore { it.copy(activeId = id) }

    fun addUser(name: String) = repo.updateStore { s ->
        val u = AppData(id = UUID.randomUUID().toString(), profile = Profile(name = name.trim()))
        s.copy(users = s.users + u, activeId = u.id)
    }

    fun deleteUser(id: String) = repo.updateStore { s ->
        if (s.users.size <= 1) s else {
            s.users.firstOrNull { it.id == id }?.progress?.forEach { e -> e.photos.values.forEach(photos::delete) }
            s.copy(users = s.users.filterNot { it.id == id })
        }
    }

    // ---------- Preferências ----------
    fun setTheme(t: ThemeMode) = repo.updateStore { it.copy(theme = t) }
    fun setTrainSaturday(on: Boolean) = repo.update { it.copy(trainSaturday = on) }
    fun setTrainSunday(on: Boolean) = repo.update { it.copy(trainSunday = on) }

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
        d.copy(
            weights = weights,
            profile = d.profile.copy(currentWeight = weights.last().weight, startWeight = d.profile.startWeight ?: weight),
        )
    }

    fun deleteWeight(entry: WeightEntry) = repo.update { d -> d.copy(weights = d.weights - entry) }

    // ---------- Fotos e medidas ----------

    fun progressEntry(id: String?) = data.value.progress.firstOrNull { it.id == id }

    fun saveProgress(e: ProgressEntry) {
        val old = progressEntry(e.id)
        old?.photos?.values?.filter { it !in e.photos.values }?.forEach(photos::delete)
        repo.update { d ->
            val list = (d.progress.filterNot { it.id == e.id } + e).sortedBy { it.date }
            d.copy(progress = list)
        }
        e.weight?.let { logWeight(it, LocalDate.parse(e.date)) }
    }

    fun deleteProgress(e: ProgressEntry) {
        e.photos.values.forEach(photos::delete)
        repo.update { d -> d.copy(progress = d.progress.filterNot { it.id == e.id }) }
    }

    // ---------- Fichas ----------
    fun plan(day: Int): DayPlan = data.value.planFor(day)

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

    fun newItem(ex: Exercise, sets: Int? = null, reps: Int? = null, weight: Float? = null, notes: String = "") = WorkoutItem(
        id = UUID.randomUUID().toString(), exerciseCode = ex.code, equipmentCode = ex.code,
        sets = sets ?: ex.defaultSets, reps = reps ?: ex.defaultReps, weight = weight ?: 0f, notes = notes,
        restSec = if (ex.group == "Cardio") 0 else 60,
    )

    fun copyPlan(from: Int, to: Int) = repo.update { d ->
        val src = d.plans[from] ?: return@update d
        d.copy(plans = d.plans + (to to src.copy(dayOfWeek = to, items = src.items.map { it.copy(id = UUID.randomUUID().toString()) })))
    }

    /**
     * Move o treino de [from] para [to]. Se o dia de destino já tiver treino, os dois trocam de lugar
     * (ex.: pernas de terça vai para quarta e o treino de quarta vai para terça).
     */
    fun swapPlans(from: Int, to: Int) = repo.update { d ->
        if (from == to) return@update d
        val a = d.plans[from] ?: DayPlan(from)
        val b = d.plans[to] ?: DayPlan(to)
        d.copy(plans = d.plans + (from to b.copy(dayOfWeek = from)) + (to to a.copy(dayOfWeek = to)))
    }

    fun clearPlan(day: Int) = updatePlan(day) { DayPlan(day) }

    /** Aplica um modelo distribuindo seus treinos, em ordem e de forma cíclica, nos [days] escolhidos. */
    fun applyTemplate(t: Template, days: List<Int>) = repo.update { d ->
        val sorted = days.sorted()
        val plans = (1..7).associateWith { day ->
            val idx = sorted.indexOf(day)
            if (idx < 0) DayPlan(day, "Descanso")
            else {
                val block = t.blocks[idx % t.blocks.size]
                DayPlan(day, block.title, block.items.mapNotNull { spec ->
                    repo.exercise(spec.code)?.let { newItem(it, spec.sets, spec.reps, spec.weight, spec.notes) }
                })
            }
        }
        d.copy(plans = plans)
    }

    // ---------- Treinos guiados, planos e estatísticas ----------
    fun setPlace(p: Place) = repo.update { it.copy(trainPlace = p.label) }

    fun startProgram(id: String) = repo.update { it.copy(program = ProgramProgress(id, LocalDate.now().toString())) }
    fun leaveProgram() = repo.update { it.copy(program = null) }

    /** Próximo dia (índice) do plano ativo, ou null se concluído. */
    fun nextProgramDay(d: AppData = data.value): Int? {
        val pp = d.program ?: return null
        val prog = Library.program(pp.programId) ?: return null
        return prog.days.indices.firstOrNull { it !in pp.done }
    }

    /** Resolve o treino a abrir no player: biblioteca, dia de plano ou ficha ("ficha:<dia>"). */
    fun workout(id: String): Workout? =
        if (id.startsWith("ficha:")) Library.fromPlan(data.value.planFor(id.removePrefix("ficha:").toInt()), ::exercise)
        else Library.workout(id)

    /** Salva um treino concluído no player. */
    fun completeWorkout(w: Workout, durationSec: Int, kcal: Int, exercises: Int) = repo.update { d ->
        val today = LocalDate.now()
        val source = when {
            w.id.startsWith("ficha:") -> "ficha"
            w.id.contains(':') -> "programa"
            else -> "rapido"
        }
        val session = WorkoutSession(UUID.randomUUID().toString(), today.toString(), w.title, durationSec, kcal, exercises, w.place.label, source)
        var nd = d.copy(sessions = d.sessions + session)
        // Dia do plano concluído
        if (source == "programa") {
            val pid = w.id.substringBefore(':')
            val idx = w.id.substringAfter(':').toIntOrNull()
            nd.program?.takeIf { it.programId == pid && idx != null }?.let { pp -> nd = nd.copy(program = pp.copy(done = pp.done + idx!!)) }
        }
        // Ficha do dia: marca na agenda como feito
        if (source == "ficha") {
            val k = today.toString()
            val items = nd.planFor(today.dayOfWeek.value).items
            nd = nd.copy(logs = nd.logs + (k to DayLog(k, DayStatus.DONE, items.map { it.id }.toSet())))
        }
        nd
    }

    /** Dias com treino (ficha concluída ou treino guiado). */
    fun activeDays(d: AppData): Set<LocalDate> =
        (d.sessions.map { LocalDate.parse(it.date) } + d.logs.values.filter { it.status == DayStatus.DONE }.map { LocalDate.parse(it.date) }).toSet()

    // ---------- Agenda ----------
    fun setStatus(date: LocalDate, status: DayStatus) = repo.update { d ->
        val k = date.toString()
        val cur = d.logs[k] ?: DayLog(k)
        val items = d.planFor(date.dayOfWeek.value).items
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
        val items = d.planFor(date.dayOfWeek.value).items
        val status = when {
            items.isNotEmpty() && items.all { it.id in done } -> DayStatus.DONE
            done.isNotEmpty() -> DayStatus.PENDING
            else -> if (cur.status == DayStatus.DONE) DayStatus.PENDING else cur.status
        }
        d.copy(logs = d.logs + (k to cur.copy(doneItems = done, status = status)))
    }

    fun hasWorkout(date: LocalDate): Boolean = data.value.planFor(date.dayOfWeek.value).items.isNotEmpty()

    /** Sequência de dias com treino concluído (ignora dias sem treino programado). */
    /**
     * Sequência de dias de treino. Com ficha semanal, dias sem treino programado não quebram a sequência;
     * sem ficha (só treinos guiados), conta dias consecutivos com treino.
     */
    fun streak(d: AppData): Int {
        val active = activeDays(d)
        val hasSheet = (1..7).any { d.planFor(it).items.isNotEmpty() }
        var day = LocalDate.now()
        if (day !in active) day = day.minusDays(1)
        var count = 0
        repeat(366) {
            if (day in active) count++
            else if (!hasSheet || d.planFor(day.dayOfWeek.value).items.isNotEmpty()) return count
            day = day.minusDays(1)
        }
        return count
    }

    // ---------- Modelos prontos ----------
    data class Spec(val code: String, val sets: Int? = null, val reps: Int? = null, val weight: Float? = null, val notes: String = "")
    data class Block(val title: String, val items: List<Spec>)
    data class Template(
        val name: String,
        val description: String,
        val level: String,
        val defaultDays: List<Int>,
        val blocks: List<Block>,
    )

    /** "PEI-01", "PEI-01:5x5" (séries x repetições), "PEI-01:4x10:26" (+ carga) e "...:obs" opcional. */
    private fun b(title: String, vararg codes: String) = Block(title, codes.map { c ->
        val parts = c.split(":", limit = 4)
        val sr = parts.getOrNull(1)?.split("x")
        Spec(
            parts[0], sr?.getOrNull(0)?.toIntOrNull(), sr?.getOrNull(1)?.toIntOrNull(),
            parts.getOrNull(2)?.toFloatOrNull(), parts.getOrNull(3) ?: "",
        )
    })

    val templates = listOf(
        Template("Ficha 3x — Pernas / Peito e Braços / Costas e Ombros",
            "Baseada na ficha enviada: 3 dias com cargas já preenchidas (ajuste conforme sua força).",
            "Intermediário", listOf(1, 2, 3), listOf(
                b("Pernas", "PER-03:3x15:7", "PER-02:3x15:21", "POS-02:3x15:8:Banco flexor", "POS-03:3x15",
                    "GLU-02:3x15:9", "GLU-03:3x15:10", "PER-05:3x15:13", "PAN-01:3x18:30"),
                b("Peito e Braços", "PEI-01:4x10:26", "PEI-02:4x10:27:Supino 45°", "PEI-05:4x10:3",
                    "BIC-02:4x10::Rosca direta com halteres", "BIC-03:4x10", "TRI-01:4x10:2", "TRI-02:4x10:2", "ABD-01:3x20"),
                b("Costas e Ombros", "COS-01:3x15:6", "COS-03:3x15:1:Pegada neutra", "COS-09:3x15:25:Remada unilateral na máquina",
                    "OMB-03:4x10", "OMB-04:4x10", "OMB-01:4x10", "OMB-10:4x10"),
            )),
        Template("Leve + Natação — 5x",
            "Baseada na ficha enviada: musculação leve em 3 dias e natação em 2, respeitando o próprio ritmo.",
            "Iniciante", listOf(1, 2, 3, 4, 5), listOf(
                b("Pernas e Glúteos", "CAR-02:1x5::Aquecimento na bike", "PER-02:2x12", "PER-03:2x12", "POS-02:2x12",
                    "GLU-02:2x15", "GLU-04:2x12::12 por perna", "CAR-01:1x5::Caminhada leve para desaquecer"),
                b("Natação", "CAR-05:1x40::5 min aquecimento (nado leve) · 5 min nado livre confortável · 15 min alternando natação e pausas · 10 min nado tranquilo · 5 min recuperação. Respeite o seu ritmo."),
                b("Superiores", "CAR-01:1x5::Aquecimento", "COS-01:2x12", "COS-03:2x12", "PEI-07:2x12",
                    "OMB-02:2x12", "BIC-06:2x12", "TRI-01:2x12"),
                b("Natação", "CAR-05:1x40::5 min aquecimento · 10 min nado livre leve · 15 min alternando nado e descanso · 5 min nado tranquilo · 5 min recuperação. Priorize técnica e conforto."),
                b("Corpo inteiro", "CAR-02:1x5::Aquecimento na bike", "PER-02:2x12", "POS-02:2x12", "COS-01:2x12",
                    "PEI-07:2x12", "GLU-02:2x15", "ABD-05:2x12", "CAR-01:1x5::Caminhada leve"),
            )),
        Template("ABC — Hipertrofia", "Clássico: peito/ombro/tríceps, costas/bíceps e pernas. Repete o ciclo na semana.",
            "Intermediário", listOf(1, 2, 3, 4, 5, 6), listOf(
                b("A — Peito, Ombros e Tríceps", "PEI-01", "PEI-02", "PEI-05", "OMB-01", "OMB-03", "TRI-01", "TRI-03"),
                b("B — Costas e Bíceps", "COS-01", "COS-03", "COS-05", "OMB-05", "BIC-01", "BIC-03"),
                b("C — Pernas e Abdômen", "PER-01", "PER-02", "PER-03", "POS-01", "PAN-01", "ABD-01"),
            )),
        Template("ABCD — 4 divisões", "Mais volume por grupo: um dia só para ombros e abdômen.",
            "Intermediário", listOf(1, 2, 4, 5), listOf(
                b("A — Peito e Tríceps", "PEI-01", "PEI-02", "PEI-04", "PEI-06", "TRI-01", "TRI-03", "TRI-04"),
                b("B — Costas e Bíceps", "COS-01", "COS-04", "COS-03", "COS-08", "BIC-01", "BIC-03", "BIC-04"),
                b("C — Pernas completas", "PER-01", "PER-02", "PER-03", "POS-01", "POS-03", "GLU-01", "PAN-01"),
                b("D — Ombros e Abdômen", "OMB-01", "OMB-03", "OMB-04", "OMB-05", "OMB-09", "ABD-03", "ABD-04", "ABD-02"),
            )),
        Template("ABCDE — Um grupo por dia", "Divisão para avançados: cada grupo muscular treina uma vez por semana, com volume alto.",
            "Avançado", listOf(1, 2, 3, 4, 5), listOf(
                b("A — Peito", "PEI-01", "PEI-02", "PEI-08", "PEI-04", "PEI-06", "PEI-09"),
                b("B — Costas", "COS-06", "COS-01", "COS-04", "COS-07", "COS-05", "COS-10"),
                b("C — Pernas", "PER-01", "PER-04", "PER-02", "PER-03", "POS-01", "POS-04", "PAN-01"),
                b("D — Ombros e Trapézio", "OMB-01", "OMB-06", "OMB-03", "OMB-04", "OMB-07", "OMB-09"),
                b("E — Braços e Abdômen", "BIC-01", "TRI-03", "BIC-04", "TRI-02", "BIC-03", "TRI-06", "ABD-04"),
            )),
        Template("Push / Pull / Legs", "Empurrar, puxar e pernas. Em 6 dias cada treino se repete 2x.",
            "Intermediário", listOf(1, 2, 3, 4, 5, 6), listOf(
                b("Push — Peito, Ombros e Tríceps", "PEI-01", "PEI-03", "OMB-01", "OMB-03", "PEI-06", "TRI-02", "TRI-04"),
                b("Pull — Costas, Bíceps e Posterior de ombro", "COS-06", "COS-04", "COS-03", "OMB-07", "BIC-02", "BIC-03"),
                b("Legs — Pernas e Glúteos", "PER-01", "PER-02", "POS-04", "PER-03", "POS-01", "GLU-01", "PAN-01"),
            )),
        Template("Superior / Inferior", "Alterna parte de cima e parte de baixo do corpo. Ótimo equilíbrio entre volume e descanso.",
            "Intermediário", listOf(1, 2, 4, 5), listOf(
                b("Superiores A", "PEI-01", "COS-04", "OMB-01", "COS-01", "BIC-01", "TRI-01"),
                b("Inferiores A", "PER-01", "POS-04", "PER-03", "POS-01", "PAN-01", "ABD-02"),
                b("Superiores B", "PEI-03", "COS-03", "OMB-03", "COS-05", "BIC-03", "TRI-03"),
                b("Inferiores B", "PER-02", "GLU-01", "PER-07", "POS-02", "PAN-02", "ABD-04"),
            )),
        Template("Full body — Iniciante", "Corpo inteiro com máquinas, 3x por semana. Ideal para começar.",
            "Iniciante", listOf(1, 3, 5), listOf(
                b("Full body A", "CAR-02:1x10", "PEI-07", "COS-01", "PER-02", "OMB-02", "POS-02", "ABD-02:3x30"),
                b("Full body B", "CAR-01:1x10", "PEI-05", "COS-03", "PER-03", "BIC-07", "TRI-01", "ABD-01"),
                b("Full body C", "CAR-03:1x10", "PEI-09", "COS-09", "PER-08", "GLU-02", "PAN-03", "ABD-05"),
            )),
        Template("Full body 2x — Pouco tempo", "Para quem só consegue ir 2 vezes por semana: treinos curtos e completos.",
            "Iniciante", listOf(2, 4), listOf(
                b("Corpo inteiro A", "PER-08", "PEI-07", "COS-01", "OMB-02", "POS-02", "ABD-02:3x30"),
                b("Corpo inteiro B", "PER-02", "PEI-03", "COS-03", "OMB-03", "GLU-01", "ABD-01"),
            )),
        Template("Glúteos e Pernas — Ênfase inferior", "Foco em glúteos e coxas, com 2 dias de superiores para equilíbrio.",
            "Intermediário", listOf(1, 2, 3, 4, 5), listOf(
                b("Inferiores — Glúteos", "GLU-01", "PER-07", "POS-04", "GLU-04", "GLU-02", "PAN-02"),
                b("Superiores", "COS-01", "PEI-07", "OMB-03", "COS-03", "TRI-02", "BIC-03"),
                b("Inferiores — Quadríceps", "PER-01", "PER-02", "PER-03", "PER-06", "GLU-03", "PAN-01"),
                b("Superiores + Core", "COS-05", "OMB-01", "PEI-05", "OMB-07", "ABD-02:3x40", "ABD-06"),
                b("Glúteos + Cardio", "GLU-05", "GLU-01", "POS-01", "GLU-02", "CAR-04:1x20"),
            )),
        Template("Emagrecimento — Circuito", "Musculação em circuito com cardio todos os dias. Descanso curto entre exercícios.",
            "Iniciante", listOf(1, 2, 3, 4, 5), listOf(
                b("Superiores + cardio", "CAR-01:1x15", "PEI-07:3x15", "COS-01:3x15", "OMB-03:3x15", "TRI-01:3x15", "BIC-06:3x15", "ABD-06"),
                b("Inferiores + cardio", "CAR-02:1x15", "PER-08:3x15", "PER-02:3x15", "POS-02:3x15", "GLU-01:3x15", "PAN-01:3x20"),
                b("Cardio + core", "CAR-03:1x20", "CAR-04:1x15", "ABD-02:3x40", "ABD-04", "ABD-03"),
            )),
        Template("Força — 5x5", "Poucos exercícios compostos e pesados, 5 séries de 5 repetições. Descanse 2–3 min.",
            "Avançado", listOf(1, 3, 5), listOf(
                b("Força A", "PER-01:5x5", "PEI-01:5x5", "COS-04:5x5", "ABD-02:3x30"),
                b("Força B", "PER-01:5x5", "OMB-08:5x5", "POS-05:1x5", "COS-06:3x8"),
            )),
        Template("Condicionamento — Funcional", "Cardio e exercícios com peso do corpo para fôlego e resistência.",
            "Iniciante", listOf(2, 4, 6), listOf(
                b("Condicionamento A", "CAR-01:1x20", "PEI-09:3x15", "PER-08:3x15", "TRI-05:3x12", "ABD-02:3x30", "ABD-06"),
                b("Condicionamento B", "CAR-03:1x20", "PER-06:3x12", "COS-06:3x6", "GLU-01:3x15", "ABD-03", "CAR-04:1x10"),
            )),
    )
}
