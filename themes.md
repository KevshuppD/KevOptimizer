# themes.md — temas de KevOptimizer

Son **los mismos temas de KevMusicPlayer** (`../kevmusicplayer/app/src/main/java/com/kevshupp/kevmusicplayer/ui/theme/`), con las mismas claves de `app_theme`. Si se añade o cambia uno allí, copiarlo aquí. Tabla generada de los fuentes; los valores completos (containers, `outline`, `error`…) están en `ui/theme/Theme.kt` y `PixelPalettes.kt`.

## Cómo funciona
- La clave se guarda en `SharedPreferences("settings_prefs")` → `app_theme` (por defecto `cyberpunk`). `ThemePrefs` (en `Theme.kt`) la lee y la escribe, y `KevOptimizerTheme` reacciona al cambio al instante.
- `appColorScheme(key)` devuelve el `ColorScheme`; `themeSwatch(key)` las 4 muestras del selector de Ajustes (fondo → acento).
- `withThemedContainers()` deriva los `surfaceContainer*` de `surface`/`background` con 5–9 % del primario (Material 3 los pone grises lilas si no).
- Monocromo es el único tema claro: la barra de estado cambia de iconos oscuros a claros.
- Todos los colores salen de `MaterialTheme.colorScheme`: nunca hardcodear colores en pantallas.

## Temas normales
| Clave (`app_theme`) | Nombre | Primario | Secundario | Terciario | Fondo | Superficie | Sup. variante | Texto |
|---|---|---|---|---|---|---|---|---|
| `cyberpunk_purpura` | Cyberpunk Púrpura | `#D000FF` | `#FF007F` | `#00F0FF` | `#08090F` | `#121422` | `#1E2135` | `#F0F1FA` |
| `petrol` | Azul Petróleo | `#00E5FF` | `#80F1FF` | `—` | `#040B0E` | `#0A1E24` | `#122C34` | `#E0ECEF` |
| `obsidian` | Obsidiana AMOLED | `#FFFFFF` | `#B0B3C6` | `—` | `#000000` | `#0E0E0E` | `#1C1C1C` | `#FFFFFF` |
| `monochrome` | Monocromo (claro) | `#000000` | `#555555` | `—` | `#FFFFFF` | `#F6F6F6` | `#EEEEEE` | `#000000` |
| `turquoise` | Turquesa | `#00F5D4` | `#8FFFEF` | `—` | `#020E0C` | `#071F1B` | `#0D322C` | `#E0F7F4` |
| `cyberpunk` | Cyberpunk Rosa (por defecto) | `#FF4081` | `#B388FF` | `#18FFFF` | `#08090F` | `#121422` | `#1E2135` | `#F0F1FA` |

## Pixel Retro (15 paletas)
Fuente **Pixelify Sans** (OFL, `res/font/pixelify_sans.ttf`, variable: un `Font` por peso con `FontVariation.weight`). Como es más ancha, `KevOptimizerTheme` reduce el `fontScale` un 10 % con estos temas. `isPixelTheme(key)` = clave `pixel` o que empiece por `pixel_`. Las esquinas siguen redondeadas. `LocalPixelPalette` da la paleta activa (o `null`).

| Clave (`app_theme`) | Nombre | Primario | Secundario | Terciario | Fondo | Superficie | Sup. variante | Texto |
|---|---|---|---|---|---|---|---|---|
| `pixel` | PICO-8 | `#FF77A8` | `#29ADFF` | `#FFA300` | `#130E26` | `#1D2B53` | `#2E2350` | `#FFF1E8` |
| `pixel_gameboy` | Game Boy | `#9BBC0F` | `#8BAC0F` | `#8BAC0F` | `#0A2A0A` | `#0F380F` | `#306230` | `#9BBC0F` |
| `pixel_nes` | NES Arcade | `#F83800` | `#3CBCFC` | `#F8B800` | `#0B0B1E` | `#16163A` | `#24245A` | `#FCFCFC` |
| `pixel_c64` | Commodore 64 | `#67B6BD` | `#B8C76F` | `#9AD284` | `#2A1F66` | `#40318D` | `#5546A8` | `#DCD8FF` |
| `pixel_virtualboy` | Virtual Boy | `#FF1A1A` | `#C00000` | `#FF5050` | `#000000` | `#0E0000` | `#2A0000` | `#FF3030` |
| `pixel_amber` | Monitor ámbar | `#FFB000` | `#FFCC66` | `#FF8C00` | `#050300` | `#120B00` | `#2B1C00` | `#FFB000` |
| `pixel_phosphor` | Fósforo verde | `#33FF33` | `#7DFF7D` | `#00CC66` | `#000500` | `#001000` | `#002400` | `#33FF33` |
| `pixel_dungeon` | Mazmorra | `#B13E53` | `#41A6F6` | `#FFCD75` | `#0B0A12` | `#15131F` | `#1E1B2E` | `#F4F4F4` |
| `pixel_synthwave` | Synthwave | `#FF2A6D` | `#05D9E8` | `#F9C80E` | `#0D0221` | `#1A0B3B` | `#2D1B69` | `#F7E8FF` |
| `pixel_vaporwave` | Vaporwave | `#FF71CE` | `#01CDFE` | `#05FFA1` | `#1B1035` | `#2A1B4D` | `#3B2667` | `#FFF5FF` |
| `pixel_ocean` | Océano | `#4CC9F0` | `#80FFDB` | `#FFD166` | `#04122B` | `#0B2447` | `#19376D` | `#E0F7FF` |
| `pixel_lava` | Lava | `#FF6B1A` | `#FFD23F` | `#FF2E2E` | `#120404` | `#2A0A06` | `#4A1208` | `#FFE8D6` |
| `pixel_sakura` | Sakura | `#FFA7C4` | `#9EE6CF` | `#FFE5A8` | `#1A0F14` | `#2B1820` | `#432634` | `#FFF0F5` |
| `pixel_ice` | Hielo | `#9BE7FF` | `#FFFFFF` | `#7FB5FF` | `#06121C` | `#0E2233` | `#1C3A52` | `#EAF8FF` |
| `pixel_candy` | Golosina | `#FF5CA8` | `#7CF5FF` | `#FFE45C` | `#1E1029` | `#2E1A3D` | `#45285C` | `#FFF5FB` |

## Añadir un tema
1. Normal: un `private val XColorScheme` y su rama en `appColorScheme()` y en `NormalThemes` (`Theme.kt`). Pixel: un `PixelPalette` nuevo en `PixelPalettes.kt` (la clave debe empezar por `pixel_`).
2. Correr `python3 tools/gen_logo.py` solo si cambian los colores del icono (usa el tema por defecto).
3. Actualizar esta tabla y copiarlo a KevMusicPlayer si procede.
