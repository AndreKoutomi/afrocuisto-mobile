package com.afrocuisto.app.ui.screens.market

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.afrocuisto.app.R
import com.afrocuisto.app.data.model.MarketCurrency
import com.afrocuisto.app.data.model.ShoppingItem
import com.afrocuisto.app.data.repository.AppLanguage
import com.afrocuisto.app.data.repository.ShoppingRepository
import com.afrocuisto.app.data.repository.ShoppingSnapshot
import com.afrocuisto.app.data.shopping.Aisles
import com.afrocuisto.app.data.shopping.ShoppingLine
import com.afrocuisto.app.data.shopping.plain
import com.afrocuisto.app.data.shopping.withoutWater
import com.afrocuisto.app.ui.components.AfroHapticKind
import com.afrocuisto.app.ui.components.AfroNoticeBar
import com.afrocuisto.app.ui.components.AutoFitButtonText
import com.afrocuisto.app.ui.components.EditorialPageHeader
import com.afrocuisto.app.ui.components.EditorialSearchButton
import com.afrocuisto.app.ui.components.EditorialSearchReveal
import com.afrocuisto.app.ui.components.afroSpringClickable
import com.afrocuisto.app.ui.components.rememberAfroHaptics
import com.afrocuisto.app.ui.i18n.LocalAppLanguage
import com.afrocuisto.app.ui.i18n.tr
import com.afrocuisto.app.ui.i18n.trLang
import com.afrocuisto.app.ui.screens.recipe.PlannerColors
import com.afrocuisto.app.ui.screens.recipe.rememberPlannerColors
import com.afrocuisto.app.ui.theme.AfroBurgundy
import com.afrocuisto.app.ui.tips.AppTip
import com.afrocuisto.app.ui.tips.tipAnchor
import kotlinx.coroutines.delay

internal val MarketCardShape = RoundedCornerShape(24.dp)

/** Name without the details between brackets, which stay visible in the recipe and in the item sheet. */
internal fun shortName(name: String): String = name.substringBefore("(").trim().ifEmpty { name.trim() }

internal fun aisleLabel(aisle: String, lang: AppLanguage): String = when (aisle) {
    Aisles.VEGETABLES -> trLang(lang, "Fruits et légumes", "Fruit and vegetables", "Frutas y verduras")
    Aisles.MEAT_FISH -> trLang(lang, "Viandes et poissons", "Meat and fish", "Carnes y pescados")
    Aisles.DAIRY -> trLang(lang, "Crèmerie et œufs", "Dairy and eggs", "Lácteos y huevos")
    Aisles.CEREALS -> trLang(lang, "Céréales et farines", "Grains and flours", "Cereales y harinas")
    Aisles.PANTRY -> trLang(lang, "Huiles et conserves", "Oils and tins", "Aceites y conservas")
    Aisles.SPICES -> trLang(lang, "Épices et terroir", "Spices and local products", "Especias y productos locales")
    Aisles.SWEET -> trLang(lang, "Sucre et pâtisserie", "Sugar and baking", "Azúcar y repostería")
    else -> aisle
}

internal fun articleCount(count: Int, lang: AppLanguage): String =
    if (count == 1) trLang(lang, "1 article", "1 item", "1 artículo")
    else trLang(lang, "$count articles", "$count items", "$count artículos")

internal fun formatMarketAmount(amount: Double, currency: MarketCurrency): String = currency.format(amount)

private data class MarketNotice(val text: String, val undoTo: ShoppingSnapshot? = null)

/** What the item sheet is open on. */
internal sealed interface MarketSheetTarget {
    data class New(val name: String) : MarketSheetTarget
    data class Existing(val line: ShoppingLine) : MarketSheetTarget
}

private fun ShoppingItem.matches(query: String): Boolean =
    query in plain(name) || query in plain(recipeName.orEmpty()) || query in plain(category)

@Composable
fun MarketScreen(repository: ShoppingRepository = remember { ShoppingRepository() }) {
    val colors = rememberPlannerColors()
    val lang = LocalAppLanguage.current
    val haptics = rememberAfroHaptics()

    val storedItems by repository.items.collectAsState()
    val storedArchived by repository.archivedItems.collectAsState()
    val items = remember(storedItems) { withoutWater(storedItems) }
    val archived = remember(storedArchived) { withoutWater(storedArchived) }
    val currency by repository.currency.collectAsState()

    var showHistory by rememberSaveable { mutableStateOf(false) }
    var byRecipe by rememberSaveable { mutableStateOf(false) }
    var searchOpen by remember { mutableStateOf(false) }
    var search by remember { mutableStateOf("") }
    var sheet by remember { mutableStateOf<MarketSheetTarget?>(null) }
    var confirmClearHistory by remember { mutableStateOf(false) }

    var notice by remember { mutableStateOf<MarketNotice?>(null) }
    LaunchedEffect(notice) {
        if (notice != null) {
            delay(6_000L)
            notice = null
        }
    }
    fun change(text: String, action: () -> Unit) {
        val before = repository.snapshot()
        action()
        notice = MarketNotice(text, before)
    }

    val query = plain(search.trim())
    val shownItems = remember(items, query) { if (query.isEmpty()) items else items.filter { it.matches(query) } }
    val shownArchived = remember(archived, query) { if (query.isEmpty()) archived else archived.filter { it.matches(query) } }

    Box(
        Modifier
            .fillMaxSize()
            .background(colors.canvas)
    ) {
        Column(Modifier.fillMaxSize()) {
            EditorialPageHeader(
                title = tr("Ma liste", "My list", "Mi lista"),
                trailingAction = {
                    EditorialSearchButton(
                        open = searchOpen,
                        onToggle = {
                            searchOpen = !searchOpen
                            if (!searchOpen) search = ""
                        }
                    )
                    if (!showHistory) {
                        Spacer(Modifier.width(8.dp))
                        Surface(
                            shape = CircleShape,
                            color = AfroBurgundy,
                            modifier = Modifier
                                .size(42.dp)
                                .tipAnchor(AppTip.MARKET_ADD)
                                .afroSpringClickable(pressedScale = 0.88f) { sheet = MarketSheetTarget.New(search.trim()) }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_solar_add_linear),
                                    contentDescription = tr("Ajouter un article", "Add an item", "Añadir un artículo"),
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            ) {
                EditorialSearchReveal(
                    open = searchOpen,
                    value = search,
                    onValueChange = { search = it },
                    onClose = { searchOpen = false },
                    placeholder = if (showHistory) {
                        tr("Rechercher dans les achats", "Search past purchases", "Buscar en las compras")
                    } else {
                        tr("Rechercher ou ajouter", "Search or add", "Buscar o añadir")
                    }
                )
            }

            Segments(
                labels = listOf(
                    tr("À acheter", "To buy", "Por comprar"),
                    tr("Achats passés", "Past purchases", "Compras pasadas")
                ),
                selected = if (showHistory) 1 else 0,
                colors = colors,
                onSelect = { showHistory = it == 1 },
                modifier = Modifier
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 6.dp)
            )

            AnimatedContent(
                targetState = showHistory,
                transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(160)) },
                label = "marketTab",
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) { history ->
                if (history) {
                    MarketHistory(
                        archived = shownArchived,
                        searching = query.isNotEmpty(),
                        currency = currency,
                        colors = colors,
                        onBuyAgain = { ids ->
                            val before = repository.snapshot()
                            val added = repository.buyAgain(ids)
                            haptics.actionSuccess()
                            notice = if (added == 0) {
                                MarketNotice(
                                    trLang(lang, "Déjà dans votre liste", "Already on your list", "Ya está en tu lista")
                                )
                            } else {
                                MarketNotice(
                                    trLang(
                                        lang,
                                        "${articleCount(added, lang)} dans votre liste",
                                        "${articleCount(added, lang)} on your list",
                                        "${articleCount(added, lang)} en tu lista"
                                    ),
                                    undoTo = before
                                )
                            }
                        },
                        onDelete = { ids ->
                            haptics.destructiveTick()
                            change(trLang(lang, "Achat supprimé", "Purchase deleted", "Compra eliminada")) {
                                repository.deleteArchived(ids)
                            }
                        },
                        onClear = { confirmClearHistory = true }
                    )
                } else {
                    MarketList(
                        items = shownItems,
                        query = search.trim(),
                        byRecipe = byRecipe,
                        currency = currency,
                        colors = colors,
                        onByRecipe = { byRecipe = it },
                        onAdd = { sheet = MarketSheetTarget.New(search.trim()) },
                        onOpen = { sheet = MarketSheetTarget.Existing(it) },
                        onToggle = { line ->
                            val bought = !line.isChecked
                            haptics.toggleSwitch(bought)
                            val name = shortName(line.name)
                            if (bought) {
                                change(trLang(lang, "$name dans le panier", "$name in the basket", "$name en la cesta")) {
                                    repository.setChecked(line.ids, true)
                                }
                            } else {
                                notice = null
                                repository.setChecked(line.ids, false)
                            }
                        },
                        onEmptyBasket = {
                            haptics.destructiveTick()
                            change(trLang(lang, "Panier vidé", "Basket emptied", "Cesta vaciada")) {
                                repository.clearCheckedItems()
                            }
                        },
                        onFinish = {
                            haptics.actionSuccess()
                            change(
                                trLang(
                                    lang,
                                    "Courses rangées dans les achats passés",
                                    "Moved to past purchases",
                                    "Guardado en compras pasadas"
                                )
                            ) { repository.archiveCheckedItems() }
                        }
                    )
                }
            }
        }

        var lastNotice by remember { mutableStateOf<MarketNotice?>(null) }
        LaunchedEffect(notice) { notice?.let { lastNotice = it } }
        AnimatedVisibility(
            visible = notice != null,
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 20.dp, vertical = 14.dp)
        ) {
            (notice ?: lastNotice)?.let { shown ->
                AfroNoticeBar(
                    text = shown.text,
                    action = tr("Annuler", "Undo", "Deshacer").takeIf { shown.undoTo != null },
                    onAction = {
                        haptics.selectionTick()
                        notice = null
                        shown.undoTo?.let(repository::restore)
                    }
                )
            }
        }
    }

    sheet?.let { target ->
        MarketItemSheet(
            target = target,
            currency = currency,
            colors = colors,
            onDismiss = { sheet = null },
            onSave = { name, quantity, aisle, price ->
                haptics.actionSuccess()
                when (target) {
                    is MarketSheetTarget.New -> repository.addItem(name, quantity, aisle, price = price)
                    is MarketSheetTarget.Existing -> repository.updateLine(target.line, name, quantity, aisle, price)
                }
                search = ""
                searchOpen = false
                sheet = null
            },
            onDelete = { line ->
                haptics.destructiveTick()
                val name = shortName(line.name)
                change(trLang(lang, "$name retiré de la liste", "$name removed", "$name eliminado")) {
                    repository.deleteItems(line.ids)
                }
                sheet = null
            }
        )
    }

    if (confirmClearHistory) {
        AlertDialog(
            onDismissRequest = { confirmClearHistory = false },
            shape = RoundedCornerShape(28.dp),
            containerColor = colors.card,
            title = {
                Text(
                    tr("Effacer tous les achats passés ?", "Clear all past purchases?", "¿Borrar todas las compras?"),
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    tr(
                        "L'historique et ses montants seront supprimés.",
                        "The history and its amounts will be deleted.",
                        "Se eliminará el historial con sus importes."
                    )
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        haptics.destructiveTick()
                        repository.clearArchives()
                        confirmClearHistory = false
                    }
                ) { AutoFitButtonText(tr("Effacer", "Clear", "Borrar"), color = Color(0xFFDC2626), fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { confirmClearHistory = false }) {
                    AutoFitButtonText(tr("Annuler", "Cancel", "Cancelar"), color = colors.title)
                }
            }
        )
    }
}

@Composable
private fun Segments(
    labels: List<String>,
    selected: Int,
    colors: PlannerColors,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(shape = CircleShape, color = colors.subtle, modifier = modifier.widthIn(max = 460.dp)) {
        Row(Modifier.padding(4.dp)) {
            labels.forEachIndexed { index, label ->
                val active = index == selected
                val background by animateColorAsState(
                    if (active) AfroBurgundy else Color.Transparent,
                    tween(200),
                    label = "marketSegment"
                )
                Surface(
                    shape = CircleShape,
                    color = background,
                    modifier = Modifier
                        .weight(1f)
                        .afroSpringClickable(pressedScale = 0.97f, haptic = AfroHapticKind.SELECTION) { onSelect(index) }
                ) {
                    Text(
                        text = label,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (active) Color.White else colors.muted,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        modifier = Modifier.padding(vertical = 9.dp)
                    )
                }
            }
        }
    }
}

@Composable
internal fun MarketEmpty(
    title: String,
    text: String,
    colors: PlannerColors,
    action: String? = null,
    onAction: () -> Unit = {}
) {
    Box(
        Modifier
            .fillMaxSize()
            .padding(horizontal = 36.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.widthIn(max = 380.dp)
        ) {
            Text(title, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = colors.title, textAlign = TextAlign.Center)
            Text(text, fontSize = 14.sp, lineHeight = 20.sp, color = colors.muted, textAlign = TextAlign.Center)
            if (action != null) {
                Spacer(Modifier.height(8.dp))
                MarketButton(action, onAction)
            }
        }
    }
}

@Composable
internal fun MarketButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = CircleShape,
        colors = ButtonDefaults.buttonColors(containerColor = AfroBurgundy, contentColor = Color.White),
        modifier = modifier.height(50.dp)
    ) {
        AutoFitButtonText(text = text, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = Color.White, maxLines = 1)
    }
}
