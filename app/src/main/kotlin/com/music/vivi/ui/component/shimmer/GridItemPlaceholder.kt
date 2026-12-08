/**
 * vivimusic Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.music.vivi.ui.component.shimmer

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import com.music.vivi.constants.GridItemSize
import com.music.vivi.constants.GridItemsSizeKey
import com.music.vivi.constants.GridThumbnailHeight
import com.music.vivi.constants.SmallGridThumbnailHeight
import com.music.vivi.extensions.toEnum
import com.music.vivi.utils.cachedPreferences

@Composable
fun GridItemPlaceHolder(
    modifier: Modifier = Modifier,
    thumbnailShape: Shape = RoundedCornerShape(16.dp),
    fillMaxWidth: Boolean = false,
) {
    // Read cached grid size synchronously without spawning a DataStore collector per card
    val gridHeight = remember {
        val gridItemSize = cachedPreferences?.get(GridItemsSizeKey).toEnum(GridItemSize.BIG)
        if (gridItemSize == GridItemSize.BIG) GridThumbnailHeight else SmallGridThumbnailHeight
    }

    Column(
        modifier = if (fillMaxWidth) {
            modifier
                .padding(12.dp)
                .fillMaxWidth()
        } else {
            modifier
                .padding(12.dp)
                .width(gridHeight)
        },
    ) {
        Box(
            modifier = (if (fillMaxWidth) {
                Modifier.fillMaxWidth()
            } else {
                Modifier.height(gridHeight)
            })
                .aspectRatio(1f)
                .m3eSkeletonFill(shape = thumbnailShape),
        )

        Spacer(modifier = Modifier.height(8.dp))

        TextPlaceholder(height = 13.dp)
        TextPlaceholder(height = 10.dp, subtle = true)
    }
}
