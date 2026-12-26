package com.afrocuisto.app.ui.screens.recipe

import com.afrocuisto.app.ui.components.RatingStar
import com.afrocuisto.app.ui.theme.StarGold
import com.afrocuisto.app.ui.theme.isAfroDarkTheme
import androidx.compose.ui.graphics.lerp
import com.afrocuisto.app.ui.theme.md_theme_dark_outline
import com.afrocuisto.app.ui.theme.md_theme_dark_surfaceVariant
import com.afrocuisto.app.ui.theme.md_theme_dark_surface
import com.afrocuisto.app.ui.theme.AfroCrimson
import com.afrocuisto.app.ui.theme.afroReadableAccent

import com.afrocuisto.app.ui.components.AutoFitButtonText

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.view.ViewGroup
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.MediaController
import android.widget.VideoView
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.delay
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.core.graphics.ColorUtils
import androidx.core.graphics.drawable.toBitmap
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.afrocuisto.app.ui.screens.home.HOME_CATEGORIES
import com.afrocuisto.app.ui.screens.home.categoryMatchesRecipe
import java.util.Locale
import androidx.compose.ui.viewinterop.AndroidView
import coil.compose.AsyncImage
import com.afrocuisto.app.R
import com.afrocuisto.app.data.model.Recipe
import com.afrocuisto.app.ui.components.AfroHapticKind
import com.afrocuisto.app.ui.components.RecipeImageOrSkeleton
import com.afrocuisto.app.ui.components.afroSpringClickable
import com.afrocuisto.app.ui.components.rememberAfroHaptics
import com.afrocuisto.app.ui.components.rememberKeyboardDismisser
import com.afrocuisto.app.ui.components.rememberSmoothFlingBehavior
import com.afrocuisto.app.ui.i18n.tr
import com.afrocuisto.app.ui.theme.AfroOrange
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.security.MessageDigest

private val ExtraEmerald: Color get() = AfroCrimson

@Composable
fun RecipeHeroVideoSlide(
    recipe: Recipe,
    isPlaying: Boolean,
    onPlayingChange: (Boolean) -> Unit,
    bottomControlsPadding: Dp = 38.dp,
    modifier: Modifier = Modifier
) {
    val rawUrl = recipe.videoUrl?.trim().orEmpty()
    val hasVideo = rawUrl.isNotBlank()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        if (isPlaying && hasVideo) {
            val youtubeId = remember(rawUrl) { extractYouTubeVideoId(rawUrl) }
            if (youtubeId != null) {
                InAppYouTubePlayer(
                    videoId = youtubeId,
                    onClose = { onPlayingChange(false) },
                    bottomControlsPadding = bottomControlsPadding,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Box(modifier = Modifier.fillMaxSize()) {
                    InAppNativeVideoPlayer(
                        videoUrl = rawUrl,
                        modifier = Modifier.fillMaxSize()
                    )
                    Surface(
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.72f),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 16.dp, bottom = bottomControlsPadding)
                            .clickable { onPlayingChange(false) }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Fermer la vidéo",
                                tint = Color.White,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = tr("Fermer", "Close", "Cerrar"),
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                }
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(if (hasVideo) Modifier.clickable { onPlayingChange(true) } else Modifier)
            ) {
                RecipeImageOrSkeleton(
                    model = recipe.image,
                    contentDescription = recipe.name,
                    contentScale = ContentScale.Crop,
                    iconSize = 44.dp,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Black.copy(alpha = 0.35f),
                                    Color.Black.copy(alpha = 0.72f)
                                )
                            )
                        )
                )

                Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Surface(
                        shape = CircleShape,
                        color = if (hasVideo) AfroOrange else Color.White.copy(alpha = 0.24f),
                        modifier = Modifier.size(62.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.PlayArrow,
                                contentDescription = "Lire la vidéo",
                                tint = Color.White,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = if (hasVideo) {
                            tr("Lancer la vidéo de cuisson", "Play cooking video", "Reproducir video de cocina")
                        } else {
                            tr("Vidéo bientôt disponible", "Video coming soon", "Video disponible pronto")
                        },
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White
                    )
                }
            }
        }
    }
}

@Composable
fun RecipeCookingVideoSection(
    recipe: Recipe,
    isDark: Boolean
) {
    val colorScheme = MaterialTheme.colorScheme
    val ink = if (isDark) colorScheme.onSurface else Color(0xFF1E1E2D)
    val muted = if (isDark) colorScheme.onSurfaceVariant else Color(0xFF64748B)
    val cardBg = if (isDark) colorScheme.surfaceVariant else Color(0xFFF8FAFC)
    val borderColor = if (isDark) colorScheme.outline else Color(0xFFE2E8F0)

    val rawUrl = recipe.videoUrl?.trim().orEmpty()
    val hasVideo = rawUrl.isNotBlank()
    var isPlaying by remember(recipe.id) { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            Text(
                text = tr("Vidéo de cuisson", "Cooking video", "Video de cocina"),
                fontSize = 18.sp,
                fontWeight = FontWeight.ExtraBold,
                color = ink
            )
            Text(
                text = tr("Préparation pas à pas en images", "Step-by-step preparation in video", "Preparación paso a paso en video"),
                fontSize = 12.sp,
                color = muted
            )
        }

        Spacer(Modifier.height(12.dp))

        Surface(
            shape = RoundedCornerShape(28.dp),
            color = cardBg,
            border = BorderStroke(1.dp, borderColor),
            modifier = Modifier.fillMaxWidth()
        ) {
            AnimatedContent(
                targetState = isPlaying && hasVideo,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "recipeVideoPlayerState"
            ) { playing ->
                if (playing) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp)
                            .clip(RoundedCornerShape(28.dp))
                            .background(Color.Black)
                    ) {
                        val youtubeId = remember(rawUrl) { extractYouTubeVideoId(rawUrl) }
                        if (youtubeId != null) {
                            InAppYouTubePlayer(
                                videoId = youtubeId,
                                onClose = { isPlaying = false },
                                bottomControlsPadding = 14.dp,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            InAppNativeVideoPlayer(
                                videoUrl = rawUrl,
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        Surface(
                            shape = CircleShape,
                            color = Color.Black.copy(alpha = 0.65f),
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(10.dp)
                                .clickable { isPlaying = false }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Fermer la vidéo",
                                    tint = Color.White,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "Fermer",
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(190.dp)
                            .clip(RoundedCornerShape(28.dp))
                            .then(
                                if (hasVideo) Modifier.clickable { isPlaying = true }
                                else Modifier
                            )
                    ) {
                        RecipeImageOrSkeleton(
                            model = recipe.image,
                            contentDescription = recipe.name,
                            contentScale = ContentScale.Crop,
                            iconSize = 36.dp,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            Color.Black.copy(alpha = 0.2f),
                                            Color.Black.copy(alpha = 0.72f)
                                        )
                                    )
                                )
                        )

                        Column(
                            modifier = Modifier.align(Alignment.Center),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = if (hasVideo) AfroOrange else Color.White.copy(alpha = 0.24f),
                                modifier = Modifier.size(56.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.PlayArrow,
                                        contentDescription = "Lire la vidéo",
                                        tint = Color.White,
                                        modifier = Modifier.size(30.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = if (hasVideo) {
                                    tr("Lancer la vidéo de cuisson", "Play cooking video", "Reproducir video de cocina")
                                } else {
                                    tr("Vidéo bientôt disponible", "Video coming soon", "Video disponible pronto")
                                },
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                            Text(
                                text = "${tr("Cuisson", "Cook time", "Cocción")} : ${recipe.cookTime}",
                                fontSize = 12.5.sp,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun InAppYouTubePlayer(
    videoId: String,
    onClose: () -> Unit,
    bottomControlsPadding: Dp = 38.dp,
    modifier: Modifier = Modifier
) {
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var isReady by remember(videoId) { mutableStateOf(false) }
    var isPlaying by remember(videoId) { mutableStateOf(true) }
    var isMuted by remember(videoId) { mutableStateOf(false) }
    var currentSec by remember(videoId) { mutableStateOf(0f) }
    var durationSec by remember(videoId) { mutableStateOf(0f) }
    var showControls by remember(videoId) { mutableStateOf(true) }

    LaunchedEffect(showControls, isPlaying, isReady) {
        if (showControls && isPlaying && isReady) {
            delay(3000L)
            showControls = false
        }
    }

    val embedHtml = remember(videoId) {
        """
        <!DOCTYPE html>
        <html>
        <head>
          <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no">
          <style>
            html, body { margin: 0; padding: 0; width: 100%; height: 100%; background: #000; overflow: hidden; }
            #player-wrap { position: relative; width: 100%; height: 100%; overflow: hidden; }
            #player, iframe { width: 100%; height: 100%; border: 0; pointer-events: none; }
          </style>
        </head>
        <body>
          <div id="player-wrap"><div id="player"></div></div>
          <script src="https://www.youtube.com/iframe_api"></script>
          <script>
            var ytPlayer = null;
            var progressTimer = null;
            function onYouTubeIframeAPIReady() {
              ytPlayer = new YT.Player('player', {
                videoId: '$videoId',
                playerVars: {
                  autoplay: 1,
                  controls: 0,
                  disablekb: 1,
                  fs: 0,
                  iv_load_policy: 3,
                  modestbranding: 1,
                  playsinline: 1,
                  rel: 0,
                  showinfo: 0,
                  origin: 'https://afrocuisto.app'
                },
                events: {
                  onReady: function(e) {
                    if (window.AfroBridge) window.AfroBridge.onReady();
                    e.target.playVideo();
                    if (progressTimer) clearInterval(progressTimer);
                    progressTimer = setInterval(function() {
                      if (ytPlayer && ytPlayer.getCurrentTime && ytPlayer.getDuration) {
                        var cur = ytPlayer.getCurrentTime() || 0;
                        var dur = ytPlayer.getDuration() || 0;
                        if (window.AfroBridge) window.AfroBridge.onProgress(cur, dur);
                      }
                    }, 300);
                  },
                  onStateChange: function(e) {
                    if (window.AfroBridge) window.AfroBridge.onStateChange(e.data);
                  }
                }
              });
            }
            function togglePlayPause(shouldPlay) {
              if (!ytPlayer) return;
              if (shouldPlay) ytPlayer.playVideo(); else ytPlayer.pauseVideo();
            }
            function setMuted(mute) {
              if (!ytPlayer) return;
              if (mute) ytPlayer.mute(); else ytPlayer.unMute();
            }
            function seekToSec(sec) {
              if (!ytPlayer) return;
              ytPlayer.seekTo(sec, true);
            }
          </script>
        </body>
        </html>
        """.trimIndent()
    }

    DisposableEffect(videoId) {
        onDispose {
            webViewRef?.apply {
                stopLoading()
                loadUrl("about:blank")
                destroy()
            }
        }
    }

    BoxWithConstraints(modifier = modifier.background(Color.Black)) {
        val videoFrameHeight = (maxWidth * (9f / 16f)).coerceAtMost(maxHeight)
        val letterboxHeight = ((maxHeight - videoFrameHeight) / 2f).coerceAtLeast(0.dp)

        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                WebView(ctx).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    setBackgroundColor(android.graphics.Color.BLACK)
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.mediaPlaybackRequiresUserGesture = false
                    settings.cacheMode = WebSettings.LOAD_DEFAULT
                    addJavascriptInterface(object {
                        @JavascriptInterface
                        fun onReady() {
                            post { isReady = true }
                        }

                        @JavascriptInterface
                        fun onStateChange(state: Int) {
                            post {
                                when (state) {
                                    1 -> isPlaying = true
                                    2 -> isPlaying = false
                                    0 -> onClose()
                                }
                            }
                        }

                        @JavascriptInterface
                        fun onProgress(cur: Float, dur: Float) {
                            post {
                                currentSec = cur
                                durationSec = dur
                            }
                        }
                    }, "AfroBridge")
                    webChromeClient = WebChromeClient()
                    webViewClient = object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(
                            view: WebView?,
                            request: WebResourceRequest?
                        ): Boolean {
                            // Block any external navigation or YouTube related-video clicks
                            return true
                        }
                    }
                    loadDataWithBaseURL(
                        "https://afrocuisto.app",
                        embedHtml,
                        "text/html",
                        "utf-8",
                        null
                    )
                    webViewRef = this
                }
            }
        )

        // Opaque black letterbox masks covering YouTube's top title bar & bottom logo/shelf
        if (letterboxHeight > 0.dp) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .height(letterboxHeight + 4.dp)
                    .background(Color.Black)
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(letterboxHeight + 4.dp)
                    .background(Color.Black)
            )
        }

        // Transparent touch shield: blocks YouTube UI taps and toggles Kokot controls
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { showControls = !showControls }
        )

        if (!isReady) {
            CircularProgressIndicator(
                color = afroReadableAccent(),
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(36.dp)
            )
        }

        AnimatedVisibility(
            visible = isReady && showControls,
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(220)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color.Black.copy(alpha = 0.85f))
                        )
                    )
                    .padding(start = 14.dp, end = 14.dp, top = 20.dp, bottom = bottomControlsPadding)
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color(0xFF141824).copy(alpha = 0.88f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        IconButton(
                            onClick = {
                                val next = !isPlaying
                                isPlaying = next
                                webViewRef?.evaluateJavascript("togglePlayPause($next)", null)
                            },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = if (isPlaying) "Pause" else "Lire",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Text(
                            text = formatPlayerTime(currentSec),
                            color = Color.White,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )

                        Slider(
                            value = if (durationSec > 0f) (currentSec / durationSec).coerceIn(0f, 1f) else 0f,
                            onValueChange = { fraction ->
                                val targetSec = fraction * durationSec
                                currentSec = targetSec
                                webViewRef?.evaluateJavascript("seekToSec($targetSec)", null)
                            },
                            colors = SliderDefaults.colors(
                                thumbColor = AfroOrange,
                                activeTrackColor = AfroOrange,
                                inactiveTrackColor = Color.White.copy(alpha = 0.28f)
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(24.dp)
                        )

                        Text(
                            text = formatPlayerTime(durationSec),
                            color = Color.White.copy(alpha = 0.78f),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium
                        )

                        IconButton(
                            onClick = {
                                val nextMute = !isMuted
                                isMuted = nextMute
                                webViewRef?.evaluateJavascript("setMuted($nextMute)", null)
                            },
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(
                                imageVector = if (isMuted) Icons.Default.VolumeOff else Icons.Default.VolumeUp,
                                contentDescription = if (isMuted) "Activer le son" else "Couper le son",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        IconButton(
                            onClick = onClose,
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Fermer la vidéo",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun formatPlayerTime(seconds: Float): String {
    val total = seconds.toInt().coerceAtLeast(0)
    val mins = total / 60
    val secs = total % 60
    return "$mins:${secs.toString().padStart(2, '0')}"
}

@Composable
private fun InAppNativeVideoPlayer(
    videoUrl: String,
    modifier: Modifier = Modifier
) {
    var isBuffering by remember(videoUrl) { mutableStateOf(true) }
    var videoViewRef by remember { mutableStateOf<VideoView?>(null) }

    DisposableEffect(videoUrl) {
        onDispose {
            videoViewRef?.stopPlayback()
        }
    }

    Box(modifier = modifier) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                VideoView(ctx).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    val controller = MediaController(ctx)
                    controller.setAnchorView(this)
                    setMediaController(controller)
                    setOnPreparedListener { mp ->
                        isBuffering = false
                        mp.isLooping = false
                        start()
                    }
                    setOnErrorListener { _, _, _ ->
                        isBuffering = false
                        true
                    }
                    setVideoURI(Uri.parse(videoUrl))
                    requestFocus()
                    videoViewRef = this
                }
            }
        )
        if (isBuffering) {
            CircularProgressIndicator(
                color = afroReadableAccent(),
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(34.dp)
            )
        }
    }
}

private fun extractYouTubeVideoId(rawUrl: String): String? {
    val trimmed = rawUrl.trim()
    val lower = trimmed.lowercase()
    return when {
        lower.contains("youtube.com/watch") -> {
            Uri.parse(trimmed).getQueryParameter("v")?.takeIf { it.isNotBlank() }
        }
        lower.contains("youtu.be/") -> {
            trimmed.substringAfter("youtu.be/").substringBefore("?").substringBefore("/").trim().ifBlank { null }
        }
        lower.contains("youtube.com/shorts/") -> {
            trimmed.substringAfter("shorts/").substringBefore("?").substringBefore("/").trim().ifBlank { null }
        }
        lower.contains("youtube.com/embed/") -> {
            trimmed.substringAfter("embed/").substringBefore("?").substringBefore("/").trim().ifBlank { null }
        }
        else -> null
    }
}

private enum class ReviewSubmissionState {
    EDITABLE,
    SUCCESS,
    LOCKED
}

private fun computeRecipeVersionSignature(recipe: Recipe): String {
    val canonical = buildString {
        append(recipe.id.trim()).append('|')
        append(recipe.name.trim()).append('|')
        append(recipe.alias?.trim().orEmpty()).append('|')
        append(recipe.region.trim()).append('|')
        append(recipe.category.trim()).append('|')
        append(recipe.difficulty.trim()).append('|')
        append(recipe.prepTime.trim()).append('|')
        append(recipe.cookTime.trim()).append('|')
        append(recipe.image.trim()).append('|')
        append(recipe.description?.trim().orEmpty()).append('|')
        recipe.ingredients.forEach { ing ->
            append(ing.name.trim()).append(':')
            append(ing.amount.trim()).append(':')
            append(ing.unit.trim()).append(':')
            append(ing.isOptional).append(':')
            append(ing.substitute?.trim().orEmpty()).append(';')
        }
        append('|')
        recipe.steps.forEach { step ->
            append(step.trim()).append(';')
        }
        append('|')
        append(recipe.techniqueTitle?.trim().orEmpty()).append('|')
        append(recipe.techniqueDescription?.trim().orEmpty()).append('|')
        append(recipe.diasporaSubstitutes?.trim().orEmpty()).append('|')
        recipe.suggestedSides?.forEach { side ->
            append(side.trim()).append(';')
        }
        append('|')
        append(recipe.benefits?.trim().orEmpty()).append('|')
        append(recipe.pedagogicalNote?.trim().orEmpty()).append('|')
        append(recipe.type?.trim().orEmpty()).append('|')
        append(recipe.base?.trim().orEmpty()).append('|')
        append(recipe.style?.trim().orEmpty()).append('|')
        append(recipe.origineHumaine?.trim().orEmpty()).append('|')
        append(recipe.videoUrl?.trim().orEmpty())
    }
    val digest = MessageDigest.getInstance("SHA-256").digest(canonical.toByteArray(Charsets.UTF_8))
    return digest.joinToString("") { "%02x".format(it) }
}

@Composable
fun RecipeRatingAndNoteSection(
    recipe: Recipe,
    isDark: Boolean,
    onInputFocusChanged: (Boolean) -> Unit = {},
    /** Sends the stars to the server; true once it has them. */
    onSubmitReview: suspend (recipeId: String, rating: Int) -> Boolean = { _, _ -> false }
) {
    val context = LocalContext.current
    val reviewScope = rememberCoroutineScope()
    val dismissKeyboard = rememberKeyboardDismisser()
    val haptics = rememberAfroHaptics()
    val colorScheme = MaterialTheme.colorScheme
    val ink = if (isDark) colorScheme.onSurface else Color(0xFF1E1E2D)
    val muted = if (isDark) colorScheme.onSurfaceVariant else Color(0xFF64748B)
    val cardBg = if (isDark) colorScheme.surfaceVariant else Color(0xFFF8FAFC)
    val borderColor = if (isDark) colorScheme.outline else Color(0xFFE2E8F0)

    val prefs = remember(context) {
        context.applicationContext.getSharedPreferences("afrocuisto_recipe_notes_prefs", Context.MODE_PRIVATE)
    }
    val recipeSignature = remember(recipe) { computeRecipeVersionSignature(recipe) }

    val savedRating = remember(recipe.id, recipeSignature) {
        prefs.getInt("rating_${recipe.id}", 0)
    }
    val savedNote = remember(recipe.id, recipeSignature) {
        prefs.getString("note_${recipe.id}", "").orEmpty()
    }
    val savedSignature = remember(recipe.id, recipeSignature) {
        prefs.getString("rated_signature_${recipe.id}", null)
    }

    val isLegacyAlreadyRated = savedSignature == null && savedRating > 0
    val isAlreadyRatedForCurrentVersion = savedSignature == recipeSignature || isLegacyAlreadyRated
    val wasRecipeUpdatedSinceLastRating = savedSignature != null && savedSignature != recipeSignature

    LaunchedEffect(recipe.id, recipeSignature, isLegacyAlreadyRated) {
        if (isLegacyAlreadyRated) {
            prefs.edit().putString("rated_signature_${recipe.id}", recipeSignature).apply()
        }
    }

    DisposableEffect(recipe.id) {
        onDispose { onInputFocusChanged(false) }
    }

    // Stars saved while offline (or before the server knew reviews) are sent at the next visit.
    LaunchedEffect(recipe.id) {
        val pending = prefs.getBoolean("rating_pending_${recipe.id}", false)
        val stars = prefs.getInt("rating_${recipe.id}", 0)
        if (pending && stars in 1..5 && onSubmitReview(recipe.id, stars)) {
            prefs.edit().remove("rating_pending_${recipe.id}").apply()
        }
    }

    var rating by remember(recipe.id, recipeSignature) {
        mutableIntStateOf(if (wasRecipeUpdatedSinceLastRating) 0 else savedRating)
    }
    var note by remember(recipe.id, recipeSignature) {
        mutableStateOf(if (wasRecipeUpdatedSinceLastRating) "" else savedNote)
    }
    var hasSavedReview by remember(recipe.id, recipeSignature) {
        mutableStateOf(isAlreadyRatedForCurrentVersion)
    }
    var submissionState by remember(recipe.id, recipeSignature) {
        mutableStateOf(
            if (isAlreadyRatedForCurrentVersion) ReviewSubmissionState.LOCKED
            else ReviewSubmissionState.EDITABLE
        )
    }
    var isExpanded by remember(recipe.id) { mutableStateOf(false) }

    val submitBringIntoViewRequester = remember { BringIntoViewRequester() }
    var isFieldFocused by remember { mutableStateOf(false) }
    val imeBottomPx = WindowInsets.ime.getBottom(LocalDensity.current)
    LaunchedEffect(isFieldFocused, imeBottomPx) {
        if (isFieldFocused && imeBottomPx > 0) {
            delay(50L)
            submitBringIntoViewRequester.bringIntoView()
        }
    }
    val buttonScale = remember { Animatable(1f) }

    LaunchedEffect(submissionState, recipe.id, recipeSignature) {
        if (submissionState == ReviewSubmissionState.SUCCESS) {
            delay(2000L)
            submissionState = ReviewSubmissionState.LOCKED
        }
    }

    LaunchedEffect(submissionState) {
        if (submissionState == ReviewSubmissionState.SUCCESS) {
            buttonScale.snapTo(0.95f)
            buttonScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium
                )
            )
        }
    }

    val isInteractive = submissionState == ReviewSubmissionState.EDITABLE
    val isSuccess = submissionState == ReviewSubmissionState.SUCCESS
    val isLocked = submissionState == ReviewSubmissionState.LOCKED

    val ratingLabel = when (rating) {
        1 -> tr("À améliorer", "Needs improvement", "Por mejorar")
        2 -> tr("Sympa", "Nice", "Bien")
        3 -> tr("Très bon", "Very good", "Muy bueno")
        4 -> tr("Délicieux", "Delicious", "Delicioso")
        5 -> tr("Coup de cœur !", "Favorite!", "¡Favorito!")
        else -> tr("Touchez une étoile pour noter", "Tap a star to rate", "Toca una estrella para calificar")
    }

    val lockedSurfaceGrey = if (isDark) md_theme_dark_surfaceVariant else Color(0xFFE2E8F0)
    val lockedContentGrey = if (isDark) Color(0xFF7F777E) else Color(0xFF94A3B8)
    val lockedStarEmptyGrey = if (isDark) Color(0xFF433E47) else Color(0xFFCBD5E1)
    val lockedFieldBg = if (isDark) md_theme_dark_surface else Color(0xFFF1F5F9)

    val activeStarTint by animateColorAsState(
        targetValue = when {
            isLocked -> lockedContentGrey
            isSuccess -> ExtraEmerald
            else -> StarGold
        },
        animationSpec = tween(durationMillis = 320),
        label = "recipeRatingActiveStarTint"
    )
    val inactiveStarTint by animateColorAsState(
        targetValue = if (isLocked) lockedStarEmptyGrey else muted,
        animationSpec = tween(durationMillis = 320),
        label = "recipeRatingInactiveStarTint"
    )
    val activeStarHalo by animateColorAsState(
        targetValue = when {
            isLocked -> lockedSurfaceGrey.copy(alpha = 0.65f)
            isSuccess -> ExtraEmerald.copy(alpha = 0.14f)
            else -> AfroOrange.copy(alpha = 0.14f)
        },
        animationSpec = tween(durationMillis = 320),
        label = "recipeRatingActiveStarHalo"
    )
    val ratingCaptionColor by animateColorAsState(
        targetValue = when {
            isLocked -> muted
            isSuccess -> ExtraEmerald
            rating > 0 -> AfroOrange
            else -> muted
        },
        animationSpec = tween(durationMillis = 320),
        label = "recipeRatingCaptionColor"
    )

    val normalFieldBg = if (isDark) colorScheme.surface else Color.White
    val disabledFieldBg by animateColorAsState(
        targetValue = if (isLocked) lockedFieldBg else normalFieldBg,
        animationSpec = tween(durationMillis = 320),
        label = "recipeNoteDisabledBg"
    )
    val disabledFieldText by animateColorAsState(
        targetValue = if (isLocked) lockedContentGrey else ink,
        animationSpec = tween(durationMillis = 320),
        label = "recipeNoteDisabledText"
    )
    val disabledFieldBorder by animateColorAsState(
        targetValue = if (isLocked) borderColor.copy(alpha = 0.7f) else ExtraEmerald.copy(alpha = 0.55f),
        animationSpec = tween(durationMillis = 320),
        label = "recipeNoteDisabledBorder"
    )

    val buttonContainerColor by animateColorAsState(
        targetValue = when (submissionState) {
            ReviewSubmissionState.EDITABLE -> {
                if (rating > 0) AfroOrange
                else if (isDark) md_theme_dark_outline else AfroOrange.copy(alpha = 0.35f)
            }
            ReviewSubmissionState.SUCCESS -> ExtraEmerald
            ReviewSubmissionState.LOCKED -> AfroOrange.copy(alpha = 0.14f)
        },
        animationSpec = tween(durationMillis = 320),
        label = "recipeSubmitButtonBg"
    )
    val buttonContentColor by animateColorAsState(
        targetValue = when (submissionState) {
            ReviewSubmissionState.EDITABLE -> {
                if (rating > 0) Color.White
                else if (isDark) lockedContentGrey else Color.White.copy(alpha = 0.9f)
            }
            ReviewSubmissionState.SUCCESS -> Color.White
            ReviewSubmissionState.LOCKED -> AfroOrange
        },
        animationSpec = tween(durationMillis = 320),
        label = "recipeSubmitButtonContent"
    )

    val subtitleText = when {
        wasRecipeUpdatedSinceLastRating && isInteractive ->
            tr("La recette a évolué · Donnez votre nouvel avis", "Recipe updated · Share your new review", "La receta cambió · Deja tu nueva opinión")
        isLocked ->
            tr("Avis enregistré · Touchez Modifier pour le mettre à jour", "Review saved · Tap Edit to update it", "Reseña guardada · Toca Editar para actualizarla")
        else ->
            tr("Notez « ${recipe.name} » et gardez vos astuces", "Rate \"${recipe.name}\" and save your tips", "Califica \"${recipe.name}\" y guarda tus consejos")
    }

    val expandChevronRotation by animateFloatAsState(
        targetValue = if (isExpanded) 180f else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "reviewExpandChevron"
    )

    Column(
        modifier = Modifier.fillMaxWidth()
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = cardBg,
            border = BorderStroke(
                1.dp,
                if (isExpanded) AfroOrange.copy(alpha = 0.45f) else borderColor
            ),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .clickable {
                    haptics.selectionTick()
                    isExpanded = !isExpanded
                }
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(AfroOrange.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    RatingStar(21.dp)
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = tr("Votre note & avis", "Your rating & review", "Tu calificación y opinión"),
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = ink
                    )
                    Text(
                        text = if (hasSavedReview && rating > 0) {
                            tr("Votre avis : $rating/5 · Touchez pour voir ou modifier", "Your review: $rating/5 · Tap to view or edit", "Tu opinión: $rating/5 · Toca para ver o editar")
                        } else {
                            tr("Donner une note et un avis sur la recette", "Rate and review this recipe", "Califica y opina sobre la receta")
                        },
                        fontSize = 12.sp,
                        color = if (hasSavedReview) afroReadableAccent() else muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (hasSavedReview && rating > 0) {
                    Surface(
                        shape = CircleShape,
                        color = ExtraEmerald.copy(alpha = 0.14f)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        ) {
                            RatingStar(13.dp)
                            Text(
                                text = "$rating/5",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = ExtraEmerald
                            )
                        }
                    }
                }

                Icon(
                    imageVector = Icons.Filled.KeyboardArrowDown,
                    contentDescription = if (isExpanded) {
                        tr("Réduire", "Collapse", "Contraer")
                    } else {
                        tr("Déplier", "Expand", "Expandir")
                    },
                    tint = ink,
                    modifier = Modifier
                        .size(22.dp)
                        .rotate(expandChevronRotation)
                )
            }
        }

        AnimatedVisibility(
            visible = isExpanded,
            enter = expandVertically(
                animationSpec = spring(
                    dampingRatio = 0.84f,
                    stiffness = Spring.StiffnessMediumLow
                )
            ) + fadeIn(tween(200)),
            exit = shrinkVertically(
                animationSpec = spring(
                    dampingRatio = 0.9f,
                    stiffness = Spring.StiffnessMedium
                )
            ) + fadeOut(tween(150))
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Spacer(Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Spacer(Modifier.weight(1f))
                    Spacer(Modifier.width(8.dp))
                    AnimatedContent(
                        targetState = submissionState,
                        transitionSpec = {
                            (fadeIn(tween(220)) + scaleIn(initialScale = 0.9f)).togetherWith(
                                fadeOut(tween(160)) + scaleOut(targetScale = 0.9f)
                            )
                        },
                        label = "recipeReviewStatusPill"
                    ) { state ->
                        when (state) {
                            ReviewSubmissionState.SUCCESS -> {
                                Surface(shape = CircleShape, color = ExtraEmerald.copy(alpha = 0.14f)) {
                                    Text(
                                        text = "Enregistré ✓",
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = ExtraEmerald,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            ReviewSubmissionState.LOCKED -> {
                                Surface(shape = CircleShape, color = lockedSurfaceGrey) {
                                    Text(
                                        text = "Déjà noté",
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = lockedContentGrey,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            ReviewSubmissionState.EDITABLE -> {
                                Spacer(Modifier.width(1.dp))
                            }
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

        Surface(
            shape = RoundedCornerShape(28.dp),
            color = cardBg,
            border = BorderStroke(1.dp, borderColor),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        (1..5).forEach { star ->
                            val active = star <= rating
                            val scale by animateFloatAsState(
                                targetValue = if (active && !isLocked) 1.12f else 1f,
                                animationSpec = spring(dampingRatio = 0.6f),
                                label = "recipeStarScale_$star"
                            )
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(if (active) activeStarHalo else Color.Transparent)
                                    .then(
                                        if (isInteractive) {
                                            Modifier.clickable {
                                                haptics.selectionTick()
                                                rating = star
                                            }
                                        } else {
                                            Modifier
                                        }
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    painter = painterResource(if (active) R.drawable.ic_solar_star_bold else R.drawable.ic_solar_star_linear),
                                    contentDescription = "$star étoiles",
                                    tint = if (active) activeStarTint else inactiveStarTint,
                                    modifier = Modifier
                                        .size(28.dp)
                                        .scale(scale)
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = if (isLocked && rating > 0) "$ratingLabel · $rating/5" else ratingLabel,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = ratingCaptionColor
                    )
                }

                Spacer(Modifier.height(14.dp))

                OutlinedTextField(
                    value = note,
                    onValueChange = {
                        if (isInteractive) {
                            note = it
                        }
                    },
                    enabled = isInteractive,
                    readOnly = !isInteractive,
                    placeholder = {
                        Text(
                            text = if (isLocked) {
                                "Aucun commentaire ajouté pour cette recette."
                            } else {
                                "Ajoutez votre note personnelle, dosage d'épices ou avis..."
                            },
                            fontSize = 13.sp,
                            color = if (isLocked) lockedContentGrey else muted
                        )
                    },
                    minLines = 3,
                    maxLines = 5,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { dismissKeyboard() }),
                    shape = RoundedCornerShape(28.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = ink,
                        unfocusedTextColor = ink,
                        disabledTextColor = disabledFieldText,
                        focusedBorderColor = afroReadableAccent(),
                        unfocusedBorderColor = borderColor,
                        disabledBorderColor = disabledFieldBorder,
                        focusedContainerColor = normalFieldBg,
                        unfocusedContainerColor = normalFieldBg,
                        disabledContainerColor = disabledFieldBg,
                        disabledPlaceholderColor = lockedContentGrey
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { focusState ->
                            val focused = isInteractive && focusState.isFocused
                            isFieldFocused = focused
                            onInputFocusChanged(focused)
                        }
                )

                Spacer(Modifier.height(14.dp))

                Button(
                    onClick = {
                        if (isLocked) {
                            haptics.selectionTick()
                            submissionState = ReviewSubmissionState.EDITABLE
                            return@Button
                        }
                        if (!isInteractive || rating <= 0) return@Button
                        val trimmedNote = note.trim()
                        note = trimmedNote
                        isFieldFocused = false
                        dismissKeyboard()
                        onInputFocusChanged(false)
                        haptics.actionSuccess()
                        prefs.edit()
                            .putInt("rating_${recipe.id}", rating)
                            .putString("note_${recipe.id}", trimmedNote)
                            .putString("rated_signature_${recipe.id}", recipeSignature)
                            .putLong("rated_at_${recipe.id}", System.currentTimeMillis())
                            .putBoolean("rating_pending_${recipe.id}", true)
                            .apply()
                        val sentId = recipe.id
                        val sentStars = rating
                        reviewScope.launch {
                            if (onSubmitReview(sentId, sentStars) && prefs.getInt("rating_$sentId", 0) == sentStars) {
                                prefs.edit().remove("rating_pending_$sentId").apply()
                            }
                        }
                        hasSavedReview = true
                        submissionState = ReviewSubmissionState.SUCCESS
                    },
                    enabled = isLocked || (isInteractive && rating > 0),
                    shape = RoundedCornerShape(28.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = buttonContainerColor,
                        contentColor = buttonContentColor,
                        disabledContainerColor = buttonContainerColor,
                        disabledContentColor = buttonContentColor
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                        .scale(buttonScale.value)
                ) {
                    AnimatedContent(
                        targetState = submissionState,
                        transitionSpec = {
                            (fadeIn(tween(200)) + scaleIn(initialScale = 0.92f)).togetherWith(
                                fadeOut(tween(150)) + scaleOut(targetScale = 0.92f)
                            )
                        },
                        label = "recipeSubmitButtonContentAnim"
                    ) { state ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            when (state) {
                                ReviewSubmissionState.EDITABLE -> {
                                    AutoFitButtonText(
                                        text = if (hasSavedReview) {
                                            tr("Mettre à jour mon avis", "Update my review", "Actualizar mi opinión")
                                        } else {
                                            tr("Enregistrer ma note", "Save my rating", "Guardar mi calificación")
                                        },
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = buttonContentColor
                                    )
                                }
                                ReviewSubmissionState.SUCCESS -> {
                                    Icon(
                                        imageVector = Icons.Filled.CheckCircle,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    AutoFitButtonText(
                                        text = tr("Avis enregistré avec succès !", "Review saved successfully!", "¡Opinión guardada con éxito!"),
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color.White
                                    )
                                }
                                ReviewSubmissionState.LOCKED -> {
                                    Icon(
                                        imageVector = Icons.Filled.Edit,
                                        contentDescription = null,
                                        tint = buttonContentColor,
                                        modifier = Modifier.size(17.dp)
                                    )
                                    AutoFitButtonText(
                                        text = tr("Modifier mon avis", "Edit my review", "Editar mi opinión"),
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = buttonContentColor
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(12.dp)
                        .bringIntoViewRequester(submitBringIntoViewRequester)
                )
            }
        }
            }
        }
    }
}

@Composable
fun RecipeSuggestionsSection(
    currentRecipe: Recipe,
    allRecipes: List<Recipe>,
    isDark: Boolean,
    horizontalPadding: Dp = 22.dp,
    title: String = "",
    maxCount: Int = 8,
    onRecipeClick: (String) -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val ink = if (isDark) colorScheme.onSurface else Color(0xFF1E1E2D)
    val muted = if (isDark) colorScheme.onSurfaceVariant else Color(0xFF64748B)

    val suggestions = remember(allRecipes, currentRecipe.id, currentRecipe.category, currentRecipe.region, maxCount) {
        val others = allRecipes.filter { it.id != currentRecipe.id }
        val curCat = currentRecipe.category.trim().lowercase(Locale.FRENCH)
        val curTokens = curCat
            .split(Regex("[\\s/&,-]+"))
            .map { it.trim().removeSuffix("s").removeSuffix("x") }
            .filter { it.length >= 3 }
        val matchingHomeCats = HOME_CATEGORIES.filter { categoryMatchesRecipe(it.id, currentRecipe) }

        val sameCategory = others.filter { candidate ->
            val candCat = candidate.category.trim().lowercase(Locale.FRENCH)
            val directMatch = curCat.isNotBlank() && candCat.isNotBlank() && (
                candCat == curCat ||
                    candCat.contains(curCat) ||
                    curCat.contains(candCat)
                )
            val tokenMatch = curTokens.isNotEmpty() && curTokens.any { token -> candCat.contains(token) }
            val catalogMatch = matchingHomeCats.any { cat -> categoryMatchesRecipe(cat.id, candidate) }
            directMatch || tokenMatch || catalogMatch
        }

        val byRegion = sameCategory.ifEmpty {
            val curReg = currentRecipe.region.substringBefore(" (").substringBefore(" /").trim().lowercase(Locale.FRENCH)
            if (curReg.isBlank()) emptyList()
            else others.filter {
                val candReg = it.region.trim().lowercase(Locale.FRENCH)
                candReg.contains(curReg) || curReg.contains(candReg.substringBefore(" (").trim())
            }
        }

        byRegion.ifEmpty {
            others.sortedByDescending { it.rating }
        }.take(maxCount)
    }

    if (suggestions.isEmpty()) return

    Column(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(horizontal = horizontalPadding)) {
            Text(
                text = title.ifBlank { tr("Suggestions pour vous", "Suggestions for you", "Sugerencias para ti") },
                fontSize = 18.sp,
                fontWeight = FontWeight.ExtraBold,
                color = ink
            )
        }

        Spacer(Modifier.height(12.dp))

        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = horizontalPadding),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            flingBehavior = rememberSmoothFlingBehavior()
        ) {
            items(suggestions, key = { it.id }) { item ->
                SuggestionDishCard(
                    item = item,
                    onClick = { onRecipeClick(item.id) }
                )
            }
        }
    }
}

private val dominantDishColorCache = ConcurrentHashMap<String, Color>()

@Composable
fun rememberDominantDishColor(
    imageUrl: String,
    fallbackColor: Color = Color(0xFF3A2A22)
): Color {
    val context = LocalContext.current
    val trimmedUrl = imageUrl.trim()
    var extractedColor by remember(trimmedUrl) {
        mutableStateOf(dominantDishColorCache[trimmedUrl] ?: fallbackColor)
    }

    LaunchedEffect(trimmedUrl) {
        if (trimmedUrl.isBlank()) return@LaunchedEffect
        dominantDishColorCache[trimmedUrl]?.let { cached ->
            extractedColor = cached
            return@LaunchedEffect
        }
        val computed = withContext(Dispatchers.IO) {
            runCatching {
                val request = ImageRequest.Builder(context)
                    .data(trimmedUrl)
                    .allowHardware(false)
                    .size(96, 96)
                    .build()
                val result = context.imageLoader.execute(request)
                if (result is SuccessResult) {
                    val bmp = result.drawable.toBitmap(width = 36, height = 36, config = Bitmap.Config.ARGB_8888)
                    extractDominantDishColor(bmp)
                } else {
                    null
                }
            }.getOrNull()
        }
        if (computed != null) {
            dominantDishColorCache[trimmedUrl] = computed
            extractedColor = computed
        }
    }

    val animatedColor by animateColorAsState(
        // Dish colours are too vivid on a dark page: keep the hue, lower the light.
        targetValue = if (isAfroDarkTheme()) lerp(extractedColor, MaterialTheme.colorScheme.surface, 0.58f) else extractedColor,
        animationSpec = tween(durationMillis = 380),
        label = "dominantDishColor"
    )
    return animatedColor
}

@Composable
private fun SuggestionDishCard(
    item: Recipe,
    onClick: () -> Unit
) {
    val animatedBaseColor = rememberDominantDishColor(
        imageUrl = item.image,
        fallbackColor = Color(0xFF3A2A22)
    )
    val cleanRegion = remember(item.region) {
        item.region.substringBefore(" (").substringBefore(" /").trim().ifBlank { item.region }
    }
    val shortPrepTime = remember(item.prepTime) {
        item.prepTime
            .substringBefore("(")
            .substringBefore("+")
            .substringBefore("·")
            .substringBefore("/")
            .trim()
            .ifBlank { item.prepTime.trim() }
    }

    Surface(
        shape = RoundedCornerShape(26.dp),
        color = animatedBaseColor,
        shadowElevation = 0.dp,
        modifier = Modifier
            .width(190.dp)
            .afroSpringClickable(
                pressedScale = 0.96f,
                haptic = AfroHapticKind.SELECTION
            ) { onClick() }
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(126.dp)
            ) {
                RecipeImageOrSkeleton(
                    model = item.image,
                    contentDescription = item.name,
                    contentScale = ContentScale.Crop,
                    iconSize = 28.dp,
                    modifier = Modifier.fillMaxSize()
                )

                // Rating pill
                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.75f),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        RatingStar(13.dp)
                        Text(
                            text = "${item.rating}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 13.dp, end = 13.dp, top = 11.dp, bottom = 13.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = item.name,
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                if (cleanRegion.isNotBlank()) {
                    Text(
                        text = cleanRegion,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color.White.copy(alpha = 0.84f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (shortPrepTime.isNotBlank()) {
                        Surface(
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.18f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Timer,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(11.dp)
                                )
                                Text(
                                    text = shortPrepTime,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    if (item.difficulty.isNotBlank()) {
                        Surface(
                            shape = CircleShape,
                            color = Color.Black.copy(alpha = 0.22f)
                        ) {
                            Text(
                                text = item.difficulty,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White.copy(alpha = 0.92f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun extractDominantDishColor(bitmap: Bitmap): Color {
    val w = bitmap.width
    val h = bitmap.height
    if (w <= 0 || h <= 0) return Color(0xFF3A2A22)

    val buckets = HashMap<Int, Float>()
    val bucketRgbSum = HashMap<Int, LongArray>()
    val hsl = FloatArray(3)

    for (y in 0 until h) {
        for (x in 0 until w) {
            val pixel = bitmap.getPixel(x, y)
            val alpha = (pixel ushr 24) and 0xFF
            if (alpha < 128) continue

            val r = (pixel ushr 16) and 0xFF
            val g = (pixel ushr 8) and 0xFF
            val b = pixel and 0xFF

            ColorUtils.RGBToHSL(r, g, b, hsl)
            val sat = hsl[1]
            val lum = hsl[2]

            // Skip studio white/off-white background and near-black shadows
            if (lum > 0.84f && sat < 0.25f) continue
            if (lum < 0.08f) continue

            // Center-weighted & saturation-boosted scoring so the actual dish drives the color
            val dx = (x - w / 2f) / (w / 2f)
            val dy = (y - h / 2f) / (h / 2f)
            val centerWeight = (1.35f - (dx * dx + dy * dy) * 0.4f).coerceAtLeast(0.6f)
            val score = centerWeight * (1f + sat * 2.8f)

            val key = ((r shr 4) shl 8) or ((g shr 4) shl 4) or (b shr 4)
            buckets[key] = (buckets[key] ?: 0f) + score
            val acc = bucketRgbSum.getOrPut(key) { longArrayOf(0L, 0L, 0L, 0L) }
            acc[0] += r
            acc[1] += g
            acc[2] += b
            acc[3] += 1L
        }
    }

    val bestKey = buckets.maxByOrNull { it.value }?.key ?: return Color(0xFF3A2A22)
    val sum = bucketRgbSum[bestKey] ?: return Color(0xFF3A2A22)
    val count = sum[3].coerceAtLeast(1L)
    val avgR = (sum[0] / count).toInt().coerceIn(0, 255)
    val avgG = (sum[1] / count).toInt().coerceIn(0, 255)
    val avgB = (sum[2] / count).toInt().coerceIn(0, 255)

    val outHsl = FloatArray(3)
    ColorUtils.RGBToHSL(avgR, avgG, avgB, outHsl)
    // Tune saturation & lightness for a rich, appetizing card surface with crisp white text contrast
    outHsl[1] = if (outHsl[1] < 0.12f) outHsl[1] else outHsl[1].coerceIn(0.32f, 0.72f)
    outHsl[2] = outHsl[2].coerceIn(0.24f, 0.40f)
    return Color(ColorUtils.HSLToColor(outHsl))
}

private fun darkenColor(color: Color, factor: Float): Color {
    val hsl = FloatArray(3)
    ColorUtils.colorToHSL(color.toArgb(), hsl)
    hsl[2] = (hsl[2] * (1f - factor)).coerceIn(0.08f, 0.9f)
    return Color(ColorUtils.HSLToColor(hsl))
}
