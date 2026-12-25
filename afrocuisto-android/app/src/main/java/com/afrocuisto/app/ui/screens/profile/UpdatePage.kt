package com.afrocuisto.app.ui.screens.profile

import android.text.format.DateFormat
import android.text.format.DateUtils
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import com.afrocuisto.app.data.network.NetworkMonitor
import com.afrocuisto.app.data.ota.NewsItem
import com.afrocuisto.app.data.ota.OtaReleaseInfo
import com.afrocuisto.app.data.ota.OtaStatus
import com.afrocuisto.app.data.ota.OtaUiState
import com.afrocuisto.app.data.ota.OtaUpdateManager
import com.afrocuisto.app.data.ota.ReleaseNews
import com.afrocuisto.app.ui.components.rememberAfroHaptics
import com.afrocuisto.app.ui.i18n.LocalAppLanguage
import com.afrocuisto.app.ui.i18n.tr
import com.afrocuisto.app.ui.theme.AfroBurgundy
import com.afrocuisto.app.ui.theme.NexaFontFamily
import java.util.Date
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val FRESH_CHECK_MS = 60_000L

/** Several builds can share a version name: the build number then tells them apart. */
private fun versionLabel(release: OtaReleaseInfo, installed: OtaUiState): String =
    if (release.versionName == installed.currentVersionName) "${release.versionName} (${release.versionCode})" else release.versionName

/** What the installed version is, what the next one brings, and one button for the next step. */
@Composable
internal fun UpdatePage(state: OtaUiState, manager: OtaUpdateManager, palette: ProfilePalette) {
    val context = LocalContext.current
    val haptics = rememberAfroHaptics()
    val lifecycle by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    val isInFront = lifecycle.isAtLeast(Lifecycle.State.RESUMED)
    val isOnline by NetworkMonitor.isOnline.collectAsState()
    val installedNews by produceState(emptyList<NewsItem>()) {
        value = withContext(Dispatchers.IO) { ReleaseNews.installed(context) }
    }

    // Download and installation are a single request: the user is not asked twice.
    var wantsInstall by rememberSaveable { mutableStateOf(false) }
    val mayInstall = remember(isInFront, state.status) { manager.canInstallPackages() }

    LaunchedEffect(isOnline) {
        val isFresh = System.currentTimeMillis() - state.lastCheckedAt < FRESH_CHECK_MS
        val canCheck = when (state.status) {
            OtaStatus.IDLE, OtaStatus.ERROR -> true
            OtaStatus.UP_TO_DATE, OtaStatus.UPDATE_AVAILABLE -> !isFresh
            else -> false
        }
        if (canCheck) manager.checkForUpdates()
    }
    LaunchedEffect(isInFront, state.status, mayInstall) {
        when (state.status) {
            OtaStatus.READY_TO_INSTALL -> if (wantsInstall && isInFront && mayInstall) {
                wantsInstall = false
                manager.launchInstall(context)
            }
            OtaStatus.DOWNLOADING -> Unit
            else -> wantsInstall = false
        }
    }

    Surface(shape = RoundedCornerShape(28.dp), color = AfroBurgundy, contentColor = Color.White, modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .animateContentSize(tween(220))
                .padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            val release = state.availableRelease
            val version = release?.let { versionLabel(it, state) }.orEmpty()
            val size = release?.sizeBytes?.takeIf { it > 0L }?.let(OtaUpdateManager::formatBytes)
            val installedLine = tr(
                "Version installée : ${state.currentVersionName}", "Installed version: ${state.currentVersionName}",
                "Versión instalada: ${state.currentVersionName}"
            )

            when (state.status) {
                OtaStatus.IDLE, OtaStatus.CHECKING -> StatusText(
                    tr("Recherche d'une mise à jour…", "Looking for an update…", "Buscando una actualización…"), installedLine
                )
                OtaStatus.UP_TO_DATE -> StatusText(
                    tr("Kokot est à jour", "Kokot is up to date", "Kokot está al día"),
                    listOfNotNull(installedLine, checkedAt(state.lastCheckedAt)).joinToString("\n")
                )
                OtaStatus.UPDATE_AVAILABLE -> StatusText(
                    tr("La version $version est disponible", "Version $version is available", "La versión $version está disponible"),
                    listOfNotNull(size?.let { tr("$it à télécharger", "$it to download", "$it por descargar") }, installedLine).joinToString("\n")
                )
                OtaStatus.DOWNLOADING -> StatusText(
                    tr("Téléchargement de la version $version", "Downloading version $version", "Descargando la versión $version"),
                    tr("Vous pouvez continuer à utiliser Kokot.", "You can keep using Kokot.", "Puedes seguir usando Kokot.")
                )
                OtaStatus.READY_TO_INSTALL -> StatusText(
                    tr("La version $version est prête", "Version $version is ready", "La versión $version está lista"),
                    if (mayInstall) {
                        tr(
                            "Android vous demande de confirmer. Votre compte et vos listes sont conservés.",
                            "Android asks you to confirm. Your account and lists are kept.",
                            "Android te pide confirmar. Tu cuenta y tus listas se conservan."
                        )
                    } else {
                        tr(
                            "Android demande une seule fois d'autoriser Kokot à installer ses mises à jour. Activez l'autorisation, puis revenez ici.",
                            "Android asks once to let Kokot install its updates. Turn the permission on, then come back here.",
                            "Android pide una sola vez que permitas a Kokot instalar sus actualizaciones. Activa el permiso y vuelve aquí."
                        )
                    }
                )
                OtaStatus.ERROR -> StatusText(
                    when {
                        !isOnline -> tr("Vous êtes hors connexion", "You are offline", "Estás sin conexión")
                        release != null -> tr("Le téléchargement n'a pas abouti", "The download did not finish", "La descarga no terminó")
                        else -> tr("Vérification impossible", "Could not check", "No se pudo comprobar")
                    },
                    if (isOnline) {
                        tr("Réessayez dans un instant.", "Try again in a moment.", "Vuelve a intentarlo en un momento.")
                    } else {
                        tr("La recherche reprendra avec la connexion.", "The search resumes with the connection.", "La búsqueda continuará con la conexión.")
                    }
                )
            }

            if (state.status == OtaStatus.CHECKING || state.status == OtaStatus.IDLE) {
                LinearProgressIndicator(color = Color.White, trackColor = Color.White.copy(alpha = 0.22f), modifier = Modifier.fillMaxWidth())
            }
            if (state.status == OtaStatus.DOWNLOADING) DownloadProgress(state)

            val download = {
                haptics.selectionTick()
                wantsInstall = true
                manager.startHighSpeedDownload()
            }
            when (state.status) {
                OtaStatus.IDLE, OtaStatus.CHECKING -> Unit
                OtaStatus.UPDATE_AVAILABLE -> CardButton(tr("Mettre à jour", "Update", "Actualizar"), onClick = download)
                OtaStatus.DOWNLOADING -> CardButton(tr("Annuler", "Cancel", "Cancelar"), isMain = false) {
                    haptics.selectionTick()
                    wantsInstall = false
                    manager.cancelDownload()
                }
                OtaStatus.READY_TO_INSTALL -> CardButton(
                    if (mayInstall) tr("Installer", "Install", "Instalar") else tr("Autoriser et installer", "Allow and install", "Permitir e instalar")
                ) {
                    haptics.selectionTick()
                    // Without the permission, this opens the settings: the installation follows on the way back.
                    wantsInstall = !mayInstall
                    manager.launchInstall(context)
                }
                OtaStatus.ERROR -> if (release != null) {
                    CardButton(tr("Reprendre le téléchargement", "Download again", "Volver a descargar"), onClick = download)
                } else {
                    CardButton(tr("Réessayer", "Try again", "Reintentar")) {
                        haptics.selectionTick()
                        manager.checkForUpdates()
                    }
                }
                OtaStatus.UP_TO_DATE -> CardButton(tr("Vérifier à nouveau", "Check again", "Comprobar de nuevo"), isMain = false) {
                    haptics.selectionTick()
                    manager.checkForUpdates()
                }
            }
        }
    }

    val release = state.availableRelease
    if (release != null) {
        NewsList(
            title = tr(
                "Nouveautés de la version ${versionLabel(release, state)}", "New in version ${versionLabel(release, state)}",
                "Novedades de la versión ${versionLabel(release, state)}"
            ),
            news = remember(release) { ReleaseNews.of(release) },
            whenEmpty = tr(
                "Cette version a été publiée sans liste de nouveautés.", "This version was published without a list of changes.",
                "Esta versión se publicó sin lista de novedades."
            ),
            palette = palette
        )
    } else if (installedNews.isNotEmpty()) {
        NewsList(
            title = tr("Dans votre version", "In your version", "En tu versión"),
            news = installedNews,
            whenEmpty = "",
            palette = palette
        )
    }
}

@Composable
private fun checkedAt(time: Long): String? {
    if (time == 0L) return null
    val context = LocalContext.current
    val hour = DateFormat.getTimeFormat(context).format(Date(time))
    return if (DateUtils.isToday(time)) {
        tr("Vérifié aujourd'hui à $hour", "Checked today at $hour", "Comprobado hoy a las $hour")
    } else {
        val day = DateFormat.getDateFormat(context).format(Date(time))
        tr("Vérifié le $day à $hour", "Checked on $day at $hour", "Comprobado el $day a las $hour")
    }
}

@Composable
private fun StatusText(title: String, detail: String) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }) {
        Text(title, fontSize = 22.sp, lineHeight = 27.sp, fontWeight = FontWeight.ExtraBold)
        Text(detail, fontSize = 14.sp, lineHeight = 20.sp, color = Color.White.copy(alpha = 0.84f))
    }
}

@Composable
private fun DownloadProgress(state: OtaUiState) {
    val progress by animateFloatAsState(state.progress, tween(300), label = "updateDownload")
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        LinearProgressIndicator(
            progress = { progress },
            color = Color.White,
            trackColor = Color.White.copy(alpha = 0.22f),
            modifier = Modifier.fillMaxWidth()
        )
        val percent = "${(state.progress * 100).toInt()} %"
        val done = OtaUpdateManager.formatBytes(state.downloadedBytes)
        val total = OtaUpdateManager.formatBytes(state.totalBytes)
        Text(
            text = tr("$percent · $done sur $total", "$percent · $done of $total", "$percent · $done de $total"),
            style = TextStyle(fontFamily = NexaFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, fontFeatureSettings = "tnum"),
            color = Color.White.copy(alpha = 0.84f)
        )
    }
}

@Composable
private fun CardButton(text: String, isMain: Boolean = true, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        shape = CircleShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = if (isMain) Color.White else Color.Transparent,
            contentColor = if (isMain) AfroBurgundy else Color.White
        ),
        border = if (isMain) null else BorderStroke(1.dp, Color.White.copy(alpha = 0.5f)),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 50.dp)
    ) {
        Text(text, fontSize = 15.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
    }
}

@Composable
private fun NewsList(title: String, news: List<NewsItem>, whenEmpty: String, palette: ProfilePalette) {
    val language = LocalAppLanguage.current
    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(top = 8.dp)) {
        Text(
            text = title,
            fontSize = 17.sp,
            lineHeight = 22.sp,
            fontWeight = FontWeight.ExtraBold,
            color = palette.title,
            modifier = Modifier
                .padding(horizontal = 4.dp)
                .semantics { heading() }
        )
        if (news.isEmpty()) {
            Text(whenEmpty, fontSize = 14.sp, lineHeight = 20.sp, color = palette.muted, modifier = Modifier.padding(horizontal = 4.dp))
            return@Column
        }
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = palette.card,
            border = BorderStroke(1.dp, palette.border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                news.forEachIndexed { index, item ->
                    if (index > 0) HorizontalDivider(color = palette.border, modifier = Modifier.padding(start = 18.dp))
                    Column(Modifier.padding(horizontal = 18.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(item.title.of(language), fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold, color = palette.title)
                        val text = item.text.of(language)
                        if (text.isNotBlank()) Text(text, fontSize = 13.5.sp, lineHeight = 19.sp, color = palette.body)
                    }
                }
            }
        }
    }
}
