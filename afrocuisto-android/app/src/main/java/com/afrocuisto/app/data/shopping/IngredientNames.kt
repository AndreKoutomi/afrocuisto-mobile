package com.afrocuisto.app.data.shopping

import java.text.Normalizer
import java.util.Locale

private val MARKS = Regex("\\p{Mn}+")
private val PARENTHESES = Regex("\\([^)]*\\)")
private val NOT_A_WORD = Regex("[^a-z0-9]+")

/** Lowercase, without accents nor ligatures. */
internal fun plain(text: String): String =
    MARKS.replace(Normalizer.normalize(text.lowercase(Locale.FRENCH).replace("œ", "oe"), Normalizer.Form.NFD), "")

private fun singular(word: String): String =
    if (word.length > 3 && (word.endsWith("s") || word.endsWith("x")) && word !in setOf("riz", "mais", "noix", "pois", "ananas", "frais", "anis")) {
        word.dropLast(1)
    } else word

/** The words of an ingredient, singular, without what is between brackets. */
internal fun ingredientWords(name: String): List<String> =
    plain(PARENTHESES.replace(name, " ")).split(NOT_A_WORD).filter { it.isNotEmpty() }.map(::singular)

/** Words that describe the state of a product without changing what is bought. */
private val STATE_WORDS = setOf(
    "frais", "fraiche", "moyen", "moyenne", "bien", "mur", "mure", "fin", "fine", "ferme", "bio", "nettoye", "tendre",
    "de", "d", "du", "des", "la", "le", "l", "et", "en"
)

/** Same key, same product at the market: "Oignons moyens" and "Oignon", "Gousses d'ail" and "Ail". */
fun ingredientKey(name: String): String {
    val words = ingredientWords(name)
    // "Entier" says nothing about a chilli, but whole milk is not skimmed milk.
    val milk = "lait" in words || "creme" in words
    val kept = words.filter { it !in STATE_WORDS && (milk || it != "entier") }
    val core = if (kept.size == 2 && kept[0] == "gousse" && kept[1] == "ail") listOf("ail") else kept
    return core.ifEmpty { words }.joinToString(" ").ifEmpty { plain(name).trim() }
}

/** How much an ingredient needs to be bought. */
enum class Need {
    /** Water: every kitchen has it, it never goes on the list. */
    ALWAYS_THERE,

    /** Salt, pepper: usually in the cupboard, listed only when asked for one by one. */
    USUALLY_THERE,
    TO_BUY
}

private val SOLD_WATERS = setOf("fleur", "rose", "coco", "vie", "gazeuse", "petillante")
private val PLAIN_SALT = setOf("sel", "fin", "gros", "de", "table", "cuisine", "marin")
private val PLAIN_PEPPER = setOf("poivre", "noir", "moulu", "du", "moulin", "en", "grain")

fun needOf(name: String): Need {
    val words = ingredientWords(name)
    val first = words.firstOrNull() ?: return Need.TO_BUY
    if (first == "eau" && words.none { it in SOLD_WATERS } || first == "glacon") return Need.ALWAYS_THERE
    // "Sel fin ou bouillon": the first choice is enough. "Sel et bouillon": the stock still has to be bought.
    val parts = plain(PARENTHESES.replace(name, " ")).split(" et ").map { ingredientWords(it.substringBefore(" ou ")) }
    val inCupboard = parts.all { part ->
        (part.firstOrNull() == "sel" && PLAIN_SALT.containsAll(part)) ||
            (part.firstOrNull() == "poivre" && PLAIN_PEPPER.containsAll(part))
    }
    return if (inCupboard) Need.USUALLY_THERE else Need.TO_BUY
}

/** Shelves of the market, in the order of a shopping trip. The labels are stored with the items. */
object Aisles {
    const val VEGETABLES = "Légumes & Frais"
    const val MEAT_FISH = "Viandes & Poissons"
    const val DAIRY = "Crèmerie & Œufs"
    const val CEREALS = "Céréales & Féculents"
    const val PANTRY = "Huiles & Conserves"
    const val SPICES = "Épices & Terroir"
    const val SWEET = "Sucre & Pâtisserie"

    val all = listOf(VEGETABLES, MEAT_FISH, DAIRY, CEREALS, PANTRY, SPICES, SWEET)
}

private val AISLE_BY_WORD: Map<String, String> = buildMap {
    fun shelf(aisle: String, words: String) = words.split(" ").forEach { word -> put(word, aisle) }
    shelf(
        Aisles.MEAT_FISH,
        "viande boeuf poulet porc mouton agneau chevre abat echine peau kpakpalo sang poisson maquereau crabe crevette " +
            "ecrevisse crayfish lanhouin tilapia dinde lapin saucisse thon sardine silure"
    )
    shelf(Aisles.DAIRY, "lait creme beurre yaourt mascarpone oeuf fromage margarine")
    shelf(
        Aisles.CEREALS,
        "farine riz gari semoule mais haricot niebe vouandzou fecule amidon maizena tapioca mil sorgho couscous attieke pate " +
            "spaghetti lentille pain bambara"
    )
    shelf(Aisles.PANTRY, "huile concentre puree soja vinaigre mayonnaise ketchup")
    shelf(
        Aisles.SPICES,
        "sel poivre cannelle muscade girofle laurier afitin soumbala moutarde cube bouillon assaisonnement pebe njansang " +
            "djansan akpi rondelle potasse bicarbonate bissap baobab singe calotropi tamarin assrokouin kuli koulikouli " +
            "arachide goussi courge epice curry thym cumin"
    )
    shelf(
        Aisles.SWEET,
        "sucre chocolat cacao levure vanille amande biscuit boudoir cafe miel rhum marnier sirop oranger confiture glace"
    )
    shelf(
        Aisles.VEGETABLES,
        "tomate oignon ail piment gingembre gombo citron ananas mangue pomme goyave cerise pasteque banane plantain igname " +
            "manioc menthe basilic celeri poireau epinard adem feuille carotte aubergine poivron chou zeste orange palme " +
            "legume persil avocat papaye concombre salade patate"
    )
}

/** True when the first word names something sold, and not only a colour or a cut. */
internal fun isProduct(name: String): Boolean = ingredientWords(name).any { it in AISLE_BY_WORD }

/** Shelf where an ingredient is found. */
fun aisleOf(name: String): String {
    val words = ingredientWords(name)
    fun has(vararg any: String) = any.any { it in words }
    val first = words.firstOrNull()
    val dried = has("poudre", "moulu", "sec", "seche", "sechee")
    return when {
        first == "huile" -> Aisles.PANTRY
        first == "jus" -> Aisles.VEGETABLES
        first == "farine" || first == "fecule" -> Aisles.CEREALS
        first == "eau" -> if (has("fleur", "rose")) Aisles.SWEET else Aisles.PANTRY
        first == "extrait" -> Aisles.SWEET
        first == "pate" && has("feuilletee", "brisee", "sablee") -> Aisles.SWEET
        first == "pate" && has("arachide", "tomate") -> Aisles.PANTRY
        first == "pate" && has("tamarin") -> Aisles.SPICES
        first == "noix" && has("coco") -> Aisles.SWEET
        first == "graine" && has("palme") -> Aisles.VEGETABLES
        first == "tige" && has("sorgho") -> Aisles.SPICES
        first == "feuille" -> if (has("laurier", "akpi", "calotropi")) Aisles.SPICES else Aisles.VEGETABLES
        has("singe") -> Aisles.SPICES
        dried && has("piment", "ail", "gingembre", "oignon") -> Aisles.SPICES
        else -> words.firstNotNullOfOrNull { AISLE_BY_WORD[it] } ?: Aisles.SPICES
    }
}
