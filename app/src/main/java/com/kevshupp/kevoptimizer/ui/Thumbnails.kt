package com.kevshupp.kevoptimizer.ui

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.media.ThumbnailUtils
import android.util.LruCache
import android.util.Size
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import com.kevshupp.kevoptimizer.data.FileItem
import com.kevshupp.kevoptimizer.data.FileKind
import com.kevshupp.kevoptimizer.data.FileTools
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.io.File

/** Caché en memoria de miniaturas (24 MB como mucho). */
private val thumbs = object : LruCache<String, Bitmap>(24 shl 20) {
    override fun sizeOf(key: String, value: Bitmap) = value.allocationByteCount
}
/** Pocas decodificaciones a la vez, para no frenar el desplazamiento. */
private val decoding = Semaphore(3)

private fun decode(context: Context, f: FileItem, px: Int): Bitmap? = try {
    val file = File(f.path)
    val size = Size(px, px)
    when (f.kind) {
        FileKind.Image -> ThumbnailUtils.createImageThumbnail(file, size, null)
        FileKind.Video -> ThumbnailUtils.createVideoThumbnail(file, size, null)
        FileKind.Audio -> ThumbnailUtils.createAudioThumbnail(file, size, null)
        FileKind.Apk -> context.packageManager.getPackageArchiveInfo(f.path, 0)?.applicationInfo?.let {
            it.sourceDir = f.path; it.publicSourceDir = f.path
            it.loadIcon(context.packageManager).toBitmap(px, px)
        }
        FileKind.Other -> null
    }
} catch (e: Exception) { null }

@Composable
private fun rememberThumb(f: FileItem, px: Int): Bitmap? {
    val ctx = LocalContext.current.applicationContext
    val key = "${f.path}:${f.modified}:$px"
    val bmp by produceState(thumbs.get(key), key) {
        value = thumbs.get(key) ?: decoding.withPermit { withContext(Dispatchers.IO) { decode(ctx, f, px) } }?.also { thumbs.put(key, it) }
    }
    return bmp
}

/** Miniatura de un archivo; si no se puede generar, muestra su extensión. */
@Composable
fun FileThumb(f: FileItem, modifier: Modifier = Modifier.size(56.dp), px: Int = 256) {
    val cs = MaterialTheme.colorScheme
    val bmp = rememberThumb(f, px)
    Box(modifier.clip(RoundedCornerShape(14.dp)).background(cs.primary.copy(alpha = 0.14f)), contentAlignment = Alignment.Center) {
        if (bmp != null) Image(bmp.asImageBitmap(), f.name, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        else Text(f.name.substringAfterLast('.', "?").take(4).uppercase(), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = cs.primary)
        if (f.kind == FileKind.Video) Icon(
            Icons.Default.PlayArrow, null, Modifier.size(26.dp).background(Color.Black.copy(alpha = 0.55f), CircleShape).padding(3.dp), tint = Color.White
        )
    }
}

/** Vista previa grande, con opción de abrir el archivo en otra app. */
@Composable
fun PreviewDialog(f: FileItem, selected: Boolean, onToggle: () -> Unit, onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    val bmp = rememberThumb(f, 1080)
    var open by remember { mutableStateOf(false) }
    LaunchedEffect(open) {
        if (!open) return@LaunchedEffect
        val target = FileTools.openTarget(ctx, f)
        val ok = target != null && runCatching {
            ctx.startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(target.first, target.second).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION))
        }.isSuccess
        if (!ok) Toast.makeText(ctx, "No se puede abrir este archivo", Toast.LENGTH_SHORT).show()
        open = false
    }
    AlertDialog(
        onDismissRequest = onDismiss, shape = RoundedCornerShape(28.dp),
        title = { Text(f.name, fontSize = 16.sp, maxLines = 2) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                if (bmp != null) Image(
                    bmp.asImageBitmap(), f.name, Modifier.fillMaxWidth().heightIn(max = 360.dp).clip(RoundedCornerShape(16.dp)), contentScale = ContentScale.Fit
                ) else FileThumb(f, Modifier.size(96.dp))
                Note("${android.text.format.Formatter.formatShortFileSize(ctx, f.size)} · ${f.folder.trimStart('/')}")
                SoftButton(if (f.kind == FileKind.Video || f.kind == FileKind.Audio) "Reproducir" else "Abrir") { open = true }
            }
        },
        confirmButton = { TextButton({ onToggle(); onDismiss() }) { Text(if (selected) "Desmarcar" else "Marcar para borrar") } },
        dismissButton = { TextButton(onDismiss) { Text("Cerrar") } }
    )
}
