package com.afrocuisto.app.data

import com.afrocuisto.app.data.ota.OtaReleaseInfo
import com.afrocuisto.app.data.ota.ReleaseNews
import java.io.File
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ReleaseNewsTest {
    private fun release(notes: String) = OtaReleaseInfo(114, "1.2.0", "https://exemple.test/a.apk", notes)

    /** The publication copies this file as it is: a mistake in it would leave the page empty. */
    @Test fun theNewsOfThisVersionAreCompleteInThreeLanguages() {
        val news = ReleaseNews.parse(File("src/main/assets/${ReleaseNews.ASSET}").readText())
        assertTrue(news.size in 1..8)
        news.forEach { item ->
            listOf(item.title, item.text).forEach { assertTrue(item.title.fr, it.fr.isNotBlank() && it.en.isNotBlank() && it.es.isNotBlank()) }
        }
    }

    @Test fun aBuildNumberIsNotNews() {
        assertTrue(ReleaseNews.of(release("Kokot (beta) v1.1.0 — Build #113")).isEmpty())
        assertEquals(listOf("Nouveau planning", "Devises"), ReleaseNews.of(release("• Nouveau planning\n- Devises")).map { it.title.fr })
    }

    @Test fun theManifestAndTheDownloadKeepTheNews() {
        val manifest = Json.parseToJsonElement("""{"whatsNew": ${File("src/main/assets/${ReleaseNews.ASSET}").readText()}}""").jsonObject
        val news = ReleaseNews.parse(manifest["whatsNew"])
        assertTrue(news.isNotEmpty())
        val saved = Json.encodeToString(release("Build #1").copy(whatsNew = news))
        assertEquals(news, ReleaseNews.of(Json.decodeFromString<OtaReleaseInfo>(saved)))
        assertTrue(ReleaseNews.parse(manifest["absent"]).isEmpty())
    }

    @Test fun aBrokenFileGivesNothing() = assertTrue(ReleaseNews.parse("{").isEmpty())
}
