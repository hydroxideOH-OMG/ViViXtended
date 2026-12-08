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
 * A reusable [Shape] that smoothly morphs a [Morph] pair between two Material 3 Expressive
 * [androidx.graphics.shapes.RoundedPolygon]s scaled cleanly to the composable's exact bounds.
 */
class ExpressiveMorphShape(
    private val morph: Morph,
    private val progress: Float,
    private val rotationDegrees: Float = 0f,
) : Shape {
    private val androidPath = AndroidPath()
    private val matrix = Matrix()
    private val bounds = RectF()

    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Outline {
        androidPath.reset()
        morph.toPath(progress = progress.coerceIn(0f, 1f), path = androidPath)
        androidPath.computeBounds(bounds, true)
        val pathWidth = bounds.width().takeIf { it > 0.001f } ?: 1f
        val pathHeight = bounds.height().takeIf { it > 0.001f } ?: 1f
        matrix.reset()
        matrix.postTranslate(-bounds.centerX(), -bounds.centerY())
        if (rotationDegrees != 0f) {
            matrix.postRotate(rotationDegrees)
        }
        matrix.postScale(size.width / pathWidth, size.height / pathHeight)
        matrix.postTranslate(size.width * 0.5f, size.height * 0.5f)
        androidPath.transform(matrix)
        return Outline.Generic(androidPath.asComposePath())
    }
}

/**
 * Returns a smoothly morphing Material 3 Expressive shape for album artwork when [enabled] is true.
 * Morphs through [MaterialShapes.Clover4Leaf], [MaterialShapes.Cookie7Sided],
 * [MaterialShapes.Cookie9Sided], and [MaterialShapes.Sunny] while [isPlaying] is active,
 * pausing smoothly when playback pauses or Reduced Motion is enabled.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun rememberMorphingArtworkShape(
    enabled: Boolean,
    isPlaying: Boolean,
    fallbackShape: Shape = RoundedCornerShape(12.dp),
): Shape {
    if (!enabled) return fallbackShape

    val reducedMotion = rememberReducedMotion()
    val morphs = remember {
        val polygons = listOf(
            MaterialShapes.Clover4Leaf,
            MaterialShapes.Cookie7Sided,
            MaterialShapes.Cookie9Sided,
            MaterialShapes.Sunny,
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
            ExpressiveMorphShape(morph = morphs[0], progress = 0.5f)
        }
    }

    val transition = rememberInfiniteTransition(label = "mini_player_morph_art")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = morphs.size.toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "morph_phase",
    )
    val rotation by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 26000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "morph_rotation",
    )

    val index = phase.toInt().coerceIn(0, morphs.lastIndex)
    val localProgress = (phase - index).coerceIn(0f, 1f)
    return ExpressiveMorphShape(
        morph = morphs[index],
        progress = localProgress,
        rotationDegrees = rotation,
    )
}
