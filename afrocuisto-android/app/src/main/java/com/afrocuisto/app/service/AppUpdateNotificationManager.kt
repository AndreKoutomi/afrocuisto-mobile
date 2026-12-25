package com.afrocuisto.app.service

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.afrocuisto.app.MainActivity
import com.afrocuisto.app.R
import com.afrocuisto.app.data.ota.OtaReleaseInfo
import com.afrocuisto.app.data.ota.ReleaseNews

object AppUpdateNotificationManager {

    const val EXTRA_OPEN_UPDATES = "open_app_updates"

    // Nouveau canal en importance normale : plus de bandeau surgissant ni de vibration.
    // L'ancien canal (importance haute) est supprimé à la création du nouveau.
    private const val CHANNEL_ID = "afrocuisto_app_updates_quiet"
    private const val LEGACY_CHANNEL_ID = "afrocuisto_app_updates"
    private const val NOTIFICATION_ID = 4201
    private const val ACCENT_RED = 0xFF6B0103.toInt()
    private const val PREFS_NAME = "afrocuisto_update_notif_prefs"
    private const val KEY_LAST_NOTIFIED_VERSION = "last_notified_version_code"
    private const val KEY_LAST_READY_NOTIFIED_VERSION = "last_ready_notified_version_code"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (nm.getNotificationChannel(LEGACY_CHANNEL_ID) != null) {
                runCatching { nm.deleteNotificationChannel(LEGACY_CHANNEL_ID) }
            }
            if (nm.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "Mises à jour de l'application",
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = "Notifie lorsqu'une nouvelle version de Kokot est disponible"
                    enableVibration(false)
                    setSound(null, null)
                    setShowBadge(true)
                    lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
                }
                nm.createNotificationChannel(channel)
            }
        }
    }

    fun showUpdateAvailable(
        context: Context,
        release: OtaReleaseInfo,
        isReadyToInstall: Boolean = false
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        // Une seule notification par version et par état (disponible / prête). Si elle a été
        // balayée, elle n'est pas reposée à chaque lancement : l'écran Mises à jour reste
        // accessible depuis le profil.
        val prefKey = if (isReadyToInstall) KEY_LAST_READY_NOTIFIED_VERSION else KEY_LAST_NOTIFIED_VERSION
        if (prefs.getInt(prefKey, -1) >= release.versionCode) {
            return
        }

        ensureChannel(context)
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_UPDATES, true)
        }
        val openPendingIntent = PendingIntent.getActivity(
            context,
            4200,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = if (isReadyToInstall) {
            "Mise à jour prête • v${release.versionName}"
        } else {
            "Mise à jour disponible • v${release.versionName}"
        }
        val baseBody = if (isReadyToInstall) {
            "La version ${release.versionName} est téléchargée, touchez pour l'installer."
        } else {
            "Touchez pour voir les nouveautés de la version ${release.versionName}."
        }
        val notes = ReleaseNews.of(release).joinToString("\n") { "• ${it.title.fr}" }
        val bigText = if (notes.isNotBlank()) "$baseBody\n$notes" else baseBody

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_afrocuisto)
            .setContentTitle(title)
            .setContentText(baseBody)
            .setSubText("Mise à jour Kokot")
            .setStyle(NotificationCompat.BigTextStyle().bigText(bigText))
            .setColor(ACCENT_RED)
            .setContentIntent(openPendingIntent)
            .setAutoCancel(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setOngoing(false)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_RECOMMENDATION)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setShowWhen(true)
            .build()

        runCatching {
            nm.notify(NOTIFICATION_ID, notification)
            prefs.edit()
                .putInt(prefKey, release.versionCode)
                // Prête implique disponible : on ne renverra pas l'annonce « disponible » ensuite.
                .putInt(KEY_LAST_NOTIFIED_VERSION, maxOf(prefs.getInt(KEY_LAST_NOTIFIED_VERSION, -1), release.versionCode))
                .apply()
        }
    }

    fun cancel(context: Context) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.cancel(NOTIFICATION_ID)
    }
}
