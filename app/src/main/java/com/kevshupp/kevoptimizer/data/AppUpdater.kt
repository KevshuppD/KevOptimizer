package com.kevshupp.kevoptimizer.data

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

data class UpdateInfo(val version: String, val downloadUrl: String, val changelog: String)

/** Actualizaciones desde las releases de GitHub (mismo enfoque que KevMusicPlayer). */
object AppUpdater {
    private const val REPO = "KevshuppD/KevOptimizer"
    private const val PREFS = "settings_prefs"
    private const val KEY_AUTO_CHECK = "update_auto_check"

    /** Buscar actualizaciones al abrir la app (activado por defecto). */
    fun autoCheck(context: Context) = context.getSharedPreferences(PREFS, 0).getBoolean(KEY_AUTO_CHECK, true)
    fun setAutoCheck(context: Context, value: Boolean) =
        context.getSharedPreferences(PREFS, 0).edit().putBoolean(KEY_AUTO_CHECK, value).apply()

    fun currentVersion(context: Context): String =
        context.packageManager.getPackageInfo(context.packageName, PackageManager.PackageInfoFlags.of(0)).versionName ?: "0"

    fun isNewer(current: String, latest: String): Boolean {
        fun parts(v: String) = v.removePrefix("v").substringBefore('-').split('.').map { it.toIntOrNull() ?: 0 }
        val a = parts(current)
        val b = parts(latest)
        for (i in 0 until maxOf(a.size, b.size)) {
            val diff = b.getOrElse(i) { 0 } - a.getOrElse(i) { 0 }
            if (diff != 0) return diff > 0
        }
        return false
    }

    /**
     * La release más reciente, o `null` si no se pudo comprobar. Primero la API; si falla (sin sesión permite
     * 60 consultas por hora por IP), el feed `releases.atom`, que no tiene ese límite.
     */
    suspend fun latestRelease(): UpdateInfo? = withContext(Dispatchers.IO) {
        runCatching { fromApi() }.getOrNull() ?: runCatching { fromFeed() }.getOrNull()
    }

    private fun open(url: String): HttpURLConnection = (URL(url).openConnection() as HttpURLConnection).apply {
        connectTimeout = 10_000
        readTimeout = 30_000
        setRequestProperty("User-Agent", "KevOptimizer-Updater")
    }

    private fun get(url: String): String? {
        val conn = open(url)
        return try {
            if (conn.responseCode == 200) conn.inputStream.bufferedReader().use { it.readText() } else null
        } finally { conn.disconnect() }
    }

    private fun fromApi(): UpdateInfo? {
        val json = JSONObject(get("https://api.github.com/repos/$REPO/releases/latest") ?: return null)
        val tag = json.optString("tag_name").ifBlank { return null }
        val assets = json.optJSONArray("assets") ?: return null
        val apk = (0 until assets.length()).map { assets.getJSONObject(it) }
            .firstOrNull { it.optString("name").endsWith(".apk") }?.optString("browser_download_url") ?: return null
        return UpdateInfo(tag, apk, json.optString("body"))
    }

    private fun fromFeed(): UpdateInfo? {
        val feed = get("https://github.com/$REPO/releases.atom") ?: return null
        val tags = Regex("""/releases/tag/(v\d+\.\d+\.\d+)"""").findAll(feed).map { it.groupValues[1] }.distinct()
            .sortedWith { a, b -> if (a == b) 0 else if (isNewer(a, b)) 1 else -1 }
        // El feed también trae tags sin release: se ofrece la más alta cuyo APK exista
        return tags.take(3).firstNotNullOfOrNull { tag ->
            val apk = "https://github.com/$REPO/releases/download/$tag/KevOptimizer-$tag.apk"
            val conn = open(apk).apply { requestMethod = "HEAD" }
            val exists = try { conn.responseCode == 200 } finally { conn.disconnect() }
            if (!exists) null
            else UpdateInfo(tag, apk, get("https://raw.githubusercontent.com/$REPO/main/changelog/$tag.md").orEmpty())
        }
    }

    /** Descarga el APK a la caché; devuelve el archivo, o `null` si falla o llega incompleto. */
    suspend fun download(context: Context, url: String, onProgress: (Float) -> Unit): File? = withContext(Dispatchers.IO) {
        val target = File(context.cacheDir, "actualizacion.apk")
        try {
            val conn = open(url)
            try {
                if (conn.responseCode != 200) return@withContext null
                val length = conn.contentLengthLong
                var done = 0L
                conn.inputStream.use { input ->
                    target.outputStream().use { output ->
                        val buffer = ByteArray(64 shl 10)
                        while (true) {
                            ensureActive()
                            val n = input.read(buffer)
                            if (n < 0) break
                            output.write(buffer, 0, n); done += n
                            if (length > 0) onProgress(done.toFloat() / length)
                        }
                    }
                }
                target.takeIf { length <= 0 || done == length }
            } finally { conn.disconnect() }
        } catch (e: java.io.IOException) { null }
    }

    /** Abre el instalador del sistema (Android pide permiso para instalar apps la primera vez). */
    fun install(context: Context, apk: File): Boolean = runCatching {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", apk)
        context.startActivity(
            Intent(Intent.ACTION_VIEW).setDataAndType(uri, "application/vnd.android.package-archive")
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
        )
    }.isSuccess
}
