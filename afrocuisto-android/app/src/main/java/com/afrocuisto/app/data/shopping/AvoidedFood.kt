package com.afrocuisto.app.data.shopping

/** A whole family of ingredients that can be avoided at once. The ids are stored on the device. */
enum class AvoidedFood(
    val id: String,
    val fr: String,
    val en: String,
    val es: String,
    private val isIn: (words: List<String>) -> Boolean
) {
    PEANUT("arachide", "Arachide", "Peanut", "Cacahuete", has("arachide", "cacahuete", "kuli", "koulikouli")),
    NUTS("fruits_a_coque", "Fruits à coque", "Tree nuts", "Frutos secos", { words ->
        words.any { it in setOf("amande", "cajou", "noisette", "pistache", "pecan") } ||
            words.withIndex().any { (i, word) ->
                word == "noix" && words.drop(i + 1).firstOrNull { it != "de" } !in setOf("coco", "muscade", "pebe", "palme", "cola")
            }
    }),
    SHELLFISH(
        "crustaces", "Crustacés et fruits de mer", "Shellfish", "Mariscos",
        has("crabe", "crevette", "ecrevisse", "crayfish", "langouste", "homard", "gamba", "moule", "huitre", "calamar", "poulpe")
    ),
    FISH(
        "poisson", "Poisson", "Fish", "Pescado",
        has(
            "poisson", "maquereau", "lanhouin", "tilapia", "thon", "sardine", "silure", "chinchard", "machoiron", "capitaine",
            "morue", "saumon", "anchois"
        )
    ),
    EGG("oeuf", "Œuf", "Egg", "Huevo", has("oeuf", "mayonnaise")),
    MILK("lait", "Lait", "Milk", "Leche", { words ->
        words.any { it in setOf("yaourt", "fromage", "mascarpone", "wagashi", "wagassi") } ||
            (words.any { it in setOf("lait", "creme", "beurre") } &&
                words.none { it in setOf("coco", "soja", "karite", "arachide", "amande") })
    }),
    GLUTEN("gluten", "Gluten", "Gluten", "Gluten", { words ->
        fun any(vararg names: String) = names.any { it in words }
        val otherFlour = any(
            "mais", "riz", "mil", "manioc", "igname", "niebe", "haricot", "sorgho", "soja", "coco", "fonio", "gari", "tapioca", "wassa"
        )
        any("ble", "orge", "seigle", "biscuit", "boudoir", "spaghetti", "macaroni", "biere") ||
            (any("farine", "semoule", "couscous") && !otherFlour) ||
            (any("pain") && !any("singe", "sucre")) ||
            (any("pate") && any("brisee", "feuilletee", "sablee")) ||
            (any("sauce") && any("soja"))
    }),
    SOY("soja", "Soja", "Soy", "Soja", has("soja", "tofu")),
    SESAME("sesame", "Sésame", "Sesame", "Sésamo", has("sesame", "tahini")),
    CHILLI("piment", "Piment", "Chilli", "Picante", has("piment", "habanero")),
    PORK("porc", "Porc", "Pork", "Cerdo", has("porc", "lardon", "jambon", "bacon", "chorizo", "saucisson", "echine")),
    MEAT(
        "viande", "Viande", "Meat", "Carne",
        has(
            "viande", "boeuf", "poulet", "porc", "mouton", "agneau", "chevre", "lapin", "dinde", "canard", "veau", "abat", "echine",
            "kpakpalo", "kpanman", "lardon", "jambon", "bacon", "chorizo", "saucisse", "saucisson"
        )
    ),
    ALCOHOL(
        "alcool", "Alcool", "Alcohol", "Alcohol",
        has("vin", "biere", "rhum", "marnier", "cognac", "sodabi", "whisky", "vodka", "liqueur")
    );

    fun isIn(ingredient: String): Boolean =
        // What is between brackets counts here: "Huile végétale (arachide ou tournesol)".
        isIn(ingredientWords(ingredient.replace('(', ' ').replace(')', ' ')))

    companion object {
        fun fromId(id: String): AvoidedFood? = entries.firstOrNull { it.id == id }
    }
}

private fun has(vararg names: String): (List<String>) -> Boolean = { words -> names.any { it in words } }
