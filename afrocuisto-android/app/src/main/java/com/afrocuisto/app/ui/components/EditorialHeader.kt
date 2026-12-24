package com.afrocuisto.app.ui.components

import com.afrocuisto.app.ui.i18n.tr
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.draw.clip
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.background
import androidx.compose.animation.scaleOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.expandVertically
import androidx.compose.animation.AnimatedVisibility
import androidx.activity.compose.BackHandler
import com.afrocuisto.app.ui.theme.afroReadableAccent

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.afrocuisto.app.ui.theme.AfroOrange
import com.afrocuisto.app.ui.theme.NexaFontFamily
import com.afrocuisto.app.ui.theme.isAfroDarkTheme
import com.afrocuisto.app.ui.theme.nexaTitleEmphasis

/**
 * Shared editorial top header matching the Recipes screen across Favorites, Market, and Community.
 */
@Composable
fun EditorialPageHeader(
    title: String,
    modifier: Modifier = Modifier,
    trailingAction: (@Composable RowScope.() -> Unit)? = null,
    content: (@Composable ColumnScope.() -> Unit)? = null
) {
    val colorScheme = MaterialTheme.colorScheme
    val isDark = isAfroDarkTheme()
    val titleColor = if (isDark) colorScheme.onBackground else Color(0xFF1E1E2D)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            AnimatedContent(
                targetState = title,
                transitionSpec = {
                    (slideInVertically(tween(220)) { it / 3 } + fadeIn(tween(220)))
                        .togetherWith(slideOutVertically(tween(160)) { -it / 3 } + fadeOut(tween(160)))
                },
                label = "editorialHeaderTitle"
            ) { animatedTitle ->
                Text(
                    text = animatedTitle,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.4).sp,
                    color = titleColor,
                    modifier = Modifier.nexaTitleEmphasis()
                )
            }
            if (trailingAction != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    content = trailingAction
                )
            }
        }

        if (content != null) {
            content()
        }
    }
}

/**
 * Shared 46.dp #FFFFFF / 23.dp-radius input bar matching the Home header search bar.
 */
@Composable
fun EditorialSearchBar(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = Icons.Default.Search,
    shape: Shape = RoundedCornerShape(23.dp),
    focusRequester: FocusRequester? = null
) {
    val colorScheme = MaterialTheme.colorScheme
    val isDark = isAfroDarkTheme()
    val titleColor = if (isDark) colorScheme.onBackground else Color(0xFF1E1E2D)
    val borderStrokeColor = if (isDark) colorScheme.outline else Color(0xFFE2E8F0)
    val placeholderColor = if (isDark) colorScheme.onSurfaceVariant else Color(0xFF94A3B8)
    var isFocused by remember { mutableStateOf(false) }
    val animatedBorderColor by animateColorAsState(
        targetValue = if (isFocused) afroReadableAccent().copy(alpha = 0.7f) else borderStrokeColor,
        label = "editorialSearchBorder"
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(46.dp),
        shape = shape,
        color = if (isDark) colorScheme.surface else Color.White,
        border = BorderStroke(1.dp, animatedBorderColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 13.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = if (isFocused) afroReadableAccent() else placeholderColor,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Box(modifier = Modifier.weight(1f)) {
                if (value.isEmpty()) {
                    Text(
                        text = placeholder,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = placeholderColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = true,
                    textStyle = TextStyle(
                        fontFamily = NexaFontFamily,
                        color = titleColor,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    cursorBrush = SolidColor(afroReadableAccent()),
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
                        .onFocusChanged { isFocused = it.isFocused }
                )
            }
            if (value.isNotBlank() || isFocused) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Effacer",
                    tint = placeholderColor,
                    modifier = Modifier
                        .size(16.dp)
                        .afroSpringClickable(
                            pressedScale = 0.80f,
                            haptic = AfroHapticKind.SELECTION
                        ) { onValueChange("") }
                )
            }
        }
    }
}

/** Round button that opens the search field of a page and turns into its close button. */
@Composable
fun EditorialSearchButton(
    open: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 42.dp,
    container: Color = if (isAfroDarkTheme()) MaterialTheme.colorScheme.surfaceVariant else Color(0xFFF1EEF0),
    content: Color = if (isAfroDarkTheme()) MaterialTheme.colorScheme.onSurface else Color(0xFF4A444E),
    activeContainer: Color = if (isAfroDarkTheme()) MaterialTheme.colorScheme.onSurface else Color(0xFF16131A),
    activeContent: Color = if (isAfroDarkTheme()) MaterialTheme.colorScheme.surface else Color.White
) {
    val background by animateColorAsState(if (open) activeContainer else container, tween(200), label = "searchButtonBg")
    Box(
        modifier = modifier
            .size(size)
            .afroSpringClickable(pressedScale = 0.88f, haptic = AfroHapticKind.SELECTION, onClick = onToggle)
            .clip(CircleShape)
            .background(background),
        contentAlignment = Alignment.Center
    ) {
        AnimatedContent(
            targetState = open,
            transitionSpec = { (fadeIn(tween(160)) + scaleIn(tween(200), 0.7f)) togetherWith (fadeOut(tween(110)) + scaleOut(tween(160), 0.7f)) },
            label = "searchButtonIcon"
        ) { isOpen ->
            Icon(
                imageVector = if (isOpen) Icons.Default.Close else Icons.Default.Search,
                contentDescription = if (isOpen) tr("Fermer la recherche", "Close search", "Cerrar la búsqueda")
                else tr("Rechercher", "Search", "Buscar"),
                tint = if (isOpen) activeContent else content,
                modifier = Modifier.size(size / 2)
            )
        }
    }
}

/** Search field revealed by [EditorialSearchButton]: takes the focus, and Back closes it. */
@Composable
fun EditorialSearchReveal(
    open: Boolean,
    value: String,
    onValueChange: (String) -> Unit,
    onClose: () -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    topSpacing: Dp = 12.dp,
    bottomSpacing: Dp = 0.dp
) {
    BackHandler(enabled = open) {
        onValueChange("")
        onClose()
    }
    AnimatedVisibility(
        visible = open,
        enter = expandVertically(tween(260, easing = AfroSpatialEasing)) + fadeIn(tween(200)),
        exit = shrinkVertically(tween(220, easing = AfroSpatialEasing)) + fadeOut(tween(140)),
        modifier = modifier.fillMaxWidth()
    ) {
        val focus = remember { FocusRequester() }
        LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
        EditorialSearchBar(
            value = value,
            onValueChange = onValueChange,
            placeholder = placeholder,
            focusRequester = focus,
            modifier = Modifier.padding(top = topSpacing, bottom = bottomSpacing)
        )
    }
}
