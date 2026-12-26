package com.afrocuisto.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import com.afrocuisto.app.R

/** The one star of Kokot, golden, wherever a rating is shown. */
@Composable
fun RatingStar(size: Dp, modifier: Modifier = Modifier) {
    Icon(
        painter = painterResource(R.drawable.ic_solar_star_bold),
        contentDescription = null,
        tint = Color.Unspecified,
        modifier = modifier.size(size)
    )
}

/** Facts in one line, ending with the rating: "20 min • Facile • ★ 4,8". */
@Composable
fun RatedFacts(facts: String, rating: String, fontSize: TextUnit, color: Color, fontWeight: FontWeight? = null) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            facts, fontSize = fontSize, color = color, fontWeight = fontWeight,
            maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false)
        )
        RatingStar(13.dp)
        Text(rating, fontSize = fontSize, color = color, fontWeight = fontWeight, maxLines = 1)
    }
}
