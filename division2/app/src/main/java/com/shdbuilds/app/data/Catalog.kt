package com.shdbuilds.app.data

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable data class WeaponDef(
    val name: String, val cls: WeaponClass, val rarity: Rarity, val rpm: Double, val magazine: Double,
    val reload: Double, val damage: Double, val talent: String, val image: String, val talentText: String = "",
)
@Serializable data class BonusDef(val pieces: Int, val stat: Stat, val value: Double)
@Serializable data class SetDef(
    val name: String, val gearSet: Boolean, val bonuses: List<BonusDef>, val talent: String,
    val backpackTalent: String, val chestTalent: String, val image: String,
    val talentText: String = "", val backpackText: String = "", val chestText: String = "",
) {
    fun talentFor(slot: GearSlot) = when (slot) { GearSlot.CHEST -> chestTalent; GearSlot.BACKPACK -> backpackTalent; else -> "" }
}
@Serializable data class ExoticGearDef(val name: String, val slot: GearSlot, val talent: String, val image: String, val talentText: String = "")
@Serializable data class GearDef(
    val name: String, val slot: GearSlot, val set: String, val rarity: Rarity, val talent: String, val talentText: String,
    val attribute: String, val image: String,
)
@Serializable data class TalentDef(val name: String, val kind: String, val text: String)
@Serializable data class SkillDef(val platform: String, val name: String, val image: String)
@Serializable private data class CatalogFile(
    val weapons: List<WeaponDef>, val exoticGear: List<ExoticGearDef>, val sets: List<SetDef>, val skills: List<SkillDef>,
    val gear: List<GearDef>, val talents: List<TalentDef>, val aliases: Map<String, String> = emptyMap(),
)
data class SpecDef(val name: String, val weapon: String)

/**
 * Catálogo de referência (sugestões), lido de assets/catalog.json, que é gerado por tools/build_catalog.py.
 * Itens fora da lista podem ser digitados no app.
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
    var gear: List<GearDef> = emptyList(); private set
    var talents: List<TalentDef> = emptyList(); private set
    var featured: List<Featured> = emptyList(); private set
    var setByName: Map<String, SetDef> = emptyMap(); private set
    private var images: Map<String, String> = emptyMap()
    private var emblems: Set<String> = emptySet()

    private val parser = Json { ignoreUnknownKeys = true }

    fun loadFeatured(json: String) { featured = parser.decodeFromString<List<Featured>>(json).sortedWith(compareByDescending<Featured> { !it.partial }.thenByDescending { it.date }) }

    fun load(json: String) {
        val f = parser.decodeFromString<CatalogFile>(json)
        weapons = f.weapons.sortedWith(compareBy({ it.cls }, { it.rarity }, { it.name }))
        exoticGear = f.exoticGear.sortedBy { it.name }
        skills = f.skills
        brands = f.sets.filter { !it.gearSet }.sortedBy { it.name }
        gearSets = f.sets.filter { it.gearSet }.sortedBy { it.name }
        setByName = f.sets.associateBy { it.name }
        gear = f.gear.sortedWith(compareBy({ it.slot }, { it.name }))
        talents = f.talents.sortedBy { it.name }
        val own = f.sets.map { it.name to it.image } + f.skills.map { skillKey(it.platform, it.name) to it.image } +
            f.exoticGear.map { it.name to it.image } + f.weapons.map { it.name to it.image }
        val pictures = own.filter { it.second.isNotEmpty() }.toMap()
        emblems = f.sets.map { it.image }.filter { it.isNotEmpty() }.toSet()
        images = pictures +
            // Peça sem foto própria mostra o emblema da marca ou do conjunto.
            f.gear.mapNotNull { g -> g.image.ifEmpty { pictures[g.set] }?.let { "${g.name}#${g.slot}" to it } } +
            // Nomes genéricos da versão 1.0 (P416) apontam para a variante equivalente.
            f.aliases.mapNotNull { (old, new) -> pictures[new]?.let { old to it } }
    }

    fun skillKey(platform: String, variant: String) = if (variant == platform) platform else "$variant $platform".trim()

    /** Endereço da imagem; a chave de equipamento é "nome#ESPAÇO". */
    fun imageUrl(key: String): String? = images[key] ?: images[key.substringBefore('#')]

    /** A imagem é o emblema da marca ou do conjunto, não a foto da peça. */
    fun isEmblem(key: String) = imageUrl(key) in emblems

    fun talentNames(kind: String) = talents.filter { it.kind == kind }.map { it.name.replace(Regex(" \\((Chest|Backpack)\\)$"), "") }

    private fun generic(name: String, kind: String): String {
        val n = name.replace("Perfectly ", "Perfect ")
        return talents.firstOrNull { it.kind == kind && it.name.replace(Regex(" \\((Chest|Backpack)\\)$"), "").equals(n, true) }?.text.orEmpty()
    }
    fun talentText(w: WeaponEntry) = weapons.find { it.name == w.name && it.talent == w.talent }?.talentText.orEmpty().ifEmpty { generic(w.talent, "WEAPON") }
    fun talentText(g: GearEntry, slot: GearSlot): String {
        if (g.talent.isBlank()) return ""
        exoticGear.find { it.name == g.name && it.talent == g.talent }?.let { return it.talentText }
        setByName[g.set]?.let { s ->
            if (slot == GearSlot.CHEST && g.talent == s.chestTalent) return s.chestText
            if (slot == GearSlot.BACKPACK && g.talent == s.backpackTalent) return s.backpackText
        }
        return gear.find { it.name == g.name && it.slot == slot && it.talent == g.talent }?.talentText.orEmpty()
            .ifEmpty { generic(g.talent, if (slot == GearSlot.CHEST) "CHEST" else "BACKPACK") }
    }
}
