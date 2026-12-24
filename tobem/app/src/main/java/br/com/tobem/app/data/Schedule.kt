package br.com.tobem.app.data

import java.time.LocalDate
import java.time.ZonedDateTime

const val REMINDER_MIN = 60

/** Os dois próximos lembretes: uma hora antes do limite e no limite. */
fun nextReminders(now: ZonedDateTime, deadlineMin: Int, checkedInToday: Boolean, pausedUntil: LocalDate?): List<ZonedDateTime> =
    generateSequence(now.toLocalDate()) { it.plusDays(1) }
        .filter { day -> pausedUntil == null || day > pausedUntil }
        .filter { day -> !(checkedInToday && day == now.toLocalDate()) }
        .flatMap { day ->
            listOf(deadlineMin - REMINDER_MIN, deadlineMin).asSequence()
                .map { day.atTime(it / 60, it % 60).atZone(now.zone) }
        }
        .filter { it > now }
        .take(2)
        .toList()
