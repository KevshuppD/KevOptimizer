package com.kevshupp.kevoptimizer.data

import android.app.usage.StorageStatsManager
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Process
import android.os.storage.StorageManager
import android.provider.Settings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class AppEntry(
    val pkg: String, val label: String, val sizeBytes: Long, val cacheBytes: Long,
    val lastUsed: Long, val foregroundMs: Long
)

object AppTools {
    private const val DAY = 86_400_000L

    suspend fun load(context: Context): List<AppEntry> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val now = System.currentTimeMillis()
        val usage = (context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager)
            .queryAndAggregateUsageStats(now - 90 * DAY, now)
        val storage = context.getSystemService(Context.STORAGE_STATS_SERVICE) as StorageStatsManager
        val user = Process.myUserHandle()
        pm.getInstalledApplications(0)
            .filter { pm.getLaunchIntentForPackage(it.packageName) != null && it.packageName != context.packageName }
            .map { info ->
                val st = try { storage.queryStatsForPackage(StorageManager.UUID_DEFAULT, info.packageName, user) } catch (e: Exception) { null }
                val u = usage[info.packageName]
                AppEntry(
                    info.packageName, pm.getApplicationLabel(info).toString(),
                    st?.let { it.appBytes + it.dataBytes } ?: 0L, st?.cacheBytes ?: 0L,
                    u?.lastTimeUsed ?: 0L, u?.totalTimeInForeground ?: 0L
                )
            }
    }

    /** Apps con icono de launcher, por nombre (ligero: sin estadísticas de uso). */
    suspend fun launchable(context: Context): List<Pair<String, String>> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        pm.getInstalledApplications(0)
            .filter { pm.getLaunchIntentForPackage(it.packageName) != null && it.packageName != context.packageName }
            .map { it.packageName to pm.getApplicationLabel(it).toString() }
            .sortedBy { it.second.lowercase() }
    }

    fun uninstallIntent(pkg: String) = Intent(Intent.ACTION_DELETE, Uri.parse("package:$pkg")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    fun appInfoIntent(pkg: String) = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$pkg")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
}
