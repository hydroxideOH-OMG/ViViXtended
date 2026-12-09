/**
 * vivimusic Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.music.vivi.ui.component

import android.graphics.Matrix
import android.graphics.Path as AndroidPath
import android.graphics.RectF
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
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

/**
 * Builds a uniformly scaled, centered [AndroidPath] for a Material 3 Expressive [Morph]
 * rotated by [rotationDegrees] and inset uniformly by [insetPx] inside [size].
 *
 * Because the polygon is scaled uniformly using its unrotated bounding diameter before rotation,
 * both the clipped artwork and any surrounding progress perimeter remain distortion-free and
 * perfectly synchronized at every angle and morph frame.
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
    val maxSpan = maxOf(bounds.width(), bounds.height()).takeIf { it > 0.001f } ?: 1f
    val targetDiameter = (minOf(size.width, size.height) - insetPx * 2f).coerceAtLeast(1f)
    val uniformScale = targetDiameter / maxSpan

    val matrix = Matrix().apply {
        postTranslate(-bounds.centerX(), -bounds.centerY())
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
 * A reusable [Shape] that smoothly morphs a [Morph] pair between two Material 3 Expressive
 * [androidx.graphics.shapes.RoundedPolygon]s scaled uniformly to the composable's exact bounds.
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
}

/**
 * Returns a synchronized [MorphingArtworkState] for album artwork and its progress ring.
 * Cycles continuously through [MaterialShapes.Cookie9Sided], [MaterialShapes.Clover4Leaf],
 * [MaterialShapes.Sunny], and [MaterialShapes.Cookie7Sided] while playing, and holds a crisp
 * [MaterialShapes.Cookie9Sided] outline when paused or Reduced Motion is enabled.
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
            MaterialShapes.Clover4Leaf,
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

    if (reducedMotion || !isPlaying) {
        return remember(morphs) {
            val restingShape = ExpressiveMorphShape(
                morph = morphs[0],
                progress = 0f,
                rotationDegrees = 0f,
            )
            MorphingArtworkState(
                enabled = true,
                morph = morphs[0],
                progress = 0f,
                rotationDegrees = 0f,
                shape = restingShape,
            )
        }
    }

    val transition = rememberInfiniteTransition(label = "mini_player_morph_art")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = morphs.size.toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 10000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "morph_phase",
    )
    val rotation by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 20000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "morph_rotation",
    )

    val index = phase.toInt().coerceIn(0, morphs.lastIndex)
    val localProgress = (phase - index).coerceIn(0f, 1f)
    val activeMorph = morphs[index]
    return MorphingArtworkState(
        enabled = true,
        morph = activeMorph,
        progress = localProgress,
        rotationDegrees = rotation,
        shape = ExpressiveMorphShape(
            morph = activeMorph,
            progress = localProgress,
            rotationDegrees = rotation,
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
