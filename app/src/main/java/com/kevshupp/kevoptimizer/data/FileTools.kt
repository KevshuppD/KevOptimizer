package com.kevshupp.kevoptimizer.data

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.webkit.MimeTypeMap
import android.media.MediaScannerConnection
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.security.MessageDigest
import kotlin.coroutines.coroutineContext

enum class FileKind(val extensions: Set<String>) {
    Image(setOf("jpg", "jpeg", "png", "gif", "webp", "heic", "heif", "bmp")),
    Video(setOf("mp4", "mkv", "webm", "3gp", "mov", "avi")),
    Audio(setOf("mp3", "m4a", "opus", "ogg", "wav", "flac", "aac")),
    Apk(setOf("apk")),
    Other(emptySet())
}

data class FileItem(val path: String, val size: Long, val modified: Long) {
    val kind: FileKind get() {
        val ext = path.substringAfterLast('.', "").lowercase()
        return FileKind.entries.firstOrNull { ext in it.extensions } ?: FileKind.Other
    }
    val name: String get() = path.substringAfterLast('/')
    val folder: String get() = path.substringBeforeLast('/').removePrefix(ROOT)
}

data class DupGroup(val size: Long, val files: List<FileItem>) {
    /** Espacio que se recupera conservando una copia. */
    val wasted: Long get() = size * (files.size - 1)
}

data class JunkCategory(val title: String, val hint: String, val files: List<FileItem>) {
    val size: Long get() = files.sumOf { it.size }
}

private val ROOT: String = Environment.getExternalStorageDirectory().path

object FileTools {
    private fun isPrivate(path: String) = path.contains("/Android/data/") || path.contains("/Android/obb/")

    /** Consulta única a MediaStore (rápida): [minSize] en bytes y orden por tamaño. */
    private fun query(context: Context, minSize: Long, limit: Int?): List<FileItem> {
        val uri = MediaStore.Files.getContentUri("external")
        val projection = arrayOf(MediaStore.Files.FileColumns.DATA, MediaStore.Files.FileColumns.SIZE, MediaStore.Files.FileColumns.DATE_MODIFIED)
        val args = Bundle().apply {
            putString(android.content.ContentResolver.QUERY_ARG_SQL_SELECTION, "${MediaStore.Files.FileColumns.SIZE} >= ? AND ${MediaStore.Files.FileColumns.DATA} IS NOT NULL")
            putStringArray(android.content.ContentResolver.QUERY_ARG_SQL_SELECTION_ARGS, arrayOf(minSize.toString()))
            putString(android.content.ContentResolver.QUERY_ARG_SQL_SORT_ORDER, "${MediaStore.Files.FileColumns.SIZE} DESC")
            if (limit != null) putInt(android.content.ContentResolver.QUERY_ARG_LIMIT, limit)
        }
        val out = ArrayList<FileItem>()
        context.contentResolver.query(uri, projection, args, null)?.use { c ->
            while (c.moveToNext()) {
                val path = c.getString(0) ?: continue
                if (isPrivate(path) || !path.startsWith(ROOT)) continue
                out += FileItem(path, c.getLong(1), c.getLong(2) * 1000)
            }
        }
        return out
    }

    suspend fun largeFiles(context: Context, minSize: Long = 30L shl 20, limit: Int = 150): List<FileItem> =
        withContext(Dispatchers.IO) { query(context, minSize, limit * 2).filter { File(it.path).isFile }.take(limit) }

    /** Por tamaño → hash de cabecera → hash completo, solo de los candidatos. */
    suspend fun duplicates(context: Context, onProgress: (String) -> Unit): List<DupGroup> = withContext(Dispatchers.IO) {
        onProgress("Leyendo archivos…")
        val bySize = query(context, 100L shl 10, null).groupBy { it.size }.filterValues { it.size > 1 }
        onProgress("Comparando ${bySize.values.sumOf { it.size }} candidatos…")
        val groups = ArrayList<DupGroup>()
        for ((size, items) in bySize) {
            coroutineContext.ensureActive()
            val byHead = items.filter { File(it.path).isFile }.groupBy { hash(it.path, 32 shl 10) }.filterKeys { it != null }
            for (candidates in byHead.values.filter { it.size > 1 }) {
                val full = candidates.groupBy { hash(it.path, Long.MAX_VALUE) }.filterKeys { it != null }
                full.values.filter { it.size > 1 }.forEach { groups += DupGroup(size, it.sortedBy { f -> f.modified }) }
            }
        }
        groups.sortedByDescending { it.wasted }.take(100)
    }

    private fun hash(path: String, limit: Long): String? = try {
        val md = MessageDigest.getInstance("SHA-1")
        File(path).inputStream().use { input ->
            val buf = ByteArray(64 shl 10)
            var left = limit
            while (left > 0) {
                val n = input.read(buf, 0, minOf(buf.size.toLong(), left).toInt())
                if (n < 0) break
                md.update(buf, 0, n); left -= n
            }
        }
        md.digest().joinToString("") { "%02x".format(it) }
    } catch (e: Exception) { null }

    private fun filesIn(dir: File, depth: Int, filter: (File) -> Boolean = { true }): List<FileItem> =
        if (!dir.isDirectory) emptyList()
        // .nomedia no es basura: evita que la galería muestre esa carpeta
        else dir.walkTopDown().maxDepth(depth).filter { it.isFile && it.name != ".nomedia" && filter(it) }
            .map { FileItem(it.path, it.length(), it.lastModified()) }.toList()

    /** Basura habitual en carpetas conocidas (WhatsApp, capturas, miniaturas, APK y temporales descargados). */
    suspend fun junk(): List<JunkCategory> = withContext(Dispatchers.IO) {
        val r = File(ROOT)
        val wa = File(r, "Android/media/com.whatsapp/WhatsApp/Media")
        val waSent = wa.listFiles()?.filter { it.isDirectory }?.flatMap { filesIn(File(it, "Sent"), 2) }.orEmpty()
        listOf(
            JunkCategory("APK descargados", "Instaladores en Descargas", filesIn(File(r, "Download"), 3) { it.extension.equals("apk", true) }),
            JunkCategory("Capturas de pantalla", "Pictures/Screenshots y DCIM/Screenshots", filesIn(File(r, "Pictures/Screenshots"), 1) + filesIn(File(r, "DCIM/Screenshots"), 1)),
            JunkCategory("Estados de WhatsApp", "Estados ya vistos", filesIn(File(wa, ".Statuses"), 1)),
            JunkCategory("Enviados de WhatsApp", "Copias de lo que ya enviaste", waSent),
            JunkCategory("Miniaturas", "DCIM/.thumbnails", filesIn(File(r, "DCIM/.thumbnails"), 2)),
            JunkCategory("Temporales y registros", ".tmp, .temp, .log y .bak", filesIn(File(r, "Download"), 3) { it.extension.lowercase() in setOf("tmp", "temp", "log", "bak") } + filesIn(r, 1) { it.extension.lowercase() in setOf("tmp", "temp", "log", "bak") })
        ).filter { it.files.isNotEmpty() }
    }

    /** URI de MediaStore y tipo MIME para abrir el archivo en otra app; `null` si no está indexado. */
    suspend fun openTarget(context: Context, item: FileItem): Pair<Uri, String>? = withContext(Dispatchers.IO) {
        val files = MediaStore.Files.getContentUri("external")
        context.contentResolver.query(
            files, arrayOf(MediaStore.Files.FileColumns._ID), "${MediaStore.Files.FileColumns.DATA} = ?", arrayOf(item.path), null
        )?.use { c ->
            if (!c.moveToFirst()) return@use null
            val mime = MimeTypeMap.getSingleton().getMimeTypeFromExtension(item.path.substringAfterLast('.').lowercase()) ?: "*/*"
            ContentUris.withAppendedId(files, c.getLong(0)) to mime
        }
    }

    /** Borra los archivos y avisa a MediaStore. Devuelve los bytes liberados. */
    suspend fun delete(context: Context, items: Collection<FileItem>): Long = withContext(Dispatchers.IO) {
        var freed = 0L
        val removed = ArrayList<String>()
        for (it in items) if (File(it.path).delete()) { freed += it.size; removed += it.path }
        if (removed.isNotEmpty()) MediaScannerConnection.scanFile(context, removed.toTypedArray(), null, null)
        freed
    }
}
