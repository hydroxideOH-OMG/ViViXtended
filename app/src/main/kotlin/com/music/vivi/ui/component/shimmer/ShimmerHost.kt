/**
 * vivimusic Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.music.vivi.ui.component.shimmer

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.State
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import com.music.vivi.ui.utils.rememberReducedMotion
import com.valentinilk.shimmer.defaultShimmerTheme

/**
 * Shared progress state (0f..1f) driven by a single lightweight infinite transition
 * inside [ShimmerHost]. Avoids offscreen BlendMode.DstIn hardware buffer allocations
 * and keeps all child skeleton blocks smoothly synchronized.
 */
internal val LocalSkeletonWaveProgress = compositionLocalOf<State<Float>?> { null }

@Composable
fun ShimmerHost(
    modifier: Modifier = Modifier,
    horizontalAlignment: Alignment.Horizontal = Alignment.Start,
    verticalArrangement: Arrangement.Vertical = Arrangement.Top,
    content: @Composable ColumnScope.() -> Unit,
) {
    val reducedMotion = rememberReducedMotion()
    val waveProgress: State<Float> = if (reducedMotion) {
        rememberUpdatedState(0.5f)
    } else {
        val transition = rememberInfiniteTransition(label = "m3e_skeleton_wave")
        transition.animateFloat(
            initialValue = -0.35f,
            targetValue = 1.35f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = 1250,
                    easing = FastOutSlowInEasing,
                    delayMillis = 120,
                ),
                repeatMode = RepeatMode.Restart,
            ),
            label = "skeleton_wave_offset",
        )
    }

    CompositionLocalProvider(LocalSkeletonWaveProgress provides waveProgress) {
        Column(
            horizontalAlignment = horizontalAlignment,
            verticalArrangement = verticalArrangement,
            modifier = modifier,
            content = content,
        )
    }
}

/**
 * Draws a lightweight Material 3 Expressive diagonal tonal wave directly onto the
 * composable's draw phase (zero recomposition per frame, zero offscreen BlendMode layers).
 */
@Composable
fun Modifier.m3eSkeletonFill(
    shape: Shape,
    subtle: Boolean = false,
): Modifier {
    val colorScheme = MaterialTheme.colorScheme
    val reducedMotion = rememberReducedMotion()
    val hostProgress = LocalSkeletonWaveProgress.current

    // If used outside ShimmerHost, still animate cleanly with a local fallback unless reduced motion
    val fallbackProgress: State<Float>? = if (hostProgress == null && !reducedMotion) {
        val transition = rememberInfiniteTransition(label = "m3e_skeleton_local")
        transition.animateFloat(
            initialValue = -0.35f,
            targetValue = 1.35f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = 1250,
                    easing = FastOutSlowInEasing,
                    delayMillis = 120,
                ),
                repeatMode = RepeatMode.Restart,
            ),
            label = "skeleton_local_offset",
        )
    } else {
        null
    }

    val progressState = hostProgress ?: fallbackProgress
    val baseColor = remember(colorScheme, subtle) {
        if (subtle) {
            colorScheme.surfaceContainerHigh.copy(alpha = 0.65f)
        } else {
            colorScheme.surfaceContainerHigh
        }
    }
    val highlightColor = remember(colorScheme, subtle) {
        if (subtle) {
            colorScheme.surfaceContainerHighest.copy(alpha = 0.85f)
        } else {
            colorScheme.surfaceContainerHighest
        }
    }

    return this.drawBehind {
        val outline = shape.createOutline(size, layoutDirection, this)
        if (reducedMotion || progressState == null || size.width <= 0f) {
            drawOutline(outline = outline, color = baseColor)
        } else {
            val p = progressState.value
            val span = (size.width + size.height).coerceAtLeast(180f)
            val center = p * span
            val band = span * 0.42f
            val brush = Brush.linearGradient(
                colors = listOf(baseColor, highlightColor, baseColor),
                start = Offset(center - band, (center - band) * 0.35f),
                end = Offset(center + band, (center + band) * 0.35f),
            )
            drawOutline(outline = outline, brush = brush)
        }
    }
}

val ShimmerTheme =
    defaultShimmerTheme.copy(
        animationSpec =
        infiniteRepeatable(
            animation =
            tween(
                durationMillis = 1250,
                easing = FastOutSlowInEasing,
                delayMillis = 120,
            ),
            repeatMode = RepeatMode.Restart,
        ),
        shaderColors =
        listOf(
            Color.Unspecified.copy(alpha = 0.18f),
            Color.Unspecified.copy(alpha = 0.36f),
            Color.Unspecified.copy(alpha = 0.18f),
        ),
    )
