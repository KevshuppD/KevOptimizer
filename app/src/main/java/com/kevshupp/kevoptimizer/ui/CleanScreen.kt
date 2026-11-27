package com.kevshupp.kevoptimizer.ui

import android.text.format.Formatter
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.kevshupp.kevoptimizer.MainViewModel
import com.kevshupp.kevoptimizer.data.Optimizer

@Composable
fun CleanScreen(vm: MainViewModel) {
    val ctx = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val p = vm.perms
    Column(
        Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        ScreenTitle("Limpieza")

        if (!p.shizukuGranted) {
            PermissionCard(
                if (p.shizukuRunning) "Falta dar permiso a Shizuku para cerrar apps y acelerar el teléfono."
                else "Shizuku está apagado: sin él no se pueden cerrar apps.",
                if (p.shizukuRunning) "Dar permiso" else "Abrir Shizuku"
            ) { vm.requestShizuku() }
        }

        Task("Borrar caché", "Temporales de todas las apps. Es seguro.", "Limpiar", cs.secondary, busy = vm.cacheBusy) {
            vm.trimAllCaches { ctx.startActivity(Optimizer.clearCacheIntent()) }
        }

        val closed = vm.ramResult?.let {
            fun s(b: Long) = Formatter.formatShortFileSize(ctx, b)
            "${it.apps} cerradas · RAM libre ${s(it.freeBefore)} → ${s(it.freeAfter)}"
        }
        Task("Cerrar apps", closed ?: "Las que siguen abiertas. No toca mensajería ni excepciones.", "Cerrar", cs.primary, p.shizukuGranted, vm.ramBusy) { vm.freeRam() }

        Task("Acelerar apertura", "Prepara las apps para que abran antes. Tarda unos minutos.", "Iniciar", cs.tertiary, p.shizukuGranted, vm.artBusy) { vm.optimizeArt() }

        GlassCard(accent = cs.tertiary) {
            CardTitle("Animaciones del sistema")
            if (p.secure) {
                Segmented(listOf("Normales", "Rápidas", "Ninguna"), when (vm.animScale) { 1f -> 0; 0.5f -> 1; 0f -> 2; else -> -1 }) {
                    vm.setAnimations(floatArrayOf(1f, 0.5f, 0f)[it])
                }
                Note("Con menos animación el teléfono se siente más rápido.")
            } else {
                Note("Falta un permiso que se da una sola vez.")
                ActionButton("Conceder con Shizuku", enabled = p.shizukuGranted) { vm.grantSecureSettings() }
                if (!p.shizukuGranted) Note("O por adb: pm grant ${ctx.packageName} android.permission.WRITE_SECURE_SETTINGS")
            }
        }
    }
}

/** Una tarea de limpieza: qué hace a la izquierda y su botón a la derecha. */
@Composable
private fun Task(
    title: String, detail: String, button: String, accent: androidx.compose.ui.graphics.Color,
    enabled: Boolean = true, busy: Boolean = false, onClick: () -> Unit
) {
    GlassCard(accent = accent) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                CardTitle(title)
                Note(detail)
            }
            ActionButton(button, Modifier.width(112.dp), enabled = enabled, busy = busy, busyText = "") { onClick() }
        }
    }
}
