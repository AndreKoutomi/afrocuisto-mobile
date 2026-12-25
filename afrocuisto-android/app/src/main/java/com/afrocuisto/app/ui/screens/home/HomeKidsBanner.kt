package com.afrocuisto.app.ui.screens.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.afrocuisto.app.R
import com.afrocuisto.app.data.repository.HomeSection
import com.afrocuisto.app.ui.components.AfroHapticKind
import com.afrocuisto.app.ui.components.afroSpringClickable
import com.afrocuisto.app.ui.i18n.tr
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

private const val KIDS_BANNER_PREFIX = "__kids_banner__:"

data class KidsBannerConfig(
    /** Set in the admin. Closed, the banner says "Soon" and does not open. */
    val isOpen: Boolean = true,
    val subtitle: String = "Des recettes faciles et amusantes pour les petits chefs",
    val buttonLabel: String = "Ouvrir",
    val imageUrl: String = "",
    val backgroundColor: Color = Color(0xFFF5A800),
    val badge: String = "ENFANTS"
)

private val kidsBannerJson = Json { ignoreUnknownKeys = true }

fun parseKidsBannerConfig(section: HomeSection): KidsBannerConfig {
    val raw = section.itemIds.firstOrNull { it.startsWith(KIDS_BANNER_PREFIX) }
        ?: return KidsBannerConfig()
    return runCatching {
        val obj = kidsBannerJson.parseToJsonElement(raw.removePrefix(KIDS_BANNER_PREFIX)).jsonObject
        val hex = obj["backgroundColor"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
        val parsedColor = if (hex.startsWith("#")) {
            runCatching { Color(android.graphics.Color.parseColor(hex)) }.getOrDefault(Color(0xFFF5A800))
        } else {
            Color(0xFFF5A800)
        }
        KidsBannerConfig(
            isOpen = obj["isOpen"]?.jsonPrimitive?.booleanOrNull ?: true,
            subtitle = obj["subtitle"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
                ?: "Des recettes faciles et amusantes pour les petits chefs",
            buttonLabel = obj["buttonLabel"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
                ?: "Ouvrir",
            imageUrl = obj["imageUrl"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty(),
            backgroundColor = parsedColor,
            badge = obj["badge"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
        )
    }.getOrDefault(KidsBannerConfig())
}

@Composable
fun HomeKidsBanner(
    title: String,
    config: KidsBannerConfig,
    fallbackImage: String?,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bg = config.backgroundColor
    val effectiveImage = config.imageUrl.ifBlank { fallbackImage.orEmpty() }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .heightIn(min = 176.dp)
            .clip(RoundedCornerShape(30.dp))
            .then(
                if (config.isOpen) Modifier.afroSpringClickable(pressedScale = 0.97f, haptic = AfroHapticKind.CARD_PRESS) { onOpen() }
                else Modifier
            )
            .background(bg)
    ) {
        if (effectiveImage.isNotBlank()) {
            AsyncImage(
                model = effectiveImage,
                contentDescription = title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize()
            )
        }

        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.horizontalGradient(
                        0.0f to bg,
                        0.42f to bg.copy(alpha = 0.88f),
                        0.78f to Color.Transparent
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            if (config.badge.isNotBlank()) {
                Surface(
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.24f)
                ) {
                    Text(
                        text = config.badge,
                        color = Color.White,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.sp,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
            }

            Text(
                text = title,
                color = Color.White,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.5).sp,
                lineHeight = 29.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (config.subtitle.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = config.subtitle,
                    color = Color.White.copy(alpha = 0.92f),
                    fontSize = 13.sp,
                    lineHeight = 17.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.widthIn(max = 220.dp)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Surface(
                shape = CircleShape,
                color = Color.White.copy(alpha = if (config.isOpen) 1f else 0.72f),
                shadowElevation = if (config.isOpen) 2.dp else 0.dp
            ) {
                Text(
                    text = if (config.isOpen) config.buttonLabel else tr("Bientôt", "Coming soon", "Próximamente"),
                    color = Color(0xFF1E1E2D),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                )
            }
        }
    }
}
