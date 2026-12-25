package com.afrocuisto.app.ui.screens.aichef

import com.afrocuisto.app.ui.tips.TipSurface
import com.afrocuisto.app.ui.tips.TipSurfaceCover
import androidx.compose.foundation.layout.widthIn
import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.afrocuisto.app.data.repository.AiChefRepository
import com.afrocuisto.app.ui.components.AfroSpatialEasing
import com.afrocuisto.app.ui.components.magicPalette
import com.afrocuisto.app.ui.components.rememberAfroHaptics
import com.afrocuisto.app.ui.components.rememberSmoothFlingBehavior
import kotlinx.coroutines.launch

/**
 * "Frigo Magique" assistant: a plain chat surface with a side panel for past conversations,
 * inline dictation and the full screen Live mode.
 */
@Composable
fun AiChefScreen(
    onBack: () -> Unit,
    onNavigateToRecipeDetail: (String) -> Unit,
    repository: AiChefRepository = remember { AiChefRepository() },
    userName: String = "",
    entranceReady: () -> Boolean = { true }
) {
    val palette = magicPalette()
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val afroHaptics = rememberAfroHaptics()
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val drawerState = rememberDrawerState(DrawerValue.Closed)


    val messages by repository.messages.collectAsState(initial = emptyList())
    val conversationHistory by repository.conversationHistory.collectAsState()
    val isThinking by repository.isThinking.collectAsState(initial = false)
    val isStreaming by repository.isStreaming.collectAsState(initial = false)
    val isGenerating = isThinking || isStreaming

    var inputText by remember { mutableStateOf("") }
    var isLiveMode by remember { mutableStateOf(false) }
    var liveStartsWithCamera by remember { mutableStateOf(false) }
    var showIngredientSheet by remember { mutableStateOf(false) }

    var isDictating by remember { mutableStateOf(false) }
    var dictationRms by remember { mutableFloatStateOf(0f) }
    var dictationPrefix by remember { mutableStateOf("") }
    var speechRecognizerRef by remember { mutableStateOf<SpeechRecognizer?>(null) }

    fun launchLive(withCamera: Boolean) {
        afroHaptics.heavyAction()
        focusManager.clearFocus()
        liveStartsWithCamera = withCamera
        isLiveMode = true
    }

    val voiceDictationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                ?.trim()
            if (!spoken.isNullOrEmpty()) {
                inputText = if (inputText.isBlank()) spoken else "$inputText $spoken"
            }
        }
    }

    fun startInlineDictation() {
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            try {
                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, "fr-FR")
                    putExtra(RecognizerIntent.EXTRA_PROMPT, "Dictez vos ingrédients ou votre question...")
                }
                voiceDictationLauncher.launch(intent)
            } catch (_: Throwable) {
                launchLive(withCamera = false)
            }
            return
        }

        runCatching { speechRecognizerRef?.destroy() }
        dictationPrefix = inputText.trim()
        val recognizer = SpeechRecognizer.createSpeechRecognizer(context)
        speechRecognizerRef = recognizer
        recognizer.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                isDictating = true
            }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {
                dictationRms = ((rmsdB + 2f) / 10f).coerceIn(0f, 1f)
            }
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {}
            override fun onError(error: Int) {
                isDictating = false
                dictationRms = 0f
            }
            override fun onResults(results: Bundle?) {
                val spoken = results
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    ?.trim()
                if (!spoken.isNullOrEmpty()) {
                    inputText = if (dictationPrefix.isBlank()) spoken else "$dictationPrefix $spoken"
                }
                isDictating = false
                dictationRms = 0f
            }
            override fun onPartialResults(partialResults: Bundle?) {
                val partial = partialResults
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    ?.trim()
                if (!partial.isNullOrEmpty()) {
                    inputText = if (dictationPrefix.isBlank()) partial else "$dictationPrefix $partial"
                }
            }
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })

        val listenIntent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "fr-FR")
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }
        isDictating = true
        recognizer.startListening(listenIntent)
    }

    fun stopInlineDictation() {
        runCatching { speechRecognizerRef?.stopListening() }
        isDictating = false
        dictationRms = 0f
    }

    val dictationMicPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            startInlineDictation()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { speechRecognizerRef?.destroy() }
            speechRecognizerRef = null
        }
    }
    fun send(text: String) {
        val payload = text.trim()
        if (payload.isEmpty() || isGenerating) return
        afroHaptics.actionSuccess()
        // Cancel rather than stop: a late transcript must not refill the emptied field.
        runCatching { speechRecognizerRef?.cancel() }
        isDictating = false
        dictationRms = 0f
        inputText = ""
        focusManager.clearFocus()
        scope.launch { repository.sendMessage(userText = payload) }
    }

    fun startNewConversation() {
        afroHaptics.selectionTick()
        focusManager.clearFocus()
        inputText = ""
        repository.cancelGeneration()
        repository.resetConversation()
        scope.launch { drawerState.close() }
    }

    // Each new question glides to the top of the screen; the answer then unfolds below it.
    val lastUserIndex = messages.indexOfLast { it.sender == "user" }
    LaunchedEffect(messages.getOrNull(lastUserIndex)?.id) {
        if (lastUserIndex >= 0) listState.animateScrollToItem(lastUserIndex)
    }

    TipSurfaceCover(base = TipSurface.CHEF, surface = null, active = isLiveMode || drawerState.isOpen)

    BackHandler(enabled = drawerState.isOpen) { scope.launch { drawerState.close() } }

    Box(Modifier.fillMaxSize().background(palette.background)) {
        ModalNavigationDrawer(
            drawerState = drawerState,
            gesturesEnabled = drawerState.isOpen,
            scrimColor = Color.Black.copy(alpha = if (palette.isDark) 0.6f else 0.32f),
            drawerContent = {
                MagicHistoryDrawer(
                    palette = palette,
                    conversations = conversationHistory,
                    onNewConversation = ::startNewConversation,
                    onOpen = { conversation ->
                        afroHaptics.selectionTick()
                        repository.cancelGeneration()
                        repository.restoreConversation(conversation)
                        scope.launch { drawerState.close() }
                    },
                    onDelete = { repository.deleteConversation(it.id) }
                )
            }
        ) {
            Box(Modifier.fillMaxSize().background(palette.background)) {
                MagicAmbientGlow(palette = palette, active = isGenerating || isDictating, awake = entranceReady)

                // The page and its history drawer span the screen; only the conversation keeps a readable width.
                Column(Modifier.align(Alignment.TopCenter).widthIn(max = 860.dp).fillMaxSize().statusBarsPadding()) {
                    MagicTopBar(
                        palette = palette,
                        showNewConversation = messages.isNotEmpty(),
                        onMenu = {
                            afroHaptics.selectionTick()
                            focusManager.clearFocus()
                            scope.launch { drawerState.open() }
                        },
                        onNewConversation = ::startNewConversation,
                        onClose = onBack
                    )

                    AnimatedContent(
                        targetState = messages.isEmpty() && !isThinking,
                        transitionSpec = { fadeIn(tween(320, delayMillis = 90)) togetherWith fadeOut(tween(160)) },
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        label = "magicStage"
                    ) { showWelcome ->
                        if (showWelcome) {
                            MagicWelcome(
                                palette = palette,
                                userName = userName,
                                showSuggestions = inputText.isBlank(),
                                onSuggestion = ::send,
                                entranceReady = entranceReady
                            )
                        } else {
                            BoxWithConstraints(Modifier.fillMaxSize()) {
                                val viewport = maxHeight
                                LazyColumn(
                                    state = listState,
                                    flingBehavior = rememberSmoothFlingBehavior(),
                                    modifier = Modifier.fillMaxSize(),
                                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 20.dp),
                                    verticalArrangement = Arrangement.spacedBy(24.dp)
                                ) {
                                    itemsIndexed(messages, key = { _, m -> m.id }) { index, msg ->
                                        // Room under the last answer lets its question sit at the top.
                                        val room = if (index == messages.lastIndex && msg.sender != "user") {
                                            Modifier.heightIn(min = viewport * 0.78f)
                                        } else {
                                            Modifier
                                        }
                                        MagicMessage(
                                            message = msg,
                                            palette = palette,
                                            onRecipeClick = {
                                                afroHaptics.cardPress()
                                                onNavigateToRecipeDetail(it.ifBlank { "P02" })
                                            },
                                            onSuggestionClick = ::send,
                                            modifier = room
                                        )
                                    }
                                }

                                val awayFromEnd by remember {
                                    derivedStateOf {
                                        val info = listState.layoutInfo
                                        val last = info.visibleItemsInfo.lastOrNull()
                                        last != null && (
                                            last.index < info.totalItemsCount - 1 ||
                                                last.offset + last.size > info.viewportEndOffset + 160
                                            )
                                    }
                                }
                                androidx.compose.animation.AnimatedVisibility(
                                    visible = awayFromEnd && !listState.isScrollInProgress,
                                    enter = fadeIn(tween(180)) + scaleIn(tween(220, easing = AfroSpatialEasing), initialScale = 0.8f),
                                    exit = fadeOut(tween(140)) + scaleOut(tween(140), targetScale = 0.8f),
                                    modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 10.dp)
                                ) {
                                    MagicScrollDownButton(palette) {
                                        scope.launch {
                                            listState.animateScrollToItem(messages.lastIndex.coerceAtLeast(0), Int.MAX_VALUE / 2)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    MagicComposer(
                        value = inputText,
                        onValueChange = { inputText = it },
                        palette = palette,
                        isGenerating = isGenerating,
                        isDictating = isDictating,
                        dictationLevel = { dictationRms },
                        onAdd = {
                            afroHaptics.selectionTick()
                            focusManager.clearFocus()
                            showIngredientSheet = true
                        },
                        onMic = {
                            afroHaptics.selectionTick()
                            when {
                                isDictating -> stopInlineDictation()
                                ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                                    PackageManager.PERMISSION_GRANTED -> startInlineDictation()
                                else -> dictationMicPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        },
                        onSend = { send(inputText) },
                        onStop = {
                            afroHaptics.heavyAction()
                            repository.cancelGeneration()
                        },
                        onLive = { launchLive(withCamera = false) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .imePadding()
                            .navigationBarsPadding()
                            .padding(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 10.dp)
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = isLiveMode,
            enter = fadeIn(tween(320)),
            exit = fadeOut(tween(260)) + slideOutToBottom(),
            modifier = Modifier.fillMaxSize()
        ) {
            AiChefLiveOverlay(
                repository = repository,
                startWithCamera = liveStartsWithCamera,
                onNavigateToRecipeDetail = onNavigateToRecipeDetail,
                onClose = {
                    afroHaptics.navigationTap()
                    isLiveMode = false
                }
            )
        }

        if (showIngredientSheet) {
            MagicIngredientSheet(
                palette = palette,
                onDismiss = { showIngredientSheet = false },
                onFilmFridge = {
                    showIngredientSheet = false
                    launchLive(withCamera = true)
                },
                onAdd = { picked ->
                    showIngredientSheet = false
                    val current = inputText.trim()
                    val fresh = picked.filterNot { current.contains(it, ignoreCase = true) }
                    inputText = (listOf(current) + fresh).filter { it.isNotEmpty() }.joinToString(", ")
                }
            )
        }
    }
}

private fun slideOutToBottom() =
    androidx.compose.animation.slideOutVertically(tween(280, easing = AfroSpatialEasing)) { it / 12 }
