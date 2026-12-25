package com.afrocuisto.app.ui.components

import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Dp

/** Ignores the side margins of the grid, so that a scrolling row runs to the edges of the screen. */
fun Modifier.edgeToEdge(margin: Dp): Modifier = layout { measurable, constraints ->
    val side = margin.roundToPx()
    val width = constraints.maxWidth + 2 * side
    val row = measurable.measure(constraints.copy(minWidth = width, maxWidth = width))
    layout(constraints.maxWidth, row.height) { row.place(-side, 0) }
}
