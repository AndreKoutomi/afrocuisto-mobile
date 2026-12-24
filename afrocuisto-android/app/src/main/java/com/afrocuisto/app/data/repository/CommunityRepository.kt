package com.afrocuisto.app.data.repository

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.afrocuisto.app.BuildConfig
import com.afrocuisto.app.data.model.CommunityGroup
import com.afrocuisto.app.data.model.CommunityModeration
import com.afrocuisto.app.data.model.CommunityPost
import com.afrocuisto.app.data.model.CommunityStory
import com.afrocuisto.app.data.model.PostComment
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.ByteArrayOutputStream
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import java.util.UUID
import java.util.concurrent.TimeUnit

private val Context.communityDataStore by preferencesDataStore(name = "afrocuisto_community")

class CommunityRepository(context: Context) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val postsKey = stringPreferencesKey("posts_v1")
    private val storiesKey = stringPreferencesKey("stories_v1")
    private val hiddenPostsKey = stringSetPreferencesKey("hidden_posts_v1")
    private val mutedAuthorsKey = stringSetPreferencesKey("muted_authors_v1")
    private val reportedPostsKey = stringSetPreferencesKey("reported_posts_v1")
    private val json = Json { ignoreUnknownKeys = true }
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .build()

    private val currentSession = MutableStateFlow(AuthSessionState())

    /** Session courante : sert à savoir quels posts et commentaires appartiennent à l’utilisateur. */
    val session: StateFlow<AuthSessionState> = currentSession.asStateFlow()

    val moderation: Flow<CommunityModeration> = appContext.communityDataStore.data
        .catch { emit(androidx.datastore.preferences.core.emptyPreferences()) }
        .map { preferences ->
            CommunityModeration(
                hiddenPostIds = preferences[hiddenPostsKey].orEmpty(),
                mutedAuthors = preferences[mutedAuthorsKey].orEmpty(),
                reportedPostIds = preferences[reportedPostsKey].orEmpty()
            )
        }

    val posts: Flow<List<CommunityPost>> = appContext.communityDataStore.data
        .catch { emit(androidx.datastore.preferences.core.emptyPreferences()) }
        .map { preferences ->
            preferences[postsKey]?.let(::decodePosts)
                ?.filterNot { it.id == "p1" || it.id == "p2" }
                ?: emptyList()
        }

    val stories: Flow<List<CommunityStory>> = appContext.communityDataStore.data
        .catch { emit(androidx.datastore.preferences.core.emptyPreferences()) }
        .map { preferences ->
            val now = System.currentTimeMillis()
            preferences[storiesKey]?.let(::decodeStories)
                ?.filter { it.id != "s1" && it.id != "s2" && it.isActive(now) }
                ?: emptyList()
        }

    val groups: Flow<List<CommunityGroup>> = kotlinx.coroutines.flow.flowOf(getMockGroups())

    fun updateSession(session: AuthSessionState) {
        val prevUserId = currentSession.value.userId
        currentSession.value = session
        if (session.userId != prevUserId || session.isAuthenticated) {
            scope.launch { refreshFromSupabase() }
        }
    }

    suspend fun refreshFromSupabase() = withContext(Dispatchers.IO) {
        val baseUrl = BuildConfig.SUPABASE_URL.trim().trimEnd('/')
        val anonKey = BuildConfig.SUPABASE_ANON_KEY.trim()
        if (!baseUrl.startsWith("https://") || anonKey.isBlank()) return@withContext

        val session = currentSession.value
        val bearer = if (session.isAuthenticated) session.accessToken else anonKey

        val postsArr = getJsonArray("$baseUrl/rest/v1/community_posts?select=*&order=created_at.desc&limit=100", anonKey, bearer)
        if (postsArr != null) {
            val commentsArr = getJsonArray("$baseUrl/rest/v1/post_comments?select=*&order=created_at.asc&limit=500", anonKey, bearer)
            val reactionsArr = getJsonArray("$baseUrl/rest/v1/post_reactions?select=post_id,user_id,reaction&limit=1000", anonKey, bearer)
            val bookmarksArr = if (session.isAuthenticated) {
                getJsonArray("$baseUrl/rest/v1/post_bookmarks?user_id=eq.${Uri.encode(session.userId)}&select=post_id", anonKey, bearer)
            } else null

            val commentsByPost = mutableMapOf<String, MutableList<PostComment>>()
            commentsArr?.forEach { elem ->
                val obj = elem as? JsonObject ?: return@forEach
                val postId = obj.str("post_id") ?: return@forEach
                val comment = PostComment(
                    id = obj.str("id").orEmpty(),
                    postId = postId,
                    authorId = obj.str("author_id"),
                    authorName = obj.str("author_name") ?: "Gourmet Afro",
                    authorAvatar = obj.str("author_avatar"),
                    authorRole = obj.str("author_role"),
                    content = obj.str("content").orEmpty(),
                    createdAt = formatRelativeTime(obj.str("created_at")),
                    likesCount = obj.intVal("likes_count")
                )
                commentsByPost.getOrPut(postId) { mutableListOf() }.add(comment)
            }

            val reactionsByPost = mutableMapOf<String, MutableMap<String, Int>>()
            val myReactionByPost = mutableMapOf<String, String>()
            reactionsArr?.forEach { elem ->
                val obj = elem as? JsonObject ?: return@forEach
                val postId = obj.str("post_id") ?: return@forEach
                val userId = obj.str("user_id")
                val reaction = obj.str("reaction") ?: "heart"
                val counts = reactionsByPost.getOrPut(postId) { mutableMapOf() }
                counts[reaction] = (counts[reaction] ?: 0) + 1
                if (session.isAuthenticated && userId == session.userId) {
                    myReactionByPost[postId] = reaction
                }
            }

            val bookmarkedIds = bookmarksArr
                ?.mapNotNull { (it as? JsonObject)?.str("post_id") }
                ?.toSet()
                ?: emptySet()

            val mappedPosts = postsArr.mapNotNull { elem ->
                val obj = elem as? JsonObject ?: return@mapNotNull null
                val id = obj.str("id") ?: return@mapNotNull null
                val comments = commentsByPost[id].orEmpty()
                val liveReactions = reactionsByPost[id]
                val reactionCounts = if (liveReactions != null && liveReactions.isNotEmpty()) {
                    liveReactions
                } else {
                    parseReactionCounts(obj["reaction_counts"])
                }
                val totalLikes = if (reactionCounts.isNotEmpty()) reactionCounts.values.sum() else obj.intVal("likes_count")
                val myReaction = myReactionByPost[id]

                val createdMs = parseIsoUtcMillis(obj.str("created_at"))
                val updatedMs = parseIsoUtcMillis(obj.str("updated_at"))
                val tags = (obj["tags"] as? JsonArray)
                    ?.mapNotNull { (it as? JsonPrimitive)?.contentOrNull?.takeIf(String::isNotBlank) }
                    .orEmpty()

                CommunityPost(
                    id = id,
                    authorId = obj.str("author_id"),
                    authorName = obj.str("author_name") ?: "Gourmet Afro",
                    authorAvatar = obj.str("author_avatar"),
                    authorRole = obj.str("author_role") ?: "Gourmet Passionné",
                    authorCountry = obj.str("author_country") ?: "Bénin",
                    content = obj.str("content").orEmpty(),
                    imageUrl = obj.str("image_url"),
                    recipeId = obj.str("recipe_id"),
                    recipeName = obj.str("recipe_name"),
                    recipeImage = obj.str("recipe_image"),
                    region = obj.str("region"),
                    type = obj.str("type") ?: "general",
                    tags = tags,
                    likesCount = totalLikes,
                    commentsCount = comments.size.coerceAtLeast(obj.intVal("comments_count")),
                    sharesCount = obj.intVal("shares_count"),
                    isLiked = myReaction != null,
                    myReaction = myReaction,
                    reactionCounts = reactionCounts,
                    isBookmarked = id in bookmarkedIds,
                    createdAt = formatRelativeTime(obj.str("created_at")),
                    isEdited = createdMs != null && updatedMs != null && updatedMs - createdMs > 60_000L,
                    comments = comments
                )
            }

            appContext.communityDataStore.edit { preferences ->
                preferences[postsKey] = json.encodeToString(mappedPosts)
            }
        }

        // Sync active 24h stories visible to all users
        val syncNow = System.currentTimeMillis()
        val cutoff24hIso = isoUtcAt(syncNow - CommunityStory.STORY_TTL_MILLIS)
        val storiesArr = getJsonArray(
            "$baseUrl/rest/v1/community_stories?select=*&expires_at=gt.${Uri.encode(nowIsoUtc())}&created_at=gte.${Uri.encode(cutoff24hIso)}&order=created_at.desc&limit=80",
            anonKey,
            bearer
        )
        if (storiesArr != null) {
            val existingLocal = readLocalStories().associateBy { it.id }
            val mappedStories = storiesArr.mapNotNull { elem ->
                val obj = elem as? JsonObject ?: return@mapNotNull null
                val id = obj.str("id") ?: return@mapNotNull null
                val local = existingLocal[id]
                val createdAtIso = obj.str("created_at")
                val createdMs = parseIsoUtcMillis(createdAtIso) ?: syncNow
                val maxExpiresMs = createdMs + CommunityStory.STORY_TTL_MILLIS
                val parsedExpiresMs = parseIsoUtcMillis(obj.str("expires_at")) ?: maxExpiresMs
                val expiresMs = minOf(parsedExpiresMs, maxExpiresMs)
                CommunityStory(
                    id = id,
                    authorName = obj.str("author_name") ?: "Gourmet Afro",
                    authorAvatar = obj.str("author_avatar"),
                    title = obj.str("title").orEmpty(),
                    caption = obj.str("caption"),
                    imageUrl = obj.str("image_url").orEmpty(),
                    recipeName = obj.str("recipe_name"),
                    recipeId = obj.str("recipe_id"),
                    isViewed = local?.isViewed ?: false,
                    duration = obj.intVal("duration").takeIf { it > 0 } ?: 5,
                    viewsCount = obj.intVal("views_count"),
                    likesCount = obj.intVal("likes_count"),
                    isLiked = local?.isLiked ?: false,
                    createdAtMillis = createdMs,
                    expiresAtMillis = expiresMs,
                    timeLabel = formatRelativeTime(createdAtIso)
                )
            }.filter { it.isActive(syncNow) }
            appContext.communityDataStore.edit { preferences ->
                preferences[storiesKey] = json.encodeToString(mappedStories)
            }
        }
    }

    fun toggleLikePost(postId: String) = toggleReaction(postId, "heart")

    /** One reaction per person and post: selecting a second reaction replaces the first. */
    fun toggleReaction(postId: String, reaction: String) {
        var isRemoving = false
        updatePosts { posts ->
            posts.map { post ->
                if (post.id != postId) return@map post
                val oldReaction = post.myReaction ?: if (post.isLiked) "heart" else null
                val nextReaction = if (oldReaction == reaction) null else reaction
                isRemoving = nextReaction == null
                val counts = post.reactionCounts.toMutableMap()
                oldReaction?.let { old ->
                    val nextCount = (counts[old] ?: if (old == "heart") post.likesCount else 0) - 1
                    if (nextCount <= 0) counts.remove(old) else counts[old] = nextCount
                }
                nextReaction?.let { next -> counts[next] = (counts[next] ?: 0) + 1 }
                post.copy(
                    myReaction = nextReaction,
                    isLiked = nextReaction != null,
                    likesCount = counts.values.sum(),
                    reactionCounts = counts
                )
            }
        }

        val session = currentSession.value
        if (!session.isAuthenticated) return
        scope.launch {
            val baseUrl = BuildConfig.SUPABASE_URL.trim().trimEnd('/')
            val anonKey = BuildConfig.SUPABASE_ANON_KEY.trim()
            if (!baseUrl.startsWith("https://") || anonKey.isBlank()) return@launch
            if (isRemoving) {
                deleteRequest(
                    "$baseUrl/rest/v1/post_reactions?post_id=eq.${Uri.encode(postId)}&user_id=eq.${Uri.encode(session.userId)}",
                    anonKey,
                    session.accessToken
                )
            } else {
                val payload = buildJsonObject {
                    put("post_id", postId)
                    put("user_id", session.userId)
                    put("reaction", reaction)
                }.toString()
                postRequest(
                    "$baseUrl/rest/v1/post_reactions",
                    anonKey,
                    session.accessToken,
                    payload,
                    prefer = "resolution=merge-duplicates,return=minimal"
                )
            }
        }
    }

    fun toggleBookmark(postId: String) {
        var nextBookmarked = false
        updatePosts { posts ->
            posts.map { post ->
                if (post.id == postId) {
                    nextBookmarked = !post.isBookmarked
                    post.copy(isBookmarked = nextBookmarked)
                } else post
            }
        }

        val session = currentSession.value
        if (!session.isAuthenticated) return
        scope.launch {
            val baseUrl = BuildConfig.SUPABASE_URL.trim().trimEnd('/')
            val anonKey = BuildConfig.SUPABASE_ANON_KEY.trim()
            if (!baseUrl.startsWith("https://") || anonKey.isBlank()) return@launch
            if (nextBookmarked) {
                val payload = buildJsonObject {
                    put("post_id", postId)
                    put("user_id", session.userId)
                }.toString()
                postRequest(
                    "$baseUrl/rest/v1/post_bookmarks",
                    anonKey,
                    session.accessToken,
                    payload,
                    prefer = "resolution=merge-duplicates,return=minimal"
                )
            } else {
                deleteRequest(
                    "$baseUrl/rest/v1/post_bookmarks?post_id=eq.${Uri.encode(postId)}&user_id=eq.${Uri.encode(session.userId)}",
                    anonKey,
                    session.accessToken
                )
            }
        }
    }

    fun addPost(
        content: String,
        recipeName: String?,
        recipeId: String?,
        imageUrl: String?,
        authorName: String,
        authorAvatar: String?,
        authorRole: String,
        authorCountry: String,
        postType: String? = null
    ) {
        val text = content.trim().take(MAX_POST_LENGTH)
        if (text.isBlank()) return
        val newId = UUID.randomUUID().toString()
        val cleanName = authorName.trim().ifBlank { "Gourmet Afro" }
        val cleanRecipeName = recipeName?.trim()?.takeIf(String::isNotBlank)
        val cleanRecipeId = recipeId?.trim()?.takeIf(String::isNotBlank)
        val type = postType?.takeIf { it in POST_TYPES }
            ?: if (cleanRecipeName == null) "general" else "recipe"
        val tags = extractHashtags(text)

        val post = CommunityPost(
            id = newId,
            authorName = cleanName,
            authorAvatar = authorAvatar,
            authorRole = authorRole,
            authorCountry = authorCountry,
            content = text,
            imageUrl = imageUrl,
            recipeId = cleanRecipeId,
            recipeName = cleanRecipeName,
            recipeImage = null,
            region = authorCountry,
            type = type,
            tags = tags,
            authorId = currentSession.value.userId.takeIf { currentSession.value.isAuthenticated },
            createdAt = "À l’instant"
        )
        updatePosts { listOf(post) + it }

        val session = currentSession.value
        if (!session.isAuthenticated) return
        scope.launch {
            val baseUrl = BuildConfig.SUPABASE_URL.trim().trimEnd('/')
            val anonKey = BuildConfig.SUPABASE_ANON_KEY.trim()
            if (!baseUrl.startsWith("https://") || anonKey.isBlank()) return@launch
            val payload = buildJsonObject {
                put("id", newId)
                put("author_id", session.userId)
                put("author_name", cleanName)
                authorAvatar?.takeIf { it.isNotBlank() }?.let { put("author_avatar", it) }
                put("author_role", authorRole)
                put("author_country", authorCountry)
                put("content", text)
                imageUrl?.takeIf { it.isNotBlank() }?.let { put("image_url", it) }
                cleanRecipeId?.let { put("recipe_id", it) }
                cleanRecipeName?.let { put("recipe_name", it) }
                put("region", authorCountry)
                put("type", type)
                put("tags", JsonArray(tags.map { JsonPrimitive(it) }))
            }.toString()
            val code = postRequest("$baseUrl/rest/v1/community_posts", anonKey, session.accessToken, payload)
            if (code in 200..299) {
                refreshFromSupabase()
            }
        }
    }

    fun addComment(postId: String, content: String, authorName: String, authorAvatar: String?) {
        val text = content.trim()
        if (text.isBlank()) return
        val newId = UUID.randomUUID().toString()
        val cleanName = authorName.trim().ifBlank { "Gourmet Afro" }
        val comment = PostComment(
            id = newId,
            postId = postId,
            authorId = currentSession.value.userId.takeIf { currentSession.value.isAuthenticated },
            authorName = cleanName,
            authorAvatar = authorAvatar,
            content = text,
            createdAt = "À l’instant"
        )
        updatePosts { posts ->
            posts.map { post ->
                if (post.id == postId) post.copy(
                    comments = post.comments + comment,
                    commentsCount = post.commentsCount + 1
                ) else post
            }
        }

        val session = currentSession.value
        if (!session.isAuthenticated) return
        scope.launch {
            val baseUrl = BuildConfig.SUPABASE_URL.trim().trimEnd('/')
            val anonKey = BuildConfig.SUPABASE_ANON_KEY.trim()
            if (!baseUrl.startsWith("https://") || anonKey.isBlank()) return@launch
            val payload = buildJsonObject {
                put("id", newId)
                put("post_id", postId)
                put("author_id", session.userId)
                put("author_name", cleanName)
                authorAvatar?.takeIf { it.isNotBlank() }?.let { put("author_avatar", it) }
                put("content", text)
            }.toString()
            postRequest("$baseUrl/rest/v1/post_comments", anonKey, session.accessToken, payload)
        }
    }

    fun toggleCommentLike(postId: String, commentId: String) {
        updatePosts { posts ->
            posts.map { post ->
                if (post.id != postId) return@map post
                post.copy(comments = post.comments.map { comment ->
                    if (comment.id != commentId) comment else {
                        val liked = !comment.isLiked
                        comment.copy(
                            isLiked = liked,
                            likesCount = (comment.likesCount + if (liked) 1 else -1).coerceAtLeast(0)
                        )
                    }
                })
            }
        }
    }

    fun recordShare(postId: String) {
        updatePosts { posts ->
            posts.map { post ->
                if (post.id == postId) post.copy(sharesCount = post.sharesCount + 1) else post
            }
        }
    }

    fun deletePost(postId: String) {
        updatePosts { posts -> posts.filterNot { it.id == postId } }
        val session = currentSession.value
        if (!session.isAuthenticated) return
        scope.launch {
            val baseUrl = BuildConfig.SUPABASE_URL.trim().trimEnd('/')
            val anonKey = BuildConfig.SUPABASE_ANON_KEY.trim()
            if (!baseUrl.startsWith("https://") || anonKey.isBlank()) return@launch
            deleteRequest(
                "$baseUrl/rest/v1/community_posts?id=eq.${Uri.encode(postId)}&author_id=eq.${Uri.encode(session.userId)}",
                anonKey,
                session.accessToken
            )
        }
    }

    /** Le texte d’un post ne peut être modifié que par son auteur (politique posts_update_own). */
    fun editPost(postId: String, newContent: String) {
        val text = newContent.trim().take(MAX_POST_LENGTH)
        if (text.isBlank()) return
        val tags = extractHashtags(text)
        updatePosts { posts ->
            posts.map { post ->
                if (post.id == postId) post.copy(content = text, tags = tags, isEdited = true) else post
            }
        }
        val session = currentSession.value
        if (!session.isAuthenticated) return
        scope.launch {
            val baseUrl = BuildConfig.SUPABASE_URL.trim().trimEnd('/')
            val anonKey = BuildConfig.SUPABASE_ANON_KEY.trim()
            if (!baseUrl.startsWith("https://") || anonKey.isBlank()) return@launch
            val payload = buildJsonObject {
                put("content", text)
                put("tags", JsonArray(tags.map { JsonPrimitive(it) }))
            }.toString()
            patchRequest(
                "$baseUrl/rest/v1/community_posts?id=eq.${Uri.encode(postId)}&author_id=eq.${Uri.encode(session.userId)}",
                anonKey,
                session.accessToken,
                payload
            )
        }
    }

    /** Un commentaire se supprime mais ne se modifie pas (aucune politique UPDATE côté serveur). */
    fun deleteComment(postId: String, commentId: String) {
        updatePosts { posts ->
            posts.map { post ->
                if (post.id != postId) return@map post
                val remaining = post.comments.filterNot { it.id == commentId }
                post.copy(
                    comments = remaining,
                    commentsCount = (post.commentsCount - (post.comments.size - remaining.size)).coerceAtLeast(remaining.size)
                )
            }
        }
        val session = currentSession.value
        if (!session.isAuthenticated) return
        scope.launch {
            val baseUrl = BuildConfig.SUPABASE_URL.trim().trimEnd('/')
            val anonKey = BuildConfig.SUPABASE_ANON_KEY.trim()
            if (!baseUrl.startsWith("https://") || anonKey.isBlank()) return@launch
            deleteRequest(
                "$baseUrl/rest/v1/post_comments?id=eq.${Uri.encode(commentId)}&author_id=eq.${Uri.encode(session.userId)}",
                anonKey,
                session.accessToken
            )
        }
    }

    /**
     * Envoie un signalement à la modération (table post_reports, statut « pending ») et masque le
     * post sur cet appareil. Renvoie true si le signalement a bien été transmis.
     */
    suspend fun reportPost(postId: String, reason: String): Boolean = withContext(Dispatchers.IO) {
        appContext.communityDataStore.edit { preferences ->
            preferences[reportedPostsKey] = preferences[reportedPostsKey].orEmpty() + postId
            preferences[hiddenPostsKey] = preferences[hiddenPostsKey].orEmpty() + postId
        }
        val session = currentSession.value
        if (!session.isAuthenticated) return@withContext false
        val baseUrl = BuildConfig.SUPABASE_URL.trim().trimEnd('/')
        val anonKey = BuildConfig.SUPABASE_ANON_KEY.trim()
        if (!baseUrl.startsWith("https://") || anonKey.isBlank()) return@withContext false
        val payload = buildJsonObject {
            put("post_id", postId)
            put("reporter_id", session.userId)
            put("reason", reason.take(300))
        }.toString()
        postRequest("$baseUrl/rest/v1/post_reports", anonKey, session.accessToken, payload) in 200..299
    }

    fun setPostHidden(postId: String, hidden: Boolean) {
        scope.launch {
            appContext.communityDataStore.edit { preferences ->
                val current = preferences[hiddenPostsKey].orEmpty()
                preferences[hiddenPostsKey] = if (hidden) current + postId else current - postId
            }
        }
    }

    /** Clé d’auteur : son identifiant si connu, sinon son nom (anciens posts). */
    fun authorKey(post: CommunityPost): String =
        post.authorId?.takeIf { it.isNotBlank() }?.let { "id:$it" } ?: "name:${post.authorName.trim().lowercase()}"

    fun setAuthorMuted(authorKey: String, muted: Boolean) {
        scope.launch {
            appContext.communityDataStore.edit { preferences ->
                val current = preferences[mutedAuthorsKey].orEmpty()
                preferences[mutedAuthorsKey] = if (muted) current + authorKey else current - authorKey
            }
        }
    }

    fun clearHiddenContent() {
        scope.launch {
            appContext.communityDataStore.edit { preferences ->
                preferences[hiddenPostsKey] = preferences[reportedPostsKey].orEmpty()
                preferences[mutedAuthorsKey] = emptySet()
            }
        }
    }

    suspend fun importPostImage(uri: Uri): String? = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = appContext.contentResolver
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@withContext null
            var sampleSize = 1
            while (bounds.outWidth / sampleSize > 960 || bounds.outHeight / sampleSize > 960) sampleSize *= 2
            val bitmap = resolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, BitmapFactory.Options().apply { inSampleSize = sampleSize })
            } ?: return@withContext null

            var quality = 80
            val out = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)
            while (out.size() > 220 * 1024 && quality > 42) {
                out.reset()
                quality -= 12
                bitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)
            }
            bitmap.recycle()
            val encoded = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
            "data:image/jpeg;base64,$encoded"
        }.getOrNull()
    }

    fun addStory(
        imageUrl: String,
        caption: String?,
        recipeName: String?,
        recipeId: String?,
        authorName: String,
        authorAvatar: String?
    ) {
        if (imageUrl.isBlank()) return
        val newId = UUID.randomUUID().toString()
        val cleanName = authorName.trim().ifBlank { "Gourmet Afro" }
        val cleanCaption = caption?.trim()?.takeIf(String::isNotBlank)
        val cleanRecipeName = recipeName?.trim()?.takeIf(String::isNotBlank)
        val cleanRecipeId = recipeId?.trim()?.takeIf(String::isNotBlank)
        val title = cleanCaption ?: "Story culinaire"

        val now = System.currentTimeMillis()
        val expiresAt = now + CommunityStory.STORY_TTL_MILLIS
        val story = CommunityStory(
            id = newId,
            authorName = cleanName,
            authorAvatar = authorAvatar,
            title = title,
            caption = cleanCaption,
            imageUrl = imageUrl,
            recipeName = cleanRecipeName,
            recipeId = cleanRecipeId,
            isViewed = false,
            duration = 5,
            viewsCount = 0,
            likesCount = 0,
            isLiked = false,
            createdAtMillis = now,
            expiresAtMillis = expiresAt,
            timeLabel = "À l’instant"
        )
        updateStories { listOf(story) + it }

        val session = currentSession.value
        if (!session.isAuthenticated) return
        scope.launch {
            val baseUrl = BuildConfig.SUPABASE_URL.trim().trimEnd('/')
            val anonKey = BuildConfig.SUPABASE_ANON_KEY.trim()
            if (!baseUrl.startsWith("https://") || anonKey.isBlank()) return@launch
            val payload = buildJsonObject {
                put("id", newId)
                put("author_id", session.userId)
                put("author_name", cleanName)
                authorAvatar?.takeIf { it.isNotBlank() }?.let { put("author_avatar", it) }
                put("title", title)
                cleanCaption?.let { put("caption", it) }
                put("image_url", imageUrl)
                cleanRecipeName?.let { put("recipe_name", it) }
                cleanRecipeId?.let { put("recipe_id", it) }
                put("duration", 5)
                put("created_at", isoUtcAt(now))
                put("expires_at", isoUtcAt(expiresAt))
            }.toString()
            val code = postRequest("$baseUrl/rest/v1/community_stories", anonKey, session.accessToken, payload)
            if (code in 200..299) {
                refreshFromSupabase()
            }
        }
    }

    fun markStoryViewed(storyId: String) {
        updateStories { stories ->
            stories.map { story ->
                if (story.id == storyId && !story.isViewed) {
                    story.copy(isViewed = true, viewsCount = story.viewsCount + 1)
                } else {
                    story
                }
            }
        }
    }

    fun toggleStoryLike(storyId: String) {
        updateStories { stories ->
            stories.map { story ->
                if (story.id != storyId) story else {
                    val nextLiked = !story.isLiked
                    story.copy(
                        isLiked = nextLiked,
                        likesCount = (story.likesCount + if (nextLiked) 1 else -1).coerceAtLeast(0)
                    )
                }
            }
        }
    }

    fun deleteStory(storyId: String) {
        updateStories { stories -> stories.filterNot { it.id == storyId } }
        val session = currentSession.value
        if (!session.isAuthenticated) return
        scope.launch {
            val baseUrl = BuildConfig.SUPABASE_URL.trim().trimEnd('/')
            val anonKey = BuildConfig.SUPABASE_ANON_KEY.trim()
            if (!baseUrl.startsWith("https://") || anonKey.isBlank()) return@launch
            deleteRequest(
                "$baseUrl/rest/v1/community_stories?id=eq.${Uri.encode(storyId)}&author_id=eq.${Uri.encode(session.userId)}",
                anonKey,
                session.accessToken
            )
        }
    }

    private fun updatePosts(transform: (List<CommunityPost>) -> List<CommunityPost>) {
        scope.launch {
            appContext.communityDataStore.edit { preferences ->
                val current = preferences[postsKey]?.let(::decodePosts)
                    ?.filterNot { it.id == "p1" || it.id == "p2" }
                    ?: emptyList()
                preferences[postsKey] = json.encodeToString(transform(current))
            }
        }
    }

    private fun updateStories(transform: (List<CommunityStory>) -> List<CommunityStory>) {
        scope.launch {
            val now = System.currentTimeMillis()
            appContext.communityDataStore.edit { preferences ->
                val current = preferences[storiesKey]?.let(::decodeStories)
                    ?.filter { it.id != "s1" && it.id != "s2" && it.isActive(now) }
                    ?: emptyList()
                preferences[storiesKey] = json.encodeToString(
                    transform(current).filter { it.isActive(now) }
                )
            }
        }
    }

    private suspend fun readLocalStories(): List<CommunityStory> {
        var result = emptyList<CommunityStory>()
        appContext.communityDataStore.edit { preferences ->
            result = preferences[storiesKey]?.let(::decodeStories) ?: emptyList()
        }
        return result
    }

    private fun decodePosts(raw: String): List<CommunityPost>? =
        runCatching { json.decodeFromString<List<CommunityPost>>(raw) }.getOrNull()

    private fun decodeStories(raw: String): List<CommunityStory>? =
        runCatching { json.decodeFromString<List<CommunityStory>>(raw) }.getOrNull()

    private fun getJsonArray(url: String, anonKey: String, bearer: String): JsonArray? = runCatching {
        val req = Request.Builder()
            .url(url)
            .addHeader("apikey", anonKey)
            .addHeader("Authorization", "Bearer $bearer")
            .get()
            .build()
        httpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return@runCatching null
            val body = resp.body?.string().orEmpty()
            if (body.isBlank()) null else json.parseToJsonElement(body).jsonArray
        }
    }.getOrNull()

    private fun postRequest(
        url: String,
        anonKey: String,
        bearer: String,
        payload: String,
        prefer: String = "return=minimal"
    ): Int = runCatching {
        val req = Request.Builder()
            .url(url)
            .addHeader("apikey", anonKey)
            .addHeader("Authorization", "Bearer $bearer")
            .addHeader("Content-Type", "application/json")
            .addHeader("Prefer", prefer)
            .post(payload.toRequestBody(jsonMediaType))
            .build()
        httpClient.newCall(req).execute().use { it.code }
    }.getOrDefault(-1)

    private fun patchRequest(url: String, anonKey: String, bearer: String, payload: String): Int = runCatching {
        val req = Request.Builder()
            .url(url)
            .addHeader("apikey", anonKey)
            .addHeader("Authorization", "Bearer $bearer")
            .addHeader("Content-Type", "application/json")
            .addHeader("Prefer", "return=minimal")
            .patch(payload.toRequestBody(jsonMediaType))
            .build()
        httpClient.newCall(req).execute().use { it.code }
    }.getOrDefault(-1)

    private fun deleteRequest(url: String, anonKey: String, bearer: String): Int = runCatching {
        val req = Request.Builder()
            .url(url)
            .addHeader("apikey", anonKey)
            .addHeader("Authorization", "Bearer $bearer")
            .delete()
            .build()
        httpClient.newCall(req).execute().use { it.code }
    }.getOrDefault(-1)

    private fun JsonObject.str(key: String): String? =
        this[key]?.let { el -> if (el == kotlinx.serialization.json.JsonNull) null else el.jsonPrimitive.contentOrNull }

    private fun JsonObject.intVal(key: String): Int =
        this[key]?.let { el -> if (el == kotlinx.serialization.json.JsonNull) 0 else el.jsonPrimitive.intOrNull ?: 0 } ?: 0

    private fun parseReactionCounts(elem: JsonElement?): Map<String, Int> {
        val obj = elem as? JsonObject ?: return emptyMap()
        return obj.mapNotNull { (k, v) ->
            val count = v.jsonPrimitive.intOrNull ?: return@mapNotNull null
            if (count > 0) k to count else null
        }.toMap()
    }

    private fun nowIsoUtc(): String = isoUtcAt(System.currentTimeMillis())

    private fun isoUtcAt(millis: Long): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
        fmt.timeZone = TimeZone.getTimeZone("UTC")
        return fmt.format(millis)
    }

    private fun parseIsoUtcMillis(iso: String?): Long? {
        if (iso.isNullOrBlank()) return null
        return runCatching {
            val clean = iso
                .replace(Regex("\\.\\d+"), "")
                .replace("+00:00", "Z")
                .let { if (it.endsWith("Z")) it else "${it}Z" }
            val fmt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }
            fmt.parse(clean)?.time
        }.getOrNull()
    }

    private fun formatRelativeTime(iso: String?): String {
        if (iso.isNullOrBlank()) return "À l’instant"
        return runCatching {
            val clean = iso.replace(Regex("\\.\\d+"), "").replace("+00:00", "Z")
            val fmt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }
            val ms = fmt.parse(clean)?.time ?: return "À l’instant"
            val diffSec = ((System.currentTimeMillis() - ms) / 1000L).coerceAtLeast(0L)
            when {
                diffSec < 60 -> "À l’instant"
                diffSec < 3600 -> "Il y a ${diffSec / 60} min"
                diffSec < 86400 -> "Il y a ${diffSec / 3600} h"
                else -> "Il y a ${diffSec / 86400} j"
            }
        }.getOrDefault("À l’instant")
    }

    companion object {
        const val MAX_POST_LENGTH = 1000
        const val MAX_COMMENT_LENGTH = 500
        val POST_TYPES = setOf("general", "recipe", "question", "tip")

        private val hashtagRegex = Regex("#([\\p{L}\\p{N}_]{2,30})")

        fun extractHashtags(text: String): List<String> =
            hashtagRegex.findAll(text).map { it.groupValues[1].lowercase() }.distinct().take(8).toList()

        fun getMockPosts(): List<CommunityPost> = emptyList()

        fun getMockStories(): List<CommunityStory> = emptyList()

        fun getMockGroups(): List<CommunityGroup> = listOf(
            CommunityGroup(
                id = "g1",
                name = "Les Rois de la Pâte (Wô & Amiwô)",
                description = "Échanges de recettes, dosages et astuces pour la pâte rouge et blanche.",
                membersCount = 3420,
                postsCount = 180,
                emoji = "🍲",
                isJoined = true
            ),
            CommunityGroup(
                id = "g2",
                name = "Passion Grillades & Suya",
                description = "Tout sur les marinades Kankan, Tchatchanga et grillades d'Afrique de l'Ouest.",
                membersCount = 2150,
                postsCount = 95,
                emoji = "🔥"
            )
        )
    }
}
