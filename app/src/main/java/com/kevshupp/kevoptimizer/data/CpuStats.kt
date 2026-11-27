package com.kevshupp.kevoptimizer.data

import android.content.Context

/** [percent] es sobre el procesador completo; [canStop] indica si se puede detener automáticamente. */
data class CpuApp(val pkg: String, val label: String, val percent: Float, val canStop: Boolean)
data class CpuInfo(val total: Float, val apps: List<CpuApp>)

/**
 * Uso de CPU en vivo. Android no deja leerlo a las apps normales: se usa Shizuku con `/proc/stat` y `top`
 * (`dumpsys cpuinfo` no sirve: devuelve una ventana de hace varios minutos).
 */
object CpuStats {
    /** A partir de este % del procesador completo se considera que una app está gastando CPU. */
    const val HEAVY = 1f

    private val SPACES = Regex("""\s+""")
    private val BLANK = Regex("""\n\s*\n""")

    /** Uso total del procesador en el último segundo, o `null` sin Shizuku. */
    suspend fun totalNow(): Float? {
        val (code, out) = ShizukuHelper.run("head -n 1 /proc/stat; sleep 1; head -n 1 /proc/stat")
        if (code != 0) return null
        // user nice system idle iowait irq softirq steal
        val samples = out.trim().lines().map { l -> l.split(SPACES).drop(1).take(8).mapNotNull { it.toLongOrNull() } }
        if (samples.size != 2 || samples.any { it.size < 5 }) return null
        val total = samples[1].sum() - samples[0].sum()
        val idle = (samples[1][3] + samples[1][4]) - (samples[0][3] + samples[0][4])
        return if (total <= 0) null else ((total - idle) * 100f / total).coerceIn(0f, 100f)
    }

    /** CPU total y por app (incluidas las del sistema), de más a menos. Tarda unos 3 s. */
    suspend fun read(context: Context): CpuInfo? {
        val total = totalNow() ?: return null
        // La primera muestra de top no es fiable: se usa la segunda
        val (code, out) = ShizukuHelper.run("top -b -q -n 2 -d 2 -o %CPU,ARGS")
        if (code != 0) return null
        val sample = out.split(BLANK).lastOrNull { it.isNotBlank() } ?: return null
        val pm = context.packageManager
        val closable = Optimizer.closablePackages(context).toSet()
        // top da el % respecto a un solo núcleo
        val cores = Runtime.getRuntime().availableProcessors()
        val byPkg = HashMap<String, Float>()
        sample.lineSequence().forEach { line ->
            val parts = line.trim().split(SPACES)
            if (parts.size < 2) return@forEach
            val percent = parts[0].toFloatOrNull() ?: return@forEach
            val pkg = parts[1].substringBefore(':')
            if (percent > 0f && pkg != context.packageName) byPkg.merge(pkg, percent / cores, Float::plus)
        }
        val apps = byPkg.mapNotNull { (pkg, percent) ->
            // Lo que no es un paquete instalado (kernel, servicios nativos) se descarta
            val info = try { pm.getApplicationInfo(pkg, 0) } catch (e: Exception) { return@mapNotNull null }
            CpuApp(pkg, pm.getApplicationLabel(info).toString(), percent, pkg in closable)
        }.sortedByDescending { it.percent }
        return CpuInfo(total, apps)
    }
}
