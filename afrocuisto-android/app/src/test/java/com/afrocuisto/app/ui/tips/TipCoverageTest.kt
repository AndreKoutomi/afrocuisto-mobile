package com.afrocuisto.app.ui.tips

import com.afrocuisto.app.ui.navigation.Screen
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Keeps the tips in step with the app: a page or a tip that is forgotten fails here. */
class TipCoverageTest {
    private val sources = File("src/main/java/com/afrocuisto/app")

    @Test fun everyScreenIsKnownToTheTips() {
        val declared = Regex("""object \w+ : Screen\("([^"]+)"""")
            .findAll(File(sources, "ui/navigation/Screen.kt").readText()).map { it.groupValues[1] }.toSet()
        assertTrue(declared.size > 10)
        assertEquals(declared, Screen.all.map { it.route }.toSet())
    }

    @Test fun everySurfaceHasTips() {
        TipSurface.entries.forEach { surface ->
            assertTrue("$surface has no tip", AppTip.entries.any { it.surface == surface })
        }
    }

    @Test fun everyTipPointsAtAnElement() {
        val code = sources.walkTopDown().filter { it.extension == "kt" && it.parentFile.name != "tips" }
            .joinToString("\n") { it.readText() }
        AppTip.entries.forEach { tip ->
            assertTrue("$tip is tied to nothing", Regex("""tipAnchor\(AppTip\.${tip.name}\)""").containsMatchIn(code))
        }
    }

    /** Zero is what a new installation knows: a tip of version zero would never show. */
    @Test fun everyTipCanReachANewInstallation() {
        assertTrue(AppTip.entries.all { it.since > 0 })
    }
}
