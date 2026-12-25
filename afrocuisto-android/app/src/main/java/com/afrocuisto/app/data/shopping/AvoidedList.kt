package com.afrocuisto.app.data.shopping

/** What the user does not want on their plate: whole families, and ingredients one by one. */
data class AvoidedList(val foods: Set<AvoidedFood> = emptySet(), val ingredients: Set<String> = emptySet()) {
    val size: Int get() = foods.size + ingredients.size
    val isEmpty: Boolean get() = size == 0

    /** As stored on the device, and as chosen in the list of the profile. */
    val ids: Set<String> get() = foods.map { it.id }.toSet() + ingredients.map { INGREDIENT + it }

    fun toggle(id: String): AvoidedList = fromIds(if (id in ids) ids - id else ids + id)

    companion object {
        private const val INGREDIENT = "ingredient:"

        /** Kept up to date with the preferences, for the requests to the Chef. */
        @Volatile
        var current = AvoidedList()

        fun idOf(ingredient: String): String = INGREDIENT + ingredient

        fun fromIds(ids: Set<String>) = AvoidedList(
            foods = ids.mapNotNull(AvoidedFood::fromId).toSet(),
            ingredients = ids.filter { it.startsWith(INGREDIENT) }.map { it.removePrefix(INGREDIENT) }.toSet()
        )

        /** One more rule for the Chef, or nothing. */
        fun chefRule(avoided: AvoidedList = current): String =
            if (avoided.isEmpty) "" else {
                val names = (avoided.foods.sortedBy { it.ordinal }.map { it.fr } + avoided.ingredients.sorted())
                    .joinToString(", ") { it.lowercase() }
                "\nL'utilisateur évite ces aliments : $names. Ne lui propose aucun plat qui en contient sans donner de quoi les remplacer."
            }
    }
}

/** Something avoided that a dish contains. [food] is null for an ingredient chosen one by one. */
data class AvoidedHit(val food: AvoidedFood?, val ingredient: String, val found: List<String>)

fun avoidedIn(ingredients: List<String>, avoided: AvoidedList): List<AvoidedHit> {
    val families = avoided.foods.sortedBy { it.ordinal }.map { food ->
        AvoidedHit(food, food.fr, ingredients.filter(food::isIn).distinct())
    }
    val single = avoided.ingredients.sorted().map { name ->
        val words = productWords(name)
        AvoidedHit(null, name, ingredients.filter { words.isNotEmpty() && ingredientWords(it).containsAll(words) }.distinct())
    }
    return (families + single).filter { it.found.isNotEmpty() }
}

/** Preparation, grade, origin: whoever avoids onion avoids it chopped, dried or red-skinned all the same. */
private val DETAIL_WORDS = (
    "rape rapee emiette concasse concassee ramollie cru crue decortique decortiquee degraisse grille grillee salee non tre " +
        "froide tiede moulin pur pure naturel naturelle qualite raffine raffinee brut brute neutre origine minimum moulu moulue " +
        "poudre sec seche sechee serre pour glacage croute morceau copeau avec reserve precuit torrefiee effilee blanc blanche " +
        "jaune rouge vert verte rou noir noire brun type t45 t55 m g mg braiser parfume casse entier entiere dou doux demi fort " +
        "nature ambre sucre bourbon madagascar cameroun penja zomi cote ivoire ethiopie arabica soluble fumee fume liquide " +
        "bicyclette fermier vache branche sachet lagune douce a"
    ).split(" ").toSet()

/** A cut, a container: they name nothing by themselves. */
private val EMPTY_ALONE = setOf("feuille", "tige", "graine", "huile", "poudre", "sachet", "branche", "gousse")

/** What names the product. When nothing else is left, the details are kept. */
private fun productWords(name: String): List<String> {
    val words = ingredientKey(name).split(" ").filter { it.isNotEmpty() && it.toIntOrNull() == null }
    val first = words.firstOrNull()
    val kept = words.filterIndexed { index, word ->
        word !in DETAIL_WORDS || (word == "sucre" && (index == 0 || first == "sachet")) || (first == "haricot" && word == "rouge")
    }
    return when {
        kept.isEmpty() -> words
        first == "crabe" -> listOf(first)
        // "Viande de boeuf" is beef, "Poisson maquereau" is mackerel.
        kept.size > 1 && (first == "viande" || first == "poisson") -> kept.drop(1)
        else -> kept
    }
}

/** An ingredient of the recipes, once. [variants] are all the ways it is written, for the search. */
data class IngredientOption(val label: String, val variants: List<String>)

private val BRACKETS = Regex("\\s*\\([^)]*\\)")
private val ALTERNATIVES = Regex("\\s+(?:ou|et)\\s+")
private val SPACES = Regex("\\s+")

/** "Tomates bien mûres" is shown as "Tomates": the name stops with the last word that matters. */
private fun shortLabel(part: String, words: List<String>): String {
    val tokens = part.split(SPACES)
    val end = tokens.indexOfLast { token -> ingredientWords(token).any { it in words } }
    return if (end < 0) part else tokens.take(end + 1).joinToString(" ")
}

/** Every ingredient of the recipes, alphabetical. "Huile végétale ou huile de palme" gives two of them. */
fun ingredientOptions(names: List<String>): List<IngredientOption> =
    names.distinct().flatMap { name ->
        BRACKETS.replace(name, "").replace(" mais fermes", "").split(ALTERNATIVES)
            .map { it.trim().removePrefix("de ").removePrefix("d'") }
            // "Piment vert ou rouge": the second part is not a product.
            .filterIndexed { index, part -> part.isNotEmpty() && (index == 0 || isProduct(part)) }
            .map { Triple(it, productWords(it), name) }
    }
        .filter { (part, words, _) -> needOf(part) != Need.ALWAYS_THERE && !(words.size == 1 && words[0] in EMPTY_ALONE) }
        .groupBy { (_, words, _) -> words.joinToString(" ") }
        .map { (_, same) ->
            IngredientOption(
                label = same.map { (part, words, _) -> shortLabel(part, words) }.minWith(compareBy({ it.length }, { it }))
                    .replaceFirstChar { it.titlecase() },
                variants = same.map { it.third }.distinct()
            )
        }
        .sortedBy { plain(it.label) }
