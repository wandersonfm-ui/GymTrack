package br.com.tobem.app

import br.com.tobem.app.data.*
import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Test

class PersonMappingTest {
    private val p = Person("p1", "Maria", "Ana", "+5511999990000", "America/Sao_Paulo", 600, null,
        listOf(Contact("Beto", "+5511999990001", true)), paired = true)

    @Test fun `cadastro novo leva so os campos aceitos pelas regras`() = assertEquals(
        setOf("name", "ownerUid", "ownerName", "ownerPhone", "timezone", "deadlineMin", "contacts"),
        newPersonFields(p, "filho").keys)

    @Test fun `editar o nome nao mexe no horario`() =
        assertEquals(mapOf("name" to "Mãe"), changedFields(p, p.copy(name = "Mãe")))

    @Test fun `mudar o horario registra a hora da mudanca`() {
        val f = changedFields(p, p.copy(deadlineMin = 660))
        assertEquals(setOf("deadlineMin", "scheduleChangedAt"), f.keys)
        assertEquals(660, f["deadlineMin"])
    }

    @Test fun `nada mudou, nada a enviar`() = assertTrue(changedFields(p, p).isEmpty())

    @Test fun `le o cadastro gravado`() {
        val data = newPersonFields(p, "filho") + mapOf("deadlineMin" to 600L, "elderUid" to "m", "pausedUntil" to "2026-03-20")
        assertEquals(p.copy(pausedUntil = LocalDate.of(2026, 3, 20)), personFrom("p1", data))
    }
}
