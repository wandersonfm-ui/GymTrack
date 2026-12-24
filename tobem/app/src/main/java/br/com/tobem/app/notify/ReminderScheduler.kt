package br.com.tobem.app.notify

import android.app.AlarmManager
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.content.edit
import br.com.tobem.app.data.PersonState
import br.com.tobem.app.data.REMINDER_MIN
import br.com.tobem.app.data.nextReminders
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

fun reminderText(name: String, hour: Int) = (if (hour < 12) "Bom dia" else "Olá") + ", $name! Toque em TÔ BEM."

/** Lembretes do idoso. Guarda no aparelho o que precisa para funcionar com o app fechado e sem internet. */
object ReminderScheduler {
    private class Plan(val name: String, val zone: ZoneId, val deadlineMin: Int, val pausedUntil: LocalDate?, val checkedInDay: LocalDate?) {
        fun silentOn(day: LocalDate) = checkedInDay == day || (pausedUntil != null && day <= pausedUntil)
    }

    private fun prefs(context: Context) = context.getSharedPreferences("lembretes", Context.MODE_PRIVATE)

    private fun load(context: Context): Plan? = with(prefs(context)) {
        Plan(
            getString("name", null) ?: return null,
            ZoneId.of(getString("zone", null) ?: return null),
            getInt("deadline", 0),
            getString("pausedUntil", null)?.let(LocalDate::parse),
            getString("checkedInDay", null)?.let(LocalDate::parse),
        )
    }

    fun now(context: Context): ZonedDateTime = ZonedDateTime.now(load(context)?.zone ?: ZoneId.systemDefault())

    fun reschedule(context: Context, state: PersonState, now: ZonedDateTime = ZonedDateTime.now(state.person.zone)) {
        val p = state.person
        val today = now.toLocalDate()
        val checkedIn = state.on(today).checkedInAt != null
        prefs(context).edit {
            putString("name", p.name)
            putString("zone", p.timezone)
            putInt("deadline", p.deadlineMin)
            putString("pausedUntil", p.pausedUntil?.toString())
            putString("checkedInDay", if (checkedIn) today.toString() else null)
        }
        if (checkedIn) context.getSystemService(NotificationManager::class.java).cancel(REMINDER_ID)
        schedule(context, now)
    }

    fun cancel(context: Context) {
        prefs(context).edit { clear() }
        setAlarms(context, emptyList())
    }

    /** Mostra o lembrete, se ainda fizer sentido, e agenda os próximos. */
    fun remind(context: Context, now: ZonedDateTime = now(context)) {
        val plan = load(context) ?: return
        if (!plan.silentOn(now.toLocalDate())) {
            showNotification(context, CHANNEL_REMINDERS, REMINDER_ID, reminderText(plan.name, now.hour))
        }
        schedule(context, now)
    }

    /** O celular pode ter ficado desligado na hora do lembrete: nesse caso, lembra agora. */
    fun afterBoot(context: Context, now: ZonedDateTime = now(context)) {
        val plan = load(context) ?: return
        if (now.hour * 60 + now.minute >= plan.deadlineMin - REMINDER_MIN) remind(context, now) else schedule(context, now)
    }

    fun schedule(context: Context, now: ZonedDateTime = now(context)) {
        val plan = load(context) ?: return
        setAlarms(context, nextReminders(now, plan.deadlineMin, plan.checkedInDay == now.toLocalDate(), plan.pausedUntil))
    }

    private fun setAlarms(context: Context, times: List<ZonedDateTime>) {
        val alarms = context.getSystemService(AlarmManager::class.java)
        for (i in 0..1) {
            val intent = PendingIntent.getBroadcast(context, i, Intent(context, ReminderReceiver::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            alarms.cancel(intent)
            val at = times.getOrNull(i)?.toInstant()?.toEpochMilli() ?: continue
            // O alarme comum pode atrasar até uma hora, e o lembrete chegaria junto com o aviso à família.
            if (Build.VERSION.SDK_INT < 31 || alarms.canScheduleExactAlarms()) {
                alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, intent)
            } else alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, intent)
        }
    }
}
