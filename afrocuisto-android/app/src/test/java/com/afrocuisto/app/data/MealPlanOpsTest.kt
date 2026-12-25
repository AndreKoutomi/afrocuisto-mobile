package com.afrocuisto.app.data

import com.afrocuisto.app.data.repository.MealPlan
import com.afrocuisto.app.data.repository.PlannedMealEntry
import com.afrocuisto.app.data.repository.adding
import com.afrocuisto.app.data.repository.changing
import com.afrocuisto.app.data.repository.copying
import com.afrocuisto.app.data.repository.mondayOf
import com.afrocuisto.app.data.repository.moving
import com.afrocuisto.app.data.repository.removing
import com.afrocuisto.app.data.repository.servingsToShop
import kotlinx.serialization.json.Json
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class MealPlanOpsTest {
    private val fri = "2026-12-25"
    private val sat = "2026-12-26"
    private fun meal(recipe: String, slot: String = "Déjeuner", servings: Int? = null, id: String = "$recipe-$slot") =
        PlannedMealEntry(id = id, recipeId = recipe, mealSlot = slot, servings = servings)

    @Test fun `a dish can come back at another meal but not twice at the same one`() {
        val plan: MealPlan = emptyMap<String, List<PlannedMealEntry>>().adding(fri, meal("gombo"))
        assertSame(plan, plan.adding(fri, meal("gombo", id = "x")))
        assertEquals(2, plan.adding(fri, meal("gombo", "Dîner")).getValue(fri).size)
    }

    @Test fun `removing the last meal removes the day`() {
        assertTrue(mapOf(fri to listOf(meal("gombo"))).removing(fri, "gombo-Déjeuner").isEmpty())
    }

    @Test fun `moving keeps the meal and never loses it when the target is taken`() {
        val plan = mapOf(fri to listOf(meal("gombo", servings = 6)))
        val moved = plan.moving(fri, "gombo-Déjeuner", sat)
        assertEquals(setOf(sat), moved.keys)
        assertEquals(6, moved.getValue(sat).single().servings)
        val taken = plan + (sat to listOf(meal("gombo", id = "other")))
        assertSame(taken, taken.moving(fri, "gombo-Déjeuner", sat))
    }

    @Test fun `copying a day skips what is already there and gives new ids`() {
        val plan = mapOf(fri to listOf(meal("gombo"), meal("aloko")), sat to listOf(meal("aloko", id = "a2")))
        val copied = plan.copying(plan.getValue(fri), sat).getValue(sat)
        assertEquals(listOf("aloko", "gombo"), copied.map { it.recipeId })
        assertTrue(copied.none { it.id == "gombo-Déjeuner" })
    }

    @Test fun `changing the meal is refused when the dish is already there`() {
        val plan = mapOf(fri to listOf(meal("gombo"), meal("gombo", "Dîner")))
        assertEquals(plan, plan.changing(fri, "gombo-Déjeuner", slot = "Dîner"))
        assertEquals(20, plan.changing(fri, "gombo-Déjeuner", servings = 99).getValue(fri).first().servings)
    }

    @Test fun `shopping adds up the servings of the week and leaves out past days`() {
        val plan = mapOf(
            "2026-12-24" to listOf(meal("yassa", servings = 9)),
            fri to listOf(meal("gombo", servings = 2)),
            "2026-12-27" to listOf(meal("gombo"), meal("aloko", servings = 3)),
            "2026-12-28" to listOf(meal("mafe"))
        )
        val today = LocalDate.parse(fri)
        assertEquals(mapOf("gombo" to 6, "aloko" to 3), plan.servingsToShop(today, today, 4))
        assertEquals(LocalDate.parse("2026-12-21"), mondayOf(today))
    }

    @Test fun `meals saved by the previous version are still read`() {
        val old = """{"id":"1","recipeId":"gombo","mealSlot":"Dîner","createdAtMillis":5}"""
        val entry = Json { ignoreUnknownKeys = true }.decodeFromString<PlannedMealEntry>(old)
        assertEquals("Dîner", entry.mealSlot)
        assertNull(entry.servings)
    }
}
