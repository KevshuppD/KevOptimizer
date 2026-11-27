package com.kevshupp.kevoptimizer.data

import android.content.pm.PackageManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import rikka.shizuku.Shizuku
import kotlin.coroutines.resume

/** Comandos con permisos de `adb shell` mediante Shizuku (mismo enfoque que KevMusicPlayer). */
object ShizukuHelper {
    private const val REQUEST_CODE = 4712

    fun isRunning(): Boolean = try { Shizuku.pingBinder() } catch (e: Throwable) { false }

    fun hasPermission(): Boolean = try {
        isRunning() && !Shizuku.isPreV11() && Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
    } catch (e: Throwable) { false }

    /** Intent para abrir la app de Shizuku, o `null` si no está instalada. */
    fun launchIntent(context: android.content.Context) =
        context.packageManager.getLaunchIntentForPackage("moe.shizuku.privileged.api")

    suspend fun requestPermission(): Boolean {
        if (!isRunning()) return false
        if (hasPermission()) return true
        return suspendCancellableCoroutine { cont ->
            val listener = object : Shizuku.OnRequestPermissionResultListener {
                override fun onRequestPermissionResult(requestCode: Int, grantResult: Int) {
                    if (requestCode != REQUEST_CODE) return
                    Shizuku.removeRequestPermissionResultListener(this)
                    if (cont.isActive) cont.resume(grantResult == PackageManager.PERMISSION_GRANTED)
                }
            }
            Shizuku.addRequestPermissionResultListener(listener)
            cont.invokeOnCancellation { Shizuku.removeRequestPermissionResultListener(listener) }
            try {
                Shizuku.requestPermission(REQUEST_CODE)
            } catch (e: Throwable) {
                Shizuku.removeRequestPermissionResultListener(listener)
                if (cont.isActive) cont.resume(false)
            }
        }
    }

    /** Ejecuta un comando de shell; devuelve (código de salida, salida estándar) o (-1, "") si falla. */
    suspend fun run(command: String): Pair<Int, String> = withContext(Dispatchers.IO) {
        if (!hasPermission()) return@withContext -1 to ""
        try {
            val method = Shizuku::class.java.getDeclaredMethod(
                "newProcess", Array<String>::class.java, Array<String>::class.java, String::class.java
            ).apply { isAccessible = true }
            val process = method.invoke(null, arrayOf("sh", "-c", command), null, null) as Process
            val out = process.inputStream.readBytes().decodeToString()
            process.errorStream.readBytes()
            process.waitFor() to out
        } catch (e: Throwable) {
            -1 to ""
        }
    }
}
