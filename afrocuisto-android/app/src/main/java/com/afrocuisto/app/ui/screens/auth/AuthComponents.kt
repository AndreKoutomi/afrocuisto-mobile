package com.afrocuisto.app.ui.screens.auth

import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalConfiguration
import com.afrocuisto.app.ui.theme.AfroDarkBody
import com.afrocuisto.app.ui.theme.md_theme_dark_onSurfaceVariant
import com.afrocuisto.app.ui.theme.md_theme_dark_onSurface
import com.afrocuisto.app.ui.theme.md_theme_dark_outline
import com.afrocuisto.app.ui.theme.md_theme_dark_surfaceVariant
import com.afrocuisto.app.ui.theme.md_theme_dark_surface
import com.afrocuisto.app.ui.theme.md_theme_dark_background
import com.afrocuisto.app.ui.theme.afroReadableAccent

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.WindowManager
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.afrocuisto.app.ui.components.animationsEnabled
import com.afrocuisto.app.ui.components.rememberSmoothFlingBehavior
import com.afrocuisto.app.ui.theme.AfroCrimsonSoft
import com.afrocuisto.app.ui.theme.BorderSubtleLight
import com.afrocuisto.app.ui.theme.CardSurfaceVariant
import com.afrocuisto.app.ui.theme.SurfacePureWhite
import com.afrocuisto.app.ui.theme.TextPrimaryDark
import com.afrocuisto.app.ui.theme.TextSecondaryGray
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntSize
import kotlinx.coroutines.delay
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.afrocuisto.app.R
import com.afrocuisto.app.data.repository.PasswordCriteria
import com.afrocuisto.app.data.repository.PasswordStrength
import com.afrocuisto.app.ui.components.AfroHapticKind
import com.afrocuisto.app.ui.components.afroSpringClickable
import com.afrocuisto.app.ui.components.rememberAfroHaptics
import com.afrocuisto.app.ui.theme.AfroCrimson
import com.afrocuisto.app.ui.theme.AfroOrange
import com.afrocuisto.app.ui.theme.ExpressivePillShape
import com.afrocuisto.app.ui.theme.LikeRed
import com.afrocuisto.app.ui.theme.NexaFontFamily
import com.afrocuisto.app.ui.theme.StarGold
import com.afrocuisto.app.ui.theme.isAfroDarkTheme

private val AuthMontserratBlack = FontFamily(
    Font(R.font.google_sans_flex_black, FontWeight.Black)
)

private tailrec fun Context.findAuthActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findAuthActivity()
    else -> null
}

/**
 * Protects credential screens with `FLAG_SECURE` to block screenshots, screen recording,
 * and Recents app-switcher snapshots while passwords are being entered.
 */
@Composable
fun AuthScreenSecurityEffect() {
    val view = LocalView.current
    DisposableEffect(view) {
        val window = view.context.findAuthActivity()?.window
        val hadSecureFlag = window != null &&
            (window.attributes.flags and WindowManager.LayoutParams.FLAG_SECURE) != 0
        window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        onDispose {
            if (!hadSecureFlag) {
                window?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
            }
        }
    }
}

data class AuthPalette(
    val canvas: Color,
    val card: Color,
    val inputSurface: Color,
    val subtleSurface: Color,
    val border: Color,
    val title: Color,
    val body: Color,
    val muted: Color,
    val placeholder: Color
)

@Composable
fun rememberAuthPalette(isDark: Boolean): AuthPalette = remember(isDark) {
    if (isDark) {
        AuthPalette(
            canvas = md_theme_dark_background,
            card = md_theme_dark_surface,
            inputSurface = md_theme_dark_surfaceVariant,
            subtleSurface = md_theme_dark_outline,
            border = md_theme_dark_outline,
            title = md_theme_dark_onSurface,
            body = AfroDarkBody,
            muted = md_theme_dark_onSurfaceVariant,
            placeholder = Color(0xFF938B92)
        )
    } else {
        AuthPalette(
            canvas = SurfacePureWhite,
            card = SurfacePureWhite,
            inputSurface = CardSurfaceVariant,
            subtleSurface = BorderSubtleLight,
            border = BorderSubtleLight,
            title = TextPrimaryDark,
            body = TextPrimaryDark,
            muted = TextSecondaryGray,
            placeholder = Color(0xFF7D6D74)
        )
    }
}

private val AuthHeroColor = Color(0xFF6B0103)
private val AuthSheetShape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)

/**
 * Shared page for sign-in and sign-up: burgundy brand hero with a dish, then the form on a
 * rounded sheet. The hero is the same in light and dark mode, only the sheet follows the theme.
 */
@Composable
fun AuthPage(
    palette: AuthPalette,
    @DrawableRes dishRes: Int,
    title: String,
    subtitle: String,
    canNavigateBack: Boolean,
    onBack: () -> Unit,
    stepLabel: String? = null,
    showWholeDish: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    val view = LocalView.current
    val isDark = isAfroDarkTheme()
    SideEffect {
        val window = view.context.findAuthActivity()?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        controller?.isAppearanceLightStatusBars = false
        controller?.isAppearanceLightNavigationBars = !isDark
    }

    val scrollState = rememberScrollState()
    // A new step starts at the top, not where the previous one was left
    LaunchedEffect(title) { scrollState.animateScrollTo(0) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.canvas)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
                .verticalScroll(
                    state = scrollState,
                    flingBehavior = rememberSmoothFlingBehavior()
                )
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            AuthHero(
                palette = palette,
                dishRes = dishRes,
                title = title,
                subtitle = subtitle,
                canNavigateBack = canNavigateBack,
                onBack = onBack,
                stepLabel = stepLabel,
                showWholeDish = showWholeDish
            )
            Column(
                modifier = Modifier
                    .widthIn(max = 480.dp)
                    .fillMaxWidth()
                    .padding(start = 24.dp, end = 24.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                content = content
            )
        }

        // Keeps the white status bar icons readable once the sheet scrolls under them
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsTopHeight(WindowInsets.statusBars)
                .graphicsLayer { alpha = (scrollState.value / 64.dp.toPx()).coerceIn(0f, 1f) }
                .background(AuthHeroColor)
        )
    }
}

@Composable
private fun AuthHero(
    palette: AuthPalette,
    @DrawableRes dishRes: Int,
    title: String,
    subtitle: String,
    canNavigateBack: Boolean,
    onBack: () -> Unit,
    stepLabel: String?,
    showWholeDish: Boolean
) {
    val animate = animationsEnabled()
    val dishProgress = remember { Animatable(if (animate) 0f else 1f) }
    LaunchedEffect(Unit) {
        dishProgress.animateTo(1f, tween(durationMillis = 620, easing = FastOutSlowInEasing))
    }

    // Either the whole plate next to the title, or a larger one running off the edge
    val dishSize = if (showWholeDish) {
        (LocalConfiguration.current.screenWidthDp * 0.46f).dp.coerceIn(150.dp, 220.dp)
    } else {
        256.dp
    }
    val dishEnd = if (showWholeDish) 10.dp else (-56).dp
    val dishTop = if (showWholeDish) {
        WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 6.dp
    } else {
        30.dp
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clipToBounds()
            .background(AuthHeroColor)
            .drawBehind {
                val center = Offset(
                    size.width - (dishEnd + dishSize / 2).toPx(),
                    (dishTop + dishSize / 2).toPx()
                )
                drawCircle(Color(0xFF780104), 236.dp.toPx(), center)
                drawCircle(Color(0xFF880206), 158.dp.toPx(), center)
                val ring = Stroke(width = 1.dp.toPx())
                drawCircle(Color.White.copy(alpha = 0.16f), 196.dp.toPx(), center, style = ring)
                drawCircle(Color.White.copy(alpha = 0.10f), 288.dp.toPx(), center, style = ring)
                if (showWholeDish) {
                    val shadowCenter = center + Offset(0f, 12.dp.toPx())
                    val shadowRadius = dishSize.toPx() * 0.6f
                    drawCircle(
                        brush = Brush.radialGradient(
                            0.72f to Color.Black.copy(alpha = 0.42f),
                            1f to Color.Transparent,
                            center = shadowCenter,
                            radius = shadowRadius
                        ),
                        radius = shadowRadius,
                        center = shadowCenter,
                        alpha = dishProgress.value
                    )
                }
            }
    ) {
        Image(
            painter = painterResource(id = dishRes),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = -dishEnd, y = dishTop)
                .size(dishSize)
                .graphicsLayer {
                    val p = dishProgress.value
                    alpha = p
                    rotationZ = (1f - p) * 24f
                    scaleX = 0.88f + 0.12f * p
                    scaleY = 0.88f + 0.12f * p
                }
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .padding(start = if (canNavigateBack) 14.dp else 24.dp, top = 10.dp)
                    .height(48.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (canNavigateBack) {
                    IconButton(onClick = onBack) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_solar_arrow_left_linear),
                            contentDescription = "Retour",
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
                Image(
                    painter = painterResource(id = R.drawable.ic_afrocuisto_logo),
                    contentDescription = null,
                    modifier = Modifier.size(34.dp)
                )
                Text(
                    text = "Kokot",
                    style = TextStyle(
                        fontFamily = AuthMontserratBlack,
                        fontWeight = FontWeight.Black,
                        fontSize = 24.sp,
                        color = Color.White,
                        letterSpacing = (-0.6).sp
                    )
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 24.dp, end = 24.dp, top = if (showWholeDish) 76.dp + (if (stepLabel == null) 40.dp else 0.dp) else if (stepLabel == null) 84.dp else 60.dp, bottom = 26.dp)
            ) {
                if (stepLabel != null) {
                    Text(
                        text = stepLabel,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = AfroCrimsonSoft
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                }
                Text(
                    text = title,
                    fontSize = 34.sp,
                    lineHeight = 37.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-1).sp,
                    color = Color.White,
                    modifier = Modifier
                        .widthIn(max = 230.dp)
                        .semantics { heading() }
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = subtitle,
                    fontSize = 15.sp,
                    lineHeight = 21.sp,
                    color = AfroCrimsonSoft
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(32.dp)
                    .clip(AuthSheetShape)
                    .background(palette.canvas)
            )
        }
    }
}

@Composable
fun AfroAuthTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    palette: AuthPalette,
    modifier: Modifier = Modifier,
    @DrawableRes leadingIconRes: Int? = null,
    isPassword: Boolean = false,
    isValid: Boolean = false,
    errorText: String? = null,
    onFocusLost: (() -> Unit)? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    trailingContent: (@Composable () -> Unit)? = null
) {
    var isFocused by remember { mutableStateOf(false) }
    var hadFocus by remember { mutableStateOf(false) }
    var passwordVisible by remember { mutableStateOf(false) }

    val hasError = !errorText.isNullOrBlank()
    val accent = afroReadableAccent()
    val borderColor by animateColorAsState(
        targetValue = when {
            hasError -> LikeRed
            isFocused -> accent
            else -> Color.Transparent
        },
        animationSpec = tween(180),
        label = "authFieldBorder"
    )
    val iconTint by animateColorAsState(
        targetValue = when {
            hasError -> LikeRed
            isFocused || isValid -> accent
            else -> palette.muted
        },
        animationSpec = tween(180),
        label = "authFieldIconTint"
    )

    // Once the keyboard is up, show the whole field and what sits right under it
    // (error text, password strength), not only the text line.
    val bringIntoView = remember { BringIntoViewRequester() }
    var fieldSize by remember { mutableStateOf(IntSize.Zero) }
    val density = LocalDensity.current
    LaunchedEffect(isFocused) {
        if (isFocused) {
            delay(320)
            val extra = with(density) { (if (isPassword) 136.dp else 28.dp).toPx() }
            bringIntoView.bringIntoView(
                Rect(0f, 0f, fieldSize.width.toFloat(), fieldSize.height + extra)
            )
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .onSizeChanged { fieldSize = it }
            .bringIntoViewRequester(bringIntoView)
    ) {
        Text(
            text = label,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = palette.title,
            modifier = Modifier.padding(start = 4.dp, bottom = 6.dp)
        )

        Surface(
            shape = RoundedCornerShape(28.dp),
            color = palette.inputSurface,
            border = BorderStroke(if (isFocused || hasError) 1.4.dp else 1.dp, borderColor),
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = 18.dp, end = if (isPassword) 6.dp else 18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (leadingIconRes != null) {
                    Icon(
                        painter = painterResource(id = leadingIconRes),
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(19.dp)
                    )
                    Spacer(modifier = Modifier.width(11.dp))
                }

                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (value.isEmpty()) {
                        Text(
                            text = placeholder,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Normal,
                            color = palette.placeholder,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    BasicTextField(
                        value = value,
                        onValueChange = onValueChange,
                        singleLine = true,
                        textStyle = TextStyle(
                            fontFamily = NexaFontFamily,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium,
                            color = palette.title
                        ),
                        cursorBrush = SolidColor(accent),
                        visualTransformation = if (isPassword && !passwordVisible) {
                            PasswordVisualTransformation()
                        } else {
                            VisualTransformation.None
                        },
                        keyboardOptions = keyboardOptions,
                        keyboardActions = keyboardActions,
                        modifier = Modifier
                            .fillMaxWidth()
                            .onFocusChanged { focusState ->
                                if (focusState.isFocused) {
                                    hadFocus = true
                                } else if (hadFocus && isFocused) {
                                    onFocusLost?.invoke()
                                }
                                isFocused = focusState.isFocused
                            }
                    )
                }

                if (isValid && !hasError) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_solar_check_circle_linear),
                        contentDescription = "Format valide",
                        tint = afroReadableAccent(),
                        modifier = Modifier
                            .padding(end = if (isPassword) 4.dp else 0.dp)
                            .size(18.dp)
                    )
                }

                if (isPassword) {
                    IconButton(
                        onClick = { passwordVisible = !passwordVisible },
                        modifier = Modifier.size(44.dp)
                    ) {
                        Icon(
                            painter = painterResource(
                                id = if (passwordVisible) {
                                    R.drawable.ic_solar_eye_closed_linear
                                } else {
                                    R.drawable.ic_solar_eye_linear
                                }
                            ),
                            contentDescription = if (passwordVisible) {
                                "Masquer le mot de passe"
                            } else {
                                "Afficher le mot de passe"
                            },
                            tint = palette.muted,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                } else if (trailingContent != null) {
                    trailingContent()
                }
            }
        }

        AnimatedVisibility(
            visible = hasError,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Row(
                modifier = Modifier.padding(start = 6.dp, top = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_solar_danger_circle_linear),
                    contentDescription = null,
                    tint = LikeRed,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = errorText.orEmpty(),
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = LikeRed
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PasswordStrengthIndicator(
    strength: PasswordStrength,
    criteria: PasswordCriteria,
    palette: AuthPalette
) {
    AnimatedVisibility(
        visible = strength != PasswordStrength.EMPTY,
        enter = expandVertically() + fadeIn(),
        exit = shrinkVertically() + fadeOut()
    ) {
        val activeColor by animateColorAsState(
            targetValue = when (strength) {
                PasswordStrength.WEAK -> LikeRed
                PasswordStrength.MEDIUM -> StarGold
                PasswordStrength.STRONG -> afroReadableAccent()
                PasswordStrength.EMPTY -> palette.border
            },
            animationSpec = tween(220),
            label = "passwordStrengthColor"
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp, start = 4.dp, end = 4.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                repeat(3) { index ->
                    val filled = index < strength.level
                    val barColor by animateColorAsState(
                        targetValue = if (filled) activeColor else palette.subtleSurface,
                        animationSpec = tween(220),
                        label = "strengthBar$index"
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(barColor)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Protection : ${strength.label}",
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = activeColor
                )
                if (!criteria.isNotCommon) {
                    Text(
                        text = "Évitez nom / mot courant",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = LikeRed
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                SecurityCriterionPill("8+ car.", criteria.hasMinLength, palette)
                SecurityCriterionPill("Maj. & min.", criteria.hasUpperAndLower, palette)
                SecurityCriterionPill("1 chiffre", criteria.hasDigit, palette)
                SecurityCriterionPill("1 symbole", criteria.hasSpecialChar, palette)
            }
        }
    }
}

@Composable
private fun SecurityCriterionPill(
    label: String,
    met: Boolean,
    palette: AuthPalette
) {
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = if (met) AfroCrimson.copy(alpha = 0.14f) else palette.subtleSurface,
        border = BorderStroke(1.dp, if (met) AfroCrimson.copy(alpha = 0.45f) else palette.border)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                painter = painterResource(id = R.drawable.ic_solar_check_linear),
                contentDescription = null,
                tint = if (met) afroReadableAccent() else palette.muted,
                modifier = Modifier.size(11.dp)
            )
            Text(
                text = label,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
                color = if (met) afroReadableAccent() else palette.muted
            )
        }
    }
}

@Composable
fun AuthFeedbackBanner(
    message: String?,
    isError: Boolean,
    palette: AuthPalette
) {
    AnimatedVisibility(
        visible = !message.isNullOrBlank(),
        enter = expandVertically() + fadeIn(),
        exit = shrinkVertically() + fadeOut()
    ) {
        val accent = if (isError) LikeRed else afroReadableAccent()
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = accent.copy(alpha = 0.11f),
            border = BorderStroke(1.dp, accent.copy(alpha = 0.38f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    painter = painterResource(
                        id = if (isError) {
                            R.drawable.ic_solar_danger_circle_linear
                        } else {
                            R.drawable.ic_solar_check_circle_linear
                        }
                    ),
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = message.orEmpty(),
                    fontSize = 12.5.sp,
                    lineHeight = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.title
                )
            }
        }
    }
}

@Composable
fun AfroAuthPrimaryButton(
    text: String,
    isLoading: Boolean,
    enabled: Boolean = true,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = rememberAuthPalette(isAfroDarkTheme())
    val haptics = rememberAfroHaptics()
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled && !isLoading) 0.97f else 1f,
        animationSpec = spring(
            dampingRatio = if (isPressed) Spring.DampingRatioNoBouncy else 0.6f,
            stiffness = Spring.StiffnessMedium
        ),
        label = "authPrimaryBtnScale"
    )

    Surface(
        shape = RoundedCornerShape(28.dp),
        color = if (enabled) AfroOrange else palette.subtleSurface,
        shadowElevation = 0.dp,
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(28.dp))
            .clickable(
                enabled = enabled && !isLoading,
                interactionSource = interactionSource,
                indication = null
            ) {
                haptics.actionSuccess()
                onClick()
            }
    ) {
        Box(contentAlignment = Alignment.Center) {
            AnimatedContent(
                targetState = isLoading,
                transitionSpec = { fadeIn(tween(160)) togetherWith fadeOut(tween(160)) },
                label = "authBtnLoading"
            ) { loading ->
                if (loading) {
                    CircularProgressIndicator(
                        color = Color.White,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(22.dp)
                    )
                } else {
                    Text(
                        text = text,
                        color = if (enabled) Color.White else palette.muted,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
fun AfroGoogleAuthButton(
    text: String = "Continuer avec Google",
    isLoading: Boolean,
    enabled: Boolean = true,
    palette: AuthPalette,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = rememberAfroHaptics()
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled && !isLoading) 0.97f else 1f,
        animationSpec = spring(
            dampingRatio = if (isPressed) Spring.DampingRatioNoBouncy else 0.6f,
            stiffness = Spring.StiffnessMedium
        ),
        label = "googleBtnScale"
    )

    Surface(
        shape = RoundedCornerShape(28.dp),
        color = Color.White,
        border = BorderStroke(1.dp, palette.border),
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(28.dp))
            .clickable(
                enabled = enabled && !isLoading,
                interactionSource = interactionSource,
                indication = null
            ) {
                haptics.selectionTick()
                onClick()
            }
    ) {
        Box(contentAlignment = Alignment.Center) {
            AnimatedContent(
                targetState = isLoading,
                transitionSpec = { fadeIn(tween(150)) togetherWith fadeOut(tween(150)) },
                label = "googleBtnLoading"
            ) { loading ->
                if (loading) {
                    CircularProgressIndicator(
                        color = Color(0xFF111111),
                        strokeWidth = 2.3.dp,
                        modifier = Modifier.size(21.dp)
                    )
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(11.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_google_logo),
                            contentDescription = "Google",
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = text,
                            color = Color(0xFF111111),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AuthOrDivider(
    palette: AuthPalette,
    label: String = "ou avec e-mail"
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        HorizontalDivider(
            modifier = Modifier.weight(1f),
            color = palette.border
        )
        Text(
            text = label,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = palette.muted
        )
        HorizontalDivider(
            modifier = Modifier.weight(1f),
            color = palette.border
        )
    }
}

/** Closing line of an auth page: a question and the link to the other page. */
@Composable
fun AuthSwitchRow(
    question: String,
    action: String,
    palette: AuthPalette,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(ExpressivePillShape)
            .afroSpringClickable(
                pressedScale = 0.97f,
                haptic = AfroHapticKind.NAVIGATION,
                onClick = onClick
            )
            .height(48.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = question, fontSize = 15.sp, color = palette.muted)
        Text(
            text = action,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            color = afroReadableAccent()
        )
    }
}
