package com.afrocuisto.app.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.afrocuisto.app.ui.theme.AfroCrimsonContainer
import com.afrocuisto.app.R
import com.afrocuisto.app.ui.i18n.tr
import com.afrocuisto.app.voice.GuideListening
import com.afrocuisto.app.voice.GuideReading
import com.afrocuisto.app.voice.RecipeVoiceGuide
import com.afrocuisto.app.voice.VoiceCommand
import kotlin.math.PI
import kotlin.math.sin

/** Entry point of the voice guide, shown while it is off. */
@Composable
fun VoiceGuideButton(
    ink: Color,
    muted: Color,
    surface: Color,
    border: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .afroSpringClickable(pressedScale = 0.98f, onClick = onClick)
            .semantics { role = Role.Button },
        shape = RoundedCornerShape(24.dp),
        color = surface,
        border = BorderStroke(1.dp, border)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(TimerStage, RoundedCornerShape(16.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_solar_user_speak_linear),
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(21.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = tr("Guide vocal", "Voice guide", "Guía por voz"),
                    color = ink,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = tr(
                        "Écoute les étapes et commande à la voix",
                        "Hear the steps and use voice commands",
                        "Escucha los pasos y controla con la voz"
                    ),
                    color = muted,
                    fontSize = 12.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                painter = painterResource(id = R.drawable.ic_solar_play_bold),
                contentDescription = null,
                tint = ink,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

/** Controls of the running voice guide. Every voice command also has its button. */
@Composable
fun VoiceGuideBar(
    guide: RecipeVoiceGuide,
    canGoPrevious: Boolean,
    onCommand: (VoiceCommand) -> Unit,
    onMicClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isPaused = guide.reading == GuideReading.PAUSED
    val isReading = guide.reading == GuideReading.READING
    val isListening = guide.listening == GuideListening.ON || guide.listening == GuideListening.STARTING
    val command = guide.lastCommand

    val title = when {
        command != null -> when (command) {
            VoiceCommand.NEXT -> tr("Suivant", "Next", "Siguiente")
            VoiceCommand.PREVIOUS -> tr("Précédent", "Previous", "Anterior")
            VoiceCommand.PAUSE -> tr("Pause", "Pause", "Pausa")
            VoiceCommand.RESUME -> tr("Reprendre", "Resume", "Reanudar")
            VoiceCommand.REPEAT -> tr("Répéter", "Repeat", "Repetir")
            VoiceCommand.STOP -> tr("Arrêter", "Stop", "Parar")
        }
        guide.reading == GuideReading.UNAVAILABLE -> tr("Voix indisponible", "Voice unavailable", "Voz no disponible")
        guide.reading == GuideReading.PREPARING -> tr("Préparation de la voix…", "Preparing the voice…", "Preparando la voz…")
        isReading -> tr("Lecture en cours", "Reading", "Leyendo")
        isPaused -> tr("Lecture en pause", "Reading paused", "Lectura en pausa")
        isListening -> tr("Je t'écoute", "I'm listening", "Te escucho")
        else -> tr("Étape lue", "Step read", "Paso leído")
    }
    val hint = when {
        guide.reading == GuideReading.UNAVAILABLE -> tr(
            "Installe une voix française dans les réglages Android",
            "Install a French voice in Android settings",
            "Instala una voz francesa en los ajustes de Android"
        )
        guide.listening == GuideListening.NO_PERMISSION -> tr(
            "Touche le micro pour l'autoriser",
            "Tap the microphone to allow it",
            "Toca el micrófono para autorizarlo"
        )
        guide.listening == GuideListening.UNAVAILABLE -> tr(
            "Écoute indisponible, utilise les boutons",
            "Listening unavailable, use the buttons",
            "Escucha no disponible, usa los botones"
        )
        guide.listening == GuideListening.OFF -> tr("Micro coupé", "Microphone off", "Micrófono apagado")
        isPaused -> tr("Dis « reprendre » ou « arrêter »", "Say “resume” or “stop”", "Di «reprendre» o «arrêter»")
        isReading -> tr("Dis « suivant », « précédent » ou « pause »", "Say “next”, “previous” or “pause”", "Di «suivant», «précédent» o «pause»")
        else -> tr("Dis « suivant », « précédent » ou « répéter »", "Say “next”, “previous” or “repeat”", "Di «suivant», «précédent» o «répéter»")
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = TimerStage,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f))
    ) {
        Column(
            modifier = Modifier
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                VoiceWave(isSpeaking = isReading, level = { if (isListening) guide.level else 0f })
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                    )
                    Text(
                        text = hint,
                        color = Color.White.copy(alpha = 0.72f),
                        fontSize = 12.5.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                val quiet = Color.White.copy(alpha = 0.12f)
                TimerRoundButton(
                    description = if (isListening) {
                        tr("Couper le micro", "Turn the microphone off", "Apagar el micrófono")
                    } else {
                        tr("Activer le micro", "Turn the microphone on", "Activar el micrófono")
                    },
                    color = if (isListening) Color.White.copy(alpha = 0.26f) else quiet,
                    onClick = onMicClick
                ) {
                    Icon(
                        imageVector = if (isListening) Icons.Default.Mic else Icons.Default.MicOff,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = if (isListening) 1f else 0.65f),
                        modifier = Modifier.size(21.dp)
                    )
                }
                TimerRoundButton(
                    description = tr("Étape précédente", "Previous step", "Paso anterior"),
                    color = quiet,
                    enabled = canGoPrevious,
                    onClick = { onCommand(VoiceCommand.PREVIOUS) }
                ) {
                    Icon(
                        Icons.Default.SkipPrevious, null,
                        tint = Color.White.copy(alpha = if (canGoPrevious) 1f else 0.35f),
                        modifier = Modifier.size(24.dp)
                    )
                }
                TimerRoundButton(
                    description = if (isReading) {
                        tr("Mettre la lecture en pause", "Pause reading", "Pausar la lectura")
                    } else {
                        tr("Reprendre la lecture", "Resume reading", "Reanudar la lectura")
                    },
                    color = Color.White,
                    size = 56.dp,
                    onClick = { onCommand(if (isReading) VoiceCommand.PAUSE else VoiceCommand.RESUME) }
                ) {
                    Icon(
                        painter = painterResource(
                            id = if (isReading) R.drawable.ic_solar_pause_bold else R.drawable.ic_solar_play_bold
                        ),
                        contentDescription = null,
                        tint = TimerStage,
                        modifier = Modifier.size(23.dp)
                    )
                }
                TimerRoundButton(
                    description = tr("Étape suivante", "Next step", "Paso siguiente"),
                    color = quiet,
                    onClick = { onCommand(VoiceCommand.NEXT) }
                ) {
                    Icon(Icons.Default.SkipNext, null, tint = Color.White, modifier = Modifier.size(24.dp))
                }
                TimerRoundButton(
                    description = tr("Arrêter le guide vocal", "Stop the voice guide", "Detener la guía por voz"),
                    color = quiet,
                    onClick = { onCommand(VoiceCommand.STOP) }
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
    }
}

/** Five bars: they sway while the guide speaks, and follow the user's voice while it listens. */
@Composable
private fun VoiceWave(isSpeaking: Boolean, level: () -> Float) {
    val still = remember { mutableFloatStateOf(0f) }
    val phase: State<Float> = if (isSpeaking) {
        rememberInfiniteTransition(label = "voiceWave").animateFloat(
            initialValue = 0f,
            targetValue = 2f * PI.toFloat(),
            animationSpec = infiniteRepeatable(tween(1_300, easing = LinearEasing)),
            label = "voiceWavePhase"
        )
    } else {
        still
    }
    val smoothLevel = animateFloatAsState(level(), tween(120), label = "voiceLevel")
    val speaking = animateFloatAsState(if (isSpeaking) 1f else 0f, tween(260), label = "voiceSpeaking")
    Canvas(Modifier.size(width = 40.dp, height = 32.dp)) {
        val bar = 4.dp.toPx()
        val gap = (size.width - bar * 5) / 4f
        for (i in 0 until 5) {
            val shape = 1f - 0.28f * kotlin.math.abs(i - 2)
            val sway = 0.5f + 0.5f * sin(phase.value + i * 1.25f)
            val height = 0.16f + 0.84f * shape * (speaking.value * (0.25f + 0.75f * sway) + (1f - speaking.value) * smoothLevel.value)
            val x = bar / 2f + i * (bar + gap)
            val half = (size.height - bar) * height.coerceIn(0f, 1f) / 2f
            drawLine(
                color = AfroCrimsonContainer,
                start = Offset(x, center.y - half),
                end = Offset(x, center.y + half),
                strokeWidth = bar,
                cap = StrokeCap.Round
            )
        }
    }
}
