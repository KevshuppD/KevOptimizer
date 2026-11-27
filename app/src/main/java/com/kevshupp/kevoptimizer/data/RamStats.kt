package com.kevshupp.kevoptimizer.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class RamGroup(val title: String, val detail: String, val kb: Long)
data class RamApp(val pkg: String, val label: String, val kb: Long, val closable: Boolean)

data class RamInfo(
    val groups: List<RamGroup>, val apps: List<RamApp>,
    /** RAM de las apps que "Cerrar apps" detendría. */
    val closableKb: Long, val closableCount: Int,
    /** Memoria comprimida: lo que ocupa de verdad y lo que contiene. */
    val zramUsedKb: Long, val zramDataKb: Long
)

/** En qué se usa la RAM, según `dumpsys meminfo` (Shizuku). Tarda unos segundos: solo bajo demanda. */
object RamStats {
    private val CATEGORY = Regex("""^\s*([\d,]+)K: ([A-Z][A-Za-z ]+?)\s*(?:\(.*)?$""")
    private val KERNEL = Regex("""([\d,]+)K kernel\)""")
    private val ZRAM = Regex("""ZRAM:\s*([\d,]+)K physical used for\s*([\d,]+)K""")

    private fun String.kb() = replace(",", "").toLong()

    suspend fun read(context: Context): RamInfo? = withContext(Dispatchers.IO) {
        val (code, out) = ShizukuHelper.run("dumpsys meminfo")
        if (code != 0) return@withContext null

        // Totales por categoría (la sección acaba en una línea en blanco)
        val categories = out.lineSequence().dropWhile { !it.startsWith("Total PSS by OOM adjustment") }.drop(1)
            .takeWhile { it.isNotBlank() }.mapNotNull { CATEGORY.find(it) }
            .associate { it.groupValues[2] to it.groupValues[1].kb() }
        if (categories.isEmpty()) return@withContext null
        fun sum(vararg prefixes: String) = categories.filterKeys { k -> prefixes.any { k.startsWith(it) } }.values.sum()

        val kernel = out.lineSequence().firstNotNullOfOrNull { KERNEL.find(it) }?.groupValues?.get(1)?.kb() ?: 0L
        val groups = listOf(
            RamGroup("Núcleo de Android", "No se puede cerrar", kernel),
            RamGroup("Servicios internos", "Gráficos, cámara, audio… No se pueden cerrar", sum("Native")),
            RamGroup("Sistema", "Interfaz, teléfono y servicios permanentes", sum("System", "Persistent")),
            RamGroup("En uso", "Lo que ves u oyes: launcher, teclado, música…", sum("Foreground", "Visible", "Perceptible", "Home", "Heavy")),
            RamGroup("En segundo plano", "Servicios y la app anterior", sum("A Services", "B Services", "Previous", "Backup")),
            RamGroup("En caché", "Android la suelta sola cuando hace falta", sum("Cached"))
        ).filter { it.kb > 0 }.sortedByDescending { it.kb }

        val pm = context.packageManager
        val byPkg = ProcessTools.parseProcesses(out).groupBy({ it.first.substringBefore(':') }, { it.second }).mapValues { it.value.sum() }
        val closable = Optimizer.closablePackages(context).toSet()
        val apps = byPkg.mapNotNull { (pkg, kb) ->
            val info = try { pm.getApplicationInfo(pkg, 0) } catch (e: Exception) { return@mapNotNull null }
            RamApp(pkg, pm.getApplicationLabel(info).toString(), kb, pkg in closable)
        }.sortedByDescending { it.kb }
        val canClose = apps.filter { it.closable }
        val zram = out.lineSequence().firstNotNullOfOrNull { ZRAM.find(it) }
        RamInfo(
            groups, apps.take(8), canClose.sumOf { it.kb }, canClose.size,
            zram?.groupValues?.get(1)?.kb() ?: 0L, zram?.groupValues?.get(2)?.kb() ?: 0L
        )
    }
}
