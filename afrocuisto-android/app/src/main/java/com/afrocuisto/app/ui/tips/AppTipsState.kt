package com.afrocuisto.app.ui.tips

import android.content.Context
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import com.afrocuisto.app.data.repository.UserPreferencesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Null where no tip can be shown (previews): [tipAnchor] then does nothing. */
val LocalAppTips = staticCompositionLocalOf<AppTipsState?> { null }

/** Which tips are left, and where the elements they point at stand on screen. */
@Stable
class AppTipsState internal constructor(
    private val repository: UserPreferencesRepository,
    private val scope: CoroutineScope
) {
    private class Anchor(val owner: Any, val coordinates: LayoutCoordinates, val bounds: Rect, val isWhole: Boolean)

    private class SurfaceOverride(val base: TipSurface, val surface: TipSurface?)

    // Off until the device has been read, so that no tip flashes for someone who saw them all.
    private var enabled by mutableStateOf(false)
    private var seen by mutableStateOf(emptySet<String>())
    private var knownVersion by mutableIntStateOf(0)
    private val anchors = mutableStateMapOf<AppTip, Anchor>()
    private val overrides = mutableStateListOf<SurfaceOverride>()

    /** Page in front, set by the navigation. */
    internal var baseSurface by mutableStateOf<TipSurface?>(null)

    /** Height, in pixels, of a bar floating over the top of the page: what lies under it is hidden. */
    internal var coveredTop by mutableIntStateOf(0)

    internal val surface: TipSurface?
        get() {
            val base = baseSurface ?: return null
            val override = overrides.lastOrNull { it.base == base } ?: return base
            return override.surface
        }

    internal suspend fun load(isFreshInstall: Boolean) {
        val stored = repository.loadTips(isFreshInstall)
        seen = stored.seenIds
        knownVersion = stored.knownVersion
        enabled = stored.enabled
    }

    /** The switch of the profile. */
    val isOn: Boolean get() = enabled

    fun isPending(tip: AppTip): Boolean = enabled && tip.since > knownVersion && tip.id !in seen

    /** Understood, or the user already uses what the tip is about. */
    fun markSeen(tip: AppTip) {
        if (!isPending(tip)) return
        seen = seen + tip.id
        save { repository.markTipSeen(tip.id) }
    }

    fun turnOff() {
        enabled = false
        save { repository.turnTipsOff() }
    }

    fun replay() {
        seen = emptySet()
        knownVersion = 0
        enabled = true
        save { repository.replayTips() }
    }

    private fun save(write: suspend () -> Unit) {
        scope.launch { withContext(NonCancellable) { runCatching { write() } } }
    }

    internal fun isReady(tip: AppTip): Boolean {
        val anchor = anchors[tip] ?: return false
        return isPending(tip) && anchor.isWhole && anchor.bounds.top >= coveredTop
    }

    internal fun boundsOf(tip: AppTip): Rect? = anchors[tip]?.bounds

    /** Reads the position again: an element at rest gives the same answer twice. */
    internal fun measureAgain(tip: AppTip): Rect? {
        val anchor = anchors[tip] ?: return null
        report(tip, anchor.owner, anchor.coordinates)
        return anchors[tip]?.bounds
    }

    internal fun report(tip: AppTip, owner: Any, coordinates: LayoutCoordinates) {
        if (!coordinates.isAttached) return
        val bounds = coordinates.boundsInRoot()
        // boundsInRoot is cut by the scrolling containers: smaller than the element means partly hidden.
        val isWhole = bounds.width >= coordinates.size.width * 0.95f &&
            bounds.height >= coordinates.size.height * 0.95f && bounds.height > 0f
        val known = anchors[tip]
        if (known != null && known.owner === owner && known.bounds == bounds &&
            known.isWhole == isWhole && known.coordinates === coordinates
        ) return
        anchors[tip] = Anchor(owner, coordinates, bounds, isWhole)
    }

    internal fun forget(tip: AppTip, owner: Any) {
        if (anchors[tip]?.owner === owner) anchors.remove(tip)
    }

    internal fun cover(base: TipSurface, surface: TipSurface?): () -> Unit {
        val override = SurfaceOverride(base, surface)
        overrides.add(override)
        return { overrides.remove(override) }
    }
}

@Composable
fun rememberAppTipsState(repository: UserPreferencesRepository): AppTipsState {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val state = remember(repository) { AppTipsState(repository, scope) }
    LaunchedEffect(state) { state.load(isFreshInstall(context)) }
    return state
}

/** False for someone who receives the tips through an update: they only get those of new features. */
private fun isFreshInstall(context: Context): Boolean = runCatching {
    val info = context.packageManager.getPackageInfo(context.packageName, 0)
    info.firstInstallTime == info.lastUpdateTime
}.getOrDefault(false)

/**
 * A full-screen page that opens inside the page [base] while [active]: its own tips replace those of
 * the page it covers. With a null [surface], no tip shows at all.
 */
@Composable
fun TipSurfaceCover(base: TipSurface, surface: TipSurface?, active: Boolean) {
    val tips = LocalAppTips.current ?: return
    if (active) {
        DisposableEffect(tips, base, surface) {
            val uncover = tips.cover(base, surface)
            onDispose { uncover() }
        }
    }
}

/**
 * Marks the element [tip] points at. Using the element counts as having understood the tip, and once
 * the tip is seen the modifier disappears altogether.
 */
fun Modifier.tipAnchor(tip: AppTip): Modifier = composed {
    val tips = LocalAppTips.current
    if (tips == null || !tips.isPending(tip)) return@composed Modifier
    val owner = remember { Any() }
    DisposableEffect(tips, tip) { onDispose { tips.forget(tip, owner) } }
    Modifier
        .onGloballyPositioned { tips.report(tip, owner, it) }
        .pointerInput(tips, tip) {
            // Watches the tap without consuming it: the element works as usual.
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                if (waitForUpOrCancellation(PointerEventPass.Initial) != null) tips.markSeen(tip)
            }
        }
}
