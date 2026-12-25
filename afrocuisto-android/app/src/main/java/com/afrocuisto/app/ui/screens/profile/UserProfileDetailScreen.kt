package com.afrocuisto.app.ui.screens.profile

import com.afrocuisto.app.data.repository.LocalAccountData
import com.afrocuisto.app.data.repository.AccountDeletion
import androidx.compose.ui.semantics.Role
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.foundation.selection.toggleable
import android.content.ContextWrapper
import android.content.Context
import android.app.Activity
import com.afrocuisto.app.ui.components.AfroSheet
import com.afrocuisto.app.ui.theme.afroScrim
import com.afrocuisto.app.ui.components.EditorialSearchButton
import com.afrocuisto.app.ui.components.EditorialSearchReveal
import com.afrocuisto.app.ui.theme.AfroDarkBody
import com.afrocuisto.app.ui.theme.md_theme_dark_onSurfaceVariant
import com.afrocuisto.app.ui.theme.md_theme_dark_onSurface
import com.afrocuisto.app.ui.theme.md_theme_dark_outline
import com.afrocuisto.app.ui.theme.md_theme_dark_surfaceVariant
import com.afrocuisto.app.ui.theme.md_theme_dark_surface
import com.afrocuisto.app.ui.theme.md_theme_dark_background
import com.afrocuisto.app.ui.theme.LikeRed
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.afrocuisto.app.R
import com.afrocuisto.app.data.repository.AuthRepository
import com.afrocuisto.app.data.repository.AuthResult
import com.afrocuisto.app.data.repository.AuthValidation
import com.afrocuisto.app.data.repository.OtpVerifyResult
import com.afrocuisto.app.data.repository.PasswordResetRequestResult
import com.afrocuisto.app.data.repository.RecipeRepository
import com.afrocuisto.app.data.repository.ShoppingRepository
import com.afrocuisto.app.data.repository.UserPreferencesRepository
import com.afrocuisto.app.data.repository.UserPreferencesState
import com.afrocuisto.app.ui.components.AutoFitButtonText
import com.afrocuisto.app.ui.components.rememberAfroHaptics
import com.afrocuisto.app.ui.components.rememberSmoothFlingBehavior
import com.afrocuisto.app.ui.i18n.tr
import com.afrocuisto.app.ui.theme.AfroCrimson
import com.afrocuisto.app.ui.theme.AfroOrange
import com.afrocuisto.app.ui.theme.ExpressivePillShape
import com.afrocuisto.app.ui.theme.afroReadableAccent
import com.afrocuisto.app.ui.theme.isAfroDarkTheme
import com.afrocuisto.app.ui.theme.nexaTitleEmphasis
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.Normalizer

private data class UserDetailPalette(
    val canvas: Color,
    val card: Color,
    val subtleSurface: Color,
    val border: Color,
    val title: Color,
    val body: Color,
    val muted: Color
)

@Composable
private fun rememberUserDetailPalette(isDark: Boolean): UserDetailPalette {
    return remember(isDark) {
        if (isDark) {
            UserDetailPalette(
                canvas = md_theme_dark_background,
                card = md_theme_dark_surface,
                subtleSurface = md_theme_dark_surfaceVariant,
                border = md_theme_dark_outline,
                title = md_theme_dark_onSurface,
                body = AfroDarkBody,
                muted = md_theme_dark_onSurfaceVariant
            )
        } else {
            UserDetailPalette(
                canvas = Color(0xFFF8F9FA),
                card = Color(0xFFFFFFFF),
                subtleSurface = Color(0xFFF8FAFC),
                border = Color(0xFFE2E8F0),
                title = Color(0xFF1E1E2D),
                body = Color(0xFF475569),
                muted = Color(0xFF64748B)
            )
        }
    }
}

private val AFRICAN_COUNTRIES = listOf(
    "🇩🇿 Algérie",
    "🇦🇴 Angola",
    "🇧🇯 Bénin",
    "🇧🇼 Botswana",
    "🇧🇫 Burkina Faso",
    "🇧🇮 Burundi",
    "🇨🇲 Cameroun",
    "🇨🇻 Cap-Vert",
    "🇨🇫 Centrafrique",
    "🇰🇲 Comores",
    "🇨🇬 Congo",
    "🇨🇩 Congo (RDC)",
    "🇨🇮 Côte d'Ivoire",
    "🇩🇯 Djibouti",
    "🇪🇬 Égypte",
    "🇪🇷 Érythrée",
    "🇸🇿 Eswatini",
    "🇪🇹 Éthiopie",
    "🇬🇦 Gabon",
    "🇬🇲 Gambie",
    "🇬🇭 Ghana",
    "🇬🇳 Guinée",
    "🇬🇼 Guinée-Bissau",
    "🇬🇶 Guinée équatoriale",
    "🇰🇪 Kenya",
    "🇱🇸 Lesotho",
    "🇱🇷 Libéria",
    "🇱🇾 Libye",
    "🇲🇬 Madagascar",
    "🇲🇼 Malawi",
    "🇲🇱 Mali",
    "🇲🇦 Maroc",
    "🇲🇺 Maurice",
    "🇲🇷 Mauritanie",
    "🇲🇿 Mozambique",
    "🇳🇦 Namibie",
    "🇳🇪 Niger",
    "🇳🇬 Nigeria",
    "🇺🇬 Ouganda",
    "🇷🇼 Rwanda",
    "🇸🇹 Sao Tomé-et-Principe",
    "🇸🇳 Sénégal",
    "🇸🇨 Seychelles",
    "🇸🇱 Sierra Leone",
    "🇸🇴 Somalie",
    "🇸🇩 Soudan",
    "🇸🇸 Soudan du Sud",
    "🇹🇿 Tanzanie",
    "🇹🇩 Tchad",
    "🇹🇬 Togo",
    "🇹🇳 Tunisie",
    "🇿🇲 Zambie",
    "🇿🇼 Zimbabwe"
)

private fun normalizeCountrySearch(value: String): String =
    Normalizer.normalize(value, Normalizer.Form.NFD)
        .replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
        .lowercase()


private enum class ProfileFieldEditTarget {
    NAME,
    ROLE,
    TERROIR,
    BIO
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun UserProfileDetailScreen(
    onBack: () -> Unit,
    onNavigateToLogin: () -> Unit = {},
    userPreferencesRepository: UserPreferencesRepository? = null,
    authRepository: AuthRepository? = null
) {
    val context = LocalContext.current
    val afroHaptics = rememberAfroHaptics()
    val coroutineScope = rememberCoroutineScope()
    val isDark = isAfroDarkTheme()
    val palette = rememberUserDetailPalette(isDark)

    val prefsRepo = userPreferencesRepository ?: remember { UserPreferencesRepository(context.applicationContext) }
    val authRepo = authRepository ?: remember { AuthRepository(context.applicationContext, prefsRepo) }
    val userPrefs by prefsRepo.preferencesFlow.collectAsState(initial = UserPreferencesState())
    val initialAuthSession = remember(authRepo) { authRepo.getInitialSessionState() }
    val authSession by authRepo.sessionFlow.collectAsState(initial = initialAuthSession)

    var feedbackMessage by remember { mutableStateOf<String?>(null) }
    var activeFieldEdit by remember { mutableStateOf<ProfileFieldEditTarget?>(null) }
    var showChangePasswordSheet by remember { mutableStateOf(false) }
    var showRemoveAvatarDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var isDeletingAccount by remember { mutableStateOf(false) }

    LaunchedEffect(feedbackMessage) {
        if (feedbackMessage != null) {
            delay(3200)
            feedbackMessage = null
        }
    }

    val photoUpdatedMsg = tr("Photo de profil mise à jour", "Profile photo updated", "Foto de perfil actualizada")
    val photoRemovedMsg = tr("Photo de profil supprimée", "Profile photo removed", "Foto de perfil eliminada")
    val profileUpdatedMsg = tr("Profil mis à jour", "Profile updated", "Perfil actualizado")

    val avatarPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            coroutineScope.launch {
                val imported = prefsRepo.importAvatar(uri)
                if (imported != null) {
                    val finalAvatarUrl = if (authSession.isAuthenticated) {
                        authRepo.uploadAvatarToRemote(imported) ?: imported
                    } else {
                        imported
                    }
                    prefsRepo.updateIdentity(
                        displayName = userPrefs.displayName,
                        roleTitle = userPrefs.roleTitle,
                        bio = userPrefs.bio,
                        favoriteTerroir = userPrefs.favoriteTerroir,
                        avatarUrl = finalAvatarUrl
                    )
                    if (authSession.isAuthenticated && finalAvatarUrl.startsWith("https://")) {
                        authRepo.syncIdentityToRemote(
                            displayName = userPrefs.displayName,
                            favoriteTerroir = userPrefs.favoriteTerroir,
                            bio = userPrefs.bio,
                            avatarUrl = finalAvatarUrl
                        )
                    }
                    afroHaptics.actionSuccess()
                    feedbackMessage = photoUpdatedMsg
                }
            }
        }
    }

    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.canvas)
    ) {
        // Top Header
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(palette.canvas)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = {
                        afroHaptics.navigationTap()
                        onBack()
                    }) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_solar_arrow_left_linear),
                            contentDescription = tr("Retour", "Back", "Volver"),
                            tint = palette.title,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Text(
                        text = tr("Profil et compte", "Profile and account", "Perfil y cuenta"),
                        fontSize = 19.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = palette.title,
                        modifier = Modifier.nexaTitleEmphasis()
                    )
                }

            }
            if (scrollState.value > 8) {
                HorizontalDivider(thickness = 1.dp, color = palette.border)
            }
        }

        // Scrollable Body
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(
                    state = scrollState,
                    flingBehavior = rememberSmoothFlingBehavior()
                )
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Spacer(modifier = Modifier.height(2.dp))

            AnimatedVisibility(
                visible = feedbackMessage != null,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    color = AfroCrimson.copy(alpha = if (isDark) 0.18f else 0.12f),
                    border = BorderStroke(1.dp, AfroCrimson.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_solar_check_linear),
                            contentDescription = null,
                            tint = afroReadableAccent(),
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = feedbackMessage.orEmpty(),
                            color = palette.title,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // 1. Hero Avatar & Identity Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = palette.card),
                border = BorderStroke(1.dp, palette.border),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(92.dp)
                            .clickable {
                                afroHaptics.selectionTick()
                                avatarPicker.launch("image/*")
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(88.dp)
                                .clip(CircleShape)
                                .background(
                                    if (userPrefs.avatarUrl.isNotBlank()) {
                                        AfroOrange.copy(alpha = 0.12f)
                                    } else {
                                        palette.subtleSurface
                                    },
                                    CircleShape
                                )
                                .border(
                                    width = if (userPrefs.avatarUrl.isNotBlank()) 2.dp else 1.5.dp,
                                    color = if (userPrefs.avatarUrl.isNotBlank()) AfroOrange else palette.border,
                                    shape = CircleShape
                                )
                                .padding(3.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            if (userPrefs.avatarUrl.isNotBlank()) {
                                AsyncImage(
                                    model = userPrefs.avatarUrl,
                                    contentDescription = userPrefs.displayName,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(CircleShape)
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(CircleShape)
                                        .background(palette.canvas),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        painter = painterResource(id = R.drawable.ic_solar_user_circle_linear),
                                        contentDescription = tr("Aucune photo de profil", "No profile photo", "Sin foto de perfil"),
                                        tint = palette.muted.copy(alpha = 0.72f),
                                        modifier = Modifier.size(46.dp)
                                    )
                                }
                            }
                        }

                        Surface(
                            shape = CircleShape,
                            color = AfroOrange,
                            border = BorderStroke(2.dp, palette.card),
                            modifier = Modifier
                                .size(28.dp)
                                .align(Alignment.BottomEnd)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_solar_gallery_linear),
                                    contentDescription = tr("Changer la photo", "Change photo", "Cambiar foto"),
                                    tint = Color.White,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = userPrefs.displayName,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = palette.title,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (authSession.isAuthenticated && authSession.email.isNotBlank()) {
                                authSession.email
                            } else {
                                userPrefs.favoriteTerroir
                            },
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = palette.muted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = ExpressivePillShape,
                            color = palette.subtleSurface,
                            border = BorderStroke(1.dp, palette.border),
                            modifier = Modifier
                                .clip(ExpressivePillShape)
                                .clickable {
                                    afroHaptics.selectionTick()
                                    avatarPicker.launch("image/*")
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_solar_gallery_linear),
                                    contentDescription = null,
                                    tint = afroReadableAccent(),
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = tr("Changer la photo", "Change photo", "Cambiar foto"),
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.title
                                )
                            }
                        }

                        if (userPrefs.avatarUrl.isNotBlank()) {
                            Surface(
                                shape = ExpressivePillShape,
                                color = palette.subtleSurface,
                                border = BorderStroke(1.dp, palette.border),
                                modifier = Modifier
                                    .clip(ExpressivePillShape)
                                    .clickable {
                                        afroHaptics.navigationTap()
                                        showRemoveAvatarDialog = true
                                    }
                            ) {
                                Text(
                                    text = tr("Supprimer", "Remove", "Eliminar"),
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.muted,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }
            }

            // 2. Personal Information Section (each field has an explicit Edit button)
            UserDetailCategory(
                label = tr("Votre profil", "Your profile", "Tu perfil"),
                palette = palette
            ) {
                EditableProfileRow(
                    iconRes = R.drawable.ic_solar_user_circle_linear,
                    label = tr("Nom affiché", "Display name", "Nombre visible"),
                    value = userPrefs.displayName,
                    palette = palette,
                    onEdit = {
                        afroHaptics.navigationTap()
                        activeFieldEdit = ProfileFieldEditTarget.NAME
                    }
                )
                HorizontalDivider(color = palette.border)
                EditableProfileRow(
                    iconRes = R.drawable.ic_solar_star_linear,
                    label = tr("Titre dans la communauté", "Community title", "Título en la comunidad"),
                    value = userPrefs.roleTitle,
                    palette = palette,
                    onEdit = {
                        afroHaptics.navigationTap()
                        activeFieldEdit = ProfileFieldEditTarget.ROLE
                    }
                )
                HorizontalDivider(color = palette.border)
                EditableProfileRow(
                    iconRes = R.drawable.ic_solar_globe_linear,
                    label = tr("Pays de cuisine préféré", "Favourite cuisine", "Cocina preferida"),
                    value = userPrefs.favoriteTerroir,
                    palette = palette,
                    onEdit = {
                        afroHaptics.navigationTap()
                        activeFieldEdit = ProfileFieldEditTarget.TERROIR
                    }
                )
                HorizontalDivider(color = palette.border)
                EditableProfileRow(
                    iconRes = R.drawable.ic_solar_pen_linear,
                    label = tr("Présentation", "About you", "Presentación"),
                    value = userPrefs.bio.ifBlank { tr("Rien pour le moment", "Nothing yet", "Nada por ahora") },
                    palette = palette,
                    maxLines = 2,
                    onEdit = {
                        afroHaptics.navigationTap()
                        activeFieldEdit = ProfileFieldEditTarget.BIO
                    }
                )
            }

            // 3. Account & Security Section (Email, Password, Account ID)
            UserDetailCategory(
                label = tr("Connexion", "Sign-in", "Inicio de sesión"),
                palette = palette
            ) {
                ReadOnlyProfileRow(
                    iconRes = R.drawable.ic_solar_letter_linear,
                    label = tr("Adresse e-mail", "Email address", "Correo electrónico"),
                    value = if (authSession.isAuthenticated) {
                        authSession.email.ifBlank { "—" }
                    } else {
                        tr("Non connecté (mode local)", "Not signed in (local mode)", "No conectado (modo local)")
                    },
                    palette = palette
                )

                HorizontalDivider(color = palette.border)

                if (authSession.isAuthenticated) {
                    EditableProfileRow(
                        iconRes = R.drawable.ic_solar_lock_password_linear,
                        label = tr("Mot de passe", "Password", "Contraseña"),
                        value = "••••••••••••",
                        actionLabel = tr("Modifier", "Change", "Cambiar"),
                        palette = palette,
                        onEdit = {
                            afroHaptics.navigationTap()
                            showChangePasswordSheet = true
                        }
                    )
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tr("Mot de passe & Synchronisation", "Password & Sync", "Contraseña y Sincronización"),
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.title
                            )
                            Text(
                                text = tr(
                                    "Connectez-vous pour gérer votre mot de passe et sauvegarder votre profil",
                                    "Sign in to manage your password and sync your profile",
                                    "Inicia sesión para gestionar tu contraseña"
                                ),
                                fontSize = 12.sp,
                                color = palette.muted
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Button(
                            onClick = {
                                afroHaptics.navigationTap()
                                onNavigateToLogin()
                            },
                            shape = ExpressivePillShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AfroOrange,
                                contentColor = Color.White
                            ),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = tr("Connexion", "Sign in", "Entrar"),
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            if (authSession.isAuthenticated) {
                Text(
                    text = tr("Supprimer mon compte", "Delete my account", "Eliminar mi cuenta"),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = afroReadableAccent(),
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .clip(ExpressivePillShape)
                        .clickable {
                            afroHaptics.navigationTap()
                            showDeleteDialog = true
                        }
                        .padding(horizontal = 18.dp, vertical = 14.dp)
                )
            }

            Spacer(modifier = Modifier.height(36.dp))
        }
    }

    // Field Edit Bottom Sheet
    val currentTarget = activeFieldEdit
    if (currentTarget != null) {
        SingleFieldEditBottomSheet(
            target = currentTarget,
            userPrefs = userPrefs,
            palette = palette,
            onDismiss = { activeFieldEdit = null },
            onSave = { updatedName, updatedRole, updatedTerroir, updatedBio ->
                coroutineScope.launch {
                    prefsRepo.updateIdentity(
                        displayName = updatedName,
                        roleTitle = updatedRole,
                        bio = updatedBio,
                        favoriteTerroir = updatedTerroir,
                        avatarUrl = userPrefs.avatarUrl
                    )
                    authRepo.syncIdentityToRemote(
                        displayName = updatedName,
                        favoriteTerroir = updatedTerroir,
                        bio = updatedBio
                    )
                    activeFieldEdit = null
                    afroHaptics.actionSuccess()
                    feedbackMessage = profileUpdatedMsg
                }
            }
        )
    }

    // Password Change Bottom Sheet (OTP Email Verification Flow)
    if (showChangePasswordSheet) {
        ChangePasswordBottomSheet(
            email = authSession.email,
            displayName = userPrefs.displayName,
            palette = palette,
            onDismiss = { showChangePasswordSheet = false },
            onSendOtp = { authRepo.sendPasswordReset(authSession.email) },
            onVerifyOtp = { otpCode -> authRepo.verifyPasswordResetOtp(authSession.email, otpCode) },
            onCompleteReset = { verifiedToken, newPassword ->
                authRepo.completePasswordResetWithToken(
                    accessToken = verifiedToken,
                    newPassword = newPassword,
                    email = authSession.email
                )
            },
            onSuccess = { message ->
                showChangePasswordSheet = false
                afroHaptics.actionSuccess()
                feedbackMessage = message
            }
        )
    }

    // Remove Avatar Confirmation Dialog
    if (showRemoveAvatarDialog) {
        AlertDialog(
            onDismissRequest = { showRemoveAvatarDialog = false },
            shape = RoundedCornerShape(28.dp),
            containerColor = palette.card,
            title = {
                Text(
                    text = tr("Supprimer la photo de profil ?", "Remove profile photo?", "¿Eliminar foto de perfil?"),
                    fontWeight = FontWeight.ExtraBold,
                    color = palette.title
                )
            },
            text = {
                Text(
                    text = tr(
                        "Votre photo sera remplacée par un emplacement vide. Vous pourrez en choisir une nouvelle à tout moment.",
                        "Your photo will be replaced by an empty placeholder. You can choose a new one anytime.",
                        "Tu foto será reemplazada por un espacio vacío. Podrás elegir una nueva cuando quieras."
                    ),
                    color = palette.body,
                    fontSize = 13.5.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showRemoveAvatarDialog = false
                        coroutineScope.launch {
                            prefsRepo.updateIdentity(
                                displayName = userPrefs.displayName,
                                roleTitle = userPrefs.roleTitle,
                                bio = userPrefs.bio,
                                favoriteTerroir = userPrefs.favoriteTerroir,
                                avatarUrl = ""
                            )
                            if (authSession.isAuthenticated) {
                                authRepo.syncIdentityToRemote(
                                    displayName = userPrefs.displayName,
                                    favoriteTerroir = userPrefs.favoriteTerroir,
                                    bio = userPrefs.bio,
                                    avatarUrl = ""
                                )
                            }
                            afroHaptics.selectionTick()
                            feedbackMessage = photoRemovedMsg
                        }
                    },
                    shape = ExpressivePillShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AfroCrimson,
                        contentColor = Color.White
                    )
                ) {
                    Text(tr("Supprimer", "Remove", "Eliminar"), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showRemoveAvatarDialog = false }) {
                    Text(tr("Annuler", "Cancel", "Cancelar"), color = palette.muted, fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    if (showDeleteDialog) {
        val offline = tr("Hors ligne. Votre compte n'a pas été supprimé.", "Offline. Your account was not deleted.", "Sin conexión. Tu cuenta no se ha eliminado.")
        val signInAgain = tr("Session expirée. Reconnectez-vous pour supprimer votre compte.", "Session expired. Sign in again to delete your account.", "Sesión caducada. Vuelve a entrar para eliminar tu cuenta.")
        val adminAccount = tr("Ce compte gère l'administration de Kokot. Il ne peut pas être supprimé ici.", "This account manages Kokot. It cannot be deleted here.", "Esta cuenta administra Kokot. No se puede eliminar aquí.")
        val unavailable = tr("Suppression impossible pour le moment. Votre compte est intact.", "Deletion is not possible right now. Your account is intact.", "No se puede eliminar por ahora. Tu cuenta sigue intacta.")
        DeleteAccountDialog(
            email = authSession.email,
            deleting = isDeletingAccount,
            palette = rememberProfilePalette(isDark),
            onDismiss = { showDeleteDialog = false },
            onConfirm = {
                isDeletingAccount = true
                coroutineScope.launch {
                    val result = authRepo.deleteAccount()
                    if (result == AccountDeletion.DONE) {
                        context.findActivity()?.let(LocalAccountData::eraseAndRestart)
                        return@launch
                    }
                    isDeletingAccount = false
                    showDeleteDialog = false
                    feedbackMessage = when (result) {
                        AccountDeletion.OFFLINE -> offline
                        AccountDeletion.SIGN_IN_AGAIN -> signInAgain
                        AccountDeletion.ADMIN_ACCOUNT -> adminAccount
                        else -> unavailable
                    }
                }
            }
        )
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/** Nothing can be undone here, so the button only opens once the box is ticked. */
@Composable
private fun DeleteAccountDialog(
    email: String,
    deleting: Boolean,
    palette: ProfilePalette,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    var understood by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = { if (!deleting) onDismiss() },
        shape = RoundedCornerShape(28.dp),
        containerColor = palette.card,
        title = {
            Text(
                text = tr("Supprimer votre compte ?", "Delete your account?", "¿Eliminar tu cuenta?"),
                fontSize = 18.sp,
                lineHeight = 23.sp,
                fontWeight = FontWeight.ExtraBold,
                color = palette.title
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                listOf(
                    tr(
                        "Le compte $email, vos favoris, vos listes, votre planning et vos conversations avec le Chef IA seront supprimés.",
                        "The account $email, your favourites, lists, meal plan and AI Chef chats will be deleted.",
                        "Se eliminarán la cuenta $email, tus favoritos, listas, plan de comidas y conversaciones con el Chef IA."
                    ),
                    tr(
                        "Vos publications restent dans la communauté, sans votre nom ni votre photo.",
                        "Your posts stay in the community, without your name or photo.",
                        "Tus publicaciones siguen en la comunidad, sin tu nombre ni tu foto."
                    ),
                    tr(
                        "Kokot garde une trace de ce compte (nom, adresse e-mail, dates et activité). Vous pourrez vous réinscrire avec la même adresse, en repartant de zéro.",
                        "Kokot keeps a record of this account (name, email address, dates and activity). You can sign up again with the same address, starting from scratch.",
                        "Kokot conserva un registro de esta cuenta (nombre, correo, fechas y actividad). Podrás registrarte de nuevo con el mismo correo, empezando de cero."
                    )
                ).forEach { Text(it, fontSize = 14.sp, lineHeight = 20.sp, color = palette.muted) }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .toggleable(value = understood, enabled = !deleting, role = Role.Checkbox) { understood = it }
                        .padding(vertical = 6.dp)
                ) {
                    Checkbox(
                        checked = understood,
                        onCheckedChange = null,
                        colors = CheckboxDefaults.colors(checkedColor = AfroOrange, checkmarkColor = Color.White)
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = tr("Je comprends que c'est définitif", "I understand this is permanent", "Entiendo que es definitivo"),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.title
                    )
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !deleting) {
                Text(tr("Annuler", "Cancel", "Cancelar"), color = palette.muted, fontWeight = FontWeight.Bold)
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm, enabled = understood && !deleting) {
                Text(
                    text = if (deleting) tr("Suppression…", "Deleting…", "Eliminando…") else tr("Supprimer", "Delete", "Eliminar"),
                    color = afroReadableAccent().copy(alpha = if (understood && !deleting) 1f else 0.4f),
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    )
}

@Composable
private fun UserDetailCategory(
    label: String,
    palette: UserDetailPalette,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = label,
            fontSize = 15.sp,
            fontWeight = FontWeight.ExtraBold,
            color = palette.title,
            modifier = Modifier.padding(start = 4.dp)
        )
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = palette.card),
            border = BorderStroke(1.dp, palette.border),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                content = content
            )
        }
    }
}

@Composable
private fun EditableProfileRow(
    @DrawableRes iconRes: Int,
    label: String,
    value: String,
    palette: UserDetailPalette,
    actionLabel: String = tr("Modifier", "Edit", "Editar"),
    maxLines: Int = 1,
    onEdit: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onEdit)
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(palette.subtleSurface),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(id = iconRes),
                contentDescription = null,
                tint = afroReadableAccent(),
                modifier = Modifier.size(18.dp)
            )
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                color = palette.muted
            )
            Text(
                text = value,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = palette.title,
                maxLines = maxLines,
                overflow = TextOverflow.Ellipsis
            )
        }

        Surface(
            shape = ExpressivePillShape,
            color = AfroOrange.copy(alpha = 0.12f),
            modifier = Modifier
                .clip(ExpressivePillShape)
                .clickable(onClick = onEdit)
        ) {
            Text(
                text = actionLabel,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = afroReadableAccent(),
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
            )
        }
    }
}

@Composable
private fun ReadOnlyProfileRow(
    @DrawableRes iconRes: Int,
    label: String,
    value: String,
    palette: UserDetailPalette
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(palette.subtleSurface),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(id = iconRes),
                contentDescription = null,
                tint = palette.muted,
                modifier = Modifier.size(18.dp)
            )
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                color = palette.muted
            )
            Text(
                text = value,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = palette.title,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun SingleFieldEditBottomSheet(
    target: ProfileFieldEditTarget,
    userPrefs: UserPreferencesState,
    palette: UserDetailPalette,
    onDismiss: () -> Unit,
    onSave: (name: String, role: String, terroir: String, bio: String) -> Unit
) {
    var draftName by remember(userPrefs, target) { mutableStateOf(userPrefs.displayName) }
    var draftRole by remember(userPrefs, target) { mutableStateOf(userPrefs.roleTitle) }
    var draftTerroir by remember(userPrefs, target) { mutableStateOf(userPrefs.favoriteTerroir) }
    var draftBio by remember(userPrefs, target) { mutableStateOf(userPrefs.bio) }
    var countrySearch by remember(target) { mutableStateOf("") }
    var searchOpen by remember(target) { mutableStateOf(false) }

    val filteredCountries = remember(countrySearch) {
        val q = normalizeCountrySearch(countrySearch.trim())
        if (q.isEmpty()) AFRICAN_COUNTRIES
        else AFRICAN_COUNTRIES.filter { normalizeCountrySearch(it).contains(q) }
    }

    val sheetTitle = when (target) {
        ProfileFieldEditTarget.NAME -> tr("Modifier le nom", "Edit name", "Editar nombre")
        ProfileFieldEditTarget.ROLE -> tr("Modifier la signature", "Edit signature", "Editar firma")
        ProfileFieldEditTarget.TERROIR -> tr("Choisir un pays", "Choose a country", "Elegir un país")
        ProfileFieldEditTarget.BIO -> tr("Modifier la présentation", "Edit bio", "Editar presentación")
    }

    AfroSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = palette.card,
        scrimColor = afroScrim()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = sheetTitle,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = palette.title,
                    modifier = Modifier.weight(1f)
                )
                if (target == ProfileFieldEditTarget.TERROIR) {
                    EditorialSearchButton(open = searchOpen, onToggle = { searchOpen = !searchOpen; if (!searchOpen) countrySearch = "" })
                }
            }

            when (target) {
                ProfileFieldEditTarget.NAME -> {
                    OutlinedTextField(
                        value = draftName,
                        onValueChange = { draftName = it },
                        singleLine = true,
                        label = { Text(tr("Nom ou pseudo", "Name or handle", "Nombre o alias")) },
                        shape = RoundedCornerShape(24.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = afroReadableAccent(),
                            unfocusedBorderColor = palette.border
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                ProfileFieldEditTarget.ROLE -> {
                    OutlinedTextField(
                        value = draftRole,
                        onValueChange = { if (it.length <= 60) draftRole = it },
                        singleLine = true,
                        label = { Text(tr("Votre signature culinaire", "Your culinary signature", "Tu firma culinaria")) },
                        placeholder = { Text(tr("Ex : Chef Marmite & Grillades", "e.g. Grill & Stew Chef", "Ej: Chef de Parrilla")) },
                        shape = RoundedCornerShape(24.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = afroReadableAccent(),
                            unfocusedBorderColor = palette.border
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = tr("Suggestions rapides", "Quick suggestions", "Sugerencias rápidas"),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.muted
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        UserPreferencesRepository.ROLE_OPTIONS.forEach { role ->
                            DetailChipPill(
                                label = role,
                                selected = draftRole == role,
                                palette = palette,
                                onClick = { draftRole = role }
                            )
                        }
                    }
                }
                ProfileFieldEditTarget.TERROIR -> {
                    EditorialSearchReveal(
                        open = searchOpen,
                        onClose = { searchOpen = false },
                        topSpacing = 0.dp,
                        value = countrySearch,
                        onValueChange = { countrySearch = it },
                        placeholder = tr("Rechercher un pays...", "Search for a country...", "Buscar un país...")
                    )
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(300.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(filteredCountries, key = { it }) { country ->
                            val isSelected = draftTerroir.equals(country, ignoreCase = true) ||
                                normalizeCountrySearch(country).contains(normalizeCountrySearch(draftTerroir)) && draftTerroir.length >= 4
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = if (isSelected) AfroOrange.copy(alpha = 0.14f) else palette.subtleSurface,
                                border = BorderStroke(1.dp, if (isSelected) AfroOrange else palette.border),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { draftTerroir = country }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 11.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = country,
                                        fontSize = 14.sp,
                                        fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                        color = if (isSelected) afroReadableAccent() else palette.title
                                    )
                                    if (isSelected) {
                                        Icon(
                                            painter = painterResource(id = R.drawable.ic_solar_check_circle_linear),
                                            contentDescription = null,
                                            tint = afroReadableAccent(),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                ProfileFieldEditTarget.BIO -> {
                    OutlinedTextField(
                        value = draftBio,
                        onValueChange = { draftBio = it },
                        minLines = 3,
                        maxLines = 5,
                        label = { Text(tr("Présentation", "Bio", "Presentación")) },
                        shape = RoundedCornerShape(24.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = afroReadableAccent(),
                            unfocusedBorderColor = palette.border
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            val isSaveEnabled = when (target) {
                ProfileFieldEditTarget.NAME -> draftName.trim().isNotBlank()
                ProfileFieldEditTarget.ROLE -> draftRole.trim().isNotBlank()
                ProfileFieldEditTarget.TERROIR -> draftTerroir.trim().isNotBlank()
                ProfileFieldEditTarget.BIO -> true
            }

            Button(
                onClick = { onSave(draftName, draftRole.trim(), draftTerroir, draftBio) },
                enabled = isSaveEnabled,
                shape = RoundedCornerShape(28.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = AfroOrange,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                AutoFitButtonText(
                    text = tr("Enregistrer", "Save", "Guardar"),
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 14.5.sp
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

private enum class PasswordOtpStep {
    SEND_OTP,
    VERIFY_OTP,
    NEW_PASSWORD
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChangePasswordBottomSheet(
    email: String,
    displayName: String,
    palette: UserDetailPalette,
    onDismiss: () -> Unit,
    onSendOtp: suspend () -> PasswordResetRequestResult,
    onVerifyOtp: suspend (String) -> OtpVerifyResult,
    onCompleteReset: suspend (String, String) -> AuthResult,
    onSuccess: (String) -> Unit
) {
    val coroutineScope = rememberCoroutineScope()
    var step by remember { mutableStateOf(PasswordOtpStep.SEND_OTP) }
    var otpCode by remember { mutableStateOf("") }
    var verifiedToken by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var showNewPassword by remember { mutableStateOf(false) }
    var showConfirmPassword by remember { mutableStateOf(false) }
    var isSubmitting by remember { mutableStateOf(false) }
    var infoMessage by remember { mutableStateOf<String?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val criteria = remember(newPassword, email, displayName) {
        AuthValidation.inspectPasswordCriteria(
            password = newPassword,
            email = email,
            displayName = displayName
        )
    }

    val mismatchMsg = tr(
        "Les mots de passe ne correspondent pas.",
        "Passwords do not match.",
        "Las contraseñas no coinciden."
    )
    val passwordUpdatedFallback = tr(
        "Mot de passe mis à jour",
        "Password updated",
        "Contraseña actualizada"
    )
    val accountNotFoundMsg = tr(
        "Aucun compte trouvé pour cette adresse e-mail.",
        "No account found for this email address.",
        "No se encontró cuenta para este correo."
    )

    AfroSheet(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = palette.card,
        scrimColor = afroScrim()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = tr("Modifier le mot de passe", "Change password", "Cambiar contraseña"),
                fontSize = 18.sp,
                fontWeight = FontWeight.ExtraBold,
                color = palette.title
            )

            // Step indicator
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PasswordOtpStep.entries.forEachIndexed { idx, s ->
                    val active = s == step
                    val passed = idx < step.ordinal
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(4.dp)
                            .clip(ExpressivePillShape)
                            .background(
                                when {
                                    active || passed -> AfroOrange
                                    else -> palette.border
                                }
                            )
                    )
                }
            }

            when (step) {
                PasswordOtpStep.SEND_OTP -> {
                    Text(
                        text = tr(
                            "Pour protéger votre compte, nous allons envoyer un code de vérification à 6 chiffres à votre adresse e-mail :",
                            "To protect your account, we will send a 6-digit verification code to your email address:",
                            "Para proteger tu cuenta, enviaremos un código de 6 dígitos a tu correo:"
                        ),
                        fontSize = 13.sp,
                        lineHeight = 19.sp,
                        color = palette.body
                    )

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = palette.subtleSurface,
                        border = BorderStroke(1.dp, palette.border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_solar_letter_linear),
                                contentDescription = null,
                                tint = afroReadableAccent(),
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = email.ifBlank { "—" },
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.title
                            )
                        }
                    }

                    if (errorMessage != null) {
                        Text(
                            text = errorMessage.orEmpty(),
                            color = AfroCrimson,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Button(
                        onClick = {
                            isSubmitting = true
                            errorMessage = null
                            coroutineScope.launch {
                                when (val res = onSendOtp()) {
                                    is PasswordResetRequestResult.OtpSent -> {
                                        isSubmitting = false
                                        infoMessage = res.message
                                        step = PasswordOtpStep.VERIFY_OTP
                                    }
                                    is PasswordResetRequestResult.AccountNotFound -> {
                                        isSubmitting = false
                                        errorMessage = accountNotFoundMsg
                                    }
                                    is PasswordResetRequestResult.Error -> {
                                        isSubmitting = false
                                        errorMessage = res.message
                                    }
                                }
                            }
                        },
                        enabled = !isSubmitting && email.isNotBlank(),
                        shape = RoundedCornerShape(28.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AfroOrange,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        if (isSubmitting) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(20.dp)
                            )
                        } else {
                            AutoFitButtonText(
                                text = tr("Envoyer le code OTP", "Send OTP code", "Enviar código OTP"),
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 14.sp
                            )
                        }
                    }
                }

                PasswordOtpStep.VERIFY_OTP -> {
                    if (infoMessage != null) {
                        Text(
                            text = infoMessage.orEmpty(),
                            fontSize = 12.5.sp,
                            color = palette.body,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    OutlinedTextField(
                        value = otpCode,
                        onValueChange = { raw ->
                            otpCode = raw.filter { it.isDigit() }.take(8)
                            errorMessage = null
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        label = { Text(tr("Code OTP reçu par e-mail", "OTP code from email", "Código OTP del correo")) },
                        placeholder = { Text("123456") },
                        shape = RoundedCornerShape(24.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = afroReadableAccent(),
                            unfocusedBorderColor = palette.border
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (errorMessage != null) {
                        Text(
                            text = errorMessage.orEmpty(),
                            color = AfroCrimson,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Button(
                        onClick = {
                            isSubmitting = true
                            errorMessage = null
                            coroutineScope.launch {
                                when (val res = onVerifyOtp(otpCode)) {
                                    is OtpVerifyResult.Verified -> {
                                        isSubmitting = false
                                        verifiedToken = res.accessToken
                                        step = PasswordOtpStep.NEW_PASSWORD
                                    }
                                    is OtpVerifyResult.Error -> {
                                        isSubmitting = false
                                        errorMessage = res.message
                                    }
                                }
                            }
                        },
                        enabled = !isSubmitting && otpCode.length >= 6,
                        shape = RoundedCornerShape(28.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AfroOrange,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        if (isSubmitting) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(20.dp)
                            )
                        } else {
                            AutoFitButtonText(
                                text = tr("Vérifier le code", "Verify code", "Verificar código"),
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 14.sp
                            )
                        }
                    }

                    TextButton(
                        onClick = {
                            if (isSubmitting) return@TextButton
                            isSubmitting = true
                            errorMessage = null
                            coroutineScope.launch {
                                when (val res = onSendOtp()) {
                                    is PasswordResetRequestResult.OtpSent -> {
                                        isSubmitting = false
                                        infoMessage = res.message
                                    }
                                    is PasswordResetRequestResult.AccountNotFound -> {
                                        isSubmitting = false
                                        errorMessage = accountNotFoundMsg
                                    }
                                    is PasswordResetRequestResult.Error -> {
                                        isSubmitting = false
                                        errorMessage = res.message
                                    }
                                }
                            }
                        },
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    ) {
                        Text(
                            text = tr("Renvoyer le code OTP", "Resend OTP code", "Reenviar código OTP"),
                            color = afroReadableAccent(),
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }
                }

                PasswordOtpStep.NEW_PASSWORD -> {
                    OutlinedTextField(
                        value = newPassword,
                        onValueChange = {
                            newPassword = AuthValidation.sanitizePasswordInput(it)
                            errorMessage = null
                        },
                        singleLine = true,
                        label = { Text(tr("Nouveau mot de passe", "New password", "Nueva contraseña")) },
                        visualTransformation = if (showNewPassword) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showNewPassword = !showNewPassword }) {
                                Icon(
                                    painter = painterResource(
                                        id = if (showNewPassword) R.drawable.ic_solar_eye_closed_linear else R.drawable.ic_solar_eye_linear
                                    ),
                                    contentDescription = null,
                                    tint = palette.muted,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        },
                        shape = RoundedCornerShape(24.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = afroReadableAccent(),
                            unfocusedBorderColor = palette.border
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = confirmPassword,
                        onValueChange = {
                            confirmPassword = AuthValidation.sanitizePasswordInput(it)
                            errorMessage = null
                        },
                        singleLine = true,
                        label = { Text(tr("Confirmer le mot de passe", "Confirm password", "Confirmar contraseña")) },
                        visualTransformation = if (showConfirmPassword) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showConfirmPassword = !showConfirmPassword }) {
                                Icon(
                                    painter = painterResource(
                                        id = if (showConfirmPassword) R.drawable.ic_solar_eye_closed_linear else R.drawable.ic_solar_eye_linear
                                    ),
                                    contentDescription = null,
                                    tint = palette.muted,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        },
                        shape = RoundedCornerShape(24.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = afroReadableAccent(),
                            unfocusedBorderColor = palette.border
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = palette.subtleSurface,
                        border = BorderStroke(1.dp, palette.border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            PasswordCriterionLine(
                                met = criteria.hasMinLength,
                                text = tr("8 caractères minimum", "At least 8 characters", "Mínimo 8 caracteres"),
                                palette = palette
                            )
                            PasswordCriterionLine(
                                met = criteria.hasUpperAndLower,
                                text = tr("Majuscule et minuscule", "Uppercase and lowercase", "Mayúscula y minúscula"),
                                palette = palette
                            )
                            PasswordCriterionLine(
                                met = criteria.hasDigit,
                                text = tr("Au moins un chiffre", "At least one digit", "Al menos un dígito"),
                                palette = palette
                            )
                            PasswordCriterionLine(
                                met = criteria.hasSpecialChar,
                                text = tr("Un caractère spécial (!@#\$%*...)", "One special character (!@#\$%*...)", "Un carácter especial"),
                                palette = palette
                            )
                        }
                    }

                    if (errorMessage != null) {
                        Text(
                            text = errorMessage.orEmpty(),
                            color = AfroCrimson,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Button(
                        onClick = {
                            if (newPassword != confirmPassword) {
                                errorMessage = mismatchMsg
                                return@Button
                            }
                            isSubmitting = true
                            errorMessage = null
                            coroutineScope.launch {
                                when (val result = onCompleteReset(verifiedToken, newPassword)) {
                                    is AuthResult.Success -> {
                                        isSubmitting = false
                                        onSuccess(result.message ?: passwordUpdatedFallback)
                                    }
                                    is AuthResult.Error -> {
                                        isSubmitting = false
                                        errorMessage = result.message
                                    }
                                    is AuthResult.EmailConfirmationRequired -> {
                                        isSubmitting = false
                                        errorMessage = result.message
                                    }
                                }
                            }
                        },
                        enabled = !isSubmitting && newPassword.isNotBlank() && confirmPassword.isNotBlank(),
                        shape = RoundedCornerShape(28.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AfroOrange,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        if (isSubmitting) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(20.dp)
                            )
                        } else {
                            AutoFitButtonText(
                                text = tr("Mettre à jour le mot de passe", "Update password", "Actualizar contraseña"),
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 14.sp
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

@Composable
private fun PasswordCriterionLine(
    met: Boolean,
    text: String,
    palette: UserDetailPalette
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            painter = painterResource(
                id = if (met) R.drawable.ic_solar_check_circle_linear else R.drawable.ic_solar_info_circle_linear
            ),
            contentDescription = null,
            tint = if (met) afroReadableAccent() else palette.muted,
            modifier = Modifier.size(14.dp)
        )
        Text(
            text = text,
            fontSize = 12.sp,
            fontWeight = if (met) FontWeight.Bold else FontWeight.Medium,
            color = if (met) palette.title else palette.muted
        )
    }
}

@Composable
private fun DetailChipPill(
    label: String,
    selected: Boolean,
    palette: UserDetailPalette,
    onClick: () -> Unit
) {
    Surface(
        shape = ExpressivePillShape,
        color = if (selected) AfroOrange.copy(alpha = 0.14f) else palette.subtleSurface,
        border = BorderStroke(1.dp, if (selected) AfroOrange else palette.border),
        modifier = Modifier
            .clip(ExpressivePillShape)
            .clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            fontSize = 12.5.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) afroReadableAccent() else palette.title,
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp)
        )
    }
}
