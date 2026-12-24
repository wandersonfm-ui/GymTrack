package br.com.tobem.app.data

import com.google.firebase.firestore.FieldValue
import java.time.LocalDate

/** Conversão entre Person e o documento people/{id}. Os nomes seguem firestore.rules. */

private fun fields(p: Person): Map<String, Any> = mapOf(
    "name" to p.name,
    "ownerName" to p.ownerName,
    "ownerPhone" to p.ownerPhone,
    "timezone" to p.timezone,
    "deadlineMin" to p.deadlineMin,
    "contacts" to p.contacts.map { mapOf("name" to it.name, "phone" to it.phone, "consent" to it.consent) },
)

fun newPersonFields(p: Person, ownerUid: String): Map<String, Any> = fields(p) + ("ownerUid" to ownerUid)

fun changedFields(old: Person, new: Person): Map<String, Any> {
    val before = fields(old)
    val changed = fields(new).filter { (key, value) -> before[key] != value }
    return if ("deadlineMin" in changed) changed + scheduleChanged() else changed
}

fun pauseFields(until: LocalDate?): Map<String, Any> =
    mapOf("pausedUntil" to (until?.toString() ?: FieldValue.delete())) + scheduleChanged()

/** O servidor dá uma hora de folga depois da mudança, para não avisar a família na mesma hora. */
private fun scheduleChanged() = mapOf("scheduleChangedAt" to FieldValue.serverTimestamp())

fun personFrom(id: String, d: Map<String, Any?>) = Person(
    id = id,
    name = d["name"] as? String ?: "",
    ownerName = d["ownerName"] as? String ?: "",
    ownerPhone = d["ownerPhone"] as? String ?: "",
    timezone = d["timezone"] as? String ?: defaultTimezone(),
    deadlineMin = (d["deadlineMin"] as? Number)?.toInt() ?: DEFAULT_DEADLINE,
    pausedUntil = (d["pausedUntil"] as? String)?.let(LocalDate::parse),
    contacts = (d["contacts"] as? List<*>).orEmpty().filterIsInstance<Map<*, *>>().map {
        Contact(it["name"] as? String ?: "", it["phone"] as? String ?: "", it["consent"] == true)
    },
    paired = d["elderUid"] != null,
)
