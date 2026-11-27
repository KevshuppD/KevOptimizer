package com.kevshupp.kevoptimizer.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kevshupp.kevoptimizer.MainViewModel
import com.kevshupp.kevoptimizer.data.Permissions
import com.kevshupp.kevoptimizer.ui.theme.*

@Composable
fun SettingsScreen(vm: MainViewModel) {
    val ctx = LocalContext.current
    var selected by remember { mutableStateOf(ThemePrefs.get(ctx)) }
    var openNormal by rememberSaveable { mutableStateOf(false) }
    var openPixel by rememberSaveable { mutableStateOf(false) }
    var openExc by rememberSaveable { mutableStateOf(false) }
    val cs = MaterialTheme.colorScheme
    val p = vm.perms
    val pick = { key: String -> selected = key; ThemePrefs.set(ctx, key) }
    val currentName = (NormalThemes.firstOrNull { it.key == selected }?.name ?: PixelPalettes.firstOrNull { it.key == selected }?.nameEs).orEmpty()
    LaunchedEffect(openExc) { if (openExc) vm.loadLaunchable() }

    LazyColumn(
        Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "title") { ScreenTitle("Ajustes", "Apariencia, excepciones y permisos") }

        item(key = "current") {
            GlassCard(accent = themeSwatch(selected).last()) {
                Note("Tema actual")
                Text(currentName, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = cs.onSurface)
                Swatch(selected, Modifier.fillMaxWidth().height(34.dp))
            }
        }

        item(key = "normal") {
            Collapsible("Temas normales", "${NormalThemes.size} temas", openNormal, { openNormal = !openNormal }) {
                ThemeGrid(NormalThemes.map { it.key to it.name }, selected, pick)
            }
        }
        item(key = "pixel") {
            Collapsible("Pixel Retro", "${PixelPalettes.size} paletas", openPixel, { openPixel = !openPixel }) {
                ThemeGrid(PixelPalettes.map { it.key to it.nameEs }, selected, pick)
            }
        }

        item(key = "exc") {
            Collapsible("Excepciones", "${vm.exceptions.size} apps protegidas", openExc, { openExc = !openExc }) {
                Note("Estas apps nunca se detienen con «Optimizar ahora», «Liberar RAM» ni el tile. Las de mensajería ya vienen protegidas.")
                val list = vm.launchable
                if (list == null) Note("Cargando apps…")
            }
        }
        if (openExc) {
            items(vm.launchable.orEmpty(), key = { "e" + it.first }) { (pkg, label) ->
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable { vm.toggleException(pkg) }
                        .background(cs.surfaceVariant.copy(alpha = 0.2f)).padding(horizontal = 12.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(pkg in vm.exceptions, { vm.toggleException(pkg) })
                    Text(label, Modifier.weight(1f), maxLines = 1, fontSize = 15.sp)
                }
            }
        }

        item(key = "perm") {
            GlassCard(accent = cs.tertiary) {
                CardTitle("Permisos")
                PermRow("Todos los archivos", p.allFiles) { ctx.startActivity(Permissions.allFilesIntent(ctx)) }
                PermRow("Acceso de uso", p.usage) { ctx.startActivity(Permissions.usageAccessIntent(ctx)) }
                PermRow("Ajustes seguros (animaciones)", p.secure) { vm.grantSecureSettings() }
                PermRow("Shizuku", p.shizukuGranted) { vm.requestShizuku() }
            }
        }
        item(key = "update") { UpdateCard(vm) }
        item(key = "about") { Note("KevOptimizer · mismo diseño y temas que KevMusicPlayer") }
    }
}

/** Sección desplegable de cristal: cabecera con título, resumen y flecha; el contenido se anima al abrir. */
@Composable
private fun Collapsible(title: String, subtitle: String, open: Boolean, onToggle: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    val cs = MaterialTheme.colorScheme
    val rot by animateFloatAsState(if (open) 180f else 0f, label = "arrow")
    GlassCard(Modifier.animateContentSize()) {
        Row(Modifier.fillMaxWidth().clickable(onClick = onToggle), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                CardTitle(title)
                Note(subtitle)
            }
            Icon(Icons.Default.KeyboardArrowDown, null, Modifier.rotate(rot), tint = cs.primary)
        }
        AnimatedVisibility(open) { Column(verticalArrangement = Arrangement.spacedBy(10.dp)) { content() } }
    }
}

@Composable
private fun ThemeGrid(themes: List<Pair<String, String>>, selected: String, onPick: (String) -> Unit) {
    themes.chunked(2).forEach { row ->
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            row.forEach { (key, name) -> ThemeCard(key, name, selected == key, Modifier.weight(1f)) { onPick(key) } }
            if (row.size == 1) Spacer(Modifier.weight(1f))
        }
    }
}

@Composable
private fun Swatch(key: String, modifier: Modifier) {
    Row(modifier.clip(RoundedCornerShape(10.dp))) { themeSwatch(key).forEach { Box(Modifier.weight(1f).fillMaxHeight().background(it)) } }
}

@Composable
private fun ThemeCard(key: String, name: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val accent = themeSwatch(key).last()
    val shape = RoundedCornerShape(18.dp)
    Column(
        modifier.background(MaterialTheme.colorScheme.surface.copy(alpha = 0.5f), shape)
            .border(if (selected) 2.dp else 1.dp, accent.copy(alpha = if (selected) 1f else 0.25f), shape)
            .clip(shape).clickable(onClick = onClick).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Swatch(key, Modifier.fillMaxWidth().height(26.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(name, Modifier.weight(1f), fontSize = 14.sp, maxLines = 1, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal)
            if (selected) Icon(Icons.Default.Check, null, Modifier.size(16.dp), tint = accent)
        }
    }
}

@Composable
private fun PermRow(label: String, ok: Boolean, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f), fontSize = 15.sp)
        if (ok) Icon(Icons.Default.Check, "Concedido", tint = MaterialTheme.colorScheme.tertiary)
        else TextButton(onClick) { Text("Conceder") }
    }
}
