package com.shdbuilds.app.data

/** Relógio SHD: 4 categorias × 4 atributos × 50 pontos; o bônus cresce linearmente até o máximo. */
object Watch {
    const val MAX_POINTS = 50
    val maxBonus: Map<Stat, Double> = linkedMapOf(
        Stat.WEAPON_DAMAGE to 10.0, Stat.CRIT_CHANCE to 10.0, Stat.CRIT_DAMAGE to 20.0, Stat.HEADSHOT to 20.0,
        Stat.TOTAL_ARMOR to 10.0, Stat.HEALTH_PCT to 10.0, Stat.EXPLOSIVE_RES to 10.0, Stat.HAZARD to 10.0,
        Stat.SKILL_HEALTH to 10.0, Stat.SKILL_DAMAGE to 10.0, Stat.REPAIR_SKILLS to 10.0, Stat.SKILL_HASTE to 10.0,
        Stat.ACCURACY to 10.0, Stat.STABILITY to 10.0, Stat.RELOAD to 10.0, Stat.AMMO to 20.0,
    )
    val categories: Map<StatGroup, List<Stat>> = maxBonus.keys.groupBy { it.group }
    fun bonus(stat: Stat, points: Int) = (maxBonus[stat] ?: 0.0) * points.coerceIn(0, MAX_POINTS) / MAX_POINTS
    val allMaxed: Map<Stat, Int> = maxBonus.keys.associateWith { MAX_POINTS }
}

data class SetCount(val set: String, val pieces: Int, val bonuses: List<BonusDef>)

data class BuildStats(val totals: Map<Stat, Double>, val cores: Map<Stat, Int>, val sets: List<SetCount>) {
    operator fun get(s: Stat) = totals[s] ?: 0.0
    val skillTier get() = this[Stat.SKILL_TIER].toInt().coerceIn(0, Calc.MAX_TIER)
}

object Calc {
    const val MAX_TIER = 6

    /** Totais com todos os atributos na rolagem máxima. Talentos, armas e aprimoramentos de Protótipo ficam de fora. */
    fun stats(build: Build, shd: ShdWatch): BuildStats {
        val t = HashMap<Stat, Double>()
        fun add(s: Stat, v: Double) { if (v > 0) t.merge(s, v, Double::plus) }
        build.gear.values.forEach { g ->
            g.cores.forEach { add(it.stat, it.stat.coreMax) }
            g.attributes.forEach { add(it.stat, it.stat.gearMax) }
            g.mods.forEach { add(it.line.stat, it.line.stat.modMax) }
        }
        (build.shd ?: shd).points.forEach { (s, p) -> add(s, Watch.bonus(s, p)) }
        val sets = build.gear.values.filter { it.set.isNotBlank() }.groupingBy { it.set }.eachCount()
            .map { (name, n) -> SetCount(name, n, Catalog.setByName[name]?.bonuses.orEmpty().sortedBy { it.pieces }) }
            .sortedByDescending { it.pieces }
        sets.forEach { s -> s.bonuses.filter { it.pieces <= s.pieces }.forEach { add(it.stat, it.value) } }
        // O Técnico dá +1 nível de habilidade.
        if ("Technician" in build.specialization) add(Stat.SKILL_TIER, 1.0)
        return BuildStats(t, build.gear.values.flatMap { it.cores }.groupingBy { it.stat }.eachCount(), sets)
    }
}
