package br.com.tobem.app.data

import android.app.Activity
import java.time.Instant
import java.time.LocalDate
import kotlin.random.Random
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Tudo na memória, sem enviar nada. Usado sem o Firebase configurado e nos testes. */
class DemoRepository(scope: CoroutineScope, private val now: () -> Instant = Instant::now) : TobemRepository {
    val online = MutableStateFlow(true)
    private val all = MutableStateFlow<List<PersonState>>(emptyList())
    private val codes = mutableMapOf<String, String>()
    private val elderId = MutableStateFlow<String?>(null)

    override val isDemo = true
    override val session = MutableStateFlow<Session>(Session.None)
    override val people: StateFlow<List<PersonState>?> = combine(all, session, elderId) { list, session, elder ->
        when (session) {
            is Session.Owner -> list
            Session.Elder -> list.filter { it.person.id == elder }
            else -> emptyList()
        }
    }.stateIn(scope, SharingStarted.Eagerly, emptyList())

    init {
        scope.launch {
            online.collect { on ->
                if (on) all.update { list -> list.map { p -> p.copy(days = p.days.mapValues { it.value.sent() }) } }
            }
        }
    }

    private fun DayState.sent() = if (send == SendState.PENDING) copy(send = SendState.SENT) else this
    private fun edit(id: String, change: (PersonState) -> PersonState) =
        all.update { list -> list.map { if (it.person.id == id) change(it) else it } }

    override val pushReady = MutableStateFlow(true)
    override suspend fun refreshPush() = Unit
    override suspend fun signInOwner(activity: Activity) = signInOwner()
    fun signInOwner() { session.value = Session.Owner("Ana") }

    override suspend fun savePerson(p: Person): Boolean {
        if (p.id.isEmpty()) all.update { it + PersonState(p.copy(id = "demo-${it.size + 1}")) }
        else edit(p.id) { it.copy(person = p) }
        return online.value
    }

    override suspend fun createCode(id: String): String {
        codes.values.remove(id)
        return Random.nextInt(1, 1_000_000).toString().padStart(6, '0').also { codes[it] = id }
    }

    override suspend fun redeem(code: String) {
        val id = codes.remove(code) ?: throw UserError("Código inválido. Peça um novo.")
        edit(id) { it.copy(person = it.person.copy(paired = true)) }
        elderId.value = id
        session.value = Session.Elder
    }

    override fun checkIn() {
        val id = elderId.value ?: return
        edit(id) { p ->
            val today = now().atZone(p.person.zone).toLocalDate()
            if (p.on(today).checkedInAt != null) p
            else p.copy(days = p.days + (today to p.on(today).copy(
                checkedInAt = now(), send = if (online.value) SendState.SENT else SendState.PENDING)))
        }
    }

    override suspend fun pause(id: String, until: LocalDate?): Boolean {
        edit(id) { it.copy(person = it.person.copy(pausedUntil = until)) }
        return online.value
    }

    override suspend fun signOut() { session.value = Session.None }
}
