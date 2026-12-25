package com.afrocuisto.app.ui.screens.aichef

import com.afrocuisto.app.ui.tips.AppTip
import com.afrocuisto.app.ui.tips.tipAnchor
import com.afrocuisto.app.ui.components.AfroSheet
import kotlinx.coroutines.flow.first
import androidx.compose.runtime.snapshotFlow
import android.content.Intent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.afrocuisto.app.R
import com.afrocuisto.app.data.model.AiChefConversationHistory
import com.afrocuisto.app.data.model.AiChefMessage
import com.afrocuisto.app.data.model.AiChefRecipeResult
import com.afrocuisto.app.ui.components.AfroHapticKind
import com.afrocuisto.app.ui.components.AfroSpatialEasing
import com.afrocuisto.app.ui.components.MagicBlue
import com.afrocuisto.app.ui.components.MagicGradient
import com.afrocuisto.app.ui.components.MagicPalette
import com.afrocuisto.app.ui.components.MagicRose
import com.afrocuisto.app.ui.components.MagicSnowflake
import com.afrocuisto.app.ui.components.MagicViolet
import com.afrocuisto.app.ui.components.afroSpringClickable
import com.afrocuisto.app.ui.components.gradientTint
import com.afrocuisto.app.ui.i18n.tr
import com.afrocuisto.app.ui.theme.NexaFontFamily
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

// ---------------------------------------------------------------------------------------------
// Frame: ambient glow, top bar, history panel
// ---------------------------------------------------------------------------------------------

/** Soft light resting under the composer; it swells while an answer is being prepared. */
@Composable
internal fun MagicAmbientGlow(palette: MagicPalette, active: Boolean, awake: () -> Boolean = { true }) {
    val strength = animateFloatAsState(if (active) 1f else 0.45f, tween(900), label = "glowStrength")
    val drift = rememberInfiniteTransition(label = "glow").animateFloat(
        0f, 2f * PI.toFloat(), infiniteRepeatable(tween(9000, easing = LinearEasing)), label = "glowDrift"
    )
    Canvas(Modifier.fillMaxSize()) {
        val s = strength.value
        // Still until the page is shown: it may be waiting, composed, behind the home screen.
        val t = if (awake()) drift.value else 0f
        val peak = (if (palette.isDark) 0.34f else 0.26f) * s
        fun blob(color: Color, x: Float, radius: Float, alpha: Float) {
            val center = Offset(size.width * x, size.height)
            scale(scaleX = 1f, scaleY = 0.62f, pivot = center) {
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(color.copy(alpha = alpha), color.copy(alpha = alpha * 0.35f), Color.Transparent),
                        center = center, radius = radius
                    ),
                    radius = radius, center = center
                )
            }
        }
        blob(MagicBlue, 0.32f + 0.08f * sin(t), size.width * (0.80f + 0.10f * s), peak)
        blob(MagicViolet, 0.74f - 0.08f * sin(t + 0.9f), size.width * (0.66f + 0.10f * s), peak * 0.7f)
    }
}

@Composable
internal fun MagicIconButton(
    iconRes: Int,
    contentDescription: String,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    iconSize: Dp = 24.dp
) {
    Box(
        modifier = modifier
            .size(size)
            .afroSpringClickable(pressedScale = 0.86f, haptic = AfroHapticKind.NONE, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(painterResource(iconRes), contentDescription, tint = tint, modifier = Modifier.size(iconSize))
    }
}

@Composable
internal fun MagicTopBar(
    palette: MagicPalette,
    showNewConversation: Boolean,
    onMenu: () -> Unit,
    onNewConversation: () -> Unit,
    onClose: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().height(60.dp).padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        MagicIconButton(
            R.drawable.ic_solar_hamburger_menu_linear,
            tr("Conversations", "Conversations", "Conversaciones"), palette.text, onMenu
        )
        Text(
            text = tr("Frigo Magique", "Magic Fridge", "Nevera Mágica"),
            fontSize = 20.sp,
            fontWeight = FontWeight.Medium,
            color = palette.text,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).padding(start = 6.dp)
        )
        AnimatedVisibility(
            visible = showNewConversation,
            enter = fadeIn(tween(200)) + scaleIn(tween(240, easing = AfroSpatialEasing), initialScale = 0.7f),
            exit = fadeOut(tween(140)) + scaleOut(tween(140), targetScale = 0.7f)
        ) {
            MagicIconButton(
                R.drawable.ic_solar_pen_new_square_linear,
                tr("Nouvelle discussion", "New chat", "Nuevo chat"), palette.text, onNewConversation
            )
        }
        MagicIconButton(R.drawable.ic_solar_close_linear, tr("Fermer", "Close", "Cerrar"), palette.text, onClose)
    }
}

@Composable
internal fun MagicHistoryDrawer(
    palette: MagicPalette,
    conversations: List<AiChefConversationHistory>,
    onNewConversation: () -> Unit,
    onOpen: (AiChefConversationHistory) -> Unit,
    onDelete: (AiChefConversationHistory) -> Unit
) {
    ModalDrawerSheet(
        drawerContainerColor = if (palette.isDark) palette.surface else palette.background,
        drawerContentColor = palette.text,
        drawerShape = RoundedCornerShape(topEnd = 28.dp, bottomEnd = 28.dp),
        modifier = Modifier.widthIn(max = 320.dp)
    ) {
        Row(
            modifier = Modifier.padding(start = 24.dp, top = 20.dp, bottom = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            MagicSnowflake(size = 24.dp)
            Text(
                tr("Frigo Magique", "Magic Fridge", "Nevera Mágica"),
                fontSize = 20.sp, fontWeight = FontWeight.Medium, color = palette.text
            )
        }
        Row(
            modifier = Modifier
                .padding(horizontal = 12.dp)
                .fillMaxWidth()
                .clip(CircleShape)
                .clickable(onClick = onNewConversation)
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Icon(
                painterResource(R.drawable.ic_solar_pen_new_square_linear), null,
                tint = palette.text, modifier = Modifier.size(22.dp)
            )
            Text(tr("Nouvelle discussion", "New chat", "Nuevo chat"), fontSize = 15.sp, color = palette.text)
        }
        Text(
            tr("Récents", "Recent", "Recientes"),
            fontSize = 14.sp, fontWeight = FontWeight.Medium, color = palette.muted,
            modifier = Modifier.padding(start = 26.dp, top = 20.dp, bottom = 6.dp)
        )
        if (conversations.isEmpty()) {
            Text(
                tr(
                    "Vos discussions apparaîtront ici.",
                    "Your chats will appear here.",
                    "Tus chats aparecerán aquí."
                ),
                fontSize = 14.sp, color = palette.muted,
                modifier = Modifier.padding(horizontal = 26.dp, vertical = 8.dp)
            )
        }
        LazyColumn(Modifier.weight(1f)) {
            items(conversations, key = { it.id }) { conversation ->
                Row(
                    modifier = Modifier
                        .animateItem()
                        .padding(horizontal = 12.dp)
                        .fillMaxWidth()
                        .clip(CircleShape)
                        .clickable { onOpen(conversation) }
                        .padding(start = 14.dp, end = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        conversation.title,
                        fontSize = 15.sp, color = palette.text, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    MagicIconButton(
                        R.drawable.ic_solar_trash_linear, tr("Supprimer", "Delete", "Eliminar"),
                        palette.muted, { onDelete(conversation) }, iconSize = 18.dp
                    )
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Welcome
// ---------------------------------------------------------------------------------------------

private data class WelcomePrompt(val iconRes: Int, val label: String, val prompt: String)

@Composable
private fun welcomePrompts() = listOf(
    WelcomePrompt(
        R.drawable.ic_solar_chef_hat_linear,
        tr("Poulet, tomates et oignons", "Chicken, tomatoes and onions", "Pollo, tomates y cebollas"),
        tr(
            "J'ai du poulet, des tomates et des oignons dans mon frigo, que préparer ?",
            "I have chicken, tomatoes and onions in my fridge, what can I cook?",
            "Tengo pollo, tomates y cebollas en la nevera, ¿qué preparo?"
        )
    ),
    WelcomePrompt(
        R.drawable.ic_solar_stopwatch_linear,
        tr("Un dîner en 15 minutes", "Dinner in 15 minutes", "Una cena en 15 minutos"),
        tr(
            "Propose-moi un repas africain complet et rapide prêt en 15 minutes.",
            "Suggest a complete, quick African meal ready in 15 minutes.",
            "Propón una comida africana completa y rápida lista en 15 minutos."
        )
    ),
    WelcomePrompt(
        R.drawable.ic_solar_lightbulb_linear,
        tr("Réussir l'Amiwô sans grumeaux", "Make Amiwô without lumps", "Amiwô sin grumos"),
        tr(
            "Comment réussir l'Amiwô parfaitement lisse et sans grumeaux ?",
            "How do I make perfectly smooth Amiwô without lumps?",
            "¿Cómo hacer un Amiwô perfectamente liso y sin grumos?"
        )
    ),
    WelcomePrompt(
        R.drawable.ic_solar_cat_fish_outline,
        tr("Gombo et poisson fumé", "Okra and smoked fish", "Okra y pescado ahumado"),
        tr(
            "J'ai du gombo frais et du poisson fumé, quelle sauce traditionnelle préparer ?",
            "I have fresh okra and smoked fish, which traditional sauce can I make?",
            "Tengo okra fresca y pescado ahumado, ¿qué salsa tradicional preparo?"
        )
    )
)

@Composable
internal fun MagicWelcome(
    palette: MagicPalette,
    userName: String,
    showSuggestions: Boolean,
    onSuggestion: (String) -> Unit,
    entranceReady: () -> Boolean = { true }
) {
    val firstName = userName.trim().substringBefore(' ').replaceFirstChar { it.uppercase() }
    val hello = tr("Bonjour", "Hello", "Hola") + if (firstName.isNotEmpty()) " $firstName" else ""
    val wipe = remember { Animatable(0f) }
    // One clock for the greeting and the suggestions, started when the page is being uncovered.
    LaunchedEffect(Unit) {
        snapshotFlow { entranceReady() }.first { it }
        wipe.animateTo(1f, tween(1100, easing = LinearEasing))
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .heightIn(min = maxHeight)
                .padding(horizontal = 24.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.Center
        ) {
            // The greeting is revealed left to right behind a soft gradient edge.
            Text(
                text = hello,
                fontSize = 38.sp,
                lineHeight = 46.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = (-0.6).sp,
                color = Color.White,
                modifier = Modifier
                    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                    .drawWithContent {
                        drawContent()
                        drawRect(Brush.horizontalGradient(MagicGradient), blendMode = BlendMode.SrcIn)
                        val edge = AfroSpatialEasing.transform(wipe.value) * 1.4f
                        if (edge < 1.4f) {
                            drawRect(
                                Brush.horizontalGradient(
                                    (edge - 0.4f).coerceIn(0f, 1f) to Color.Black,
                                    edge.coerceIn(0f, 1f) to Color.Black.copy(alpha = (edge - 1f).coerceIn(0f, 0.4f) / 0.4f)
                                ),
                                blendMode = BlendMode.DstIn
                            )
                        }
                    }
            )
            Text(
                text = tr(
                    "Qu'y a-t-il dans votre frigo ?",
                    "What's in your fridge?",
                    "¿Qué hay en tu nevera?"
                ),
                fontSize = 30.sp,
                lineHeight = 38.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = (-0.4).sp,
                color = palette.muted,
                modifier = Modifier.graphicsLayer {
                    val p = AfroSpatialEasing.transform(((wipe.value - 0.08f) / 0.5f).coerceIn(0f, 1f))
                    alpha = p
                    translationY = (1f - p) * 14.dp.toPx()
                }
            )
            AnimatedVisibility(
                visible = showSuggestions,
                enter = fadeIn(tween(240)) + expandVertically(tween(280, easing = AfroSpatialEasing)),
                exit = fadeOut(tween(140)) + shrinkVertically(tween(240, easing = AfroSpatialEasing))
            ) {
                Column(
                    modifier = Modifier.padding(top = 30.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    welcomePrompts().forEachIndexed { index, item ->
                        Row(
                            modifier = Modifier
                                .graphicsLayer {
                                    val start = 0.14f + index * 0.06f
                                    val p = AfroSpatialEasing.transform(((wipe.value - start) / 0.5f).coerceIn(0f, 1f))
                                    alpha = p
                                    translationY = (1f - p) * 28.dp.toPx()
                                }
                                .afroSpringClickable(pressedScale = 0.96f, haptic = AfroHapticKind.NONE) {
                                    onSuggestion(item.prompt)
                                }
                                .clip(CircleShape)
                                .background(palette.surface)
                                .padding(horizontal = 18.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                painterResource(item.iconRes), null,
                                tint = palette.muted, modifier = Modifier.size(20.dp)
                            )
                            Text(
                                item.label, fontSize = 15.sp, color = palette.text,
                                maxLines = 1, overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Messages
// ---------------------------------------------------------------------------------------------

@Composable
internal fun MagicMessage(
    message: AiChefMessage,
    palette: MagicPalette,
    onRecipeClick: (String) -> Unit,
    onSuggestionClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    if (message.sender == "user") {
        val pop = remember(message.id) { Animatable(0f) }
        LaunchedEffect(message.id) { pop.animateTo(1f, spring(dampingRatio = 0.86f, stiffness = 420f)) }
        Box(modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
            SelectionContainer {
                Text(
                    text = message.text.orEmpty(),
                    fontSize = 16.sp,
                    lineHeight = 24.sp,
                    color = palette.text,
                    modifier = Modifier
                        .padding(start = 56.dp)
                        .graphicsLayer {
                            alpha = pop.value.coerceIn(0f, 1f)
                            val s = 0.9f + 0.1f * pop.value
                            scaleX = s; scaleY = s
                            transformOrigin = TransformOrigin(1f, 0f)
                        }
                        .clip(RoundedCornerShape(24.dp, 4.dp, 24.dp, 24.dp))
                        .background(palette.surfaceHigh)
                        .padding(horizontal = 18.dp, vertical = 12.dp)
                )
            }
        }
        return
    }

    val working = message.isThinkingActive || message.isStreaming
    Column(modifier.fillMaxWidth()) {
        MagicAnswerHeader(message, palette, working)

        if (message.isGuardrail) {
            Text(
                tr("Je réponds uniquement aux questions de cuisine.", "I only answer cooking questions.", "Solo respondo preguntas de cocina."),
                fontSize = 13.sp, color = palette.muted, modifier = Modifier.padding(top = 10.dp)
            )
        }

        if (!message.text.isNullOrBlank()) {
            Spacer(Modifier.height(12.dp))
            SelectionContainer {
                StreamingAnswer(message.id, message.text, message.isStreaming, palette)
            }
        }

        AnimatedVisibility(
            visible = message.recipe != null && !working,
            enter = fadeIn(tween(320)) + slideInVertically(tween(420, easing = AfroSpatialEasing)) { it / 4 }
        ) {
            message.recipe?.let { recipe ->
                MagicRecipeCard(recipe, palette, Modifier.padding(top = 18.dp)) { onRecipeClick(recipe.id) }
            }
        }

        AnimatedVisibility(visible = !working && !message.text.isNullOrBlank(), enter = fadeIn(tween(300))) {
            MagicAnswerActions(message.text.orEmpty(), palette)
        }

        AnimatedVisibility(
            visible = !working && message.quickSuggestions.isNotEmpty(),
            enter = fadeIn(tween(300, delayMillis = 80))
        ) {
            Column(
                modifier = Modifier.padding(top = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                message.quickSuggestions.forEach { suggestion ->
                    Text(
                        suggestion,
                        fontSize = 14.sp, lineHeight = 20.sp, color = palette.text,
                        modifier = Modifier
                            .afroSpringClickable(pressedScale = 0.96f, haptic = AfroHapticKind.NONE) {
                                onSuggestionClick(suggestion)
                            }
                            .clip(RoundedCornerShape(22.dp))
                            .border(1.dp, palette.outline, RoundedCornerShape(22.dp))
                            .padding(horizontal = 16.dp, vertical = 11.dp)
                    )
                }
            }
        }
    }
}

/** Snowflake with an orbiting arc while working, then a quiet "show reasoning" toggle. */
@Composable
private fun MagicAnswerHeader(message: AiChefMessage, palette: MagicPalette, working: Boolean) {
    var expanded by remember(message.id) { mutableStateOf(false) }
    val thoughts = message.thoughtSummary.orEmpty()
    val ring = animateFloatAsState(if (working) 1f else 0f, tween(400), label = "ringAlpha")
    val chevron by animateFloatAsState(if (expanded) 180f else 0f, tween(220), label = "thoughtChevron")

    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(36.dp), contentAlignment = Alignment.Center) {
            if (working) MagicOrbitArc { ring.value }
            MagicSnowflake(size = if (working) 18.dp else 22.dp, active = working)
        }
        Spacer(Modifier.width(8.dp))
        AnimatedContent(
            targetState = when {
                message.isThinkingActive -> 0
                thoughts.isNotBlank() -> 1
                else -> 2
            },
            transitionSpec = { fadeIn(tween(240)) togetherWith fadeOut(tween(160)) },
            label = "answerHeader"
        ) { mode ->
            when (mode) {
                0 -> ShimmerText(tr("Je réfléchis…", "Thinking…", "Pensando…"), palette)
                1 -> Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable { expanded = !expanded }
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        if (expanded) tr("Masquer le raisonnement", "Hide thinking", "Ocultar razonamiento")
                        else tr("Afficher le raisonnement", "Show thinking", "Mostrar razonamiento"),
                        fontSize = 14.sp, fontWeight = FontWeight.Medium, color = palette.muted
                    )
                    Icon(
                        painterResource(R.drawable.ic_solar_alt_arrow_down_linear), null, tint = palette.muted,
                        modifier = Modifier.size(16.dp).graphicsLayer { rotationZ = chevron }
                    )
                }
                else -> Spacer(Modifier.height(36.dp))
            }
        }
    }
    AnimatedVisibility(
        visible = expanded && thoughts.isNotBlank() && !message.isThinkingActive,
        enter = expandVertically(tween(280, easing = AfroSpatialEasing)) + fadeIn(tween(240)),
        exit = shrinkVertically(tween(220, easing = AfroSpatialEasing)) + fadeOut(tween(140))
    ) {
        Text(
            thoughts, fontSize = 14.sp, lineHeight = 21.sp, color = palette.muted,
            modifier = Modifier.padding(start = 44.dp, top = 6.dp)
        )
    }
}

@Composable
private fun MagicOrbitArc(alpha: () -> Float) {
    val spin = rememberInfiniteTransition(label = "orbit").animateFloat(
        0f, 360f, infiniteRepeatable(tween(1100, easing = LinearEasing), RepeatMode.Restart), label = "orbitSpin"
    )
    Canvas(Modifier.fillMaxSize()) {
        val stroke = 2.dp.toPx()
        rotate(spin.value) {
            drawArc(
                brush = Brush.sweepGradient(listOf(Color.Transparent, MagicBlue, MagicViolet, MagicRose)),
                startAngle = 20f, sweepAngle = 300f, useCenter = false,
                topLeft = Offset(stroke, stroke),
                size = Size(size.width - 2 * stroke, size.height - 2 * stroke),
                alpha = alpha().coerceIn(0f, 1f),
                style = Stroke(stroke, cap = StrokeCap.Round)
            )
        }
    }
}

@Composable
private fun ShimmerText(text: String, palette: MagicPalette) {
    val sweep = rememberInfiniteTransition(label = "shimmer").animateFloat(
        -1f, 2f, infiniteRepeatable(tween(1500, easing = LinearEasing)), label = "shimmerX"
    )
    Text(
        text, fontSize = 15.sp, color = Color.White,
        modifier = Modifier.padding(horizontal = 4.dp).gradientTint { s ->
            val x = sweep.value * s.width
            Brush.linearGradient(
                listOf(palette.muted, MagicBlue, MagicViolet, palette.muted),
                Offset(x, 0f), Offset(x + s.width, 0f)
            )
        }
    )
}

/** Reveals streamed text at a steady pace, the newest characters fading in. */
@Composable
private fun StreamingAnswer(id: String, text: String, streaming: Boolean, palette: MagicPalette) {
    val target by rememberUpdatedState(text)
    val live by rememberUpdatedState(streaming)
    // Finished answers (history, returning to the screen) appear at once.
    var shown by remember(id) { mutableFloatStateOf(if (streaming) 0f else text.length.toFloat()) }
    LaunchedEffect(id, streaming) {
        var last = withFrameNanos { it }
        while (live || shown < target.length) {
            withFrameNanos { now ->
                val dt = ((now - last) / 1_000_000_000f).coerceAtMost(0.05f)
                last = now
                val gap = target.length - shown
                if (gap > 0f) shown = (shown + (gap * 5f + 24f) * dt).coerceAtMost(target.length.toFloat())
            }
        }
    }
    val revealing = shown < text.length || streaming
    val visible = if (revealing) text.take(shown.toInt()) else text
    MagicMarkdown(visible, palette, fadeTail = if (revealing) 22 else 0)
}

private sealed interface AnswerBlock {
    val content: String
    data class Title(override val content: String) : AnswerBlock
    data class Heading(override val content: String) : AnswerBlock
    data class Step(val number: String, override val content: String) : AnswerBlock
    data class Bullet(override val content: String) : AnswerBlock
    data class Note(override val content: String) : AnswerBlock
    data class Paragraph(override val content: String) : AnswerBlock
}

private val NumberedLine = Regex("^(\\d+)\\.\\s+(.*)$")
private val BoldSpan = Regex("\\*\\*(.+?)\\*\\*")
private val HeadingLine = Regex("^(#{1,6})\\s+(.*)$")

private fun parseAnswer(markdown: String): List<AnswerBlock> = markdown.lines().mapNotNull { raw ->
    val line = raw.trim()
    val heading = HeadingLine.find(line)
    val numbered = NumberedLine.find(line)
    when {
        line.isEmpty() || line.all { it == '#' || it == '-' } -> null
        heading != null && heading.groupValues[1].length <= 3 -> AnswerBlock.Title(heading.groupValues[2])
        heading != null -> AnswerBlock.Heading(heading.groupValues[2])
        line.startsWith(">") -> AnswerBlock.Note(line.removePrefix(">").trim())
        line.startsWith("- ") || line.startsWith("* ") || line.startsWith("• ") ->
            AnswerBlock.Bullet(line.substring(2).trim())
        numbered != null -> AnswerBlock.Step(numbered.groupValues[1], numbered.groupValues[2])
        else -> AnswerBlock.Paragraph(line)
    }
}

/** Bold spans resolved; the last [fadeTail] characters ramp down to transparent. */
private fun styledAnswer(raw: String, color: Color, fadeTail: Int): AnnotatedString {
    // A bold span still being written has no closing marker yet.
    val source = if (raw.windowed(2).count { it == "**" } % 2 == 1) "$raw**" else raw
    val base = buildAnnotatedString {
        var cursor = 0
        for (match in BoldSpan.findAll(source)) {
            append(source.substring(cursor, match.range.first))
            withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) { append(match.groupValues[1]) }
            cursor = match.range.last + 1
        }
        append(source.substring(cursor).replace("**", ""))
    }
    if (fadeTail <= 0 || base.isEmpty()) return base
    return buildAnnotatedString {
        append(base)
        val from = (base.length - fadeTail).coerceAtLeast(0)
        for (i in from until base.length) {
            val alpha = (base.length - i).toFloat() / (fadeTail + 1)
            addStyle(SpanStyle(color = color.copy(alpha = alpha)), i, i + 1)
        }
    }
}

@Composable
private fun MagicMarkdown(markdown: String, palette: MagicPalette, fadeTail: Int) {
    val blocks = remember(markdown) { parseAnswer(markdown) }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        blocks.forEachIndexed { index, block ->
            val tail = if (index == blocks.lastIndex) fadeTail else 0
            val styled = remember(block, tail, palette) { styledAnswer(block.content, palette.text, tail) }
            when (block) {
                is AnswerBlock.Title -> Text(
                    styled, fontSize = 22.sp, lineHeight = 29.sp, fontWeight = FontWeight.Medium, color = palette.text
                )
                is AnswerBlock.Heading -> Text(
                    styled, fontSize = 17.sp, lineHeight = 24.sp, fontWeight = FontWeight.SemiBold, color = palette.text,
                    modifier = Modifier.padding(top = 8.dp)
                )
                is AnswerBlock.Step -> MarkerRow("${block.number}.", styled, palette)
                is AnswerBlock.Bullet -> MarkerRow("•", styled, palette)
                is AnswerBlock.Note -> Text(
                    styled, fontSize = 15.sp, lineHeight = 23.sp, color = palette.text,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(palette.surface)
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                )
                is AnswerBlock.Paragraph -> Text(styled, fontSize = 16.sp, lineHeight = 25.sp, color = palette.text)
            }
        }
    }
}

@Composable
private fun MarkerRow(marker: String, text: AnnotatedString, palette: MagicPalette) {
    Row {
        Text(marker, fontSize = 16.sp, lineHeight = 25.sp, color = palette.text, modifier = Modifier.widthIn(min = 24.dp))
        Text(text, fontSize = 16.sp, lineHeight = 25.sp, color = palette.text, modifier = Modifier.weight(1f))
    }
}

@Composable
private fun MagicAnswerActions(text: String, palette: MagicPalette) {
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    val plain = remember(text) { text.replace("**", "").replace(Regex("(?m)^#{1,6}\\s+"), "") }
    val shareTitle = tr("Partager", "Share", "Compartir")
    var copied by remember(text) { mutableStateOf(false) }
    LaunchedEffect(copied) { if (copied) { delay(1600); copied = false } }

    Row(Modifier.padding(top = 6.dp).graphicsLayer { translationX = -12.dp.toPx() }) {
        AnimatedContent(
            targetState = copied,
            transitionSpec = { (fadeIn(tween(160)) + scaleIn(initialScale = 0.7f)) togetherWith fadeOut(tween(100)) },
            label = "copyState"
        ) { done ->
            MagicIconButton(
                if (done) R.drawable.ic_solar_check_linear else R.drawable.ic_solar_copy_linear,
                if (done) tr("Copié", "Copied", "Copiado") else tr("Copier", "Copy", "Copiar"),
                palette.muted,
                { clipboard.setText(AnnotatedString(plain)); copied = true },
                iconSize = 20.dp
            )
        }
        MagicIconButton(
            R.drawable.ic_solar_share_linear, shareTitle, palette.muted,
            {
                val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, plain)
                context.startActivity(Intent.createChooser(send, shareTitle))
            },
            iconSize = 20.dp
        )
    }
}

@Composable
private fun MagicRecipeCard(
    recipe: AiChefRecipeResult,
    palette: MagicPalette,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .afroSpringClickable(pressedScale = 0.98f, haptic = AfroHapticKind.NONE, onClick = onClick)
            .clip(RoundedCornerShape(24.dp))
            .background(palette.surface)
            .padding(start = 18.dp, end = 14.dp, top = 16.dp, bottom = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(recipe.dishName, fontSize = 17.sp, lineHeight = 23.sp, fontWeight = FontWeight.Medium, color = palette.text)
            Text(
                listOf(recipe.region, recipe.totalTime, recipe.difficulty).filter { it.isNotBlank() }.joinToString(" · "),
                fontSize = 14.sp, color = palette.muted
            )
            if (recipe.usedIngredients.isNotEmpty()) {
                Text(
                    recipe.usedIngredients.joinToString(", ") { it.name },
                    fontSize = 14.sp, lineHeight = 20.sp, color = palette.muted,
                    maxLines = 2, overflow = TextOverflow.Ellipsis
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Box(
            Modifier.size(40.dp).clip(CircleShape).background(palette.tonal),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painterResource(R.drawable.ic_solar_alt_arrow_right_linear),
                tr("Voir la recette", "View recipe", "Ver la receta"),
                tint = palette.onTonal, modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
internal fun MagicScrollDownButton(palette: MagicPalette, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(44.dp)
            .afroSpringClickable(pressedScale = 0.9f, onClick = onClick)
            .shadow(4.dp, CircleShape)
            .background(palette.composer, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painterResource(R.drawable.ic_solar_alt_arrow_down_linear),
            tr("Aller en bas", "Scroll to bottom", "Ir al final"),
            tint = palette.text, modifier = Modifier.size(20.dp)
        )
    }
}

// ---------------------------------------------------------------------------------------------
// Composer
// ---------------------------------------------------------------------------------------------

private enum class ComposerAction { LIVE, SEND, STOP }

@Composable
internal fun MagicComposer(
    value: String,
    onValueChange: (String) -> Unit,
    palette: MagicPalette,
    isGenerating: Boolean,
    isDictating: Boolean,
    dictationLevel: () -> Float,
    onAdd: () -> Unit,
    onMic: () -> Unit,
    onSend: () -> Unit,
    onStop: () -> Unit,
    onLive: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(28.dp)
    val action = when {
        isGenerating -> ComposerAction.STOP
        value.isNotBlank() -> ComposerAction.SEND
        else -> ComposerAction.LIVE
    }
    Column(
        modifier = modifier
            .shadow(
                elevation = if (palette.isDark) 0.dp else 10.dp, shape = shape,
                ambientColor = Color(0x33203A66), spotColor = Color(0x33203A66)
            )
            .background(palette.composer, shape)
            .border(1.dp, if (palette.isDark) palette.outline.copy(alpha = 0.6f) else palette.outline, shape)
            .padding(6.dp)
    ) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            textStyle = TextStyle(fontFamily = NexaFontFamily, color = palette.text, fontSize = 16.sp, lineHeight = 23.sp),
            cursorBrush = SolidColor(MagicBlue),
            maxLines = 6,
            modifier = Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 8.dp),
            decorationBox = { field ->
                Box {
                    if (value.isEmpty()) {
                        Text(
                            if (isDictating) tr("Je vous écoute…", "Listening…", "Te escucho…")
                            else tr("Vos ingrédients ou une question", "Your ingredients or a question", "Tus ingredientes o una pregunta"),
                            fontSize = 16.sp, lineHeight = 23.sp, color = palette.muted,
                            maxLines = 1, overflow = TextOverflow.Ellipsis
                        )
                    }
                    field()
                }
            }
        )
        Row(Modifier.fillMaxWidth().height(48.dp), verticalAlignment = Alignment.CenterVertically) {
            MagicIconButton(R.drawable.ic_solar_add_linear, tr("Ajouter", "Add", "Añadir"), palette.text, onAdd)
            Box(Modifier.weight(1f).fillMaxSize(), contentAlignment = Alignment.Center) {
                androidx.compose.animation.AnimatedVisibility(isDictating, enter = fadeIn(tween(220)), exit = fadeOut(tween(160))) {
                    DictationWave(dictationLevel)
                }
            }
            AnimatedContent(
                targetState = isDictating,
                transitionSpec = {
                    (fadeIn(tween(160)) + scaleIn(tween(220), initialScale = 0.6f)) togetherWith
                        (fadeOut(tween(110)) + scaleOut(tween(110), targetScale = 0.6f))
                },
                label = "micState"
            ) { listening ->
                MagicIconButton(
                    if (listening) R.drawable.ic_solar_check_linear else R.drawable.ic_solar_microphone_linear,
                    if (listening) tr("Terminer la dictée", "Finish dictation", "Terminar dictado")
                    else tr("Dictée vocale", "Voice dictation", "Dictado por voz"),
                    palette.text, onMic
                )
            }
            val container by animateColorAsState(
                if (action == ComposerAction.STOP) palette.surfaceHigh else palette.tonal, tween(220), label = "actionBg"
            )
            val tint = if (action == ComposerAction.STOP) palette.text else palette.onTonal
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .then(if (action == ComposerAction.LIVE) Modifier.tipAnchor(AppTip.CHEF_LIVE) else Modifier)
                    .afroSpringClickable(pressedScale = 0.88f, haptic = AfroHapticKind.NONE) {
                        when (action) {
                            ComposerAction.STOP -> onStop()
                            ComposerAction.SEND -> onSend()
                            ComposerAction.LIVE -> onLive()
                        }
                    }
                    .padding(3.dp)
                    .clip(CircleShape)
                    .background(container),
                contentAlignment = Alignment.Center
            ) {
                AnimatedContent(
                    targetState = action,
                    transitionSpec = {
                        (fadeIn(tween(170)) + scaleIn(tween(260, easing = AfroSpatialEasing), initialScale = 0.4f)) togetherWith
                            (fadeOut(tween(110)) + scaleOut(tween(150), targetScale = 0.4f))
                    },
                    label = "composerAction"
                ) { mode ->
                    when (mode) {
                        ComposerAction.STOP -> Icon(
                            painterResource(R.drawable.ic_solar_stop_bold),
                            tr("Arrêter la réponse", "Stop", "Detener"), tint = tint, modifier = Modifier.size(20.dp)
                        )
                        ComposerAction.SEND -> Icon(
                            painterResource(R.drawable.ic_solar_arrow_up_linear),
                            tr("Envoyer", "Send", "Enviar"), tint = tint, modifier = Modifier.size(24.dp)
                        )
                        ComposerAction.LIVE -> Icon(
                            painterResource(R.drawable.ic_solar_soundwave_linear),
                            tr("Ouvrir le mode Live", "Open Live", "Abrir Live"), tint = tint, modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DictationWave(level: () -> Float) {
    val smooth = animateFloatAsState(level(), tween(110), label = "dictationLevel")
    val clock = rememberInfiniteTransition(label = "dictation").animateFloat(
        0f, 2f * PI.toFloat(), infiniteRepeatable(tween(1300, easing = LinearEasing)), label = "dictationClock"
    )
    Canvas(Modifier.fillMaxWidth().padding(horizontal = 12.dp).height(26.dp)) {
        val step = 7.dp.toPx()
        val count = (size.width / step).toInt().coerceAtLeast(1)
        val brush = Brush.horizontalGradient(MagicGradient)
        repeat(count) { i ->
            val x = (i + 0.5f) * size.width / count
            val envelope = sin(PI.toFloat() * (i + 0.5f) / count)
            val wave = abs(sin(clock.value + i * 0.9f)) * 0.5f + abs(sin(clock.value * 2f + i * 1.7f)) * 0.5f
            val half = 1.5.dp.toPx() + size.height * 0.42f * envelope * wave * (0.12f + 0.88f * smooth.value)
            drawLine(
                brush, Offset(x, center.y - half), Offset(x, center.y + half),
                strokeWidth = 3.dp.toPx(), cap = StrokeCap.Round
            )
        }
    }
}

// ---------------------------------------------------------------------------------------------
// "+" sheet
// ---------------------------------------------------------------------------------------------

private val PantryIngredients = listOf(
    "Poulet", "Poisson fumé", "Bœuf", "Œufs", "Tomates", "Oignons", "Gombo", "Plantain",
    "Riz", "Igname", "Manioc", "Haricots", "Arachides", "Épinards", "Piment", "Gingembre"
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun MagicIngredientSheet(
    palette: MagicPalette,
    onDismiss: () -> Unit,
    onFilmFridge: () -> Unit,
    onAdd: (List<String>) -> Unit
) {
    val picked = remember { mutableStateListOf<String>() }
    AfroSheet(
        tabletScroll = true,
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = if (palette.isDark) palette.surface else palette.background,
        contentColor = palette.text,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(start = 20.dp, end = 20.dp, bottom = 16.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .afroSpringClickable(pressedScale = 0.98f, haptic = AfroHapticKind.NONE, onClick = onFilmFridge)
                    .clip(RoundedCornerShape(20.dp))
                    .background(if (palette.isDark) palette.surfaceHigh else palette.surface)
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Icon(
                    painterResource(R.drawable.ic_solar_videocamera_record_linear), null,
                    tint = palette.text, modifier = Modifier.size(24.dp)
                )
                Column {
                    Text(tr("Filmer mon frigo", "Film my fridge", "Filmar mi nevera"), fontSize = 16.sp, fontWeight = FontWeight.Medium, color = palette.text)
                    Text(
                        tr("Montrez vos ingrédients en direct", "Show your ingredients live", "Muestra tus ingredientes en directo"),
                        fontSize = 14.sp, color = palette.muted
                    )
                }
            }
            Text(
                tr("Ajouter des ingrédients", "Add ingredients", "Añadir ingredientes"),
                fontSize = 16.sp, fontWeight = FontWeight.Medium, color = palette.text,
                modifier = Modifier.padding(top = 22.dp, bottom = 12.dp)
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PantryIngredients.forEach { name ->
                    val selected = name in picked
                    val bg by animateColorAsState(
                        if (selected) palette.tonal else Color.Transparent, tween(160), label = "pantryChip"
                    )
                    Text(
                        name, fontSize = 15.sp, color = if (selected) palette.onTonal else palette.text,
                        modifier = Modifier
                            .afroSpringClickable(pressedScale = 0.94f) { if (selected) picked.remove(name) else picked.add(name) }
                            .clip(CircleShape)
                            .background(bg)
                            .border(1.dp, if (selected) palette.tonal else palette.outline, CircleShape)
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                    )
                }
            }
            AnimatedVisibility(picked.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .padding(top = 20.dp)
                        .fillMaxWidth()
                        .height(52.dp)
                        .afroSpringClickable(pressedScale = 0.98f, haptic = AfroHapticKind.SELECTION) { onAdd(picked.toList()) }
                        .clip(CircleShape)
                        .background(palette.tonal),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        tr("Ajouter", "Add", "Añadir") + " (${picked.size})",
                        fontSize = 16.sp, fontWeight = FontWeight.Medium, color = palette.onTonal
                    )
                }
            }
        }
    }
}
