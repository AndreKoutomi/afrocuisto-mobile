package com.afrocuisto.app.data.repository

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.afrocuisto.app.data.model.CommunityGroup
import com.afrocuisto.app.data.model.CommunityPost
import com.afrocuisto.app.data.model.CommunityStory
import com.afrocuisto.app.data.model.PostComment
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

private val Context.communityDataStore by preferencesDataStore(name = "afrocuisto_community")

class CommunityRepository(context: Context) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val postsKey = stringPreferencesKey("posts_v1")
    private val storiesKey = stringPreferencesKey("stories_v1")
    private val json = Json { ignoreUnknownKeys = true }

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
            preferences[storiesKey]?.let(::decodeStories)
                ?.filterNot { it.id == "s1" || it.id == "s2" }
                ?: emptyList()
        }
    val groups: Flow<List<CommunityGroup>> = kotlinx.coroutines.flow.flowOf(getMockGroups())

    fun toggleLikePost(postId: String) = toggleReaction(postId, "heart")

    /** One reaction per person and post: selecting a second reaction replaces the first. */
    fun toggleReaction(postId: String, reaction: String) {
        updatePosts { posts ->
            posts.map { post ->
                if (post.id != postId) return@map post
                val oldReaction = post.myReaction ?: if (post.isLiked) "heart" else null
                val nextReaction = if (oldReaction == reaction) null else reaction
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
    }

    fun toggleBookmark(postId: String) {
        updatePosts { posts -> posts.map { post ->
            if (post.id == postId) post.copy(isBookmarked = !post.isBookmarked) else post
        } }
    }

    fun addPost(
        content: String,
        recipeName: String?,
        recipeId: String?,
        imageUrl: String?,
        authorName: String,
        authorAvatar: String?,
        authorRole: String,
        authorCountry: String
    ) {
        val text = content.trim()
        if (text.isBlank()) return
        val post = CommunityPost(
            id = "post_${UUID.randomUUID()}",
            authorName = authorName.trim().ifBlank { "Gourmet Afro" },
            authorAvatar = authorAvatar,
            authorRole = authorRole,
            authorCountry = authorCountry,
            content = text,
            imageUrl = imageUrl,
            recipeId = recipeId,
            recipeName = recipeName?.trim()?.takeIf(String::isNotBlank),
            recipeImage = null,
            region = authorCountry,
            type = if (recipeName.isNullOrBlank()) "general" else "recipe",
            createdAt = "À l’instant"
        )
        updatePosts { listOf(post) + it }
    }

    fun addComment(postId: String, content: String, authorName: String, authorAvatar: String?) {
        val text = content.trim()
        if (text.isBlank()) return
        val comment = PostComment(
            id = "comment_${UUID.randomUUID()}",
            postId = postId,
            authorName = authorName.trim().ifBlank { "Gourmet Afro" },
            authorAvatar = authorAvatar,
            content = text,
            createdAt = "À l’instant"
        )
        updatePosts { posts -> posts.map { post ->
            if (post.id == postId) post.copy(
                comments = post.comments + comment,
                commentsCount = post.commentsCount + 1
            ) else post
        } }
    }

    fun toggleCommentLike(postId: String, commentId: String) {
        updatePosts { posts -> posts.map { post ->
            if (post.id != postId) return@map post
            post.copy(comments = post.comments.map { comment ->
                if (comment.id != commentId) comment else {
                    val liked = !comment.isLiked
                    comment.copy(isLiked = liked, likesCount = (comment.likesCount + if (liked) 1 else -1).coerceAtLeast(0))
                }
            })
        } }
    }

    fun recordShare(postId: String) {
        updatePosts { posts -> posts.map { post ->
            if (post.id == postId) post.copy(sharesCount = post.sharesCount + 1) else post
        } }
    }

    fun deletePost(postId: String) {
        updatePosts { posts -> posts.filterNot { it.id == postId } }
    }

    suspend fun importPostImage(uri: Uri): String? = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = appContext.contentResolver
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@withContext null
            var sampleSize = 1
            while (bounds.outWidth / sampleSize > 1600 || bounds.outHeight / sampleSize > 1600) sampleSize *= 2
            val bitmap = resolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, BitmapFactory.Options().apply { inSampleSize = sampleSize })
            } ?: return@withContext null
            val directory = File(appContext.filesDir, "community").apply { mkdirs() }
            val image = File(directory, "post_${UUID.randomUUID()}.jpg")
            FileOutputStream(image).use { output ->
                check(bitmap.compress(Bitmap.CompressFormat.JPEG, 88, output))
            }
            bitmap.recycle()
            image.toURI().toString()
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
        val story = CommunityStory(
            id = "story_${UUID.randomUUID()}",
            authorName = authorName.trim().ifBlank { "Gourmet Afro" },
            authorAvatar = authorAvatar,
            title = caption?.trim()?.takeIf(String::isNotBlank) ?: "Story culinaire",
            caption = caption?.trim()?.takeIf(String::isNotBlank),
            imageUrl = imageUrl,
            recipeName = recipeName?.trim()?.takeIf(String::isNotBlank),
            recipeId = recipeId,
            isViewed = false,
            duration = 5,
            viewsCount = 0,
            likesCount = 0,
            isLiked = false
        )
        updateStories { listOf(story) + it }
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
            appContext.communityDataStore.edit { preferences ->
                val current = preferences[storiesKey]?.let(::decodeStories)
                    ?.filterNot { it.id == "s1" || it.id == "s2" }
                    ?: emptyList()
                preferences[storiesKey] = json.encodeToString(transform(current))
            }
        }
    }

    private fun decodePosts(raw: String): List<CommunityPost>? =
        runCatching { json.decodeFromString<List<CommunityPost>>(raw) }.getOrNull()

    private fun decodeStories(raw: String): List<CommunityStory>? =
        runCatching { json.decodeFromString<List<CommunityStory>>(raw) }.getOrNull()

    companion object {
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
