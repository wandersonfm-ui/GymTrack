package com.gymtrack.app

import androidx.test.core.app.ApplicationProvider
import com.gymtrack.app.data.*
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [32])
class TrainingTest {
    private val repo by lazy { Repository(ApplicationProvider.getApplicationContext(), prefsName = "train_test") }

    @Test fun libraryUsesOnlyCatalogExercises() {
        val all = Library.workouts + Library.programs.flatMap { it.days }
        assertTrue(all.size > 30)
        all.forEach { w ->
            assertTrue("${w.id} sem passos", w.steps.isNotEmpty())
            w.steps.forEach { s -> assertNotNull("${w.id}: código ${s.code} não existe", repo.exercise(s.code)) }
            if (w.place == Place.CASA) w.steps.forEach { s ->
                assertTrue("${w.id}: ${s.code} não é exercício de casa", repo.exercise(s.code)!!.home)
            }
            assertNotNull(Library.workout(w.id))
        }
        Library.programs.forEach { p -> assertEquals(p.id, p.weeks * p.daysPerWeek, p.days.size) }
        Library.categories.forEach { c -> assertTrue(c.tag, Library.inCategory(c).isNotEmpty()) }
        assertTrue(repo.exercises.count { it.home } >= 50)
    }

    @Test fun programsProgressWeekToWeek() {
        val p = Library.program("perda_casa")!!
        val w1 = p.days.first().estimatedSec
        val wLast = p.days[(p.weeks - 1) * p.daysPerWeek].estimatedSec
        assertTrue("última semana ($wLast) deveria ser mais longa que a primeira ($w1)", wLast > w1)
    }

    @Test fun engineRunsTimedCircuit() {
        val w = Workout("t", "Teste", "", Place.CASA, emptySet(),
            listOf(Step("CS-01", seconds = 5), Step("CS-11", seconds = 4, sets = 2)), rounds = 2, restSec = 3)
        val e = PlayerEngine(w, prepareSec = 2)
        assertTrue(e.phase is Phase.Prepare)
        assertEquals(4, e.segments) // 2 rodadas × 2 exercícios
        var guard = 0
        while (!e.finished && guard++ < 1000) e.tick()
        assertTrue(e.finished)
        // 2 preparo + 2×(5+4+4) trabalho + 5 descansos × 3
        assertEquals(2 + 26 + 15, e.elapsed)
        assertEquals(26, e.activeSec)
        assertTrue(e.kcal(70f) > 0)
    }

    @Test fun engineRepsNeedManualAdvanceAndSkip() {
        val w = Workout("r", "Reps", "", Place.ACADEMIA, emptySet(),
            listOf(Step("PEI-01", sets = 2, reps = 10), Step("CS-01", seconds = 10)), restSec = 30)
        val e = PlayerEngine(w, prepareSec = 3)
        e.skipRest()
        assertTrue(e.phase is Phase.Work)
        repeat(50) { e.tick() }
        assertTrue("séries por repetição só avançam ao tocar", e.phase is Phase.Work)
        e.next()
        assertTrue(e.phase is Phase.Rest)
        val r = e.remaining; e.addRest(20); assertEquals(r + 20, e.remaining)
        e.skipRest()
        assertEquals(2, (e.phase as Phase.Work).set)
        e.previous(); assertEquals(1, (e.phase as Phase.Work).set)
    }
}
