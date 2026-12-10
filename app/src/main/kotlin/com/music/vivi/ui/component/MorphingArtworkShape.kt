/**
 * vivimusic Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.music.vivi.ui.component

import android.graphics.Matrix
import android.graphics.Path as AndroidPath
import android.graphics.PathMeasure
import android.graphics.RectF
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.Morph
import androidx.graphics.shapes.toPath
import com.music.vivi.ui.utils.rememberReducedMotion
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot

/**
 * Builds a radially normalized, centered [AndroidPath] for a Material 3 Expressive [Morph]
 * rotated by [rotationDegrees] and inset uniformly by [insetPx] inside [size].
 *
 * Normalizing by the true maximum Euclidean radius from the shape center guarantees that
 * the morphed contour never clips against the composable bounds at any rotation angle and
 * keeps the artwork and surrounding progress perimeter strictly concentric with a stable gap.
 */
fun buildExpressiveMorphAndroidPath(
    morph: Morph,
    progress: Float,
    rotationDegrees: Float,
    size: Size,
    insetPx: Float = 0f,
): AndroidPath {
    val path = AndroidPath()
    morph.toPath(progress = progress.coerceIn(0f, 1f), path = path)

    val bounds = RectF()
    path.computeBounds(bounds, true)
    val cx = bounds.centerX()
    val cy = bounds.centerY()

    var maxRadius = 0f
    val measure = PathMeasure(path, true)
    val totalLength = measure.length
    if (totalLength > 0.001f) {
        val pos = FloatArray(2)
        val samples = 48
        for (i in 0 until samples) {
            if (measure.getPosTan(totalLength * i / samples, pos, null)) {
                val r = hypot(pos[0] - cx, pos[1] - cy)
                if (r > maxRadius) maxRadius = r
            }
        }
    }
    if (maxRadius <= 0.001f) {
        maxRadius = (maxOf(bounds.width(), bounds.height()) * 0.5f).takeIf { it > 0.001f } ?: 0.5f
    }

    val targetRadius = (minOf(size.width, size.height) * 0.5f - insetPx).coerceAtLeast(1f)
    val uniformScale = targetRadius / maxRadius

    val matrix = Matrix().apply {
        postTranslate(-cx, -cy)
        postScale(uniformScale, uniformScale)
        if (rotationDegrees != 0f) {
            postRotate(rotationDegrees)
        }
        postTranslate(size.width * 0.5f, size.height * 0.5f)
    }
    path.transform(matrix)
    return path
}

/**
 * Extracts a clockwise progress segment from a closed [perimeterPath] that is always anchored
 * at 12 o'clock (top-center relative to [center]), regardless of how the underlying [Morph]
 * aligns its starting vertex or how far the shape has rotated.
 */
fun buildTopAnchoredProgressSegment(
    perimeterPath: AndroidPath,
    center: Offset,
    progress: Float,
): AndroidPath? {
    val clamped = progress.coerceIn(0f, 1f)
    if (clamped <= 0.001f) return null
    if (clamped >= 0.999f) return perimeterPath

    val measure = PathMeasure(perimeterPath, true)
    val totalLength = measure.length
    if (totalLength <= 0.001f) return null

    fun wrapDist(d: Float): Float {
        val mod = d % totalLength
        return if (mod < 0f) mod + totalLength else mod
    }

    val pos = FloatArray(2)
    val tan = FloatArray(2)

    fun angleErrorAt(distance: Float): Float {
        if (!measure.getPosTan(wrapDist(distance), pos, null)) return Float.MAX_VALUE
        val angle = atan2((pos[1] - center.y).toDouble(), (pos[0] - center.x).toDouble())
        var diff = angle - (-PI / 2.0)
        while (diff > PI) diff -= 2.0 * PI
        while (diff < -PI) diff += 2.0 * PI
        return abs(diff).toFloat()
    }

    // Coarse scan + local refinement to lock onto exact 12 o'clock
    val coarseSamples = 72
    var bestDist = 0f
    var bestErr = Float.MAX_VALUE
    for (i in 0 until coarseSamples) {
        val d = totalLength * i / coarseSamples
        val err = angleErrorAt(d)
        if (err < bestErr) {
            bestErr = err
            bestDist = d
        }
    }

    var step = totalLength / coarseSamples
    repeat(8) {
        val left = bestDist - step
        val leftErr = angleErrorAt(left)
        if (leftErr < bestErr) {
            bestErr = leftErr
            bestDist = wrapDist(left)
        }
        val right = bestDist + step
        val rightErr = angleErrorAt(right)
        if (rightErr < bestErr) {
            bestErr = rightErr
            bestDist = wrapDist(right)
        }
        step *= 0.5f
    }

    val startDist = wrapDist(bestDist)
    val segLength = totalLength * clamped
    val isClockwise = measure.getPosTan(startDist, pos, tan) && tan[0] >= 0f

    val activePath = AndroidPath()
    if (isClockwise) {
        val endDist = startDist + segLength
        if (endDist <= totalLength) {
            measure.getSegment(startDist, endDist, activePath, true)
        } else {
            measure.getSegment(startDist, totalLength, activePath, true)
            measure.getSegment(0f, endDist - totalLength, activePath, false)
        }
    } else {
        val endDist = startDist - segLength
        if (endDist >= 0f) {
            measure.getSegment(endDist, startDist, activePath, true)
        } else {
            measure.getSegment(totalLength + endDist, totalLength, activePath, true)
            measure.getSegment(0f, startDist, activePath, false)
        }
    }
    return activePath
}

/**
 * A reusable [Shape] that smoothly morphs a [Morph] pair between two Material 3 Expressive
 * [androidx.graphics.shapes.RoundedPolygon]s scaled radially to the composable's exact bounds.
 */
data class ExpressiveMorphShape(
    val morph: Morph,
    val progress: Float,
    val rotationDegrees: Float = 0f,
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Outline {
        val path = buildExpressiveMorphAndroidPath(
            morph = morph,
            progress = progress,
            rotationDegrees = rotationDegrees,
            size = size,
            insetPx = 0f,
        )
        return Outline.Generic(path.asComposePath())
    }
}

/**
 * Snapshot of the active morphing geometry shared by both the artwork clip mask and the
 * surrounding morphed progress perimeter stroke.
 */
@Immutable
data class MorphingArtworkState(
    val enabled: Boolean,
    val morph: Morph?,
    val progress: Float,
    val rotationDegrees: Float,
    val shape: Shape,
) {
    fun buildPerimeterPath(size: Size, insetPx: Float = 0f): AndroidPath? {
        val activeMorph = morph ?: return null
        return buildExpressiveMorphAndroidPath(
            morph = activeMorph,
            progress = progress,
            rotationDegrees = rotationDegrees,
            size = size,
            insetPx = insetPx,
        )
    }

    fun buildProgressSegment(size: Size, insetPx: Float, progressFraction: Float): AndroidPath? {
        val perimeter = buildPerimeterPath(size = size, insetPx = insetPx) ?: return null
        return buildTopAnchoredProgressSegment(
            perimeterPath = perimeter,
            center = Offset(size.width * 0.5f, size.height * 0.5f),
            progress = progressFraction,
        )
    }
}

/**
 * Returns a synchronized [MorphingArtworkState] for album artwork and its progress ring.
 * Smoothly dwells on and morphs through [MaterialShapes.Cookie9Sided], [MaterialShapes.Cookie6Sided],
 * [MaterialShapes.Sunny], and [MaterialShapes.Cookie7Sided] while playing, and pauses smoothly
 * in-place without snapping when playback pauses.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun rememberMorphingArtworkState(
    enabled: Boolean,
    isPlaying: Boolean,
    fallbackShape: Shape = RoundedCornerShape(12.dp),
): MorphingArtworkState {
    if (!enabled) {
        return MorphingArtworkState(
            enabled = false,
            morph = null,
            progress = 0f,
            rotationDegrees = 0f,
            shape = fallbackShape,
        )
    }

    val reducedMotion = rememberReducedMotion()
    val morphs = remember {
        val polygons = listOf(
            MaterialShapes.Cookie9Sided,
            MaterialShapes.Cookie6Sided,
            MaterialShapes.Sunny,
            MaterialShapes.Cookie7Sided,
        )
        List(polygons.size) { index ->
            Morph(
                start = polygons[index],
                end = polygons[(index + 1) % polygons.size],
            )
        }
    }

    var phase by remember { mutableFloatStateOf(0f) }
    var rotation by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(enabled, isPlaying, reducedMotion, morphs) {
        if (!enabled || !isPlaying || reducedMotion) return@LaunchedEffect
        var lastFrameNanos = 0L
        val morphCount = morphs.size.toFloat()
        while (true) {
            withFrameNanos { frameNanos ->
                if (lastFrameNanos != 0L) {
                    val dtSeconds = ((frameNanos - lastFrameNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    phase = (phase + dtSeconds / 3.2f) % morphCount
                    rotation = (rotation + dtSeconds * 16f) % 360f
                }
                lastFrameNanos = frameNanos
            }
        }
    }

    val index = phase.toInt().coerceIn(0, morphs.lastIndex)
    val rawLocal = (phase - index).coerceIn(0f, 1f)
    // Dwell briefly on each expressive shape, then ease smoothly into the next shape
    val holdFraction = 0.36f
    val easedLocal = if (rawLocal <= holdFraction) {
        0f
    } else {
        val t = ((rawLocal - holdFraction) / (1f - holdFraction)).coerceIn(0f, 1f)
        t * t * (3f - 2f * t)
    }

    val activeMorph = morphs[index]
    val effectiveRotation = if (reducedMotion) 0f else rotation
    val effectiveProgress = if (reducedMotion) 0f else easedLocal

    return MorphingArtworkState(
        enabled = true,
        morph = activeMorph,
        progress = effectiveProgress,
        rotationDegrees = effectiveRotation,
        shape = ExpressiveMorphShape(
            morph = activeMorph,
            progress = effectiveProgress,
            rotationDegrees = effectiveRotation,
        ),
    )
}

/**
 * Convenience wrapper returning only the morphed [Shape] for composables that do not render
 * a surrounding morphed progress perimeter.
 */
@Composable
fun rememberMorphingArtworkShape(
    enabled: Boolean,
    isPlaying: Boolean,
    fallbackShape: Shape = RoundedCornerShape(12.dp),
): Shape = rememberMorphingArtworkState(
    enabled = enabled,
    isPlaying = isPlaying,
    fallbackShape = fallbackShape,
).shape
