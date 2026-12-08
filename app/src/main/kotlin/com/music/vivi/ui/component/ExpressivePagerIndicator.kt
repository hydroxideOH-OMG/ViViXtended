/**
 * vivimusic Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.music.vivi.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import com.music.vivi.ui.utils.rememberReducedMotion
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * Material 3 Expressive gesture-driven page indicator.
 * Smoothly interpolates dot width, vertical bloom, and color continuously from
 * [PagerState.currentPageOffsetFraction] while swiping, with tap-to-scroll support
 * and automatic Reduced Motion fallback.
 */
@Composable
fun ExpressivePagerIndicator(
    pagerState: PagerState,
    modifier: Modifier = Modifier,
    activeColor: Color = MaterialTheme.colorScheme.primary,
    inactiveColor: Color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.28f),
    inactiveWidth: Dp = 7.dp,
    activeWidth: Dp = 24.dp,
    inactiveHeight: Dp = 6.dp,
    activeHeight: Dp = 7.5.dp,
    spacing: Dp = 6.dp,
) {
    if (pagerState.pageCount <= 1) return

    val reducedMotion = rememberReducedMotion()
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current

    val currentPosition = if (reducedMotion) {
        pagerState.currentPage.toFloat()
    } else {
        (pagerState.currentPage + pagerState.currentPageOffsetFraction)
            .coerceIn(0f, (pagerState.pageCount - 1).coerceAtLeast(0).toFloat())
    }

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(spacing),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(pagerState.pageCount) { index ->
            val distance = abs(currentPosition - index).coerceIn(0f, 1f)
            val progress = 1f - distance
            val dotWidth = lerp(inactiveWidth, activeWidth, progress)
            val dotHeight = lerp(inactiveHeight, activeHeight, progress)
            val dotColor = lerp(inactiveColor, activeColor, progress)
            val interactionSource = remember { MutableInteractionSource() }

            Box(
                modifier = Modifier
                    .clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        onClick = {
                            if (pagerState.currentPage != index) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                scope.launch {
                                    if (reducedMotion) {
                                        pagerState.scrollToPage(index)
                                    } else {
                                        pagerState.animateScrollToPage(index)
                                    }
                                }
                            }
                        }
                    )
                    .padding(vertical = 6.dp),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .width(dotWidth)
                        .height(dotHeight)
                        .clip(CircleShape)
                        .background(dotColor)
                )
            }
        }
    }
}
