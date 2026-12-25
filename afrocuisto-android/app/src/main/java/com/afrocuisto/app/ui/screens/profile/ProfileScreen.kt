package com.afrocuisto.app.ui.screens.profile

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.media.RingtoneManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.annotation.ExperimentalCoilApi
import coil.imageLoader
import com.afrocuisto.app.BuildConfig
import com.afrocuisto.app.R
import com.afrocuisto.app.data.ota.OtaStatus
import com.afrocuisto.app.data.ota.OtaUpdateManager
import com.afrocuisto.app.data.repository.AppLanguage
import com.afrocuisto.app.data.repository.AppThemeMode
import com.afrocuisto.app.data.repository.AuthRepository
import com.afrocuisto.app.data.repository.BugReportRepository
import com.afrocuisto.app.data.repository.GuideSpeed
import com.afrocuisto.app.data.repository.MealPlanRepository
import com.afrocuisto.app.data.repository.RecipeRepository
import com.afrocuisto.app.data.repository.ShoppingRepository
import com.afrocuisto.app.data.repository.UserPreferencesRepository
import com.afrocuisto.app.data.repository.UserPreferencesState
import com.afrocuisto.app.service.CookingTimerService
import com.afrocuisto.app.ui.components.AfroNoticeBar
import com.afrocuisto.app.ui.components.rememberAfroHaptics
import com.afrocuisto.app.ui.components.rememberKeyboardDismisser
import com.afrocuisto.app.ui.components.rememberSmoothFlingBehavior
import com.afrocuisto.app.ui.i18n.LocalAppLanguage
import com.afrocuisto.app.ui.i18n.tr
import com.afrocuisto.app.ui.i18n.trLang
import com.afrocuisto.app.ui.i18n.translateThemeLabel
import com.afrocuisto.app.ui.screens.aichef.GeminiVoiceCatalog
import com.afrocuisto.app.ui.screens.aichef.GeminiVoicePreferences
import com.afrocuisto.app.ui.theme.afroReadableAccent
import com.afrocuisto.app.ui.theme.isAfroDarkTheme
import com.afrocuisto.app.ui.theme.nexaTitleEmphasis
import com.afrocuisto.app.ui.tips.AppTip
import com.afrocuisto.app.ui.tips.LocalAppTips
import com.afrocuisto.app.ui.tips.tipAnchor
import java.io.File
import java.time.LocalDate
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Pages that replace the settings, kept for what does not fit in a row. */
private enum class ProfilePage { UPDATE, SUPPORT, ABOUT }

private enum class ProfileSheet { AVOIDED_FOODS, COOKED, CURRENCY, GUIDE_SPEED, CHEF_VOICE, LANGUAGE }

private fun computeDirectoryBytes(dir: File): Long {
    if (!dir.exists()) return 0L
    if (dir.isFile) return dir.length()
    return dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
}

private fun formatStorageSize(bytes: Long): String {
    if (bytes <= 0L) return "0 Ko"
    val kb = bytes / 1024.0
    if (kb < 1024.0) return String.format(Locale.FRENCH, "%.0f Ko", kb)
    val mb = kb / 1024.0
    return String.format(Locale.FRENCH, "%.1f Mo", mb)
}

/** Name of the sound of the timer, null when the phone was told to stay silent. */
private fun alarmSoundName(context: Context): String? {
    CookingTimerService.ensureChannels(context)
    val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    val channel = manager.getNotificationChannel(CookingTimerService.CHANNEL_ALARM_ID) ?: return null
    if (channel.importance < NotificationManager.IMPORTANCE_DEFAULT) return null
    val sound = channel.sound ?: return null
    val title = runCatching { RingtoneManager.getRingtone(context, sound)?.getTitle(context) }.getOrNull() ?: return null
    // "Default sound (Eureka)": only the name of the sound matters here.
    return Regex("\\((.+)\\)$").find(title)?.groupValues?.get(1) ?: title
}

private fun canPromote(context: Context): Boolean {
    if (Build.VERSION.SDK_INT < 36) return true
    val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    return runCatching { manager.javaClass.getMethod("canPostPromotedNotifications").invoke(manager) as? Boolean }.getOrNull() ?: true
}

private fun canWakeScreen(context: Context): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) return true
    return (context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).canUseFullScreenIntent()
}

@OptIn(ExperimentalCoilApi::class)
@Composable
fun ProfileScreen(
    onBack: () -> Unit,
    onNavigateToAccountProfile: () -> Unit = {},
    onNavigateToRecipeDetail: (String) -> Unit = {},
    onNavigateToFavorites: () -> Unit = {},
    onNavigateToPlanner: () -> Unit = {},
    onNavigateToLogin: () -> Unit = {},
    /** From the notification of an update. */
    openUpdates: Boolean = false,
    onUpdatesOpened: () -> Unit = {},
    recipeRepository: RecipeRepository = remember { RecipeRepository() },
    shoppingRepository: ShoppingRepository = remember { ShoppingRepository() },
    userPreferencesRepository: UserPreferencesRepository? = null,
    authRepository: AuthRepository? = null
) {
    val context = LocalContext.current
    val haptics = rememberAfroHaptics()
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current
    val isDark = isAfroDarkTheme()
    val palette = rememberProfilePalette(isDark)
    val lang = LocalAppLanguage.current
    val appTips = LocalAppTips.current
    val dismissKeyboard = rememberKeyboardDismisser()

    val prefsRepo = userPreferencesRepository ?: remember { UserPreferencesRepository(context.applicationContext) }
    val authRepo = authRepository ?: remember { AuthRepository(context.applicationContext, prefsRepo) }
    val initialSession = remember(authRepo) { authRepo.getInitialSessionState() }
    val session by authRepo.sessionFlow.collectAsState(initial = initialSession)
    val voicePrefs = remember { GeminiVoicePreferences(context.applicationContext) }
    val bugReportRepo = remember { BugReportRepository(context.applicationContext) }
    val otaManager = remember { OtaUpdateManager.getInstance(context.applicationContext) }

    val prefs by prefsRepo.preferencesFlow.collectAsState(initial = UserPreferencesState())
    val voiceId by voicePrefs.selectedVoiceId.collectAsState(initial = GeminiVoiceCatalog.voices.first().id)
    val otaState by otaManager.state.collectAsState()
    val favoriteIds by recipeRepository.favoriteIds.collectAsState(initial = emptySet())
    val recipes by recipeRepository.recipes.collectAsState(initial = emptyList())
    val kidsRecipes by recipeRepository.kidsRecipes.collectAsState(initial = emptyList())
    val currency by shoppingRepository.currency.collectAsState()
    val plan by MealPlanRepository.mealsByDate.collectAsState()

    val cookedRecipes = remember(recipes, kidsRecipes, prefs.cookedRecipeIds) {
        (recipes + kidsRecipes).filter { it.id in prefs.cookedRecipeIds }.distinctBy { it.id }.sortedBy { it.name }
    }
    val plannedCount = remember(plan) {
        val today = LocalDate.now().toString()
        plan.filterKeys { it >= today }.values.sumOf { it.size }
    }

    var page by remember { mutableStateOf<ProfilePage?>(null) }
    var sheet by remember { mutableStateOf<ProfileSheet?>(null) }
    var confirmsSignOut by remember { mutableStateOf(false) }
    var confirmsPhotos by remember { mutableStateOf(false) }
    var notice by remember { mutableStateOf<String?>(null) }
    var photoBytes by remember { mutableLongStateOf(0L) }

    // What Android allows can change while the user is in its settings.
    var notificationsOn by remember { mutableStateOf(true) }
    var isPromoted by remember { mutableStateOf(true) }
    var wakesScreen by remember { mutableStateOf(true) }
    var alarmSound by remember { mutableStateOf<String?>("") }
    DisposableEffect(lifecycleOwner) {
        fun refresh() {
            notificationsOn = NotificationManagerCompat.from(context).areNotificationsEnabled()
            isPromoted = canPromote(context)
            wakesScreen = canWakeScreen(context)
            scope.launch { alarmSound = withContext(Dispatchers.IO) { alarmSoundName(context) } }
        }
        refresh()
        val observer = LifecycleEventObserver { _, event -> if (event == Lifecycle.Event.ON_RESUME) refresh() }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val photoFolder = remember { context.cacheDir.resolve("coil_image_cache") }
    LaunchedEffect(Unit) {
        photoBytes = withContext(Dispatchers.IO) { computeDirectoryBytes(photoFolder) }
        if (otaState.status == OtaStatus.IDLE) otaManager.checkForUpdates()
    }
    LaunchedEffect(openUpdates) {
        if (openUpdates) {
            page = ProfilePage.UPDATE
            onUpdatesOpened()
        }
    }
    LaunchedEffect(notice) {
        if (notice != null) {
            delay(3200L)
            notice = null
        }
    }
    LaunchedEffect(page) { dismissKeyboard() }
    BackHandler(enabled = page != null) {
        haptics.navigationTap()
        page = null
    }

    fun openSettings(intent: Intent) {
        haptics.navigationTap()
        runCatching { context.startActivity(intent) }
    }
    fun open(target: ProfileSheet) {
        haptics.navigationTap()
        sheet = target
    }
    val notificationSettings = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)

    Box(
        Modifier
            .fillMaxSize()
            .background(palette.canvas)
    ) {
        AnimatedContent(
            targetState = page,
            transitionSpec = {
                val forward = if (targetState != null) 1 else -1
                (slideInHorizontally(tween(260)) { it / 5 * forward } + fadeIn(tween(200))) togetherWith
                    (slideOutHorizontally(tween(240)) { -it / 8 * forward } + fadeOut(tween(160)))
            },
            label = "profilePage"
        ) { shown ->
            val scroll = rememberScrollState()
            Column(Modifier.fillMaxSize()) {
                ProfileTopBar(
                    title = when (shown) {
                        null -> tr("Profil", "Profile", "Perfil")
                        ProfilePage.UPDATE -> tr("Mise à jour", "Update", "Actualización")
                        ProfilePage.SUPPORT -> tr("Aide et contact", "Help and contact", "Ayuda y contacto")
                        ProfilePage.ABOUT -> tr("Confidentialité et mentions", "Privacy and legal", "Privacidad y avisos")
                    },
                    showDivider = scroll.value > 6,
                    palette = palette,
                    onBack = {
                        haptics.navigationTap()
                        if (shown == null) onBack() else page = null
                    }
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(scroll, flingBehavior = rememberSmoothFlingBehavior())
                        .navigationBarsPadding()
                        .padding(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(if (shown == null) 24.dp else 16.dp)
                ) {
                    when (shown) {
                        ProfilePage.UPDATE -> UpdatePage(otaState, otaManager, palette)

                        ProfilePage.SUPPORT -> BugReportSubPage(
                            bugReportRepository = bugReportRepo,
                            userPrefs = prefs,
                            authSession = session,
                            isDark = isDark,
                            canvasColor = palette.canvas,
                            cardColor = palette.card,
                            subtleSurfaceColor = palette.subtleSurface,
                            borderColor = palette.border,
                            titleColor = palette.title,
                            bodyColor = palette.body,
                            mutedColor = palette.muted,
                            onReportSubmitted = { notice = it }
                        )

                        ProfilePage.ABOUT -> PrivacyAndAboutSubPage(
                            isDark = isDark,
                            canvasColor = palette.canvas,
                            cardColor = palette.card,
                            subtleSurfaceColor = palette.subtleSurface,
                            borderColor = palette.border,
                            titleColor = palette.title,
                            bodyColor = palette.body,
                            mutedColor = palette.muted,
                            notificationsEnabled = notificationsOn,
                            fullScreenIntentEnabled = wakesScreen
                        )

                        null -> {
                            IdentityCard(
                                name = prefs.displayName,
                                email = session.email,
                                avatarUrl = prefs.avatarUrl,
                                favorites = favoriteIds.size,
                                cooked = cookedRecipes.size,
                                planned = plannedCount,
                                onOpenAccount = onNavigateToAccountProfile,
                                onOpenFavorites = onNavigateToFavorites,
                                onOpenCooked = { open(ProfileSheet.COOKED) },
                                onOpenPlanner = onNavigateToPlanner
                            )

                            SettingsGroup(
                                tr("En cuisine", "In the kitchen", "En la cocina"), palette,
                                listOf(
                                    {
                                        SettingsStepperRow(
                                            title = tr("Nombre de personnes", "Number of people", "Número de personas"),
                                            detail = tr("Quantités à l'ouverture d'une recette", "Quantities when a recipe opens", "Cantidades al abrir una receta"),
                                            value = prefs.defaultServings,
                                            range = 1..20,
                                            palette = palette,
                                            onChange = { scope.launch { prefsRepo.setDefaultServings(it) } }
                                        )
                                    },
                                    {
                                        val avoided = prefs.avoided
                                        SettingsValueRow(
                                            title = tr("Ingrédients à éviter", "Ingredients to avoid", "Ingredientes que evitar"),
                                            value = if (avoided.isEmpty) tr("Aucun", "None", "Ninguno") else avoided.size.toString(),
                                            detail = (avoided.foods.sortedBy { it.ordinal }.map { it.label(lang) } + avoided.ingredients.sorted())
                                                .takeIf { it.isNotEmpty() }?.joinToString(", "),
                                            isSelect = true,
                                            palette = palette,
                                            modifier = Modifier.tipAnchor(AppTip.PROFILE_AVOID),
                                            onClick = { open(ProfileSheet.AVOIDED_FOODS) }
                                        )
                                    },
                                    {
                                        SettingsSwitchRow(
                                            title = tr("Proposer des remplacements", "Suggest substitutes", "Proponer sustitutos"),
                                            detail = tr("Pour les produits difficiles à trouver hors d'Afrique", "For products hard to find outside Africa", "Para productos difíciles de encontrar fuera de África"),
                                            checked = prefs.diasporaSubstitutesFirst,
                                            palette = palette,
                                            onChange = { scope.launch { prefsRepo.setDiasporaSubstitutesFirst(it) } }
                                        )
                                    },
                                    {
                                        SettingsSwitchRow(
                                            title = tr("Garder l'écran allumé", "Keep the screen on", "Mantener la pantalla encendida"),
                                            detail = tr("Tant qu'une recette est ouverte", "While a recipe is open", "Mientras una receta está abierta"),
                                            checked = prefs.keepScreenOnInRecipe,
                                            palette = palette,
                                            onChange = { scope.launch { prefsRepo.setKeepScreenOnInRecipe(it) } }
                                        )
                                    },
                                    {
                                        SettingsValueRow(
                                            title = tr("Devise du marché", "Market currency", "Moneda del mercado"),
                                            value = currency.settingLabel(lang),
                                            isSelect = true,
                                            palette = palette,
                                            modifier = Modifier.tipAnchor(AppTip.PROFILE_CURRENCY),
                                            onClick = { open(ProfileSheet.CURRENCY) }
                                        )
                                    }
                                )
                            )

                            SettingsGroup(
                                tr("Minuteur et voix", "Timer and voice", "Temporizador y voz"), palette,
                                buildList {
                                    add {
                                        SettingsValueRow(
                                            title = tr("Notifications", "Notifications", "Notificaciones"),
                                            value = if (notificationsOn) tr("Activées", "On", "Activadas") else tr("À activer", "Turn on", "Activar"),
                                            detail = if (notificationsOn) null else {
                                                tr("Sans elles, le minuteur ne peut pas vous prévenir", "Without them, the timer cannot alert you", "Sin ellas, el temporizador no puede avisarte")
                                            },
                                            highlighted = !notificationsOn,
                                            palette = palette,
                                            onClick = { openSettings(notificationSettings) }
                                        )
                                    }
                                    if (notificationsOn && !isPromoted) add {
                                        SettingsValueRow(
                                            title = tr("Minuteur dans la barre d'état", "Timer in the status bar", "Temporizador en la barra de estado"),
                                            value = tr("À activer", "Turn on", "Activar"),
                                            highlighted = true,
                                            palette = palette,
                                            onClick = { openSettings(CookingTimerService.buildPromotedNotificationSettingsIntent(context)) }
                                        )
                                    }
                                    if (notificationsOn) add {
                                        SettingsValueRow(
                                            title = tr("Son de fin de cuisson", "End of cooking sound", "Sonido de fin de cocción"),
                                            value = alarmSound ?: tr("Silencieux", "Silent", "Silencio"),
                                            palette = palette,
                                            onClick = {
                                                CookingTimerService.ensureChannels(context)
                                                openSettings(
                                                    Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS)
                                                        .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                                        .putExtra(Settings.EXTRA_CHANNEL_ID, CookingTimerService.CHANNEL_ALARM_ID)
                                                )
                                            }
                                        )
                                    }
                                    add {
                                        SettingsSwitchRow(
                                            title = tr("Vibrer en fin de cuisson", "Vibrate when cooking ends", "Vibrar al terminar la cocción"),
                                            checked = prefs.timerVibrationEnabled,
                                            palette = palette,
                                            onChange = { scope.launch { prefsRepo.setTimerVibrationEnabled(it) } }
                                        )
                                    }
                                    add {
                                        SettingsValueRow(
                                            title = tr("Vitesse du guide vocal", "Voice guide speed", "Velocidad de la guía de voz"),
                                            value = prefs.guideSpeed.label(lang),
                                            palette = palette,
                                            onClick = { open(ProfileSheet.GUIDE_SPEED) }
                                        )
                                    }
                                    add {
                                        SettingsValueRow(
                                            title = tr("Voix du Chef IA", "AI Chef voice", "Voz del Chef IA"),
                                            value = GeminiVoiceCatalog.byId(voiceId).displayName,
                                            palette = palette,
                                            onClick = { open(ProfileSheet.CHEF_VOICE) }
                                        )
                                    }
                                }
                            )

                            SettingsGroup(
                                tr("Affichage", "Display", "Pantalla"), palette,
                                listOf(
                                    {
                                        SettingsSegmentRow(
                                            title = tr("Thème", "Theme", "Tema"),
                                            options = AppThemeMode.entries.map { translateThemeLabel(it.id, lang) },
                                            selectedIndex = AppThemeMode.entries.indexOf(prefs.themeMode),
                                            palette = palette,
                                            onSelect = { scope.launch { prefsRepo.setThemeMode(AppThemeMode.entries[it]) } }
                                        )
                                    },
                                    {
                                        SettingsValueRow(
                                            title = tr("Langue", "Language", "Idioma"),
                                            value = prefs.language.label,
                                            palette = palette,
                                            onClick = { open(ProfileSheet.LANGUAGE) }
                                        )
                                    },
                                    {
                                        SettingsSwitchRow(
                                            title = tr("Faire défiler les plats de l'accueil", "Rotate the dishes on the home page", "Pasar los platos del inicio"),
                                            checked = prefs.carouselAutoScroll,
                                            palette = palette,
                                            onChange = { scope.launch { prefsRepo.setCarouselAutoScroll(it) } }
                                        )
                                    }
                                )
                            )

                            val hasUpdate = otaState.status == OtaStatus.UPDATE_AVAILABLE || otaState.status == OtaStatus.READY_TO_INSTALL
                            SettingsGroup(
                                tr("Application", "App", "Aplicación"), palette,
                                buildList {
                                    add {
                                        SettingsValueRow(
                                            title = tr("Mise à jour", "Update", "Actualización"),
                                            value = when (otaState.status) {
                                                OtaStatus.UPDATE_AVAILABLE -> tr("Disponible", "Available", "Disponible")
                                                OtaStatus.READY_TO_INSTALL -> tr("À installer", "Ready to install", "Lista")
                                                OtaStatus.DOWNLOADING -> "${(otaState.progress * 100).toInt()} %"
                                                OtaStatus.UP_TO_DATE -> tr("À jour", "Up to date", "Al día")
                                                else -> ""
                                            },
                                            detail = "Version ${BuildConfig.VERSION_NAME}",
                                            highlighted = hasUpdate,
                                            palette = palette,
                                            modifier = Modifier.tipAnchor(AppTip.PROFILE_UPDATE),
                                            onClick = {
                                                haptics.navigationTap()
                                                page = ProfilePage.UPDATE
                                            }
                                        )
                                    }
                                    add {
                                        SettingsValueRow(
                                            title = tr("Photos enregistrées", "Saved photos", "Fotos guardadas"),
                                            value = formatStorageSize(photoBytes),
                                            detail = tr("Pour revoir les plats sans connexion", "To see the dishes offline", "Para ver los platos sin conexión"),
                                            palette = palette,
                                            onClick = {
                                                haptics.navigationTap()
                                                if (photoBytes > 0L) confirmsPhotos = true
                                            }
                                        )
                                    }
                                    if (appTips != null) add {
                                        SettingsSwitchRow(
                                            title = tr("Astuces", "Tips", "Consejos"),
                                            detail = tr(
                                                "Des bulles présentent les fonctions au fil des écrans",
                                                "Bubbles introduce the features as you go",
                                                "Unos globos presentan las funciones pantalla a pantalla"
                                            ),
                                            checked = appTips.isOn,
                                            palette = palette,
                                            onChange = { on -> if (on) appTips.replay() else appTips.turnOff() }
                                        )
                                    }
                                    add {
                                        SettingsValueRow(
                                            title = tr("Aide et contact", "Help and contact", "Ayuda y contacto"),
                                            palette = palette,
                                            onClick = {
                                                haptics.navigationTap()
                                                page = ProfilePage.SUPPORT
                                            }
                                        )
                                    }
                                    add {
                                        SettingsValueRow(
                                            title = tr("Confidentialité et mentions", "Privacy and legal", "Privacidad y avisos"),
                                            palette = palette,
                                            onClick = {
                                                haptics.navigationTap()
                                                page = ProfilePage.ABOUT
                                            }
                                        )
                                    }
                                }
                            )

                            Surface(
                                shape = RoundedCornerShape(24.dp),
                                color = palette.card,
                                border = BorderStroke(1.dp, palette.border),
                                modifier = Modifier.tipAnchor(AppTip.PROFILE_ONE_DEVICE).fillMaxWidth()
                            ) {
                                Text(
                                    text = if (session.isAuthenticated) {
                                        tr("Se déconnecter", "Sign out", "Cerrar sesión")
                                    } else {
                                        tr("Se connecter", "Sign in", "Iniciar sesión")
                                    },
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = afroReadableAccent(),
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier
                                        .clickable(role = Role.Button) {
                                            haptics.navigationTap()
                                            if (session.isAuthenticated) confirmsSignOut = true else onNavigateToLogin()
                                        }
                                        .padding(vertical = 18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Outlives the message, so that it slides away with its text.
        var lastNotice by remember { mutableStateOf("") }
        notice?.let { lastNotice = it }
        AnimatedVisibility(
            visible = notice != null,
            enter = slideInVertically { it / 2 } + fadeIn(),
            exit = slideOutVertically { it / 2 } + fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 16.dp)
        ) {
            AfroNoticeBar(text = lastNotice, action = null, onAction = {})
        }
    }

    val close = { sheet = null }
    when (sheet) {
        ProfileSheet.AVOIDED_FOODS -> AvoidedFoodsSheet(
            avoided = prefs.avoided,
            ingredientNames = remember(recipes, kidsRecipes) { (recipes + kidsRecipes).flatMap { recipe -> recipe.ingredients.map { it.name } } },
            palette = palette,
            onChange = { scope.launch { prefsRepo.setAvoided(it) } },
            onDismiss = close
        )

        ProfileSheet.COOKED -> CookedRecipesSheet(
            recipes = cookedRecipes,
            palette = palette,
            onOpen = {
                close()
                onNavigateToRecipeDetail(it.id)
            },
            onDismiss = close
        )

        ProfileSheet.CURRENCY -> CurrencySheet(
            selected = currency,
            palette = palette,
            onSelect = shoppingRepository::setCurrency,
            onDismiss = close
        )

        ProfileSheet.GUIDE_SPEED -> SettingChoiceSheet(
            title = tr("Vitesse du guide vocal", "Voice guide speed", "Velocidad de la guía de voz"),
            detail = tr("Pour la lecture des étapes à voix haute.", "When the steps are read aloud.", "Para la lectura de los pasos en voz alta."),
            choices = GuideSpeed.entries.map { SettingChoice(it.label(lang)) },
            selectedIndex = prefs.guideSpeed.ordinal,
            palette = palette,
            onDismiss = close,
            onSelect = { scope.launch { prefsRepo.setGuideSpeed(GuideSpeed.entries[it]) } }
        )

        ProfileSheet.CHEF_VOICE -> SettingChoiceSheet(
            title = tr("Voix du Chef IA", "AI Chef voice", "Voz del Chef IA"),
            choices = GeminiVoiceCatalog.voices.map { SettingChoice(it.displayName, it.tagline) },
            selectedIndex = GeminiVoiceCatalog.voices.indexOfFirst { it.id == voiceId },
            palette = palette,
            onDismiss = close,
            onSelect = { scope.launch { voicePrefs.setSelectedVoice(GeminiVoiceCatalog.voices[it].id) } }
        )

        ProfileSheet.LANGUAGE -> SettingChoiceSheet(
            title = tr("Langue", "Language", "Idioma"),
            detail = tr("Les recettes restent en français.", "Recipes stay in French.", "Las recetas siguen en francés."),
            choices = AppLanguage.entries.map { SettingChoice(it.label) },
            selectedIndex = prefs.language.ordinal,
            palette = palette,
            onDismiss = close,
            onSelect = { scope.launch { prefsRepo.setLanguage(AppLanguage.entries[it]) } }
        )

        null -> Unit
    }

    if (confirmsPhotos) {
        ProfileConfirmDialog(
            title = tr("Supprimer les photos enregistrées ?", "Delete the saved photos?", "¿Eliminar las fotos guardadas?"),
            text = tr(
                "Vous libérez ${formatStorageSize(photoBytes)}. Les photos se rechargeront quand vous ouvrirez les recettes avec une connexion.",
                "You free up ${formatStorageSize(photoBytes)}. Photos load again when you open recipes online.",
                "Liberas ${formatStorageSize(photoBytes)}. Las fotos se cargarán de nuevo al abrir las recetas con conexión."
            ),
            action = tr("Supprimer", "Delete", "Eliminar"),
            palette = palette,
            onDismiss = { confirmsPhotos = false },
            onConfirm = {
                confirmsPhotos = false
                scope.launch {
                    photoBytes = withContext(Dispatchers.IO) {
                        runCatching { context.imageLoader.diskCache?.clear() }
                        runCatching { context.imageLoader.memoryCache?.clear() }
                        computeDirectoryBytes(photoFolder)
                    }
                    notice = trLang(lang, "Photos supprimées", "Photos deleted", "Fotos eliminadas")
                }
            }
        )
    }

    if (confirmsSignOut) {
        ProfileConfirmDialog(
            title = tr("Se déconnecter ?", "Sign out?", "¿Cerrar sesión?"),
            text = tr(
                "Vos favoris et votre liste de courses restent enregistrés sur votre compte. Il faudra vous reconnecter pour utiliser Kokot.",
                "Your favourites and shopping list stay saved on your account. You will need to sign in again to use Kokot.",
                "Tus favoritos y tu lista de la compra quedan guardados en tu cuenta. Tendrás que iniciar sesión de nuevo para usar Kokot."
            ),
            action = tr("Se déconnecter", "Sign out", "Cerrar sesión"),
            palette = palette,
            onDismiss = { confirmsSignOut = false },
            onConfirm = {
                confirmsSignOut = false
                scope.launch {
                    authRepo.signOut()
                    onNavigateToLogin()
                }
            }
        )
    }
}

private fun GuideSpeed.label(lang: AppLanguage): String = when (this) {
    GuideSpeed.SLOW -> trLang(lang, "Lente", "Slow", "Lenta")
    GuideSpeed.NORMAL -> trLang(lang, "Normale", "Normal", "Normal")
    GuideSpeed.FAST -> trLang(lang, "Rapide", "Fast", "Rápida")
}

@Composable
private fun ProfileTopBar(title: String, showDivider: Boolean, palette: ProfilePalette, onBack: () -> Unit) {
    Column {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    painter = painterResource(R.drawable.ic_solar_arrow_left_linear),
                    contentDescription = tr("Retour", "Back", "Volver"),
                    tint = palette.title,
                    modifier = Modifier.size(22.dp)
                )
            }
            Text(
                text = title,
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold,
                color = palette.title,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.nexaTitleEmphasis()
            )
        }
        HorizontalDivider(color = if (showDivider) palette.border else Color.Transparent)
    }
}

@Composable
internal fun ProfileConfirmDialog(
    title: String,
    text: String,
    action: String,
    palette: ProfilePalette,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        containerColor = palette.card,
        title = { Text(title, fontSize = 18.sp, lineHeight = 23.sp, fontWeight = FontWeight.ExtraBold, color = palette.title) },
        text = { Text(text, fontSize = 14.sp, lineHeight = 20.sp, color = palette.muted) },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(tr("Annuler", "Cancel", "Cancelar"), color = palette.muted, fontWeight = FontWeight.Bold)
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm) { Text(action, color = afroReadableAccent(), fontWeight = FontWeight.ExtraBold) }
        }
    )
}
