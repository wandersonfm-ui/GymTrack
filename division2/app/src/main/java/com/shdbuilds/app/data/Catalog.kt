package com.shdbuilds.app.data

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable data class WeaponDef(
    val name: String, val cls: WeaponClass, val rarity: Rarity, val rpm: Double, val magazine: Double,
    val reload: Double, val damage: Double, val talent: String, val image: String,
)
@Serializable data class BonusDef(val pieces: Int, val stat: Stat, val value: Double)
@Serializable data class SetDef(
    val name: String, val gearSet: Boolean, val bonuses: List<BonusDef>, val talent: String,
    val backpackTalent: String, val chestTalent: String, val image: String,
) {
    fun talentFor(slot: GearSlot) = when (slot) { GearSlot.CHEST -> chestTalent; GearSlot.BACKPACK -> backpackTalent; else -> "" }
}
@Serializable data class ExoticGearDef(val name: String, val slot: GearSlot, val talent: String, val image: String)
@Serializable data class SkillDef(val platform: String, val name: String, val image: String)
@Serializable private data class CatalogFile(
    val weapons: List<WeaponDef>, val exoticGear: List<ExoticGearDef>, val sets: List<SetDef>, val skills: List<SkillDef>,
)
data class SpecDef(val name: String, val weapon: String)

/**
 * Catálogo de referência (sugestões), lido de assets/catalog.json, que é gerado por tools/build_catalog.py.
 * Tudo é editável no app, e itens fora da lista podem ser digitados.
 */
object Catalog {
    val specializations = listOf(
        SpecDef("Atirador de Elite (Sharpshooter)", "TAC-50 C"),
        SpecDef("Sobrevivencialista (Survivalist)", "Besta explosiva (Crossbow)"),
        SpecDef("Demolidor (Demolitionist)", "Lança-granadas M32A1"),
        SpecDef("Artilheiro (Gunner)", "Minigun M134"),
        SpecDef("Técnico (Technician)", "Lança-mísseis P-017"),
        SpecDef("Firewall", "Lança-chamas K8-JetStream"),
    )

    var weapons: List<WeaponDef> = emptyList(); private set
    var exoticGear: List<ExoticGearDef> = emptyList(); private set
    var skills: List<SkillDef> = emptyList(); private set
    var brands: List<SetDef> = emptyList(); private set
    var gearSets: List<SetDef> = emptyList(); private set
    var setByName: Map<String, SetDef> = emptyMap(); private set
    private var images: Map<String, String> = emptyMap()

    fun load(json: String) {
        val f = Json { ignoreUnknownKeys = true }.decodeFromString<CatalogFile>(json)
        weapons = f.weapons.sortedWith(compareBy({ it.cls }, { it.rarity }, { it.name }))
        exoticGear = f.exoticGear.sortedBy { it.name }
        skills = f.skills
        brands = f.sets.filter { !it.gearSet }.sortedBy { it.name }
        gearSets = f.sets.filter { it.gearSet }.sortedBy { it.name }
        setByName = f.sets.associateBy { it.name }
        images = (f.sets.map { it.name to it.image } + f.skills.map { skillKey(it.platform, it.name) to it.image } +
            f.exoticGear.map { it.name to it.image } + f.weapons.map { it.name to it.image }).filter { it.second.isNotEmpty() }.toMap()
    }

    fun skillKey(platform: String, variant: String) = "$variant $platform".trim()

    /** Endereço da imagem; a chave de equipamento é "nome#ESPAÇO". */
    fun imageUrl(key: String): String? = images[key.substringBefore('#')]

    val weaponTalents = ("Allegro,Behind You,Boomerang,Breadbasket,Brazen,Close & Personal,Extra,Eyeless,Fast Hands,Finisher,Flatline," +
        "First Blood,Frenzy,Future Perfect,Ignited,In Sync,Killer,Lucky Shot,Measured,Naked,Near Sighted,On Empty,Optimist,Outsider," +
        "Overflowing,Perpetuation,Preservation,Primer,Pummel,Ranger,Reformation,Rifleman,Sadist,Salvage,Spike,Steady Handed,Strained," +
        "Streamline,Sledgehammer,Thunder Strike,Unhinged,Unwavering,Vindictive").split(',').sorted()
    val chestTalents = ("Braced,Companion,Efficient,Entrench,Explosive Delivery,Focus,Glass Cannon,Gunslinger,Headhunter,Intimidate," +
        "Kinetic Momentum,Mad Bomber,Obliterate,Overwatch,Perpetuation,Protected Reload,Reassigned,Skilled,Spark,Spotter,Tag Team," +
        "Trauma,Unbreakable,Unstoppable Force,Vanguard").split(',')
    val backpackTalents = ("Adrenaline Rush,Bloodsucker,Calculated,Clutch,Combined Arms,Companion,Composure,Concussion,Creeping Death," +
        "Energize,Galvanize,Leadership,Opportunistic,Overclock,Protector,Safeguard,Shock and Awe,Tech Support,Unstoppable Force," +
        "Versatile,Vigilance,Wicked").split(',')
}
