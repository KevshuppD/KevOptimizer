package com.kevshupp.kevoptimizer.ui

import android.text.format.DateUtils
import android.text.format.Formatter
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kevshupp.kevoptimizer.MainViewModel
import com.kevshupp.kevoptimizer.data.AppEntry
import com.kevshupp.kevoptimizer.data.AppTools
import com.kevshupp.kevoptimizer.data.Permissions

@Composable
fun AppsScreen(vm: MainViewModel) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        Column(Modifier.padding(horizontal = 20.dp).padding(top = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            ScreenTitle("Apps")
            Segmented(listOf("Instaladas", "En marcha", "Congeladas"), tab) { tab = it }
        }
        when (tab) {
            0 -> InstalledPanel(vm, Modifier.weight(1f))
            1 -> RunningPanel(vm, Modifier.weight(1f))
            else -> FrozenPanel(vm, Modifier.weight(1f))
        }
    }
}

/** Todas las apps, ordenadas por lo que sirve para decidir cuál quitar. */
@Composable
private fun InstalledPanel(vm: MainViewModel, modifier: Modifier) {
    val ctx = LocalContext.current
    var order by rememberSaveable { mutableIntStateOf(0) }
    var picked by remember { mutableStateOf<AppEntry?>(null) }
    fun s(b: Long) = Formatter.formatShortFileSize(ctx, b)
    LaunchedEffect(vm.perms.usage) { if (vm.perms.usage && vm.apps == null) vm.loadApps() }

    if (!vm.perms.usage) {
        Box(modifier.padding(20.dp)) {
            PermissionCard("Necesita el acceso de uso para ver el tamaño y el uso de cada app.", "Conceder acceso de uso") { ctx.startActivity(Permissions.usageAccessIntent(ctx)) }
        }
        return
    }
    val list = remember(vm.apps, order) {
        val all = vm.apps.orEmpty()
        when (order) {
            0 -> all.sortedByDescending { it.sizeBytes }
            1 -> all.filter { it.lastUsed < System.currentTimeMillis() - 30L * 86_400_000L }.sortedByDescending { it.sizeBytes }
            else -> all.sortedByDescending { it.foregroundMs }
        }
    }
    if (vm.apps == null || vm.appsBusy) { Loading("Analizando apps…", modifier); return }

    LazyColumn(modifier, contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item(key = "order") { ChipRow(listOf("Por tamaño", "Sin usar", "Más usadas"), order) { order = it } }
        item(key = "sum") {
            Summary(
                "${list.size} apps",
                when (order) { 1 -> "sin abrir hace más de un mes · ${s(list.sumOf { it.sizeBytes })}"; 2 -> "tiempo en pantalla, últimos 90 días"; else -> "ocupan ${s(list.sumOf { it.sizeBytes })}" },
                "Actualizar"
            ) { vm.loadApps() }
        }
        items(list, key = { it.pkg }) { a ->
            val used = if (a.lastUsed == 0L) "Sin uso registrado" else "Usada ${DateUtils.getRelativeTimeSpanString(a.lastUsed)}"
            ListRow(
                a.label, if (order == 0) "$used · caché ${s(a.cacheBytes)}" else used,
                onClick = { picked = a }, leading = { AppIcon(a.pkg) },
                trailing = { Value(if (order == 2) DateUtils.formatElapsedTime(a.foregroundMs / 1000) else s(a.sizeBytes)) }
            )
        }
        if (list.isEmpty()) item(key = "empty") { EmptyState("Nada por aquí", "No hay apps en esta lista.") }
    }
    picked?.let { a ->
        ActionsDialog(
            a.label, "Ocupa ${s(a.sizeBytes)}, de los que ${s(a.cacheBytes)} son caché.",
            listOf(
                "Desinstalar" to { ctx.startActivity(AppTools.uninstallIntent(a.pkg)) },
                "Info de la app" to { ctx.startActivity(AppTools.appInfoIntent(a.pkg)) }
            )
        ) { picked = null }
    }
}

@Composable
fun Value(text: String) = Text(text, fontSize = 14.sp, maxLines = 1, color = MaterialTheme.colorScheme.primary)

@Composable
fun Loading(text: String, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth(), Arrangement.Center, Alignment.CenterHorizontally) {
        CircularProgressIndicator()
        Spacer(Modifier.height(16.dp))
        Note(text)
    }
}
