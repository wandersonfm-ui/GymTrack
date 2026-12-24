package com.shdbuilds.app

import com.shdbuilds.app.data.*
import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Test
import java.io.File
import java.time.LocalDate

class CalcTest {
    init {
        Catalog.load(File("src/main/assets/catalog.json").readText())
        Catalog.loadFeatured(File("src/main/assets/featured_builds.json").readText())
    }

    @Test fun somaNaRolagemMaxima() {
        val set = Catalog.brands.first { b -> b.bonuses.any { it.pieces == 1 && it.value > 0 } }
        val one = set.bonuses.first { it.pieces == 1 }; val three = set.bonuses.first { it.pieces == 3 }
        fun piece(vararg c: Stat) = GearEntry(set.name, set.name, cores = c.map(::StatLine), attributes = listOf(StatLine(Stat.HAZARD)))
        val s = Calc.stats(Build(name = "x", gear = mapOf(GearSlot.MASK to piece(Stat.WEAPON_DAMAGE), GearSlot.GLOVES to piece(Stat.ARMOR, Stat.WEAPON_DAMAGE))), ShdWatch())
        assertEquals(mapOf(Stat.WEAPON_DAMAGE to 2, Stat.ARMOR to 1), s.cores)
        assertEquals(2 * Stat.WEAPON_DAMAGE.coreMax + (if (one.stat == Stat.WEAPON_DAMAGE) one.value else 0.0), s[Stat.WEAPON_DAMAGE], 1e-9)
        assertTrue(s[one.stat] >= one.value)
        if (three.stat !in listOf(one.stat, Stat.HAZARD, Stat.WEAPON_DAMAGE, Stat.ARMOR) && set.bonuses.none { it.pieces == 2 && it.stat == three.stat }) assertEquals("bônus de 3 peças não vale com 2", 0.0, s[three.stat], 0.0)
    }

    @Test fun relogioDaBuildSubstituiODoPerfil() {
        val full = ShdWatch(1000, Watch.allMaxed)
        assertTrue(Calc.stats(Build(name = "x"), full)[Stat.WEAPON_DAMAGE] > 0)
        assertEquals(0.0, Calc.stats(Build(name = "x", shd = ShdWatch(3)), full)[Stat.WEAPON_DAMAGE], 0.0)
    }

    @Test fun catalogoIntegro() {
        assertEquals(Catalog.weapons.size, Catalog.weapons.map { it.name }.toSet().size)
        assertEquals(6, Catalog.weapons.count { it.cls == WeaponClass.SIGNATURE })
        assertEquals(Catalog.brands.size + Catalog.gearSets.size, Catalog.setByName.size)
        assertEquals("todo espaço tem exótico", GearSlot.entries.toSet(), Catalog.exoticGear.map { it.slot }.toSet())
        assertTrue(Catalog.specializations.all { s -> Catalog.weapons.any { it.name == s.weapon && it.cls == WeaponClass.SIGNATURE } })
        assertTrue(Catalog.brands.all { b -> b.bonuses.map { it.pieces }.toSet() == setOf(1, 2, 3) })
        Catalog.brands.forEach { b -> assertEquals(b.name, GearSlot.entries.toSet(), Catalog.gear.filter { it.set == b.name }.map { it.slot }.toSet()) }
        assertTrue(Catalog.gear.all { it.set.isEmpty() || it.set in Catalog.setByName })
        assertTrue(Catalog.imageUrl("Coyote's Mask#MASK")!!.startsWith("https://"))
        assertNotNull("arma genérica da versão 1.0", Catalog.imageUrl("P416"))
    }

    @Test fun buildsProntasUsamItensDoCatalogo() {
        val w = Catalog.weapons.map { it.name }.toSet()
        val g = (Catalog.gear.map { it.name to it.slot } + Catalog.exoticGear.map { it.name to it.slot }).toSet()
        val k = Catalog.skills.map { Catalog.skillKey(it.platform, it.name) }.toSet()
        Catalog.featured.forEach { f ->
            f.build.weapons.values.forEach { assertTrue("${f.build.name}: ${it.name}", it.name in w) }
            f.build.gear.forEach { (s, p) -> assertTrue("${f.build.name}: ${p.name} $s", (p.name to s) in g); assertTrue(p.set.isEmpty() || p.set in Catalog.setByName) }
            f.build.skills.values.forEach { assertTrue("${f.build.name}: $it", Catalog.skillKey(it.platform, it.variant) in k) }
            f.build.specialization.let { sp -> assertTrue("${f.build.name}: $sp", sp.isEmpty() || Catalog.specializations.any { it.name == sp }) }
            assertTrue(LocalDate.parse(f.date) in LocalDate.of(2026, 9, 24)..LocalDate.of(2026, 12, 24))
            assertTrue(f.url.startsWith("https://"))
        }
        assertEquals(Catalog.featured.size, Catalog.featured.map { it.build.id }.toSet().size)
    }

    @Test fun abreDadosDaVersao1() {
        val old = """{"profiles":[{"id":"p","name":"A","shd":{"level":1250,"points":{"WEAPON_DAMAGE":50}},"builds":[{"id":"b","name":"B","weapons":{"PRIMARY":{"name":"P416","cls":"AR","damage":62000.0,"rpm":750.0,"attributes":[{"stat":"AR_DAMAGE","value":15.0}]}},
            "gear":{"MASK":{"name":"Striker's Battlegear","set":"Striker's Battlegear","rarity":"GEAR_SET","armor":150000.0,"cores":[{"stat":"WEAPON_DAMAGE","value":15.0}],"mods":[{"name":"","line":{"stat":"CRIT_CHANCE","value":6.0}}]}},
            "skills":{"1":{"platform":"Turret","variant":"Assault","damage":98000.0}},"extras":[]}]}],"activeId":"p","setOverrides":{"X":[{"pieces":1,"line":{"stat":"ARMOR","value":1.0}}]}}"""
        val s = Json { ignoreUnknownKeys = true }.decodeFromString<Store>(old)
        val b = s.active!!.builds.single()
        assertEquals("P416", b.weapons[WeaponSlot.PRIMARY]!!.name)
        assertEquals(Stat.CRIT_CHANCE, b.gear[GearSlot.MASK]!!.mods.single().line.stat)
        assertEquals(1250, s.active!!.shd.level)
    }
}
