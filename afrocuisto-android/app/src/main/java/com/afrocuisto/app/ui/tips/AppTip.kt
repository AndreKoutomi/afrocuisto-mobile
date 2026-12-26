package com.afrocuisto.app.ui.tips

import com.afrocuisto.app.data.repository.AppLanguage
import com.afrocuisto.app.ui.i18n.trLang

/** What the user is looking at. A tip only ever shows on its own surface. */
enum class TipSurface { HOME, RECIPES, RECIPE, STEPS, MARKET, COMMUNITY, CHEF, PLANNER, PROFILE, KIDS }

class TipText(private val fr: String, private val en: String, private val es: String) {
    fun forLanguage(language: AppLanguage): String = trLang(language, fr, en, es)
}

/**
 * Every feature comes with its tip, listed here and tied to its element with [tipAnchor]. In the order they are offered on each surface.
 * [id] is stored on the device once the tip was seen: never rename it.
 * [since] is the version code that brings the feature: someone who updates the app is offered the tips of
 * what is new to them, and nothing about what they already used.
 * [cornerDp] is the corner radius of the element the tip points at.
 */
enum class AppTip(
    val id: String,
    val surface: TipSurface,
    val since: Int,
    val title: TipText,
    val body: TipText,
    val cornerDp: Int = 28
) {
    HOME_SEARCH(
        "home_search", TipSurface.HOME, since = 1,
        TipText("Trouvez votre plat", "Find your dish", "Encuentra tu plato"),
        TipText(
            "Cherchez par nom, par pays, ou avec un ingrédient que vous avez déjà.",
            "Search by name, by country, or with an ingredient you already have.",
            "Busca por nombre, por país o con un ingrediente que ya tienes."
        )
    ),
    HOME_MAGIC_FRIDGE(
        "home_magic_fridge", TipSurface.HOME, since = 1,
        TipText("Pas d'idée pour ce soir ?", "No idea for tonight?", "¿Sin ideas para esta noche?"),
        TipText(
            "Dites au Frigo Magique ce qu'il vous reste : il trouve quoi cuisiner.",
            "Tell the Magic Fridge what you have left: it finds what to cook.",
            "Dile a la Nevera Mágica lo que te queda: encontrará qué cocinar."
        )
    ),
    RECIPES_PLANNER(
        "recipes_planner", TipSurface.RECIPES, since = 1,
        TipText("Planifiez vos repas", "Plan your meals", "Planifica tus comidas"),
        TipText(
            "Choisissez à l'avance ce que vous cuisinerez chaque jour.",
            "Choose in advance what you will cook each day.",
            "Elige con antelación lo que cocinarás cada día."
        )
    ),
    RECIPE_RATING(
        "recipe_rating", TipSurface.RECIPE, since = 118,
        TipText("La note de la communauté", "The community's rating", "La nota de la comunidad"),
        TipText(
            "C'est la moyenne des avis laissés dans Kokot. Touchez-la pour donner vos étoiles : elles comptent pour tous.",
            "It is the average of the reviews left in Kokot. Tap it to give your stars: they count for everyone.",
            "Es la media de las opiniones dejadas en Kokot. Tócala para dar tus estrellas: cuentan para todos."
        )
    ),
    RECIPE_SERVINGS(
        "recipe_servings", TipSurface.RECIPE, since = 1,
        TipText("Combien serez-vous ?", "How many of you?", "¿Cuántos seréis?"),
        TipText(
            "Changez le nombre de personnes : les quantités se recalculent.",
            "Change the number of people: the quantities adjust.",
            "Cambia el número de personas: las cantidades se recalculan."
        )
    ),
    RECIPE_INGREDIENTS(
        "recipe_ingredients", TipSurface.RECIPE, since = 1,
        TipText("Il vous manque quelque chose ?", "Missing something?", "¿Te falta algo?"),
        TipText(
            "Cochez les ingrédients à acheter, puis ajoutez-les à votre liste de courses.",
            "Tick the ingredients to buy, then add them to your shopping list.",
            "Marca los ingredientes que comprar y añádelos a tu lista."
        )
    ),
    RECIPE_STEPS(
        "recipe_steps", TipSurface.RECIPE, since = 1,
        TipText("Prêt à cuisiner ?", "Ready to cook?", "¿Listo para cocinar?"),
        TipText(
            "Ouvrez une phase pour suivre les étapes une par une.",
            "Open a phase to follow the steps one by one.",
            "Abre una fase para seguir los pasos uno a uno."
        ),
        cornerDp = 20
    ),
    STEPS_VOICE(
        "steps_voice", TipSurface.STEPS, since = 1,
        TipText("Gardez les mains libres", "Keep your hands free", "Mantén las manos libres"),
        TipText(
            "Kokot lit les étapes à voix haute. Dites « suivant » pour avancer.",
            "Kokot reads the steps aloud. Say “next” to move on.",
            "Kokot lee los pasos en voz alta. Di «suivant» para avanzar."
        ),
        cornerDp = 24
    ),
    STEPS_TIMER(
        "steps_timer", TipSurface.STEPS, since = 1,
        TipText("Rien ne brûlera", "Nothing will burn", "Nada se quemará"),
        TipText(
            "Réglez la durée et lancez le minuteur. Il continue même si vous quittez l'app.",
            "Set the time and start the timer. It keeps going even if you leave the app.",
            "Ajusta el tiempo e inicia el temporizador. Sigue aunque salgas de la app."
        )
    ),
    MARKET_ADD(
        "market_add", TipSurface.MARKET, since = 1,
        TipText("Votre liste de courses", "Your shopping list", "Tu lista de la compra"),
        TipText(
            "Ajoutez un produit et son prix : Kokot calcule le total du marché.",
            "Add a product and its price: Kokot works out the total.",
            "Añade un producto y su precio: Kokot calcula el total."
        )
    ),
    MARKET_QUANTITY(
        "market_quantity", TipSurface.MARKET, since = 113,
        TipText("Ajustez en un geste", "Adjust in one tap", "Ajusta con un toque"),
        TipText(
            "Touchez la quantité pour la changer ou noter un prix. Touchez la ligne une fois l'article acheté.",
            "Tap the quantity to change it or note a price. Tap the row once the item is bought.",
            "Toca la cantidad para cambiarla o anotar un precio. Toca la fila cuando lo hayas comprado."
        ),
        cornerDp = 14
    ),
    MARKET_FINISH(
        "market_finish", TipSurface.MARKET, since = 113,
        TipText("Courses terminées ?", "All done shopping?", "¿Compra terminada?"),
        TipText(
            "Rangez vos achats dans l'historique : vous pourrez les racheter en un geste.",
            "Move your purchases to the history: you can buy them again in one tap.",
            "Guarda tus compras en el historial: podrás repetirlas con un toque."
        )
    ),
    COMMUNITY_POST(
        "community_post", TipSurface.COMMUNITY, since = 1,
        TipText("Montrez vos plats", "Show your dishes", "Muestra tus platos"),
        TipText(
            "Partagez une photo, une astuce ou une question avec les autres cuisiniers.",
            "Share a photo, a tip or a question with other cooks.",
            "Comparte una foto, un truco o una pregunta con otros cocineros."
        )
    ),
    PLANNER_ADD(
        "planner_add", TipSurface.PLANNER, since = 113,
        TipText("Composez votre journée", "Plan your day", "Organiza tu día"),
        TipText(
            "Ajoutez un ou plusieurs plats à chaque repas, pour le jour choisi.",
            "Add one or more dishes to each meal of the chosen day.",
            "Añade uno o varios platos a cada comida del día elegido."
        )
    ),
    PLANNER_DISH(
        "planner_dish", TipSurface.PLANNER, since = 113,
        TipText("Changez d'avis librement", "Change your mind freely", "Cambia de idea sin problema"),
        TipText(
            "Réglez le nombre de personnes, déplacez le plat ou copiez-le à un autre jour.",
            "Set the number of people, move the dish or copy it to another day.",
            "Ajusta el número de personas, mueve el plato o cópialo a otro día."
        )
    ),
    PLANNER_SHOPPING(
        "planner_shopping", TipSurface.PLANNER, since = 113,
        TipText("Vos courses sont prêtes", "Your shopping is ready", "Tu compra está lista"),
        TipText(
            "Envoyez les ingrédients de la semaine dans votre liste, déjà additionnés.",
            "Send the ingredients of the week to your list, already added up.",
            "Envía los ingredientes de la semana a tu lista, ya sumados."
        ),
        cornerDp = 24
    ),
    PROFILE_AVOID(
        "profile_avoid", TipSurface.PROFILE, since = 113,
        TipText("Allergie ou préférence ?", "Allergy or preference?", "¿Alergia o preferencia?"),
        TipText(
            "Cherchez dans tous les ingrédients ce que vous évitez : les recettes qui en contiennent vous le signaleront.",
            "Search all the ingredients for what you avoid: recipes that contain it will tell you.",
            "Busca entre todos los ingredientes lo que evitas: las recetas que lo contienen te avisarán."
        ),
        cornerDp = 14
    ),
    PROFILE_CURRENCY(
        "profile_currency", TipSurface.PROFILE, since = 113,
        TipText("Vos prix, votre monnaie", "Your prices, your money", "Tus precios, tu moneda"),
        TipText(
            "Choisissez dans la liste la devise de vos courses.",
            "Pick from the list the currency you shop with.",
            "Elige en la lista la moneda de tus compras."
        ),
        cornerDp = 14
    ),
    PROFILE_UPDATE(
        "profile_update", TipSurface.PROFILE, since = 113,
        TipText("Quoi de neuf ?", "What's new?", "¿Qué hay de nuevo?"),
        TipText(
            "Lisez ici les nouveautés de chaque version avant de l'installer.",
            "Read here what each version brings before you install it.",
            "Lee aquí las novedades de cada versión antes de instalarla."
        ),
        cornerDp = 14
    ),
    PROFILE_ONE_DEVICE(
        "profile_one_device", TipSurface.PROFILE, since = 116,
        TipText("Un seul appareil à la fois", "One device at a time", "Un solo dispositivo a la vez"),
        TipText(
            "Si vous ouvrez votre compte ailleurs, il se ferme aussitôt ici.",
            "If you open your account elsewhere, it closes here right away.",
            "Si abres tu cuenta en otro lugar, se cierra aquí al instante."
        ),
        cornerDp = 24
    ),
    CHEF_LIVE(
        "chef_live", TipSurface.CHEF, since = 1,
        TipText("Parlez-lui de vive voix", "Talk to it out loud", "Háblale en voz alta"),
        TipText(
            "Lancez une conversation en direct avec le Chef, sans rien écrire.",
            "Start a live conversation with the Chef, without typing.",
            "Inicia una conversación en directo con el Chef, sin escribir."
        )
    ),
    KIDS_MOMENTS(
        "kids_moments", TipSurface.KIDS, since = 113,
        TipText("Repas, goûter ou boisson ?", "Meal, snack or drink?", "¿Comida, merienda o bebida?"),
        TipText(
            "Choisissez le moment : la page ne garde que les plats qui conviennent à vos enfants.",
            "Choose the moment: the page keeps only the dishes that suit your children.",
            "Elige el momento: la página solo muestra los platos adecuados para tus hijos."
        ),
        cornerDp = 24
    )
}

/**
 * The tip to offer among those [ready] (seen by nobody yet, and whose element is on screen).
 * The one already shown stays as long as it can, so scrolling never swaps one tip for another.
 */
internal fun chooseTip(surface: TipSurface?, shown: AppTip?, ready: (AppTip) -> Boolean): AppTip? {
    if (surface == null) return null
    if (shown != null && shown.surface == surface && ready(shown)) return shown
    return AppTip.entries.firstOrNull { it.surface == surface && ready(it) }
}

internal data class TipPlacement(val x: Int, val y: Int, val below: Boolean, val arrowX: Float)

/**
 * Where the bubble goes, in pixels: under the element when there is room above [bottomLimit], over it
 * otherwise. It stays inside the side margins while its arrow keeps pointing at the element.
 */
internal fun placeTip(
    anchorLeft: Float,
    anchorTop: Float,
    anchorRight: Float,
    anchorBottom: Float,
    bubbleWidth: Int,
    bubbleHeight: Int,
    hostWidth: Int,
    topLimit: Int,
    bottomLimit: Int,
    margin: Int,
    gap: Int,
    arrowInset: Int
): TipPlacement {
    val center = (anchorLeft + anchorRight) / 2f
    val maxX = (hostWidth - margin - bubbleWidth).coerceAtLeast(margin)
    val x = (center - bubbleWidth / 2f).toInt().coerceIn(margin, maxX)
    val roomBelow = bottomLimit - (anchorBottom + gap + bubbleHeight)
    val roomAbove = anchorTop - gap - bubbleHeight - topLimit
    val below = roomBelow >= 0f || roomBelow >= roomAbove
    val y = if (below) anchorBottom + gap else anchorTop - gap - bubbleHeight
    val lastArrow = (bubbleWidth - arrowInset).coerceAtLeast(arrowInset).toFloat()
    return TipPlacement(x, y.toInt(), below, (center - x).coerceIn(arrowInset.toFloat(), lastArrow))
}
