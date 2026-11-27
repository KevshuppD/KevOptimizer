package com.kevshupp.kevoptimizer.data

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.os.storage.StorageManager
import android.provider.Settings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

data class RamResult(val freeBefore: Long, val freeAfter: Long, val apps: Int)

/** Resultado de "Optimizar ahora". Las medidas de CPU son `null` sin Shizuku. */
data class OptimizeReport(
    val shizuku: Boolean, val cacheBytes: Long, val globalCache: Boolean,
    /** Apps que estaban usando CPU y se detuvieron. */
    val stopped: List<CpuApp>,
    /** Apps que gastan CPU pero no se cierran solas (sistema, mensajería, excepciones). */
    val untouched: List<CpuApp>,
    val cpuBefore: Float?, val cpuAfter: Float?,
    val ramFreeBefore: Long, val ramFreeAfter: Long
) {
    /** Texto corto para el tile. */
    fun summary(): String = when {
        !shizuku -> "Falta Shizuku"
        stopped.isEmpty() -> "Nada pesado"
        else -> "${stopped.size} detenidas"
    }
}

/** Acciones de optimización. Todas se ejecutan solo cuando el usuario las pide. */
object Optimizer {
    /** Apps que nunca se cierran, además de las del sistema, el launcher y el teclado. */
    private val PROTECTED_PREFIXES = listOf(
        "com.kevshupp.",
        // Mensajería: si se detienen, dejan de llegar notificaciones hasta abrirlas
        "com.whatsapp", "org.telegram", "org.thoughtcrime.securesms", "com.facebook.orca", "com.google.android.gm"
    )

    /** Esenciales: esta app, el launcher y el teclado. Nunca se cierran ni se congelan. */
    fun criticalPackages(context: Context): Set<String> {
        val pm = context.packageManager
        val set = mutableSetOf(context.packageName)
        pm.resolveActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME), 0)
            ?.activityInfo?.packageName?.let(set::add)
        Settings.Secure.getString(context.contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD)
            ?.substringBefore('/')?.let(set::add)
        return set
    }

    /** Apps instaladas por el usuario, sin las esenciales ni tus excepciones. */
    fun userApps(context: Context): List<String> {
        val skip = criticalPackages(context) + Exceptions.get(context)
        return context.packageManager.getInstalledApplications(0)
            .filter { it.flags and ApplicationInfo.FLAG_SYSTEM == 0 && it.enabled }
            .map { it.packageName }.filter { it !in skip }
    }

    /** Apps que se pueden cerrar automáticamente: las de [userApps] salvo mensajería y `com.kevshupp.*`. */
    fun closablePackages(context: Context): List<String> {
        val pm = context.packageManager
        return userApps(context).filter { pkg ->
            PROTECTED_PREFIXES.none { pkg.startsWith(it) } &&
                (pm.getApplicationInfo(pkg, 0).flags and ApplicationInfo.FLAG_STOPPED) == 0
        }
    }

    /**
     * Cierra de verdad las apps en segundo plano (`am force-stop`). Solo con Shizuku: desde Android 14,
     * `killBackgroundProcesses` únicamente afecta a la propia app, así que sin Shizuku no hay nada que hacer.
     */
    suspend fun freeRam(context: Context): RamResult? = withContext(Dispatchers.IO) {
        if (!ShizukuHelper.hasPermission()) return@withContext null
        val before = SystemStats.ram(context)
        val pkgs = closablePackages(context)
        if (pkgs.isNotEmpty() && ShizukuHelper.run(pkgs.joinToString("; ") { "am force-stop $it" }).first != 0) return@withContext null
        delay(1500)
        val after = SystemStats.ram(context)
        RamResult(before.total - before.used, after.total - after.used, pkgs.size)
    }

    /** Vacía la caché de esta app. */
    suspend fun clearOwnCache(context: Context): Long = withContext(Dispatchers.IO) {
        val dirs = listOfNotNull(context.cacheDir, context.externalCacheDir)
        val freed = dirs.sumOf { it.walkTopDown().filter { f -> f.isFile }.sumOf { f -> f.length() } }
        dirs.forEach { dir -> dir.listFiles()?.forEach { it.deleteRecursively() } }
        freed
    }

    /** Caché de todas las apps: Shizuku (`pm trim-caches`) o, si no, el diálogo del sistema. */
    suspend fun trimAllCaches(context: Context): Boolean {
        if (!ShizukuHelper.hasPermission()) return false
        return ShizukuHelper.run("pm trim-caches 999G").first == 0
    }

    fun clearCacheIntent() = Intent(StorageManager.ACTION_CLEAR_APP_CACHE).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    /** Recompila las apps con el perfil de rendimiento (Shizuku). */
    suspend fun optimizeArt(): Boolean =
        ShizukuHelper.run("cmd package bg-dexopt-job").first == 0

    /** Da a esta app el permiso WRITE_SECURE_SETTINGS (Shizuku). */
    suspend fun grantSecureSettings(context: Context): Boolean {
        val ok = ShizukuHelper.run("pm grant ${context.packageName} android.permission.WRITE_SECURE_SETTINGS").first == 0
        return ok && Permissions.hasSecureSettings(context)
    }

    /**
     * Optimización inteligente: limpia caché y detiene solo las apps que de verdad usan CPU (con Shizuku).
     * Sin Shizuku Android solo permite limpiar la caché propia, y el informe lo dice.
     */
    suspend fun smartOptimize(context: Context): OptimizeReport = withContext(Dispatchers.IO) {
        val shizuku = ShizukuHelper.hasPermission()
        val ramBefore = SystemStats.ram(context)
        val cpuBefore = CpuStats.totalNow()
        // Se eligen antes de limpiar la caché, para no contar el trabajo de la propia limpieza
        val heavy = CpuStats.read(context)?.apps.orEmpty().filter { it.percent >= CpuStats.HEAVY }
        val targets = heavy.filter { it.canStop }.take(8)
        val diskBefore = SystemStats.storage().used
        val own = clearOwnCache(context)
        val global = trimAllCaches(context)
        val stopped = if (targets.isNotEmpty() &&
            ShizukuHelper.run(targets.joinToString("; ") { "am force-stop ${it.pkg}" }).first == 0) targets else emptyList()
        delay(2000)
        val ramAfter = SystemStats.ram(context)
        OptimizeReport(
            shizuku, maxOf(own, diskBefore - SystemStats.storage().used), global, stopped, heavy.filter { !it.canStop }.take(3),
            cpuBefore, CpuStats.totalNow(), ramBefore.total - ramBefore.used, ramAfter.total - ramAfter.used
        )
    }

    /** Detiene una app (Shizuku). */
    suspend fun forceStop(pkg: String): Boolean = ShizukuHelper.run("am force-stop $pkg").first == 0
}

/** Escala de las animaciones del sistema (ventanas, transiciones y animadores). */
object Animations {
    fun current(context: Context): Float =
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)

    fun set(context: Context, scale: Float): Boolean {
        if (!Permissions.hasSecureSettings(context)) return false
        val cr = context.contentResolver
        return try {
            Settings.Global.putFloat(cr, Settings.Global.WINDOW_ANIMATION_SCALE, scale)
            Settings.Global.putFloat(cr, Settings.Global.TRANSITION_ANIMATION_SCALE, scale)
            Settings.Global.putFloat(cr, Settings.Global.ANIMATOR_DURATION_SCALE, scale)
            true
        } catch (e: SecurityException) { false }
    }
}
