package com.afrocuisto.app.data.model

import kotlinx.serialization.Serializable

@Serializable
data class PostComment(
    val id: String = "",
    val postId: String = "",
    val authorId: String? = null,
    val authorName: String = "",
    val authorAvatar: String? = null,
    val authorRole: String? = null,
    val content: String = "",
    val createdAt: String = "",
    val likesCount: Int = 0,
    val isLiked: Boolean = false
)

@Serializable
data class CommunityPost(
    val id: String = "",
    val authorId: String? = null,
    val authorName: String = "",
    val authorAvatar: String? = null,
    val authorRole: String? = "Cuisinier Amateur",
    val authorCountry: String? = "🇧🇯 Bénin",
    val content: String = "",
    val imageUrl: String? = null,
    val recipeId: String? = null,
    val recipeName: String? = null,
    val recipeImage: String? = null,
    val region: String? = null,
    val type: String = "general",
    val tags: List<String> = emptyList(),
    val likesCount: Int = 0,
    val commentsCount: Int = 0,
    val sharesCount: Int = 0,
    val isLiked: Boolean = false,
    val myReaction: String? = null,
    val reactionCounts: Map<String, Int> = emptyMap(),
    val isBookmarked: Boolean = false,
    val createdAt: String = "",
    val isEdited: Boolean = false,
    val comments: List<PostComment> = emptyList()
)

/** Préférences de modération propres à l’appareil (le serveur n’a pas de table de blocage). */
data class CommunityModeration(
    val hiddenPostIds: Set<String> = emptySet(),
    val mutedAuthors: Set<String> = emptySet(),
    val reportedPostIds: Set<String> = emptySet()
)

@Serializable
data class CommunityStory(
    val id: String = "",
    val authorName: String = "",
    val authorAvatar: String? = null,
    val title: String = "",
    val caption: String? = null,
    val imageUrl: String = "",
    val videoBadge: Boolean = false,
    val recipeName: String? = null,
    val recipeId: String? = null,
    val isLive: Boolean = false,
    val isViewed: Boolean = false,
    val duration: Int = 15,
    val viewsCount: Int = 0,
    val likesCount: Int = 0,
    val isLiked: Boolean = false,
    val createdAtMillis: Long = 0L,
    val expiresAtMillis: Long = 0L,
    val timeLabel: String = ""
) {
    fun isActive(nowMillis: Long = System.currentTimeMillis()): Boolean = when {
        expiresAtMillis > 0L -> expiresAtMillis > nowMillis
        createdAtMillis > 0L -> (createdAtMillis + STORY_TTL_MILLIS) > nowMillis
        else -> false
    }

    companion object {
        const val STORY_TTL_MILLIS: Long = 24L * 60L * 60L * 1000L
    }
}

@Serializable
data class CommunityGroup(
    val id: String = "",
    val name: String = "",
    val description: String = "",
    val membersCount: Int = 0,
    val postsCount: Int = 0,
    val emoji: String = "🍲",
    val isJoined: Boolean = false
)
