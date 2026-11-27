package com.kevshupp.kevoptimizer.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Selector principal de una pantalla: opciones del mismo ancho dentro de una sola cápsula. */
@Composable
fun Segmented(options: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    val cs = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth().background(cs.surfaceVariant.copy(alpha = 0.35f), CircleShape).padding(4.dp)) {
        options.forEachIndexed { i, label ->
            val on = i == selected
            Box(
                Modifier.weight(1f).height(40.dp).clip(CircleShape).background(if (on) cs.primary else Color.Transparent).clickable { onSelect(i) },
                contentAlignment = Alignment.Center
            ) {
                Text(label, fontSize = 13.sp, maxLines = 1, fontWeight = if (on) FontWeight.Bold else FontWeight.Normal,
                    color = if (on) cs.onPrimary else cs.onSurface.copy(alpha = 0.75f))
            }
        }
    }
}

/** Fila compacta de lista: imagen, título, una línea de detalle y algo a la derecha. */
@Composable
fun ListRow(
    title: String, subtitle: String, modifier: Modifier = Modifier, selected: Boolean = false,
    onClick: (() -> Unit)? = null, leading: @Composable () -> Unit = {}, trailing: @Composable RowScope.() -> Unit = {}
) {
    val cs = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(18.dp)
    Row(
        modifier.fillMaxWidth().clip(shape)
            .background(if (selected) cs.primary.copy(alpha = 0.16f) else cs.surfaceVariant.copy(alpha = 0.28f))
            .then(if (selected) Modifier.border(1.dp, cs.primary.copy(alpha = 0.6f), shape) else Modifier)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .heightIn(min = 64.dp).padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        leading()
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, color = cs.onSurfaceVariant.copy(alpha = 0.7f))
        }
        trailing()
    }
}

/** Marca redonda de selección. */
@Composable
fun SelectMark(selected: Boolean, modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    Box(
        modifier.size(26.dp).background(if (selected) cs.primary else Color.Black.copy(alpha = 0.35f), CircleShape)
            .border(2.dp, if (selected) cs.primary else Color.White.copy(alpha = 0.7f), CircleShape),
        contentAlignment = Alignment.Center
    ) { if (selected) Icon(Icons.Default.Check, "Seleccionado", Modifier.size(18.dp), tint = cs.onPrimary) }
}

/** Cabecera de resumen: cifra grande, explicación y una acción opcional. */
@Composable
fun Summary(value: String, detail: String, action: String? = null, onAction: () -> Unit = {}) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(value, fontSize = 24.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
            Note(detail)
        }
        if (action != null) TextButton(onAction) { Text(action, maxLines = 1) }
    }
}
