package com.afrocuisto.app.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.afrocuisto.app.data.repository.RecipeProgressRepository

class RecipeProgressActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        RecipeProgressRepository.init(context)
        val recipeId = intent?.getStringExtra(EXTRA_RECIPE_ID).orEmpty()
        when (intent?.action) {
            ACTION_NEXT_STEP -> if (recipeId.isNotBlank()) RecipeProgressRepository.advanceStep(recipeId)
            ACTION_PREV_STEP -> if (recipeId.isNotBlank()) RecipeProgressRepository.previousStep(recipeId)
            ACTION_DISMISS -> RecipeProgressRepository.dismissActiveNotificationOnly()
        }
    }

    companion object {
        const val ACTION_NEXT_STEP = "com.afrocuisto.app.action.RECIPE_PROGRESS_NEXT_STEP"
        const val ACTION_PREV_STEP = "com.afrocuisto.app.action.RECIPE_PROGRESS_PREV_STEP"
        const val ACTION_DISMISS = "com.afrocuisto.app.action.RECIPE_PROGRESS_DISMISS"
        const val EXTRA_RECIPE_ID = "extra_recipe_id"
    }
}
