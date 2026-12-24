package com.afrocuisto.app.ui.screens.home

import com.afrocuisto.app.data.repository.HomeSection
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/*
 * Contents of the home page and the recipe page that are set from the admin.
 *
 * Everything is stored in the `home_sections` table, as JSON in an item of `item_ids` that starts with
 * [CONTENT_PREFIX], so no schema change is needed. Two rows hold page settings rather than a section:
 * [SECTION_HOME_SETTINGS] and [SECTION_RECIPE_PAGE]. Every field has a default equal to what the app
 * showed before, so a missing or broken value changes nothing. The admin side of these shapes is in
 * src/lib/appContent.ts of the admin project: keep both in step.
 */

internal const val CONTENT_PREFIX = "__content__:"
internal const val SECTION_HOME_SETTINGS = "home_settings"
internal const val SECTION_RECIPE_PAGE = "recipe_page"

/** Rows that configure a page and are never drawn as a section. */
internal val PAGE_SETTINGS_TYPES = setOf(SECTION_HOME_SETTINGS, SECTION_RECIPE_PAGE)

internal val contentJson = Json {
    ignoreUnknownKeys = true
    coerceInputValues = true
    explicitNulls = false
}

internal inline fun <reified T> HomeSection.content(default: T): T {
    val raw = itemIds.firstOrNull { it.startsWith(CONTENT_PREFIX) } ?: return default
    return runCatching { contentJson.decodeFromString<T>(raw.removePrefix(CONTENT_PREFIX)) }.getOrDefault(default)
}

internal inline fun <reified T> List<HomeSection>.pageSettings(type: String, default: T): T =
    firstOrNull { it.sectionType == type }?.content(default) ?: default

// ---------------------------------------------------------------------------------------------
// Home page
// ---------------------------------------------------------------------------------------------

@Serializable
data class HomeSettings(
    val showGreeting: Boolean = true,
    val showDate: Boolean = true,
    /** Replaces "Bonjour / Bonsoir". `{prenom}` is replaced by the user's first name. */
    val greetingTitle: String = "",
    val searchPlaceholder: String = "",
    /** Number of dishes in the hero carousel when it fills itself. */
    val heroCount: Int = 5
)

@Serializable
data class RecipeListContent(
    val count: Int = 8,
    val showSeeAll: Boolean = true
)

@Serializable
data class DailyMenuItem(
    val label: String = "",
    val badge: String = "",
    val title: String = "",
    val subtitle: String = "",
    val recipeId: String = "",
    val pairingNote: String = "",
    val timeLabel: String = "",
    val servingsLabel: String = ""
)

@Serializable
data class DailyMenuContent(val menus: List<DailyMenuItem> = emptyList())

@Serializable
data class TerroirItem(
    val name: String = "",
    val tagline: String = "",
    /** Recipes whose region contains this word are listed under the terroir. */
    val keyword: String = "",
    val imageUrl: String = "",
    val color: String = ""
)

@Serializable
data class TerroirContent(
    val title: String = "",
    val items: List<TerroirItem> = emptyList()
)

@Serializable
data class ChefSecretItem(
    val tag: String = "",
    val title: String = "",
    val preview: String = "",
    val technique: String = "",
    val diaspora: String = "",
    /** Empty: the button opens the AI chef. */
    val recipeId: String = "",
    val buttonLabel: String = ""
)

@Serializable
data class ChefSecretsContent(
    val title: String = "",
    val items: List<ChefSecretItem> = emptyList()
)

@Serializable
data class WeeklyChallengeContent(
    val badge: String = "",
    val title: String = "",
    val description: String = "",
    val recipeId: String = "",
    val participants: Int = 0,
    val goal: Int = 0,
    val ctaLabel: String = "",
    val showMarket: Boolean = true,
    val marketTitle: String = "",
    val marketSubtitle: String = ""
)

// ---------------------------------------------------------------------------------------------
// Recipe page
// ---------------------------------------------------------------------------------------------

internal const val BLOCK_INGREDIENTS = "ingredients"
internal const val BLOCK_STEPS = "steps"
internal const val BLOCK_CHEF_NOTES = "chef_notes"
internal const val BLOCK_SUGGESTIONS = "suggestions"
internal val DEFAULT_RECIPE_BLOCKS = listOf(BLOCK_INGREDIENTS, BLOCK_STEPS, BLOCK_CHEF_NOTES, BLOCK_SUGGESTIONS)

@Serializable
data class RecipePageSettings(
    /** Blocks under the title, in display order. Blocks missing from the list are hidden. */
    val blocks: List<String> = DEFAULT_RECIPE_BLOCKS,
    val showDescription: Boolean = true,
    val showMetrics: Boolean = true,
    val showAddToCart: Boolean = true,
    val showVideo: Boolean = true,
    val ingredientsTitle: String = "",
    val stepsTitle: String = "",
    val chefNotesTitle: String = "",
    val chefNotesSubtitle: String = "",
    val suggestionsTitle: String = "",
    val suggestionsCount: Int = 8
) {
    /** The known blocks to draw, in order, without duplicates. */
    fun orderedBlocks(): List<String> = blocks.filter { it in DEFAULT_RECIPE_BLOCKS }.distinct()
}
