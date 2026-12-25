@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.afrocuisto.app.ui.screens.market

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.afrocuisto.app.data.model.MarketCurrency
import com.afrocuisto.app.data.shopping.Aisles
import com.afrocuisto.app.data.shopping.ShoppingLine
import com.afrocuisto.app.data.shopping.aisleOf
import com.afrocuisto.app.ui.components.AfroSheet
import com.afrocuisto.app.ui.components.afroSpringClickable
import com.afrocuisto.app.ui.i18n.LocalAppLanguage
import com.afrocuisto.app.ui.i18n.tr
import com.afrocuisto.app.ui.screens.recipe.PlannerColors
import com.afrocuisto.app.ui.theme.AfroBurgundy
import com.afrocuisto.app.ui.theme.afroScrim
import com.afrocuisto.app.ui.theme.nexaTitleEmphasis

private val QUICK_QUANTITIES = listOf("1", "2", "250 g", "500 g", "1 kg", "1 L")

@Composable
internal fun MarketItemSheet(
    target: MarketSheetTarget,
    currency: MarketCurrency,
    colors: PlannerColors,
    onDismiss: () -> Unit,
    onSave: (name: String, quantity: String, aisle: String, price: Double?) -> Unit,
    onDelete: (ShoppingLine) -> Unit
) {
    val lang = LocalAppLanguage.current
    val line = (target as? MarketSheetTarget.Existing)?.line
    var name by remember { mutableStateOf(line?.name ?: (target as MarketSheetTarget.New).name) }
    var quantity by remember { mutableStateOf(line?.quantity.orEmpty()) }
    var price by remember {
        mutableStateOf(line?.price?.let { if (it % 1.0 == 0.0) it.toLong().toString() else it.toString() }.orEmpty())
    }
    // Until someone picks a shelf, it follows the name.
    var pickedAisle by remember { mutableStateOf(line?.aisle) }
    val aisle = pickedAisle ?: aisleOf(name)

    AfroSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = colors.card,
        contentColor = colors.title,
        scrimColor = afroScrim()
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .navigationBarsPadding()
                .padding(bottom = 14.dp)
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
            ) {
                Column {
                    Text(
                        text = if (line == null) tr("Ajouter un article", "Add an item", "Añadir un artículo")
                        else tr("Modifier l'article", "Edit item", "Editar artículo"),
                        fontSize = 19.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = colors.title,
                        modifier = Modifier.nexaTitleEmphasis()
                    )
                    if (line != null && line.recipes.isNotEmpty()) {
                        Text(
                            text = tr("Pour ", "For ", "Para ") + line.recipes.joinToString(", "),
                            fontSize = 13.sp,
                            lineHeight = 18.sp,
                            color = colors.muted
                        )
                    }
                }
                SheetField(
                    value = name,
                    onValueChange = { name = it.take(120) },
                    label = tr("Nom", "Name", "Nombre"),
                    colors = colors,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SheetField(
                        value = quantity,
                        onValueChange = { quantity = it.take(40) },
                        label = tr("Quantité", "Quantity", "Cantidad"),
                        colors = colors,
                        modifier = Modifier.weight(1f)
                    )
                    SheetField(
                        value = price,
                        onValueChange = { typed -> price = typed.filter { it.isDigit() || it == '.' || it == ',' }.take(10) },
                        label = tr("Prix", "Price", "Precio") + " (${currency.symbol})",
                        colors = colors,
                        keyboardType = KeyboardType.Decimal,
                        modifier = Modifier.weight(1f)
                    )
                }
                if (line == null) {
                    ChoiceChips(QUICK_QUANTITIES, quantity, { it }, colors) { quantity = it }
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(tr("Rayon", "Aisle", "Sección"), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = colors.muted)
                    ChoiceChips(Aisles.all, aisle, { aisleLabel(it, lang) }, colors) { pickedAisle = it }
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(horizontal = 20.dp)
            ) {
                if (line != null) {
                    Text(
                        text = tr("Retirer", "Remove", "Quitar"),
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.muted,
                        modifier = Modifier
                            .afroSpringClickable { onDelete(line) }
                            .padding(horizontal = 14.dp, vertical = 14.dp)
                    )
                }
                MarketButton(
                    text = if (line == null) tr("Ajouter", "Add", "Añadir") else tr("Enregistrer", "Save", "Guardar"),
                    enabled = name.isNotBlank(),
                    onClick = { onSave(name, quantity, aisle, price.replace(',', '.').toDoubleOrNull()) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun SheetField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    colors: PlannerColors,
    modifier: Modifier = Modifier,
    keyboardType: KeyboardType = KeyboardType.Text
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, maxLines = 1) },
        singleLine = true,
        shape = RoundedCornerShape(18.dp),
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.Sentences,
            keyboardType = keyboardType,
            imeAction = ImeAction.Next
        ),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = colors.accent,
            focusedLabelColor = colors.accent,
            cursorColor = colors.accent,
            unfocusedBorderColor = colors.border
        ),
        modifier = modifier
    )
}

@Composable
private fun ChoiceChips(
    choices: List<String>,
    selected: String,
    label: (String) -> String,
    colors: PlannerColors,
    onSelect: (String) -> Unit
) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        choices.forEach { choice ->
            val active = choice == selected
            Surface(
                shape = CircleShape,
                color = if (active) AfroBurgundy else colors.subtle,
                modifier = Modifier.afroSpringClickable { onSelect(choice) }
            ) {
                Text(
                    text = label(choice),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (active) Color.White else colors.title,
                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp)
                )
            }
        }
    }
}
