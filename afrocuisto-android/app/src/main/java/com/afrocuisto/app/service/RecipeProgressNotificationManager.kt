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

    private const val CHANNEL_ID = "afrocuisto_recipe_progress"
    private const val NOTIFICATION_ID = 4102
    private const val ACCENT_ORANGE = 0xFF6B0103.toInt()

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (nm.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "Préparation en cours",
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = "Suivi interactif de la progression de votre recette en cours"
                    setShowBadge(false)
                }
                nm.createNotificationChannel(channel)
            }
        }
    }

    fun showOrUpdate(context: Context, progress: RecipePreparationProgress) {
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

        val stepText = if (progress.totalSteps > 0) {
            if (progress.isFinished) {
                "Préparation terminée • ${progress.totalSteps}/${progress.totalSteps} étapes"
            } else {
                "Étape ${progress.activeStep + 1}/${progress.totalSteps}"
            }
        } else {
            "Préparation en cours"
        }

        val ingredientText = if (progress.totalIngredients > 0) {
            "${progress.checkedIngredientIndices.size}/${progress.totalIngredients} ingr."
        } else {
            ""
        }

        val summaryLine = listOfNotNull(
            stepText,
            ingredientText.takeIf { it.isNotBlank() },
            "${progress.progressPercent}%"
        ).joinToString(" • ")

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_solar_recipes_linear)
            .setContentTitle(progress.recipeName)
            .setContentText(summaryLine)
            .setSubText(if (progress.isFinished) "Terminée" else "Préparation en cours")
            .setStyle(NotificationCompat.BigTextStyle().bigText(summaryLine))
            .setColor(ACCENT_ORANGE)
            .setProgress(100, progress.progressPercent, false)
            .setContentIntent(openPendingIntent)
            .setOnlyAlertOnce(true)
            .setOngoing(!progress.isFinished)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)

        if (progress.activeStep > 0 && !progress.isFinished) {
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

        if (!progress.isFinished && progress.totalSteps > 0) {
            val nextLabel = if (progress.activeStep >= progress.totalSteps - 1) "Terminer" else "Étape suivante"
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
