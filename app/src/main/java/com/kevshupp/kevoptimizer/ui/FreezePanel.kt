package com.kevshupp.kevoptimizer.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.kevshupp.kevoptimizer.MainViewModel

/** Apps ya congeladas, con su botón para recuperarlas. Necesita Shizuku. */
@Composable
fun FrozenPanel(vm: MainViewModel, modifier: Modifier) {
    if (!vm.perms.shizukuGranted) {
        ShizukuNeeded(vm, "Congelar apps necesita Shizuku: es lo que permite desactivarlas sin root.", modifier)
        return
    }
    LaunchedEffect(vm.frozen == null) { if (vm.frozen == null) vm.loadFrozen() }
    val list = vm.frozen
    if (list == null) { Loading("Buscando…", modifier); return }

    LazyColumn(modifier, contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (list.isNotEmpty()) item(key = "sum") { Summary("${list.size} congeladas", "no corren hasta que las descongeles", "Actualizar") { vm.loadFrozen() } }
        items(list, key = { it.first }) { (pkg, label) ->
            ListRow(label, pkg, leading = { AppIcon(pkg) }, trailing = { TextButton({ vm.unfreeze(pkg, label) }) { Text("Descongelar") } })
        }
        if (list.isEmpty()) item(key = "empty") { EmptyState("Nada congelado", "Para congelar una app, tócala en «En marcha». Aquí podrás descongelarla.") }
    }
}

@Composable
fun ShizukuNeeded(vm: MainViewModel, text: String, modifier: Modifier) {
    Box(modifier.padding(20.dp)) {
        PermissionCard(text, if (vm.perms.shizukuRunning) "Dar permiso a Shizuku" else "Abrir Shizuku") { vm.requestShizuku() }
    }
}
