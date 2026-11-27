# KevOptimizer — app.md

Fuente única de verdad del proyecto. Léelo entero antes de tocar código y actualízalo cuando cambie algo que aquí se describe.

## 1. Qué es
Optimizador todo en uno para Android, hecho con **Kotlin + Jetpack Compose**. Mismo autor y misma identidad visual que **KevMusicPlayer** (`../kevmusicplayer`, ver su `app.md` §6).

Módulos previstos:
1. **Inicio:** panel de estado (RAM, almacenamiento, batería).
2. **Limpieza y RAM:** liberar memoria, caché y archivos basura.
3. **Batería:** consumo por app, sugerencias de ahorro.
4. **Almacenamiento:** duplicados, archivos grandes, apps sin usar.

## 2. Datos técnicos
- Paquete / applicationId: `com.kevshupp.kevoptimizer`
- minSdk 33 (Android 13+), compileSdk/targetSdk 37, Java 17.
- Versiones (mismas que KevMusicPlayer): AGP 9.2.1, Kotlin 2.2.10, Gradle 9.4.1, Compose BOM 2024.09.00. Catálogo en `gradle/libs.versions.toml`.
- Sin Hilt, Room, Firebase ni KSP por ahora: añadir solo cuando haga falta.
- Idioma de la UI y de los comentarios: **español**.

## 3. Entorno (Linux Mint)
- SDK: `/home/kevshupp/android-sdk` (en `local.properties`, no versionado).
- Teléfono: moto g35 5G (Android 15) conectado por **adb inalámbrico** (`adb devices`).
- Compilar e instalar debug: `./gradlew :app:installDebug`
- Solo compilar: `./gradlew :app:assembleDebug`
- Release (R8, 1.8 MB) e instalarlo: `./gradlew :app:assembleRelease && adb install -r app/build/outputs/apk/release/app-release.apk`. Firma: `~/.android-keys/kevshupp-release.jks` (alias `kevshupp`, la misma de KevMusicPlayer y común a los proyectos Kev; guardar copia: sin ella no se puede actualizar la app) si `local.properties` tiene `RELEASE_KEYSTORE_PASSWORD` (opcionales `RELEASE_KEY_ALIAS`, `RELEASE_KEY_PASSWORD`); si no, la clave debug. Cambiar de firma obliga a desinstalar una vez.
- Publicar versión: subir `versionName`/`versionCode`, escribir `changelog/vX.Y.Z.md`, commit y push a `main`, `tools/release.sh` (crea y sube el tag `vX.Y.Z`). `.github/workflows/release.yml` compila, firma, comprueba que no sea la clave debug y publica; lanzado a mano (`gh workflow run release.yml`) solo compila y deja el APK como artefacto. Secretos del repo: `RELEASE_KEYSTORE_BASE64`, `RELEASE_KEYSTORE_PASSWORD`, `RELEASE_KEY_ALIAS`, `RELEASE_KEY_PASSWORD`. Repo: `KevshuppD/KevOptimizer`.
- R8: `proguard-rules.pro` conserva `rikka.shizuku.Shizuku` porque `ShizukuHelper` llama a `newProcess` por reflexión.
- No hay `gradlew.bat` a propósito (solo Linux).
- Proyectos van en `~/Escritorio/Proyectos`. La carpeta `optimizador` es un proyecto Rust ajeno: no tocarla.

## 4. Estructura
```
app/src/main/java/com/kevshupp/kevoptimizer/
  MainActivity.kt           edge-to-edge, KevOptimizerTheme { AppRoot() }
  MainViewModel.kt          estado de todas las pantallas; los análisis corren en IO y solo bajo demanda
  data/
    SystemStats.kt          RAM (ActivityManager), almacenamiento (StatFs), batería (temp, salud, mV, mA)
    Optimizer.kt            liberar RAM, caché propia/global, ART, WRITE_SECURE_SETTINGS; objeto Animations
    FileTools.kt            archivos grandes, duplicados y basura vía MediaStore; borrado + MediaScanner
    AppTools.kt             apps: tamaño (StorageStats), último uso y tiempo en pantalla (UsageStats)
    Permissions.kt          todos los archivos, acceso de uso, ajustes seguros + intents
    ShizukuHelper.kt        permiso y `run(comando)` con Shizuku
    CpuStats.kt             CPU en vivo total y por app (`/proc/stat` y `top`, Shizuku)
    AppUpdater.kt           busca, descarga e instala releases de GitHub (API con respaldo en `releases.atom`)
    RamStats.kt             desglose de la RAM (`dumpsys meminfo`, Shizuku)
    ProcessTools.kt         procesos con RAM (`dumpsys meminfo`) y servicios (`dumpsys activity services`), Shizuku
    Freezer.kt              congelar/descongelar apps (`pm disable-user` / `pm enable`, Shizuku)
    Exceptions.kt           apps que nunca se detienen (SharedPreferences `exceptions`)
  tile/OptimizeTileService  tile de ajustes rápidos "Optimizar"
  ui/
    AppRoot.kt              barra inferior de 5 pestañas (Inicio, Limpieza, Archivos, Apps, Ajustes) y mensajes
    HomeScreen / CleanScreen / FilesScreen / AppsScreen / SettingsScreen
    FreezePanel.kt          pestaña Congeladas de Apps
    ProcessPanel.kt         pestaña En marcha de Apps (Que más gastan, Memoria, Servicios; agrupado por app)
    RamCard.kt              tarjeta «En qué se usa la RAM» de Inicio
    UpdateUi.kt             tarjeta de Ajustes y diálogo de versión nueva
    Lists.kt                Segmented (selector principal), ListRow, SelectMark, Summary
    Thumbnails.kt           miniaturas (imagen, video, audio, APK) y vista previa de archivos
    Components.kt           GlassCard, Gauge (arco de 270°), StatTile, UsageBar, AppIcon, ChipRow, ActionButton (rueda de carga), ConfirmDialog…
    theme/                  Color.kt, Theme.kt, PixelPalettes.kt, Type.kt (ver themes.md)
tools/gen_logo.py           genera el icono pixel art (res/drawable/ic_launcher_*.xml)
```

## 5. Identidad visual (Neo-Glow / Glassmorphism, igual que KevMusicPlayer)
Temas: **todos los de KevMusicPlayer** (6 normales + 15 Pixel Retro), con selector en Ajustes. Detalle, colores y cómo añadir uno en [`themes.md`](themes.md). Lo de abajo describe el tema por defecto y las reglas comunes.

**Paleta por defecto: Cyberpunk Rosa (tema oscuro siempre)**

| Rol | Color |
|---|---|
| Primario | `#FF4081` (rosa neón) |
| Secundario | `#B388FF` (violeta luminoso) |
| Terciario | `#18FFFF` (cian eléctrico) |
| Fondo | `#08090F` (negro espacial) |
| Superficie | `#121422` |
| Superficie variante | `#1E2135` |
| Texto sobre fondo | `#F0F1FA` |
| Texto sobre superficie | `#E1E2EC` |

Reparto de acentos en las tarjetas: **RAM = primario, Almacenamiento = secundario, Batería = terciario**.

**Reglas de forma**
- Contenedores principales: `RoundedCornerShape(28–32.dp)`.
- Tarjetas e ítems de lista: `16–24.dp` (las de Inicio usan 24).
- Botones y controles: `CircleShape` o `RoundedCornerShape(12.dp)`.

**Efecto cristal:** fondo `surfaceVariant` con alpha 0.25–0.35 + borde de 1 dp con el acento al 25 %. Fondo de pantalla con degradado vertical (primario al 12 % → `background`).

**Contenedores del tema:** Material 3 no define `surfaceContainer*` y los pone grises lilas (diálogos, menús, hojas). `withThemedContainers()` en `Theme.kt` los deriva de `surface`/`background` con 5–9 % del primario y algo de claridad. No usar `OutlinedCard` gris: usar primario al 8 % con borde al 25 %.

**Tipografía:** la del sistema (Material 3 por defecto). Títulos grandes en negrita con color primario (ej. "KevOptimizer" 30 sp bold). No hardcodear colores en pantallas: usar siempre `MaterialTheme.colorScheme`.

**Animación:** fluida, pensada para 120 Hz; debe poder desactivarse en gama baja (en KevMusicPlayer es `LocalDisableAnimations`).

**Icono:** pixel art (K dentro de un medidor de 270°, rosa→violeta con el brazo inferior de la K en cian, fondo `#08090F`), 20×20 bloques. Lo genera `tools/gen_logo.py`: no editar los XML a mano; si cambian los colores, editar el script y ejecutarlo. Usa siempre el tema por defecto (no cambia con el tema; los iconos por tema de KevMusicPlayer quedan pendientes).

**Listas:** cada pantalla tiene un solo selector arriba (`Segmented`), filtros secundarios como `ChipRow` dentro de la lista y filas compactas (`ListRow`) con imagen. Textos de ayuda de una línea. No meter varios botones de texto junto a un texto largo en una fila (se aplastan en vertical con la fuente pixel).

**Borrado de archivos:** el usuario siempre ve qué borra: miniatura en cada archivo, vista previa al tocarla (o mantener pulsado en la cuadrícula) y revisión en cuadrícula de cada categoría de basura.

## 6. Reglas de trabajo
- Las pruebas reales son en el teléfono: tras cada cambio visual, `installDebug` y mirar.
- R8 en release: **nunca** `-keep class * { ... }` (anula el shrinking). Usar reglas específicas.
- Preferir APIs oficiales y sin root. Lo que Android no permite (matar apps de terceros, borrar caché ajena) se hace con permisos explícitos (`PACKAGE_USAGE_STATS`, `MANAGE_EXTERNAL_STORAGE`, Shizuku opcional como en KevMusicPlayer) y siempre pidiendo confirmación antes de borrar nada.
- Nunca borrar archivos del usuario sin vista previa y confirmación.
- Commits en español, estilo corto.

## 7. Funciones (todas implementadas)
Principio: **cero trabajo en segundo plano**. Nada de servicios ni escaneos automáticos: todo corre al pulsar un botón, en `Dispatchers.IO`, con `LazyColumn` y claves estables. El sondeo de Inicio solo corre con la app a la vista (`repeatOnLifecycle`).

| # | Función | Dónde | Cómo | Permiso |
|---|---|---|---|---|
| 1 | Archivos grandes (≥30 MB) | Archivos › Grandes (filtro por tipo) | una consulta a `MediaStore.Files` por tamaño | todos los archivos |
| 2 | Apps sin usar / pesadas / más uso | Apps › Instaladas | `UsageStats` + `StorageStatsManager`; desinstalar con `ACTION_DELETE` | acceso de uso |
| 3 | Animaciones del sistema 1x / 0.5x / Off | Limpieza | `Settings.Global` (3 escalas) | `WRITE_SECURE_SETTINGS` (adb o Shizuku) |
| 4 | Limpiar caché | Limpieza | propia: `cacheDir`; global: Shizuku `pm trim-caches` o diálogo `ACTION_CLEAR_APP_CACHE` | ninguno / Shizuku |
| 5 | Duplicados | Archivos › Duplicados | tamaño → hash de cabecera (32 KB) → SHA-1 completo solo de candidatos | todos los archivos |
| 6 | Batería | Inicio | temperatura, salud, mV y mA (`BatteryManager`); tiempo en pantalla por app en Apps › Instaladas › Más usadas | acceso de uso |
| 7 | Cerrar apps | Limpieza | `am force-stop`; sin Shizuku no disponible | Shizuku |
| 8 | Shizuku | Limpieza y Ajustes | `ShizukuHelper` (reflexión sobre `Shizuku.newProcess`, igual que KevMusicPlayer); también `cmd package bg-dexopt-job` (ART) | Shizuku |
| 9 | Basura conocida | Archivos › Basura | APK descargados, capturas, estados y enviados de WhatsApp, miniaturas, .tmp/.log/.bak | todos los archivos |
| 11 | Procesos y servicios | Apps › En marcha › Memoria / Servicios | `dumpsys meminfo` y `dumpsys activity services`; detener con `am force-stop` | Shizuku |
| 12 | Excepciones | Ajustes (y «Proteger» en Inicio y Procesos) | `Exceptions`: `Optimizer.protectedPackages` las respeta | ninguno |
| 13 | Congelar apps | Apps › En marcha (congelar) y Congeladas | lista las apps de usuario con más CPU/RAM; `am force-stop` + `pm disable-user --user 0`; se descongelan en «Congeladas». No deja congelar apps del sistema, launcher, teclado, esta app ni excepciones | Shizuku |
| 14 | En qué se usa la RAM | Inicio (botón «Analizar») | `RamStats`: grupos por categoría, apps que más ocupan, cuánto se puede recuperar y memoria comprimida | Shizuku |
| 15 | Actualizaciones | Ajustes (y aviso al abrir, desactivable) | `AppUpdater`; APK `KevOptimizer-vX.Y.Z.apk` en la release; instala con `FileProvider` | `INTERNET`, `REQUEST_INSTALL_PACKAGES` |
| 10 | Tile "Optimizar" | ajustes rápidos | `OptimizeTileService`: caché propia (+ global y apps pesadas con Shizuku) | ninguno |

**Optimizar ahora:** liberar RAM por sí solo no sirve (Android la gestiona y reinicia lo cerrado). `Optimizer.smartOptimize` limpia caché y, con Shizuku, detiene solo las apps cerrables con ≥1 % del procesador total (`CpuStats.HEAVY`). La CPU se lee en vivo: total con `/proc/stat` y por app con `top` (2.ª muestra; da % por núcleo y se divide entre los núcleos). No usar `dumpsys cpuinfo`: devuelve datos de hace varios minutos. El informe muestra CPU antes/después, RAM libre antes/después y las apps pesadas que no se cierran solas. **Desde Android 14, `killBackgroundProcesses` solo afecta a la propia app**: sin Shizuku no se cierra nada y la UI lo dice. Las apps de mensajería (WhatsApp, Telegram, Signal, Messenger, Gmail) y las de Excepciones nunca se detienen: un `force-stop` corta sus notificaciones hasta abrirlas.

**Límites de Android sin root:** no hay consumo de batería por app (`BatteryStats` es privado), ni control del inicio automático de otras apps. Sin Shizuku no se pueden cerrar apps ni ver la CPU. `Optimizer.closablePackages` nunca toca apps del sistema, el launcher, el teclado, esta app ni `com.kevshupp.*` (KevMusicPlayer).

## 8. Estado y siguientes pasos
- **v0.3.0:** actualizador, rediseño de Inicio, Limpieza, Archivos y Apps. **v0.2.0:** 10 funciones, temas de KevMusicPlayer con selector, logo pixel art, Shizuku. Compila e instala en el moto g35.
- Para probar en debug sin tocar los diálogos: `adb shell pm grant com.kevshupp.kevoptimizer android.permission.WRITE_SECURE_SETTINGS`, `adb shell appops set com.kevshupp.kevoptimizer MANAGE_EXTERNAL_STORAGE allow`, `adb shell appops set com.kevshupp.kevoptimizer GET_USAGE_STATS allow`.
- Pendiente: iconos de launcher por tema, ajustes de transparencia y de animaciones de la propia app (`LocalDisableAnimations`), exclusiones personalizadas para "Liberar RAM", pruebas de las funciones con datos reales y ajuste de la UI según uso.
