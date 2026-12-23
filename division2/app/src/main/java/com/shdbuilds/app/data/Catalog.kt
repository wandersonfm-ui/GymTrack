package com.shdbuilds.app.data

data class WeaponDef(val name: String, val cls: WeaponClass, val rarity: Rarity, val rpm: Double, val magazine: Double, val talent: String)
data class SetDef(val name: String, val gearSet: Boolean, val bonuses: List<SetBonus>, val talent: String)
data class ExoticGearDef(val name: String, val slot: GearSlot, val talent: String)
data class SkillDef(val platform: String, val variants: List<String>)
data class SpecDef(val name: String, val weapon: String)

/**
 * Catálogo de referência (sugestões). Tudo é editável no app, e itens fora da lista podem ser digitados.
 * Formatos: arma = nome|classe|raridade|rpm|carregador|talento (0 = não informado);
 * conjunto = nome|peças:ATRIBUTO:valor,…|talento de 4 peças.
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

    val skills = listOf(
        SkillDef("Pulse", listOf("Scanner", "Remote", "Jammer", "Banshee", "Achilles")),
        SkillDef("Turret", listOf("Assault", "Incinerator", "Sniper", "Artillery")),
        SkillDef("Hive", listOf("Restorer", "Stinger", "Reviver", "Booster", "Artificer")),
        SkillDef("Chem Launcher", listOf("Firestarter", "Riot Foam", "Reinforcer", "Oxidizer")),
        SkillDef("Firefly", listOf("Blinder", "Burster", "Demolisher")),
        SkillDef("Seeker Mine", listOf("Explosive", "Airburst", "Mender", "Cluster")),
        SkillDef("Drone", listOf("Striker", "Defender", "Bombardier", "Fixer", "Tactician")),
        SkillDef("Shield", listOf("Bulwark", "Crusader", "Deflector", "Striker")),
        SkillDef("Trap", listOf("Shock", "Shrapnel", "Repair")),
        SkillDef("Decoy", listOf("Holographic Distraction")),
        SkillDef("Smart Cover", listOf("Precision", "Fortified")),
    )

    val weapons: List<WeaponDef> = WEAPONS.lines().filter { it.isNotBlank() }.map { row ->
        val c = row.trim().split('|')
        WeaponDef(c[0], WeaponClass.valueOf(c[1]), Rarity.valueOf(c[2]), c[3].toDouble(), c[4].toDouble(), c[5])
    } + specializations.map { WeaponDef(it.weapon, WeaponClass.SIGNATURE, Rarity.HIGH_END, 0.0, 0.0, "") }

    private fun sets(text: String, gearSet: Boolean) = text.lines().filter { it.isNotBlank() }.map { row ->
        val c = row.trim().split('|')
        SetDef(c[0], gearSet, c[1].split(',').filter { it.isNotBlank() }.map {
            val (n, s, v) = it.split(':'); SetBonus(n.toInt(), StatLine(Stat.valueOf(s), v.toDouble()))
        }, c.getOrElse(2) { "" })
    }
    val brands = sets(BRANDS, false)
    val gearSets = sets(GEAR_SETS, true)
    val setByName = (brands + gearSets).associateBy { it.name }

    val exoticGear = EXOTIC_GEAR.lines().filter { it.isNotBlank() }.map { row ->
        val c = row.trim().split('|'); ExoticGearDef(c[0], GearSlot.valueOf(c[1]), c[2])
    }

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
