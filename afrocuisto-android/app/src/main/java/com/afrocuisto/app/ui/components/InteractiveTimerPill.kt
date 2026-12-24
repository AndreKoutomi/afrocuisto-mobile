package com.afrocuisto.app.ui.components


import android.os.Build
import com.afrocuisto.app.ui.i18n.tr
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.afrocuisto.app.R
import com.afrocuisto.app.service.CookingTimerService
import com.afrocuisto.app.service.TimerState
import com.afrocuisto.app.ui.theme.NexaFontFamily

/**
 * Floating Timer Dock Overlay displayed across main screens when a cooking timer is active.
 */
@Composable
fun InteractiveTimerPill(
    modifier: Modifier = Modifier,
    onOpenRecipe: (String) -> Unit = {}
) {
    val timerState by CookingTimerService.timerState.collectAsState()

    AnimatedVisibility(
        visible = timerState.isActive,
        enter = slideInVertically(
            initialOffsetY = { it },
            animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow)
        ) + fadeIn(tween(200)),
        exit = slideOutVertically(
            targetOffsetY = { it },
            animationSpec = tween(200)
        ) + fadeOut(tween(160)),
        modifier = modifier
    ) {
        CookingTimerDockCard(
            timerState = timerState,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            onCardClick = {
                if (timerState.recipeId.isNotBlank()) {
                    onOpenRecipe(timerState.recipeId)
                }
            }
        )
    }
}

/**
 * Cooking timer card, used on the recipe pages and in the global floating overlay.
 * A luminous ring around the main button shows the time left.
 */
@Composable
fun CookingTimerDockCard(
    timerState: TimerState,
    modifier: Modifier = Modifier,
    onCardClick: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val isPaused = !timerState.isRunning && !timerState.isCompleted
    val quietButtonColor = Color.White.copy(alpha = 0.12f)
    val gauge = rememberGaugeFraction(
        target = if (timerState.isCompleted) 1f else timerState.progressFraction,
        totalSeconds = timerState.totalSeconds,
        isRunning = timerState.isRunning
    )

    var canPostPromoted by remember {
        mutableStateOf(
            Build.VERSION.SDK_INT < 36 || CookingTimerService.canPostPromotedNotifications(context)
        )
    }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                canPostPromoted = Build.VERSION.SDK_INT < 36 ||
                    CookingTimerService.canPostPromotedNotifications(context)
                if (canPostPromoted && CookingTimerService.timerState.value.isActive) {
                    CookingTimerService.refreshNotification(context)
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val recipe = timerState.recipeName.trim()
    val step = timerState.stepTitle.trim()
    val subtitle = when {
        step.isBlank() || step.equals(recipe, ignoreCase = true) ->
            recipe.ifBlank { tr("Minuteur de cuisson", "Cooking timer", "Temporizador de cocción") }
        recipe.isBlank() || step.contains(recipe, ignoreCase = true) -> step
        else -> "$step · $recipe"
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(28.dp),
        color = TimerStage,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)),
        shadowElevation = 10.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (onCardClick != null) Modifier.clickable(onClick = onCardClick) else Modifier)
                    .padding(start = 8.dp, end = 14.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(modifier = Modifier.size(72.dp), contentAlignment = Alignment.Center) {
                    TimerGauge(
                        fraction = gauge,
                        isLive = timerState.isRunning || timerState.isCompleted,
                        isMuted = isPaused,
                        strokeWidth = 4.5.dp,
                        modifier = Modifier.matchParentSize()
                    )
                    TimerRoundButton(
                        description = when {
                            timerState.isCompleted -> tr("Terminer", "Done", "Terminar")
                            timerState.isRunning -> tr("Mettre en pause", "Pause", "Pausar")
                            else -> tr("Reprendre", "Resume", "Reanudar")
                        },
                        color = Color.Transparent,
                        size = 52.dp,
                        onClick = {
                            when {
                                timerState.isCompleted -> CookingTimerService.stop(context)
                                timerState.isRunning -> CookingTimerService.pause(context)
                                else -> CookingTimerService.resume(context)
                            }
                        }
                    ) {
                        Icon(
                            painter = painterResource(
                                id = when {
                                    timerState.isCompleted -> R.drawable.ic_solar_check_linear
                                    timerState.isRunning -> R.drawable.ic_solar_pause_bold
                                    else -> R.drawable.ic_solar_play_bold
                                }
                            ),
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (timerState.isCompleted) {
                            tr("C'est prêt !", "It's ready!", "¡Está listo!")
                        } else {
                            timerState.formattedTime
                        },
                        style = TextStyle(
                            fontFamily = NexaFontFamily,
                            fontWeight = FontWeight.Bold,
                            // Hours need more room next to the three buttons.
                            fontSize = when {
                                timerState.isCompleted -> 21.sp
                                timerState.remainingSeconds >= 3600 -> 24.sp
                                else -> 29.sp
                            },
                            letterSpacing = (-0.5).sp,
                            fontFeatureSettings = "tnum"
                        ),
                        color = Color.White,
                        maxLines = 1,
                        softWrap = false
                    )
                    Text(
                        text = if (isPaused) {
                            tr("En pause", "Paused", "En pausa") + " · " + subtitle
                        } else {
                            subtitle
                        },
                        color = Color.White.copy(alpha = 0.70f),
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                TimerRoundButton(
                    description = tr("Ajouter une minute", "Add one minute", "Añadir un minuto"),
                    color = quietButtonColor,
                    onClick = { CookingTimerService.addSeconds(context, 60) }
                ) {
                    Text(
                        text = "+1",
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                if (!timerState.isCompleted) {
                    TimerRoundButton(
                        description = tr("Arrêter le minuteur", "Stop timer", "Detener el temporizador"),
                        color = quietButtonColor,
                        onClick = { CookingTimerService.stop(context) }
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_solar_close_linear),
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            if (Build.VERSION.SDK_INT >= 36 && !canPostPromoted && !timerState.isCompleted) {
                Text(
                    text = tr(
                        "Afficher sur l'écran de verrouillage →",
                        "Show on the lock screen →",
                        "Mostrar en la pantalla de bloqueo →"
                    ),
                    color = Color.White,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            runCatching {
                                context.startActivity(
                                    CookingTimerService.buildPromotedNotificationSettingsIntent(context)
                                )
                            }
                        }
                        .padding(horizontal = 20.dp, vertical = 10.dp)
                )
            }
        }
    }
}

/** Round control shared by the running timer and its duration picker. */
@Composable
fun TimerRoundButton(
    description: String,
    color: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    enabled: Boolean = true,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .size(size)
            .afroSpringClickable(enabled = enabled, pressedScale = 0.92f, onClick = onClick)
            .clip(CircleShape)
            .background(color)
            .semantics {
                contentDescription = description
                role = Role.Button
            },
        contentAlignment = Alignment.Center
    ) { content() }
}
