package br.com.tobem.app

import br.com.tobem.app.data.*
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Assert.*
import org.junit.Test

class ScheduleTest {
    private val today = LocalDate.of(2026, 3, 10)
    private fun at(day: LocalDate, h: Int, m: Int = 0): ZonedDateTime = day.atTime(h, m).atZone(ZoneId.of("America/Sao_Paulo"))
    private fun next(h: Int, m: Int = 0, checked: Boolean = false, paused: LocalDate? = null) =
        nextReminders(at(today, h, m), 600, checked, paused)

    @Test fun `antes do primeiro lembrete, os dois de hoje`() =
        assertEquals(listOf(at(today, 9), at(today, 10)), next(8))

    @Test fun `entre os dois, o limite de hoje e o primeiro de amanha`() =
        assertEquals(listOf(at(today, 10), at(today.plusDays(1), 9)), next(9, 30))

    @Test fun `depois de tocar, so amanha`() =
        assertEquals(listOf(at(today.plusDays(1), 9), at(today.plusDays(1), 10)), next(8, checked = true))

    @Test fun `na pausa, so depois do ultimo dia`() =
        assertEquals(listOf(at(today.plusDays(2), 9), at(today.plusDays(2), 10)), next(8, paused = today.plusDays(1)))

    @Test fun `lembrete que acabou de tocar nao se repete`() =
        assertEquals(at(today, 10), next(9).first())

    @Test fun `telefone brasileiro ganha o codigo do pais`() {
        assertEquals("+5511999990000", normalizePhone("(11) 99999-0000"))
        assertEquals("+551133330000", normalizePhone("11 3333-0000"))
        assertEquals("+5511999990000", normalizePhone("+55 11 99999-0000"))
        assertEquals("+5511999990000", normalizePhone("011 99999-0000"))
        assertEquals("+351912345678", normalizePhone("+351 912 345 678"))
    }

    @Test fun `telefone sem DDD ou vazio e recusado`() {
        for (bad in listOf("", "99999-0000", "abc", "+12")) assertNull(bad, normalizePhone(bad))
    }

    @Test fun `fuso do aparelho so vale se o servidor aceitar`() {
        assertEquals("America/Manaus", defaultTimezone("America/Manaus"))
        assertEquals("America/Sao_Paulo", defaultTimezone("GMT-03:00"))
    }
}
