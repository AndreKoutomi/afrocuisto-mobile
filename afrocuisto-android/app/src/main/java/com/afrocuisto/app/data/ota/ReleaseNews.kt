package com.afrocuisto.app.data.ota

import android.content.Context
import com.afrocuisto.app.data.repository.AppLanguage
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.decodeFromJsonElement

@Serializable
data class NewsText(val fr: String = "", val en: String = "", val es: String = "") {
    fun of(language: AppLanguage): String = when (language) {
        AppLanguage.EN -> en
        AppLanguage.ES -> es
        else -> fr
    }.ifBlank { fr }
}

/** One thing that a version brings, in the words of the person who uses it. */
@Serializable
data class NewsItem(val title: NewsText = NewsText(), val text: NewsText = NewsText())

/**
 * News of a version. The same file, assets/nouveautes.json, is shipped with the app and copied by the
 * publication into the update manifest: it has to be rewritten before each publication.
 */
object ReleaseNews {
    const val ASSET = "nouveautes.json"

    private val json = Json { ignoreUnknownKeys = true }

    fun parse(raw: String): List<NewsItem> =
        runCatching { json.decodeFromString<List<NewsItem>>(raw) }.getOrDefault(emptyList()).withTitle()

    fun parse(element: JsonElement?): List<NewsItem> =
        element?.let { runCatching { json.decodeFromJsonElement<List<NewsItem>>(it) }.getOrNull() }.orEmpty().withTitle()

    /** News of the version that is running. */
    fun installed(context: Context): List<NewsItem> =
        runCatching { context.assets.open(ASSET).bufferedReader().use { it.readText() } }.map(::parse).getOrDefault(emptyList())

    /** Manifests written before the news existed only carry a text, often nothing but a build number. */
    fun of(release: OtaReleaseInfo): List<NewsItem> = release.whatsNew.ifEmpty {
        release.releaseNotes.lines()
            .map { it.trim().removePrefix("•").removePrefix("-").trim() }
            .filter { it.isNotEmpty() && !it.contains("Build #") }
            .map { NewsItem(title = NewsText(fr = it)) }
    }

    private fun List<NewsItem>.withTitle() = filter { it.title.fr.isNotBlank() }
}
