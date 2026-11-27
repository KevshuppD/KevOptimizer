package com.kevshupp.kevoptimizer.data

import android.content.Context
import android.content.pm.ApplicationInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class ProcEntry(val name: String, val pid: Int, val pssKb: Long, val pkg: String, val label: String, val system: Boolean, val state: String)
data class ServiceEntry(val pkg: String, val label: String, val service: String, val foreground: Boolean, val system: Boolean)

/** Procesos y servicios en ejecución. Android no lo deja ver a las apps normales: se lee con Shizuku (`dumpsys`). */
object ProcessTools {
    private val PROC = Regex("""^\s*([\d,]+)K: (\S+) \(pid (\d+)(?: / ([^)]*))?\)""")
    private val SERVICE = Regex("""^\s*\* ServiceRecord\{\w+ u\d+ ([^/\s]+)/([^\s}]+)""")

    private class Resolver(context: Context) {
        private val pm = context.packageManager
        fun label(pkg: String): String? = try { pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString() } catch (e: Exception) { null }
        fun system(pkg: String): Boolean = try {
            val f = pm.getApplicationInfo(pkg, 0).flags
            f and ApplicationInfo.FLAG_SYSTEM != 0 && f and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP == 0
        } catch (e: Exception) { true }
    }

    /** Líneas de la sección «Total PSS by process» de `dumpsys meminfo`. */
    private fun processLines(out: String) =
        out.lineSequence().dropWhile { !it.startsWith("Total PSS by process") }.drop(1).takeWhile { it.isNotBlank() }
            .mapNotNull { PROC.find(it) }

    /** Pares (nombre del proceso, PSS en KB). */
    fun parseProcesses(out: String): List<Pair<String, Long>> =
        processLines(out).map { it.groupValues[2] to it.groupValues[1].replace(",", "").toLong() }.toList()

    suspend fun processes(context: Context): List<ProcEntry> = withContext(Dispatchers.IO) {
        val (code, out) = ShizukuHelper.run("dumpsys meminfo")
        if (code != 0) return@withContext emptyList()
        val r = Resolver(context)
        processLines(out).map { m ->
            val name = m.groupValues[2]
            val pkg = name.substringBefore(':')
            ProcEntry(name, m.groupValues[3].toInt(), m.groupValues[1].replace(",", "").toLong(), pkg,
                r.label(pkg) ?: name, r.system(pkg), m.groupValues[4])
        }.sortedByDescending { it.pssKb }.toList()
    }

    suspend fun services(context: Context): List<ServiceEntry> = withContext(Dispatchers.IO) {
        val (code, out) = ShizukuHelper.run("dumpsys activity services")
        if (code != 0) return@withContext emptyList()
        val r = Resolver(context)
        val list = ArrayList<ServiceEntry>()
        var cur: Triple<String, String, Boolean>? = null
        fun flush() { cur?.let { (pkg, svc, fg) -> list += ServiceEntry(pkg, r.label(pkg) ?: pkg, svc.removePrefix(pkg), fg, r.system(pkg)) } }
        for (line in out.lineSequence()) {
            val m = SERVICE.find(line)
            if (m != null) { flush(); cur = Triple(m.groupValues[1], m.groupValues[2], false) }
            else if (cur != null && line.contains("isForeground=true")) cur = cur.copy(third = true)
        }
        flush()
        list.distinctBy { it.pkg + it.service }.sortedWith(compareByDescending<ServiceEntry> { it.foreground }.thenBy { it.label.lowercase() })
    }
}
