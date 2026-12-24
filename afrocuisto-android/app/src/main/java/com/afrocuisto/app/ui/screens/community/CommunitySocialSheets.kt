package com.afrocuisto.app.ui.screens.community

import com.afrocuisto.app.ui.components.AfroSheet
import com.afrocuisto.app.ui.theme.LikeRed
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.afrocuisto.app.R
import com.afrocuisto.app.data.model.CommunityPost
import com.afrocuisto.app.data.repository.CommunityRepository
import com.afrocuisto.app.ui.theme.AfroOrange
import com.afrocuisto.app.ui.theme.afroReadableAccent

private val SheetShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
private val Pill = RoundedCornerShape(28.dp)

/** Types de publication autorisés : tous restent centrés sur la cuisine. */
internal data class PostKind(val id: String, val label: String, val iconRes: Int, val hint: String)

internal val postKinds = listOf(
    PostKind("general", "Partage", R.drawable.ic_solar_chat_round_line_linear, "Qu’avez-vous préparé aujourd’hui ?"),
    PostKind("recipe", "J’ai cuisiné", R.drawable.ic_solar_chef_hat_linear, "Racontez comment s’est passée la recette…"),
    PostKind("question", "Question", R.drawable.ic_solar_question_circle_linear, "Posez votre question aux cuisiniers de la communauté…"),
    PostKind("tip", "Astuce", R.drawable.ic_solar_lightbulb_linear, "Partagez une astuce, un dosage, un secret de grand-mère…")
)

internal fun postKindOf(type: String): PostKind? = postKinds.firstOrNull { it.id == type }

/** Motifs de signalement adaptés à une communauté de cuisine. */
internal val reportReasons = listOf(
    "Hors sujet : ne parle pas de cuisine",
    "Spam ou publicité",
    "Propos haineux, insultes ou harcèlement",
    "Image choquante ou inappropriée",
    "Conseil alimentaire dangereux ou trompeur",
    "Autre raison"
)

internal data class PostOption(
    val label: String,
    val iconRes: Int? = null,
    val destructive: Boolean = false,
    val onClick: () -> Unit
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PostOptionsSheet(
    post: CommunityPost,
    options: List<PostOption>,
    onDismiss: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    AfroSheet(
        tabletScroll = true,
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = SheetShape,
        containerColor = colors.surface,
        tonalElevation = 0.dp
    ) {
        Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(bottom = 12.dp)) {
            Row(
                modifier = Modifier.padding(horizontal = 20.dp).padding(bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AsyncImage(
                    model = post.authorAvatar,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(34.dp).clip(CircleShape).background(colors.surfaceVariant)
                )
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(post.authorName, color = colors.onSurface, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    Text(
                        post.content,
                        color = colors.onSurfaceVariant,
                        fontSize = 12.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            options.forEach { option ->
                val tint = if (option.destructive) LikeRed else colors.onSurface
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onDismiss(); option.onClick() }
                        .padding(horizontal = 22.dp, vertical = 15.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(Modifier.size(22.dp), contentAlignment = Alignment.Center) {
                        if (option.iconRes != null) {
                            Icon(
                                painter = painterResource(option.iconRes),
                                contentDescription = null,
                                tint = tint,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Spacer(Modifier.width(16.dp))
                    Text(option.label, color = tint, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ReportPostSheet(
    authorName: String,
    signedIn: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (String) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    var selected by remember { mutableStateOf<String?>(null) }
    var details by remember { mutableStateOf("") }
    AfroSheet(
        tabletScroll = true,
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = SheetShape,
        containerColor = colors.surface,
        tonalElevation = 0.dp
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 16.dp)
        ) {
            Text("Signaler la publication", color = colors.onSurface, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
            Text(
                "Votre signalement est anonyme pour $authorName. La publication sera masquée pour vous.",
                color = colors.onSurfaceVariant,
                fontSize = 13.sp,
                modifier = Modifier.padding(top = 4.dp, bottom = 10.dp)
            )
            reportReasons.forEach { reason ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { selected = reason }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = selected == reason,
                        onClick = { selected = reason },
                        colors = RadioButtonDefaults.colors(selectedColor = afroReadableAccent())
                    )
                    Text(reason, color = colors.onSurface, fontSize = 14.5.sp)
                }
            }
            if (selected == reportReasons.last()) {
                OutlinedTextField(
                    value = details,
                    onValueChange = { details = it.take(240) },
                    placeholder = { Text("Précisez en quelques mots") },
                    shape = Pill,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = afroReadableAccent())
                )
            }
            if (!signedIn) {
                Text(
                    "Connectez-vous pour que le signalement parvienne à l’équipe : sans compte, la publication est seulement masquée sur ce téléphone.",
                    color = colors.onSurfaceVariant,
                    fontSize = 12.5.sp,
                    modifier = Modifier.padding(top = 10.dp)
                )
            }
            Button(
                onClick = {
                    val reason = selected ?: return@Button
                    val full = if (reason == reportReasons.last() && details.isNotBlank()) "$reason : ${details.trim()}" else reason
                    onSubmit(full)
                },
                enabled = selected != null,
                shape = Pill,
                colors = ButtonDefaults.buttonColors(containerColor = AfroOrange),
                modifier = Modifier.fillMaxWidth().padding(top = 14.dp).height(50.dp)
            ) {
                Text(if (signedIn) "Envoyer le signalement" else "Masquer la publication", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun EditPostSheet(
    initial: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    var text by remember { mutableStateOf(initial) }
    AfroSheet(
        tabletScroll = true,
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = SheetShape,
        containerColor = colors.surface,
        tonalElevation = 0.dp
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Modifier la publication", color = colors.onSurface, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
            OutlinedTextField(
                value = text,
                onValueChange = { text = it.take(CommunityRepository.MAX_POST_LENGTH) },
                modifier = Modifier.fillMaxWidth().heightIn(min = 140.dp),
                shape = RoundedCornerShape(22.dp),
                minLines = 5,
                maxLines = 9,
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = afroReadableAccent())
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "La photo et la recette liée ne changent pas. La mention « modifié » sera affichée.",
                    color = colors.onSurfaceVariant,
                    fontSize = 12.sp,
                    modifier = Modifier.weight(1f)
                )
                Text("${text.length}/${CommunityRepository.MAX_POST_LENGTH}", color = colors.onSurfaceVariant, fontSize = 12.sp)
            }
            Button(
                onClick = { onSave(text.trim()) },
                enabled = text.isNotBlank() && text.trim() != initial.trim(),
                shape = Pill,
                colors = ButtonDefaults.buttonColors(containerColor = AfroOrange),
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                Text("Enregistrer", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
internal fun ConfirmDeleteDialog(
    title: String,
    message: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = { Text(message) },
        confirmButton = {
            TextButton(onClick = { onDismiss(); onConfirm() }) {
                Text("Supprimer", color = LikeRed, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Annuler") }
        }
    )
}

/**
 * Fiche d’un cuisinier : ses infos publiques et ses publications. Le projet n’a ni abonnements
 * ni messages privés : on propose seulement de parcourir ses posts ou de les masquer.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AuthorSheet(
    authorPost: CommunityPost,
    posts: List<CommunityPost>,
    isSelf: Boolean,
    isMuted: Boolean,
    onDismiss: () -> Unit,
    onOpenPost: (CommunityPost) -> Unit,
    onToggleMute: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val accent = afroReadableAccent()
    val reactionsReceived = posts.sumOf { it.likesCount }
    val recipesShared = posts.count { !it.recipeName.isNullOrBlank() || it.type == "recipe" }
    AfroSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = SheetShape,
        containerColor = colors.surface,
        tonalElevation = 0.dp
    ) {
        Column(Modifier.fillMaxWidth().heightIn(max = 620.dp).navigationBarsPadding()) {
            Column(
                Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                AsyncImage(
                    model = authorPost.authorAvatar,
                    contentDescription = authorPost.authorName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(76.dp).clip(CircleShape).background(colors.surfaceVariant)
                )
                Spacer(Modifier.height(10.dp))
                Text(authorPost.authorName, color = colors.onSurface, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
                val meta = listOfNotNull(authorPost.authorRole, authorPost.authorCountry).filter { it.isNotBlank() }.joinToString(" · ")
                if (meta.isNotBlank()) Text(meta, color = colors.onSurfaceVariant, fontSize = 13.5.sp)
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 16.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    AuthorStat(posts.size.toString(), if (posts.size > 1) "publications" else "publication")
                    AuthorStat(recipesShared.toString(), if (recipesShared > 1) "recettes" else "recette")
                    AuthorStat(reactionsReceived.toString(), if (reactionsReceived > 1) "réactions" else "réaction")
                }
                if (!isSelf) {
                    TextButton(onClick = { onToggleMute(); onDismiss() }) {
                        Text(
                            if (isMuted) "Afficher à nouveau ses publications" else "Masquer ses publications",
                            color = accent,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
            Box(Modifier.fillMaxWidth().height(0.7.dp).background(colors.outlineVariant))
            LazyColumn(contentPadding = PaddingValues(vertical = 6.dp)) {
                items(posts, key = { it.id }) { post ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenPost(post) }
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val image = post.imageUrl ?: post.recipeImage
                        if (image != null) {
                            AsyncImage(
                                model = image,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.size(52.dp).clip(RoundedCornerShape(12.dp)).background(colors.surfaceVariant)
                            )
                            Spacer(Modifier.width(12.dp))
                        }
                        Column(Modifier.weight(1f)) {
                            Text(post.content, color = colors.onSurface, fontSize = 14.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text(
                                listOfNotNull(post.createdAt, post.recipeName).joinToString(" · "),
                                color = colors.onSurfaceVariant,
                                fontSize = 12.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AuthorStat(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, color = MaterialTheme.colorScheme.onSurface, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
        Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.5.sp)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun HiddenContentSheet(
    hiddenCount: Int,
    mutedCount: Int,
    onDismiss: () -> Unit,
    onRestoreAll: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    AfroSheet(
        tabletScroll = true,
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = SheetShape,
        containerColor = colors.surface,
        tonalElevation = 0.dp
    ) {
        Column(
            Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 20.dp).padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("Contenus masqués", color = colors.onSurface, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
            Text(
                "$hiddenCount ${if (hiddenCount > 1) "publications masquées" else "publication masquée"} · " +
                    "$mutedCount ${if (mutedCount > 1) "cuisiniers masqués" else "cuisinier masqué"}",
                color = colors.onSurfaceVariant,
                fontSize = 13.5.sp
            )
            Text(
                "Ces choix restent sur ce téléphone. Les publications que vous avez signalées restent masquées.",
                color = colors.onSurfaceVariant,
                fontSize = 12.5.sp
            )
            Button(
                onClick = { onRestoreAll(); onDismiss() },
                enabled = hiddenCount + mutedCount > 0,
                shape = Pill,
                colors = ButtonDefaults.buttonColors(containerColor = AfroOrange),
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp).height(50.dp)
            ) {
                Text("Tout afficher à nouveau", fontWeight = FontWeight.Bold)
            }
        }
    }
}
