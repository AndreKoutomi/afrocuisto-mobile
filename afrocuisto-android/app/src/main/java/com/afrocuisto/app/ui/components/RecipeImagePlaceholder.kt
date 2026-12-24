package com.afrocuisto.app.ui.components

import com.afrocuisto.app.ui.theme.md_theme_dark_surfaceVariant
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.platform.LocalContext
import coil.compose.AsyncImage
import coil.compose.AsyncImagePainter
import coil.request.ImageRequest
import com.afrocuisto.app.R
import com.afrocuisto.app.ui.theme.isAfroDarkTheme

@Composable
fun RecipeImageOrSkeleton(
    model: Any?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    iconSize: Dp = 30.dp
) {
    val isDark = isAfroDarkTheme()
    val hasValidModel = when (model) {
        null -> false
        is String -> model.isNotBlank()
        else -> true
    }
    var isError by remember(model) { mutableStateOf(false) }
    var isLoaded by remember(model) { mutableStateOf(false) }
    var loadingSeen by remember(model) { mutableStateOf(false) }
    // Visible only for real loads (memory-cache hits go straight to Success and never show it),
    // then fades out in step with the image cross-fade.
    val placeholderAlpha by animateFloatAsState(
        targetValue = if (loadingSeen && !isLoaded) 1f else 0f,
        animationSpec = tween(durationMillis = if (isLoaded) 260 else 0),
        label = "imagePlaceholderAlpha"
    )
    val placeholderColor = if (isDark) md_theme_dark_surfaceVariant else Color(0xFFF1EFEA)
    val context = LocalContext.current
    // Soft cross-fade when the bitmap arrives from network/disk (Coil skips it on memory hits,
    // so already-seen images still appear instantly).
    val request = remember(model, context) {
        if (model is String) {
            ImageRequest.Builder(context).data(model).crossfade(240).build()
        } else {
            model
        }
    }

    Box(modifier = modifier) {
        if (!hasValidModel || isError) {
            RecipeEmptyImageSkeleton(
                isDark = isDark,
                iconSize = iconSize,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            // Loading skeleton: the same calm tone as the page skeletons, without the icon.
            Box(
                Modifier
                    .fillMaxSize()
                    .drawBehind { drawRect(placeholderColor, alpha = placeholderAlpha) }
            )
            AsyncImage(
                model = request,
                contentDescription = contentDescription,
                contentScale = contentScale,
                onState = { state ->
                    isError = state is AsyncImagePainter.State.Error
                    isLoaded = state is AsyncImagePainter.State.Success
                    if (state is AsyncImagePainter.State.Loading) loadingSeen = true
                },
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
fun RecipeEmptyImageSkeleton(
    isDark: Boolean = isAfroDarkTheme(),
    iconSize: Dp = 30.dp,
    modifier: Modifier = Modifier
) {
    val baseColor = if (isDark) md_theme_dark_surfaceVariant else Color(0xFFF1EFEA)
    val iconTint = if (isDark) Color(0xFF6F6870) else Color(0xFFA8A298)

    Box(
        modifier = modifier.background(baseColor),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = painterResource(id = R.drawable.ic_solar_gallery_linear),
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(iconSize)
        )
    }
}
