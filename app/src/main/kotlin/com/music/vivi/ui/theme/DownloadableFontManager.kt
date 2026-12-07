/**
 * vivimusic Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.music.vivi.ui.theme

import android.content.Context
import android.graphics.Typeface as AndroidTypeface
import androidx.compose.ui.text.font.FontFamily
import com.music.vivi.constants.AppFont
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.concurrent.TimeUnit

internal data class DownloadableFontFileSpec(
    val fileName: String,
    val url: String,
    val weightSlot: Int? = null,
)

internal data class DownloadableFontSpec(
    val font: AppFont,
    val dirName: String,
    val files: List<DownloadableFontFileSpec>,
)

/**
 * Downloads, validates, caches, and deletes optional app fonts that are not pre-packed
 * inside the APK (`Poppins`, `Outfit`, and `Plus Jakarta Sans`).
 */
object DownloadableFontManager {
    private val _revision = MutableStateFlow(0)
    val revision: StateFlow<Int> = _revision.asStateFlow()

    private val downloadMutex = Mutex()

    private val client by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .callTimeout(60, TimeUnit.SECONDS)
            .build()
    }

    internal val specs: Map<AppFont, DownloadableFontSpec> = mapOf(
        AppFont.POPPINS to DownloadableFontSpec(
            font = AppFont.POPPINS,
            dirName = "poppins",
            files = listOf(
                DownloadableFontFileSpec(
                    fileName = "Poppins-Regular.ttf",
                    url = "https://raw.githubusercontent.com/google/fonts/main/ofl/poppins/Poppins-Regular.ttf",
                    weightSlot = null,
                ),
                DownloadableFontFileSpec(
                    fileName = "Poppins-Light.ttf",
                    url = "https://raw.githubusercontent.com/google/fonts/main/ofl/poppins/Poppins-Light.ttf",
                    weightSlot = 300,
                ),
                DownloadableFontFileSpec(
                    fileName = "Poppins-Medium.ttf",
                    url = "https://raw.githubusercontent.com/google/fonts/main/ofl/poppins/Poppins-Medium.ttf",
                    weightSlot = 500,
                ),
                DownloadableFontFileSpec(
                    fileName = "Poppins-SemiBold.ttf",
                    url = "https://raw.githubusercontent.com/google/fonts/main/ofl/poppins/Poppins-SemiBold.ttf",
                    weightSlot = 600,
                ),
                DownloadableFontFileSpec(
                    fileName = "Poppins-Bold.ttf",
                    url = "https://raw.githubusercontent.com/google/fonts/main/ofl/poppins/Poppins-Bold.ttf",
                    weightSlot = 700,
                ),
            ),
        ),
        AppFont.OUTFIT to DownloadableFontSpec(
            font = AppFont.OUTFIT,
            dirName = "outfit",
            files = listOf(
                DownloadableFontFileSpec(
                    fileName = "Outfit-Variable.ttf",
                    url = "https://raw.githubusercontent.com/google/fonts/main/ofl/outfit/Outfit%5Bwght%5D.ttf",
                ),
            ),
        ),
        AppFont.PLUS_JAKARTA_SANS to DownloadableFontSpec(
            font = AppFont.PLUS_JAKARTA_SANS,
            dirName = "plus_jakarta_sans",
            files = listOf(
                DownloadableFontFileSpec(
                    fileName = "PlusJakartaSans-Variable.ttf",
                    url = "https://raw.githubusercontent.com/google/fonts/main/ofl/plusjakartasans/PlusJakartaSans%5Bwght%5D.ttf",
                ),
            ),
        ),
    )

    fun isDownloadable(font: AppFont): Boolean = specs.containsKey(font)

    private fun fontDirectory(context: Context, spec: DownloadableFontSpec): File =
        File(File(context.filesDir, "downloaded_fonts"), spec.dirName)

    fun isFontDownloaded(context: Context, font: AppFont): Boolean {
        val spec = specs[font] ?: return false
        val dir = fontDirectory(context, spec)
        if (!dir.isDirectory) return false
        return spec.files.all { fileSpec ->
            val target = File(dir, fileSpec.fileName)
            target.isFile && target.length() > 0L
        }
    }

    fun loadDownloadedFontFamily(
        context: Context,
        font: AppFont,
        fallback: FontFamily = GoogleSansFlexFontFamily,
    ): FontFamily {
        val spec = specs[font] ?: return fallback
        if (!isFontDownloaded(context, font)) return fallback
        val dir = fontDirectory(context, spec)
        val primarySpec = spec.files.firstOrNull { it.weightSlot == null } ?: spec.files.first()
        val primaryPath = File(dir, primarySpec.fileName).absolutePath
        val extraWeightPaths = spec.files
            .mapNotNull { fileSpec ->
                val weight = fileSpec.weightSlot ?: return@mapNotNull null
                weight to File(dir, fileSpec.fileName).absolutePath
            }
            .toMap()
        val loaded = loadCustomFontFamily(primaryPath = primaryPath, extraWeightPaths = extraWeightPaths)
        return if (loaded === FontFamily.Default) fallback else loaded
    }

    suspend fun downloadFont(context: Context, font: AppFont): Result<Unit> = withContext(Dispatchers.IO) {
        val spec = specs[font]
            ?: return@withContext Result.failure(IllegalArgumentException("Font $font is not downloadable"))

        downloadMutex.withLock {
            val destDir = fontDirectory(context, spec).apply { mkdirs() }
            val tempFiles = ArrayList<Pair<File, File>>(spec.files.size)
            try {
                for (fileSpec in spec.files) {
                    val tempFile = File(destDir, "${fileSpec.fileName}.tmp.${System.nanoTime()}")
                    val finalFile = File(destDir, fileSpec.fileName)
                    tempFiles.add(tempFile to finalFile)

                    val request = Request.Builder().url(fileSpec.url).build()
                    client.newCall(request).execute().use { response ->
                        if (!response.isSuccessful) {
                            throw IOException("HTTP ${response.code} downloading ${fileSpec.fileName}")
                        }
                        val body = response.body ?: throw IOException("Empty response for ${fileSpec.fileName}")
                        body.byteStream().use { input ->
                            FileOutputStream(tempFile).use { output ->
                                input.copyTo(output)
                            }
                        }
                    }

                    val metadata = inspectFontFile(tempFile)
                    val typeface = metadata?.let { runCatching { AndroidTypeface.Builder(tempFile).build() }.getOrNull() }
                    if (metadata == null || typeface == null) {
                        throw IOException("Invalid font binary received for ${fileSpec.fileName}")
                    }
                }

                for ((tempFile, finalFile) in tempFiles) {
                    if (finalFile.exists()) finalFile.delete()
                    if (!tempFile.renameTo(finalFile)) {
                        tempFile.copyTo(finalFile, overwrite = true)
                        tempFile.delete()
                    }
                }
                _revision.value += 1
                Result.success(Unit)
            } catch (e: Exception) {
                for ((tempFile, _) in tempFiles) {
                    runCatching { tempFile.delete() }
                }
                Result.failure(e)
            }
        }
    }

    suspend fun deleteDownloadedFont(context: Context, font: AppFont): Unit = withContext(Dispatchers.IO) {
        val spec = specs[font] ?: return@withContext
        downloadMutex.withLock {
            runCatching { fontDirectory(context, spec).deleteRecursively() }
            _revision.value += 1
        }
    }
}
