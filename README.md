<h1 align="center">KevOptimizer</h1>

<p align="center">
  <strong>Optimizador para Android sin anuncios, sin rastreo y sin trabajo en segundo plano.</strong><br>
  Todo ocurre cuando tú lo pides.
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Android-13%2B-3ddc84?style=flat-square&logo=android&logoColor=white" alt="Android 13 o superior" />
  <img src="https://img.shields.io/badge/Kotlin-Jetpack_Compose-7f52ff?style=flat-square&logo=kotlin&logoColor=white" alt="Kotlin y Jetpack Compose" />
</p>

<p align="center">
  <a href="https://github.com/KevshuppD/KevOptimizer/releases/latest"><img src="https://img.shields.io/badge/Descargar-APK-success?style=for-the-badge&logo=android&logoColor=white" alt="Descargar APK" /></a>
</p>

## Funciones

| Pantalla | Qué hace |
|---|---|
| **Inicio** | CPU, RAM, disco y batería. «Optimizar ahora» limpia la caché y detiene las apps que gastan CPU, mostrando el antes y el después. Desglose de en qué se usa la RAM. |
| **Limpieza** | Borrar caché, cerrar apps, preparar las apps para que abran antes y cambiar las animaciones del sistema. |
| **Archivos** | Archivos grandes, duplicados y basura conocida, con miniaturas y vista previa. Nada se borra sin confirmar. |
| **Apps** | Por tamaño, sin usar o más usadas; qué está en marcha; congelar y descongelar apps. |
| **Ajustes** | 21 temas (6 normales y 15 Pixel Retro), excepciones, permisos y actualizaciones. |

También hay un botón **Optimizar** para los ajustes rápidos.

## Permisos

Cada permiso se pide solo para la función que lo usa.

| Permiso | Para qué |
|---|---|
| Acceso a todos los archivos | Buscar y borrar archivos |
| Acceso de uso | Tamaño y uso de las apps |
| [Shizuku](https://shizuku.rikka.app/) (opcional) | CPU por app, cerrar y congelar apps, caché de todas las apps y desglose de la RAM |
| Ajustes seguros (con Shizuku o adb) | Animaciones del sistema |
| Internet e instalar apps | Actualizaciones desde GitHub |

## Límites de Android

Sin root, y desde Android 14, una app normal **no puede cerrar otras apps** ni ver su CPU: hace falta Shizuku, que se apaga al reiniciar el teléfono. Android tampoco permite ver el consumo de batería por app. Gran parte de la RAM ocupada es del sistema y no se puede liberar.

## Compilar

Requiere JDK 17 o superior y el SDK de Android.

```bash
./gradlew :app:assembleDebug     # APK de pruebas
./gradlew :app:installDebug      # compilar e instalar por adb
./gradlew :app:assembleRelease   # release optimizada con R8
```

La documentación interna está en [`app.md`](app.md) y los temas en [`themes.md`](themes.md).
