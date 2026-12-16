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
import com.afrocuisto.app.data.repository.RecipePreparationProgress

object RecipeProgressNotificationManager {

    private const val LEGACY_CHANNEL_ID = "afrocuisto_recipe_progress"
    private const val CHANNEL_ID = "afrocuisto_recipe_progress_v2"
    private const val NOTIFICATION_ID = 4102
    private const val ACCENT_ORANGE = 0xFF6B0103.toInt()

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.deleteNotificationChannel(LEGACY_CHANNEL_ID)
            if (nm.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "Suivi de recette en cours",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = "Suivi interactif de la préparation et de la cuisson dans la barre de statut"
                    setSound(null, null)
                    enableVibration(false)
                    setShowBadge(false)
                    lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
                }
                nm.createNotificationChannel(channel)
            }
        }
    }

    fun showOrUpdate(context: Context, progress: RecipePreparationProgress) {
        if (!progress.hasStarted || progress.isFinished) {
            cancel(context)
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        ensureChannel(context)
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(CookingTimerService.EXTRA_RECIPE_ID, progress.recipeId)
        }
        val openPendingIntent = PendingIntent.getActivity(
            context,
            4100,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val summaryLine = progress.summaryLine()
        val phaseSubText = if (progress.isFinished) "Terminée" else progress.phaseStatusLabel()

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_afrocuisto)
            .setContentTitle(progress.recipeName)
            .setContentText(summaryLine)
            .setSubText(phaseSubText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(summaryLine))
            .setColor(ACCENT_ORANGE)
            .setProgress(100, progress.progressPercent, false)
            .setContentIntent(openPendingIntent)
            .setOnlyAlertOnce(true)
            .setOngoing(!progress.isFinished)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setShowWhen(true)

        if (progress.phaseStepIndex > 0 && !progress.isFinished) {
            builder.addAction(
                0,
                "Précédent",
                actionPendingIntent(
                    context = context,
                    requestCode = 4101,
                    action = RecipeProgressActionReceiver.ACTION_PREV_STEP,
                    recipeId = progress.recipeId
                )
            )
        }

        if (!progress.isFinished && progress.phaseTotalSteps > 0) {
            val nextLabel = if (progress.phaseStepIndex >= progress.phaseTotalSteps - 1) {
                "Terminer"
            } else {
                "Étape suivante"
            }
            builder.addAction(
                0,
                nextLabel,
                actionPendingIntent(
                    context = context,
                    requestCode = 4102,
                    action = RecipeProgressActionReceiver.ACTION_NEXT_STEP,
                    recipeId = progress.recipeId
                )
            )
        }

        builder.addAction(
            0,
            "Fermer",
            actionPendingIntent(
                context = context,
                requestCode = 4103,
                action = RecipeProgressActionReceiver.ACTION_DISMISS,
                recipeId = progress.recipeId
            )
        )

        nm.notify(NOTIFICATION_ID, builder.build())
    }

    fun cancel(context: Context) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.cancel(NOTIFICATION_ID)
    }

    private fun actionPendingIntent(
        context: Context,
        requestCode: Int,
        action: String,
        recipeId: String
    ): PendingIntent {
        val intent = Intent(context, RecipeProgressActionReceiver::class.java).apply {
            this.action = action
            putExtra(RecipeProgressActionReceiver.EXTRA_RECIPE_ID, recipeId)
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
