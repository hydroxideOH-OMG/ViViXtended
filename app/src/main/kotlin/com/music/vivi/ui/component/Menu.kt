/**
 * vivimusic Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.music.vivi.ui.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.snap
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardColors
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.music.vivi.ui.theme.LocalPureBlack
import com.music.vivi.ui.utils.rememberReducedMotion

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun Material3MenuGroup(
    items: List<Material3MenuItemData>,
    expressive: Boolean = true
) {
    if (items.isEmpty()) return
    val isPureBlack = LocalPureBlack.current
    val reducedMotion = rememberReducedMotion()
    val motionScheme = MaterialTheme.motionScheme

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        items.forEachIndexed { index, item ->
            val outerRadius = if (expressive) 20.dp else 22.dp
            val innerRadius = 6.dp
            val shape = when {
                items.size == 1 -> RoundedCornerShape(outerRadius)
                index == 0 -> RoundedCornerShape(
                    topStart = outerRadius,
                    topEnd = outerRadius,
                    bottomStart = innerRadius,
                    bottomEnd = innerRadius
                )
                index == items.lastIndex -> RoundedCornerShape(
                    topStart = innerRadius,
                    topEnd = innerRadius,
                    bottomStart = outerRadius,
                    bottomEnd = outerRadius
                )
                else -> RoundedCornerShape(innerRadius)
            }

            val resolvedColors = if (item.cardColors != null) {
                item.cardColors
            } else {
                val targetContainer = when {
                    item.isHighlighted -> MaterialTheme.colorScheme.primaryContainer
                    item.isSelected -> MaterialTheme.colorScheme.secondaryContainer
                    isPureBlack -> MaterialTheme.colorScheme.surfaceContainerLow
                    else -> MaterialTheme.colorScheme.surfaceContainer
                }
                val targetContent = when {
                    item.isHighlighted -> MaterialTheme.colorScheme.onPrimaryContainer
                    item.isSelected -> MaterialTheme.colorScheme.onSecondaryContainer
                    else -> MaterialTheme.colorScheme.onSurface
                }
                val colorSpec: FiniteAnimationSpec<Color> =
                    if (reducedMotion) snap() else motionScheme.fastEffectsSpec()
                val containerColor by animateColorAsState(
                    targetValue = targetContainer,
                    animationSpec = colorSpec,
                    label = "menuRowContainer"
                )
                val contentColor by animateColorAsState(
                    targetValue = targetContent,
                    animationSpec = colorSpec,
                    label = "menuRowContent"
                )
                CardDefaults.cardColors(
                    containerColor = containerColor,
                    contentColor = contentColor
                )
            }

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .animateContentSize(
                        animationSpec = if (reducedMotion) snap() else motionScheme.defaultSpatialSpec()
                    ),
                shape = shape,
                colors = resolvedColors,
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                ExpressiveMenuItemRow(item = item)
            }
        }
    }
}

/**
 * Expressive segmented list item with unboxed M3 leading icon, haptic feedback, and row-level active emphasis.
 */
@Composable
private fun ExpressiveMenuItemRow(
    item: Material3MenuItemData
) {
    val haptic = LocalHapticFeedback.current
    val isEmphasized = item.isSelected || item.isHighlighted || item.cardColors != null
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                enabled = item.onClick != null,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    item.onClick?.invoke()
                }
            )
            .heightIn(min = 56.dp)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        item.icon?.let { icon ->
            CompositionLocalProvider(
                LocalContentColor provides (
                    if (isEmphasized) LocalContentColor.current
                    else MaterialTheme.colorScheme.onSurfaceVariant
                    )
            ) {
                Box(
                    modifier = Modifier.size(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    icon()
                }
            }
            Spacer(modifier = Modifier.width(16.dp))
        }

        Column(
            modifier = Modifier.weight(1f)
        ) {
            ProvideTextStyle(
                MaterialTheme.typography.bodyLarge.copy(
                    fontWeight = if (isEmphasized) FontWeight.SemiBold else FontWeight.Medium
                )
            ) {
                item.title()
            }

            item.description?.let { desc ->
                Spacer(modifier = Modifier.height(2.dp))
                ProvideTextStyle(
                    MaterialTheme.typography.bodyMedium.copy(
                        color = if (isEmphasized) {
                            LocalContentColor.current.copy(alpha = 0.80f)
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                ) {
                    desc()
                }
            }
        }

        item.trailingContent?.let { trailing ->
            Spacer(modifier = Modifier.width(10.dp))
            trailing()
        }
    }
}

data class Material3MenuItemData(
    val icon: (@Composable () -> Unit)? = null,
    val title: @Composable () -> Unit,
    val description: (@Composable () -> Unit)? = null,
    val onClick: (() -> Unit)? = null,
    val cardColors: CardColors? = null,
    val trailingContent: (@Composable () -> Unit)? = null,
    val isSelected: Boolean = false,
    val isHighlighted: Boolean = false,
)


