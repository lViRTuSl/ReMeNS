package com.virtus.remens.ui

import android.os.Build
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.material3.Typography

object Pal {
    val period = Color(0xFFE5484D)
    val periodSoft = Color(0x55E5484D)
    val spotting = Color(0xFFF59E9E)
    val fertile = Color(0x552B9A8F)
    val ovulation = Color(0xFF2B9A8F)
    val luteal = Color(0xFF7B5EA7)
    val follicular = Color(0xFF3B82F6)
    val warn = Color(0xFFF59F00)
    val red = Color(0xFFC92A2A)
    val ok = Color(0xFF2F9E44)
    val water = Color(0xFF1C7ED6)
}

/** Tema seçeneği: kimlik, ad ve önizleme renkleri. */
data class ThemeOption(val id: String, val nameTr: String, val nameEn: String, val swatch: List<Color>, val dark: Boolean, val scheme: ColorScheme)

private fun light(primary: Long, onPrimary: Long, primaryC: Long, secondary: Long, secondaryC: Long, tertiary: Long, tertiaryC: Long, bg: Long, surfLow: Long, surfHigh: Long) =
    lightColorScheme(
        primary = Color(primary), onPrimary = Color(onPrimary), primaryContainer = Color(primaryC), onPrimaryContainer = Color(0xFF2A0A18),
        secondary = Color(secondary), onSecondary = Color.White, secondaryContainer = Color(secondaryC), onSecondaryContainer = Color(0xFF231A00),
        tertiary = Color(tertiary), onTertiary = Color.White, tertiaryContainer = Color(tertiaryC),
        background = Color(bg), surface = Color(bg), surfaceContainerLowest = Color.White,
        surfaceContainerLow = Color(surfLow), surfaceContainer = Color(surfLow), surfaceContainerHigh = Color(surfHigh), surfaceContainerHighest = Color(surfHigh)
    )

val THEMES = listOf(
    ThemeOption("rose", "Gül", "Rose", listOf(Color(0xFFE91E63), Color(0xFFFF7A59), Color(0xFF8E5BEF)), false,
        light(0xFFD81B60, 0xFFFFFFFF, 0xFFFFD6E4, 0xFFFF7A59, 0xFFFFE0D4, 0xFF8E5BEF, 0xFFEADDFF, 0xFFFFF7FA, 0xFFFFEEF4, 0xFFFFE3ED)),
    ThemeOption("sunset", "Gün batımı", "Sunset", listOf(Color(0xFFFF6D00), Color(0xFFFF4081), Color(0xFFFFC400)), false,
        light(0xFFF4511E, 0xFFFFFFFF, 0xFFFFDBCC, 0xFFEC407A, 0xFFFFD9E4, 0xFFFFA000, 0xFFFFECB3, 0xFFFFF8F3, 0xFFFFEFE5, 0xFFFFE4D6)),
    ThemeOption("ocean", "Okyanus", "Ocean", listOf(Color(0xFF0091EA), Color(0xFF00BFA5), Color(0xFF7C4DFF)), false,
        light(0xFF0277BD, 0xFFFFFFFF, 0xFFCDE8FF, 0xFF00A98F, 0xFFC8F5EC, 0xFF7C4DFF, 0xFFE4DAFF, 0xFFF5FBFF, 0xFFE8F4FD, 0xFFDCEDFA)),
    ThemeOption("lavender", "Lavanta", "Lavender", listOf(Color(0xFF8E24AA), Color(0xFFEC407A), Color(0xFF26C6DA)), false,
        light(0xFF7B1FA2, 0xFFFFFFFF, 0xFFF0D6FF, 0xFFE0407A, 0xFFFFD9E3, 0xFF00ACC1, 0xFFC9F4FA, 0xFFFCF7FF, 0xFFF4EAFB, 0xFFEDDFF7)),
    ThemeOption("night", "Gece (koyu)", "Night (dark)", listOf(Color(0xFF0F1218), Color(0xFF5C7A99), Color(0xFF8FB3C9)), true,
        darkColorScheme(
            primary = Color(0xFF9FC3DD), onPrimary = Color(0xFF0B2233), primaryContainer = Color(0xFF243746), onPrimaryContainer = Color(0xFFD3E6F5),
            secondary = Color(0xFFB4C2CF), secondaryContainer = Color(0xFF2E3742), tertiary = Color(0xFFA9C9B8), tertiaryContainer = Color(0xFF2B3A33),
            background = Color(0xFF0F1218), surface = Color(0xFF0F1218), surfaceContainerLowest = Color(0xFF0B0E13),
            surfaceContainerLow = Color(0xFF161A21), surfaceContainer = Color(0xFF1A1F27), surfaceContainerHigh = Color(0xFF20262F), surfaceContainerHighest = Color(0xFF262D37)
        )),
)

/** Ana ekran kahraman kartı için koyu temalarda daha sakin degrade. */
val LocalHeroColors = staticCompositionLocalOf { listOf(Color(0xFFD81B60), Color(0xFF8E5BEF)) }

@Composable
fun RemensTheme(themeId: String = "rose", content: @Composable () -> Unit) {
    val ctx = LocalContext.current
    val opt = THEMES.firstOrNull { it.id == themeId }
    val scheme = when {
        opt != null -> opt.scheme
        Build.VERSION.SDK_INT >= 31 -> if (androidx.compose.foundation.isSystemInDarkTheme()) dynamicDarkColorScheme(ctx) else dynamicLightColorScheme(ctx)
        else -> THEMES.first().scheme
    }
    val hero = if (opt?.dark == true) listOf(Color(0xFF1E2A36), Color(0xFF2F4456)) else listOf(scheme.primary, scheme.tertiary)
    val shapes = Shapes(
        small = RoundedCornerShape(12.dp), medium = RoundedCornerShape(20.dp), large = RoundedCornerShape(28.dp), extraLarge = RoundedCornerShape(32.dp)
    )
    CompositionLocalProvider(LocalHeroColors provides hero) {
        MaterialTheme(colorScheme = scheme, shapes = shapes, typography = BigType, content = content)
    }
}

/** Uygulama genelinde daha büyük ve dolgun yazı tipi. */
private fun ts(size: Int, weight: FontWeight, line: Int = size + 6, spacing: Double = 0.0) =
    TextStyle(fontSize = size.sp, fontWeight = weight, lineHeight = line.sp, letterSpacing = spacing.sp)

val BigType = Typography(
    displaySmall = ts(38, FontWeight.Bold, 46),
    headlineLarge = ts(34, FontWeight.Bold, 42),
    headlineMedium = ts(30, FontWeight.Bold, 38),
    headlineSmall = ts(26, FontWeight.Bold, 34),
    titleLarge = ts(23, FontWeight.Bold, 30),
    titleMedium = ts(19, FontWeight.SemiBold, 26),
    titleSmall = ts(17, FontWeight.SemiBold, 23),
    bodyLarge = ts(18, FontWeight.Medium, 26),
    bodyMedium = ts(17, FontWeight.Medium, 24),
    bodySmall = ts(15, FontWeight.Normal, 21),
    labelLarge = ts(16, FontWeight.SemiBold, 22),
    labelMedium = ts(14, FontWeight.SemiBold, 20),
    labelSmall = ts(13, FontWeight.Medium, 18)
)
