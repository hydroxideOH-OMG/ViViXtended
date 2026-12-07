/**
 * vivimusic Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.music.vivi.ui.theme

import android.graphics.Bitmap
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.SaverScope
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.palette.graphics.Palette
import com.materialkolor.PaletteStyle
import com.materialkolor.dynamiccolor.ColorSpec
import com.materialkolor.rememberDynamicColorScheme
import com.materialkolor.score.Score

import androidx.compose.runtime.getValue
import com.music.vivi.constants.AppFont
import com.music.vivi.constants.AppPaletteStyle
import com.music.vivi.constants.SelectedFontKey
import com.music.vivi.constants.ViViXDefaults
import com.music.vivi.utils.rememberPreference

val DefaultThemeColor = Color(0xFFED5564)

val LocalPureBlack = compositionLocalOf { false }
val LocalActiveThemeColor = compositionLocalOf { DefaultThemeColor }

fun AppPaletteStyle.toPaletteStyle(): PaletteStyle = when (this) {
    AppPaletteStyle.TONAL_SPOT -> PaletteStyle.TonalSpot
    AppPaletteStyle.VIBRANT -> PaletteStyle.Vibrant
    AppPaletteStyle.EXPRESSIVE -> PaletteStyle.Expressive
    AppPaletteStyle.RAINBOW -> PaletteStyle.Rainbow
    AppPaletteStyle.CONTENT -> PaletteStyle.Content
    AppPaletteStyle.MONOCHROME -> PaletteStyle.Monochrome
}

@Composable
fun vivimusicTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    pureBlack: Boolean = false,
    themeColor: Color = DefaultThemeColor,
    paletteStyle: AppPaletteStyle = ViViXDefaults.THEME_PALETTE_STYLE,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val selectedFontValue by rememberPreference(SelectedFontKey, ViViXDefaults.DEFAULT_FONT.value)
    val brandFont = rememberSelectedBrandFont(selectedFontValue)

    val typography = remember(brandFont) {
        getTypography(brandFont = brandFont, plainFont = brandFont)
    }


    // Determine if system dynamic colors should be used (Android S+ and default theme color)
    val useSystemDynamicColor = (themeColor == DefaultThemeColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S)

    val selectedKolorStyle = paletteStyle.toPaletteStyle()
    val systemDynamicScheme = if (useSystemDynamicColor) {
        if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else {
        null
    }

    // Select the appropriate color scheme generation method
    val baseColorScheme = if (useSystemDynamicColor) {
        if (selectedKolorStyle == PaletteStyle.TonalSpot) {
            // Standard Material 3 dynamic wallpaper colors when Tonal Spot is active
            systemDynamicScheme!!
        } else {
            rememberDynamicColorScheme(
                seedColor = systemDynamicScheme!!.primary,
                isDark = darkTheme,
                specVersion = ColorSpec.SpecVersion.SPEC_2025,
                style = selectedKolorStyle
            )
        }
    } else {
        // Use materialKolor when a specific seed color is provided
        rememberDynamicColorScheme(
            seedColor = themeColor, // themeColor is guaranteed non-default here
            isDark = darkTheme,
            specVersion = ColorSpec.SpecVersion.SPEC_2025,
            style = if (themeColor.toArgb() == 0xFF000000.toInt()) PaletteStyle.Monochrome else selectedKolorStyle
        )
    }

    val isPureBlack = darkTheme && pureBlack

    // Apply pureBlack modification if needed, similar to original logic
    val colorScheme = remember(baseColorScheme, isPureBlack) {
        if (isPureBlack) {
            baseColorScheme.pureBlack(true)
        } else {
            baseColorScheme
        }
    }

    CompositionLocalProvider(
        LocalPureBlack provides isPureBlack,
        LocalActiveThemeColor provides themeColor,
    ) {
        MaterialExpressiveTheme(
            colorScheme = colorScheme,
            typography = typography, // Use the dynamically configured typography
            motionScheme = MotionScheme.expressive(),
            content = content
        )
    }
}

fun Bitmap.extractThemeColor(): Color {
    val colorsToPopulation = Palette.from(this)
        .maximumColorCount(8)
        .generate()
        .swatches
        .associate { it.rgb to it.population }
    val rankedColors = Score.score(colorsToPopulation)
    return Color(rankedColors.first())
}

fun Bitmap.extractGradientColors(): List<Color> {
    val extractedColors = Palette.from(this)
        .maximumColorCount(64)
        .generate()
        .swatches
        .associate { it.rgb to it.population }

    val orderedColors = Score.score(extractedColors, 2, 0xff4285f4.toInt(), true)
        .sortedByDescending { Color(it).luminance() }

    return if (orderedColors.size >= 2)
        listOf(Color(orderedColors[0]), Color(orderedColors[1]))
    else
        listOf(Color(0xFF595959), Color(0xFF0D0D0D))
}

fun ColorScheme.pureBlack(apply: Boolean) =
    if (apply) copy(
        surface = Color.Black,
        background = Color.Black
    ) else this

val ColorSaver = object : Saver<Color, Int> {
    override fun restore(value: Int): Color = Color(value)
    override fun SaverScope.save(value: Color): Int = value.toArgb()
}
