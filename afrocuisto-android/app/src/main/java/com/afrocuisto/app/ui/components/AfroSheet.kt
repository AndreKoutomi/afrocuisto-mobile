package com.afrocuisto.app.ui.components

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.Surface
import androidx.compose.material3.contentColorFor
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * The app's sheet. On phones it is the usual [ModalBottomSheet], unchanged.
 * On tablets, a sheet stuck to the bottom edge is far from the eyes and from the button that opened it:
 * the same content is shown in a panel at the centre of the screen.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AfroSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    sheetState: SheetState = rememberModalBottomSheetState(),
    tabletMaxWidth: Dp = 560.dp,
    /** For content that neither scrolls by itself nor holds a lazy list: keeps its end reachable above the keyboard. */
    tabletScroll: Boolean = false,
    shape: Shape = BottomSheetDefaults.ExpandedShape,
    containerColor: Color = BottomSheetDefaults.ContainerColor,
    contentColor: Color = contentColorFor(containerColor),
    tonalElevation: Dp = 0.dp,
    scrimColor: Color = BottomSheetDefaults.ScrimColor,
    dragHandle: @Composable (() -> Unit)? = { BottomSheetDefaults.DragHandle() },
    content: @Composable ColumnScope.() -> Unit
) {
    if (!rememberIsTablet()) {
        ModalBottomSheet(
            onDismissRequest = onDismissRequest,
            modifier = modifier,
            sheetState = sheetState,
            shape = shape,
            containerColor = containerColor,
            contentColor = contentColor,
            tonalElevation = tonalElevation,
            scrimColor = scrimColor,
            dragHandle = dragHandle,
            content = content
        )
        return
    }

    val scope = rememberCoroutineScope()
    val progress = remember { Animatable(0f) }
    var closing by remember { mutableStateOf(false) }
    val currentDismiss by rememberUpdatedState(onDismissRequest)
    val close: () -> Unit = {
        if (!closing) {
            closing = true
            scope.launch {
                progress.animateTo(0f, tween(150))
                currentDismiss()
                // Still here: the caller refused to close (a form being sent, for instance).
                delay(120)
                closing = false
                progress.animateTo(1f, tween(180))
            }
        }
    }
    LaunchedEffect(Unit) { progress.animateTo(1f, tween(240)) }

    Dialog(
        onDismissRequest = close,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        val window = (LocalView.current.parent as? DialogWindowProvider)?.window
        SideEffect {
            // The scrim below is drawn with the panel, so the window must not add its own.
            window?.clearFlags(android.view.WindowManager.LayoutParams.FLAG_DIM_BEHIND)
            // Without these the area behind the status bar stays black.
            window?.addFlags(
                android.view.WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                    android.view.WindowManager.LayoutParams.FLAG_LAYOUT_INSET_DECOR or
                    android.view.WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS
            )
            @Suppress("DEPRECATION")
            window?.setSoftInputMode(android.view.WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
            @Suppress("DEPRECATION")
            window?.statusBarColor = android.graphics.Color.TRANSPARENT
            window?.setWindowAnimations(0)
            window?.setLayout(
                android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                android.view.ViewGroup.LayoutParams.MATCH_PARENT
            )
        }
        AfroLargeScreenScale {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .graphicsLayer { alpha = progress.value }
                        .background(scrimColor)
                        .clickable(remember { MutableInteractionSource() }, indication = null, onClick = close)
                )
                Surface(
                    shape = RoundedCornerShape(32.dp),
                    color = containerColor,
                    contentColor = contentColor,
                    tonalElevation = tonalElevation,
                    modifier = Modifier
                        .safeDrawingPadding()
                        .padding(24.dp)
                        .widthIn(max = tabletMaxWidth)
                        .fillMaxWidth()
                        .graphicsLayer {
                            alpha = progress.value
                            val s = 0.94f + 0.06f * progress.value
                            scaleX = s
                            scaleY = s
                        }
                        .then(modifier)
                        // Taps on the panel itself must not reach the scrim behind it.
                        .pointerInput(Unit) { detectTapGestures { } }
                ) {
                    Column(
                        modifier = Modifier
                            .then(if (tabletScroll) Modifier.verticalScroll(rememberScrollState()) else Modifier)
                            .padding(top = 22.dp, bottom = 10.dp),
                        content = content
                    )
                }
            }
        }
    }
}
