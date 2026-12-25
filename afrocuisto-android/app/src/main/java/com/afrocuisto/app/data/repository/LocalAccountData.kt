package com.afrocuisto.app.data.repository

import android.app.Activity
import android.content.Intent
import android.os.Process
import com.afrocuisto.app.service.CookingTimerService
import java.io.File

/**
 * What the phone keeps for the account: lists, planned meals, favourites, notes, chats, photo, session.
 * A new account adopts whatever is found locally, so a deleted account must leave nothing behind.
 */
object LocalAccountData {
    const val EXTRA_ACCOUNT_DELETED = "com.afrocuisto.app.ACCOUNT_DELETED"

    /** About the phone or the app itself, not the person. */
    private val keptPreferences = setOf(
        "afrocuisto_startup_prefs.xml",
        "afrocuisto_ota_prefs.xml",
        "afrocuisto_update_notif_prefs.xml",
        "afrocuisto_notifications_prefs.xml"
    )

    /** Only what Kokot writes: libraries keep their own files in the same folders. */
    private val otherOwnPreferences = setOf("ai_chef_history.xml")

    fun filesToErase(dataDir: File): List<File> {
        val preferences = File(dataDir, "shared_prefs").listFiles().orEmpty().filter {
            it.name !in keptPreferences && (it.name.startsWith("afrocuisto_") || it.name in otherOwnPreferences)
        }
        val stores = File(dataDir, "files/datastore").listFiles().orEmpty().toList()
        return preferences + stores + File(dataDir, "files/profile")
    }

    /**
     * The repositories hold these files in memory and would write them back:
     * the app starts again in a new process, on the sign-in page.
     */
    fun eraseAndRestart(activity: Activity) {
        activity.stopService(Intent(activity, CookingTimerService::class.java))
        val restart = activity.packageManager.getLaunchIntentForPackage(activity.packageName)?.component
            ?.let { Intent.makeRestartActivityTask(it).putExtra(EXTRA_ACCOUNT_DELETED, true) }
        filesToErase(activity.dataDir).forEach { it.deleteRecursively() }
        if (restart != null) activity.startActivity(restart)
        Process.killProcess(Process.myPid())
    }
}
