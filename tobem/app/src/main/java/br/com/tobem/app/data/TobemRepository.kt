package br.com.tobem.app.data

import android.app.Activity
import java.time.LocalDate
import kotlinx.coroutines.flow.StateFlow

interface TobemRepository {
    val isDemo: Boolean
    val session: StateFlow<Session>

    /** Filho: todas as pessoas que ele acompanha. Idoso: só ele. null enquanto carrega. */
    val people: StateFlow<List<PersonState>?>

    /** false quando este celular não conseguiu se registrar para receber avisos. */
    val pushReady: StateFlow<Boolean>

    /** Confere o registro. Chamado sempre que o app volta para a tela. */
    suspend fun refreshPush()

    suspend fun signInOwner(activity: Activity)

    /** Cria (id vazio) ou edita. Devolve false se ficou guardado para enviar quando houver internet. */
    suspend fun savePerson(p: Person): Boolean
    suspend fun createCode(id: String): String
    suspend fun redeem(code: String)

    /** Registra o toque de hoje. O primeiro do dia vale. */
    fun checkIn()
    suspend fun pause(id: String, until: LocalDate?): Boolean
    suspend fun signOut()
}
