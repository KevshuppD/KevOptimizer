package com.kevshupp.kevoptimizer.ui

import android.util.LruCache
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Tarjeta de cristal (Glassmorphism): surfaceVariant translúcido con borde al 25 % del acento. */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier, accent: Color = MaterialTheme.colorScheme.primary,
    onClick: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(24.dp)
    Column(
        modifier.fillMaxWidth().clip(shape)
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f), shape)
            .border(1.dp, accent.copy(alpha = 0.25f), shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp), content = content
    )
}

/** Barra de uso redondeada. */
@Composable
fun UsageBar(fraction: Float, accent: Color, modifier: Modifier = Modifier) {
    val anim by animateFloatAsState(fraction.coerceIn(0f, 1f), tween(700), label = "bar")
    Box(modifier.fillMaxWidth().height(6.dp).clip(CircleShape).background(accent.copy(alpha = 0.15f))) {
        Box(Modifier.fillMaxWidth(anim).fillMaxHeight().background(accent, CircleShape))
    }
}

/** Dato destacado con barra: título, valor grande y detalle. */
@Composable
fun StatTile(title: String, value: String, detail: String, fraction: Float, accent: Color, modifier: Modifier = Modifier) {
    GlassCard(modifier, accent) {
        Text(title, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = accent)
        Text(value, fontSize = 26.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
        UsageBar(fraction, accent)
        Note(detail)
    }
}

private val iconCache = LruCache<String, ImageBitmap>(150)

/** Icono de una app instalada; se carga en IO y se guarda en memoria. */
@Composable
fun AppIcon(pkg: String, modifier: Modifier = Modifier.size(40.dp)) {
    val pm = LocalContext.current.packageManager
    val icon by produceState(iconCache.get(pkg), pkg) {
        value = iconCache.get(pkg) ?: withContext(Dispatchers.IO) {
            runCatching { pm.getApplicationIcon(pkg).toBitmap(120, 120).asImageBitmap() }.getOrNull()
        }?.also { iconCache.put(pkg, it) }
    }
    val bmp = icon
    if (bmp != null) Image(bmp, null, modifier)
    else Box(modifier.background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f), CircleShape))
}

@Composable
fun ScreenTitle(title: String, subtitle: String? = null) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(title, fontSize = 28.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        if (subtitle != null) Text(subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f))
    }
}

@Composable
fun CardTitle(text: String) = Text(text, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)

@Composable
fun Note(text: String) = Text(text, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f))

/** Mientras `busy` el botón conserva su color y muestra la rueda de carga con el texto; ignora los toques. */
@Composable
fun ActionButton(text: String, modifier: Modifier = Modifier, enabled: Boolean = true, busy: Boolean = false, busyText: String = "Trabajando…", onClick: () -> Unit) {
    Button(onClick = { if (!busy) onClick() }, enabled = enabled, modifier = modifier, shape = RoundedCornerShape(12.dp)) {
        if (busy) {
            CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.5.dp, color = MaterialTheme.colorScheme.onPrimary)
            if (busyText.isNotEmpty()) {
                Spacer(Modifier.width(10.dp))
                Text(busyText)
            }
        } else Text(text)
    }
}

@Composable
fun SoftButton(text: String, modifier: Modifier = Modifier, enabled: Boolean = true, onClick: () -> Unit) {
    OutlinedButton(onClick = onClick, enabled = enabled, modifier = modifier, shape = RoundedCornerShape(12.dp)) { Text(text) }
}

@Composable
fun ChipRow(options: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    val cs = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth().horizontalScroll(androidx.compose.foundation.rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        options.forEachIndexed { i, label ->
            FilterChip(
                selected = i == selected, onClick = { onSelect(i) }, shape = RoundedCornerShape(12.dp),
                label = { Text(label, fontSize = 13.sp, maxLines = 1) },
                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = cs.primary.copy(alpha = 0.22f), selectedLabelColor = cs.primary),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true, selected = i == selected,
                    borderColor = cs.onSurface.copy(alpha = 0.2f), selectedBorderColor = cs.primary
                )
            )
        }
    }
}

/** Pantalla vacía con explicación (en vez de un hueco con un botón suelto). */
@Composable
fun EmptyState(title: String, text: String, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth().padding(vertical = 48.dp, horizontal = 12.dp), horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
        Text(text, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
    }
}

@Composable
fun ConfirmDialog(title: String, text: String, confirm: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss, shape = RoundedCornerShape(28.dp),
        title = { Text(title) }, text = { Text(text) },
        confirmButton = { TextButton(onClick = { onConfirm(); onDismiss() }) { Text(confirm) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}

@Composable
fun PermissionCard(text: String, button: String, onClick: () -> Unit) {
    GlassCard(accent = MaterialTheme.colorScheme.tertiary) {
        Note(text)
        SoftButton(button, onClick = onClick)
    }
}

/** Medidor de 270° (el mismo arco del logo). */
@Composable
fun Gauge(fraction: Float, value: String, label: String, accent: Color, modifier: Modifier = Modifier) {
    val anim by animateFloatAsState(fraction.coerceIn(0f, 1f), tween(700), label = "gauge")
    Box(modifier.aspectRatio(1f), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize().padding(4.dp)) {
            val stroke = 12.dp.toPx()
            val topLeft = Offset(stroke / 2, stroke / 2)
            val sz = Size(size.width - stroke, size.height - stroke)
            val glow = Stroke(stroke * 1.9f, cap = StrokeCap.Round)
            val style = Stroke(stroke, cap = StrokeCap.Round)
            drawArc(accent.copy(alpha = 0.15f), 135f, 270f, false, topLeft, sz, style = style)
            if (anim > 0f) {
                drawArc(accent.copy(alpha = 0.16f), 135f, 270f * anim, false, topLeft, sz, style = glow)
                drawArc(accent, 135f, 270f * anim, false, topLeft, sz, style = style)
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, fontSize = 30.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
            Text(label, fontSize = 13.sp, color = accent)
        }
    }
}

/** Diálogo con una lista vertical de acciones (más claro que dos botones apretados). */
@Composable
fun ActionsDialog(title: String, text: String, actions: List<Pair<String, () -> Unit>>, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss, shape = RoundedCornerShape(28.dp),
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(text, fontSize = 14.sp)
                Spacer(Modifier.height(8.dp))
                actions.forEach { (label, run) -> TextButton({ run(); onDismiss() }, Modifier.fillMaxWidth()) { Text(label) } }
            }
        },
        confirmButton = {}, dismissButton = { TextButton(onDismiss) { Text("Cancelar") } }
    )
}
