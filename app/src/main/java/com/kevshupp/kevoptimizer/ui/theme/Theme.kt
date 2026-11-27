package com.kevshupp.kevoptimizer.ui.theme

import android.app.Activity
import android.content.Context
import android.content.SharedPreferences
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Density
import androidx.core.view.WindowCompat

// Temas copiados de KevMusicPlayer (ui/theme/Theme.kt). Ver themes.md.
private val CyberpunkPurpuraColorScheme = darkColorScheme(
    primary = Color(0xFFD000FF),
    onPrimary = Color(0xFF1A0033),
    primaryContainer = Color(0xFF4D007A),
    onPrimaryContainer = Color(0xFFF3E5F5),
    secondary = Color(0xFFFF007F),
    onSecondary = Color(0xFF2D0014),
    secondaryContainer = Color(0xFF5A002C),
    onSecondaryContainer = Color(0xFFFFD8E4),
    tertiary = Color(0xFF00F0FF),
    onTertiary = Color(0xFF00363C),
    tertiaryContainer = Color(0xFF004F58),
    onTertiaryContainer = Color(0xFFCBF8FF),
    background = DarkBg,
    onBackground = DarkOnBg,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurface
)

private val PetrolColorScheme = darkColorScheme(
    primary = Color(0xFF00E5FF),
    onPrimary = Color(0xFF00363C),
    primaryContainer = Color(0xFF004F58),
    onPrimaryContainer = Color(0xFFCBF8FF),
    secondary = Color(0xFF80F1FF),
    onSecondary = Color(0xFF00363A),
    background = Color(0xFF040B0E),
    onBackground = Color(0xFFE0ECEF),
    surface = Color(0xFF0A1E24),
    onSurface = Color(0xFFE0ECEF),
    surfaceVariant = Color(0xFF122C34),
    onSurfaceVariant = Color(0xFFE0ECEF)
)

private val ObsidianColorScheme = darkColorScheme(
    primary = Color(0xFFFFFFFF),
    onPrimary = Color(0xFF000000),
    primaryContainer = Color(0xFF1C1C1C),
    onPrimaryContainer = Color(0xFFFFFFFF),
    secondary = Color(0xFFB0B3C6),
    onSecondary = Color(0xFF000000),
    background = Color(0xFF000000),
    onBackground = Color(0xFFFFFFFF),
    surface = Color(0xFF0E0E0E),
    onSurface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFF1C1C1C),
    onSurfaceVariant = Color(0xFFFFFFFF)
)

private val MonochromeColorScheme = lightColorScheme(
    primary = Color(0xFF000000),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFE5E5E5),
    onPrimaryContainer = Color(0xFF000000),
    secondary = Color(0xFF555555),
    onSecondary = Color(0xFFFFFFFF),
    background = Color(0xFFFFFFFF),
    onBackground = Color(0xFF000000),
    surface = Color(0xFFF6F6F6),
    onSurface = Color(0xFF000000),
    surfaceVariant = Color(0xFFEEEEEE),
    onSurfaceVariant = Color(0xFF000000)
)

private val TurquoiseColorScheme = darkColorScheme(
    primary = Color(0xFF00F5D4),
    onPrimary = Color(0xFF003830),
    primaryContainer = Color(0xFF005A4E),
    onPrimaryContainer = Color(0xFFB3FFF5),
    secondary = Color(0xFF8FFFEF),
    onSecondary = Color(0xFF003830),
    background = Color(0xFF020E0C),
    onBackground = Color(0xFFE0F7F4),
    surface = Color(0xFF071F1B),
    onSurface = Color(0xFFE0F7F4),
    surfaceVariant = Color(0xFF0D322C),
    onSurfaceVariant = Color(0xFFE0F7F4)
)

private val DarkColorScheme = darkColorScheme(
    primary = PrimaryDark,
    onPrimary = OnPrimaryDark,
    primaryContainer = PrimaryContainerDark,
    onPrimaryContainer = OnPrimaryContainerDark,
    secondary = SecondaryDark,
    onSecondary = OnSecondaryDark,
    secondaryContainer = SecondaryContainerDark,
    onSecondaryContainer = OnSecondaryContainerDark,
    tertiary = TertiaryDark,
    onTertiary = OnTertiaryDark,
    tertiaryContainer = TertiaryContainerDark,
    onTertiaryContainer = OnTertiaryContainerDark,
    background = DarkBg,
    onBackground = DarkOnBg,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurface
)


/** Tema normal (no Pixel Retro) que se muestra en Ajustes. */
data class AppTheme(val key: String, val name: String)

val NormalThemes = listOf(
    AppTheme("cyberpunk", "Cyberpunk Rosa"),
    AppTheme("cyberpunk_purpura", "Cyberpunk Púrpura"),
    AppTheme("petrol", "Azul Petróleo"),
    AppTheme("turquoise", "Turquesa"),
    AppTheme("obsidian", "Obsidiana AMOLED"),
    AppTheme("monochrome", "Monocromo")
)

const val DEFAULT_THEME = "cyberpunk"

/** Colores de un tema (`settings_prefs/app_theme`), las mismas claves que KevMusicPlayer. */
fun appColorScheme(theme: String): ColorScheme = when (theme) {
    "petrol" -> PetrolColorScheme
    "obsidian" -> ObsidianColorScheme
    "turquoise" -> TurquoiseColorScheme
    "monochrome" -> MonochromeColorScheme
    "cyberpunk_purpura" -> CyberpunkPurpuraColorScheme
    else -> if (isPixelTheme(theme)) pixelPalette(theme).scheme else DarkColorScheme
}

/** Muestra de 4 colores (fondo → acento) para el selector de Ajustes. */
fun themeSwatch(theme: String): List<Color> =
    if (isPixelTheme(theme)) pixelPalette(theme).swatch
    else appColorScheme(theme).let { listOf(it.background, it.surface, it.secondary, it.primary) }

object ThemePrefs {
    private const val FILE = "settings_prefs"
    const val KEY = "app_theme"
    fun prefs(context: Context): SharedPreferences = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
    fun get(context: Context): String = prefs(context).getString(KEY, DEFAULT_THEME) ?: DEFAULT_THEME
    fun set(context: Context, theme: String) = prefs(context).edit().putString(KEY, theme).apply()
}

@Composable
fun KevOptimizerTheme(content: @Composable () -> Unit) {
    val context = LocalContext.current
    val prefs = remember(context) { ThemePrefs.prefs(context) }
    var currentTheme by remember { mutableStateOf(ThemePrefs.get(context)) }
    val listener = remember {
        SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == ThemePrefs.KEY) currentTheme = ThemePrefs.get(context)
        }
    }
    DisposableEffect(prefs) {
        prefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }

    val colorScheme = appColorScheme(currentTheme).withThemedContainers()
    val pixel = isPixelTheme(currentTheme)

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val dark = currentTheme != "monochrome"
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !dark
            controller.isAppearanceLightNavigationBars = !dark
        }
    }
    // Pixelify Sans es más ancha que la fuente del sistema: texto (sp) un 10 % menor para que quepa igual
    val density = LocalDensity.current
    val themedDensity = if (pixel) Density(density.density, density.fontScale * 0.9f) else density
    CompositionLocalProvider(
        LocalDensity provides themedDensity,
        LocalPixelPalette provides (if (pixel) pixelPalette(currentTheme) else null)
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = if (pixel) PixelTypography else Typography(),
            content = content
        )
    }
}

/**
 * Material 3 pone su gris lila en todo lo que usa surfaceContainer* (diálogos, menús, hojas, barras).
 * Se derivan del fondo y la superficie del tema con un toque de su primario (igual que KevMusicPlayer).
 */
private fun ColorScheme.withThemedContainers(): ColorScheme {
    val light = background.luminance() > 0.5f
    fun tone(base: Color, tint: Float, lift: Float): Color {
        val tinted = lerp(base, primary, tint)
        return lerp(tinted, if (light) Color.Black else Color.White, lift)
    }
    return copy(
        surfaceContainerLowest = tone(background, 0.00f, 0.00f),
        surfaceContainerLow = tone(surface, 0.03f, 0.02f),
        surfaceContainer = tone(surface, 0.05f, 0.04f),
        surfaceContainerHigh = tone(surface, 0.07f, 0.06f),
        surfaceContainerHighest = tone(surface, 0.09f, 0.09f),
        surfaceBright = tone(surface, 0.06f, 0.12f),
        surfaceDim = background
    )
}
