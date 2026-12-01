package com.myra.ai.apps

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent

data class LaunchableApp(val label: String, val packageName: String)

/**
 * Lists apps that have a launcher icon, using the package-visibility <queries> declared in the manifest.
 * Does not claim visibility into every installed app.
 */
class AppRepository(context: Context) {

    private val appContext = context.applicationContext
    private val pm = appContext.packageManager

    fun launchableApps(): List<LaunchableApp> {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return pm.queryIntentActivities(intent, 0)
            .map { LaunchableApp(it.loadLabel(pm).toString(), it.activityInfo.packageName) }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase() }
    }

    fun findByName(query: String): LaunchableApp? {
        val q = query.lowercase().trim()
        if (q.isEmpty()) return null
        val apps = launchableApps()
        return apps.firstOrNull { it.label.lowercase() == q }
            ?: apps.firstOrNull { it.label.lowercase().contains(q) }
    }

    /** Returns true only when the launch intent was actually started. */
    fun launch(packageName: String): Boolean {
        val intent = pm.getLaunchIntentForPackage(packageName) ?: return false
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return try {
            appContext.startActivity(intent)
            true
        } catch (e: ActivityNotFoundException) {
            false
        } catch (e: SecurityException) {
            false
        }
    }
}
