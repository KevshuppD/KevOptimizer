package com.kevshupp.kevoptimizer.data

import android.content.Context
import android.content.pm.ApplicationInfo

/** Congela apps con `pm disable-user` (Shizuku): desaparecen del launcher y no corren ni reciben nada hasta descongelarlas. */
object Freezer {
    /** Motivo por el que no se puede congelar, o null si se puede. */
    fun cannotFreeze(context: Context, pkg: String): String? {
        val flags = try { context.packageManager.getApplicationInfo(pkg, 0).flags } catch (e: Exception) { return "App no encontrada" }
        return when {
            flags and ApplicationInfo.FLAG_SYSTEM != 0 -> "Es una app del sistema: congelarla podría romper el teléfono."
            pkg in Optimizer.criticalPackages(context) -> "Es esencial (launcher, teclado o esta app)."
            pkg in Exceptions.get(context) -> "Está en tus excepciones. Quítala de ahí si quieres congelarla."
            else -> null
        }
    }

    suspend fun freeze(pkg: String): Boolean =
        ShizukuHelper.run("am force-stop $pkg; pm disable-user --user 0 $pkg").first == 0

    suspend fun unfreeze(pkg: String): Boolean = ShizukuHelper.run("pm enable $pkg").first == 0

    /** Apps de usuario desactivadas (paquete, nombre). */
    suspend fun frozen(context: Context): List<Pair<String, String>> {
        val (code, out) = ShizukuHelper.run("pm list packages -d")
        if (code != 0) return emptyList()
        val pm = context.packageManager
        return out.lineSequence().map { it.trim().removePrefix("package:") }.filter { it.isNotEmpty() }.mapNotNull { pkg ->
            try {
                val ai = pm.getApplicationInfo(pkg, 0)
                if (ai.flags and ApplicationInfo.FLAG_SYSTEM != 0) null else pkg to pm.getApplicationLabel(ai).toString()
            } catch (e: Exception) { null }
        }.sortedBy { it.second.lowercase() }.toList()
    }
}
