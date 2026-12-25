package com.afrocuisto.app.data.kids

import com.afrocuisto.app.data.repository.HomeSection
import com.afrocuisto.app.ui.screens.home.parseKidsBannerConfig
import org.junit.Assert.assertEquals
import org.junit.Test

class KidsBannerTest {
    private fun isOpen(json: String?) = parseKidsBannerConfig(
        HomeSection(id = "k", title = "", sectionType = "kids_banner", itemIds = listOfNotNull(json?.let { "__kids_banner__:$it" }), orderIndex = 0, isActive = true)
    ).isOpen

    @Test fun closedOnlyWhenTheAdminSaysSo() {
        assertEquals(false, isOpen("""{"isOpen":false,"buttonLabel":"Ouvrir"}"""))
        assertEquals(true, isOpen("""{"isOpen":true}"""))
        assertEquals(true, isOpen("""{"buttonLabel":"Ouvrir"}"""))
        assertEquals(true, isOpen(null))
    }
}
