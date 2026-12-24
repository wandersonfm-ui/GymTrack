package br.com.tobem.app

import android.app.AlarmManager
import android.app.Application
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import androidx.work.NetworkType
import androidx.work.WorkManager
import androidx.work.testing.WorkManagerTestInitHelper
import br.com.tobem.app.data.*
import br.com.tobem.app.notify.*
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class ReminderTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val today = LocalDate.of(2026, 3, 10)
    private val maria = Person("p1", "Maria", "Ana", "+5511999990000", "America/Sao_Paulo", 600, paired = true)
    private fun at(h: Int, m: Int = 0, day: LocalDate = today): ZonedDateTime = day.atTime(h, m).atZone(ZoneId.of("America/Sao_Paulo"))
    private val tapped = mapOf(today to DayState(at(8).toInstant(), SendState.PENDING))

    private val alarms get() = shadowOf(context.getSystemService(AlarmManager::class.java)).scheduledAlarms.map { it.triggerAtMs }.sorted()
    private val notes get() = shadowOf(context.getSystemService(NotificationManager::class.java)).allNotifications
    private fun ms(vararg t: ZonedDateTime) = t.map { it.toInstant().toEpochMilli() }

    @Before fun channels() {
        createChannels(context)
        shadowOf(context as Application).grantPermissions("android.permission.POST_NOTIFICATIONS")
    }

    @Test fun `agenda os dois lembretes de hoje`() {
        ReminderScheduler.reschedule(context, PersonState(maria), at(8))
        assertEquals(ms(at(9), at(10)), alarms)
    }

    @Test fun `os lembretes sao exatos, para nao chegarem junto com o aviso da familia`() {
        org.robolectric.shadows.ShadowAlarmManager.setCanScheduleExactAlarms(true)
        ReminderScheduler.reschedule(context, PersonState(maria), at(8))
        val all = shadowOf(context.getSystemService(AlarmManager::class.java)).scheduledAlarms
        assertEquals(listOf(0L, 0L), all.map { it.windowLengthMs })
    }

    @Test fun `envio que falha tenta de novo logo`() {
        val spec = FlushWorker.request().workSpec
        assertEquals(androidx.work.BackoffPolicy.LINEAR, spec.backoffPolicy)
        assertEquals(30_000L, spec.backoffDelayDuration)
    }

    @Test fun `tocar cancela os lembretes de hoje`() {
        ReminderScheduler.reschedule(context, PersonState(maria), at(8))
        ReminderScheduler.reschedule(context, PersonState(maria, tapped), at(8, 1))
        assertEquals(ms(at(9, day = today.plusDays(1)), at(10, day = today.plusDays(1))), alarms)
    }

    @Test fun `mudar o limite troca os lembretes`() {
        ReminderScheduler.reschedule(context, PersonState(maria), at(8))
        ReminderScheduler.reschedule(context, PersonState(maria.copy(deadlineMin = 720)), at(8))
        assertEquals(ms(at(11), at(12)), alarms)
    }

    @Test fun `o lembrete aparece e agenda o proximo`() {
        ReminderScheduler.reschedule(context, PersonState(maria), at(8))
        ReminderScheduler.remind(context, at(9))
        assertEquals("Bom dia, Maria! Toque em TÔ BEM.", notes.single().extras.getString("android.text"))
        assertEquals(ms(at(10), at(9, day = today.plusDays(1))), alarms)
    }

    @Test fun `de tarde o texto muda`() {
        assertEquals("Olá, Maria! Toque em TÔ BEM.", reminderText("Maria", 12))
        assertEquals("Bom dia, Maria! Toque em TÔ BEM.", reminderText("Maria", 11))
    }

    @Test fun `quem ja tocou nao recebe lembrete, mesmo com alarme atrasado`() {
        ReminderScheduler.reschedule(context, PersonState(maria, tapped), at(8))
        ReminderScheduler.remind(context, at(9))
        assertTrue(notes.isEmpty())
    }

    @Test fun `tocar apaga o lembrete da tela`() {
        ReminderScheduler.reschedule(context, PersonState(maria), at(8))
        ReminderScheduler.remind(context, at(9))
        ReminderScheduler.reschedule(context, PersonState(maria, tapped), at(9, 1))
        assertTrue(notes.isEmpty())
    }

    @Test fun `reiniciar o celular agenda de novo`() {
        ReminderScheduler.reschedule(context, PersonState(maria), at(8))
        val manager = shadowOf(context.getSystemService(AlarmManager::class.java))
        manager.scheduledAlarms.toList().forEach { manager.scheduledAlarms.remove(it) }
        ReminderScheduler.afterBoot(context, at(8, 30))
        assertEquals(ms(at(9), at(10)), alarms)
        assertTrue(notes.isEmpty())
    }

    @Test fun `ligar o celular depois do horario lembra na hora`() {
        ReminderScheduler.reschedule(context, PersonState(maria), at(8))
        ReminderScheduler.afterBoot(context, at(10, 15))
        assertEquals(1, notes.size)
    }

    @Test fun `ligar o celular na pausa nao lembra`() {
        ReminderScheduler.reschedule(context, PersonState(maria.copy(pausedUntil = today)), at(8))
        ReminderScheduler.afterBoot(context, at(10, 15))
        assertTrue(notes.isEmpty())
    }

    @Test fun `aparelho sem idoso conectado nao agenda nada`() {
        ReminderScheduler.reschedule(context, PersonState(maria), at(8))
        ReminderScheduler.cancel(context)
        BootReceiver().onReceive(context, Intent(Intent.ACTION_BOOT_COMPLETED))
        assertTrue(alarms.isEmpty())
    }

    @Test fun `toque guardado espera a internet mesmo com o app fechado`() {
        WorkManagerTestInitHelper.initializeTestWorkManager(context)
        FlushWorker.enqueue(context)
        val work = WorkManager.getInstance(context).getWorkInfosForUniqueWork(FlushWorker.NAME).get().single()
        assertEquals(NetworkType.CONNECTED, work.constraints.requiredNetworkType)
    }
}
