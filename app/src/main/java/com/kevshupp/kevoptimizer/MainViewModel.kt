package com.kevshupp.kevoptimizer

import android.app.Application
import android.text.format.Formatter
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.kevshupp.kevoptimizer.data.*
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

data class Perms(
    val allFiles: Boolean, val usage: Boolean, val secure: Boolean,
    val shizukuRunning: Boolean, val shizukuGranted: Boolean
)

/** Estado de todas las pantallas. Los análisis corren en IO y solo cuando el usuario los pide. */
class MainViewModel(app: Application) : AndroidViewModel(app) {
    private val ctx get() = getApplication<Application>()
    private fun fmt(bytes: Long) = Formatter.formatShortFileSize(ctx, bytes)

    var message by mutableStateOf<String?>(null)
    var perms by mutableStateOf(readPerms()); private set
    private fun readPerms() = Perms(
        Permissions.hasAllFiles(), Permissions.hasUsageAccess(getApplication()), Permissions.hasSecureSettings(getApplication()),
        ShizukuHelper.isRunning(), ShizukuHelper.hasPermission()
    )
    fun refreshPerms() { perms = readPerms(); animScale = Animations.current(ctx) }

    // Limpieza
    var ramBusy by mutableStateOf(false); private set
    var ramResult by mutableStateOf<RamResult?>(null); private set
    var cacheBusy by mutableStateOf(false); private set
    var quickBusy by mutableStateOf(false); private set
    var animScale by mutableStateOf(Animations.current(getApplication())); private set
    var artBusy by mutableStateOf(false); private set

    fun freeRam() = viewModelScope.launch {
        ramBusy = true
        ramResult = Optimizer.freeRam(ctx)
        ramInfo = null
        if (ramResult == null) message = "No se pudo: revisa que Shizuku esté activo"
        refreshPerms()
        ramBusy = false
    }

    fun trimAllCaches(openSystemDialog: () -> Unit) = viewModelScope.launch {
        cacheBusy = true
        if (Optimizer.trimAllCaches(ctx)) message = "Caché de todas las apps limpiada" else openSystemDialog()
        cacheBusy = false
    }

    var report by mutableStateOf<OptimizeReport?>(null); private set

    var ramInfo by mutableStateOf<RamInfo?>(null); private set
    var ramInfoBusy by mutableStateOf(false); private set
    fun loadRamInfo() = viewModelScope.launch {
        ramInfoBusy = true
        ramInfo = RamStats.read(ctx)
        if (ramInfo == null) message = "No se pudo analizar: revisa que Shizuku esté activo"
        ramInfoBusy = false
    }
    var cpu by mutableStateOf<CpuInfo?>(null); private set

    fun quickOptimize() = viewModelScope.launch {
        quickBusy = true
        refreshPerms()
        report = Optimizer.smartOptimize(ctx)
        ramInfo = null
        loadCpu().join()
        quickBusy = false
    }

    fun loadCpu() = viewModelScope.launch { cpu = CpuStats.read(ctx) }

    fun stopApp(pkg: String, label: String) = viewModelScope.launch {
        message = if (Optimizer.forceStop(pkg)) "$label detenida" else "No se pudo detener $label"
        loadCpu()
    }

    fun setAnimations(scale: Float) {
        if (Animations.set(ctx, scale)) { animScale = scale; message = "Animaciones: ${if (scale == 0f) "desactivadas" else "${scale}x"}" }
        else message = "Falta el permiso WRITE_SECURE_SETTINGS"
    }

    fun requestShizuku() = viewModelScope.launch {
        if (!ShizukuHelper.isRunning()) {
            val open = ShizukuHelper.launchIntent(ctx)
            if (open == null) message = "Shizuku no está instalado"
            else ctx.startActivity(open.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK))
        }
        else { ShizukuHelper.requestPermission(); refreshPerms() }
    }

    fun grantSecureSettings() = viewModelScope.launch {
        message = if (Optimizer.grantSecureSettings(ctx)) "Permiso concedido" else "No se pudo conceder (¿Shizuku activo y autorizado?)"
        refreshPerms()
    }

    fun optimizeArt() = viewModelScope.launch {
        artBusy = true
        message = if (Optimizer.optimizeArt()) "Android está preparando tus apps en segundo plano" else "Necesita Shizuku"
        artBusy = false
    }

    // Actualizaciones
    var update by mutableStateOf<UpdateInfo?>(null); private set
    var updateChecking by mutableStateOf(false); private set
    /** Progreso de la descarga (0..1), o `null` si no se está descargando. */
    var updateProgress by mutableStateOf<Float?>(null); private set
    private var downloadJob: Job? = null

    /** [manual]: pedida desde Ajustes, así que también se avisa si no hay nada o falla. */
    fun checkUpdate(manual: Boolean) = viewModelScope.launch {
        if (updateChecking || updateProgress != null) return@launch
        updateChecking = true
        val latest = AppUpdater.latestRelease()
        updateChecking = false
        if (latest != null && AppUpdater.isNewer(AppUpdater.currentVersion(ctx), latest.version)) update = latest
        else if (manual) message = if (latest == null) "No se pudo comprobar. Revisa la conexión" else "Ya tienes la última versión"
    }

    fun downloadUpdate() {
        val info = update ?: return
        updateProgress = 0f
        downloadJob = viewModelScope.launch {
            val apk = AppUpdater.download(ctx, info.downloadUrl) { updateProgress = it }
            updateProgress = null
            update = null
            if (apk == null) message = "No se pudo descargar la actualización"
            else if (!AppUpdater.install(ctx, apk)) message = "No se pudo abrir el instalador"
        }
    }

    fun dismissUpdate() { downloadJob?.cancel(); updateProgress = null; update = null }

    init { if (AppUpdater.autoCheck(app)) checkUpdate(manual = false) }

    // Excepciones
    var exceptions by mutableStateOf(Exceptions.get(getApplication())); private set
    var launchable by mutableStateOf<List<Pair<String, String>>?>(null); private set
    fun toggleException(pkg: String) { exceptions = Exceptions.toggle(ctx, pkg) }
    fun loadLaunchable() = viewModelScope.launch { if (launchable == null) launchable = AppTools.launchable(ctx) }

    // Archivos
    var selection by mutableStateOf<Set<String>>(emptySet()); private set
    var filesBusy by mutableStateOf(false); private set
    var filesStatus by mutableStateOf(""); private set
    var largeFiles by mutableStateOf<List<FileItem>?>(null); private set
    var dupGroups by mutableStateOf<List<DupGroup>?>(null); private set
    var junk by mutableStateOf<List<JunkCategory>?>(null); private set
    private var job: Job? = null

    fun toggle(path: String) { selection = if (path in selection) selection - path else selection + path }
    fun clearSelection() { selection = emptySet() }
    fun select(files: List<FileItem>) { selection = files.map { it.path }.toSet() }
    fun selectDuplicateCopies() { selection = dupGroups.orEmpty().flatMap { it.files.drop(1) }.map { it.path }.toSet() }

    private fun scan(block: suspend () -> Unit) {
        job?.cancel()
        job = viewModelScope.launch { filesBusy = true; clearSelection(); block(); filesBusy = false; filesStatus = "" }
    }
    fun scanLarge() = scan { largeFiles = FileTools.largeFiles(ctx) }
    fun scanDuplicates() = scan { dupGroups = FileTools.duplicates(ctx) { filesStatus = it } }
    fun scanJunk() = scan { junk = FileTools.junk() }

    fun deleteSelected() = viewModelScope.launch {
        val all = largeFiles.orEmpty() + dupGroups.orEmpty().flatMap { it.files } + junk.orEmpty().flatMap { it.files }
        val items = all.filter { it.path in selection }.distinctBy { it.path }
        val freed = FileTools.delete(ctx, items)
        message = "Liberado: ${fmt(freed)}"
        val gone = items.map { it.path }.toSet()
        largeFiles = largeFiles?.filterNot { it.path in gone }
        dupGroups = dupGroups?.map { g -> DupGroup(g.size, g.files.filterNot { it.path in gone }) }?.filter { it.files.size > 1 }
        junk = junk?.map { c -> c.copy(files = c.files.filterNot { it.path in gone }) }?.filter { it.files.isNotEmpty() }
        clearSelection()
    }

    fun deleteJunk(cat: JunkCategory) = viewModelScope.launch {
        message = "Liberado: ${fmt(FileTools.delete(ctx, cat.files))}"
        junk = junk?.filterNot { it.title == cat.title }
    }

    // Procesos y servicios (Shizuku)
    var procs by mutableStateOf<List<ProcEntry>?>(null); private set
    var services by mutableStateOf<List<ServiceEntry>?>(null); private set
    var procsBusy by mutableStateOf(false); private set
    fun loadProcs() = viewModelScope.launch { procsBusy = true; procs = ProcessTools.processes(ctx); procsBusy = false }
    fun loadServices() = viewModelScope.launch { procsBusy = true; services = ProcessTools.services(ctx); procsBusy = false }

    // Congelar apps (Shizuku: pm disable-user)
    data class SlowApp(val pkg: String, val label: String, val cpu: Float, val ramKb: Long)
    var slowApps by mutableStateOf<List<SlowApp>?>(null); private set
    var frozen by mutableStateOf<List<Pair<String, String>>?>(null); private set
    var freezeBusy by mutableStateOf(false); private set

    private fun labelOf(pkg: String) = try { ctx.packageManager.getApplicationLabel(ctx.packageManager.getApplicationInfo(pkg, 0)).toString() } catch (e: Exception) { pkg }

    /** Apps de usuario que gastan CPU o RAM ahora mismo, de más a menos. */
    fun loadSlow() = viewModelScope.launch {
        freezeBusy = true
        val info = CpuStats.read(ctx); cpu = info
        val candidates = Optimizer.userApps(ctx).toSet()
        val cpuBy = info?.apps.orEmpty().associate { it.pkg to it.percent }
        val ramBy = ProcessTools.processes(ctx).groupBy { it.pkg }.mapValues { (_, l) -> l.sumOf { it.pssKb } }
        slowApps = (cpuBy.keys + ramBy.keys).filter { it in candidates }
            .map { SlowApp(it, labelOf(it), cpuBy[it] ?: 0f, ramBy[it] ?: 0L) }
            .filter { it.cpu >= 0.3f || it.ramKb >= 80_000 }
            .sortedWith(compareByDescending<SlowApp> { it.cpu }.thenByDescending { it.ramKb })
        freezeBusy = false
    }

    fun loadFrozen() = viewModelScope.launch { freezeBusy = true; frozen = Freezer.frozen(ctx); freezeBusy = false }

    fun freeze(pkg: String, label: String) = viewModelScope.launch {
        val why = Freezer.cannotFreeze(ctx, pkg)
        if (why != null) { message = why; return@launch }
        if (Freezer.freeze(pkg)) {
            message = "$label congelada"
            slowApps = slowApps?.filterNot { it.pkg == pkg }; frozen = null; apps = null
        } else message = "No se pudo congelar $label"
    }

    fun unfreeze(pkg: String, label: String) = viewModelScope.launch {
        if (Freezer.unfreeze(pkg)) { message = "$label descongelada"; frozen = frozen?.filterNot { it.first == pkg }; apps = null }
        else message = "No se pudo descongelar $label"
    }

    // Apps
    var apps by mutableStateOf<List<AppEntry>?>(null); private set
    var appsBusy by mutableStateOf(false); private set
    fun loadApps() = viewModelScope.launch {
        appsBusy = true; apps = AppTools.load(ctx); appsBusy = false
    }
}
