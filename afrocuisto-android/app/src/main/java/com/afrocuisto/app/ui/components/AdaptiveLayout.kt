package com.afrocuisto.app.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Window width breakpoints aligned with Material 3 adaptive guidance:
 * - [COMPACT]: < 600dp (phones — keeps original mobile layout untouched)
 * - [MEDIUM]: 600dp..839dp (portrait tablets, unfolded foldables)
 * - [EXPANDED]: >= 840dp (landscape tablets, large screens)
 */
enum class AfroWindowWidthClass {
    COMPACT,
    MEDIUM,
    EXPANDED
}

@Composable
fun rememberAfroWindowWidthClass(): AfroWindowWidthClass {
    val widthDp = LocalConfiguration.current.screenWidthDp
    return when {
        widthDp >= 840 -> AfroWindowWidthClass.EXPANDED
        widthDp >= 600 -> AfroWindowWidthClass.MEDIUM
        else -> AfroWindowWidthClass.COMPACT
    }
}

@Composable
fun rememberIsTablet(): Boolean = rememberAfroWindowWidthClass() != AfroWindowWidthClass.COMPACT

/**
 * Landscape tablets: wide enough for side-by-side panes and tall enough for a side navigation rail.
 * A phone lying on its side is wide too, but far too short for either.
 */
@Composable
fun rememberIsWideLayout(): Boolean =
    rememberAfroWindowWidthClass() == AfroWindowWidthClass.EXPANDED &&
        LocalConfiguration.current.screenHeightDp >= 560

/** A tablet is held further away than a phone: everything is drawn a little larger on it. */
private const val LARGE_SCREEN_SCALE = 1.12f

/**
 * Enlarges text, icons and touch targets together on tablets; phones are left untouched.
 * Every window (dialog, sheet) starts again from the device density, so each one has to apply it.
 */
@Composable
fun AfroLargeScreenScale(content: @Composable () -> Unit) {
    val configuration = LocalConfiguration.current
    if (configuration.smallestScreenWidthDp < 600) {
        content()
    } else {
        CompositionLocalProvider(
            LocalDensity provides Density(
                density = configuration.densityDpi / 160f * LARGE_SCREEN_SCALE,
                fontScale = LocalDensity.current.fontScale
            ),
            content = content
        )
    }
}

fun adaptiveGridColumns(widthClass: AfroWindowWidthClass): Int = when (widthClass) {
    AfroWindowWidthClass.COMPACT -> 2
    AfroWindowWidthClass.MEDIUM -> 3
    AfroWindowWidthClass.EXPANDED -> 4
}

/**
 * On phones ([AfroWindowWidthClass.COMPACT]), renders [content] full-bleed with zero changes.
 * On tablets, centers [content] within [maxWidth] so feeds, forms, and detail views stay readable.
 */
@Composable
fun AdaptiveCenteredContainer(
    modifier: Modifier = Modifier,
    maxWidth: Dp = 880.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val isTablet = rememberIsTablet()
    if (!isTablet) {
        Box(modifier = modifier.fillMaxSize(), content = content)
    } else {
        Box(
            modifier = modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            Box(
                modifier = Modifier
                    // The cap has to come first: after fillMaxWidth it would have no effect.
                    .widthIn(max = maxWidth)
                    .fillMaxSize(),
                content = content
            )
        }
    }
}
