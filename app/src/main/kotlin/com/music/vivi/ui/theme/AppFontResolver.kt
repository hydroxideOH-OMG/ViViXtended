/**
 * vivimusic Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.music.vivi.ui.theme

import android.content.Context
import android.graphics.Typeface as AndroidTypeface
import android.graphics.fonts.Font as PlatformFont
import android.graphics.fonts.FontFamily as PlatformFontFamily
import android.os.Build
import androidx.annotation.FontRes
import androidx.annotation.RequiresApi
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.Typeface as ComposeTypeface
import androidx.core.content.res.ResourcesCompat
import com.music.vivi.R
import com.music.vivi.constants.AppFont
import com.music.vivi.constants.CustomFontPathKey
import com.music.vivi.constants.SelectedFontKey
import com.music.vivi.utils.dataStore
import com.music.vivi.utils.getAsync
import java.io.File
import java.io.RandomAccessFile
import java.util.concurrent.ConcurrentHashMap

private val VARIABLE_FONT_WEIGHTS = listOf(
    FontWeight.Thin to 100,
    FontWeight.ExtraLight to 200,
    FontWeight.Light to 300,
    FontWeight.Normal to 400,
    FontWeight.Medium to 500,
    FontWeight.SemiBold to 600,
    FontWeight.Bold to 700,
    FontWeight.ExtraBold to 800,
    FontWeight.Black to 900,
)

private val variableFontCache = ConcurrentHashMap<String, Boolean>()

/**
 * Inspects an OpenType/TrueType file header for an `fvar` (Font Variations) table.
 * Returns true if [file] is a variable font (including variable fonts inside a TTC collection).
 */
fun isVariableFontFile(file: File): Boolean {
    if (!file.isFile || file.length() < 12L) return false
    val cacheKey = "${file.absolutePath}:${file.lastModified()}:${file.length()}"
    variableFontCache[cacheKey]?.let { return it }
    val detected = runCatching {
        RandomAccessFile(file, "r").use { raf ->
            val tag = raf.readInt()
            // TrueType Collection ('ttcf' = 0x74746366): inspect the first font offset
            val sfntOffset = if (tag == 0x74746366) {
                raf.seek(8L)
                val numFonts = raf.readInt()
                if (numFonts <= 0) return@use false
                raf.readInt().toLong() and 0xFFFFFFFFL
            } else {
                0L
            }

            if (sfntOffset + 12L > file.length()) return@use false
            raf.seek(sfntOffset + 4L)
            val numTables = raf.readUnsignedShort()
            val tableDirectoryStart = sfntOffset + 12L
            if (tableDirectoryStart + numTables.toLong() * 16L > file.length()) {
                return@use false
            }

            // Scan 16-byte table directory entries for 'fvar' (0x66766172)
            for (i in 0 until numTables) {
                raf.seek(tableDirectoryStart + i.toLong() * 16L)
                val tableTag = raf.readInt()
                if (tableTag == 0x66766172) {
                    return@use true
                }
            }
            false
        }
    }.getOrDefault(false)
    variableFontCache[cacheKey] = detected
    return detected
}

/**
 * Resolves the active Jetpack Compose [FontFamily] for the selected app font preference.
 * Automatically detects and configures variable font weight axes (`wght`) for both bundled
 * variable fonts (Outfit, Plus Jakarta Sans) and user-imported custom variable `.ttf`/`.otf` files.
 */
@OptIn(ExperimentalTextApi::class)
fun resolveAppFontFamily(
    selectedFontValue: String,
    customFontPath: String,
): FontFamily = when (AppFont.fromValue(selectedFontValue)) {
    AppFont.POPPINS -> PoppinsFontFamily
    AppFont.SYSTEM -> FontFamily.Default
    AppFont.OUTFIT -> OutfitFontFamily
    AppFont.PLUS_JAKARTA_SANS -> PlusJakartaSansFontFamily
    AppFont.CUSTOM -> {
        runCatching {
            val file = File(customFontPath)
            if (customFontPath.isNotEmpty() && file.isFile) {
                if (isVariableFontFile(file)) {
                    FontFamily(
                        VARIABLE_FONT_WEIGHTS.map { (fontWeight, axisWeight) ->
                            Font(
                                file = file,
                                weight = fontWeight,
                                variationSettings = FontVariation.Settings(
                                    FontVariation.weight(axisWeight)
                                )
                            )
                        }
                    )
                } else {
                    val typeface = AndroidTypeface.createFromFile(file)
                    FontFamily(ComposeTypeface(typeface))
                }
            } else {
                FontFamily.Default
            }
        }.getOrDefault(FontFamily.Default)
    }
}

/**
 * Resolves the active Android [AndroidTypeface] for native Canvas / Paint rendering
 * (e.g., MetroLyrics glow bloom and lyrics sharing image export), honoring variable
 * font `wght` variation settings for both bundled and custom variable fonts.
 */
fun resolveAppTypeface(
    context: Context,
    selectedFontValue: String,
    customFontPath: String,
    weight: Int = 400,
): AndroidTypeface {
    val clampedWeight = weight.coerceIn(100, 900)
    return when (AppFont.fromValue(selectedFontValue)) {
        AppFont.POPPINS -> {
            val resId = when {
                clampedWeight <= 350 -> R.font.poppins_w300
                clampedWeight <= 450 -> R.font.poppins_w400
                clampedWeight <= 550 -> R.font.poppins_w500
                clampedWeight <= 650 -> R.font.poppins_w600
                else -> R.font.poppins_w700
            }
            runCatching { ResourcesCompat.getFont(context, resId) }
                .getOrNull()
                ?: applyTypefaceWeight(AndroidTypeface.DEFAULT, clampedWeight)
        }

        AppFont.OUTFIT -> resolveVariableResourceTypeface(context, R.font.outfit, clampedWeight)

        AppFont.PLUS_JAKARTA_SANS -> resolveVariableResourceTypeface(
            context,
            R.font.plus_jakarta_sans,
            clampedWeight
        )

        AppFont.CUSTOM -> {
            resolveCustomFileTypeface(customFontPath, clampedWeight)
                ?: applyTypefaceWeight(AndroidTypeface.DEFAULT, clampedWeight)
        }

        AppFont.SYSTEM -> applyTypefaceWeight(AndroidTypeface.DEFAULT, clampedWeight)
    }
}

/**
 * Reads the currently configured app font key and custom font file path from DataStore.
 */
suspend fun readSelectedAppFont(context: Context): Pair<String, String> {
    val selectedFont = context.dataStore.getAsync(SelectedFontKey, AppFont.POPPINS.value)
    val customFontPath = context.dataStore.getAsync(CustomFontPathKey, "")
    return selectedFont to customFontPath
}

private fun resolveCustomFileTypeface(
    customFontPath: String,
    weight: Int,
): AndroidTypeface? {
    if (customFontPath.isEmpty()) return null
    val file = File(customFontPath)
    if (!file.isFile) return null

    if (isVariableFontFile(file)) {
        val variableTypeface = runCatching {
            AndroidTypeface.Builder(file)
                .setFontVariationSettings("'wght' $weight")
                .build()
        }.getOrNull()
        if (variableTypeface != null) return variableTypeface
    }

    val staticBase = runCatching { AndroidTypeface.createFromFile(file) }.getOrNull() ?: return null
    return applyTypefaceWeight(staticBase, weight)
}

private fun resolveVariableResourceTypeface(
    context: Context,
    @FontRes resId: Int,
    weight: Int,
): AndroidTypeface {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        resolveVariableResourceTypefaceApi29(context, resId, weight)?.let { return it }
    }

    val base = runCatching { ResourcesCompat.getFont(context, resId) }.getOrNull()
        ?: AndroidTypeface.DEFAULT
    return applyTypefaceWeight(base, weight)
}

@RequiresApi(Build.VERSION_CODES.Q)
private fun resolveVariableResourceTypefaceApi29(
    context: Context,
    @FontRes resId: Int,
    weight: Int,
): AndroidTypeface? = runCatching {
    val font = PlatformFont.Builder(context.resources, resId)
        .setFontVariationSettings("'wght' $weight")
        .build()
    val family = PlatformFontFamily.Builder(font).build()
    AndroidTypeface.CustomFallbackBuilder(family).build()
}.getOrNull()

private fun applyTypefaceWeight(base: AndroidTypeface, weight: Int): AndroidTypeface {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        AndroidTypeface.create(base, weight, false)
    } else {
        val style = if (weight >= 600) AndroidTypeface.BOLD else AndroidTypeface.NORMAL
        AndroidTypeface.create(base, style)
    }
}
