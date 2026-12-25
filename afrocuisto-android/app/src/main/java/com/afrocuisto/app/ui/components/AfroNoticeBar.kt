package com.afrocuisto.app.ui.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Short message at the bottom of a page, with one action at most. */
@Composable
fun AfroNoticeBar(text: String, action: String?, onAction: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = Color(0xFF1E1E2D),
        shadowElevation = 8.dp,
        modifier = Modifier
            .widthIn(max = 480.dp)
            .fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .heightIn(min = 54.dp)
                .padding(start = 18.dp, end = 8.dp)
        ) {
            Text(
                text = text,
                fontSize = 14.sp,
                lineHeight = 18.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 8.dp)
            )
            if (action != null) {
                Text(
                    text = action,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFFFFB4AB),
                    modifier = Modifier
                        .afroSpringClickable(onClick = onAction)
                        .padding(horizontal = 12.dp, vertical = 12.dp)
                )
            }
        }
    }
}
