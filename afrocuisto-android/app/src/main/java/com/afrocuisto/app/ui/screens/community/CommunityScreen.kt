package com.afrocuisto.app.ui.screens.community

import com.afrocuisto.app.ui.tips.AppTip
import com.afrocuisto.app.ui.tips.tipAnchor
import com.afrocuisto.app.ui.components.AfroSheet
import com.afrocuisto.app.ui.components.EditorialSearchButton
import com.afrocuisto.app.ui.components.EditorialSearchReveal
import com.afrocuisto.app.ui.theme.LikeRed
import com.afrocuisto.app.data.model.CommunityModeration
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarDuration
import com.afrocuisto.app.ui.components.RecipeImageOrSkeleton
import com.afrocuisto.app.ui.components.AfroSpatialEasing
import androidx.compose.ui.window.PopupProperties
import androidx.compose.ui.window.Popup
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.Icons
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.border
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.fadeOut
import androidx.compose.animation.fadeIn
import androidx.compose.animation.expandVertically
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.AnimatedVisibility
import com.afrocuisto.app.ui.theme.afroReadableAccent

import com.afrocuisto.app.ui.components.AutoFitButtonText

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.afrocuisto.app.R
import com.afrocuisto.app.data.model.CommunityPost
import com.afrocuisto.app.data.model.PostComment
import com.afrocuisto.app.data.model.Recipe
import com.afrocuisto.app.data.repository.CommunityRepository
import com.afrocuisto.app.data.repository.RecipeRepository
import com.afrocuisto.app.data.repository.UserPreferencesState
import com.afrocuisto.app.ui.components.AfroHapticKind
import com.afrocuisto.app.ui.components.AfroPullToRefreshBox
import com.afrocuisto.app.ui.components.EditorialPageHeader
import com.afrocuisto.app.ui.components.afroSpringClickable
import com.afrocuisto.app.ui.components.rememberAfroHaptics
import com.afrocuisto.app.ui.components.rememberSmoothFlingBehavior
import com.afrocuisto.app.ui.theme.AfroOrange
import com.afrocuisto.app.ui.theme.isAfroDarkTheme
import kotlinx.coroutines.launch

private val CommunityRadius28 = RoundedCornerShape(28.dp)
private val CommunityTopSheetRadius28 = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)

private data class FeedFilter(val id: String, val label: String)
private data class ReactionChoice(val id: String, val iconRes: Int, val label: String)

private val feedFilters = listOf(
    FeedFilter("all", "Pour vous"),
    FeedFilter("recipe", "Recettes"),
    FeedFilter("question", "Questions"),
    FeedFilter("tip", "Astuces"),
    FeedFilter("mine", "Mes posts"),
    FeedFilter("saved", "Enregistrés")
)

private val reactions = listOf(
    ReactionChoice("heart", R.drawable.ic_solar_heart_liked, "J’aime"),
    ReactionChoice("fire", R.drawable.ic_solar_fire_bold, "Chaud"),
    ReactionChoice("clap", R.drawable.ic_solar_like_bold, "Bravo"),
    ReactionChoice("yum", R.drawable.ic_solar_chef_hat_heart_bold, "Miam")
)

@Composable
fun CommunityScreen(
    onNavigateToRecipeDetail: (String) -> Unit,
    repository: CommunityRepository,
    recipeRepository: RecipeRepository,
    userPreferences: UserPreferencesState
) {
    val isDark = isAfroDarkTheme()
    val colors = MaterialTheme.colorScheme
    val posts by repository.posts.collectAsState(initial = emptyList())
    val stories by repository.stories.collectAsState(initial = emptyList())
    val storyBuckets = remember(stories) { groupStoriesByAuthor(stories) }
    val recipes by recipeRepository.recipes.collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    val haptics = rememberAfroHaptics()
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var searchOpen by remember { mutableStateOf(false) }
    var selectedFilter by remember { mutableStateOf("all") }
    var showCreatePost by remember { mutableStateOf(false) }
    var showCreateStory by remember { mutableStateOf(false) }
    var viewerBucketIndex by remember { mutableStateOf<Int?>(null) }
    var commentsPostId by remember { mutableStateOf<String?>(null) }
    var fullscreenImagePost by remember { mutableStateOf<CommunityPost?>(null) }
    val currentUserName = userPreferences.displayName
    val listState = rememberLazyListState()
    val session by repository.session.collectAsState()
    val moderation by repository.moderation.collectAsState(initial = CommunityModeration())
    val signedIn = session.isAuthenticated
    val isOwn: (CommunityPost) -> Boolean = remember(session, currentUserName) {
        { p ->
            if (session.isAuthenticated && !p.authorId.isNullOrBlank()) p.authorId == session.userId
            else p.authorName.equals(currentUserName, ignoreCase = true)
        }
    }
    var optionsPost by remember { mutableStateOf<CommunityPost?>(null) }
    var reportTarget by remember { mutableStateOf<CommunityPost?>(null) }
    var editTarget by remember { mutableStateOf<CommunityPost?>(null) }
    var deleteTarget by remember { mutableStateOf<CommunityPost?>(null) }
    var authorTarget by remember { mutableStateOf<CommunityPost?>(null) }
    var showHiddenSheet by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    @Suppress("DEPRECATION")
    val clipboard = LocalClipboardManager.current
    fun notify(message: String, actionLabel: String? = null, onAction: () -> Unit = {}) {
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            val result = snackbarHostState.showSnackbar(message, actionLabel = actionLabel, duration = SnackbarDuration.Short)
            if (result == SnackbarResult.ActionPerformed) onAction()
        }
    }

    LaunchedEffect(Unit) {
        repository.refreshFromSupabase()
    }

    val filteredPosts = remember(posts, searchQuery, selectedFilter, isOwn, moderation) {
        val query = searchQuery.trim()
        posts.filter { post ->
            val own = isOwn(post)
            val hiddenForMe = !own && (post.id in moderation.hiddenPostIds ||
                repository.authorKey(post) in moderation.mutedAuthors)
            if (hiddenForMe) return@filter false
            val matchesQuery = query.isBlank() || listOfNotNull(
                post.authorName,
                post.content,
                post.recipeName,
                post.region
            ).any { it.contains(query, ignoreCase = true) } ||
                post.tags.any { "#$it".contains(query.removePrefix("#").let { q -> "#$q" }, ignoreCase = true) }
            val matchesFilter = when (selectedFilter) {
                "recipe" -> !post.recipeName.isNullOrBlank() || post.type == "recipe"
                "question" -> post.type == "question" || (post.type == "general" && post.content.contains("?"))
                "tip" -> post.type == "tip"
                "mine" -> own
                "saved" -> post.isBookmarked
                else -> true
            }
            matchesQuery && matchesFilter
        }
    }

    // Palette « fil social » : fond uni, séparateurs fins, pas de cartes.
    val surface = colors.background
    val cardSurface = if (isDark) colors.surface else Color.White
    val ink = if (isDark) colors.onBackground else Color(0xFF16131A)
    val secondary = if (isDark) colors.onSurfaceVariant else Color(0xFF7A7480)
    val subtle = if (isDark) Color.White.copy(alpha = 0.07f) else Color(0xFFF3F1F2)
    val border = if (isDark) colors.outlineVariant else Color(0xFFEAE6E8)

    // Bouton « écrire » flottant, masqué quand on descend dans le fil (comme X / Threads).
    var fabVisible by remember { mutableStateOf(true) }
    LaunchedEffect(listState) {
        var lastIndex = 0
        var lastOffset = 0
        snapshotFlow { listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset }
            .collect { (index, offset) ->
                val delta = if (index == lastIndex) offset - lastOffset else (index - lastIndex) * 400
                if (delta > 12) fabVisible = false else if (delta < -12) fabVisible = true
                if (index == 0 && offset < 40) fabVisible = true
                lastIndex = index
                lastOffset = offset
            }
    }
    val fabProgress by animateFloatAsState(
        targetValue = if (fabVisible) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow),
        label = "communityFab"
    )

    Box(Modifier.fillMaxSize().background(surface)) {
        Column(Modifier.fillMaxSize()) {
            CommunityTopBar(
                ink = ink,
                secondary = secondary,
                subtle = subtle,
                hiddenCount = moderation.hiddenPostIds.size + moderation.mutedAuthors.size,
                onShowHidden = { showHiddenSheet = true },
                searchOpen = searchOpen,
                onToggleSearch = {
                    searchOpen = !searchOpen
                    if (!searchOpen) searchQuery = ""
                }
            )

            Box(Modifier.padding(horizontal = 20.dp)) {
                EditorialSearchReveal(
                    open = searchOpen,
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    onClose = { searchOpen = false },
                    placeholder = "Chercher un plat, une idée, un cuisinier…",
                    topSpacing = 6.dp,
                    bottomSpacing = 6.dp
                )
            }

            CommunityTabs(
                selected = selectedFilter,
                ink = ink,
                secondary = secondary,
                border = border,
                onSelect = { id ->
                    if (id != selectedFilter) {
                        haptics.selectionTick()
                        selectedFilter = id
                        scope.launch { listState.animateScrollToItem(0) }
                    }
                }
            )

            AfroPullToRefreshBox(
                onRefresh = {
                    recipeRepository.refreshFromSupabase()
                    repository.refreshFromSupabase()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 110.dp),
                    flingBehavior = rememberSmoothFlingBehavior()
                ) {
                    if (selectedFilter == "all" && searchQuery.isBlank()) {
                        item(key = "facebook_stories_strip") {
                            Box(Modifier.padding(top = 12.dp, bottom = 12.dp)) {
                                FacebookStoriesStrip(
                                    buckets = storyBuckets,
                                    currentUserName = currentUserName,
                                    currentUserAvatar = userPreferences.avatarUrl,
                                    isDark = isDark,
                                    cardSurface = cardSurface,
                                    border = border,
                                    ink = ink,
                                    onCreateStory = { showCreateStory = true },
                                    onOpenBucket = { idx -> viewerBucketIndex = idx }
                                )
                            }
                            FeedDivider(border)
                        }

                        item(key = "post_composer") {
                            ThreadComposer(
                                name = currentUserName,
                                avatarUrl = userPreferences.avatarUrl,
                                ink = ink,
                                secondary = secondary,
                                subtle = subtle,
                                border = border,
                                onClick = { showCreatePost = true }
                            )
                            FeedDivider(border)
                        }
                    }

                    if (filteredPosts.isEmpty()) {
                        item(key = "empty_community") {
                            Box(Modifier.padding(top = 18.dp)) {
                                EmptyCommunityState(
                                    filter = selectedFilter,
                                    ink = ink,
                                    secondary = secondary,
                                    cardSurface = cardSurface,
                                    border = border,
                                    onCreate = { showCreatePost = true },
                                    onClearSearch = { searchQuery = ""; selectedFilter = "all" }
                                )
                            }
                        }
                    } else {
                        items(filteredPosts, key = { it.id }, contentType = { "community_post" }) { post ->
                            FeedPost(
                                post = post,
                                isOwn = isOwn(post),
                                ink = ink,
                                secondary = secondary,
                                subtle = subtle,
                                border = border,
                                onReact = { reaction ->
                                    haptics.selectionTick()
                                    repository.toggleReaction(post.id, reaction)
                                },
                                onComments = { commentsPostId = post.id },
                                onBookmark = {
                                    haptics.selectionTick()
                                    repository.toggleBookmark(post.id)
                                },
                                onShare = {
                                    repository.recordShare(post.id)
                                    val shareText = buildString {
                                        append("${post.authorName} sur Kokot : ${post.content}")
                                        post.recipeName?.let { append("\nRecette : $it") }
                                    }
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, shareText)
                                    }
                                    runCatching { context.startActivity(Intent.createChooser(shareIntent, "Partager cette publication")) }
                                },
                                onRecipeClick = { post.recipeId?.let(onNavigateToRecipeDetail) },
                                onImageClick = {
                                    haptics.navigationTap()
                                    fullscreenImagePost = post
                                },
                                onMore = { optionsPost = post },
                                onAuthorClick = { authorTarget = post },
                                onTagClick = { tag ->
                                    haptics.selectionTick()
                                    searchOpen = true
                                    searchQuery = "#$tag"
                                    selectedFilter = "all"
                                    scope.launch { listState.animateScrollToItem(0) }
                                }
                            )
                            FeedDivider(border)
                        }
                    }
                }
            }
        }

        // Bouton flottant « écrire ».
        Surface(
            color = AfroOrange,
            contentColor = Color.White,
            shape = RoundedCornerShape(20.dp),
            shadowElevation = 6.dp,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 18.dp, bottom = 18.dp)
                .size(58.dp)
                .graphicsLayer {
                    alpha = fabProgress
                    scaleX = 0.6f + 0.4f * fabProgress
                    scaleY = 0.6f + 0.4f * fabProgress
                    translationY = (1f - fabProgress) * 24.dp.toPx()
                }
                .afroSpringClickable(
                    enabled = fabProgress > 0.5f,
                    pressedScale = 0.9f,
                    haptic = AfroHapticKind.SUCCESS
                ) { showCreatePost = true }
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_solar_pen_linear),
                    contentDescription = "Nouvelle publication",
                    modifier = Modifier.size(24.dp)
                )
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 16.dp, vertical = 90.dp)
        )
    }

    if (showCreateStory) {
        CreateStorySheet(
            recipes = recipes,
            isDark = isDark,
            onDismiss = { showCreateStory = false },
            onImportImage = { uri -> repository.importPostImage(uri) },
            onPublishStory = { imageUrl, caption, recipeName, recipeId ->
                repository.addStory(
                    imageUrl = imageUrl,
                    caption = caption,
                    recipeName = recipeName,
                    recipeId = recipeId,
                    authorName = userPreferences.displayName,
                    authorAvatar = userPreferences.avatarUrl
                )
                haptics.actionSuccess()
                showCreateStory = false
            }
        )
    }

    viewerBucketIndex?.let { startIdx ->
        FacebookStoryViewerDialog(
            buckets = storyBuckets,
            initialBucketIndex = startIdx,
            currentUserName = currentUserName,
            onDismiss = { viewerBucketIndex = null },
            onMarkViewed = { storyId -> repository.markStoryViewed(storyId) },
            onToggleLike = { storyId ->
                haptics.selectionTick()
                repository.toggleStoryLike(storyId)
            },
            onDeleteStory = { storyId -> repository.deleteStory(storyId) },
            onNavigateToRecipe = onNavigateToRecipeDetail
        )
    }

    if (showCreatePost) {
        CreatePostSheet(
            authorName = userPreferences.displayName,
            authorRole = userPreferences.roleTitle,
            authorCountry = userPreferences.favoriteTerroir,
            authorAvatar = userPreferences.avatarUrl,
            recipes = recipes,
            isDark = isDark,
            onDismiss = { showCreatePost = false },
            onPublish = { content, recipe, imageUri, postType ->
                scope.launch {
                    val imageUrl = imageUri?.let { repository.importPostImage(it) }
                    repository.addPost(
                        content = content,
                        recipeName = recipe?.name,
                        recipeId = recipe?.id,
                        imageUrl = imageUrl,
                        authorName = userPreferences.displayName,
                        authorAvatar = userPreferences.avatarUrl,
                        authorRole = userPreferences.roleTitle,
                        authorCountry = userPreferences.favoriteTerroir,
                        postType = postType
                    )
                    haptics.actionSuccess()
                    showCreatePost = false
                    if (!signedIn) notify("Publié sur ce téléphone. Connectez-vous pour le partager avec la communauté.")
                    listState.animateScrollToItem(0)
                }
            }
        )
    }

    val commentsPost = commentsPostId?.let { id -> posts.firstOrNull { it.id == id } }
    if (commentsPost != null) {
        CommentsSheet(
            post = commentsPost,
            authorName = userPreferences.displayName,
            authorAvatar = userPreferences.avatarUrl,
            isDark = isDark,
            onDismiss = { commentsPostId = null },
            onAddComment = { repository.addComment(commentsPost.id, it, userPreferences.displayName, userPreferences.avatarUrl) },
            onLikeComment = { comment -> repository.toggleCommentLike(commentsPost.id, comment.id) },
            isOwnComment = { c ->
                if (signedIn && !c.authorId.isNullOrBlank()) c.authorId == session.userId
                else c.authorName.equals(currentUserName, ignoreCase = true)
            },
            onDeleteComment = { c -> repository.deleteComment(commentsPost.id, c.id) },
            onCopyComment = { c ->
                clipboard.setText(AnnotatedString(c.content))
                notify("Commentaire copié")
            }
        )
    }

    fullscreenImagePost?.let { post ->
        val img = post.imageUrl ?: post.recipeImage
        if (!img.isNullOrBlank()) {
            FullScreenPostImageDialog(
                imageUrl = img,
                authorName = post.authorName,
                recipeName = post.recipeName,
                onDismiss = { fullscreenImagePost = null }
            )
        }
    }

    optionsPost?.let { target ->
        val own = isOwn(target)
        val options = buildList {
            if (own) {
                add(PostOption("Modifier le texte", iconRes = R.drawable.ic_solar_pen_linear) { editTarget = target })
            }
            add(
                PostOption(
                    if (target.isBookmarked) "Retirer des enregistrés" else "Enregistrer",
                    iconRes = if (target.isBookmarked) R.drawable.ic_solar_bookmark_bold else R.drawable.ic_solar_bookmark_linear
                ) {
                    repository.toggleBookmark(target.id)
                    notify(if (target.isBookmarked) "Retiré des enregistrés" else "Enregistré dans l’onglet Enregistrés")
                }
            )
            if (target.recipeId != null) {
                add(PostOption("Voir la recette", iconRes = R.drawable.ic_solar_cat_fork_knife_outline) { onNavigateToRecipeDetail(target.recipeId) })
            }
            add(PostOption("Copier le texte", iconRes = R.drawable.ic_solar_copy_linear) {
                clipboard.setText(AnnotatedString(target.content))
                notify("Texte copié")
            })
            if (!own) {
                add(PostOption("Masquer cette publication", iconRes = R.drawable.ic_solar_eye_closed_linear) {
                    repository.setPostHidden(target.id, true)
                    notify("Publication masquée", "Annuler") { repository.setPostHidden(target.id, false) }
                })
                add(PostOption("Masquer les publications de ${target.authorName}", iconRes = R.drawable.ic_solar_user_block_linear) {
                    val key = repository.authorKey(target)
                    repository.setAuthorMuted(key, true)
                    notify("Publications de ${target.authorName} masquées", "Annuler") { repository.setAuthorMuted(key, false) }
                })
                add(PostOption("Signaler", iconRes = R.drawable.ic_solar_flag_linear, destructive = true) { reportTarget = target })
            } else {
                add(PostOption("Supprimer", iconRes = R.drawable.ic_solar_close_linear, destructive = true) { deleteTarget = target })
            }
        }
        PostOptionsSheet(post = target, options = options, onDismiss = { optionsPost = null })
    }

    reportTarget?.let { target ->
        ReportPostSheet(
            authorName = target.authorName,
            signedIn = signedIn,
            onDismiss = { reportTarget = null },
            onSubmit = { reason ->
                reportTarget = null
                scope.launch {
                    val sent = repository.reportPost(target.id, reason)
                    haptics.actionSuccess()
                    notify(
                        if (sent) "Merci, l’équipe Kokot va examiner cette publication."
                        else "Publication masquée sur ce téléphone."
                    )
                }
            }
        )
    }

    editTarget?.let { target ->
        EditPostSheet(
            initial = target.content,
            onDismiss = { editTarget = null },
            onSave = { text ->
                repository.editPost(target.id, text)
                haptics.actionSuccess()
                editTarget = null
                notify("Publication modifiée")
            }
        )
    }

    deleteTarget?.let { target ->
        ConfirmDeleteDialog(
            title = "Supprimer la publication ?",
            message = "Elle disparaîtra du fil avec ses réactions et ses commentaires. Cette action est définitive.",
            onDismiss = { deleteTarget = null },
            onConfirm = {
                repository.deletePost(target.id)
                notify("Publication supprimée")
            }
        )
    }

    authorTarget?.let { target ->
        val key = repository.authorKey(target)
        val authorPosts = posts.filter { repository.authorKey(it) == key }
        AuthorSheet(
            authorPost = target,
            posts = authorPosts,
            isSelf = isOwn(target),
            isMuted = key in moderation.mutedAuthors,
            onDismiss = { authorTarget = null },
            onOpenPost = { post ->
                authorTarget = null
                searchQuery = ""
                searchOpen = false
                selectedFilter = "all"
                scope.launch {
                    val idx = filteredPosts.indexOfFirst { it.id == post.id }
                    val offset = listState.layoutInfo.totalItemsCount - filteredPosts.size
                    if (idx >= 0) listState.animateScrollToItem((idx + offset).coerceAtLeast(0))
                }
            },
            onToggleMute = {
                val muted = key in moderation.mutedAuthors
                repository.setAuthorMuted(key, !muted)
                if (!muted) notify("Publications de ${target.authorName} masquées", "Annuler") { repository.setAuthorMuted(key, false) }
            }
        )
    }

    if (showHiddenSheet) {
        HiddenContentSheet(
            hiddenCount = (moderation.hiddenPostIds - moderation.reportedPostIds).size,
            mutedCount = moderation.mutedAuthors.size,
            onDismiss = { showHiddenSheet = false },
            onRestoreAll = {
                repository.clearHiddenContent()
                notify("Contenus masqués réaffichés")
            }
        )
    }
}

// ---------------------------------------------------------------------------------------------
// En-tête, onglets, composeur
// ---------------------------------------------------------------------------------------------

@Composable
private fun CommunityTopBar(
    ink: Color,
    secondary: Color,
    subtle: Color,
    hiddenCount: Int,
    onShowHidden: () -> Unit,
    searchOpen: Boolean,
    onToggleSearch: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            "Communauté",
            color = ink,
            fontSize = 26.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = (-0.6).sp,
            modifier = Modifier.weight(1f)
        )
        if (hiddenCount > 0) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onShowHidden),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_solar_eye_closed_linear),
                    contentDescription = "Contenus masqués ($hiddenCount)",
                    tint = secondary,
                    modifier = Modifier.size(21.dp)
                )
            }
            Spacer(Modifier.width(6.dp))
        }
        EditorialSearchButton(open = searchOpen, onToggle = onToggleSearch)
    }
}

@Composable
private fun CommunityTabs(
    selected: String,
    ink: Color,
    secondary: Color,
    border: Color,
    onSelect: (String) -> Unit
) {
    val accent = afroReadableAccent()
    Column {
        LazyRow(
            contentPadding = PaddingValues(horizontal = 10.dp),
            flingBehavior = rememberSmoothFlingBehavior()
        ) {
            items(feedFilters, key = { it.id }) { filter ->
                val isSelected = selected == filter.id
                val indicator by animateFloatAsState(
                    targetValue = if (isSelected) 1f else 0f,
                    animationSpec = spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessMediumLow),
                    label = "tabIndicator"
                )
                val labelColor by animateColorAsState(
                    targetValue = if (isSelected) ink else secondary,
                    animationSpec = tween(180),
                    label = "tabLabel"
                )
                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onSelect(filter.id) }
                        .padding(horizontal = 12.dp)
                        .padding(top = 10.dp)
                        .width(IntrinsicSize.Max),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        filter.label,
                        color = labelColor,
                        fontSize = 15.sp,
                        fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                        maxLines = 1
                    )
                    Spacer(Modifier.height(10.dp))
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                            .graphicsLayer {
                                scaleX = indicator
                                alpha = indicator
                            }
                            .background(accent, RoundedCornerShape(50))
                    )
                }
            }
        }
        FeedDivider(border)
    }
}

@Composable
private fun FeedDivider(color: Color) {
    Box(
        Modifier
            .fillMaxWidth()
            .height(0.7.dp)
            .background(color)
    )
}

@Composable
private fun ThreadComposer(
    name: String,
    avatarUrl: String,
    ink: Color,
    secondary: Color,
    subtle: Color,
    border: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AsyncImage(
            model = avatarUrl,
            contentDescription = name,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(subtle)
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(name.ifBlank { "Vous" }, color = ink, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("Quoi de neuf en cuisine ?", color = secondary, fontSize = 15.sp, maxLines = 1)
            Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                Icon(painterResource(R.drawable.ic_solar_gallery_linear), contentDescription = null, tint = secondary, modifier = Modifier.size(19.dp))
                Icon(painterResource(R.drawable.ic_solar_cat_fork_knife_outline), contentDescription = null, tint = secondary, modifier = Modifier.size(19.dp))
            }
        }
        Surface(
            modifier = Modifier.tipAnchor(AppTip.COMMUNITY_POST),
            color = Color.Transparent,
            shape = CommunityRadius28,
            border = BorderStroke(1.dp, border)
        ) {
            Text(
                "Publier",
                color = ink,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Publication
// ---------------------------------------------------------------------------------------------

@Composable
private fun FeedPost(
    post: CommunityPost,
    isOwn: Boolean,
    ink: Color,
    secondary: Color,
    subtle: Color,
    border: Color,
    onReact: (String) -> Unit,
    onComments: () -> Unit,
    onBookmark: () -> Unit,
    onShare: () -> Unit,
    onRecipeClick: () -> Unit,
    onImageClick: () -> Unit,
    onMore: () -> Unit,
    onAuthorClick: () -> Unit,
    onTagClick: (String) -> Unit
) {
    var expanded by remember(post.id) { mutableStateOf(false) }
    var canExpand by remember(post.id) { mutableStateOf(false) }
    val image = post.imageUrl ?: post.recipeImage
    val liked = post.myReaction != null || post.isLiked
    val accent = afroReadableAccent()
    val totalReactions = if (post.reactionCounts.isNotEmpty()) post.reactionCounts.values.sum() else post.likesCount

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 8.dp, top = 14.dp, bottom = 4.dp)
    ) {
        AsyncImage(
            model = post.authorAvatar,
            contentDescription = post.authorName,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(subtle)
                .clickable(onClick = onAuthorClick)
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            // Nom · temps        •••
            Row(verticalAlignment = Alignment.CenterVertically) {
                Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        post.authorName,
                        color = ink,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .clip(RoundedCornerShape(6.dp))
                            .clickable(onClick = onAuthorClick)
                    )
                    if (post.createdAt.isNotBlank()) {
                        Text(
                            "  ·  ${post.createdAt}${if (post.isEdited) " · modifié" else ""}",
                            color = secondary,
                            fontSize = 13.5.sp,
                            maxLines = 1
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onMore),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_solar_menu_dots_linear),
                        contentDescription = "Options de la publication",
                        tint = secondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            val meta = listOfNotNull(post.authorRole, post.authorCountry).filter { it.isNotBlank() }.joinToString(" · ")
            val kind = postKindOf(post.type)?.takeIf { it.id != "general" }
            if (meta.isNotBlank() || kind != null) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(end = 8.dp)) {
                    if (kind != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(CommunityRadius28)
                                .background(accent.copy(alpha = 0.09f))
                                .padding(start = 7.dp, end = 9.dp, top = 2.dp, bottom = 2.dp)
                        ) {
                            Icon(painterResource(kind.iconRes), contentDescription = null, tint = accent, modifier = Modifier.size(13.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(kind.label, color = accent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        if (meta.isNotBlank()) Spacer(Modifier.width(6.dp))
                    }
                    if (meta.isNotBlank()) {
                        Text(meta, color = secondary, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }

            if (post.content.isNotBlank()) {
                val linked = remember(post.content, accent) {
                    buildAnnotatedString {
                        var last = 0
                        hashtagPattern.findAll(post.content).forEach { match ->
                            append(post.content.substring(last, match.range.first))
                            val tag = match.groupValues[1].lowercase()
                            withLink(
                                LinkAnnotation.Clickable(
                                    tag = tag,
                                    styles = TextLinkStyles(SpanStyle(color = accent, fontWeight = FontWeight.SemiBold))
                                ) { onTagClick(tag) }
                            ) { append(match.value) }
                            last = match.range.last + 1
                        }
                        append(post.content.substring(last))
                    }
                }
                Text(
                    linked,
                    color = ink,
                    fontSize = 15.sp,
                    lineHeight = 21.sp,
                    maxLines = if (expanded) Int.MAX_VALUE else 6,
                    overflow = TextOverflow.Ellipsis,
                    onTextLayout = { if (!expanded) canExpand = it.hasVisualOverflow },
                    modifier = Modifier
                        .padding(top = 6.dp, end = 8.dp)
                        .animateContentSize(tween(220, easing = AfroSpatialEasing))
                )
                if (canExpand && !expanded) {
                    Text(
                        "Voir plus",
                        color = secondary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .clickable { expanded = true }
                    )
                }
            }

            if (image != null) {
                PostMedia(
                    image = image,
                    contentDescription = post.recipeName ?: "Photo partagée",
                    liked = liked,
                    subtle = subtle,
                    border = border,
                    onDoubleTapLike = { if (!liked) onReact("heart") },
                    onOpen = onImageClick
                )
            }

            if (!post.recipeName.isNullOrBlank()) {
                RecipeChip(
                    name = post.recipeName,
                    clickable = post.recipeId != null,
                    subtle = subtle,
                    ink = ink,
                    onClick = onRecipeClick
                )
            }

            // Actions : réagir · commenter · partager ............ enregistrer
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ReactAction(
                    post = post,
                    liked = liked,
                    count = totalReactions,
                    secondary = secondary,
                    onReact = onReact
                )
                PostAction(
                    iconRes = R.drawable.ic_solar_chat_dots_linear,
                    label = if (post.commentsCount > 0) compactCount(post.commentsCount) else if (post.type == "question") "Répondre" else null,
                    contentDescription = if (post.type == "question") "Répondre à la question" else "Commenter",
                    tint = secondary,
                    onClick = onComments
                )
                PostAction(
                    iconRes = R.drawable.ic_solar_share_linear,
                    label = if (post.sharesCount > 0) compactCount(post.sharesCount) else null,
                    contentDescription = "Partager",
                    tint = secondary,
                    onClick = onShare
                )
                Spacer(Modifier.weight(1f))
                PostAction(
                    iconRes = if (post.isBookmarked) R.drawable.ic_solar_bookmark_bold else R.drawable.ic_solar_bookmark_linear,
                    label = null,
                    contentDescription = if (post.isBookmarked) "Retirer des enregistrés" else "Enregistrer",
                    tint = if (post.isBookmarked) accent else secondary,
                    onClick = onBookmark
                )
            }

            // Résumé des réactions façon Facebook + aperçu du premier commentaire façon Threads.
            val topReactions = reactions
                .map { it to (post.reactionCounts[it.id] ?: 0) }
                .filter { it.second > 0 }
                .sortedByDescending { it.second }
                .take(3)
            if (topReactions.isNotEmpty() || post.commentsCount > 0) {
                Row(
                    modifier = Modifier
                        .padding(top = 2.dp, bottom = 6.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onComments)
                        .padding(vertical = 4.dp, horizontal = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (topReactions.isNotEmpty()) {
                        Row(horizontalArrangement = Arrangement.spacedBy((-3).dp)) {
                            topReactions.forEach { (reaction, _) ->
                                Box(
                                    modifier = Modifier
                                        .size(19.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.background)
                                        .padding(1.5.dp)
                                        .clip(CircleShape)
                                        .background(accent),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(painterResource(reaction.iconRes), contentDescription = reaction.label, tint = Color.White, modifier = Modifier.size(10.dp))
                                }
                            }
                        }
                        Spacer(Modifier.width(6.dp))
                    }
                    val parts = buildList {
                        if (totalReactions > 0) add("$totalReactions ${if (totalReactions > 1) "réactions" else "réaction"}")
                        if (post.commentsCount > 0) add("${post.commentsCount} ${if (post.commentsCount > 1) "réponses" else "réponse"}")
                    }
                    Text(parts.joinToString("  ·  "), color = secondary, fontSize = 13.sp)
                }
            }

            post.comments.firstOrNull()?.let { first ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(end = 8.dp, bottom = 8.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onComments)
                        .background(subtle)
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    AsyncImage(
                        model = first.authorAvatar,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(border)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        buildAnnotatedString {
                            withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = ink)) { append(first.authorName) }
                            append("  ")
                            append(first.content)
                        },
                        color = ink.copy(alpha = 0.86f),
                        fontSize = 13.5.sp,
                        lineHeight = 19.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun PostMedia(
    image: String,
    contentDescription: String,
    liked: Boolean,
    subtle: Color,
    border: Color,
    onDoubleTapLike: () -> Unit,
    onOpen: () -> Unit
) {
    val burst = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val haptics = rememberAfroHaptics()
    val latestLiked by rememberUpdatedState(liked)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 10.dp, end = 8.dp)
            .height(300.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(subtle)
            .border(0.7.dp, border, RoundedCornerShape(16.dp))
            .pointerInput(image) {
                detectTapGestures(
                    onTap = { onOpen() },
                    onDoubleTap = {
                        if (!latestLiked) haptics.favoriteBurst(true)
                        onDoubleTapLike()
                        scope.launch {
                            burst.snapTo(0f)
                            burst.animateTo(1f, tween(720, easing = LinearEasing))
                            burst.snapTo(0f)
                        }
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        RecipeImageOrSkeleton(
            model = image,
            contentDescription = contentDescription,
            modifier = Modifier.fillMaxSize()
        )
        // Cœur du double-tap : surgit avec un rebond puis s'efface.
        Icon(
            painter = painterResource(id = R.drawable.ic_solar_heart_liked),
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier
                .size(92.dp)
                .graphicsLayer {
                    val p = burst.value
                    val pop = if (p < 0.35f) EaseOutBackCurve.transform(p / 0.35f) else 1f
                    val s = 0.4f + 0.6f * pop
                    scaleX = s
                    scaleY = s
                    alpha = when {
                        p <= 0f -> 0f
                        p < 0.7f -> 0.95f
                        else -> 0.95f * (1f - (p - 0.7f) / 0.3f)
                    }
                }
        )
    }
}

@Composable
private fun RecipeChip(
    name: String,
    clickable: Boolean,
    subtle: Color,
    ink: Color,
    onClick: () -> Unit
) {
    val accent = afroReadableAccent()
    Row(
        modifier = Modifier
            .padding(top = 10.dp, end = 8.dp)
            .clip(CommunityRadius28)
            .background(subtle)
            .clickable(enabled = clickable, onClick = onClick)
            .padding(start = 10.dp, end = 14.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(26.dp)
                .clip(CircleShape)
                .background(accent.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(id = R.drawable.ic_solar_cat_fork_knife_outline),
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(15.dp)
            )
        }
        Spacer(Modifier.width(8.dp))
        Text(name, color = ink, fontSize = 13.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
        if (clickable) {
            Text("  ·  Voir la recette", color = accent, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
        }
    }
}

@Composable
private fun PostAction(
    iconRes: Int,
    label: String?,
    contentDescription: String,
    tint: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(CommunityRadius28)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 9.dp)
            .semantics(mergeDescendants = true) { this.contentDescription = contentDescription },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(painter = painterResource(id = iconRes), contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        if (label != null) {
            Spacer(Modifier.width(6.dp))
            Text(label, color = tint, fontSize = 13.5.sp, fontWeight = FontWeight.Medium)
        }
    }
}

/**
 * Bouton « J'aime » : un appui bascule le cœur (avec un petit rebond), un appui long ouvre le
 * sélecteur de réactions façon Facebook.
 */
@Composable
private fun ReactAction(
    post: CommunityPost,
    liked: Boolean,
    count: Int,
    secondary: Color,
    onReact: (String) -> Unit
) {
    val accent = afroReadableAccent()
    val haptics = rememberAfroHaptics()
    var pickerOpen by remember { mutableStateOf(false) }
    val bounce = remember { Animatable(1f) }
    var previousLiked by remember { mutableStateOf(liked) }
    LaunchedEffect(liked) {
        if (liked && !previousLiked) {
            bounce.snapTo(0.6f)
            bounce.animateTo(1f, spring(dampingRatio = 0.38f, stiffness = Spring.StiffnessMedium))
        }
        previousLiked = liked
    }
    val myReactionIcon = reactions.firstOrNull { it.id == post.myReaction }?.iconRes

    Box {
        Row(
            modifier = Modifier
                .clip(CommunityRadius28)
                .pointerInput(post.id) {
                    detectTapGestures(
                        onTap = { onReact(post.myReaction ?: "heart") },
                        onLongPress = {
                            haptics.heavyAction()
                            pickerOpen = true
                        }
                    )
                }
                .padding(horizontal = 10.dp, vertical = 9.dp)
                .semantics(mergeDescendants = true) {
                    contentDescription = if (liked) "Retirer la réaction" else "J’aime (appui long : réactions)"
                },
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .graphicsLayer {
                        scaleX = bounce.value
                        scaleY = bounce.value
                    },
                contentAlignment = Alignment.Center
            ) {
                run {
                    Icon(
                        painter = painterResource(id = if (liked) myReactionIcon ?: R.drawable.ic_solar_heart_liked else R.drawable.ic_solar_heart_linear),
                        contentDescription = null,
                        tint = if (liked) accent else secondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            if (count > 0) {
                Spacer(Modifier.width(6.dp))
                Text(compactCount(count), color = if (liked) accent else secondary, fontSize = 13.5.sp, fontWeight = if (liked) FontWeight.Bold else FontWeight.Medium)
            }
        }

        if (pickerOpen) {
            Popup(
                alignment = Alignment.TopStart,
                offset = IntOffset(0, -150),
                onDismissRequest = { pickerOpen = false },
                properties = PopupProperties(focusable = true)
            ) {
                ReactionPicker(
                    selected = post.myReaction,
                    onPick = { id ->
                        pickerOpen = false
                        onReact(id)
                    }
                )
            }
        }
    }
}

@Composable
private fun ReactionPicker(selected: String?, onPick: (String) -> Unit) {
    val appear = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        appear.animateTo(1f, spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMedium))
    }
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = CommunityRadius28,
        shadowElevation = 10.dp,
        modifier = Modifier.graphicsLayer {
            val p = appear.value
            alpha = p.coerceIn(0f, 1f)
            scaleX = 0.7f + 0.3f * p
            scaleY = 0.7f + 0.3f * p
            transformOrigin = TransformOrigin(0.1f, 1f)
        }
    ) {
        Row(Modifier.padding(horizontal = 8.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            reactions.forEachIndexed { index, reaction ->
                val itemIn = ((appear.value - index * 0.08f) / 0.7f).coerceIn(0f, 1.2f)
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(if (selected == reaction.id) AfroOrange.copy(alpha = 0.12f) else Color.Transparent)
                        .clickable { onPick(reaction.id) }
                        .graphicsLayer {
                            translationY = (1f - itemIn.coerceAtMost(1f)) * 14.dp.toPx()
                            scaleX = 0.8f + 0.2f * itemIn
                            scaleY = 0.8f + 0.2f * itemIn
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(reaction.iconRes),
                        contentDescription = reaction.label,
                        tint = if (selected == reaction.id) LikeRed else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }
        }
    }
}

private val EaseOutBackCurve = CubicBezierEasing(0.34f, 1.56f, 0.64f, 1f)

private val hashtagPattern = Regex("#([\\p{L}\\p{N}_]{2,30})")

private fun compactCount(n: Int): String = when {
    n >= 1_000_000 -> String.format(java.util.Locale.FRANCE, "%.1f M", n / 1_000_000f).replace(",0", "")
    n >= 1_000 -> String.format(java.util.Locale.FRANCE, "%.1f k", n / 1_000f).replace(",0", "")
    else -> n.toString()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CreatePostSheet(
    authorName: String,
    authorRole: String,
    authorCountry: String,
    authorAvatar: String,
    recipes: List<Recipe>,
    isDark: Boolean,
    onDismiss: () -> Unit,
    onPublish: (String, Recipe?, Uri?, String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val colors = MaterialTheme.colorScheme
    val ink = colors.onSurface
    val secondary = colors.onSurfaceVariant
    var content by remember { mutableStateOf("") }
    var selectedRecipe by remember { mutableStateOf<Recipe?>(null) }
    var selectedImage by remember { mutableStateOf<Uri?>(null) }
    var selectedKind by remember { mutableStateOf(postKinds.first()) }
    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { selectedImage = it }

    AfroSheet(
        tabletScroll = true,
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = CommunityTopSheetRadius28,
        containerColor = colors.surface,
        tonalElevation = 0.dp
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().imePadding().navigationBarsPadding()
                .padding(horizontal = 20.dp).padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Column {
                    Text("Nouvelle publication", color = ink, fontSize = 21.sp, fontWeight = FontWeight.ExtraBold)
                    Text("Partagez un moment de votre cuisine.", color = secondary, fontSize = 12.sp)
                }
                IconButton(onClick = onDismiss) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_solar_close_linear),
                        contentDescription = "Fermer",
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                AsyncImage(model = authorAvatar, contentDescription = authorName, contentScale = ContentScale.Crop, modifier = Modifier.size(42.dp).clip(CircleShape))
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(authorName, color = ink, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Text("$authorRole · $authorCountry", color = secondary, fontSize = 12.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(postKinds, key = { it.id }) { kind ->
                    val selected = selectedKind.id == kind.id
                    Surface(
                        color = if (selected) AfroOrange.copy(alpha = 0.12f) else if (isDark) Color.White.copy(alpha = 0.06f) else Color(0xFFF3F4F1),
                        shape = CommunityRadius28,
                        border = BorderStroke(1.dp, if (selected) AfroOrange else Color.Transparent),
                        modifier = Modifier.clip(CommunityRadius28).clickable { selectedKind = kind }
                    ) {
                        Row(Modifier.padding(horizontal = 13.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                painterResource(kind.iconRes),
                                contentDescription = null,
                                tint = if (selected) afroReadableAccent() else secondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(kind.label, color = if (selected) afroReadableAccent() else ink, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            OutlinedTextField(
                value = content,
                onValueChange = { content = it.take(CommunityRepository.MAX_POST_LENGTH) },
                modifier = Modifier.fillMaxWidth().heightIn(min = 120.dp),
                placeholder = { Text(selectedKind.hint) },
                supportingText = { Text("Ajoutez des #mots-clés pour aider les autres à trouver votre post", fontSize = 11.5.sp) },
                shape = CommunityRadius28,
                minLines = 4,
                maxLines = 6,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = afroReadableAccent(),
                    unfocusedBorderColor = colors.outline.copy(alpha = 0.45f)
                )
            )

            if (recipes.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Associer une recette", color = secondary, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(end = 2.dp)) {
                        items(recipes, key = { it.id }) { recipe ->
                            val selected = selectedRecipe?.id == recipe.id
                            Surface(
                                color = if (selected) AfroOrange.copy(alpha = 0.12f) else if (isDark) Color.White.copy(alpha = 0.06f) else Color(0xFFF3F4F1),
                                shape = CommunityRadius28,
                                border = BorderStroke(1.dp, if (selected) AfroOrange else colors.outline.copy(alpha = 0.2f)),
                                modifier = Modifier.clip(CommunityRadius28).clickable { selectedRecipe = if (selected) null else recipe }
                            ) {
                                Text(recipe.name, color = if (selected) afroReadableAccent() else ink, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp), maxLines = 1)
                            }
                        }
                    }
                }
            }

            selectedImage?.let { uri ->
                Box(Modifier.fillMaxWidth().height(160.dp).clip(CommunityRadius28)) {
                    AsyncImage(model = uri, contentDescription = "Photo à publier", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                    IconButton(onClick = { selectedImage = null }, modifier = Modifier.align(Alignment.TopEnd).padding(8.dp).background(Color.Black.copy(alpha = 0.55f), CircleShape)) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_solar_close_linear),
                            contentDescription = "Retirer la photo",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    color = if (isDark) Color.White.copy(alpha = 0.07f) else Color(0xFFF3F4F1),
                    shape = CommunityRadius28,
                    modifier = Modifier.weight(1f).clip(CommunityRadius28).clickable { imagePicker.launch("image/*") }
                ) {
                    Row(Modifier.padding(horizontal = 14.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_solar_gallery_linear),
                            contentDescription = null,
                            tint = afroReadableAccent(),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(if (selectedImage == null) "Ajouter une photo" else "Changer la photo", color = ink, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
                Text("${content.length}/1000", color = secondary, fontSize = 12.5.sp)
            }

            Button(
                onClick = {
                    val kind = if (selectedKind.id == "general" && selectedRecipe != null) "recipe" else selectedKind.id
                    onPublish(content.trim(), selectedRecipe, selectedImage, kind)
                },
                enabled = content.isNotBlank(),
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = CommunityRadius28,
                colors = ButtonDefaults.buttonColors(containerColor = AfroOrange)
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_solar_send_linear),
                    contentDescription = null,
                    modifier = Modifier.size(17.dp)
                )
                Spacer(Modifier.width(8.dp))
                AutoFitButtonText("Publier", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CommentsSheet(
    post: CommunityPost,
    authorName: String,
    authorAvatar: String,
    isDark: Boolean,
    onDismiss: () -> Unit,
    onAddComment: (String) -> Unit,
    onLikeComment: (PostComment) -> Unit,
    isOwnComment: (PostComment) -> Boolean,
    onDeleteComment: (PostComment) -> Unit,
    onCopyComment: (PostComment) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var draft by remember(post.id) { mutableStateOf(TextFieldValue("")) }
    var commentToDelete by remember { mutableStateOf<PostComment?>(null) }
    val inputFocus = remember { FocusRequester() }
    val colors = MaterialTheme.colorScheme
    AfroSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = CommunityTopSheetRadius28,
        containerColor = colors.surface,
        tonalElevation = 0.dp
    ) {
        Column(Modifier.fillMaxWidth().heightIn(min = 320.dp, max = 640.dp).imePadding().navigationBarsPadding()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text(if (post.type == "question") "Réponses" else "Discussion", color = colors.onSurface, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
                    Text(
                        "${post.commentsCount} ${if (post.commentsCount > 1) "commentaires" else "commentaire"}",
                        color = colors.onSurfaceVariant,
                        fontSize = 12.5.sp
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_solar_close_linear),
                        contentDescription = "Fermer",
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            LazyColumn(
                modifier = Modifier.weight(1f, fill = false).fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (post.comments.isEmpty()) {
                    item {
                        Text(if (post.type == "question") "Personne n’a encore répondu. Partagez ce que vous savez !" else "Lancez la discussion : partagez une astuce ou posez votre question.", color = colors.onSurfaceVariant, fontSize = 13.sp, modifier = Modifier.padding(vertical = 28.dp))
                    }
                }
                items(post.comments, key = { it.id }) { comment ->
                    CommentRow(
                        comment = comment,
                        isDark = isDark,
                        isOwn = isOwnComment(comment),
                        onLike = { onLikeComment(comment) },
                        onReply = {
                            val mention = "@${comment.authorName} "
                            draft = TextFieldValue(mention, selection = TextRange(mention.length))
                            runCatching { inputFocus.requestFocus() }
                        },
                        onCopy = { onCopyComment(comment) },
                        onDelete = { commentToDelete = comment }
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AsyncImage(model = authorAvatar, contentDescription = authorName, contentScale = ContentScale.Crop, modifier = Modifier.size(35.dp).clip(CircleShape))
                Spacer(Modifier.width(9.dp))
                BasicTextField(
                    value = draft,
                    onValueChange = { if (it.text.length <= CommunityRepository.MAX_COMMENT_LENGTH) draft = it },
                    modifier = Modifier.weight(1f).focusRequester(inputFocus).clip(CommunityRadius28).background(if (isDark) Color.White.copy(alpha = 0.07f) else Color(0xFFF2F3F0)).padding(horizontal = 15.dp, vertical = 12.dp),
                    textStyle = TextStyle(color = colors.onSurface, fontSize = 13.sp),
                    singleLine = true,
                    decorationBox = { inner ->
                        if (draft.text.isBlank()) Text(if (post.type == "question") "Écrire une réponse…" else "Écrire un commentaire…", color = colors.onSurfaceVariant, fontSize = 12.sp)
                        inner()
                    }
                )
                IconButton(
                    onClick = { val value = draft.text.trim(); if (value.isNotEmpty()) { onAddComment(value); draft = TextFieldValue("") } },
                    enabled = draft.text.isNotBlank()
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_solar_send_linear),
                        contentDescription = "Envoyer",
                        tint = if (draft.text.isNotBlank()) afroReadableAccent() else colors.onSurfaceVariant,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }
    }
    commentToDelete?.let { target ->
        ConfirmDeleteDialog(
            title = "Supprimer le commentaire ?",
            message = "Il sera retiré de la discussion pour tout le monde.",
            onDismiss = { commentToDelete = null },
            onConfirm = { onDeleteComment(target) }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CommentRow(
    comment: PostComment,
    isDark: Boolean,
    isOwn: Boolean,
    onLike: () -> Unit,
    onReply: () -> Unit,
    onCopy: () -> Unit,
    onDelete: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val accent = afroReadableAccent()
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
        AsyncImage(
            model = comment.authorAvatar,
            contentDescription = comment.authorName,
            contentScale = ContentScale.Crop,
            modifier = Modifier.size(36.dp).clip(CircleShape).background(colors.surfaceVariant)
        )
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Surface(
                color = if (isDark) Color.White.copy(alpha = 0.06f) else Color(0xFFF4F4F1),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(18.dp))
                    .combinedClickable(onClick = {}, onLongClick = onCopy)
            ) {
                Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                    Text(comment.authorName, color = colors.onSurface, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(3.dp))
                    val mention = Regex("^@[^\\s]+(?:\\s[^\\s@]+)?\\s").find(comment.content)
                    Text(
                        buildAnnotatedString {
                            if (mention != null && comment.content.startsWith("@")) {
                                withStyle(SpanStyle(color = accent, fontWeight = FontWeight.SemiBold)) { append(mention.value) }
                                append(comment.content.substring(mention.value.length))
                            } else append(comment.content)
                        },
                        color = colors.onSurface,
                        fontSize = 14.sp,
                        lineHeight = 19.sp
                    )
                }
            }
            Row(
                modifier = Modifier.padding(start = 12.dp, top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(comment.createdAt, color = colors.onSurfaceVariant, fontSize = 12.sp)
                Text(
                    "Répondre",
                    color = colors.onSurfaceVariant,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.clip(RoundedCornerShape(6.dp)).clickable(onClick = onReply)
                )
                if (isOwn) {
                    Text(
                        "Supprimer",
                        color = colors.onSurfaceVariant,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.clip(RoundedCornerShape(6.dp)).clickable(onClick = onDelete)
                    )
                }
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            IconButton(onClick = onLike, modifier = Modifier.size(34.dp)) {
                Icon(
                    painter = painterResource(
                        id = if (comment.isLiked) R.drawable.ic_solar_heart_liked else R.drawable.ic_solar_heart_linear
                    ),
                    contentDescription = "Aimer le commentaire",
                    tint = if (comment.isLiked) accent else colors.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
            }
            if (comment.likesCount > 0) Text(comment.likesCount.toString(), color = colors.onSurfaceVariant, fontSize = 12.sp)
        }
    }
}

@Composable
private fun EmptyCommunityState(
    filter: String,
    ink: Color,
    secondary: Color,
    cardSurface: Color,
    border: Color,
    onCreate: () -> Unit,
    onClearSearch: () -> Unit
) {
    Surface(
        color = cardSurface,
        shape = CommunityRadius28,
        border = BorderStroke(1.dp, border),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp)
    ) {
        Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .size(58.dp)
                    .clip(CommunityRadius28)
                    .background(AfroOrange.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(
                        id = if (filter == "saved") R.drawable.ic_solar_bookmark_linear else R.drawable.ic_solar_users_linear
                    ),
                    contentDescription = null,
                    tint = afroReadableAccent(),
                    modifier = Modifier.size(28.dp)
                )
            }
            Spacer(Modifier.height(12.dp))
            Text(if (filter == "saved") "Rien d’enregistré pour l’instant" else "Aucune publication ici", color = ink, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(5.dp))
            Text("Partagez une recette, une question ou une petite victoire en cuisine.", color = secondary, fontSize = 12.sp)
            Spacer(Modifier.height(14.dp))
            TextButton(onClick = if (filter == "all") onCreate else onClearSearch) {
                AutoFitButtonText(if (filter == "all") "Créer une publication" else "Voir tout le fil", color = afroReadableAccent(), fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun FullScreenPostImageDialog(
    imageUrl: String,
    authorName: String,
    recipeName: String?,
    onDismiss: () -> Unit
) {
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF0A0B0F))
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        val nextScale = (scale * zoom).coerceIn(1f, 4f)
                        scale = nextScale
                        offset = if (nextScale > 1.02f) offset + pan else Offset.Zero
                    }
                }
                .pointerInput(Unit) {
                    detectTapGestures(
                        onDoubleTap = {
                            if (scale > 1.2f) {
                                scale = 1f
                                offset = Offset.Zero
                            } else {
                                scale = 2.4f
                            }
                        },
                        onTap = {
                            if (scale <= 1.05f) onDismiss()
                        }
                    )
                }
        ) {
            AsyncImage(
                model = imageUrl,
                contentDescription = recipeName ?: "Image de $authorName",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        translationX = offset.x
                        translationY = offset.y
                    }
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CommunityRadius28,
                    color = Color.Black.copy(alpha = 0.55f)
                ) {
                    Text(
                        text = authorName,
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }

                Surface(
                    shape = CommunityRadius28,
                    color = Color.Black.copy(alpha = 0.62f),
                    modifier = Modifier.afroSpringClickable(
                        pressedScale = 0.88f,
                        haptic = AfroHapticKind.NAVIGATION,
                        onClick = onDismiss
                    )
                ) {
                    Box(
                        modifier = Modifier.size(42.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_solar_close_linear),
                            contentDescription = "Fermer l'image",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            if (!recipeName.isNullOrBlank()) {
                Surface(
                    shape = CommunityRadius28,
                    color = Color.Black.copy(alpha = 0.62f),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 22.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_solar_cat_fork_knife_outline),
                            contentDescription = null,
                            tint = afroReadableAccent(),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = recipeName,
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
