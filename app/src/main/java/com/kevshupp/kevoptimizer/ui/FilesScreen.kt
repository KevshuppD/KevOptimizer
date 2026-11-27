package com.kevshupp.kevoptimizer.ui

import android.text.format.DateUtils
import android.text.format.Formatter
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kevshupp.kevoptimizer.MainViewModel
import com.kevshupp.kevoptimizer.data.*

private val FILTERS = listOf<Pair<String, FileKind?>>(
    "Todo" to null, "Videos" to FileKind.Video, "Fotos" to FileKind.Image,
    "Audio" to FileKind.Audio, "APK" to FileKind.Apk, "Otros" to FileKind.Other
)

@Composable
fun FilesScreen(vm: MainViewModel) {
    val ctx = LocalContext.current
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var filter by rememberSaveable { mutableIntStateOf(0) }
    /** Categoría de basura que se está revisando. */
    var review by rememberSaveable { mutableStateOf<String?>(null) }
    var preview by remember { mutableStateOf<FileItem?>(null) }
    var confirm by remember { mutableStateOf<(() -> Unit)?>(null) }
    var confirmText by remember { mutableStateOf("") }
    fun s(b: Long) = Formatter.formatShortFileSize(ctx, b)

    val scanned = when (tab) { 0 -> vm.largeFiles != null; 1 -> vm.dupGroups != null; else -> vm.junk != null }
    fun scan() = when (tab) { 0 -> vm.scanLarge(); 1 -> vm.scanDuplicates(); else -> vm.scanJunk() }
    // Se busca solo al abrir cada pestaña (sin botón de "Buscar" que pulsar)
    LaunchedEffect(tab, vm.perms.allFiles) { if (vm.perms.allFiles && !scanned) scan() }

    val category = vm.junk?.firstOrNull { it.title == review }.takeIf { tab == 2 }
    val items: List<FileItem> = when (tab) {
        0 -> vm.largeFiles.orEmpty()
        1 -> vm.dupGroups.orEmpty().flatMap { it.files }
        else -> category?.files.orEmpty()
    }
    val selected = items.filter { it.path in vm.selection }
    val selectedBytes = selected.sumOf { it.size }
    fun closeReview() { review = null; vm.clearSelection() }
    BackHandler(category != null || vm.selection.isNotEmpty()) { if (vm.selection.isNotEmpty()) vm.clearSelection() else closeReview() }

    fun askDelete(count: Int, bytes: Long, warning: String = "", action: () -> Unit) {
        confirmText = "Se borrarán $count archivos (${s(bytes)}). No se pueden recuperar.$warning"
        confirm = action
    }

    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        Column(Modifier.padding(horizontal = 20.dp).padding(top = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (category == null) {
                ScreenTitle("Archivos")
                Segmented(listOf("Grandes", "Duplicados", "Basura"), tab) { tab = it; review = null; vm.clearSelection() }
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton({ closeReview() }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Volver") }
                    Column(Modifier.weight(1f)) {
                        CardTitle(category.title)
                        Note("${count(category.files.size)} · ${s(category.size)}")
                    }
                    TextButton({ vm.select(category.files) }) { Text("Todo") }
                }
                Note("Toca para marcar. Mantén pulsado para ver en grande.")
            }
        }

        if (!vm.perms.allFiles) {
            Box(Modifier.padding(20.dp)) {
                PermissionCard("Para buscar y borrar archivos necesita acceso a todos los archivos.", "Conceder acceso") { ctx.startActivity(Permissions.allFilesIntent(ctx)) }
            }
            return@Column
        }

        Box(Modifier.weight(1f)) {
            val pad = PaddingValues(horizontal = 20.dp, vertical = 12.dp)
            val gap = Arrangement.spacedBy(8.dp)
            when {
                vm.filesBusy || !scanned -> Column(Modifier.fillMaxSize(), Arrangement.Center, Alignment.CenterHorizontally) {
                    CircularProgressIndicator()
                    Spacer(Modifier.height(16.dp))
                    Note(vm.filesStatus.ifEmpty { "Buscando…" })
                }
                tab == 0 -> {
                    val shown = vm.largeFiles.orEmpty().filter { FILTERS[filter].second == null || it.kind == FILTERS[filter].second }
                    LazyColumn(Modifier.fillMaxSize(), contentPadding = pad, verticalArrangement = gap) {
                        item(key = "filter") { ChipRow(FILTERS.map { it.first }, filter) { filter = it; vm.clearSelection() } }
                        item(key = "sum") { Summary(s(shown.sumOf { it.size }), "${shown.size} archivos de más de 30 MB", "Actualizar") { scan() } }
                        items(shown, key = { it.path }) { f ->
                            val on = f.path in vm.selection
                            // Las bases de datos de WhatsApp son sus copias de seguridad: conviene decirlo antes de que se borren
                            val note = if (f.name.startsWith("msgstore")) "Copia de seguridad de WhatsApp" else DateUtils.getRelativeTimeSpanString(f.modified).toString()
                            FileRow(f, "${s(f.size)} · $note", on, { preview = f }) { vm.toggle(f.path) }
                        }
                        if (shown.isEmpty()) item(key = "empty") { EmptyState("Nada aquí", "No hay archivos grandes de este tipo.") }
                    }
                }
                tab == 1 -> {
                    val groups = vm.dupGroups.orEmpty()
                    LazyColumn(Modifier.fillMaxSize(), contentPadding = pad, verticalArrangement = gap) {
                        if (groups.isNotEmpty()) item(key = "sum") {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Summary(s(groups.sumOf { it.wasted }), "recuperables en ${groups.size} archivos repetidos", "Actualizar") { scan() }
                                ActionButton("Marcar las copias sobrantes", Modifier.fillMaxWidth()) { vm.selectDuplicateCopies() }
                                Note("Siempre se conserva la más antigua de cada una.")
                            }
                        }
                        items(groups, key = { it.files.first().path }) { g ->
                            GlassCard {
                                Note("${g.files.size} copias iguales · ${s(g.size)} cada una")
                                g.files.forEachIndexed { i, f ->
                                    val on = f.path in vm.selection
                                    FileRow(f, (if (i == 0) "Original · " else "Copia · ") + shortFolder(f), on, { preview = f }) { vm.toggle(f.path) }
                                }
                            }
                        }
                        if (groups.isEmpty()) item(key = "empty") { EmptyState("Sin duplicados", "No se encontraron archivos repetidos.") }
                    }
                }
                category != null -> LazyVerticalGrid(
                    GridCells.Fixed(3), Modifier.fillMaxSize(), contentPadding = pad,
                    verticalArrangement = gap, horizontalArrangement = gap
                ) {
                    items(category.files, key = { it.path }) { f -> GridFile(f, s(f.size), f.path in vm.selection, { preview = f }) { vm.toggle(f.path) } }
                }
                else -> {
                    val cats = vm.junk.orEmpty()
                    LazyColumn(Modifier.fillMaxSize(), contentPadding = pad, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        if (cats.isNotEmpty()) item(key = "sum") { Summary(s(cats.sumOf { it.size }), "en cosas que casi nunca necesitas", "Actualizar") { scan() } }
                        items(cats, key = { it.title }) { cat ->
                            GlassCard(onClick = { vm.clearSelection(); review = cat.title }) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        CardTitle(cat.title)
                                        Note(count(cat.files.size))
                                    }
                                    Text(s(cat.size), fontSize = 17.sp, color = MaterialTheme.colorScheme.primary)
                                }
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = gap) {
                                    cat.files.take(4).forEach { FileThumb(it, Modifier.weight(1f).aspectRatio(1f)) }
                                    repeat(4 - cat.files.size.coerceAtMost(4)) { Spacer(Modifier.weight(1f)) }
                                }
                                Row(horizontalArrangement = gap) {
                                    ActionButton("Revisar", Modifier.weight(1f)) { vm.clearSelection(); review = cat.title }
                                    SoftButton("Borrar todo", Modifier.weight(1f)) { askDelete(cat.files.size, cat.size) { vm.deleteJunk(cat) } }
                                }
                            }
                        }
                        if (cats.isEmpty()) item(key = "empty") { EmptyState("Todo limpio", "No hay basura conocida que borrar.") }
                    }
                }
            }
        }

        if (selected.isNotEmpty()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                TextButton({ vm.clearSelection() }) { Text("Cancelar") }
                Spacer(Modifier.width(8.dp))
                ActionButton("Borrar ${selected.size} · ${s(selectedBytes)}", Modifier.weight(1f).height(50.dp)) {
                    val lost = if (tab == 1) vm.dupGroups.orEmpty().count { g -> g.files.all { it.path in vm.selection } } else 0
                    askDelete(selected.size, selectedBytes, if (lost > 0) "\n\nOjo: en $lost casos marcaste todas las copias, no quedará ninguna." else "") { vm.deleteSelected() }
                }
            }
        }
    }
    preview?.let { f -> PreviewDialog(f, f.path in vm.selection, { vm.toggle(f.path) }) { preview = null } }
    confirm?.let { ConfirmDialog("¿Borrar archivos?", confirmText, "Borrar", it) { confirm = null } }
}

private fun count(n: Int) = if (n == 1) "1 archivo" else "$n archivos"

/** Las dos últimas carpetas de la ruta, que es lo que ayuda a reconocer el archivo. */
private fun shortFolder(f: FileItem) = f.folder.split('/').filter { it.isNotEmpty() }.takeLast(2).joinToString("/").ifEmpty { "Almacenamiento" }

/** Fila de archivo: tocar la miniatura abre la vista previa; tocar el resto marca. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FileRow(f: FileItem, subtitle: String, selected: Boolean, onPreview: () -> Unit, onToggle: () -> Unit) {
    ListRow(
        f.name, subtitle, selected = selected, onClick = onToggle,
        leading = { FileThumb(f, Modifier.size(64.dp).clip(RoundedCornerShape(14.dp)).combinedClickable(onClick = onPreview)) },
        trailing = { SelectMark(selected) }
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun GridFile(f: FileItem, size: String, selected: Boolean, onPreview: () -> Unit, onToggle: () -> Unit) {
    Box(Modifier.aspectRatio(1f).clip(RoundedCornerShape(14.dp)).combinedClickable(onClick = onToggle, onLongClick = onPreview)) {
        FileThumb(f, Modifier.fillMaxSize(), 320)
        SelectMark(selected, Modifier.align(Alignment.TopEnd).padding(6.dp))
        // En fotos y videos basta el tamaño; en lo demás las miniaturas se parecen y hace falta el nombre
        val named = f.kind != FileKind.Image && f.kind != FileKind.Video
        Column(Modifier.align(Alignment.BottomStart).padding(6.dp).background(Color.Black.copy(alpha = 0.7f), RoundedCornerShape(8.dp)).padding(horizontal = 6.dp, vertical = 2.dp)) {
            if (named) Text(f.name, fontSize = 10.sp, lineHeight = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, color = Color.White)
            Text(size, fontSize = 11.sp, color = Color.White)
        }
    }
}
