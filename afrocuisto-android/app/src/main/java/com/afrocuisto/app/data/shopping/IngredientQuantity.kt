package com.afrocuisto.app.data.shopping

import com.afrocuisto.app.data.model.Ingredient
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max

/** Recipes are written for this number of people. */
const val RECIPE_BASE_SERVINGS = 4

/** A quantity reduced to a base unit, so that it can be scaled and added up without losing precision. */
internal sealed interface Quantity {
    data class Mass(val grams: Double) : Quantity
    data class Volume(val ml: Double) : Quantity

    /** In teaspoons; three of them make a tablespoon. */
    data class Spoons(val tsp: Double) : Quantity
    data class Pinches(val count: Double) : Quantity
    data class Count(val count: Double, val word: String, val gramsEach: Double? = null) : Quantity
    data object ToTaste : Quantity
    data class Other(val text: String) : Quantity
}

private val GLYPHS = mapOf('¼' to 0.25, '½' to 0.5, '¾' to 0.75, '⅓' to 1 / 3.0, '⅔' to 2 / 3.0)
private val AMOUNT = Regex("^\\s*(\\d+(?:[.,]\\d+)?)?\\s*(?:/\\s*(\\d+))?\\s*([¼½¾⅓⅔])?\\s*(.*)$")
private val PACK_GRAMS = Regex("\\(\\s*(\\d+(?:[.,]\\d+)?)\\s*g\\s*\\)")
private val PLURALS = mapOf("rouleau" to "rouleaux", "morceau" to "morceaux", "cube" to "cubes")

internal fun parseQuantity(text: String, ingredient: String): Quantity {
    val match = AMOUNT.matchEntire(text)
    val whole = match?.groupValues?.get(1)?.replace(',', '.')?.toDoubleOrNull()
    val divider = match?.groupValues?.get(2)?.toDoubleOrNull()
    val glyph = match?.groupValues?.get(3)?.firstOrNull()?.let(GLYPHS::get)
    val unit = plain(match?.groupValues?.get(4) ?: text).trim().trimEnd('.')
    if (unit.startsWith("qs") || "gout" in unit) return Quantity.ToTaste
    if (whole == null && glyph == null) return Quantity.Other(text.trim())
    if (divider == 0.0) return Quantity.Other(text.trim())
    val value = (whole ?: 0.0) / (divider ?: 1.0) + (glyph ?: 0.0)
    if (value <= 0.0) return Quantity.Other(text.trim())

    val packGrams = PACK_GRAMS.find(unit)?.groupValues?.get(1)?.replace(',', '.')?.toDoubleOrNull()
    val word = unit.substringBefore("(").trim()
    val spoon = word.startsWith("c.") || word.startsWith("cuill") || word.startsWith("cas") || word.startsWith("cac")
    return when {
        word == "g" || word.startsWith("gramme") -> Quantity.Mass(value)
        word == "mg" -> Quantity.Mass(value / 1000)
        word == "kg" || word.startsWith("kilo") -> Quantity.Mass(value * 1000)
        word == "ml" -> Quantity.Volume(value)
        word == "cl" -> Quantity.Volume(value * 10)
        word == "dl" -> Quantity.Volume(value * 100)
        word == "l" || word.startsWith("litre") -> Quantity.Volume(value * 1000)
        spoon && ("cafe" in word || word == "cac") -> Quantity.Spoons(value)
        spoon && ("soupe" in word || word == "cas") -> Quantity.Spoons(value * 3)
        word.startsWith("pinc") -> Quantity.Pinches(value)
        else -> countOf(value, word, ingredient, packGrams) ?: Quantity.Other(text.trim())
    }
}

private fun countOf(value: Double, unit: String, ingredient: String, packGrams: Double?): Quantity? {
    val name = ingredientWords(ingredient)
    val counted = when (name.firstOrNull()) {
        "gousse" -> if ("ail" in name) "gousse" else "pièce"
        "feuille" -> "feuille"
        else -> "pièce"
    }
    val word = unit.trimEnd('s', 'x')
    return when {
        word.isEmpty() || word == "piece" || word == "unite" || word == "grande" || word == "grand" ->
            Quantity.Count(value, counted)
        word == "demi-botte" -> Quantity.Count(value / 2, "botte")
        word == "petite botte" -> Quantity.Count(value, "botte")
        word == "boite" -> Quantity.Count(value, "boîte")
        word in setOf(
            "gousse", "feuille", "branche", "tige", "sachet", "bouquet", "botte", "pot", "rouleau", "graine", "morceau",
            "paquet", "cube", "tranche", "ta", "bouteille"
        ) -> Quantity.Count(value, if (word == "ta") "tas" else word, packGrams)
        else -> null
    }
}

internal fun Quantity.times(factor: Double): Quantity = when (this) {
    is Quantity.Mass -> Quantity.Mass(grams * factor)
    is Quantity.Volume -> Quantity.Volume(ml * factor)
    is Quantity.Spoons -> Quantity.Spoons(tsp * factor)
    is Quantity.Pinches -> Quantity.Pinches(count * factor)
    is Quantity.Count -> copy(count = count * factor)
    is Quantity.ToTaste, is Quantity.Other -> this
}

// region What a cook can measure

private fun roundTo(value: Double, step: Double): Double = floor(value / step + 0.5 + 1e-9) * step

/** Rounded to [step], unless a multiple of 25 is just as close: 375 ml, not 380. */
private fun roundMeasure(value: Double, step: Double): Double {
    val quarter = roundTo(value, 25.0)
    return if (quarter > 0 && kotlin.math.abs(quarter - value) <= value * 0.005) quarter else roundTo(value, step)
}

private fun number(value: Double): String =
    String.format(Locale.FRENCH, "%.2f", value).trimEnd('0').trimEnd(',')

private fun withFraction(value: Double): String {
    val whole = floor(value + 1e-9).toInt()
    val glyph = when (roundTo(value - whole, 0.25)) {
        0.25 -> "¼"
        0.5 -> "½"
        0.75 -> "¾"
        else -> ""
    }
    return if (whole == 0) glyph.ifEmpty { "0" } else "$whole$glyph"
}

private val WHOLE_ONLY_WORDS = setOf("gousse", "feuille", "branche", "graine", "morceau")
private val WHOLE_ONLY_NAMES = setOf("oeuf", "crabe", "biscuit", "noix", "rondelle", "glacon", "clou")
private val LIQUID_WORDS = setOf("extrait", "jus", "eau", "huile", "sauce", "sirop", "rhum", "marnier", "lait", "miel")
private val DRY_WORDS = setOf(
    "sel", "poivre", "poudre", "moulu", "muscade", "cannelle", "girofle", "bicarbonate", "potasse", "piment", "levure",
    "epice", "bouillon", "sucre", "gingembre"
)

private fun isLiquid(ingredient: String) = ingredientWords(ingredient).any { it in LIQUID_WORDS }
private fun isDry(ingredient: String) = ingredientWords(ingredient).any { it in DRY_WORDS }

private fun pinches(count: Double): String {
    val n = max(1.0, roundTo(count, 1.0)).toInt()
    return if (n == 1) "1 pincée" else "$n pincées"
}

private fun mass(grams: Double, ingredient: String): String = when {
    grams < 1 && isDry(ingredient) -> pinches(1.0)
    grams < 20 -> "${number(max(1.0, roundTo(grams, 1.0)))} g"
    roundTo(grams, 5.0) < 500 -> "${number(roundTo(grams, 5.0))} g"
    roundMeasure(grams, 10.0) < 1000 -> "${number(roundMeasure(grams, 10.0))} g"
    else -> "${number(roundTo(grams, 50.0) / 1000)} kg"
}

private fun volume(ml: Double): String = when {
    ml < 2 -> "quelques gouttes"
    ml < 12 -> "${withFraction(max(0.5, roundTo(ml / 5, 0.5)))} c. à café"
    ml < 18 -> "1 c. à soupe"
    roundTo(ml, 5.0) < 200 -> "${number(roundTo(ml, 5.0))} ml"
    roundMeasure(ml, 10.0) < 1000 -> "${number(roundMeasure(ml, 10.0))} ml"
    else -> "${number(roundTo(ml, 50.0) / 1000)} L"
}

private fun spoons(tsp: Double, ingredient: String): String = when {
    tsp < 0.4 && isLiquid(ingredient) -> "quelques gouttes"
    tsp < 0.4 && isDry(ingredient) -> pinches(if (tsp < 0.2) 1.0 else 2.0)
    roundTo(tsp, 0.5) < 3 -> "${withFraction(max(0.5, roundTo(tsp, 0.5)))} c. à café"
    tsp < 9 -> "${withFraction(roundTo(tsp / 3, 0.5))} c. à soupe"
    else -> "${number(roundTo(tsp / 3, 1.0))} c. à soupe"
}

private fun count(quantity: Quantity.Count, ingredient: String, toBuy: Boolean): String {
    val (value, word, gramsEach) = quantity
    val wholeOnly = toBuy || word in WHOLE_ONLY_WORDS || ingredientWords(ingredient).any { it in WHOLE_ONLY_NAMES }
    val isWhole = roundTo(value, 1.0).let { it >= 1 && kotlin.math.abs(it - value) < 0.01 }
    if (!toBuy && gramsEach != null) {
        // Part of a packet of known weight: the weight says it better.
        if (!isWhole) return mass(value * gramsEach, ingredient)
    }
    if (!toBuy && value < 0.4 && (word == "bouquet" || word == "botte")) return "quelques feuilles"
    val shown = when {
        toBuy -> max(1.0, ceil(value - 0.01))
        wholeOnly -> max(1.0, roundTo(value, 1.0))
        value >= 3 -> roundTo(value, 1.0)
        value >= 1 -> roundTo(value, 0.5)
        else -> max(0.25, roundTo(value, 0.25))
    }
    val plural = when {
        shown < 2 || word.endsWith("s") -> word
        else -> PLURALS[word] ?: "${word}s"
    }
    val weight = if (gramsEach != null && shown == 1.0) " (${number(gramsEach)} g)" else ""
    return "${withFraction(shown)} $plural$weight"
}

/** @param toBuy at the market, half an onion is an onion. */
internal fun Quantity.label(ingredient: String, toBuy: Boolean = false): String = when (this) {
    is Quantity.Mass -> mass(grams, ingredient)
    is Quantity.Volume -> volume(ml)
    is Quantity.Spoons -> spoons(tsp, ingredient)
    is Quantity.Pinches -> pinches(count)
    is Quantity.Count -> count(this, ingredient, toBuy)
    is Quantity.ToTaste -> "au goût"
    is Quantity.Other -> text
}

// endregion

/** Quantity of the recipe for [servings] people, in measures that exist in a kitchen: never "0.13 cuillère". */
fun ingredientLabel(ingredient: Ingredient, servings: Int): String {
    val text = "${ingredient.amount} ${ingredient.unit}".trim()
    if (text.isEmpty()) return ""
    return parseQuantity(text, ingredient.name)
        .times(servings / RECIPE_BASE_SERVINGS.toDouble())
        .label(ingredient.name)
}

/** The same quantity, not rounded: what is stored in the shopping list, so that meals can be added up exactly. */
fun ingredientExactQuantity(ingredient: Ingredient, servings: Int): String {
    val text = "${ingredient.amount} ${ingredient.unit}".trim()
    val factor = servings / RECIPE_BASE_SERVINGS.toDouble()
    fun exact(value: Double) = String.format(Locale.US, "%.3f", value).trimEnd('0').trimEnd('.')
    return when (val scaled = parseQuantity(text, ingredient.name).times(factor)) {
        is Quantity.Mass -> "${exact(scaled.grams)} g"
        is Quantity.Volume -> "${exact(scaled.ml)} ml"
        is Quantity.Spoons -> "${exact(scaled.tsp)} c. à café"
        is Quantity.Pinches -> "${exact(scaled.count)} pincée"
        is Quantity.Count ->
            "${exact(scaled.count)} ${scaled.word}" + (scaled.gramsEach?.let { " (${exact(it)} g)" } ?: "")
        is Quantity.ToTaste -> "au goût"
        is Quantity.Other -> scaled.text
    }
}

/** What has to be bought for a recipe, without what every kitchen already has. */
fun ingredientsToBuy(ingredients: List<Ingredient>): List<Ingredient> =
    ingredients.filter { needOf(it.name) == Need.TO_BUY }

/** Adds up the quantities of one product asked for by several recipes. */
fun totalToBuy(ingredient: String, quantities: List<String>): String {
    val parsed = quantities.filter { it.isNotBlank() }.map { parseQuantity(it, ingredient) }
    var grams = 0.0
    var ml = 0.0
    var tsp = 0.0
    var pinches = 0.0
    val counts = linkedMapOf<String, Quantity.Count>()
    val others = linkedSetOf<String>()
    var toTaste = false
    parsed.forEach { q ->
        when (q) {
            is Quantity.Mass -> grams += q.grams
            is Quantity.Volume -> ml += q.ml
            is Quantity.Spoons -> tsp += q.tsp
            is Quantity.Pinches -> pinches += q.count
            is Quantity.Count -> counts[q.word] = counts[q.word]?.let { it.copy(count = it.count + q.count) } ?: q
            is Quantity.ToTaste -> toTaste = true
            is Quantity.Other -> others += q.text
        }
    }
    if (ml > 0) {
        ml += tsp * 5
        tsp = 0.0
    }
    val measured = buildList {
        counts.values.forEach { add(it.label(ingredient, toBuy = true)) }
        if (grams > 0) add(Quantity.Mass(grams).label(ingredient))
        if (ml > 0) add(Quantity.Volume(ml).label(ingredient))
        if (tsp > 0) add(Quantity.Spoons(tsp).label(ingredient))
        addAll(others)
    }
    return when {
        measured.isNotEmpty() -> measured.joinToString(" + ")
        pinches > 0 -> Quantity.Pinches(pinches).label(ingredient)
        toTaste -> "au goût"
        else -> ""
    }
}
