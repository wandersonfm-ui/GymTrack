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

data class SetCount(val set: String, val pieces: Int, val bonuses: List<SetBonus>)

data class BuildStats(val totals: Map<Stat, Double>, val armor: Double, val skillTier: Int, val sets: List<SetCount>) {
    operator fun get(s: Stat) = totals[s] ?: 0.0
}

data class WeaponStats(
    val bodyShot: Double, val critShot: Double, val headCritShot: Double, val dps: Double,
    val critChance: Double, val critDamage: Double, val headshot: Double, val rpm: Double, val magazine: Double,
)

object Calc {
    const val CRIT_CAP = 60.0
    const val BASE_CRIT_DAMAGE = 25.0
    const val MAX_TIER = 6

    fun bonusesOf(set: String, store: Store): List<SetBonus> = store.setOverrides[set] ?: Catalog.setByName[set]?.bonuses.orEmpty().map { SetBonus(it.pieces, StatLine(it.stat, it.value)) }

    fun stats(build: Build, profile: Profile, store: Store): BuildStats {
        val t = HashMap<Stat, Double>()
        fun add(l: StatLine) { t.merge(l.stat, l.value, Double::plus) }
        build.gear.values.forEach { g -> g.cores.forEach(::add); g.attributes.forEach(::add); g.mods.forEach { add(it.line) } }
        build.extras.forEach { add(it.line) }
        (build.shd ?: profile.shd).points.forEach { (s, p) -> add(StatLine(s, Watch.bonus(s, p))) }
        val sets = build.gear.values.filter { it.set.isNotBlank() }.groupingBy { it.set }.eachCount()
            .map { (name, n) -> SetCount(name, n, bonusesOf(name, store).sortedBy { it.pieces }) }
            .sortedByDescending { it.pieces }
        sets.forEach { s -> s.bonuses.filter { it.pieces <= s.pieces }.forEach { add(it.line) } }
        val flat = build.gear.values.sumOf { it.armor } + (t[Stat.ARMOR] ?: 0.0)
        return BuildStats(t, flat * (1 + (t[Stat.TOTAL_ARMOR] ?: 0.0) / 100),
            (t[Stat.SKILL_TIER] ?: 0.0).toInt().coerceIn(0, MAX_TIER), sets)
    }

    /**
     * Estimativa: dano informado × (1 + dano de arma + dano da classe) × críticos.
     * Não considera talentos, amplificações nem dano à armadura/saúde, que dependem da situação.
     */
    fun weapon(w: WeaponEntry, b: BuildStats): WeaponStats {
        val own = HashMap<Stat, Double>()
        w.attributes.forEach { own.merge(it.stat, it.value, Double::plus) }
        w.mods.forEach { own.merge(it.line.stat, it.line.value, Double::plus) }
        fun sum(s: Stat) = b[s] + (own[s] ?: 0.0)
        val chc = sum(Stat.CRIT_CHANCE).coerceIn(0.0, CRIT_CAP)
        val chd = BASE_CRIT_DAMAGE + sum(Stat.CRIT_DAMAGE)
        val hsd = sum(Stat.HEADSHOT)
        val body = w.damage * (1 + (sum(Stat.WEAPON_DAMAGE) + sum(w.cls.stat)) / 100)
        val rpm = w.rpm * (1 + sum(Stat.RATE_OF_FIRE) / 100)
        return WeaponStats(
            bodyShot = body, critShot = body * (1 + chd / 100), headCritShot = body * (1 + (chd + hsd) / 100),
            dps = body * (1 + chc / 100 * chd / 100) * rpm / 60,
            critChance = chc, critDamage = chd, headshot = hsd, rpm = rpm,
            magazine = w.magazine * (1 + sum(Stat.MAGAZINE) / 100),
        )
    }
}
