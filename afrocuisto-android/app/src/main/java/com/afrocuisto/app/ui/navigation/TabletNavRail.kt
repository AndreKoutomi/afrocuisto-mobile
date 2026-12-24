package com.afrocuisto.app.ui.navigation

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.afrocuisto.app.R
import com.afrocuisto.app.ui.components.rememberAfroHaptics
import com.afrocuisto.app.ui.i18n.tr
import com.afrocuisto.app.ui.theme.AfroOrange
import com.afrocuisto.app.ui.theme.afroReadableAccent
import com.afrocuisto.app.ui.theme.isAfroDarkTheme

/** Space the side rail takes from the pages on a landscape tablet. */
internal val TabletRailWidth = 100.dp

/** Space the docked bar takes from the pages on a portrait tablet. */
internal val TabletBarHeight = 72.dp

@Composable
private fun navItemTitle(item: BottomNavItem): String = when (item.route) {
    Screen.Home.route -> tr("Accueil", "Home", "Inicio")
    Screen.Recipes.route -> tr("Recettes", "Recipes", "Recetas")
    Screen.Favorites.route -> tr("Favoris", "Favorites", "Favoritos")
    Screen.Market.route -> tr("Marché", "Market", "Mercado")
    Screen.Community.route -> tr("Communauté", "Community", "Comunidad")
    else -> item.title
}

@Composable
private fun navSurfaceColor(): Color =
    if (isAfroDarkTheme()) MaterialTheme.colorScheme.surface else Color.White

@Composable
private fun navLineColor(): Color =
    if (isAfroDarkTheme()) MaterialTheme.colorScheme.outline.copy(alpha = 0.7f) else Color(0xFFE5E7EB)

/**
 * Landscape tablets: navigation stands on the left edge, so the page keeps the full height.
 */
@Composable
fun TabletNavRail(
    currentRoute: String?,
    onNavigate: (String) -> Unit,
    onOpenAiChef: () -> Unit,
    marketBadgeCount: Int = 0,
    modifier: Modifier = Modifier
) {
    Surface(color = navSurfaceColor(), modifier = modifier.fillMaxHeight().width(TabletRailWidth)) {
        Box(Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_splash_kokot_logo),
                    contentDescription = "Kokot",
                    modifier = Modifier
                        .size(52.dp)
                        .background(AfroOrange, RoundedCornerShape(16.dp))
                        .padding(9.dp)
                )
                Column(
                    modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    bottomNavItems.forEach { item ->
                        TabletNavItem(
                            item = item,
                            selected = currentRoute == item.route,
                            badgeCount = if (item.route == Screen.Market.route) marketBadgeCount else 0,
                            stacked = true,
                            onClick = {
                                if (item.route == Screen.AiChef.route) onOpenAiChef() else onNavigate(item.route)
                            }
                        )
                    }
                }
                TabletChefButton(stacked = true, onClick = onOpenAiChef)
            }
            VerticalDivider(
                modifier = Modifier.align(Alignment.CenterEnd),
                thickness = 1.dp,
                color = navLineColor()
            )
        }
    }
}

/**
 * Portrait tablets: a bar docked to the bottom edge. The page ends above it, nothing slides under it.
 */
@Composable
fun TabletBottomBar(
    currentRoute: String?,
    onNavigate: (String) -> Unit,
    onOpenAiChef: () -> Unit,
    marketBadgeCount: Int = 0,
    modifier: Modifier = Modifier
) {
    Surface(color = navSurfaceColor(), modifier = modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth().navigationBarsPadding()) {
            HorizontalDivider(thickness = 1.dp, color = navLineColor())
            Box(Modifier.fillMaxWidth().height(TabletBarHeight - 1.dp), contentAlignment = Alignment.Center) {
                Row(
                    modifier = Modifier
                        .widthIn(max = 760.dp)
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    bottomNavItems.forEach { item ->
                        TabletNavItem(
                            item = item,
                            selected = currentRoute == item.route,
                            badgeCount = if (item.route == Screen.Market.route) marketBadgeCount else 0,
                            stacked = false,
                            onClick = {
                                if (item.route == Screen.AiChef.route) onOpenAiChef() else onNavigate(item.route)
                            }
                        )
                    }
                    TabletChefButton(stacked = false, onClick = onOpenAiChef)
                }
            }
        }
    }
}

@Composable
private fun TabletNavItem(
    item: BottomNavItem,
    selected: Boolean,
    badgeCount: Int,
    stacked: Boolean,
    onClick: () -> Unit
) {
    val isDark = isAfroDarkTheme()
    val haptics = rememberAfroHaptics()
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val inactiveColor = if (isDark) MaterialTheme.colorScheme.onSurfaceVariant else Color(0xFF475569)
    val itemColor by animateColorAsState(
        targetValue = if (selected) afroReadableAccent() else inactiveColor,
        label = "tabletNavItemColor"
    )
    val pillColor by animateColorAsState(
        targetValue = when {
            !selected -> Color.Transparent
            isDark -> Color.White.copy(alpha = 0.14f)
            else -> AfroOrange.copy(alpha = 0.12f)
        },
        label = "tabletNavItemPill"
    )
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.92f else 1f,
        animationSpec = spring(Spring.DampingRatioNoBouncy, Spring.StiffnessHigh),
        label = "tabletNavItemPress"
    )
    val tap = Modifier
        .graphicsLayer {
            scaleX = pressScale
            scaleY = pressScale
        }
        .semantics { this.selected = selected }
        .clickable(interactionSource = interactionSource, indication = null, role = Role.Tab) {
            haptics.navigationTap()
            if (!selected) onClick()
        }
    val label: @Composable () -> Unit = {
        Text(
            text = navItemTitle(item),
            color = itemColor,
            fontSize = if (stacked) 12.sp else 13.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }

    if (stacked) {
        Column(
            modifier = Modifier.width(TabletRailWidth).then(tap).padding(vertical = 5.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier.size(width = 60.dp, height = 34.dp).background(pillColor, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                TabletNavIcon(item, selected, itemColor, badgeCount)
            }
            Spacer(Modifier.height(4.dp))
            label()
        }
    } else {
        Row(
            modifier = tap
                .height(48.dp)
                .background(pillColor, CircleShape)
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TabletNavIcon(item, selected, itemColor, badgeCount)
            Spacer(Modifier.width(if (badgeCount > 0) 10.dp else 6.dp))
            label()
        }
    }
}

@Composable
private fun TabletNavIcon(item: BottomNavItem, selected: Boolean, tint: Color, badgeCount: Int) {
    Box(contentAlignment = Alignment.TopEnd) {
        Icon(
            painter = painterResource(id = if (selected) item.selectedIconRes else item.unselectedIconRes),
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(22.dp)
        )
        if (badgeCount > 0) {
            AnimatedContent(
                targetState = badgeCount,
                transitionSpec = {
                    (scaleIn(spring(dampingRatio = 0.5f)) + fadeIn()).togetherWith(scaleOut() + fadeOut())
                },
                label = "tabletNavMarketBadge",
                modifier = Modifier.offset(x = 9.dp, y = (-6).dp)
            ) { count ->
                Box(
                    modifier = Modifier
                        .background(AfroOrange, CircleShape)
                        .padding(horizontal = 5.dp, vertical = 2.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (count > 99) "99+" else "$count",
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        lineHeight = 11.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun TabletChefButton(stacked: Boolean, onClick: () -> Unit) {
    val haptics = rememberAfroHaptics()
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(if (pressed) 0.92f else 1f, label = "tabletChefPress")
    val base = Modifier
        .graphicsLayer {
            scaleX = pressScale
            scaleY = pressScale
        }
        .clip(if (stacked) RoundedCornerShape(22.dp) else CircleShape)
        .background(AfroOrange)
        .clickable(interactionSource = interactionSource, indication = null, role = Role.Button) {
            haptics.navigationTap()
            onClick()
        }
    val icon: @Composable () -> Unit = {
        Icon(
            painter = painterResource(id = R.drawable.ic_solar_magic_stick_linear),
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(if (stacked) 24.dp else 20.dp)
        )
    }
    val label: @Composable () -> Unit = {
        Text(
            text = "Chef IA",
            color = Color.White,
            fontSize = if (stacked) 12.sp else 13.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false
        )
    }
    if (stacked) {
        Column(
            modifier = base.size(72.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically)
        ) {
            icon()
            label()
        }
    } else {
        Row(
            modifier = base.height(48.dp).padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            icon()
            label()
        }
    }
}
