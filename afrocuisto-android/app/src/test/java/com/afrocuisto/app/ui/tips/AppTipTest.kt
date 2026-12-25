package com.afrocuisto.app.ui.tips

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppTipTest {
    private fun place(left: Float, top: Float, right: Float, bottom: Float) = placeTip(
        left, top, right, bottom,
        bubbleWidth = 600, bubbleHeight = 300, hostWidth = 1000,
        topLimit = 60, bottomLimit = 1800, margin = 40, gap = 30, arrowInset = 50
    )

    @Test fun idsAreUnique() {
        assertEquals(AppTip.entries.size, AppTip.entries.map { it.id }.toSet().size)
    }

    @Test fun noTipWithoutSurface() {
        assertNull(chooseTip(null, null) { true })
    }

    @Test fun tipsComeInOrderAndStayOnTheirSurface() {
        assertEquals(AppTip.RECIPE_SERVINGS, chooseTip(TipSurface.RECIPE, null) { true })
        assertEquals(AppTip.RECIPE_INGREDIENTS, chooseTip(TipSurface.RECIPE, null) { it != AppTip.RECIPE_SERVINGS })
        assertEquals(AppTip.MARKET_ADD, chooseTip(TipSurface.MARKET, AppTip.RECIPE_SERVINGS) { true })
        assertNull(chooseTip(TipSurface.HOME, null) { it.surface != TipSurface.HOME })
    }

    @Test fun shownTipIsNotReplacedWhileItCanStay() {
        assertEquals(AppTip.RECIPE_STEPS, chooseTip(TipSurface.RECIPE, AppTip.RECIPE_STEPS) { true })
    }

    @Test fun bubbleGoesBelowWhenThereIsRoom() {
        val spot = place(400f, 100f, 600f, 200f)
        assertTrue(spot.below)
        assertEquals(230, spot.y)
        assertEquals(200, spot.x)
        assertEquals(300f, spot.arrowX, 0.01f)
    }

    @Test fun bubbleGoesAboveNearTheBottom() {
        val spot = place(400f, 1600f, 600f, 1700f)
        assertFalse(spot.below)
        assertEquals(1270, spot.y)
    }

    @Test fun bubbleStaysOnScreenAndArrowFollowsTheElement() {
        val spot = place(900f, 100f, 980f, 200f)
        assertEquals(360, spot.x)
        assertEquals(550f, spot.arrowX, 0.01f)
        val corner = place(0f, 100f, 40f, 200f)
        assertEquals(40, corner.x)
        assertEquals(50f, corner.arrowX, 0.01f)
    }
}
