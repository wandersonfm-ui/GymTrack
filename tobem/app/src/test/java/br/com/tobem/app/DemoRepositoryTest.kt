package br.com.tobem.app

import br.com.tobem.app.data.*
import java.time.Instant
import java.time.LocalDate
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DemoRepositoryTest {
    private var now = Instant.parse("2026-03-10T11:12:00Z") // 8h12 em São Paulo
    private val today = LocalDate.of(2026, 3, 10)
    private val maria = Person(name = "Maria", ownerName = "Ana", ownerPhone = "+5511999990000", timezone = "America/Sao_Paulo")

    private fun test(block: suspend (DemoRepository) -> Unit) = runTest {
        block(DemoRepository(TestScope(UnconfinedTestDispatcher(testScheduler)).backgroundScope) { now })
    }

    private suspend fun DemoRepository.pairMaria() {
        signInOwner()
        savePerson(maria)
        val code = createCode(people.value!!.single().person.id)
        signOut()
        redeem(code)
    }
    private fun DemoRepository.day() = people.value!!.single().on(today)

    @Test fun `codigo conecta o celular do idoso`() = test { r ->
        r.pairMaria()
        assertEquals(Session.Elder, r.session.value)
        assertTrue(r.people.value!!.single().person.paired)
    }

    @Test fun `codigo errado mostra o mesmo texto do servidor`() = test { r ->
        val e = runCatching { r.redeem("000000") }.exceptionOrNull()
        assertTrue(e is UserError)
        assertEquals("Código inválido. Peça um novo.", e!!.message)
    }

    @Test fun `toque sem internet fica pendente e depois e enviado`() = test { r ->
        r.pairMaria()
        r.online.value = false
        r.checkIn()
        assertEquals(SendState.PENDING, r.day().send)
        r.online.value = true
        assertEquals(SendState.SENT, r.day().send)
    }

    @Test fun `segundo toque no dia nao muda a hora`() = test { r ->
        r.pairMaria()
        r.checkIn()
        val first = r.day().checkedInAt
        now = now.plusSeconds(3600)
        r.checkIn()
        assertEquals(first, r.day().checkedInAt)
    }

    @Test fun `pausa e retomada`() = test { r ->
        r.signInOwner()
        r.savePerson(maria)
        val id = r.people.value!!.single().person.id
        r.pause(id, today.plusDays(3))
        assertEquals(today.plusDays(3), r.people.value!!.single().person.pausedUntil)
        r.pause(id, null)
        assertNull(r.people.value!!.single().person.pausedUntil)
    }
}
