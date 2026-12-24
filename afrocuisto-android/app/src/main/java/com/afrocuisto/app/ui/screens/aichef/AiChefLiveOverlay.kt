package com.afrocuisto.app.ui.screens.aichef

import com.afrocuisto.app.ui.components.AfroSheet
import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.graphics.RuntimeShader
import android.os.Build
import android.util.Log
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.RequiresApi
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import com.afrocuisto.app.R
import com.afrocuisto.app.data.model.AiChefRecipeResult
import com.afrocuisto.app.data.repository.AiChefRepository
import com.afrocuisto.app.ui.components.AfroHapticKind
import com.afrocuisto.app.ui.components.AfroSpatialEasing
import com.afrocuisto.app.ui.components.afroSpringClickable
import com.afrocuisto.app.ui.components.rememberAfroHaptics
import com.afrocuisto.app.ui.i18n.tr

import kotlin.math.sin

private val LiveText = Color(0xFFE8EAED)
private val LiveMuted = Color(0xFF9AA0A6)
private val LiveButton = Color(0xFF2B2C2F)
private val LiveSheet = Color(0xFF1E1F20)
private val LiveEnd = Color(0xFFDC362E)
private val LiveEmphasized = CubicBezierEasing(0.2f, 0f, 0f, 1f)

private val LIVE_VOICE_SUGGESTIONS = listOf(
    "J'ai du poulet, des tomates et des oignons",
    "Comment réussir un Poulet Yassa ?",
    "Une recette rapide en 15 minutes",
    "Gombo frais et poisson fumé",
    "Une boisson bissap bien fraîche"
)

private val LIVE_CAMERA_SUGGESTIONS = listOf(
    "Que vois-tu ?",
    "Que cuisiner avec ça ?",
    "Est-ce assez cuit ?"
)

/**
 * Light rising from the bottom edge. Its height follows the voice, its hue the conversation:
 * blue while listening, brighter while speaking, violet waves crossing it while thinking.
 * Output is premultiplied and transparent above the light, so it also sits over the camera.
 */
private const val LIVE_GLOW_AGSL = """
uniform float2 iResolution;
uniform float iTime;
uniform float iAudio;
uniform float iEnergy;
uniform float iSpeaking;
uniform float iThinking;
uniform float iIntro;

half4 main(float2 p) {
    float x = p.x / iResolution.x;
    float up = 1.0 - p.y / iResolution.y;
    float t = iTime;

    float bell = 0.72 + 0.28 * sin(3.14159 * x);
    float swell = 0.5 + 0.9 * iAudio + 0.25 * iThinking;
    float wave = 0.016 * sin(x * 4.1 + t * 1.15) + 0.011 * sin(x * 7.3 - t * 1.6 + 1.2)
               + 0.006 * sin(x * 12.7 + t * 2.3);
    float burst = 0.34 * iIntro * (1.0 - iIntro) * 4.0;
    float crest = (0.045 + 0.150 * iAudio * bell + 0.030 * iSpeaking) * iEnergy + wave * swell + burst;
    float d = up - crest;

    float above = max(d, 0.0);
    float below = max(-d, 0.0);
    float reach = 1.0 / (0.55 + 0.55 * iEnergy + 0.35 * iAudio);
    float halo = exp(-above * 9.0 * reach);
    float body = exp(-above * 17.0 * reach);
    float rim  = exp(-above * 38.0) * exp(-below * 13.0);

    float3 deep  = float3(0.05, 0.20, 0.72);
    float3 blue  = float3(0.20, 0.47, 0.98);
    float3 sky   = float3(0.56, 0.80, 1.00);
    float3 iris  = float3(0.52, 0.38, 0.96);
    float drift  = 0.5 + 0.5 * sin(x * 3.0 - t * 1.4);
    float violet = clamp(0.16 * drift + iThinking * (0.35 + 0.55 * drift), 0.0, 1.0);

    float3 col = mix(deep, iris * 0.75, violet) * halo * 0.42;
    col += mix(blue, iris, violet) * body * 0.62;
    col += sky * rim * (0.30 + 0.45 * iAudio + 0.12 * iSpeaking);
    // Darker towards the very bottom keeps the controls readable.
    col *= mix(1.0, 0.72, smoothstep(0.0, 0.16, below));
    col *= clamp(iEnergy, 0.0, 1.15) * smoothstep(0.0, 0.25, iIntro);

    // Tiny noise hides banding on the long dark gradient.
    float n = fract(sin(dot(p, float2(12.9898, 78.233))) * 43758.5453) - 0.5;
    col = clamp(col + n / 170.0 * halo, 0.0, 1.0);
    float a = clamp(max(col.r, max(col.g, col.b)), 0.0, 1.0);
    return half4(half3(col), a);
}
"""

@Composable
fun AiChefLiveOverlay(
    repository: AiChefRepository,
    onNavigateToRecipeDetail: (String) -> Unit,
    onClose: () -> Unit,
    startWithCamera: Boolean = false
) {
    val context = LocalContext.current
    val view = LocalView.current
    val haptics = rememberAfroHaptics()
    val scope = rememberCoroutineScope()
    val controller = remember(repository) { AiChefLiveController(context, repository, scope) }
    val ui by controller.uiState.collectAsState()
    var useFrontCamera by remember { mutableStateOf(false) }

    val cameraPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) controller.setCameraOn(true)
    }
    fun openCamera() {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            controller.setCameraOn(true)
        } else {
            cameraPermission.launch(Manifest.permission.CAMERA)
        }
    }

    // "Film my fridge" opens the camera as soon as the session is ready, once.
    var pendingCamera by remember { mutableStateOf(startWithCamera) }
    LaunchedEffect(ui.isRealtimeWebSocketConnected) {
        if (pendingCamera && ui.isRealtimeWebSocketConnected) {
            pendingCamera = false
            openCamera()
        }
    }

    val micPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        controller.onPermissionResult(it)
    }

    BackHandler(onBack = onClose)

    DisposableEffect(view) {
        val window = (view.context as? Activity)?.window
        val insets = window?.let { WindowCompat.getInsetsController(it, view) }
        val lightStatus = insets?.isAppearanceLightStatusBars
        val lightNav = insets?.isAppearanceLightNavigationBars
        val keepOn = view.keepScreenOn
        view.keepScreenOn = true
        window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        insets?.isAppearanceLightStatusBars = false
        insets?.isAppearanceLightNavigationBars = false
        onDispose {
            controller.release()
            view.keepScreenOn = keepOn
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            if (lightStatus != null) insets.isAppearanceLightStatusBars = lightStatus
            if (lightNav != null) insets.isAppearanceLightNavigationBars = lightNav
        }
    }

    LaunchedEffect(Unit) {
        controller.startSession()
        if (!ui.hasMicPermission) micPermission.launch(Manifest.permission.RECORD_AUDIO)
    }

    // All motion values are State objects read only while drawing.
    val clock = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        val start = withFrameNanos { it }
        while (true) withFrameNanos { clock.floatValue = (it - start) / 1_000_000_000f }
    }
    val intro = remember { Animatable(0f) }
    LaunchedEffect(Unit) { intro.animateTo(1f, tween(1400, easing = LiveEmphasized)) }

    val quiet = ui.isMuted && ui.state == GeminiLiveState.LISTENING
    val audio = animateFloatAsState(
        targetValue = when (ui.state) {
            GeminiLiveState.PAUSED -> 0f
            GeminiLiveState.CONNECTING -> 0.10f
            GeminiLiveState.THINKING -> 0.28f
            GeminiLiveState.LISTENING -> if (quiet) 0f else ui.audioLevel
            GeminiLiveState.SPEAKING -> ui.audioLevel
        },
        animationSpec = spring(dampingRatio = 0.82f, stiffness = 260f),
        label = "liveAudio"
    )
    val energy = animateFloatAsState(
        targetValue = when {
            ui.state == GeminiLiveState.PAUSED || quiet -> 0.34f
            ui.state == GeminiLiveState.CONNECTING -> 0.70f
            ui.state == GeminiLiveState.SPEAKING -> 1.12f
            else -> 0.95f
        },
        animationSpec = tween(620, easing = LiveEmphasized),
        label = "liveEnergy"
    )
    val speaking = animateFloatAsState(
        if (ui.state == GeminiLiveState.SPEAKING) 1f else 0f, tween(500, easing = LiveEmphasized), label = "liveSpeaking"
    )
    val thinking = animateFloatAsState(
        if (ui.state == GeminiLiveState.THINKING || ui.state == GeminiLiveState.CONNECTING) 1f else 0f,
        tween(500, easing = LiveEmphasized), label = "liveThinking"
    )

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        AnimatedVisibility(
            visible = ui.isCameraOn,
            enter = fadeIn(tween(420)),
            exit = fadeOut(tween(260)),
            modifier = Modifier.fillMaxSize()
        ) {
            Box {
                LiveCameraPreview(
                    useFrontCamera = useFrontCamera,
                    onFrame = controller::sendCameraFrame,
                    onError = { controller.setCameraOn(false) },
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    Modifier.fillMaxSize().background(
                        Brush.verticalGradient(
                            0f to Color.Black.copy(alpha = 0.55f),
                            0.18f to Color.Transparent,
                            0.52f to Color.Transparent,
                            1f to Color.Black.copy(alpha = 0.78f)
                        )
                    )
                )
            }
        }

        LiveGlow(
            time = { clock.floatValue }, audio = { audio.value }, energy = { energy.value },
            speaking = { speaking.value }, thinking = { thinking.value }, intro = { intro.value }
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .graphicsLayer { alpha = ((intro.value - 0.25f) / 0.6f).coerceIn(0f, 1f) },
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            LiveTopBar(
                captionsOn = ui.showCaptions,
                onVoice = {
                    haptics.selectionTick()
                    controller.openVoiceSheet()
                },
                onCaptions = {
                    haptics.selectionTick()
                    controller.toggleCaptions()
                }
            )

            // Tapping the stage interrupts the answer, resumes, or offers ideas.
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clickable(remember { MutableInteractionSource() }, indication = null) {
                        when (ui.state) {
                            GeminiLiveState.SPEAKING -> {
                                haptics.heavyAction()
                                controller.interruptAndListen()
                            }
                            GeminiLiveState.PAUSED -> {
                                haptics.heavyAction()
                                controller.togglePause()
                            }
                            GeminiLiveState.LISTENING -> {
                                haptics.selectionTick()
                                when {
                                    !ui.hasMicPermission -> micPermission.launch(Manifest.permission.RECORD_AUDIO)
                                    ui.isMuted -> controller.toggleMute()
                                    else -> controller.toggleQuickPrompts()
                                }
                            }
                            else -> Unit
                        }
                    }
                    .padding(horizontal = 28.dp),
                contentAlignment = if (ui.isCameraOn) Alignment.BottomCenter else Alignment.Center
            ) {
                LiveCaptions(ui)
                androidx.compose.animation.AnimatedVisibility(
                    visible = ui.isCameraOn,
                    enter = fadeIn(tween(240)),
                    exit = fadeOut(tween(160)),
                    modifier = Modifier.align(Alignment.TopEnd)
                ) {
                    LiveRoundButton(
                        R.drawable.ic_solar_camera_rotate_linear,
                        tr("Changer de caméra", "Switch camera", "Cambiar cámara")
                    ) {
                        haptics.selectionTick()
                        useFrontCamera = !useFrontCamera
                    }
                }
            }

            AnimatedVisibility(
                visible = ui.activeRecipe != null,
                enter = fadeIn(tween(260)) + slideInVertically(tween(420, easing = AfroSpatialEasing)) { it / 2 },
                exit = fadeOut(tween(180)) + slideOutVertically(tween(220)) { it / 2 }
            ) {
                ui.activeRecipe?.let { recipe ->
                    LiveRecipeCard(recipe) {
                        haptics.cardPress()
                        onClose()
                        onNavigateToRecipeDetail(recipe.id)
                    }
                }
            }

            AnimatedVisibility(
                visible = ui.showQuickPrompts ||
                    (!ui.hasMicPermission && ui.state == GeminiLiveState.LISTENING) ||
                    (!ui.speechAvailable && !ui.isRealtimeWebSocketConnected),
                enter = fadeIn(tween(220)) + slideInVertically(tween(320, easing = AfroSpatialEasing)) { it / 3 },
                exit = fadeOut(tween(160)) + slideOutVertically(tween(200)) { it / 3 }
            ) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth().padding(bottom = 20.dp)
                ) {
                    items(if (ui.isCameraOn) LIVE_CAMERA_SUGGESTIONS else LIVE_VOICE_SUGGESTIONS) { prompt ->
                        Text(
                            prompt, color = LiveText, fontSize = 14.sp,
                            modifier = Modifier
                                .afroSpringClickable(pressedScale = 0.95f) { controller.submitVoicePrompt(prompt) }
                                .clip(CircleShape)
                                .background(LiveButton.copy(alpha = 0.88f))
                                .padding(horizontal = 16.dp, vertical = 11.dp)
                        )
                    }
                }
            }

            LiveDock(
                ui = ui,
                intro = { intro.value },
                onCamera = {
                    haptics.toggleSwitch(!ui.isCameraOn)
                    if (ui.isCameraOn) controller.setCameraOn(false) else openCamera()
                },
                onPause = {
                    haptics.toggleSwitch(!ui.isPaused)
                    controller.togglePause()
                },
                onMic = {
                    if (!ui.hasMicPermission) {
                        haptics.selectionTick()
                        micPermission.launch(Manifest.permission.RECORD_AUDIO)
                    } else {
                        haptics.toggleSwitch(ui.isMuted)
                        controller.toggleMute()
                    }
                },
                onEnd = {
                    haptics.heavyAction()
                    onClose()
                }
            )
        }
    }

    if (ui.showVoiceSheet) {
        LiveVoiceSheet(
            selected = ui.selectedVoice,
            onSelect = {
                haptics.selectionTick()
                controller.selectAndPreviewVoice(it)
            },
            onDismiss = controller::dismissVoiceSheet
        )
    }
}

// ---------------------------------------------------------------------------------------------
// Light
// ---------------------------------------------------------------------------------------------

@Composable
private fun LiveGlow(
    time: () -> Float, audio: () -> Float, energy: () -> Float,
    speaking: () -> Float, thinking: () -> Float, intro: () -> Float
) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        val shader = remember {
            runCatching { RuntimeShader(LIVE_GLOW_AGSL) }
                .onFailure { Log.e("AiChefLive", "AGSL compile error", it) }
                .getOrNull()
        }
        if (shader != null) {
            LiveGlowShader(shader, time, audio, energy, speaking, thinking, intro)
            return
        }
    }
    LiveGlowFallback(time, audio, energy, intro)
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
@Composable
private fun LiveGlowShader(
    shader: RuntimeShader,
    time: () -> Float, audio: () -> Float, energy: () -> Float,
    speaking: () -> Float, thinking: () -> Float, intro: () -> Float
) {
    val brush = remember(shader) { ShaderBrush(shader) }
    Canvas(Modifier.fillMaxSize()) {
        shader.setFloatUniform("iResolution", size.width, size.height)
        shader.setFloatUniform("iTime", time())
        shader.setFloatUniform("iAudio", audio().coerceIn(0f, 1f))
        shader.setFloatUniform("iEnergy", energy())
        shader.setFloatUniform("iSpeaking", speaking())
        shader.setFloatUniform("iThinking", thinking())
        shader.setFloatUniform("iIntro", intro())
        drawRect(brush)
    }
}

@Composable
private fun LiveGlowFallback(time: () -> Float, audio: () -> Float, energy: () -> Float, intro: () -> Float) {
    Canvas(Modifier.fillMaxSize()) {
        val e = energy().coerceIn(0f, 1f) * intro()
        val top = 1f - (0.24f + 0.22f * audio() + 0.012f * sin(time() * 1.6f)) * (0.5f + 0.5f * e)
        drawRect(
            Brush.verticalGradient(
                top to Color.Transparent,
                (top + 1f) / 2f to Color(0xFF1A56D6).copy(alpha = 0.5f * e),
                1f to Color(0xFF7CB8FF).copy(alpha = 0.85f * e)
            )
        )
    }
}

// ---------------------------------------------------------------------------------------------
// Chrome
// ---------------------------------------------------------------------------------------------

@Composable
private fun LiveTopBar(captionsOn: Boolean, onVoice: () -> Unit, onCaptions: () -> Unit) {
    Box(Modifier.fillMaxWidth().height(64.dp).padding(horizontal = 12.dp)) {
        LiveIcon(
            R.drawable.ic_solar_user_speak_linear, tr("Choisir la voix", "Choose voice", "Elegir voz"),
            active = false, onClick = onVoice, modifier = Modifier.align(Alignment.CenterStart)
        )
        Row(
            Modifier.align(Alignment.Center),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                painterResource(R.drawable.ic_solar_soundwave_linear), null,
                tint = LiveText, modifier = Modifier.size(22.dp)
            )
            Text("Live", color = LiveText, fontSize = 18.sp, fontWeight = FontWeight.Medium)
        }
        LiveIcon(
            R.drawable.ic_solar_subtitles_linear,
            if (captionsOn) tr("Masquer les sous-titres", "Hide captions", "Ocultar subtítulos")
            else tr("Afficher les sous-titres", "Show captions", "Mostrar subtítulos"),
            active = captionsOn, onClick = onCaptions, modifier = Modifier.align(Alignment.CenterEnd)
        )
    }
}

@Composable
private fun LiveIcon(
    iconRes: Int, description: String, active: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier
) {
    val bg by animateColorAsState(if (active) Color.White.copy(alpha = 0.16f) else Color.Transparent, tween(200), label = "liveIconBg")
    Box(
        modifier = modifier
            .size(48.dp)
            .afroSpringClickable(pressedScale = 0.88f, haptic = AfroHapticKind.NONE, onClick = onClick)
            .padding(3.dp)
            .clip(CircleShape)
            .background(bg),
        contentAlignment = Alignment.Center
    ) {
        Icon(painterResource(iconRes), description, tint = LiveText, modifier = Modifier.size(23.dp))
    }
}

@Composable
private fun LiveRoundButton(iconRes: Int, description: String, onClick: () -> Unit) {
    Box(
        Modifier
            .size(48.dp)
            .afroSpringClickable(pressedScale = 0.88f, haptic = AfroHapticKind.NONE, onClick = onClick)
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.45f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(painterResource(iconRes), description, tint = LiveText, modifier = Modifier.size(23.dp))
    }
}

/** Cuts the running transcript into short passages and returns the start of the one being spoken. */
private fun captionPassage(text: String, spoken: Int): IntRange {
    var start = 0
    var i = 0
    while (i < text.length) {
        val length = i - start + 1
        val sentenceEnd = text[i] in ".!?…" && (i + 1 == text.length || text[i + 1].isWhitespace()) && length > 24
        val tooLong = length > 130 && text[i].isWhitespace()
        if ((sentenceEnd || tooLong) && i + 1 < text.length) {
            if (spoken <= i) return start..i
            start = i + 1
        }
        i++
    }
    return start..text.lastIndex
}

@Composable
private fun LiveCaptions(ui: GeminiLiveUiState) {
    val status = when {
        ui.state == GeminiLiveState.PAUSED ->
            tr("En pause. Touchez pour reprendre.", "Paused. Tap to resume.", "En pausa. Toca para continuar.")
        ui.state == GeminiLiveState.CONNECTING -> tr("Connexion…", "Connecting…", "Conectando…")
        ui.state == GeminiLiveState.LISTENING && !ui.hasMicPermission ->
            tr("Touchez pour autoriser le micro", "Tap to allow the microphone", "Toca para permitir el micrófono")
        ui.state == GeminiLiveState.LISTENING && ui.isMuted -> tr("Micro coupé", "Microphone off", "Micrófono apagado")
        else -> null
    }
    // key = what is on screen; the text itself may grow without restarting the transition.
    data class Caption(val key: String, val text: String, val spoken: Int, val quiet: Boolean)

    val listening = tr("Je vous écoute", "I'm listening", "Te escucho")
    val caption = when {
        status != null -> Caption("status:$status", status, status.length, true)
        !ui.showCaptions -> Caption("none", "", 0, true)
        ui.state == GeminiLiveState.SPEAKING && ui.aiResponseText.isNotBlank() -> {
            val spoken = ui.aiSpokenCharIndex.coerceIn(0, ui.aiResponseText.length)
            val range = captionPassage(ui.aiResponseText, spoken)
            val passage = ui.aiResponseText.substring(range).trimStart()
            val skipped = ui.aiResponseText.substring(range).length - passage.length
            Caption("ai:${range.first}", passage, (spoken - range.first - skipped).coerceIn(0, passage.length), false)
        }
        ui.state == GeminiLiveState.SPEAKING -> Caption("none", "", 0, true)
        ui.userTranscript.isNotBlank() -> Caption("user", ui.userTranscript.takeLast(180), Int.MAX_VALUE, false)
        else -> Caption("idle", listening, listening.length, true)
    }
    AnimatedContent(
        targetState = caption,
        contentKey = { it.key },
        transitionSpec = {
            (fadeIn(tween(320, delayMillis = 60)) + slideInVertically(tween(420, easing = AfroSpatialEasing)) { it / 6 }) togetherWith
                (fadeOut(tween(200)) + slideOutVertically(tween(260)) { -it / 6 })
        },
        label = "liveCaption"
    ) { shown ->
        val spoken = shown.spoken.coerceAtMost(shown.text.length)
        Text(
            text = buildAnnotatedString {
                append(shown.text.substring(0, spoken))
                withStyle(SpanStyle(color = LiveText.copy(alpha = 0.42f))) { append(shown.text.substring(spoken)) }
            },
            color = if (shown.quiet) LiveText.copy(alpha = 0.72f) else Color.White,
            fontSize = if (shown.quiet) 20.sp else 26.sp,
            lineHeight = if (shown.quiet) 28.sp else 36.sp,
            letterSpacing = (-0.2).sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp)
        )
    }
}

@Composable
private fun LiveDock(
    ui: GeminiLiveUiState,
    intro: () -> Float,
    onCamera: () -> Unit,
    onPause: () -> Unit,
    onMic: () -> Unit,
    onEnd: () -> Unit
) {
    Row(
        modifier = Modifier.padding(bottom = 22.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        LiveDockButton(
            index = 0, intro = intro, active = ui.isCameraOn, enabled = ui.isRealtimeWebSocketConnected && !ui.isPaused,
            description = if (ui.isCameraOn) tr("Couper la caméra", "Turn camera off", "Apagar cámara")
            else tr("Activer la caméra", "Turn camera on", "Encender cámara"),
            onClick = onCamera
        ) { tint ->
            Icon(
                painterResource(
                    if (ui.isCameraOn) R.drawable.ic_solar_videocamera_record_bold
                    else R.drawable.ic_solar_videocamera_record_linear
                ),
                null, tint = tint, modifier = Modifier.size(26.dp)
            )
        }
        LiveDockButton(
            index = 1, intro = intro, active = ui.isPaused, enabled = ui.state != GeminiLiveState.CONNECTING,
            description = if (ui.isPaused) tr("Reprendre", "Resume", "Continuar") else tr("Mettre en pause", "Pause", "Pausar"),
            onClick = onPause
        ) { tint ->
            AnimatedContent(
                ui.isPaused, transitionSpec = { fadeIn(tween(160)) togetherWith fadeOut(tween(100)) }, label = "pauseIcon"
            ) { paused ->
                Icon(
                    painterResource(if (paused) R.drawable.ic_solar_play_bold else R.drawable.ic_solar_pause_bold),
                    null, tint = tint, modifier = Modifier.size(24.dp)
                )
            }
        }
        val micOff = ui.isMuted || !ui.hasMicPermission
        LiveDockButton(
            index = 2, intro = intro, active = micOff, enabled = !ui.isPaused,
            description = if (micOff) tr("Activer le micro", "Unmute", "Activar micrófono")
            else tr("Couper le micro", "Mute", "Silenciar"),
            onClick = onMic
        ) { tint -> LiveMicIcon(off = micOff, tint = tint) }
        LiveDockButton(
            index = 3, intro = intro, active = false, enabled = true, container = LiveEnd,
            description = tr("Terminer", "End", "Terminar"), onClick = onEnd
        ) {
            Icon(painterResource(R.drawable.ic_solar_close_linear), null, tint = Color.White, modifier = Modifier.size(28.dp))
        }
    }
}

/** A round button that tightens into a rounded square and inverts when its toggle is on. */
@Composable
private fun LiveDockButton(
    index: Int,
    intro: () -> Float,
    active: Boolean,
    enabled: Boolean,
    description: String,
    onClick: () -> Unit,
    container: Color = LiveButton,
    icon: @Composable (Color) -> Unit
) {
    val corner by animateDpAsState(if (active) 20.dp else 32.dp, spring(dampingRatio = 0.7f, stiffness = 500f), label = "dockCorner")
    val bg by animateColorAsState(if (active) LiveText else container.copy(alpha = if (container == LiveEnd) 1f else 0.9f), tween(220), label = "dockBg")
    val tint by animateColorAsState(if (active) Color(0xFF131314) else LiveText, tween(220), label = "dockTint")
    val dim by animateFloatAsState(if (enabled) 1f else 0.45f, tween(260), label = "dockDim")
    Box(
        modifier = Modifier
            .graphicsLayer {
                val p = LiveEmphasized.transform(((intro() - 0.35f - 0.08f * index) / 0.4f).coerceIn(0f, 1f))
                alpha = p * dim
                translationY = (1f - p) * 44.dp.toPx()
            }
            .size(64.dp)
            .afroSpringClickable(enabled = enabled, pressedScale = 0.9f, haptic = AfroHapticKind.NONE, onClick = onClick)
            .clip(RoundedCornerShape(corner))
            .background(bg)
            .semanticsLabel(description),
        contentAlignment = Alignment.Center
    ) { icon(tint) }
}

private fun Modifier.semanticsLabel(label: String): Modifier =
    this.then(Modifier.semantics { contentDescription = label })

/** Microphone whose slash draws itself when the mic goes off. */
@Composable
private fun LiveMicIcon(off: Boolean, tint: Color) {
    val slash = animateFloatAsState(if (off) 1f else 0f, tween(260, easing = LiveEmphasized), label = "micSlash")
    Box(Modifier.size(26.dp)) {
        Icon(
            painterResource(R.drawable.ic_solar_microphone_linear),
            null, tint = tint, modifier = Modifier.fillMaxSize()
        )
        Canvas(Modifier.fillMaxSize()) {
            val p = slash.value
            if (p <= 0f) return@Canvas
            val from = Offset(size.width * 0.12f, size.height * 0.10f)
            val to = Offset(size.width * 0.88f, size.height * 0.90f)
            val end = Offset(from.x + (to.x - from.x) * p, from.y + (to.y - from.y) * p)
            drawLine(tint, from, end, strokeWidth = 2.2.dp.toPx(), cap = StrokeCap.Round)
        }
    }
}

@Composable
private fun LiveRecipeCard(recipe: AiChefRecipeResult, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .padding(start = 20.dp, end = 20.dp, bottom = 20.dp)
            .fillMaxWidth()
            .afroSpringClickable(pressedScale = 0.97f, haptic = AfroHapticKind.NONE, onClick = onClick)
            .clip(RoundedCornerShape(24.dp))
            .background(LiveSheet.copy(alpha = 0.92f))
            .padding(horizontal = 18.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                recipe.dishName, color = LiveText, fontSize = 16.sp, fontWeight = FontWeight.Medium,
                maxLines = 1, overflow = TextOverflow.Ellipsis
            )
            Text(
                listOf(recipe.region, recipe.totalTime).filter { it.isNotBlank() }.joinToString(" · "),
                color = LiveMuted, fontSize = 14.sp
            )
        }
        Spacer(Modifier.width(10.dp))
        Icon(
            painterResource(R.drawable.ic_solar_alt_arrow_right_linear), tr("Voir la recette", "View recipe", "Ver la receta"),
            tint = LiveText, modifier = Modifier.size(20.dp)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LiveVoiceSheet(
    selected: GeminiLiveVoiceProfile,
    onSelect: (GeminiLiveVoiceProfile) -> Unit,
    onDismiss: () -> Unit
) {
    AfroSheet(
        tabletScroll = true,
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = LiveSheet,
        contentColor = LiveText,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 12.dp).padding(bottom = 16.dp)) {
            Text(
                tr("Voix du chef", "Chef's voice", "Voz del chef"),
                color = LiveText, fontSize = 20.sp, fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(start = 16.dp, bottom = 12.dp)
            )
            GeminiVoiceCatalog.voices.forEach { voice ->
                val isSelected = voice.id == selected.id
                val bg by animateColorAsState(
                    if (isSelected) Color(0xFF004A77) else Color.Transparent, tween(200), label = "voiceRow"
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(bg)
                        .clickable { onSelect(voice) }
                        .padding(horizontal = 16.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(voice.displayName, color = LiveText, fontSize = 16.sp, fontWeight = FontWeight.Medium)
                        Text(voice.tagline, color = if (isSelected) Color(0xFFC2E7FF) else LiveMuted, fontSize = 14.sp)
                    }
                    if (isSelected) {
                        Icon(
                            painterResource(R.drawable.ic_solar_check_linear), tr("Sélectionnée", "Selected", "Seleccionada"),
                            tint = Color(0xFFC2E7FF), modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }
    }
}
