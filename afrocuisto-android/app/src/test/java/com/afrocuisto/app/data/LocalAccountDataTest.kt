package com.afrocuisto.app.data

import com.afrocuisto.app.data.repository.LocalAccountData
import java.io.File
import java.nio.file.Files
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalAccountDataTest {
    @Test
    fun `erases every personal file and keeps the ones about the phone`() {
        val dir = Files.createTempDirectory("kokot").toFile()
        fun put(path: String) = File(dir, path).apply { parentFile!!.mkdirs(); writeText("x") }
        val personal = listOf(
            "shared_prefs/afrocuisto_shopping_prefs.xml", "shared_prefs/afrocuisto_meal_plan_prefs.xml",
            "shared_prefs/afrocuisto_auth_sync.xml", "shared_prefs/ai_chef_history.xml",
            "files/datastore/afrocuisto_auth_session.preferences_pb", "files/profile/avatar.jpg"
        ).map(::put)
        val kept = listOf(
            "shared_prefs/afrocuisto_startup_prefs.xml", "shared_prefs/afrocuisto_ota_prefs.xml",
            "shared_prefs/com.google.firebase.messaging.xml", "files/ota_updates/a.apk"
        ).map(::put)

        LocalAccountData.filesToErase(dir).forEach { it.deleteRecursively() }

        assertEquals(emptyList<File>(), personal.filter { it.exists() })
        assertTrue(kept.all { it.exists() })
        dir.deleteRecursively()
    }

    /** A new preference file must be sorted by this rule: its name starts with « afrocuisto_ ». */
    @Test
    fun `every preference file of the app is covered`() {
        val sources = File("src/main/java").walk().filter { it.extension == "kt" }.map { it.readText() }
        val names = sources.flatMap { text ->
            Regex("""(?:PREFS_NAME = |getSharedPreferences\()"([^"]+)"""").findAll(text).map { it.groupValues[1] }
        }.toSet()
        assertTrue(names.size > 8)
        assertEquals(emptyList<String>(), names.filter { !it.startsWith("afrocuisto_") && it != "ai_chef_history" })
    }
}
