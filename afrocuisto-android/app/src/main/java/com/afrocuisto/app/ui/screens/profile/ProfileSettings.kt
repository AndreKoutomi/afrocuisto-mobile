package com.afrocuisto.app.ui.screens.profile

import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.afrocuisto.app.R
import com.afrocuisto.app.data.model.MarketCurrency
import com.afrocuisto.app.data.model.Recipe
import com.afrocuisto.app.data.repository.AppLanguage
import com.afrocuisto.app.data.shopping.AvoidedFood
import com.afrocuisto.app.data.shopping.AvoidedList
import com.afrocuisto.app.data.shopping.ingredientOptions
import com.afrocuisto.app.data.shopping.plain
import com.afrocuisto.app.ui.components.AfroSheet
import com.afrocuisto.app.ui.components.RecipeImageOrSkeleton
import com.afrocuisto.app.ui.components.rememberAfroHaptics
import com.afrocuisto.app.ui.i18n.LocalAppLanguage
import com.afrocuisto.app.ui.i18n.tr
import com.afrocuisto.app.ui.i18n.trLang
import com.afrocuisto.app.ui.theme.AfroBurgundy
import com.afrocuisto.app.ui.theme.AfroDarkBody
import com.afrocuisto.app.ui.theme.NexaFontFamily
import com.afrocuisto.app.ui.theme.afroReadableAccent
import com.afrocuisto.app.ui.theme.afroScrim
import com.afrocuisto.app.ui.theme.md_theme_dark_background
import com.afrocuisto.app.ui.theme.md_theme_dark_onSurface
import com.afrocuisto.app.ui.theme.md_theme_dark_onSurfaceVariant
import com.afrocuisto.app.ui.theme.md_theme_dark_outline
import com.afrocuisto.app.ui.theme.md_theme_dark_surface
import com.afrocuisto.app.ui.theme.md_theme_dark_surfaceVariant
import com.afrocuisto.app.ui.theme.nexaTitleEmphasis
import java.util.Locale

internal data class ProfilePalette(
    val canvas: Color,
    val card: Color,
    val subtleSurface: Color,
    val segmentedTrack: Color,
    val segmentedActivePill: Color,
    val border: Color,
    val title: Color,
    val body: Color,
    val muted: Color
)

@Composable
internal fun rememberProfilePalette(isDark: Boolean): ProfilePalette {
    return remember(isDark) {
        if (isDark) {
            ProfilePalette(
                canvas = md_theme_dark_background,
                card = md_theme_dark_surface,
                subtleSurface = md_theme_dark_surfaceVariant,
                segmentedTrack = md_theme_dark_surfaceVariant,
                segmentedActivePill = Color(0xFF3B3640),
                border = md_theme_dark_outline,
                title = md_theme_dark_onSurface,
                body = AfroDarkBody,
                muted = md_theme_dark_onSurfaceVariant
            )
        } else {
            ProfilePalette(
                canvas = Color(0xFFF8F9FA),
                card = Color(0xFFFFFFFF),
                subtleSurface = Color(0xFFF8FAFC),
                segmentedTrack = Color(0xFFF1F2F6),
                segmentedActivePill = Color(0xFFFFFFFF),
                border = Color(0xFFE2E8F0),
                title = Color(0xFF1E1E2D),
                body = Color(0xFF475569),
                muted = Color(0xFF64748B)
            )
        }
    }
}

/** Title of a group and its rows, separated by a thin line. */
@Composable
internal fun SettingsGroup(title: String, palette: ProfilePalette, rows: List<@Composable () -> Unit>) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            fontSize = 15.sp,
            fontWeight = FontWeight.ExtraBold,
            color = palette.title,
            modifier = Modifier.padding(start = 4.dp)
        )
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = palette.card,
            border = BorderStroke(1.dp, palette.border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                rows.forEachIndexed { index, row ->
                    if (index > 0) HorizontalDivider(color = palette.border, modifier = Modifier.padding(start = 18.dp))
                    row()
                }
            }
        }
    }
}

@Composable
private fun SettingsRow(
    title: String,
    detail: String?,
    palette: ProfilePalette,
    modifier: Modifier = Modifier,
    trailing: @Composable () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 58.dp)
            .padding(start = 18.dp, end = 14.dp, top = 10.dp, bottom = 10.dp)
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, fontSize = 15.sp, lineHeight = 19.sp, fontWeight = FontWeight.SemiBold, color = palette.title)
            if (detail != null) Text(detail, fontSize = 12.5.sp, lineHeight = 17.sp, color = palette.muted)
        }
        trailing()
    }
}

/** A setting that opens something: its current [value] is read without opening it. */
@Composable
internal fun SettingsValueRow(
    title: String,
    palette: ProfilePalette,
    modifier: Modifier = Modifier,
    value: String = "",
    detail: String? = null,
    highlighted: Boolean = false,
    /** Opens a list to choose from, and not another page. */
    isSelect: Boolean = false,
    onClick: () -> Unit
) {
    SettingsRow(title, detail, palette, modifier.clickable(role = Role.Button, onClick = onClick)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            if (value.isNotEmpty()) {
                Text(
                    text = value,
                    fontSize = 14.sp,
                    fontWeight = if (highlighted) FontWeight.Bold else FontWeight.Medium,
                    color = if (highlighted) afroReadableAccent() else palette.muted,
                    textAlign = TextAlign.End,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.widthIn(max = 150.dp)
                )
            }
            Icon(
                painter = painterResource(if (isSelect) R.drawable.ic_solar_alt_arrow_down_linear else R.drawable.ic_solar_alt_arrow_right_linear),
                contentDescription = null,
                tint = palette.muted,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
internal fun SettingsSwitchRow(
    title: String,
    checked: Boolean,
    palette: ProfilePalette,
    modifier: Modifier = Modifier,
    detail: String? = null,
    onChange: (Boolean) -> Unit
) {
    val haptics = rememberAfroHaptics()
    val change = { value: Boolean ->
        haptics.selectionTick()
        onChange(value)
    }
    SettingsRow(title, detail, palette, modifier.toggleable(value = checked, role = Role.Switch, onValueChange = change)) {
        Switch(
            checked = checked,
            onCheckedChange = null,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = AfroBurgundy,
                uncheckedThumbColor = palette.muted,
                uncheckedTrackColor = palette.segmentedTrack,
                uncheckedBorderColor = palette.border
            )
        )
    }
}

@Composable
internal fun SettingsStepperRow(title: String, value: Int, range: IntRange, palette: ProfilePalette, detail: String? = null, onChange: (Int) -> Unit) {
    val haptics = rememberAfroHaptics()
    fun step(to: Int) {
        haptics.selectionTick()
        onChange(to)
    }
    SettingsRow(title, detail, palette) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SmallCircleStepperButton(
                iconRes = R.drawable.ic_solar_minus_linear,
                contentDescription = tr("Une personne de moins", "One person fewer", "Una persona menos"),
                enabled = value > range.first,
                palette = palette,
                onClick = { step(value - 1) }
            )
            Text(
                text = value.toString(),
                style = TextStyle(fontFamily = NexaFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, fontFeatureSettings = "tnum"),
                color = palette.title,
                textAlign = TextAlign.Center,
                modifier = Modifier.width(36.dp)
            )
            SmallCircleStepperButton(
                iconRes = R.drawable.ic_solar_add_linear,
                contentDescription = tr("Une personne de plus", "One more person", "Una persona más"),
                enabled = value < range.last,
                palette = palette,
                onClick = { step(value + 1) }
            )
        }
    }
}

@Composable
internal fun SettingsSegmentRow(title: String, options: List<String>, selectedIndex: Int, palette: ProfilePalette, onSelect: (Int) -> Unit) {
    val haptics = rememberAfroHaptics()
    Column(
        modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(title, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = palette.title)
        CleanSegmentedSwitcher(options, selectedIndex, palette) {
            haptics.selectionTick()
            onSelect(it)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SettingsSheet(title: String, detail: String?, palette: ProfilePalette, onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    AfroSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = palette.card,
        contentColor = palette.title,
        scrimColor = afroScrim()
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(bottom = 14.dp)
        ) {
            Column(Modifier.padding(horizontal = 22.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = title,
                    fontSize = 19.sp,
                    lineHeight = 24.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = palette.title,
                    modifier = Modifier.nexaTitleEmphasis()
                )
                if (detail != null) Text(detail, fontSize = 13.sp, lineHeight = 18.sp, color = palette.muted)
            }
            Spacer(Modifier.height(12.dp))
            content()
        }
    }
}

internal data class SettingChoice(val label: String, val detail: String? = null)

/** One value among several. Choosing applies it and closes the sheet. */
@Composable
internal fun SettingChoiceSheet(
    title: String,
    choices: List<SettingChoice>,
    selectedIndex: Int,
    palette: ProfilePalette,
    detail: String? = null,
    onDismiss: () -> Unit,
    onSelect: (Int) -> Unit
) {
    val haptics = rememberAfroHaptics()
    SettingsSheet(title, detail, palette, onDismiss) {
        Column(Modifier.verticalScroll(rememberScrollState())) {
            choices.forEachIndexed { index, choice ->
                val isSelected = index == selectedIndex
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .selectable(selected = isSelected, role = Role.RadioButton) {
                            haptics.selectionTick()
                            onSelect(index)
                            onDismiss()
                        }
                        .heightIn(min = 56.dp)
                        .padding(horizontal = 22.dp, vertical = 8.dp)
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = choice.label,
                            fontSize = 15.5.sp,
                            fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                            color = if (isSelected) afroReadableAccent() else palette.title
                        )
                        if (choice.detail != null) Text(choice.detail, fontSize = 13.sp, color = palette.muted)
                    }
                    if (isSelected) {
                        Icon(
                            painter = painterResource(R.drawable.ic_solar_check_linear),
                            contentDescription = null,
                            tint = afroReadableAccent(),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

internal fun AvoidedFood.label(language: AppLanguage): String = trLang(language, fr, en, es)

@Composable
internal fun AvoidedFoodsSheet(
    avoided: AvoidedList,
    ingredientNames: List<String>,
    palette: ProfilePalette,
    onChange: (AvoidedList) -> Unit,
    onDismiss: () -> Unit
) {
    val language = LocalAppLanguage.current
    val families = tr("Familles d'aliments", "Food families", "Familias de alimentos")
    val ingredients = tr("Ingrédients des recettes", "Ingredients of the recipes", "Ingredientes de las recetas")
    val fromRecipes = remember(ingredientNames) { ingredientOptions(ingredientNames) }
    // What was chosen stays in the list, even once its recipe is gone.
    val options = remember(fromRecipes, avoided.ingredients, language) {
        val gone = avoided.ingredients.filter { name -> fromRecipes.none { it.label == name } }.sorted()
        AvoidedFood.entries.map { SelectOption(it.id, it.label(language), families, keywords = listOf(it.fr, it.en, it.es)) } +
            fromRecipes.map { SelectOption(AvoidedList.idOf(it.label), it.label, ingredients, keywords = it.variants) } +
            gone.map { SelectOption(AvoidedList.idOf(it), it, ingredients) }
    }
    SearchSelectSheet(
        title = tr("Ingrédients à éviter", "Ingredients to avoid", "Ingredientes que evitar"),
        detail = tr(
            "Les recettes qui en contiennent vous le signalent. En cas d'allergie, vérifiez toujours les étiquettes.",
            "Recipes that contain them tell you so. If you have an allergy, always check the labels.",
            "Las recetas que los contienen te avisan. En caso de alergia, comprueba siempre las etiquetas."
        ),
        searchLabel = tr("Rechercher un ingrédient", "Search for an ingredient", "Buscar un ingrediente"),
        options = options,
        selected = avoided.ids,
        isMultiple = true,
        palette = palette,
        onToggle = { onChange(avoided.toggle(it)) },
        onDismiss = onDismiss
    )
}

internal fun MarketCurrency.settingLabel(language: AppLanguage): String {
    val name = label(Locale.forLanguageTag(language.id))
    return if (symbol == name) name else "$name ($symbol)"
}

/** The CFA franc is looked for by country as well as by code. */
private val FCFA_KEYWORDS = listOf(
    "XOF XAF CFA", "Bénin Burkina Faso Côte d'Ivoire Guinée-Bissau Mali Niger Sénégal Togo",
    "Cameroun Centrafrique Congo Gabon Guinée équatoriale Tchad"
)

@Composable
internal fun CurrencySheet(selected: MarketCurrency, palette: ProfilePalette, onSelect: (MarketCurrency) -> Unit, onDismiss: () -> Unit) {
    val language = LocalAppLanguage.current
    val options = remember(language, selected) {
        val locale = Locale.forLanguageTag(language.id)
        fun option(currency: MarketCurrency) = SelectOption(
            id = currency.code,
            label = currency.label(locale),
            group = "",
            detail = listOf(currency.code, currency.symbol).distinct().joinToString(" · "),
            keywords = if (currency == MarketCurrency.FCFA) FCFA_KEYWORDS else {
                listOf(currency.country(locale), currency.country(Locale.FRENCH), currency.label(Locale.FRENCH), currency.label(Locale.ENGLISH))
            }
        )
        // First the CFA franc and the current choice, then the others in alphabetical order.
        val first = setOf(MarketCurrency.FCFA, selected)
        first.map(::option) + (MarketCurrency.listed - first).map(::option).sortedBy { plain(it.label) }
    }
    SearchSelectSheet(
        title = tr("Devise du marché", "Market currency", "Moneda del mercado"),
        detail = tr("Les prix déjà notés ne sont pas convertis.", "Prices already noted are not converted.", "Los precios ya anotados no se convierten."),
        searchLabel = tr("Rechercher une devise", "Search for a currency", "Buscar una moneda"),
        options = options,
        selected = setOf(selected.code),
        isMultiple = false,
        palette = palette,
        onToggle = { code -> MarketCurrency.fromCode(code)?.let(onSelect) },
        onDismiss = onDismiss
    )
}

@Composable
internal fun CookedRecipesSheet(recipes: List<Recipe>, palette: ProfilePalette, onOpen: (Recipe) -> Unit, onDismiss: () -> Unit) {
    SettingsSheet(
        title = tr("Plats cuisinés", "Dishes cooked", "Platos cocinados"),
        detail = if (recipes.isEmpty()) {
            tr(
                "Terminez les étapes d'une recette : elle apparaîtra ici.",
                "Finish the steps of a recipe and it will appear here.",
                "Termina los pasos de una receta y aparecerá aquí."
            )
        } else null,
        palette = palette,
        onDismiss = onDismiss
    ) {
        LazyColumn(contentPadding = PaddingValues(horizontal = 14.dp)) {
            items(recipes, key = { it.id }) { recipe ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { onOpen(recipe) }
                        .padding(8.dp)
                ) {
                    RecipeImageOrSkeleton(
                        model = recipe.image,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        iconSize = 20.dp,
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(14.dp))
                    )
                    Text(
                        text = recipe.name,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.title,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/** Who is signed in, and what they did in the app. */
@Composable
internal fun IdentityCard(
    name: String,
    email: String,
    avatarUrl: String,
    favorites: Int,
    cooked: Int,
    planned: Int,
    onOpenAccount: () -> Unit,
    onOpenFavorites: () -> Unit,
    onOpenCooked: () -> Unit,
    onOpenPlanner: () -> Unit
) {
    Surface(shape = RoundedCornerShape(28.dp), color = AfroBurgundy, modifier = Modifier.fillMaxWidth()) {
        Column {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(role = Role.Button, onClick = onOpenAccount)
                    .padding(start = 18.dp, end = 16.dp, top = 18.dp, bottom = 16.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(62.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.16f))
                ) {
                    if (avatarUrl.isNotBlank()) {
                        AsyncImage(
                            model = avatarUrl,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Text(
                            text = name.trim().take(1).uppercase(),
                            fontSize = 26.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                    }
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = name,
                        fontSize = 20.sp,
                        lineHeight = 24.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (email.isNotBlank()) {
                        Text(email, fontSize = 13.sp, color = Color.White.copy(alpha = 0.84f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                Icon(
                    painter = painterResource(R.drawable.ic_solar_alt_arrow_right_linear),
                    contentDescription = tr("Modifier le profil et le compte", "Edit profile and account", "Editar perfil y cuenta"),
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
            }
            HorizontalDivider(color = Color.White.copy(alpha = 0.18f))
            Row(Modifier.fillMaxWidth()) {
                IdentityFigure(favorites, tr("Favoris", "Favourites", "Favoritos"), Modifier.weight(1f), onOpenFavorites)
                IdentityFigure(cooked, tr("Cuisinés", "Cooked", "Cocinados"), Modifier.weight(1f), onOpenCooked)
                IdentityFigure(planned, tr("Prévus", "Planned", "Previstos"), Modifier.weight(1f), onOpenPlanner)
            }
        }
    }
}

@Composable
private fun IdentityFigure(value: Int, label: String, modifier: Modifier, onClick: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clickable(role = Role.Button, onClick = onClick)
            .semantics(mergeDescendants = true) {}
            .padding(vertical = 13.dp)
    ) {
        Text(
            text = value.toString(),
            style = TextStyle(fontFamily = NexaFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 21.sp, fontFeatureSettings = "tnum"),
            color = Color.White
        )
        Text(label, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = Color.White.copy(alpha = 0.84f))
    }
}

@Composable
internal fun CleanSegmentedSwitcher(
    options: List<String>,
    selectedIndex: Int,
    palette: ProfilePalette,
    onSelect: (Int) -> Unit
) {
    val trackColor by animateColorAsState(
        targetValue = palette.segmentedTrack,
        animationSpec = tween(220),
        label = "segTrackBg"
    )
    val activePillColor by animateColorAsState(
        targetValue = palette.segmentedActivePill,
        animationSpec = tween(220),
        label = "segActivePillBg"
    )

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(41.dp),
        shape = RoundedCornerShape(28.dp),
        color = trackColor
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(4.dp)
        ) {
            val count = options.size.coerceAtLeast(1)
            val safeIndex = selectedIndex.coerceIn(0, count - 1)
            val tabWidth = maxWidth / count
            val indicatorOffset by animateDpAsState(
                targetValue = tabWidth * safeIndex,
                animationSpec = spring(
                    dampingRatio = 0.86f,
                    stiffness = Spring.StiffnessMediumLow
                ),
                label = "segIndicatorOffset"
            )

            Surface(
                modifier = Modifier
                    .offset(x = indicatorOffset)
                    .width(tabWidth)
                    .fillMaxHeight(),
                shape = RoundedCornerShape(28.dp),
                color = activePillColor,
                shadowElevation = 1.dp
            ) {}

            Row(modifier = Modifier.fillMaxSize()) {
                options.forEachIndexed { index, label ->
                    val active = index == safeIndex
                    val textColor by animateColorAsState(
                        targetValue = if (active) palette.title else palette.muted,
                        animationSpec = tween(180),
                        label = "segTextColor"
                    )

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(28.dp))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) { onSelect(index) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            color = textColor,
                            fontSize = 12.sp,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun SmallCircleStepperButton(
    @DrawableRes iconRes: Int,
    contentDescription: String? = null,
    enabled: Boolean,
    palette: ProfilePalette,
    onClick: () -> Unit
) {
    Surface(
        shape = CircleShape,
        color = palette.subtleSurface,
        border = BorderStroke(1.dp, palette.border),
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .clickable(enabled = enabled, onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                painter = painterResource(id = iconRes),
                contentDescription = contentDescription,
                tint = if (enabled) palette.title else palette.muted,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}
