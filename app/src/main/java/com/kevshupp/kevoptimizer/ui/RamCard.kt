package com.kevshupp.kevoptimizer.ui

import android.text.format.Formatter
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kevshupp.kevoptimizer.MainViewModel
import com.kevshupp.kevoptimizer.data.AppTools
import com.kevshupp.kevoptimizer.data.RamInfo

/** Desglose de la RAM: explica por qué está usada y cuánto se podría recuperar. */
@Composable
fun RamCard(vm: MainViewModel) {
    val info = vm.ramInfo
    GlassCard {
        CardTitle("En qué se usa la RAM")
        if (info == null) Note("Mira quién la ocupa y cuánto se puede recuperar.")
        else RamDetail(info)
        ActionButton(if (info == null) "Analizar" else "Actualizar", Modifier.fillMaxWidth(), busy = vm.ramInfoBusy, busyText = "Analizando…") { vm.loadRamInfo() }
    }
}

@Composable
private fun RamDetail(info: RamInfo) {
    val ctx = LocalContext.current
    val cs = MaterialTheme.colorScheme
    fun s(kb: Long) = Formatter.formatShortFileSize(ctx, kb * 1024)

    Text(
        if (info.closableCount == 0) "Ahora no hay apps que cerrar: la RAM la usa el sistema o apps protegidas."
        else "Cerrando apps podrías recuperar hasta ${s(info.closableKb)} (${if (info.closableCount == 1) "1 app" else "${info.closableCount} apps"}).",
        fontSize = 14.sp, color = cs.tertiary
    )
    // Las barras comparan cada grupo con el mayor
    val max = info.groups.maxOfOrNull { it.kb } ?: 1L
    info.groups.forEach { g ->
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row {
                Text(g.title, Modifier.weight(1f), fontSize = 15.sp)
                Value(s(g.kb))
            }
            UsageBar(g.kb.toFloat() / max, cs.primary)
            Note(g.detail)
        }
    }

    CardTitle("Apps que más ocupan")
    info.apps.forEach { a ->
        Row(
            Modifier.fillMaxWidth().clickable { ctx.startActivity(AppTools.appInfoIntent(a.pkg)) },
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            AppIcon(a.pkg, Modifier.size(32.dp))
            Column(Modifier.weight(1f)) {
                Text(a.label, maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 14.sp)
                Note(if (a.closable) "Se puede cerrar" else "Sistema o protegida")
            }
            Value(s(a.kb))
        }
    }
    if (info.zramDataKb > 0) Note("Memoria comprimida: ${s(info.zramDataKb)} guardados en ${s(info.zramUsedKb)}. Si es mucha, falta RAM.")
    Note("Las cifras son estimaciones de Android y no suman exactamente el porcentaje de arriba.")
}
