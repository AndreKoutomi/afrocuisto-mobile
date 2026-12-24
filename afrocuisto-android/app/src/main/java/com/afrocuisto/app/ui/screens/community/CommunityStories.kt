package com.afrocuisto.app.ui.screens.community

import com.afrocuisto.app.ui.components.AfroSheet
import com.afrocuisto.app.ui.theme.md_theme_dark_surfaceVariant
import com.afrocuisto.app.ui.theme.md_theme_dark_surface
import com.afrocuisto.app.ui.theme.afroReadableAccent

import com.afrocuisto.app.ui.components.AutoFitButtonText

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.afrocuisto.app.data.model.CommunityStory
import com.afrocuisto.app.data.model.Recipe
import com.afrocuisto.app.ui.components.AfroHapticKind
import com.afrocuisto.app.ui.components.afroSpringClickable
import com.afrocuisto.app.ui.components.rememberSmoothFlingBehavior
import com.afrocuisto.app.ui.theme.AfroCrimson
import com.afrocuisto.app.ui.theme.AfroOrange
import kotlinx.coroutines.launch

data class StoryAuthorBucket(
    val authorName: String,
    val authorAvatar: String?,
    val stories: List<CommunityStory>
) {
    val hasUnviewed: Boolean get() = stories.any { !it.isViewed }
}

fun groupStoriesByAuthor(stories: List<CommunityStory>): List<StoryAuthorBucket> {
    val now = System.currentTimeMillis()
    val activeStories = stories.filter { it.isActive(now) }
    if (activeStories.isEmpty()) return emptyList()
    return activeStories
        .groupBy { it.authorName.trim().ifBlank { "Gourmet Afro" } }
        .map { (author, items) ->
            StoryAuthorBucket(
                authorName = author,
                authorAvatar = items.firstOrNull { !it.authorAvatar.isNullOrBlank() }?.authorAvatar,
                stories = items
            )
        }
}

@Composable
fun FacebookStoriesStrip(
    buckets: List<StoryAuthorBucket>,
    currentUserName: String,
    currentUserAvatar: String?,
    isDark: Boolean,
    cardSurface: Color,
    border: Color,
    ink: Color,
    onCreateStory: () -> Unit,
    onOpenBucket: (Int) -> Unit
) {
    val cardShape = RoundedCornerShape(16.dp)
    val footerBg = if (isDark) md_theme_dark_surfaceVariant else cardSurface

    LazyRow(
        contentPadding = PaddingValues(horizontal = 18.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        flingBehavior = rememberSmoothFlingBehavior()
    ) {
        // Card 1: "Créer une story" (exact Facebook layout)
        item(key = "create_story_card") {
            Surface(
                shape = cardShape,
                color = footerBg,
                border = BorderStroke(1.dp, border),
                modifier = Modifier
                    .width(108.dp)
                    .height(186.dp)
                    .afroSpringClickable(
                        pressedScale = 0.96f,
                        haptic = AfroHapticKind.SELECTION,
                        onClick = onCreateStory
                    )
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        // Top 66% user photo
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(0.66f)
                                .background(if (isDark) md_theme_dark_surface else Color(0xFFF3EFEF)),
                            contentAlignment = Alignment.Center
                        ) {
                            if (!currentUserAvatar.isNullOrBlank()) {
                                AsyncImage(
                                    model = currentUserAvatar,
                                    contentDescription = currentUserName,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.verticalGradient(
                                                listOf(AfroOrange, AfroCrimson)
                                            )
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = currentUserName.trim().take(1).uppercase().ifBlank { "A" },
                                        color = Color.White,
                                        fontSize = 32.sp,
                                        fontWeight = FontWeight.Black
                                    )
                                }
                            }
                        }

                        // Bottom 34% footer label
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(0.34f)
                                .background(footerBg)
                                .padding(horizontal = 8.dp, vertical = 8.dp),
                            contentAlignment = Alignment.BottomCenter
                        ) {
                            Text(
                                text = "Créer une story",
                                color = ink,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.Center,
                                lineHeight = 13.5.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Centered '+' circle straddling the photo/footer seam
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .offset(y = 104.dp)
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(footerBg)
                            .padding(3.dp)
                            .clip(CircleShape)
                            .background(AfroOrange),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Créer une story",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        // Story Cards (one card per author, exact Facebook style)
        itemsIndexed(buckets, key = { _, bucket -> bucket.authorName }) { index, bucket ->
            val coverStory = bucket.stories.first()
            val ringColor = if (bucket.hasUnviewed) AfroCrimson else Color(0xFF9CA3AF)

            Surface(
                shape = cardShape,
                color = Color.Black,
                border = BorderStroke(1.dp, border),
                modifier = Modifier
                    .width(108.dp)
                    .height(186.dp)
                    .afroSpringClickable(
                        pressedScale = 0.96f,
                        haptic = AfroHapticKind.SELECTION,
                        onClick = { onOpenBucket(index) }
                    )
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    AsyncImage(
                        model = coverStory.imageUrl,
                        contentDescription = bucket.authorName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )

                    // Bottom gradient scrim for crisp name legibility
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    0f to Color.Black.copy(alpha = 0.16f),
                                    0.55f to Color.Transparent,
                                    1f to Color.Black.copy(alpha = 0.72f)
                                )
                            )
                    )

                    // Top-left author avatar with active/viewed ring
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp)
                            .size(38.dp)
                            .clip(CircleShape)
                            .border(2.5.dp, ringColor, CircleShape)
                            .padding(3.5.dp)
                            .clip(CircleShape)
                            .background(AfroOrange),
                        contentAlignment = Alignment.Center
                    ) {
                        if (!bucket.authorAvatar.isNullOrBlank()) {
                            AsyncImage(
                                model = bucket.authorAvatar,
                                contentDescription = bucket.authorName,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Text(
                                text = bucket.authorName.trim().take(1).uppercase(),
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    // Bottom-left author name
                    Text(
                        text = bucket.authorName,
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        lineHeight = 14.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(horizontal = 9.dp, vertical = 9.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateStorySheet(
    recipes: List<Recipe>,
    isDark: Boolean,
    onDismiss: () -> Unit,
    onImportImage: suspend (Uri) -> String?,
    onPublishStory: (imageUrl: String, caption: String?, recipeName: String?, recipeId: String?) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val colors = MaterialTheme.colorScheme
    var selectedImagePath by remember { mutableStateOf<String?>(null) }
    var caption by remember { mutableStateOf("") }
    var selectedRecipe by remember { mutableStateOf<Recipe?>(null) }

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                selectedImagePath = onImportImage(uri)
            }
        }
    }

    LaunchedEffect(Unit) {
        picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }

    AfroSheet(
        tabletScroll = true,
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = if (isDark) colors.surfaceContainer else Color.White,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Créer une story",
                    fontSize = 19.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = colors.onSurface
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Fermer", tint = colors.onSurfaceVariant)
                }
            }

            // Story preview / image picker box
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = if (isDark) colors.surfaceContainerHigh else Color(0xFFF6F4F5),
                border = BorderStroke(1.dp, colors.outline),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(240.dp)
                    .clickable {
                        picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }
            ) {
                if (selectedImagePath != null) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        AsyncImage(
                            model = selectedImagePath,
                            contentDescription = "Aperçu story",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = Color.Black.copy(alpha = 0.55f),
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(10.dp)
                        ) {
                            Text(
                                text = "Changer la photo",
                                color = Color.White,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.PhotoLibrary,
                            contentDescription = null,
                            tint = afroReadableAccent(),
                            modifier = Modifier.size(36.dp)
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "Choisir une photo de votre plat",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.onSurface
                        )
                        Text(
                            text = "Touchez ici pour ouvrir la galerie",
                            fontSize = 12.sp,
                            color = colors.onSurfaceVariant
                        )
                    }
                }
            }

            OutlinedTextField(
                value = caption,
                onValueChange = { caption = it },
                placeholder = { Text("Ajouter une légende…") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = afroReadableAccent(),
                    unfocusedBorderColor = colors.outline
                ),
                modifier = Modifier.fillMaxWidth()
            )

            if (recipes.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    itemsIndexed(recipes.take(12), key = { _, r -> r.id }) { _, recipe ->
                        val isSel = selectedRecipe?.id == recipe.id
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = if (isSel) AfroOrange else if (isDark) colors.surfaceContainerHigh else Color(0xFFF4F1F2),
                            modifier = Modifier.afroSpringClickable(pressedScale = 0.94f) {
                                selectedRecipe = if (isSel) null else recipe
                            }
                        ) {
                            Text(
                                text = recipe.name,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isSel) Color.White else colors.onSurface,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }

            Button(
                onClick = {
                    val img = selectedImagePath ?: return@Button
                    onPublishStory(img, caption.ifBlank { null }, selectedRecipe?.name, selectedRecipe?.id)
                },
                enabled = selectedImagePath != null,
                shape = RoundedCornerShape(20.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = AfroOrange,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                AutoFitButtonText("Partager en story", fontSize = 14.5.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun FacebookStoryViewerDialog(
    buckets: List<StoryAuthorBucket>,
    initialBucketIndex: Int,
    currentUserName: String,
    onDismiss: () -> Unit,
    onMarkViewed: (String) -> Unit,
    onToggleLike: (String) -> Unit,
    onDeleteStory: (String) -> Unit,
    onNavigateToRecipe: (String) -> Unit
) {
    if (buckets.isEmpty()) {
        LaunchedEffect(Unit) { onDismiss() }
        return
    }

    var bucketIdx by remember { mutableIntStateOf(initialBucketIndex.coerceIn(0, buckets.lastIndex)) }
    var storyIdx by remember { mutableIntStateOf(0) }
    var isPaused by remember { mutableStateOf(false) }

    val currentBucket = buckets.getOrNull(bucketIdx)
    val currentStory = currentBucket?.stories?.getOrNull(storyIdx)

    if (currentBucket == null || currentStory == null) {
        LaunchedEffect(Unit) { onDismiss() }
        return
    }

    val progress = remember(bucketIdx, storyIdx, currentStory.id) { Animatable(0f) }

    LaunchedEffect(currentStory.id) {
        onMarkViewed(currentStory.id)
    }

    LaunchedEffect(bucketIdx, storyIdx, isPaused, currentStory.id) {
        if (!isPaused) {
            val remainingMs = ((1f - progress.value) * (currentStory.duration * 1000)).toInt().coerceAtLeast(100)
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = remainingMs, easing = LinearEasing)
            )
            if (progress.value >= 0.999f) {
                if (storyIdx < currentBucket.stories.lastIndex) {
                    storyIdx += 1
                } else if (bucketIdx < buckets.lastIndex) {
                    bucketIdx += 1
                    storyIdx = 0
                } else {
                    onDismiss()
                }
            }
        }
    }

    val chromeAlpha by animateFloatAsState(
        targetValue = if (isPaused) 0.15f else 1f,
        animationSpec = tween(180),
        label = "storyChromeAlpha"
    )
    val likeScale by animateFloatAsState(
        targetValue = if (currentStory.isLiked) 1.2f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "storyLikePop"
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .pointerInput(bucketIdx, storyIdx, buckets.size) {
                    detectTapGestures(
                        onPress = {
                            isPaused = true
                            tryAwaitRelease()
                            isPaused = false
                        },
                        onTap = { offset ->
                            if (offset.x < size.width * 0.33f) {
                                // Previous
                                if (storyIdx > 0) {
                                    storyIdx -= 1
                                } else if (bucketIdx > 0) {
                                    bucketIdx -= 1
                                    storyIdx = buckets[bucketIdx].stories.lastIndex
                                }
                            } else {
                                // Next
                                if (storyIdx < currentBucket.stories.lastIndex) {
                                    storyIdx += 1
                                } else if (bucketIdx < buckets.lastIndex) {
                                    bucketIdx += 1
                                    storyIdx = 0
                                } else {
                                    onDismiss()
                                }
                            }
                        }
                    )
                }
        ) {
            AsyncImage(
                model = currentStory.imageUrl,
                contentDescription = currentStory.title,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )

            // Top & bottom subtle gradients
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0f to Color.Black.copy(alpha = 0.55f),
                            0.2f to Color.Transparent,
                            0.78f to Color.Transparent,
                            1f to Color.Black.copy(alpha = 0.65f)
                        )
                    )
            )

            // Top Progress Bars + Author Header
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 10.dp)
                    .graphicsLayer { alpha = chromeAlpha }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    currentBucket.stories.forEachIndexed { idx, _ ->
                        val barFill = when {
                            idx < storyIdx -> 1f
                            idx == storyIdx -> progress.value
                            else -> 0f
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(2.5.dp)
                                .clip(RoundedCornerShape(50))
                                .background(Color.White.copy(alpha = 0.32f))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth(barFill)
                                    .background(Color.White)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(AfroOrange),
                            contentAlignment = Alignment.Center
                        ) {
                            if (!currentBucket.authorAvatar.isNullOrBlank()) {
                                AsyncImage(
                                    model = currentBucket.authorAvatar,
                                    contentDescription = currentBucket.authorName,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Text(
                                    text = currentBucket.authorName.take(1).uppercase(),
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = currentBucket.authorName,
                                    color = Color.White,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                if (currentStory.timeLabel.isNotBlank()) {
                                    Text(
                                        text = "• ${currentStory.timeLabel}",
                                        color = Color.White.copy(alpha = 0.72f),
                                        fontSize = 12.5.sp
                                    )
                                }
                            }
                            if (!currentStory.recipeName.isNullOrBlank()) {
                                Text(
                                    text = currentStory.recipeName,
                                    color = Color.White.copy(alpha = 0.85f),
                                    fontSize = 12.5.sp,
                                    modifier = Modifier.clickable {
                                        currentStory.recipeId?.let {
                                            onDismiss()
                                            onNavigateToRecipe(it)
                                        }
                                    }
                                )
                            }
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (currentBucket.authorName.equals(currentUserName, ignoreCase = true)) {
                            IconButton(onClick = {
                                onDeleteStory(currentStory.id)
                                if (currentBucket.stories.size <= 1 && buckets.size <= 1) {
                                    onDismiss()
                                }
                            }) {
                                Icon(
                                    imageVector = Icons.Default.DeleteOutline,
                                    contentDescription = "Supprimer la story",
                                    tint = Color.White
                                )
                            }
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Fermer",
                                tint = Color.White
                            )
                        }
                    }
                }
            }

            // Bottom Caption & Reaction Bar
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 14.dp)
                    .graphicsLayer { alpha = chromeAlpha },
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AnimatedVisibility(
                    visible = !currentStory.caption.isNullOrBlank(),
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    Text(
                        text = currentStory.caption.orEmpty(),
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${currentStory.viewsCount} vue${if (currentStory.viewsCount > 1) "s" else ""}",
                        color = Color.White.copy(alpha = 0.78f),
                        fontSize = 12.sp
                    )

                    Surface(
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.16f),
                        modifier = Modifier
                            .graphicsLayer {
                                scaleX = likeScale
                                scaleY = likeScale
                            }
                            .clickable { onToggleLike(currentStory.id) }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = if (currentStory.isLiked) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                contentDescription = "J'aime",
                                tint = if (currentStory.isLiked) Color(0xFFEF4444) else Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                            if (currentStory.likesCount > 0) {
                                Text(
                                    text = "${currentStory.likesCount}",
                                    color = Color.White,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
