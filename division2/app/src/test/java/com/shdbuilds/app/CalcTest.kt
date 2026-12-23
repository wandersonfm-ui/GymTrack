package com.shdbuilds.app

import com.shdbuilds.app.data.*
import com.shdbuilds.app.ui.fmt
import com.shdbuilds.app.ui.parseNumber
import org.junit.Assert.*
import org.junit.Test

class CalcTest {
    init { Catalog.load(java.io.File("src/main/assets/catalog.json").readText()) }
    private val profile = Profile(name = "A", shd = ShdWatch(1000, Watch.allMaxed))
    private fun piece(set: String, vararg l: StatLine) = GearEntry(set, set, armor = 100000.0, cores = l.toList())

    @Test fun somaEquipamentoRelogioEConjunto() {
        val b = Build(name = "x", gear = mapOf(
            GearSlot.MASK to piece("Teste", StatLine(Stat.WEAPON_DAMAGE, 15.0)),
            GearSlot.GLOVES to piece("Teste", StatLine(Stat.ARMOR, 170000.0))))
        val store = Store(setOverrides = mapOf("Teste" to listOf(
            SetBonus(1, StatLine(Stat.CRIT_CHANCE, 5.0)), SetBonus(2, StatLine(Stat.TOTAL_ARMOR, 10.0)), SetBonus(3, StatLine(Stat.CRIT_DAMAGE, 99.0)))))
        val s = Calc.stats(b, profile, store)
        assertEquals(25.0, s[Stat.WEAPON_DAMAGE], 1e-9)
        assertEquals(15.0, s[Stat.CRIT_CHANCE], 1e-9)
        assertEquals("bônus de 3 peças não vale com 2", 20.0, s[Stat.CRIT_DAMAGE], 1e-9)
        assertEquals(370000 * 1.2, s.armor, 1e-6)
    }

    @Test fun relogioDaBuildSubstituiODoPerfil() =
        assertEquals(0.0, Calc.stats(Build(name = "x", shd = ShdWatch(3)), profile, Store())[Stat.WEAPON_DAMAGE], 0.0)

    @Test fun danoDaArmaComLimiteDeCritico() {
        val s = Calc.stats(Build(name = "x", extras = listOf(ModEntry(line = StatLine(Stat.CRIT_CHANCE, 80.0)))), Profile(name = "p"), Store())
        val r = Calc.weapon(WeaponEntry("M4", WeaponClass.AR, damage = 1000.0, rpm = 600.0, attributes = listOf(StatLine(Stat.AR_DAMAGE, 15.0))), s)
        assertEquals(60.0, r.critChance, 0.0)
        assertEquals(1150.0, r.bodyShot, 1e-6)
        assertEquals(1150 * 1.15 * 10, r.dps, 1e-6)
    }

    @Test fun numeros() {
        assertEquals(170000.0, parseNumber("170.000")!!, 0.0)
        assertEquals(1234567.5, parseNumber("1.234.567,5")!!, 0.0)
        assertEquals(12.5, parseNumber("12.5")!!, 0.0)
        assertNull(parseNumber("abc")); assertNull(parseNumber("-5"))
        assertEquals("170.000", 170000.0.fmt())
        for (v in listOf(4925.0, 0.65, 111.0, 1234.5)) assertEquals(v, parseNumber(v.fmt())!!, 0.0)
    }

    @Test fun catalogoIntegro() {
        assertEquals(Catalog.weapons.size, Catalog.weapons.map { it.name }.toSet().size)
        assertEquals(6, Catalog.weapons.count { it.cls == WeaponClass.SIGNATURE })
        assertEquals(Catalog.brands.size + Catalog.gearSets.size, Catalog.setByName.size)
        assertEquals("todo espaço tem exótico", GearSlot.entries.toSet(), Catalog.exoticGear.map { it.slot }.toSet())
        assertTrue(Catalog.specializations.all { s -> Catalog.weapons.any { it.name == s.weapon && it.cls == WeaponClass.SIGNATURE } })
        assertTrue(Catalog.brands.all { b -> b.bonuses.map { it.pieces }.toSet() == setOf(1, 2, 3) })
        assertTrue(Catalog.imageUrl("Coyote's Mask#MASK")!!.startsWith("https://"))
    }
}
