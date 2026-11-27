package com.kevshupp.kevoptimizer.ui

import android.text.format.Formatter
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.kevshupp.kevoptimizer.MainViewModel
import com.kevshupp.kevoptimizer.data.AppTools
import com.kevshupp.kevoptimizer.data.Freezer

private data class Running(val pkg: String, val label: String, val detail: String, val value: String, val system: Boolean)

/** Lo que está funcionando ahora, agrupado por app. Necesita Shizuku. */
@Composable
fun RunningPanel(vm: MainViewModel, modifier: Modifier) {
    val ctx = LocalContext.current
    if (!vm.perms.shizukuGranted) {
        ShizukuNeeded(vm, "Android no deja ver lo que hacen otras apps. Con Shizuku sí.", modifier)
        return
    }
    var view by rememberSaveable { mutableIntStateOf(0) }
    var picked by remember { mutableStateOf<Running?>(null) }
    fun s(b: Long) = Formatter.formatShortFileSize(ctx, b)
    fun load() = when (view) { 0 -> vm.loadSlow(); 1 -> vm.loadProcs(); else -> vm.loadServices() }
    val loaded = when (view) { 0 -> vm.slowApps != null; 1 -> vm.procs != null; else -> vm.services != null }
    val busy = vm.freezeBusy || vm.procsBusy
    LaunchedEffect(view) { if (!loaded) load() }

    val list = when (view) {
        0 -> vm.slowApps.orEmpty().map { Running(it.pkg, it.label, "CPU ${"%.1f".format(it.cpu)} %", s(it.ramKb * 1024), false) }
        1 -> vm.procs.orEmpty().filter { !it.system }.groupBy { it.pkg }
            .map { (pkg, l) -> l.sumOf { it.pssKb } to Running(pkg, l.first().label, if (l.size == 1) "1 proceso" else "${l.size} procesos", s(l.sumOf { it.pssKb } * 1024), false) }
            .sortedByDescending { it.first }.map { it.second }
        else -> vm.services.orEmpty().filter { !it.system }.groupBy { it.pkg }.map { (pkg, l) ->
            Running(pkg, l.first().label, if (l.any { it.foreground }) "Activa con notificación" else "En segundo plano", "${l.size}", false)
        }
    }

    Column(modifier) {
        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item(key = "view") { ChipRow(listOf("Que más gastan", "Memoria", "Servicios"), view) { view = it } }
            if (busy || !loaded) item(key = "busy") { Loading("Leyendo…", Modifier.padding(top = 48.dp)) }
            else {
                item(key = "sum") {
                    Summary(
                        "${list.size} apps",
                        when (view) { 0 -> "gastando CPU o mucha memoria"; 1 -> "con procesos en memoria"; else -> "con servicios en marcha" },
                        "Actualizar"
                    ) { load() }
                }
                items(list, key = { it.pkg }) { a ->
                    ListRow(a.label, a.detail, onClick = { picked = a }, leading = { AppIcon(a.pkg) }, trailing = { Value(a.value) })
                }
                if (list.isEmpty()) item(key = "empty") { EmptyState("Todo tranquilo", "No hay nada destacable ahora mismo.") }
            }
        }
    }

    picked?.let { a ->
        val why = Freezer.cannotFreeze(ctx, a.pkg)
        val protectedApp = a.pkg in vm.exceptions
        val actions = buildList {
            if (why == null) {
                add("Detener ahora" to { vm.stopApp(a.pkg, a.label); Unit })
                add("Congelar" to { vm.freeze(a.pkg, a.label); Unit })
            }
            add((if (protectedApp) "Quitar excepción" else "Proteger (excepción)") to { vm.toggleException(a.pkg) })
            add("Info de la app" to { ctx.startActivity(AppTools.appInfoIntent(a.pkg)) })
        }
        ActionsDialog(a.label, why ?: "Detener la cierra hasta que la abras. Congelar la desactiva y la oculta hasta que la recuperes en «Congeladas».", actions) { picked = null }
    }
}
