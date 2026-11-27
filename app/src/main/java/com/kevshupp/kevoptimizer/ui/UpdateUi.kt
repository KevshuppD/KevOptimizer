package com.kevshupp.kevoptimizer.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kevshupp.kevoptimizer.MainViewModel
import com.kevshupp.kevoptimizer.data.AppUpdater

/** Tarjeta de Ajustes: versión instalada, búsqueda manual y aviso al abrir. */
@Composable
fun UpdateCard(vm: MainViewModel) {
    val ctx = LocalContext.current
    var auto by remember { mutableStateOf(AppUpdater.autoCheck(ctx)) }
    GlassCard(accent = MaterialTheme.colorScheme.secondary) {
        CardTitle("Actualizaciones")
        Note("Versión instalada: ${AppUpdater.currentVersion(ctx)}")
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Buscar al abrir la app", Modifier.weight(1f), fontSize = 15.sp)
            Switch(auto, { auto = it; AppUpdater.setAutoCheck(ctx, it) })
        }
        ActionButton("Buscar actualizaciones", Modifier.fillMaxWidth(), busy = vm.updateChecking, busyText = "Buscando…") { vm.checkUpdate(manual = true) }
    }
}

/** Aviso de versión nueva, con sus notas y el progreso de la descarga. */
@Composable
fun UpdateDialog(vm: MainViewModel) {
    val info = vm.update ?: return
    val progress = vm.updateProgress
    AlertDialog(
        onDismissRequest = { if (progress == null) vm.dismissUpdate() }, shape = RoundedCornerShape(28.dp),
        title = { Text("Versión ${info.version.removePrefix("v")} disponible") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                // Las notas vienen en Markdown: se quitan las marcas más comunes
                val notes = info.changelog.replace("**", "").replace("`", "")
                    .lines().joinToString("\n") { it.trimStart('#', ' ').let { l -> if (l.startsWith("- ")) "• " + l.drop(2) else l } }.trim()
                if (notes.isNotEmpty()) Text(notes, Modifier.heightIn(max = 280.dp).verticalScroll(rememberScrollState()), fontSize = 13.sp)
                if (progress != null) {
                    LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth())
                    Note("Descargando… ${(progress * 100).toInt()} %")
                }
            }
        },
        confirmButton = { if (progress == null) TextButton({ vm.downloadUpdate() }) { Text("Actualizar") } },
        dismissButton = { TextButton({ vm.dismissUpdate() }) { Text(if (progress == null) "Ahora no" else "Cancelar") } }
    )
}
