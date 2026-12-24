package com.afrocuisto.app.ui.screens.profile

import com.afrocuisto.app.ui.theme.afroScrim
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.afrocuisto.app.BuildConfig
import com.afrocuisto.app.R
import com.afrocuisto.app.ui.components.AutoFitButtonText
import com.afrocuisto.app.ui.components.rememberAfroHaptics
import com.afrocuisto.app.ui.i18n.tr
import com.afrocuisto.app.ui.theme.AfroBurgundy
import com.afrocuisto.app.ui.theme.AfroOrange
import com.afrocuisto.app.ui.theme.ExpressivePillShape
import com.afrocuisto.app.ui.theme.afroReadableAccent

private enum class LegalDocumentType {
    CGU,
    PRIVACY,
    LEGAL_NOTICE,
    OPEN_SOURCE
}

private data class LegalArticle(
    val heading: String,
    val body: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrivacyAndAboutSubPage(
    isDark: Boolean,
    canvasColor: Color,
    cardColor: Color,
    subtleSurfaceColor: Color,
    borderColor: Color,
    titleColor: Color,
    bodyColor: Color,
    mutedColor: Color,
    notificationsEnabled: Boolean,
    overlayEnabled: Boolean,
    fullScreenIntentEnabled: Boolean
) {
    val context = LocalContext.current
    val afroHaptics = rememberAfroHaptics()
    var activeLegalDoc by remember { mutableStateOf<LegalDocumentType?>(null) }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // 1. APP & DEVELOPER HERO CARD
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = cardColor),
            border = BorderStroke(1.dp, borderColor),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(58.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(AfroBurgundy)
                            .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(16.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_splash_kokot_logo),
                            contentDescription = "Kokot",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(10.dp))
                        )
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Kokot",
                                fontSize = 19.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = titleColor
                            )
                            Surface(
                                shape = ExpressivePillShape,
                                color = AfroOrange.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = "v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = afroReadableAccent(),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }

                        Text(
                            text = tr(
                                "Compagnon culinaire dédié aux cuisines d'Afrique de l'Ouest et du monde.",
                                "Culinary companion dedicated to West African and world cuisines.",
                                "Compañero culinario dedicado a las cocinas de África Occidental y del mundo."
                            ),
                            fontSize = 12.5.sp,
                            lineHeight = 18.sp,
                            color = bodyColor
                        )
                    }
                }

                HorizontalDivider(color = borderColor)

                // Developer / Editor Metadata
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    AboutMetaRow(
                        label = tr("Développeur & Éditeur", "Developer & Publisher", "Desarrollador y Editor"),
                        value = "André Koutomi",
                        titleColor = titleColor,
                        mutedColor = mutedColor
                    )
                    AboutMetaRow(
                        label = tr("Contact & Support", "Contact & Support", "Contacto y Soporte"),
                        value = "kokotcuisine@gmail.com",
                        titleColor = afroReadableAccent(),
                        mutedColor = mutedColor,
                        onClick = {
                            afroHaptics.navigationTap()
                            val mailIntent = Intent(Intent.ACTION_SENDTO).apply {
                                data = Uri.parse("mailto:kokotcuisine@gmail.com")
                                putExtra(Intent.EXTRA_SUBJECT, "Kokot v${BuildConfig.VERSION_NAME} — Support")
                            }
                            runCatching { context.startActivity(mailIntent) }
                        }
                    )
                    AboutMetaRow(
                        label = tr("Identifiant package", "Package ID", "ID del paquete"),
                        value = BuildConfig.APPLICATION_ID,
                        titleColor = titleColor,
                        mutedColor = mutedColor
                    )
                    AboutMetaRow(
                        label = tr("Canal de diffusion", "Release channel", "Canal de distribución"),
                        value = BuildConfig.APP_CHANNEL.replaceFirstChar { it.uppercase() },
                        titleColor = titleColor,
                        mutedColor = mutedColor
                    )
                }
            }
        }

        // 2. LEGAL DOCUMENTS (CGU, Privacy Policy, Mentions Légales, Open Source)
        PrivacySectionBlock(
            title = tr("Documents légaux", "Legal documents", "Documentos legales"),
            subtitle = tr("Conditions d'utilisation, confidentialité et mentions obligatoires", "Terms, privacy policy and legal notices", "Términos, privacidad y avisos legales"),
            cardColor = cardColor,
            borderColor = borderColor,
            titleColor = titleColor,
            mutedColor = mutedColor
        ) {
            LegalNavRow(
                iconRes = R.drawable.ic_solar_clipboard_list_linear,
                title = tr("Conditions Générales d'Utilisation (CGU)", "Terms of Service", "Condiciones Generales de Uso"),
                subtitle = tr("Règles d'accès, Chef IA, communauté et responsabilités", "Access rules, AI Chef, community & liability", "Reglas de acceso, Chef IA y responsabilidad"),
                subtleSurfaceColor = subtleSurfaceColor,
                titleColor = titleColor,
                mutedColor = mutedColor,
                onClick = {
                    afroHaptics.navigationTap()
                    activeLegalDoc = LegalDocumentType.CGU
                }
            )
            HorizontalDivider(color = borderColor)
            LegalNavRow(
                iconRes = R.drawable.ic_solar_shield_check_linear,
                title = tr("Politique de confidentialité (RGPD)", "Privacy Policy (GDPR)", "Política de Privacidad"),
                subtitle = tr("Données collectées, hébergement Supabase & vos droits", "Data collected, Supabase hosting & your rights", "Datos recopilados, alojamiento y tus derechos"),
                subtleSurfaceColor = subtleSurfaceColor,
                titleColor = titleColor,
                mutedColor = mutedColor,
                onClick = {
                    afroHaptics.navigationTap()
                    activeLegalDoc = LegalDocumentType.PRIVACY
                }
            )
            HorizontalDivider(color = borderColor)
            LegalNavRow(
                iconRes = R.drawable.ic_solar_info_circle_linear,
                title = tr("Mentions légales", "Legal Notice", "Aviso Legal"),
                subtitle = tr("Éditeur André Koutomi, hébergement et propriété intellectuelle", "Publisher André Koutomi, hosting & IP", "Editor André Koutomi, alojamiento y propiedad"),
                subtleSurfaceColor = subtleSurfaceColor,
                titleColor = titleColor,
                mutedColor = mutedColor,
                onClick = {
                    afroHaptics.navigationTap()
                    activeLegalDoc = LegalDocumentType.LEGAL_NOTICE
                }
            )
            HorizontalDivider(color = borderColor)
            LegalNavRow(
                iconRes = R.drawable.ic_solar_magic_stick_linear,
                title = tr("Licences open source", "Open Source Licenses", "Licencias de código abierto"),
                subtitle = tr("Bibliothèques tierces intégrées à l'application", "Third-party libraries included in the app", "Bibliotecas de terceros incluidas"),
                subtleSurfaceColor = subtleSurfaceColor,
                titleColor = titleColor,
                mutedColor = mutedColor,
                onClick = {
                    afroHaptics.navigationTap()
                    activeLegalDoc = LegalDocumentType.OPEN_SOURCE
                }
            )
        }

        // 3. PERMISSIONS USED
        PrivacySectionBlock(
            title = tr("Permissions utilisées", "Permissions used", "Permisos utilizados"),
            subtitle = tr("Accès strictement liés aux fonctionnalités actives", "Access strictly tied to active features", "Accesos estrictamente ligados a funciones activas"),
            cardColor = cardColor,
            borderColor = borderColor,
            titleColor = titleColor,
            mutedColor = mutedColor
        ) {
            PrivacyPermissionRow(
                iconRes = R.drawable.ic_solar_bell_linear,
                title = tr("Notifications", "Notifications", "Notificaciones"),
                subtitle = tr("Minuteur de cuisson et alertes en direct", "Cooking timer and live alerts", "Temporizador de cocción y alertas en vivo"),
                statusLabel = if (notificationsEnabled) tr("Actif", "Active", "Activo") else tr("Désactivé", "Off", "Desactivado"),
                isActive = notificationsEnabled,
                subtleSurfaceColor = subtleSurfaceColor,
                titleColor = titleColor,
                mutedColor = mutedColor,
                onClick = {
                    val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                        putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                    }
                    runCatching { context.startActivity(intent) }
                }
            )
            HorizontalDivider(color = borderColor)
            PrivacyPermissionRow(
                iconRes = R.drawable.ic_solar_smartphone_linear,
                title = tr("Superposition à l'écran", "Display over other apps", "Mostrar sobre otras apps"),
                subtitle = tr(
                    "Permet de réveiller l'appareil et d'afficher les alertes prioritaires",
                    "Allows waking the device and showing priority alerts",
                    "Permite despertar el dispositivo y mostrar alertas prioritarias"
                ),
                statusLabel = if (overlayEnabled) tr("Actif", "Active", "Activo") else tr("Activer", "Enable", "Activar"),
                isActive = overlayEnabled,
                subtleSurfaceColor = subtleSurfaceColor,
                titleColor = titleColor,
                mutedColor = mutedColor,
                onClick = {
                    val intent = Intent(
                        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:${context.packageName}")
                    )
                    runCatching { context.startActivity(intent) }
                }
            )
            HorizontalDivider(color = borderColor)
            PrivacyPermissionRow(
                iconRes = R.drawable.ic_solar_stopwatch_linear,
                title = tr("Réveil sur écran verrouillé", "Wake & lockscreen alerts", "Alertas en pantalla bloqueada"),
                subtitle = tr(
                    "Allumer l'écran lorsqu'une notification d'alerte est envoyée",
                    "Turn screen on when an alert notification arrives",
                    "Encender la pantalla al recibir una notificación de alerta"
                ),
                statusLabel = if (fullScreenIntentEnabled) tr("Actif", "Active", "Activo") else tr("Activer", "Enable", "Activar"),
                isActive = fullScreenIntentEnabled,
                subtleSurfaceColor = subtleSurfaceColor,
                titleColor = titleColor,
                mutedColor = mutedColor,
                onClick = {
                    val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                        Intent(
                            Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT,
                            Uri.parse("package:${context.packageName}")
                        )
                    } else {
                        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                        }
                    }
                    runCatching { context.startActivity(intent) }
                }
            )
            HorizontalDivider(color = borderColor)
            PrivacyPermissionRow(
                iconRes = R.drawable.ic_solar_microphone_linear,
                title = tr("Microphone", "Microphone", "Micrófono"),
                subtitle = tr("Dictée vocale et Chef IA en direct uniquement", "Voice dictation and live AI Chef only", "Dictado de voz y Chef IA en vivo únicamente"),
                statusLabel = tr("À la demande", "On demand", "Bajo demanda"),
                isActive = true,
                subtleSurfaceColor = subtleSurfaceColor,
                titleColor = titleColor,
                mutedColor = mutedColor
            )
            HorizontalDivider(color = borderColor)
            PrivacyPermissionRow(
                iconRes = R.drawable.ic_solar_gallery_linear,
                title = tr("Galerie photo", "Photo gallery", "Galería de fotos"),
                subtitle = tr("Photo de profil et partage de plats", "Profile photo and dish sharing", "Foto de perfil y compartir platos"),
                statusLabel = tr("À la demande", "On demand", "Bajo demanda"),
                isActive = true,
                subtleSurfaceColor = subtleSurfaceColor,
                titleColor = titleColor,
                mutedColor = mutedColor
            )
            HorizontalDivider(color = borderColor)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                            data = Uri.fromParts("package", context.packageName, null)
                        }
                        runCatching { context.startActivity(intent) }
                    }
                    .padding(vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(subtleSurfaceColor),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_solar_smartphone_linear),
                        contentDescription = null,
                        tint = afroReadableAccent(),
                        modifier = Modifier.size(18.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = tr("Autorisations système Android", "Android system permissions", "Permisos del sistema Android"),
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = titleColor
                    )
                    Text(
                        text = tr("Ouvrir les réglages de l'application", "Open app info settings", "Abrir los ajustes de la aplicación"),
                        fontSize = 12.sp,
                        color = mutedColor
                    )
                }
                Surface(
                    shape = ExpressivePillShape,
                    color = AfroOrange.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = tr("Ouvrir", "Open", "Abrir"),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = afroReadableAccent(),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
        }

        // 4. COPYRIGHT FOOTER
        Text(
            text = "© 2026 Kokot • ${tr("Développé avec passion par André Koutomi", "Developed with passion by André Koutomi", "Desarrollado con pasión por André Koutomi")}",
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Medium,
            color = mutedColor,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp)
        )
    }

    val selectedDoc = activeLegalDoc
    if (selectedDoc != null) {
        LegalDocumentBottomSheet(
            docType = selectedDoc,
            cardColor = cardColor,
            subtleSurfaceColor = subtleSurfaceColor,
            borderColor = borderColor,
            titleColor = titleColor,
            bodyColor = bodyColor,
            mutedColor = mutedColor,
            onDismiss = { activeLegalDoc = null }
        )
    }
}

@Composable
private fun PrivacySectionBlock(
    title: String,
    subtitle: String,
    cardColor: Color,
    borderColor: Color,
    titleColor: Color,
    mutedColor: Color,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Column(modifier = Modifier.padding(start = 6.dp)) {
            Text(
                text = title,
                fontSize = 15.sp,
                fontWeight = FontWeight.ExtraBold,
                color = titleColor
            )
            Text(
                text = subtitle,
                fontSize = 12.sp,
                color = mutedColor
            )
        }
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = cardColor),
            border = BorderStroke(1.dp, borderColor),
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
private fun AboutMetaRow(
    label: String,
    value: String,
    titleColor: Color,
    mutedColor: Color,
    onClick: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Medium,
            color = mutedColor
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = value,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Bold,
            color = titleColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun LegalNavRow(
    @DrawableRes iconRes: Int,
    title: String,
    subtitle: String,
    subtleSurfaceColor: Color,
    titleColor: Color,
    mutedColor: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(subtleSurfaceColor),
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
                text = title,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Bold,
                color = titleColor
            )
            Text(
                text = subtitle,
                fontSize = 12.sp,
                color = mutedColor,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }

        Icon(
            painter = painterResource(id = R.drawable.ic_solar_alt_arrow_right_linear),
            contentDescription = null,
            tint = mutedColor,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun PrivacyPermissionRow(
    @DrawableRes iconRes: Int,
    title: String,
    subtitle: String,
    statusLabel: String,
    isActive: Boolean,
    subtleSurfaceColor: Color,
    titleColor: Color,
    mutedColor: Color,
    onClick: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(subtleSurfaceColor),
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
                text = title,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Bold,
                color = titleColor
            )
            Text(
                text = subtitle,
                fontSize = 12.sp,
                color = mutedColor
            )
        }

        Surface(
            shape = ExpressivePillShape,
            color = if (isActive) Color(0xFF10B981).copy(alpha = 0.14f) else AfroOrange.copy(alpha = 0.14f)
        ) {
            Text(
                text = statusLabel,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                color = if (isActive) Color(0xFF10B981) else afroReadableAccent(),
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LegalDocumentBottomSheet(
    docType: LegalDocumentType,
    cardColor: Color,
    subtleSurfaceColor: Color,
    borderColor: Color,
    titleColor: Color,
    bodyColor: Color,
    mutedColor: Color,
    onDismiss: () -> Unit
) {
    val docTitle: String
    val docSubtitle: String
    val articles: List<LegalArticle>

    when (docType) {
        LegalDocumentType.CGU -> {
            docTitle = tr(
                "Conditions Générales d'Utilisation",
                "Terms of Service",
                "Condiciones Generales de Uso"
            )
            docSubtitle = tr("Dernière mise à jour : Décembre 2026", "Last updated: December 2026", "Última actualización: Diciembre 2026")
            articles = listOf(
                LegalArticle(
                    heading = tr("1. Objet et acceptation", "1. Purpose and acceptance", "1. Objeto y aceptación"),
                    body = tr(
                        "Les présentes Conditions Générales d'Utilisation (CGU) régissent l'accès et l'utilisation de l'application mobile Kokot, éditée par André Koutomi. En installant ou en utilisant Kokot, vous acceptez sans réserve les présentes CGU.",
                        "These Terms of Service govern access to and use of the Kokot mobile application, published by André Koutomi. By installing or using Kokot, you agree to these Terms.",
                        "Estas Condiciones Generales regulan el acceso y uso de la aplicación móvil Kokot, publicada por André Koutomi."
                    )
                ),
                LegalArticle(
                    heading = tr("2. Accès au service et compte utilisateur", "2. Service access and user account", "2. Acceso y cuenta de usuario"),
                    body = tr(
                        "Kokot est accessible en mode local sans inscription ou avec un compte personnel (e-mail ou Google Sign-In) permettant la synchronisation de vos favoris, de votre liste de marché et de votre profil. Vous êtes responsable de la confidentialité de vos identifiants.",
                        "Kokot can be used locally without registration or with a personal account (email or Google Sign-In) to sync favorites, market lists, and your profile. You are responsible for keeping your credentials confidential.",
                        "Kokot se puede usar en modo local o con una cuenta personal para sincronizar favoritos y listas."
                    )
                ),
                LegalArticle(
                    heading = tr("3. Contenus culinaires et communauté", "3. Culinary content and community", "3. Contenido culinario y comunidad"),
                    body = tr(
                        "Les recettes, fiches, visuels et guides proposés dans l'application sont destinés à un usage personnel et non commercial. Lorsque vous publiez des photos ou commentaires dans l'espace Communauté, vous garantissez en détenir les droits et vous engagez à respecter la courtoisie et la loi.",
                        "Recipes, guides, and visuals in the app are intended for personal, non-commercial use. When posting photos or comments in the Community space, you warrant that you hold the necessary rights and agree to remain respectful and lawful.",
                        "Las recetas y guías son para uso personal. Al publicar en la Comunidad, garantizas tener los derechos necesarios."
                    )
                ),
                LegalArticle(
                    heading = tr("4. Assistant Chef IA et avertissement sanitaire", "4. AI Chef assistant and health disclaimer", "4. Asistente Chef IA y aviso sanitario"),
                    body = tr(
                        "Le Chef IA fournit des suggestions culinaires générées par intelligence artificielle. Les temps de cuisson, portions, valeurs nutritionnelles et substituts d'ingrédients sont donnés à titre purement indicatif. Vérifiez systématiquement les allergènes et la bonne cuisson des aliments avant consommation.",
                        "AI Chef provides AI-generated culinary suggestions. Cooking times, servings, nutritional values, and ingredient substitutions are for guidance only. Always verify allergens and proper food cooking before consumption.",
                        "El Chef IA ofrece sugerencias orientativas. Verifica siempre los alérgenos y la cocción adecuada."
                    )
                ),
                LegalArticle(
                    heading = tr("5. Disponibilité et mises à jour", "5. Availability and updates", "5. Disponibilidad y actualizaciones"),
                    body = tr(
                        "L'éditeur s'efforce d'assurer la disponibilité continue de Kokot, mais se réserve le droit d'effectuer des opérations de maintenance, de modifier les fonctionnalités ou de publier des mises à jour correctives sans préavis.",
                        "The publisher strives to keep Kokot available continuously, while reserving the right to perform maintenance, update features, or release corrective updates without prior notice.",
                        "El editor se esfuerza por mantener la disponibilidad continua de Kokot y puede realizar mantenimientos o actualizaciones."
                    )
                )
            )
        }

        LegalDocumentType.PRIVACY -> {
            docTitle = tr("Politique de confidentialité", "Privacy Policy", "Política de Privacidad")
            docSubtitle = tr("Conforme au RGPD • Zéro pistage publicitaire", "GDPR compliant • Zero ad tracking", "Conforme al RGPD • Sin rastreo")
            articles = listOf(
                LegalArticle(
                    heading = tr("1. Responsable du traitement", "1. Data controller", "1. Responsable del tratamiento"),
                    body = tr(
                        "Le responsable du traitement des données est André Koutomi (kokotcuisine@gmail.com). Kokot ne revend, ne loue et ne partage aucune donnée personnelle à des tiers publicitaires.",
                        "The data controller is André Koutomi (kokotcuisine@gmail.com). Kokot never sells, rents, or shares personal data with advertising third parties.",
                        "El responsable del tratamiento es André Koutomi (kokotcuisine@gmail.com). Kokot no vende datos personales."
                    )
                ),
                LegalArticle(
                    heading = tr("2. Données collectées", "2. Data collected", "2. Datos recopilados"),
                    body = tr(
                        "• Mode local : vos favoris, liste de marché, préférences de thème/langue et photo de profil restent stockés localement sur votre appareil.\n• Compte connecté : adresse e-mail, nom d'affichage, terroir favori, bio et données synchronisées (favoris, planning, marché).\n• Signalements & Diagnostics : uniquement les rapports de bugs que vous soumettez volontairement et les journaux techniques d'erreurs.",
                        "• Local mode: favorites, market list, theme/language preferences, and profile photo remain stored locally on your device.\n• Signed-in account: email address, display name, favorite terroir, bio, and synced favorites/planner/market data.\n• Diagnostics: only bug reports you explicitly submit and technical crash logs.",
                        "• Modo local: favoritos, lista y preferencias locales.\n• Cuenta conectada: correo, nombre y datos sincronizados."
                    )
                ),
                LegalArticle(
                    heading = tr("3. Hébergement et sous-traitants", "3. Hosting and processors", "3. Alojamiento y encargados"),
                    body = tr(
                        "Les données synchronisées sont hébergées sur Supabase (authentification et base de données sécurisée). Les requêtes vocales ou textuelles envoyées au Chef IA sont traitées via l'API Google Gemini uniquement lorsque vous initiez une interaction. Les notifications de mise à jour utilisent Firebase Hosting.",
                        "Synced data is hosted on Supabase (authentication and secure database). Voice or text prompts sent to AI Chef are processed via the Google Gemini API only when you initiate an interaction.",
                        "Los datos sincronizados se alojan en Supabase y las consultas al Chef IA se procesan mediante Google Gemini."
                    )
                ),
                LegalArticle(
                    heading = tr("4. Vos droits", "4. Your rights", "4. Tus derechos"),
                    body = tr(
                        "Vous disposez d'un droit d'accès, de rectification et de suppression de vos données. Vous pouvez modifier votre profil directement dans l'application (« Mon profil ») ou demander la suppression complète de votre compte en écrivant à kokotcuisine@gmail.com.",
                        "You have the right to access, rectify, and delete your data. You can edit your profile directly in the app ('My Profile') or request full account deletion by writing to kokotcuisine@gmail.com.",
                        "Tienes derecho de acceso, rectificación y eliminación escribiendo a kokotcuisine@gmail.com."
                    )
                )
            )
        }

        LegalDocumentType.LEGAL_NOTICE -> {
            docTitle = tr("Mentions légales", "Legal Notice", "Aviso Legal")
            docSubtitle = "Kokot • com.afrocuisto.app"
            articles = listOf(
                LegalArticle(
                    heading = tr("Éditeur de l'application", "App Publisher", "Editor de la aplicación"),
                    body = tr(
                        "Nom : André Koutomi\nE-mail : kokotcuisine@gmail.com / andre@afrocuisto.app\nApplication : Kokot (version ${BuildConfig.VERSION_NAME}, build ${BuildConfig.VERSION_CODE})",
                        "Name: André Koutomi\nEmail: kokotcuisine@gmail.com / andre@afrocuisto.app\nApplication: Kokot (version ${BuildConfig.VERSION_NAME}, build ${BuildConfig.VERSION_CODE})",
                        "Nombre: André Koutomi\nCorreo: kokotcuisine@gmail.com / andre@afrocuisto.app"
                    )
                ),
                LegalArticle(
                    heading = tr("Hébergement & Infrastructure", "Hosting & Infrastructure", "Alojamiento e Infraestructura"),
                    body = tr(
                        "Base de données et authentification : Supabase Inc.\nDistribution OTA & télémétrie technique : Google Firebase\nServices d'intelligence artificielle : Google Gemini API",
                        "Database and authentication: Supabase Inc.\nOTA distribution & technical telemetry: Google Firebase\nAI services: Google Gemini API",
                        "Base de datos y autenticación: Supabase Inc.\nDistribución OTA: Google Firebase"
                    )
                ),
                LegalArticle(
                    heading = tr("Propriété intellectuelle", "Intellectual Property", "Propiedad Intelectual"),
                    body = tr(
                        "L'ensemble des éléments graphiques, logos, textes, interfaces et codes sources composant l'application Kokot sont la propriété exclusive d'André Koutomi, sauf mention contraire ou licences open source tierces.",
                        "All graphic elements, logos, texts, interfaces, and source code comprising Kokot are the exclusive property of André Koutomi, unless otherwise stated or covered by third-party open-source licenses.",
                        "Todos los elementos gráficos, logotipos, textos y código fuente de Kokot son propiedad de André Koutomi."
                    )
                )
            )
        }

        LegalDocumentType.OPEN_SOURCE -> {
            docTitle = tr("Licences open source", "Open Source Licenses", "Licencias de código abierto")
            docSubtitle = tr("Composants utilisés par Kokot", "Components used by Kokot", "Componentes utilizados por Kokot")
            articles = listOf(
                LegalArticle(
                    heading = "Jetpack Compose & Material 3 (Apache 2.0)",
                    body = "Copyright The Android Open Source Project. Licensed under the Apache License, Version 2.0."
                ),
                LegalArticle(
                    heading = "Kotlin & Kotlinx Serialization (Apache 2.0)",
                    body = "Copyright JetBrains s.r.o. and contributors. Licensed under the Apache License, Version 2.0."
                ),
                LegalArticle(
                    heading = "Coil Image Loading (Apache 2.0)",
                    body = "Copyright Coil Contributors. Licensed under the Apache License, Version 2.0."
                ),
                LegalArticle(
                    heading = "OkHttp (Apache 2.0)",
                    body = "Copyright Square, Inc. Licensed under the Apache License, Version 2.0."
                )
            )
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = cardColor,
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
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = docTitle,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = titleColor
                )
                Text(
                    text = docSubtitle,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = afroReadableAccent()
                )
            }

            articles.forEach { article ->
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = subtleSurfaceColor,
                    border = BorderStroke(1.dp, borderColor),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = article.heading,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = titleColor
                        )
                        Text(
                            text = article.body,
                            fontSize = 12.5.sp,
                            lineHeight = 18.5.sp,
                            color = bodyColor
                        )
                    }
                }
            }

            Button(
                onClick = onDismiss,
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
                    text = tr("Fermer", "Close", "Cerrar"),
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 14.sp
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}
