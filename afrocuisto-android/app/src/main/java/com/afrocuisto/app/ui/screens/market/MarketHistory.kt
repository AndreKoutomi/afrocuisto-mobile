package com.afrocuisto.app.ui.screens.market

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.afrocuisto.app.R
import com.afrocuisto.app.data.model.MarketCurrency
import com.afrocuisto.app.data.model.ShoppingItem
import com.afrocuisto.app.data.shopping.shoppingLines
import com.afrocuisto.app.ui.components.afroSpringClickable
import com.afrocuisto.app.ui.components.rememberSmoothFlingBehavior
import com.afrocuisto.app.ui.i18n.LocalAppLanguage
import com.afrocuisto.app.ui.i18n.tr
import com.afrocuisto.app.ui.screens.recipe.PlannerColors
import com.afrocuisto.app.ui.screens.recipe.capitalized
import com.afrocuisto.app.ui.screens.recipe.locale
import java.text.DateFormat
import java.util.Date

/** Past shopping trips, most recent first; each one unfolds. */
@Composable
internal fun MarketHistory(
    archived: List<ShoppingItem>,
    searching: Boolean,
    currency: MarketCurrency,
    colors: PlannerColors,
    onBuyAgain: (Set<String>) -> Unit,
    onDelete: (Set<String>) -> Unit,
    onClear: () -> Unit
) {
    if (archived.isEmpty()) {
        MarketEmpty(
            title = if (searching) tr("Aucun achat trouvé", "No purchase found", "Ninguna compra encontrada")
            else tr("Aucun achat pour l'instant", "No purchases yet", "Aún no hay compras"),
            text = if (searching) tr("Essayez un autre mot.", "Try another word.", "Prueba con otra palabra.")
            else tr(
                "Vos courses terminées s'affichent ici, prêtes à être refaites.",
                "Finished shopping trips show up here, ready to be done again.",
                "Tus compras terminadas aparecen aquí, listas para repetirse."
            ),
            colors = colors
        )
        return
    }
    val trips = remember(archived) {
        archived.groupBy { it.archiveBatchLabel.orEmpty() }.toList()
            .sortedByDescending { (_, items) -> items.maxOf { it.archivedAt ?: 0L } }
    }
    LazyColumn(
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 90.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        flingBehavior = rememberSmoothFlingBehavior(),
        modifier = Modifier.fillMaxSize()
    ) {
        items(trips, key = { it.first }) { (label, items) ->
            TripCard(label, items, searching, currency, colors, onBuyAgain, onDelete, Modifier.animateItem())
        }
        if (!searching) {
            item(key = "clear") {
                Text(
                    text = tr("Effacer tous les achats passés", "Clear all past purchases", "Borrar todas las compras"),
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.muted,
                    modifier = Modifier
                        .afroSpringClickable(onClick = onClear)
                        .padding(horizontal = 4.dp, vertical = 14.dp)
                )
            }
        }
    }
}

@Composable
private fun TripCard(
    label: String,
    items: List<ShoppingItem>,
    startsOpen: Boolean,
    currency: MarketCurrency,
    colors: PlannerColors,
    onBuyAgain: (Set<String>) -> Unit,
    onDelete: (Set<String>) -> Unit,
    modifier: Modifier = Modifier
) {
    val lang = LocalAppLanguage.current
    var open by rememberSaveable(label, startsOpen) { mutableStateOf(startsOpen) }
    val chevron by animateFloatAsState(if (open) 180f else 0f, label = "tripChevron")
    val lines = remember(items) { shoppingLines(items) }
    val ids = remember(items) { items.map { it.id }.toSet() }
    val total = lines.sumOf { it.price ?: 0.0 }
    val title = remember(items, lang) {
        items.firstNotNullOfOrNull { it.archivedAt }?.let {
            DateFormat.getDateInstance(DateFormat.LONG, lang.locale()).format(Date(it)).capitalized(lang.locale())
        } ?: label
    }

    Surface(
        shape = MarketCardShape,
        color = colors.card,
        border = BorderStroke(1.dp, colors.border),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(Modifier.animateContentSize(spring(stiffness = Spring.StiffnessMediumLow))) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { open = !open }
                    .padding(horizontal = 18.dp, vertical = 15.dp)
            ) {
                Column(Modifier.weight(1f)) {
                    Text(text = title, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = colors.title)
                    Text(
                        text = articleCount(lines.size, lang) +
                            if (total > 0) " · ${formatMarketAmount(total, currency)}" else "",
                        fontSize = 13.sp,
                        color = colors.muted
                    )
                }
                Icon(
                    painter = painterResource(R.drawable.ic_solar_alt_arrow_down_linear),
                    contentDescription = if (open) tr("Replier", "Collapse", "Plegar") else tr("Voir le détail", "Show details", "Ver detalle"),
                    tint = colors.muted,
                    modifier = Modifier
                        .size(20.dp)
                        .rotate(chevron)
                )
            }
            if (open) {
                lines.forEach { line ->
                    HorizontalDivider(color = colors.border.copy(alpha = 0.6f), modifier = Modifier.padding(start = 18.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .padding(start = 18.dp, end = 8.dp)
                    ) {
                        Column(
                            Modifier
                                .weight(1f)
                                .padding(vertical = 7.dp)
                        ) {
                            Text(
                                text = shortName(line.name),
                                fontSize = 14.5.sp,
                                lineHeight = 18.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.title,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = listOfNotNull(line.quantity.ifBlank { null }, line.price?.let { formatMarketAmount(it, currency) })
                                    .joinToString(" · "),
                                fontSize = 12.5.sp,
                                lineHeight = 16.sp,
                                color = colors.muted
                            )
                        }
                        Text(
                            text = tr("Racheter", "Buy again", "Repetir"),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = colors.accent,
                            modifier = Modifier
                                .afroSpringClickable { onBuyAgain(line.ids) }
                                .padding(horizontal = 12.dp, vertical = 12.dp)
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(16.dp)
                ) {
                    MarketButton(tr("Tout racheter", "Buy all again", "Repetir todo"), { onBuyAgain(ids) }, Modifier.weight(1f))
                    Text(
                        text = tr("Supprimer", "Delete", "Eliminar"),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.muted,
                        modifier = Modifier
                            .afroSpringClickable { onDelete(ids) }
                            .padding(horizontal = 14.dp, vertical = 14.dp)
                    )
                }
            }
        }
    }
}
