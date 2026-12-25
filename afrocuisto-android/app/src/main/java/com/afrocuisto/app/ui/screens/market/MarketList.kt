package com.afrocuisto.app.ui.screens.market

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.afrocuisto.app.R
import com.afrocuisto.app.data.model.MarketCurrency
import com.afrocuisto.app.data.model.ShoppingItem
import com.afrocuisto.app.data.shopping.ShoppingLine
import com.afrocuisto.app.data.shopping.linesByAisle
import com.afrocuisto.app.data.shopping.linesByRecipe
import com.afrocuisto.app.data.shopping.shoppingLines
import com.afrocuisto.app.ui.components.afroSpringClickable
import com.afrocuisto.app.ui.components.rememberIsWideLayout
import com.afrocuisto.app.ui.components.rememberSmoothFlingBehavior
import com.afrocuisto.app.ui.i18n.LocalAppLanguage
import com.afrocuisto.app.ui.i18n.tr
import com.afrocuisto.app.ui.screens.recipe.PlannerColors
import com.afrocuisto.app.ui.theme.AfroBurgundy
import com.afrocuisto.app.ui.tips.AppTip
import com.afrocuisto.app.ui.tips.tipAnchor

/** Chips shown before the basket is unfolded. */
private const val BASKET_PREVIEW = 6

@Composable
internal fun MarketList(
    items: List<ShoppingItem>,
    query: String,
    byRecipe: Boolean,
    currency: MarketCurrency,
    colors: PlannerColors,
    onByRecipe: (Boolean) -> Unit,
    onAdd: () -> Unit,
    onOpen: (ShoppingLine) -> Unit,
    onToggle: (ShoppingLine) -> Unit,
    onEmptyBasket: () -> Unit,
    onFinish: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val searching = query.isNotEmpty()

    if (items.isEmpty()) {
        if (searching) {
            MarketEmpty(
                title = tr("« $query » n'est pas dans la liste", "“$query” is not on the list", "«$query» no está en la lista"),
                text = tr("Vous pouvez l'ajouter tout de suite.", "You can add it right away.", "Puedes añadirlo ahora mismo."),
                colors = colors,
                action = tr("Ajouter à la liste", "Add to the list", "Añadir a la lista"),
                onAction = onAdd
            )
        } else {
            MarketEmpty(
                title = tr("Rien à acheter pour l'instant", "Nothing to buy yet", "Nada que comprar por ahora"),
                text = tr(
                    "Ajoutez les ingrédients d'une recette depuis sa page, ou un article à la main.",
                    "Add the ingredients of a recipe from its page, or an item by hand.",
                    "Añade los ingredientes de una receta desde su página, o un artículo a mano."
                ),
                colors = colors,
                action = tr("Ajouter un article", "Add an item", "Añadir un artículo"),
                onAction = onAdd
            )
        }
        return
    }

    val all = remember(items) { shoppingLines(items) }
    val waiting = remember(items) { items.filterNot { it.isChecked } }
    val basket = remember(all) { all.filter { it.isChecked } }
    val toBuy = remember(all) { all.filterNot { it.isChecked } }
    val hasRecipes = remember(waiting) { waiting.any { !it.recipeName.isNullOrBlank() } }
    val grouped = byRecipe && hasRecipes
    val byHand = tr("Ajoutés à la main", "Added by hand", "Añadidos a mano")
    val groups = remember(waiting, toBuy, grouped, lang) {
        if (grouped) linesByRecipe(waiting).map { (recipe, lines) -> (recipe ?: byHand) to lines }
        else linesByAisle(toBuy).map { (aisle, lines) -> aisleLabel(aisle, lang) to lines }
    }

    val summary: @Composable () -> Unit = {
        if (!searching) ProgressCard(all, toBuy.size, currency, colors, onFinish)
    }
    val grouping: @Composable () -> Unit = {
        if (hasRecipes) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GroupingChip(tr("Par rayon", "By aisle", "Por sección"), !grouped, colors) { onByRecipe(false) }
                GroupingChip(tr("Par recette", "By recipe", "Por receta"), grouped, colors) { onByRecipe(true) }
            }
        }
    }
    val basketCard: @Composable () -> Unit = {
        BasketCard(basket, currency, colors, canFinish = toBuy.isNotEmpty() && !searching, onToggle, onEmptyBasket, onFinish)
    }

    val wide = rememberIsWideLayout()
    Row(Modifier.fillMaxSize()) {
        if (wide) {
            Column(
                modifier = Modifier
                    .width(380.dp)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState())
                    .padding(start = 20.dp, top = 8.dp, bottom = 90.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                summary()
                if (basket.isNotEmpty()) basketCard()
            }
        }
        LazyColumn(
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 90.dp),
            flingBehavior = rememberSmoothFlingBehavior(),
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
        ) {
            if (!wide && !searching) item(key = "summary") { summary() }
            if (hasRecipes) {
                item(key = "grouping") {
                    Box(Modifier.padding(top = if (wide || searching) 0.dp else 14.dp)) { grouping() }
                }
            }
            items(groups, key = { "group_$grouped${it.first}" }) { (title, lines) ->
                Column(
                    Modifier
                        .animateItem()
                        .padding(top = 18.dp)
                ) {
                    Text(
                        text = title,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = colors.title,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
                    )
                    Surface(shape = MarketCardShape, color = colors.card, border = BorderStroke(1.dp, colors.border)) {
                        Column(Modifier.animateContentSize(spring(stiffness = Spring.StiffnessMediumLow))) {
                            lines.forEachIndexed { index, line ->
                                if (index > 0) {
                                    HorizontalDivider(
                                        color = colors.border.copy(alpha = 0.6f),
                                        modifier = Modifier.padding(start = 54.dp)
                                    )
                                }
                                LineRow(
                                    line = line,
                                    detail = line.recipes.joinToString(", ").takeIf { !grouped },
                                    currency = currency,
                                    colors = colors,
                                    showsTip = index == 0 && title == groups.first().first,
                                    onToggle = { onToggle(line) },
                                    onOpen = { onOpen(line) }
                                )
                            }
                        }
                    }
                }
            }
            if (!wide && basket.isNotEmpty()) {
                item(key = "basket") {
                    Box(
                        Modifier
                            .animateItem()
                            .padding(top = 22.dp)
                    ) { basketCard() }
                }
            }
        }
    }
}

@Composable
private fun ProgressCard(
    lines: List<ShoppingLine>,
    left: Int,
    currency: MarketCurrency,
    colors: PlannerColors,
    onFinish: () -> Unit
) {
    val done = lines.size - left
    val progress by animateFloatAsState(
        done.toFloat() / lines.size.coerceAtLeast(1),
        spring(stiffness = Spring.StiffnessLow),
        label = "marketProgress"
    )
    val planned = lines.sumOf { it.price ?: 0.0 }
    val spent = lines.filter { it.isChecked }.sumOf { it.price ?: 0.0 }

    Surface(
        shape = MarketCardShape,
        color = colors.card,
        border = BorderStroke(1.dp, colors.border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(horizontal = 18.dp, vertical = 16.dp)) {
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = if (left == 0) {
                        tr("Tout est dans le panier", "Everything is in the basket", "Todo está en la cesta")
                    } else {
                        tr("Encore $left à acheter", "$left left to buy", "Faltan $left por comprar")
                    },
                    fontSize = 17.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = colors.title,
                    modifier = Modifier.weight(1f)
                )
                Text(text = "$done / ${lines.size}", fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = colors.muted)
            }
            Spacer(Modifier.height(12.dp))
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape)
                    .background(colors.subtle)
            ) {
                Box(
                    Modifier
                        .fillMaxWidth(progress)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(colors.accent)
                )
            }
            if (planned > 0) {
                Spacer(Modifier.height(12.dp))
                Text(
                    text = tr(
                        "${formatMarketAmount(spent, currency)} dépensés sur ${formatMarketAmount(planned, currency)} prévus",
                        "${formatMarketAmount(spent, currency)} spent of ${formatMarketAmount(planned, currency)} planned",
                        "${formatMarketAmount(spent, currency)} gastados de ${formatMarketAmount(planned, currency)} previstos"
                    ),
                    fontSize = 13.sp,
                    color = colors.muted
                )
            }
            if (left == 0) {
                Spacer(Modifier.height(14.dp))
                MarketButton(finishLabel(), onFinish, Modifier.fillMaxWidth().tipAnchor(AppTip.MARKET_FINISH))
            }
        }
    }
}

@Composable
private fun finishLabel() = tr("Terminer mes courses", "Finish shopping", "Terminar la compra")

@Composable
private fun GroupingChip(label: String, active: Boolean, colors: PlannerColors, onClick: () -> Unit) {
    Surface(
        shape = CircleShape,
        color = if (active) colors.title else colors.card,
        border = if (active) null else BorderStroke(1.dp, colors.border),
        modifier = Modifier.afroSpringClickable(onClick = onClick)
    ) {
        Text(
            text = label,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = if (active) colors.canvas else colors.muted,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
        )
    }
}

/** The whole row ticks the product; its quantity opens the details. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun LineRow(
    line: ShoppingLine,
    detail: String?,
    currency: MarketCurrency,
    colors: PlannerColors,
    showsTip: Boolean,
    onToggle: () -> Unit,
    onOpen: () -> Unit
) {
    val edit = tr("Modifier ${line.name}", "Edit ${line.name}", "Editar ${line.name}")
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                role = Role.Checkbox,
                onLongClickLabel = edit,
                onLongClick = onOpen,
                onClickLabel = tr("Mettre dans le panier", "Put in the basket", "Poner en la cesta"),
                onClick = onToggle
            )
            .heightIn(min = 58.dp)
            .padding(start = 16.dp, end = 10.dp)
    ) {
        Box(
            Modifier
                .size(24.dp)
                .border(1.5.dp, colors.muted.copy(alpha = 0.55f), CircleShape)
        )
        Column(
            Modifier
                .weight(1f)
                .padding(start = 14.dp, end = 10.dp, top = 9.dp, bottom = 9.dp)
        ) {
            Text(
                text = shortName(line.name),
                fontSize = 15.sp,
                lineHeight = 19.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.title,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (!detail.isNullOrBlank()) {
                Text(
                    text = detail,
                    fontSize = 12.5.sp,
                    lineHeight = 16.sp,
                    color = colors.muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = colors.subtle,
            modifier = Modifier
                .then(if (showsTip) Modifier.tipAnchor(AppTip.MARKET_QUANTITY) else Modifier)
                .afroSpringClickable(onClick = onOpen)
                .semantics { contentDescription = edit }
        ) {
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier
                    .heightIn(min = 40.dp)
                    .widthIn(min = 48.dp, max = 132.dp)
                    .padding(horizontal = 11.dp, vertical = 5.dp)
            ) {
                Text(
                    text = line.quantity.ifBlank { "1" },
                    fontSize = 13.5.sp,
                    lineHeight = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.title,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                line.price?.let {
                    Text(text = formatMarketAmount(it, currency), fontSize = 12.sp, lineHeight = 15.sp, color = colors.muted, maxLines = 1)
                }
            }
        }
    }
}

/** What is already bought: small chips instead of cards, so that the list only shows what is left. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BasketCard(
    lines: List<ShoppingLine>,
    currency: MarketCurrency,
    colors: PlannerColors,
    canFinish: Boolean,
    onToggle: (ShoppingLine) -> Unit,
    onEmpty: () -> Unit,
    onFinish: () -> Unit
) {
    var unfolded by rememberSaveable { mutableStateOf(false) }
    val shown = if (unfolded || lines.size <= BASKET_PREVIEW + 1) lines else lines.take(BASKET_PREVIEW)
    val hidden = lines.size - shown.size
    val total = lines.sumOf { it.price ?: 0.0 }

    Surface(shape = MarketCardShape, color = colors.subtle, modifier = Modifier.fillMaxWidth()) {
        Column(
            Modifier
                .animateContentSize(spring(stiffness = Spring.StiffnessMediumLow))
                .padding(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = tr("Dans le panier", "In the basket", "En la cesta") + " · ${lines.size}",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = colors.title,
                    modifier = Modifier.weight(1f)
                )
                if (total > 0) {
                    Text(formatMarketAmount(total, currency), fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = colors.title)
                }
            }
            Text(
                text = tr(
                    "Touchez un article pour le remettre dans la liste.",
                    "Tap an item to put it back on the list.",
                    "Toca un artículo para devolverlo a la lista."
                ),
                fontSize = 12.5.sp,
                lineHeight = 17.sp,
                color = colors.muted,
                modifier = Modifier.padding(top = 2.dp, bottom = 12.dp)
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                shown.forEach { line -> BoughtChip(line, colors) { onToggle(line) } }
                if (hidden > 0 || (unfolded && lines.size > BASKET_PREVIEW + 1)) {
                    Text(
                        text = if (hidden > 0) tr("+ $hidden autres", "+ $hidden more", "+ $hidden más")
                        else tr("Réduire", "Show less", "Ver menos"),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = colors.accent,
                        modifier = Modifier
                            .afroSpringClickable { unfolded = !unfolded }
                            .padding(horizontal = 10.dp, vertical = 10.dp)
                    )
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(top = 14.dp)
            ) {
                if (canFinish) MarketButton(finishLabel(), onFinish, Modifier.weight(1f).tipAnchor(AppTip.MARKET_FINISH))
                Text(
                    text = tr("Vider", "Empty", "Vaciar"),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.muted,
                    modifier = Modifier
                        .afroSpringClickable(onClick = onEmpty)
                        .padding(horizontal = 14.dp, vertical = 14.dp)
                )
            }
        }
    }
}

@Composable
private fun BoughtChip(line: ShoppingLine, colors: PlannerColors, onClick: () -> Unit) {
    Surface(
        shape = CircleShape,
        color = colors.card,
        modifier = Modifier.afroSpringClickable(onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = 7.dp, end = 13.dp, top = 7.dp, bottom = 7.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(20.dp)
                    .background(AfroBurgundy, CircleShape)
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_solar_check_linear),
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(12.dp)
                )
            }
            Text(
                text = shortName(line.name),
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.muted,
                textDecoration = TextDecoration.LineThrough,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .padding(start = 8.dp)
                    .widthIn(max = 190.dp)
            )
        }
    }
}
