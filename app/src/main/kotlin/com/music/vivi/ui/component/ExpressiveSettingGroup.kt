/**
 * vivimusic Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.music.vivi.ui.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.music.vivi.R
import com.music.vivi.constants.PureBlackKey
import com.music.vivi.ui.screens.settings.pendingSettingHighlightRes
import com.music.vivi.ui.utils.rememberReducedMotion
import com.music.vivi.utils.listItemShape
import com.music.vivi.utils.rememberPreference
import kotlinx.coroutines.delay

/**
 * Material 3 Expressive segmented settings group with Pure Black OLED awareness,
 * expressive tonal icon containers, spring press feedback, and search highlight pulse.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ExpressiveSettingGroup(
    title: String? = null,
    items: List<Material3SettingsItem>,
    modifier: Modifier = Modifier,
    itemMinHeight: Dp? = null,
) {
    val pureBlack by rememberPreference(PureBlackKey, defaultValue = false)
    val reducedMotion = rememberReducedMotion()
    val haptic = LocalHapticFeedback.current
    val baseContainerColor = if (pureBlack) {
        MaterialTheme.colorScheme.surfaceContainerLow
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        title?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.labelLargeEmphasized,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(start = 16.dp, bottom = 8.dp, top = 12.dp)
            )
        }
        items.forEachIndexed { index, item ->
            val shape = listItemShape(index, items.size)
            val bringIntoViewRequester = remember { BringIntoViewRequester() }
            val isSearchHighlighted = item.searchKey != null && item.searchKey == pendingSettingHighlightRes
            var pulseOn by remember { mutableStateOf(false) }

            LaunchedEffect(isSearchHighlighted) {
                if (isSearchHighlighted) {
                    delay(150)
                    bringIntoViewRequester.bringIntoView()
                    repeat(2) {
                        pulseOn = true
                        delay(300)
                        pulseOn = false
                        delay(200)
                    }
                    if (pendingSettingHighlightRes == item.searchKey) {
                        pendingSettingHighlightRes = null
                    }
                } else {
                    pulseOn = false
                }
            }

            val interactionSource = remember { MutableInteractionSource() }
            val isPressed by interactionSource.collectIsPressedAsState()
            val scale by animateFloatAsState(
                targetValue = if (isPressed && item.enabled && item.onClick != null && !reducedMotion) 0.985f else 1f,
                animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                label = "expressive_setting_scale",
            )
            val containerColor by animateColorAsState(
                targetValue = if (pulseOn) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.78f)
                } else if (item.isHighlighted) {
                    MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
                } else {
                    baseContainerColor
                },
                animationSpec = tween(durationMillis = 200),
                label = "settingSearchHighlight"
            )

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .bringIntoViewRequester(bringIntoViewRequester)
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                    }
                    .animateContentSize(),
                shape = shape,
                color = containerColor,
            ) {
                ListItem(
                    modifier = Modifier
                        .defaultMinSize(minHeight = itemMinHeight ?: 58.dp)
                        .clickable(
                            interactionSource = interactionSource,
                            indication = androidx.compose.material3.ripple(),
                            enabled = item.enabled && item.onClick != null,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                item.onClick?.invoke()
                            }
                        ),
                    leadingContent = item.leadingContent
                        ?: item.icon?.let { icon ->
                            {
                                if (item.tintIcon) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(item.iconShape ?: RoundedCornerShape(13.dp))
                                            .background(
                                                if (!item.enabled) {
                                                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
                                                } else if (item.isHighlighted) {
                                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
                                                } else {
                                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                                }
                                            ),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            painter = icon,
                                            contentDescription = null,
                                            modifier = Modifier.size(21.dp),
                                            tint = if (!item.enabled) {
                                                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                                            } else {
                                                MaterialTheme.colorScheme.onPrimaryContainer
                                            }
                                        )
                                    }
                                } else {
                                    Image(
                                        painter = icon,
                                        contentDescription = null,
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(item.iconShape ?: RoundedCornerShape(12.dp)),
                                        contentScale = ContentScale.Crop
                                    )
                                }
                            }
                        },
                    headlineContent = {
                        ProvideTextStyle(
                            MaterialTheme.typography.titleMedium.copy(
                                color = if (!item.enabled) {
                                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                }
                            )
                        ) {
                            item.title()
                        }
                    },
                    supportingContent = item.description?.let { desc ->
                        {
                            ProvideTextStyle(
                                MaterialTheme.typography.bodyMedium.copy(
                                    color = if (!item.enabled) {
                                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            ) {
                                desc()
                            }
                        }
                    },
                    trailingContent = item.trailingContent?.let { trailing ->
                        {
                            ProvideTextStyle(
                                MaterialTheme.typography.labelLarge.copy(
                                    color = if (!item.enabled) {
                                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            ) {
                                trailing()
                            }
                        }
                    } ?: if (item.isExternalLink && item.onClick != null) {
                        {
                            Icon(
                                painter = painterResource(R.drawable.hyper_link),
                                contentDescription = null,
                                tint = if (!item.enabled) {
                                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                                } else {
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.8f)
                                },
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    } else null,
                    colors = ListItemDefaults.colors(
                        containerColor = Color.Transparent
                    )
                )
            }
        }
    }
}
