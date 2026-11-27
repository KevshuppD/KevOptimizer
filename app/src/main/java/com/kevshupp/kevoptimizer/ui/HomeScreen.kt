package com.kevshupp.kevoptimizer.ui

import android.text.format.Formatter
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.kevshupp.kevoptimizer.MainViewModel
import com.kevshupp.kevoptimizer.data.AppTools
import com.kevshupp.kevoptimizer.data.CpuApp
import com.kevshupp.kevoptimizer.data.OptimizeReport
import com.kevshupp.kevoptimizer.data.SystemStats
import kotlinx.coroutines.delay

private fun pct(v: Float) = "${v.toInt()}%"

@Composable
fun HomeScreen(vm: MainViewModel) {
    val ctx = LocalContext.current
    val owner = LocalLifecycleOwner.current
    var tick by remember { mutableIntStateOf(0) }
    // El sondeo solo corre con la app a la vista; la CPU (Shizuku) se lee cada ~10 s
    LaunchedEffect(owner) {
        owner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                if (vm.perms.shizukuGranted && tick % 5 == 0 && !vm.quickBusy) vm.loadCpu()
                tick++; delay(2000)
            }
        }
    }
    val ram = remember(tick) { SystemStats.ram(ctx) }
    val storage = remember(tick) { SystemStats.storage() }
    val battery = remember(tick) { SystemStats.battery(ctx) }
    val cs = MaterialTheme.colorScheme
    fun s(b: Long) = Formatter.formatShortFileSize(ctx, b)
    val cpu = vm.cpu.takeIf { vm.perms.shizukuGranted }

    Column(
        Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        val status = when {
            cpu != null && cpu.total >= 70 -> "La CPU está muy alta"
            ram.fraction > 0.88f -> "Queda poca RAM libre"
            storage.fraction > 0.9f -> "Almacenamiento casi lleno"
            battery.tempC >= 40f -> "La batería está caliente"
            else -> "Todo en orden"
        }
        ScreenTitle("KevOptimizer", status)

        if (!vm.perms.shizukuGranted) {
            PermissionCard(
                if (vm.perms.shizukuRunning) "Falta dar permiso a Shizuku. Sin él no se puede ver la CPU ni cerrar apps."
                else "Shizuku está apagado (se apaga al reiniciar el teléfono). Sin él Android no deja ver la CPU ni cerrar apps: solo se limpia la caché de esta app.",
                if (vm.perms.shizukuRunning) "Dar permiso" else "Abrir Shizuku"
            ) { vm.requestShizuku() }
        }

        GlassCard {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Gauge((cpu?.total ?: 0f) / 100f, cpu?.let { pct(it.total) } ?: "—", "CPU", cs.tertiary, Modifier.weight(1f))
                Gauge(ram.fraction, pct(ram.fraction * 100), "RAM", cs.primary, Modifier.weight(1f))
            }
            Note("RAM usada ${s(ram.used)} de ${s(ram.total)}")
            ActionButton("Optimizar ahora", Modifier.fillMaxWidth().height(56.dp), busy = vm.quickBusy, busyText = "Optimizando…") { vm.quickOptimize() }
        }

        vm.report?.let { ReportCard(it) }

        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            StatTile("Disco", pct(storage.fraction * 100), "${s(storage.total - storage.used)} libres", storage.fraction, cs.secondary, Modifier.weight(1f).fillMaxHeight())
            StatTile(
                if (battery.charging) "Cargando" else "Batería", "${battery.percent}%",
                "${"%.1f".format(battery.tempC)} °C · ${battery.health.lowercase()}" +
                    (battery.currentMa?.let { " · ${kotlin.math.abs(it)} mA" } ?: ""),
                battery.percent / 100f, cs.tertiary, Modifier.weight(1f).fillMaxHeight()
            )
        }

        if (vm.perms.shizukuGranted) RamCard(vm)

        if (cpu != null) {
            GlassCard {
                CardTitle("Quién usa la CPU")
                val top = cpu.apps.filter { it.percent >= 0.3f }.take(6)
                if (top.isEmpty()) Note("Ninguna app destaca ahora. El gasto es del sistema.")
                top.forEach { CpuRow(it, it.pkg in vm.exceptions, { vm.stopApp(it.pkg, it.label) }, { vm.toggleException(it.pkg) }) }
            }
        }
    }
}

@Composable
private fun ReportCard(r: OptimizeReport) {
    val ctx = LocalContext.current
    val cs = MaterialTheme.colorScheme
    fun s(b: Long) = Formatter.formatShortFileSize(ctx, b)
    GlassCard(accent = cs.tertiary) {
        CardTitle("Resultado")
        if (r.cpuBefore != null && r.cpuAfter != null) Metric("CPU usada", "${pct(r.cpuBefore)} → ${pct(r.cpuAfter)}")
        Metric("RAM libre", "${s(r.ramFreeBefore)} → ${s(r.ramFreeAfter)}")
        Metric(if (r.globalCache) "Caché liberada" else "Caché de esta app", s(r.cacheBytes))
        r.stopped.forEach { a ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                AppIcon(a.pkg, Modifier.size(28.dp))
                Text(a.label, Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 14.sp)
                Note("detenida")
            }
        }
        if (r.untouched.isNotEmpty()) Note("Gastan CPU pero no se cierran solas (sistema o protegidas): " +
            r.untouched.joinToString { "${it.label} ${"%.0f".format(it.percent)} %" })
        Note(when {
            !r.shizuku -> "No se cerró ninguna app: Android lo impide sin Shizuku."
            r.stopped.isEmpty() -> "Ninguna app que se pueda cerrar estaba gastando CPU."
            else -> "Se detuvieron solo las apps que estaban gastando CPU."
        })
    }
}

@Composable
private fun Metric(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f), fontSize = 14.sp)
        Text(value, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.tertiary)
    }
}

@Composable
private fun CpuRow(a: CpuApp, protectedApp: Boolean, onStop: () -> Unit, onProtect: () -> Unit) {
    val ctx = LocalContext.current
    var menu by remember { mutableStateOf(false) }
    Surface(onClick = { menu = true }, color = androidx.compose.ui.graphics.Color.Transparent, shape = CircleShape) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            AppIcon(a.pkg)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row {
                    Text(a.label, Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 15.sp)
                    Text("${"%.1f".format(a.percent)} %", fontSize = 14.sp, color = MaterialTheme.colorScheme.primary)
                }
                // La barra llega al tope con un 25 % del procesador, que ya es muchísimo para una app
                UsageBar(a.percent / 25f, MaterialTheme.colorScheme.primary)
                if (protectedApp) Note("En excepciones") else if (!a.canStop) Note("Sistema o protegida")
            }
        }
    }
    if (menu) {
        val actions = buildList {
            if (a.canStop && !protectedApp) add("Detener" to onStop)
            if (a.canStop || protectedApp) add((if (protectedApp) "Quitar excepción" else "Proteger (excepción)") to onProtect)
            add("Info de la app" to { ctx.startActivity(AppTools.appInfoIntent(a.pkg)) })
        }
        ActionsDialog(a.label, if (a.canStop) "Detener cierra la app hasta que la vuelvas a abrir."
            else "No se detiene desde aquí. En «Info de la app» puedes revisarla.", actions) { menu = false }
    }
}
