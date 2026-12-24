package com.shdbuilds.app.data

import kotlinx.serialization.Serializable
import java.util.UUID

fun newId(): String = UUID.randomUUID().toString()

enum class StatGroup(val label: String) { OFFENSE("Ofensivo"), DEFENSE("Defensivo"), UTILITY("Utilidade"), HANDLING("Manuseio") }

/** [gearMax] / [modMax]: rolagem máxima de referência (nível 40) em equipamento e em mod; 0 = não rola. */
enum class Stat(
    val label: String, val group: StatGroup, val gearMax: Double = 0.0, val modMax: Double = 0.0,
    val unit: String = "%", val coreMax: Double = 0.0,
) {
    WEAPON_DAMAGE("Dano de arma", StatGroup.OFFENSE, coreMax = 15.0),
    ARMOR("Armadura", StatGroup.DEFENSE, unit = "", coreMax = 170000.0),
    SKILL_TIER("Nível de habilidade", StatGroup.UTILITY, unit = "", coreMax = 1.0),
    CRIT_CHANCE("Chance crítica", StatGroup.OFFENSE, 6.0, 6.0),
    CRIT_DAMAGE("Dano crítico", StatGroup.OFFENSE, 12.0, 12.0),
    HEADSHOT("Dano de headshot", StatGroup.OFFENSE, 10.0, 10.0),
    DMG_TO_ARMOR("Dano à armadura", StatGroup.OFFENSE),
    DMG_TO_HEALTH("Dano à saúde", StatGroup.OFFENSE),
    DMG_OUT_OF_COVER("Dano a alvos fora de cobertura", StatGroup.OFFENSE),
    AR_DAMAGE("Dano de fuzil de assalto", StatGroup.OFFENSE),
    SMG_DAMAGE("Dano de submetralhadora", StatGroup.OFFENSE),
    LMG_DAMAGE("Dano de metralhadora leve", StatGroup.OFFENSE),
    RIFLE_DAMAGE("Dano de rifle", StatGroup.OFFENSE),
    MMR_DAMAGE("Dano de rifle de precisão", StatGroup.OFFENSE),
    SHOTGUN_DAMAGE("Dano de escopeta", StatGroup.OFFENSE),
    PISTOL_DAMAGE("Dano de pistola", StatGroup.OFFENSE),
    SIGNATURE_DAMAGE("Dano de arma especial", StatGroup.OFFENSE),
    TOTAL_ARMOR("Armadura total", StatGroup.DEFENSE),
    ARMOR_REGEN("Regeneração de armadura/s", StatGroup.DEFENSE, 4925.0, unit = ""),
    ARMOR_REGEN_PCT("Regeneração de armadura", StatGroup.DEFENSE),
    ARMOR_ON_KILL("Armadura por abate", StatGroup.DEFENSE, modMax = 18935.0, unit = ""),
    ARMOR_ON_KILL_PCT("Armadura por abate (%)", StatGroup.DEFENSE),
    HEALTH("Saúde", StatGroup.DEFENSE, 18935.0, unit = ""),
    HEALTH_PCT("Saúde (%)", StatGroup.DEFENSE),
    HEALTH_ON_KILL("Saúde por abate", StatGroup.DEFENSE),
    EXPLOSIVE_RES("Resistência a explosivos", StatGroup.DEFENSE, 10.0),
    HAZARD("Proteção contra perigos", StatGroup.DEFENSE, 10.0),
    PROT_ELITES("Proteção contra elites", StatGroup.DEFENSE, modMax = 13.0),
    INCOMING_REPAIRS("Reparos recebidos", StatGroup.DEFENSE, modMax = 20.0),
    PULSE_RES("Resistência a pulso", StatGroup.DEFENSE),
    DISRUPT_RES("Resistência a interrupção", StatGroup.DEFENSE),
    SHIELD_HEALTH("Saúde do escudo", StatGroup.DEFENSE),
    THREAT("Ameaça", StatGroup.DEFENSE),
    SKILL_DAMAGE("Dano de habilidade", StatGroup.UTILITY, 10.0),
    SKILL_HASTE("Aceleração de habilidade", StatGroup.UTILITY, 12.0, 12.0),
    REPAIR_SKILLS("Habilidades de reparo", StatGroup.UTILITY, 20.0, 20.0),
    SKILL_DURATION("Duração de habilidade", StatGroup.UTILITY, modMax = 10.0),
    SKILL_HEALTH("Saúde de habilidade", StatGroup.UTILITY),
    SKILL_EFFICIENCY("Eficiência de habilidade", StatGroup.UTILITY),
    STATUS_EFFECTS("Efeitos de estado", StatGroup.UTILITY, 10.0),
    EXPLOSIVE_DAMAGE("Dano explosivo", StatGroup.UTILITY),
    BURN_DAMAGE("Dano de queimadura", StatGroup.UTILITY),
    BURN_DURATION("Duração de queimadura", StatGroup.UTILITY),
    HANDLING("Manuseio de arma", StatGroup.HANDLING, 8.0),
    RATE_OF_FIRE("Cadência de tiro", StatGroup.HANDLING),
    MAGAZINE("Capacidade do carregador", StatGroup.HANDLING),
    RELOAD("Velocidade de recarga", StatGroup.HANDLING),
    ACCURACY("Precisão", StatGroup.HANDLING),
    STABILITY("Estabilidade", StatGroup.HANDLING),
    OPTIMAL_RANGE("Alcance ideal", StatGroup.HANDLING),
    SWAP_SPEED("Velocidade de troca", StatGroup.HANDLING),
    AMMO("Capacidade de munição", StatGroup.HANDLING);

    companion object {
        val core = entries.filter { it.coreMax > 0 }
        val gear = entries.filter { it.gearMax > 0 }
        val mod = entries.filter { it.modMax > 0 }
        val weaponMod = listOf(CRIT_CHANCE, CRIT_DAMAGE, HEADSHOT, WEAPON_DAMAGE, HANDLING, MAGAZINE, RATE_OF_FIRE, RELOAD, ACCURACY, STABILITY, OPTIMAL_RANGE)
    }
}

enum class WeaponClass(val label: String, val stat: Stat, val second: Stat?) {
    AR("Fuzil de assalto", Stat.AR_DAMAGE, Stat.DMG_TO_HEALTH),
    SMG("Submetralhadora", Stat.SMG_DAMAGE, Stat.CRIT_CHANCE),
    LMG("Metralhadora leve", Stat.LMG_DAMAGE, Stat.DMG_OUT_OF_COVER),
    RIFLE("Rifle", Stat.RIFLE_DAMAGE, Stat.CRIT_DAMAGE),
    MMR("Rifle de precisão", Stat.MMR_DAMAGE, Stat.HEADSHOT),
    SHOTGUN("Escopeta", Stat.SHOTGUN_DAMAGE, Stat.DMG_TO_ARMOR),
    PISTOL("Pistola", Stat.PISTOL_DAMAGE, null),
    SIGNATURE("Arma especial", Stat.SIGNATURE_DAMAGE, null),
}

enum class GearSlot(val label: String, val hasTalent: Boolean = false) {
    MASK("Máscara"), CHEST("Colete", true), HOLSTER("Coldre"),
    BACKPACK("Mochila", true), GLOVES("Luvas"), KNEEPADS("Joelheiras")
}

enum class WeaponSlot(val label: String) {
    PRIMARY("Primária"), SECONDARY("Secundária"), SIDEARM("Pistola"), SIGNATURE("Signature weapon");
    fun accepts(c: WeaponClass) = when (this) {
        SIDEARM -> c == WeaponClass.PISTOL
        SIGNATURE -> c == WeaponClass.SIGNATURE
        else -> c != WeaponClass.PISTOL && c != WeaponClass.SIGNATURE
    }
}

enum class Rarity(val label: String) { HIGH_END("Alta qualidade"), NAMED("Nomeado"), GEAR_SET("Conjunto"), EXOTIC("Exótico") }

enum class Role(val label: String) { DPS("DPS"), TANK("Tanque"), SKILL("Habilidade"), HEALER("Suporte"), HYBRID("Híbrido"), PVP("PvP") }

/** O app só guarda qual é o atributo; os valores vêm da rolagem máxima de [Stat]. */
@Serializable data class StatLine(val stat: Stat)

@Serializable data class ModEntry(val name: String = "", val line: StatLine)

@Serializable data class WeaponEntry(
    val name: String, val cls: WeaponClass, val rarity: Rarity = Rarity.HIGH_END, val attributes: List<StatLine> = emptyList(),
    val mods: List<ModEntry> = emptyList(), val talent: String = "", val notes: String = "", val prototype: Boolean = false,
)

/** [name] é a peça; [set], a marca ou o conjunto a que pertence. */
@Serializable data class GearEntry(
    val name: String, val set: String = "", val rarity: Rarity = Rarity.HIGH_END,
    val cores: List<StatLine> = emptyList(), val attributes: List<StatLine> = emptyList(),
    val mods: List<ModEntry> = emptyList(), val talent: String = "", val notes: String = "", val prototype: Boolean = false,
)

@Serializable data class SkillEntry(val platform: String, val variant: String, val mods: List<ModEntry> = emptyList(), val notes: String = "")

/** Nível do relógio SHD e pontos por atributo (0–50 em cada um dos 16). */
@Serializable data class ShdWatch(val level: Int = 0, val points: Map<Stat, Int> = emptyMap())

@Serializable data class Build(
    val id: String = newId(), val name: String, val role: Role = Role.DPS, val favorite: Boolean = false,
    val specialization: String = "",
    val weapons: Map<WeaponSlot, WeaponEntry> = emptyMap(),
    val gear: Map<GearSlot, GearEntry> = emptyMap(),
    val skills: Map<Int, SkillEntry> = emptyMap(),
    /** null = usa o relógio do perfil. */
    val shd: ShdWatch? = null,
    val notes: String = "", val updatedAt: Long = 0,
    /** De onde veio a build pronta copiada para o perfil. */
    val sourceName: String = "", val sourceUrl: String = "",
) {
    val prototype get() = weapons.values.any { it.prototype } || gear.values.any { it.prototype }
}

@Serializable data class Profile(
    val id: String = newId(), val name: String, val platform: String = "", val shd: ShdWatch = ShdWatch(),
    val builds: List<Build> = emptyList(),
)

@Serializable data class Store(
    val profiles: List<Profile> = emptyList(), val activeId: String = "",
    /** Fotos escolhidas pelo usuário (nome do item → arquivo em filesDir/images). */
    val images: Map<String, String> = emptyMap(),
) {
    val active: Profile? get() = profiles.find { it.id == activeId } ?: profiles.firstOrNull()
}

/** Build pronta de uma fonte pública, de assets/featured_builds.json. */
@Serializable data class Featured(
    val build: Build, val mode: String, val activities: List<String>, val prototype: Boolean, val partial: Boolean,
    val source: String, val author: String, val url: String, val date: String, val dateKind: String,
) {
    val dateBr get() = date.split('-').reversed().joinToString("/")
}
