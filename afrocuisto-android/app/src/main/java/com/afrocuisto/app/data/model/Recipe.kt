package com.afrocuisto.app.data.model

import kotlinx.serialization.Serializable

@Serializable
data class Ingredient(
    val name: String = "",
    val amount: String = "",
    val unit: String = "",
    val isOptional: Boolean = false,
    val substitute: String? = null
)

@Serializable
data class Recipe(
    val id: String = "",
    val name: String = "",
    val alias: String? = null,
    val region: String = "",
    val category: String = "",
    val difficulty: String = "Facile",
    val prepTime: String = "15 min",
    val cookTime: String = "30 min",
    val image: String = "",
    val ingredients: List<Ingredient> = emptyList(),
    val techniqueTitle: String? = null,
    val techniqueDescription: String? = null,
    val description: String? = null,
    val steps: List<String> = emptyList(),
    val diasporaSubstitutes: String? = null,
    val suggestedSides: List<String>? = null,
    val benefits: String? = null,
    val pedagogicalNote: String? = null,
    val type: String? = null,
    val base: String? = null,
    val isFeatured: Boolean = false,
    val style: String? = null,
    val origineHumaine: String? = null,
    val videoUrl: String? = null,
    /** Average of the users' reviews, 0 while nobody has rated the recipe. */
    val rating: Double = 0.0,
    /** Number of reviews behind [rating]. */
    val ratingCount: Int = 0,
    /** Shown on the children's page and nowhere else. */
    val isKids: Boolean = false,
    /** On the children's page as well. Null while the server does not know this column. */
    val showInKids: Boolean? = null,
    /** "meal", "snack" or "drink". Null: worked out from the category. */
    val kidsMoment: String? = null,
    /** In years. */
    val kidsMinAge: Int? = null,
    val kidsNote: String? = null
)

fun Recipe.compactPrepTime(fallback: String = "15 min"): String =
    prepTime
        .substringBefore("(")
        .substringBefore("+")
        .substringBefore("·")
        .substringBefore("/")
        .trim()
        .ifBlank { prepTime.trim().ifBlank { fallback } }

/** The rating as shown: "4,5", or "0" while nobody has rated the recipe. */
val Recipe.ratingLabel: String
    get() = if (ratingCount <= 0) "0" else String.format(java.util.Locale.FRANCE, "%.1f", rating)
