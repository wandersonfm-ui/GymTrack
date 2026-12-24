package br.com.tobem.app.data

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

const val MIN_DEADLINE = 6 * 60
const val MAX_DEADLINE = 22 * 60
const val DEFAULT_DEADLINE = 10 * 60
const val MAX_CONTACTS = 3

/** Fusos aceitos pelo servidor (firestore.rules) e o nome mostrado na tela. */
val TIMEZONES = linkedMapOf(
    "America/Sao_Paulo" to "Brasília",
    "America/Manaus" to "Manaus",
    "America/Cuiaba" to "Cuiabá",
    "America/Rio_Branco" to "Rio Branco",
    "America/Noronha" to "Fernando de Noronha",
)

fun defaultTimezone(device: String = ZoneId.systemDefault().id): String =
    if (device in TIMEZONES) device else "America/Sao_Paulo"

data class Contact(val name: String, val phone: String, val consent: Boolean)

data class Person(
    val id: String = "",
    val name: String = "",
    val ownerName: String = "",
    val ownerPhone: String = "",
    val timezone: String = defaultTimezone(),
    /** Horário limite, em minutos desde a meia-noite. */
    val deadlineMin: Int = DEFAULT_DEADLINE,
    /** Último dia da pausa, inclusive. */
    val pausedUntil: LocalDate? = null,
    val contacts: List<Contact> = emptyList(),
    val paired: Boolean = false,
) {
    val zone: ZoneId get() = ZoneId.of(timezone)
}

enum class SendState { NONE, PENDING, SENT }

data class DayState(val checkedInAt: Instant? = null, val send: SendState = SendState.NONE, val alerted: Boolean = false)

data class PersonState(val person: Person, val days: Map<LocalDate, DayState> = emptyMap()) {
    fun on(day: LocalDate) = days[day] ?: DayState()
}

sealed interface Session {
    data object Loading : Session
    data object None : Session
    data object Elder : Session
    data class Owner(val name: String) : Session
}

/** Erro com texto pronto para mostrar na tela. */
class UserError(message: String) : Exception(message)

/** Aceita "11 99999-0000" ou "+55 11 99999-0000" e devolve "+5511999990000", ou null se for inválido. */
fun normalizePhone(input: String): String? {
    val digits = input.filter(Char::isDigit)
    if (input.trim().startsWith("+")) return "+$digits".takeIf { digits.length in 10..15 }
    val local = digits.trimStart('0')
    return when {
        local.length in 10..11 -> "+55$local"
        local.length in 12..13 && local.startsWith("55") -> "+$local"
        else -> null
    }
}
