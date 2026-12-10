/**
 * vivimusic Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 * 
 * Performance optimized MiniPlayer - prevents unnecessary recomposition
 */

package com.music.vivi.ui.player

import android.content.res.Configuration
import android.os.Build
import androidx.core.net.toUri
import com.music.vivi.ui.player.backdrop.PlayerBlurBackdrop
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.tween
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableLongState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.Player
import androidx.palette.graphics.Palette
import coil3.compose.AsyncImage
import coil3.imageLoader
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.toBitmap
import com.music.vivi.LocalDatabase
import com.music.vivi.LocalListenTogetherManager
import com.music.vivi.LocalNavHazeState
import com.music.vivi.LocalPlayerConnection
import com.music.vivi.R
import com.music.vivi.constants.CropAlbumArtKey
import com.music.vivi.constants.ViViXDefaults
import com.music.vivi.constants.DarkModeKey
import com.music.vivi.constants.FrostedMiniPlayerKey
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.HazeColorEffect
import dev.chrisbanes.haze.blur.hazeBlur
import com.music.vivi.constants.DefaultMiniPlayerButtonOrder
import com.music.vivi.constants.MiniPlayerActionButton
import com.music.vivi.constants.MiniPlayerBackgroundStyleKey
import com.music.vivi.constants.MiniPlayerButtonOrderKey
import com.music.vivi.constants.MiniPlayerHeight
import com.music.vivi.constants.MiniPlayerMorphingArtworkKey
import com.music.vivi.constants.MiniPlayerShowAddToPlaylistKey
import com.music.vivi.constants.MiniPlayerShowCastKey
import com.music.vivi.constants.MiniPlayerShowFavoriteKey
import com.music.vivi.constants.MiniPlayerShowNextKey
import com.music.vivi.constants.MiniPlayerShowOutputKey
import com.music.vivi.constants.MiniPlayerShowPlayPauseKey
import com.music.vivi.constants.MiniPlayerShowPreviousKey
import com.music.vivi.constants.PlayerBackgroundStyle
import com.music.vivi.constants.PureBlackMiniPlayerKey
import com.music.vivi.constants.SwipeSensitivityKey
import com.music.vivi.constants.SwipeThumbnailKey
import com.music.vivi.constants.ThumbnailCornerRadius
import com.music.vivi.constants.UseAppleMiniPlayerKey
import com.music.vivi.constants.UseNewMiniPlayerDesignKey
import com.music.vivi.constants.parseMiniPlayerButtonOrder
import com.music.vivi.db.entities.ArtistEntity
import com.music.vivi.listentogether.ListenTogetherManager
import com.music.vivi.models.MediaMetadata
import com.music.vivi.playback.CastConnectionHandler
import com.music.vivi.playback.PlayerConnection
import com.music.vivi.ui.component.CastButton
import com.music.vivi.ui.component.buildTopAnchoredProgressSegment
import com.music.vivi.ui.component.rememberMorphingArtworkShape
import com.music.vivi.ui.component.rememberMorphingArtworkState
import com.music.vivi.ui.menu.AddToPlaylistDialog
import com.music.vivi.ui.screens.settings.DarkMode
import com.music.vivi.ui.theme.PlayerColorExtractor
import com.music.vivi.ui.utils.resize
import com.music.vivi.ui.utils.isLetterboxedYtThumbnail
import com.music.vivi.utils.rememberEnumPreference
import com.music.vivi.utils.rememberPreference
import com.music.vivi.vivimusic.AudioDeviceBottomSheet
import com.music.vivi.vivimusic.rememberActiveBluetoothDeviceName
import com.music.innertube.YouTube
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt
import com.music.vivi.vivimusic.isBluetoothHeadphoneConnected
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.draw.drawBehind
import kotlin.math.absoluteValue
import com.music.vivi.ui.component.Icon as MIcon
import timber.log.Timber

/**
 * Stable wrapper for progress state - reads values only during draw phase
 * This prevents recomposition when position/duration change
 */
@Stable
class ProgressState(
    private val positionState: MutableLongState,
    private val durationState: MutableLongState
) {
    val progress: Float
        get() {
            val duration = durationState.longValue
            return if (duration > 0) (positionState.longValue.toFloat() / duration).coerceIn(0f, 1f) else 0f
        }
}

@Composable
fun MiniPlayer(
    positionState: MutableLongState,
    durationState: MutableLongState,
    modifier: Modifier = Modifier
) {
    val useNewMiniPlayerDesign by rememberPreference(UseNewMiniPlayerDesignKey, true)
    val useAppleMiniPlayer by rememberPreference(UseAppleMiniPlayerKey, false)
    
    // Create stable progress state - doesn't cause recomposition on position changes
    val progressState = remember { ProgressState(positionState, durationState) }

    if (useAppleMiniPlayer) {
        AppleMiniPlayer(
            progressState = progressState,
            modifier = modifier
        )
    } else if (useNewMiniPlayerDesign) {
        NewMiniPlayer(
            progressState = progressState,
            modifier = modifier
        )
    } else {
        Box(modifier = modifier.fillMaxWidth()) {
            LegacyMiniPlayer(
                progressState = progressState,
                modifier = Modifier.align(Alignment.Center)
            )
        }
    }
}

// ============================================================================
// NEW MINI PLAYER DESIGN
// ============================================================================

@Composable
private fun NewMiniPlayer(
    progressState: ProgressState,
    modifier: Modifier = Modifier
) {
    val playerConnection = LocalPlayerConnection.current ?: return
    
    // Theme settings - these rarely change
    val pureBlack by rememberPreference(PureBlackMiniPlayerKey, defaultValue = ViViXDefaults.PURE_BLACK_MINI_PLAYER)
    val isSystemInDarkTheme = isSystemInDarkTheme()
    val darkTheme by rememberEnumPreference(DarkModeKey, defaultValue = DarkMode.AUTO)
    val useDarkTheme = remember(darkTheme, isSystemInDarkTheme) {
        if (darkTheme == DarkMode.AUTO) isSystemInDarkTheme else darkTheme == DarkMode.ON
    }
    
    val miniPlayerBackground by rememberEnumPreference(MiniPlayerBackgroundStyleKey, defaultValue = ViViXDefaults.MINI_PLAYER_BACKGROUND_STYLE)
    val frostedMiniPlayer by rememberPreference(FrostedMiniPlayerKey, defaultValue = false)
    val hazeState = LocalNavHazeState.current
    val isFrosted = frostedMiniPlayer && hazeState != null
    
    // Player states - only collect what's needed at this level
    val playbackState by playerConnection.playbackState.collectAsState()
    val isPlaying by playerConnection.isPlaying.collectAsState()
    val mediaMetadata by playerConnection.mediaMetadata.collectAsState()
    val canSkipNext by playerConnection.canSkipNext.collectAsState()
    val canSkipPrevious by playerConnection.canSkipPrevious.collectAsState()
    
    // Cast state - safely access castConnectionHandler to prevent crashes during service lifecycle changes
    val castHandler = remember(playerConnection) {
        try {
            playerConnection.service.castConnectionHandler
        } catch (e: Exception) {
            null
        }
    }
    val isCasting by castHandler?.isCasting?.collectAsState() ?: remember { mutableStateOf(false) }

    // Audio Output & Add to Playlist state
    val database = LocalDatabase.current
    val preferredDeviceId by playerConnection.service.preferredDeviceIdFlow.collectAsState()
    val isBluetoothConnected = rememberActiveBluetoothDeviceName(preferredDeviceId) != null
    var showAudioDeviceBottomSheet by remember { mutableStateOf(false) }
    var showAddToPlaylistDialog by rememberSaveable { mutableStateOf(false) }

    // Mini Player customization preferences
    val morphingArtwork by rememberPreference(MiniPlayerMorphingArtworkKey, defaultValue = false)
    val showPreviousBtn by rememberPreference(MiniPlayerShowPreviousKey, defaultValue = false)
    val showPlayPauseBtn by rememberPreference(MiniPlayerShowPlayPauseKey, defaultValue = false)
    val showNextBtn by rememberPreference(MiniPlayerShowNextKey, defaultValue = true)
    val showFavoriteBtn by rememberPreference(MiniPlayerShowFavoriteKey, defaultValue = true)
    val showCastBtn by rememberPreference(MiniPlayerShowCastKey, defaultValue = false)
    val showOutputBtn by rememberPreference(MiniPlayerShowOutputKey, defaultValue = false)
    val showAddToPlaylistBtn by rememberPreference(MiniPlayerShowAddToPlaylistKey, defaultValue = false)
    val buttonOrderRaw by rememberPreference(MiniPlayerButtonOrderKey, defaultValue = DefaultMiniPlayerButtonOrder)
    val castIsPlaying by castHandler?.castIsPlaying?.collectAsState() ?: remember { mutableStateOf(false) }
    val effectiveIsPlaying = if (isCasting) castIsPlaying else isPlaying
    val isMuted by playerConnection.isMuted.collectAsState()

    // Swipe settings
    val swipeSensitivity by rememberPreference(SwipeSensitivityKey, 0.73f)
    val swipeThumbnailPref by rememberPreference(SwipeThumbnailKey, true)
    
    // Disable swipe for Listen Together guests
    val listenTogetherManager = LocalListenTogetherManager.current
    val isListenTogetherGuest = listenTogetherManager?.let { it.isInRoom && !it.isHost } ?: false
    val swipeThumbnail = swipeThumbnailPref && !isListenTogetherGuest
    
    val layoutDirection = LocalLayoutDirection.current
    val coroutineScope = rememberCoroutineScope()
    
    val configuration = LocalConfiguration.current
    val isTabletLandscape = remember(configuration.screenWidthDp, configuration.orientation) {
        configuration.screenWidthDp >= 600 && configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    }

    // Swipe animation state
    val offsetXAnimatable = remember { Animatable(0f) }
    var dragStartTime by remember { mutableLongStateOf(0L) }
    var totalDragDistance by remember { mutableFloatStateOf(0f) }

    val animationSpec = remember {
        spring<Float>(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessLow)
    }

    val autoSwipeThreshold = remember(swipeSensitivity) {
        (600 / (1f + kotlin.math.exp(-(-11.44748 * swipeSensitivity + 9.04945)))).roundToInt()
    }

    val (gradientColors, onGradientColorsChange) = remember { mutableStateOf<List<Color>>(emptyList()) }

    MiniPlayerColorExtractor(
        mediaMetadata = mediaMetadata,
        miniPlayerBackground = miniPlayerBackground,
        onGradientColorsChange = onGradientColorsChange
    )
    
    // Memoize colors
    val backgroundColor = if (pureBlack && useDarkTheme) Color.Black else MaterialTheme.colorScheme.surfaceContainer
    val isDynamicBackground = !isFrosted && miniPlayerBackground != PlayerBackgroundStyle.DEFAULT
    
    val primaryColor = if (isDynamicBackground) Color.White else MaterialTheme.colorScheme.primary
    val outlineColor = if (isDynamicBackground) Color.White.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outline
    val onSurfaceColor = if (isDynamicBackground) Color.White else MaterialTheme.colorScheme.onSurface
    val errorColor = MaterialTheme.colorScheme.error

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(MiniPlayerHeight)
            .windowInsetsPadding(WindowInsets.systemBars.only(WindowInsetsSides.Horizontal))
            .padding(horizontal = 12.dp)
            .let { baseModifier ->
                if (swipeThumbnail) {
                    baseModifier.pointerInput(Unit) {
                        detectHorizontalDragGestures(
                            onDragStart = {
                                dragStartTime = System.currentTimeMillis()
                                totalDragDistance = 0f
                            },
                            onDragCancel = {
                                coroutineScope.launch {
                                    offsetXAnimatable.animateTo(0f, animationSpec)
                                }
                            },
                            onHorizontalDrag = { _, dragAmount ->
                                val adjustedDragAmount =
                                    if (layoutDirection == LayoutDirection.Rtl) -dragAmount else dragAmount
                                val canSkipPrevious = playerConnection.player.previousMediaItemIndex != -1
                                val canSkipNext = playerConnection.player.nextMediaItemIndex != -1
                                val tryingToSwipeRight = adjustedDragAmount > 0
                                val tryingToSwipeLeft = adjustedDragAmount < 0
                                val allowLeft = tryingToSwipeLeft && canSkipNext
                                val allowRight = tryingToSwipeRight && canSkipPrevious

                                val canReturnToCenter =
                                    (tryingToSwipeRight && !canSkipPrevious && offsetXAnimatable.value < 0) ||
                                            (tryingToSwipeLeft && !canSkipNext && offsetXAnimatable.value > 0)

                                if (allowLeft || allowRight || canReturnToCenter) {
                                    totalDragDistance += kotlin.math.abs(adjustedDragAmount)
                                    coroutineScope.launch {
                                        offsetXAnimatable.snapTo(offsetXAnimatable.value + adjustedDragAmount)
                                    }
                                }
                            },
                            onDragEnd = {
                                val dragDuration = System.currentTimeMillis() - dragStartTime
                                val velocity = if (dragDuration > 0) totalDragDistance / dragDuration else 0f
                                val currentOffset = offsetXAnimatable.value
                                val minDistanceThreshold = 50f
                                val velocityThreshold = (swipeSensitivity * -8.25f) + 8.5f

                                val shouldChangeSong = (kotlin.math.abs(currentOffset) > minDistanceThreshold && velocity > velocityThreshold) ||
                                    (kotlin.math.abs(currentOffset) > autoSwipeThreshold)

                                if (shouldChangeSong) {
                                    if (currentOffset > 0 && canSkipPrevious) {
                                        if (!playerConnection.service.manualSkipToPreviousWithCrossfade()) {
                                            playerConnection.player.seekToPreviousMediaItem()
                                        }
                                    } else if (currentOffset <= 0 && canSkipNext) {
                                        if (!playerConnection.service.manualSkipToNextWithCrossfade()) {
                                            playerConnection.player.seekToNext()
                                        }
                                    }
                                }
                                coroutineScope.launch {
                                    offsetXAnimatable.animateTo(0f, animationSpec)
                                }
                            }
                        )
                    }
                } else baseModifier
            }
    ) {
        val orderedVisibleButtons = remember(
            buttonOrderRaw,
            showCastBtn,
            isCasting,
            showOutputBtn,
            showAddToPlaylistBtn,
            showPreviousBtn,
            showPlayPauseBtn,
            showNextBtn,
            showFavoriteBtn,
            mediaMetadata,
        ) {
            parseMiniPlayerButtonOrder(buttonOrderRaw).filter { button ->
                when (button) {
                    MiniPlayerActionButton.CAST -> showCastBtn || isCasting
                    MiniPlayerActionButton.OUTPUT -> showOutputBtn
                    MiniPlayerActionButton.ADD_TO_PLAYLIST -> showAddToPlaylistBtn && mediaMetadata != null
                    MiniPlayerActionButton.PREVIOUS -> showPreviousBtn
                    MiniPlayerActionButton.PLAY_PAUSE -> showPlayPauseBtn
                    MiniPlayerActionButton.NEXT -> showNextBtn
                    MiniPlayerActionButton.FAVORITE -> showFavoriteBtn && mediaMetadata != null
                }
            }
        }
        val visibleActionCount = orderedVisibleButtons.size
        val actionBtnSize = if (visibleActionCount >= 4) 36.dp else 40.dp
        val actionIconSize = if (visibleActionCount >= 4) 18.dp else 20.dp
        val actionSpacing = if (visibleActionCount >= 4) 5.dp else 6.dp
        // Concentric end inset: (64dp height - buttonSize) / 2 so outer CircleShape cap is symmetric with circular buttons
        val trailingEndPadding = if (visibleActionCount >= 4) 14.dp else 12.dp

        val secondaryBtnBg = if (isDynamicBackground) {
            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.82f)
        } else {
            MaterialTheme.colorScheme.secondaryContainer
        }
        val secondaryBtnIcon = MaterialTheme.colorScheme.onSecondaryContainer
        val primaryBtnBg = if (isDynamicBackground) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.92f)
        } else {
            MaterialTheme.colorScheme.primaryContainer
        }
        val primaryBtnIcon = MaterialTheme.colorScheme.onPrimaryContainer
        val disabledBtnBg = if (isDynamicBackground) {
            Color.White.copy(alpha = 0.10f)
        } else {
            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
        }
        val disabledBtnIcon = if (isDynamicBackground) {
            Color.White.copy(alpha = 0.38f)
        } else {
            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
        }

        Box(
            modifier = Modifier
                .then(if (isTabletLandscape) Modifier.width(500.dp).align(Alignment.Center) else Modifier.fillMaxWidth())
                .height(64.dp)
                .offset { IntOffset(offsetXAnimatable.value.roundToInt(), 0) }
                .clip(CircleShape)
                .then(
                    if (isFrosted) {
                        val blurStyle = remember(backgroundColor) {
                            HazeBlurStyle {
                                blurRadius(18.dp)
                                backgroundColor(backgroundColor)
                                colorEffects(listOf(HazeColorEffect.tint(backgroundColor.copy(alpha = 0.65f))))
                            }
                        }
                        Modifier.hazeBlur(input = HazeInput.Sources(hazeState!!), style = blurStyle)
                    } else {
                        Modifier.background(color = backgroundColor)
                    }
                )
                .border(1.dp, outlineColor.copy(alpha = 0.28f), CircleShape)
        ) {
            // Background Layers
            if (!isFrosted) {
                MiniPlayerBackgroundLayer(
                    style = miniPlayerBackground,
                    mediaMetadata = mediaMetadata,
                    gradientColors = gradientColors,
                    isPlaying = isPlaying
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = 6.dp, end = trailingEndPadding, top = 6.dp, bottom = 6.dp),
            ) {
                // Play button with synchronized progress & optional morphing artwork
                NewMiniPlayerPlayButton(
                    progressState = progressState,
                    playbackState = playbackState,
                    isCasting = isCasting,
                    castHandler = castHandler,
                    playerConnection = playerConnection,
                    mediaMetadata = mediaMetadata,
                    primaryColor = primaryColor,
                    outlineColor = outlineColor,
                    listenTogetherManager = listenTogetherManager,
                    morphingArtwork = morphingArtwork,
                )

                Spacer(modifier = Modifier.width(12.dp))

                // Song info - isolated composable
                NewMiniPlayerSongInfo(
                    mediaMetadata = mediaMetadata,
                    onSurfaceColor = onSurfaceColor,
                    errorColor = errorColor,
                    modifier = Modifier.weight(1f)
                )

                if (visibleActionCount > 0) {
                    Spacer(modifier = Modifier.width(8.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(actionSpacing),
                    ) {
                        orderedVisibleButtons.forEach { actionButton ->
                            when (actionButton) {
                                MiniPlayerActionButton.CAST -> {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(actionBtnSize)
                                            .clip(CircleShape)
                                            .background(color = if (isCasting) primaryBtnBg else secondaryBtnBg),
                                    ) {
                                        CastButton(
                                            modifier = Modifier.size(actionIconSize),
                                            tintColor = if (isCasting) primaryBtnIcon else secondaryBtnIcon,
                                        )
                                    }
                                }

                                MiniPlayerActionButton.OUTPUT -> {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(actionBtnSize)
                                            .clip(CircleShape)
                                            .background(color = if (isBluetoothConnected) primaryBtnBg else secondaryBtnBg)
                                            .clickable { showAudioDeviceBottomSheet = true }
                                    ) {
                                        Icon(
                                            painter = painterResource(if (isBluetoothConnected) R.drawable.bluetooth else R.drawable.speaker_apple),
                                            contentDescription = stringResource(R.string.audio_devices),
                                            tint = if (isBluetoothConnected) primaryBtnIcon else secondaryBtnIcon,
                                            modifier = Modifier.size(actionIconSize)
                                        )
                                    }
                                }

                                MiniPlayerActionButton.ADD_TO_PLAYLIST -> {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(actionBtnSize)
                                            .clip(CircleShape)
                                            .background(color = secondaryBtnBg)
                                            .clickable { showAddToPlaylistDialog = true }
                                    ) {
                                        Icon(
                                            painter = painterResource(R.drawable.playlist_add),
                                            contentDescription = stringResource(R.string.add_to_playlist),
                                            tint = secondaryBtnIcon,
                                            modifier = Modifier.size(actionIconSize)
                                        )
                                    }
                                }

                                MiniPlayerActionButton.PREVIOUS -> {
                                    val previousEnabled = canSkipPrevious && !isListenTogetherGuest
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(actionBtnSize)
                                            .clip(CircleShape)
                                            .background(color = if (previousEnabled) secondaryBtnBg else disabledBtnBg)
                                            .clickable(enabled = previousEnabled) {
                                                if (!playerConnection.service.manualSkipToPreviousWithCrossfade()) {
                                                    playerConnection.seekToPrevious()
                                                }
                                            }
                                    ) {
                                        Icon(
                                            painter = painterResource(R.drawable.skip_previous),
                                            contentDescription = stringResource(R.string.mini_player_btn_previous),
                                            tint = if (previousEnabled) secondaryBtnIcon else disabledBtnIcon,
                                            modifier = Modifier.size(actionIconSize)
                                        )
                                    }
                                }

                                MiniPlayerActionButton.PLAY_PAUSE -> {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(actionBtnSize)
                                            .clip(CircleShape)
                                            .background(
                                                color = if (effectiveIsPlaying && !isDynamicBackground) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    primaryBtnBg
                                                }
                                            )
                                            .clickable {
                                                if (isListenTogetherGuest) {
                                                    playerConnection.toggleMute()
                                                } else if (isCasting) {
                                                    if (castIsPlaying) castHandler?.pause() else castHandler?.play()
                                                } else if (playbackState == Player.STATE_ENDED) {
                                                    playerConnection.player.seekTo(0, 0)
                                                    playerConnection.player.playWhenReady = true
                                                } else {
                                                    playerConnection.togglePlayPause()
                                                }
                                            }
                                    ) {
                                        Icon(
                                            painter = painterResource(
                                                when {
                                                    isListenTogetherGuest -> if (isMuted) R.drawable.volume_off else R.drawable.volume_up
                                                    playbackState == Player.STATE_ENDED -> R.drawable.replay
                                                    effectiveIsPlaying -> R.drawable.pause
                                                    else -> R.drawable.play
                                                }
                                            ),
                                            contentDescription = stringResource(R.string.mini_player_btn_play_pause),
                                            tint = if (effectiveIsPlaying && !isDynamicBackground) {
                                                MaterialTheme.colorScheme.onPrimary
                                            } else {
                                                primaryBtnIcon
                                            },
                                            modifier = Modifier.size(actionIconSize)
                                        )
                                    }
                                }

                                MiniPlayerActionButton.NEXT -> {
                                    val nextEnabled = canSkipNext && !isListenTogetherGuest
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(actionBtnSize)
                                            .clip(CircleShape)
                                            .background(color = if (nextEnabled) secondaryBtnBg else disabledBtnBg)
                                            .clickable(enabled = nextEnabled) {
                                                if (!playerConnection.service.manualSkipToNextWithCrossfade()) {
                                                    playerConnection.seekToNext()
                                                }
                                            }
                                    ) {
                                        Icon(
                                            painter = painterResource(R.drawable.skip_next),
                                            contentDescription = stringResource(R.string.mini_player_btn_next),
                                            tint = if (nextEnabled) secondaryBtnIcon else disabledBtnIcon,
                                            modifier = Modifier.size(actionIconSize)
                                        )
                                    }
                                }

                                MiniPlayerActionButton.FAVORITE -> {
                                    mediaMetadata?.let {
                                        FavoriteButton(
                                            songId = it.id,
                                            isDynamicBackground = isDynamicBackground,
                                            buttonSize = actionBtnSize,
                                            iconSize = actionIconSize,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAudioDeviceBottomSheet) {
        AudioDeviceBottomSheet(onDismiss = { showAudioDeviceBottomSheet = false })
    }

    mediaMetadata?.let { metadata ->
        AddToPlaylistDialog(
            isVisible = showAddToPlaylistDialog,
            onGetSong = { playlist ->
                database.transaction {
                    insert(metadata)
                }
                coroutineScope.launch(Dispatchers.IO) {
                    playlist.playlist.browseId?.let { YouTube.addToPlaylist(it, metadata.id) }
                }
                listOf(metadata.id)
            },
            onDismiss = { showAddToPlaylistDialog = false },
        )
    }
}

/**
 * Play button with circular progress indicator
 * Uses drawWithContent to update progress without recomposition
 */
@Composable
private fun NewMiniPlayerPlayButton(
    progressState: ProgressState,
    playbackState: Int,
    isCasting: Boolean,
    castHandler: CastConnectionHandler?,
    playerConnection: PlayerConnection,
    mediaMetadata: MediaMetadata?,
    primaryColor: Color,
    outlineColor: Color,
    listenTogetherManager: ListenTogetherManager?,
    morphingArtwork: Boolean = false,
) {
    val isPlaying by playerConnection.isPlaying.collectAsState()
    val castIsPlaying by castHandler?.castIsPlaying?.collectAsState() ?: remember { mutableStateOf(false) }
    val effectiveIsPlaying = if (isCasting) castIsPlaying else isPlaying
    val isListenTogetherGuest = listenTogetherManager?.let { it.isInRoom && !it.isHost } ?: false
    val isMuted by playerConnection.isMuted.collectAsState()

    val morphState = rememberMorphingArtworkState(
        enabled = morphingArtwork,
        isPlaying = effectiveIsPlaying && playbackState != Player.STATE_ENDED,
        fallbackShape = CircleShape,
    )
    val artworkShape = morphState.shape

    val trackColor = outlineColor.copy(alpha = 0.22f)
    val strokeWidth = 2.5.dp

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(52.dp)
            .drawWithContent {
                drawContent()
                val progress = progressState.progress.coerceIn(0f, 1f)
                val strokePx = strokeWidth.toPx()
                val stroke = Stroke(width = strokePx, cap = StrokeCap.Round, join = StrokeJoin.Round)

                if (morphState.enabled) {
                    val perimeterPath = morphState.buildPerimeterPath(size = size, insetPx = strokePx * 0.5f)
                    if (perimeterPath != null) {
                        drawPath(
                            path = perimeterPath.asComposePath(),
                            color = trackColor,
                            style = stroke,
                        )
                        if (progress > 0.001f) {
                            val activePath = buildTopAnchoredProgressSegment(
                                perimeterPath = perimeterPath,
                                center = Offset(size.width * 0.5f, size.height * 0.5f),
                                progress = progress,
                            )
                            if (activePath != null) {
                                drawPath(
                                    path = activePath.asComposePath(),
                                    color = primaryColor,
                                    style = stroke,
                                )
                            }
                        }
                    }
                } else {
                    val startAngle = -90f
                    val sweepAngle = 360f * progress
                    val diameter = size.minDimension - strokePx
                    val topLeft = Offset((size.width - diameter) / 2f, (size.height - diameter) / 2f)

                    // Draw circular track
                    drawArc(
                        color = trackColor,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = Size(diameter, diameter),
                        style = stroke
                    )
                    // Draw circular progress
                    drawArc(
                        color = primaryColor,
                        startAngle = startAngle,
                        sweepAngle = sweepAngle,
                        useCenter = false,
                        topLeft = topLeft,
                        size = Size(diameter, diameter),
                        style = stroke
                    )
                }
            }
    ) {
        // Thumbnail with play/pause overlay (optimal breathing gap inside the 52.dp progress ring)
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(if (morphingArtwork) 38.dp else 39.dp)
                .clip(artworkShape)
                .then(
                    if (!morphingArtwork) {
                        Modifier.border(1.dp, outlineColor.copy(alpha = 0.3f), CircleShape)
                    } else {
                        Modifier
                    }
                )
                .clickable {
                    if (isListenTogetherGuest) {
                        playerConnection.toggleMute()
                        return@clickable
                    }
                    if (isCasting) {
                        if (castIsPlaying) castHandler?.pause() else castHandler?.play()
                    } else if (playbackState == Player.STATE_ENDED) {
                        playerConnection.player.seekTo(0, 0)
                        playerConnection.player.playWhenReady = true
                    } else {
                        playerConnection.togglePlayPause()
                    }
                }
        ) {
            mediaMetadata?.let { metadata ->
                AsyncImage(
                    model = metadata.thumbnailUrl?.resize(544, 544),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    onSuccess = {
                        Timber.d("[Thumbnail] MiniPlayer play-button loaded: ${metadata.thumbnailUrl}")
                    },
                    onError = {
                        Timber.e("[Thumbnail] MiniPlayer play-button FAILED: url=${metadata.thumbnailUrl} | error=${it.result.throwable}")
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }

            // Overlay for paused state or muted (guest)
            if (isListenTogetherGuest && isMuted || (!isListenTogetherGuest && (!effectiveIsPlaying || playbackState == Player.STATE_ENDED))) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.4f), artworkShape)
                )
                Icon(
                    painter = painterResource(
                        if (isListenTogetherGuest) {
                            if (isMuted) R.drawable.volume_off else R.drawable.volume_up
                        } else if (playbackState == Player.STATE_ENDED) R.drawable.replay else R.drawable.play
                    ),
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

/**
 * Song info display - title and artist
 */
@Composable
private fun NewMiniPlayerSongInfo(
    mediaMetadata: MediaMetadata?,
    onSurfaceColor: Color,
    errorColor: Color,
    modifier: Modifier = Modifier
) {
    val error by LocalPlayerConnection.current?.error?.collectAsState() ?: remember { mutableStateOf(null) }
    
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.Center
    ) {
        mediaMetadata?.let { metadata ->
            Text(
                text = metadata.title,
                color = onSurfaceColor,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.basicMarquee(iterations = 1, initialDelayMillis = 3000, velocity = 30.dp),
            )
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val artistColor = onSurfaceColor.copy(alpha = 0.7f)
                if (metadata.explicit) {
                    MIcon.Explicit(tint = artistColor)
                    Spacer(modifier = Modifier.width(4.dp))
                }
                if (metadata.artists.any { it.name.isNotBlank() }) {
                    Text(
                        text = metadata.artists.joinToString { it.name },
                        color = artistColor,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.basicMarquee(iterations = 1, initialDelayMillis = 3000, velocity = 30.dp),
                    )
                }
            }

            AnimatedVisibility(visible = error != null, enter = fadeIn(), exit = fadeOut()) {
                Text(
                    text = stringResource(R.string.error_playing),
                    color = errorColor,
                    fontSize = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

// ============================================================================
// LEGACY MINI PLAYER DESIGN
// ============================================================================

@Composable
private fun LegacyMiniPlayer(
    progressState: ProgressState,
    modifier: Modifier = Modifier
) {
    val playerConnection = LocalPlayerConnection.current ?: return
    val pureBlack by rememberPreference(PureBlackMiniPlayerKey, defaultValue = ViViXDefaults.PURE_BLACK_MINI_PLAYER)
    
    val playbackState by playerConnection.playbackState.collectAsState()
    val mediaMetadata by playerConnection.mediaMetadata.collectAsState()
    val canSkipNext by playerConnection.canSkipNext.collectAsState()
    val canSkipPrevious by playerConnection.canSkipPrevious.collectAsState()
    
    val castHandler = remember(playerConnection) {
        try {
            playerConnection.service.castConnectionHandler
        } catch (e: Exception) {
            null
        }
    }
    val isCasting by castHandler?.isCasting?.collectAsState() ?: remember { mutableStateOf(false) }

    val swipeSensitivity by rememberPreference(SwipeSensitivityKey, 0.73f)
    val swipeThumbnailPref by rememberPreference(SwipeThumbnailKey, true)
    
    // Disable swipe for Listen Together guests
    val listenTogetherManager = LocalListenTogetherManager.current
    val isListenTogetherGuest = listenTogetherManager?.let { it.isInRoom && !it.isHost } ?: false
    val swipeThumbnail = swipeThumbnailPref && !isListenTogetherGuest

    val layoutDirection = LocalLayoutDirection.current
    val coroutineScope = rememberCoroutineScope()
    
    val configuration = LocalConfiguration.current
    val isTabletLandscape = remember(configuration.screenWidthDp, configuration.orientation) {
        configuration.screenWidthDp >= 600 && configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    }

    val offsetXAnimatable = remember { Animatable(0f) }
    var dragStartTime by remember { mutableLongStateOf(0L) }
    var totalDragDistance by remember { mutableFloatStateOf(0f) }

    val animationSpec = remember {
        spring<Float>(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessLow)
    }

    val autoSwipeThreshold = remember(swipeSensitivity) {
        (600 / (1f + kotlin.math.exp(-(-11.44748 * swipeSensitivity + 9.04945)))).roundToInt()
    }
    
    val primaryColor = MaterialTheme.colorScheme.primary
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val frostedMiniPlayer by rememberPreference(FrostedMiniPlayerKey, defaultValue = false)
    val hazeState = LocalNavHazeState.current
    val isFrosted = frostedMiniPlayer && hazeState != null
    val legacyBgColor = if (pureBlack && isSystemInDarkTheme()) Color.Black else MaterialTheme.colorScheme.surfaceContainer

    Box(
        modifier = modifier
            .then(if (isTabletLandscape) Modifier.width(500.dp) else Modifier.fillMaxWidth())
            .height(MiniPlayerHeight)
            .windowInsetsPadding(WindowInsets.systemBars.only(WindowInsetsSides.Horizontal))
            .clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
            .then(
                if (isFrosted) {
                    val blurStyle = remember(legacyBgColor) {
                        HazeBlurStyle {
                            blurRadius(18.dp)
                            backgroundColor(legacyBgColor)
                            colorEffects(listOf(HazeColorEffect.tint(legacyBgColor.copy(alpha = 0.65f))))
                        }
                    }
                    Modifier.hazeBlur(input = HazeInput.Sources(hazeState!!), style = blurStyle)
                } else {
                    Modifier.background(legacyBgColor)
                }
            )
            .let { baseModifier ->
                if (swipeThumbnail) {
                    baseModifier.pointerInput(Unit) {
                        detectHorizontalDragGestures(
                            onDragStart = {
                                dragStartTime = System.currentTimeMillis()
                                totalDragDistance = 0f
                            },
                            onDragCancel = {
                                coroutineScope.launch { offsetXAnimatable.animateTo(0f, animationSpec) }
                            },
                            onHorizontalDrag = { _, dragAmount ->
                                val adjustedDragAmount =
                                    if (layoutDirection == LayoutDirection.Rtl) -dragAmount else dragAmount
                                val canSkipPrevious = playerConnection.player.previousMediaItemIndex != -1
                                val canSkipNext = playerConnection.player.nextMediaItemIndex != -1
                                val tryingToSwipeRight = adjustedDragAmount > 0
                                val tryingToSwipeLeft = adjustedDragAmount < 0
                                val allowLeft = tryingToSwipeLeft && canSkipNext
                                val allowRight = tryingToSwipeRight && canSkipPrevious

                                val canReturnToCenter =
                                    (tryingToSwipeRight && !canSkipPrevious && offsetXAnimatable.value < 0) ||
                                            (tryingToSwipeLeft && !canSkipNext && offsetXAnimatable.value > 0)

                                if (allowLeft || allowRight || canReturnToCenter) {
                                    totalDragDistance += kotlin.math.abs(adjustedDragAmount)
                                    coroutineScope.launch {
                                        offsetXAnimatable.snapTo(offsetXAnimatable.value + adjustedDragAmount)
                                    }
                                }
                            },
                            onDragEnd = {
                                val dragDuration = System.currentTimeMillis() - dragStartTime
                                val velocity = if (dragDuration > 0) totalDragDistance / dragDuration else 0f
                                val currentOffset = offsetXAnimatable.value
                                val minDistanceThreshold = 50f
                                val velocityThreshold = (swipeSensitivity * -8.25f) + 8.5f

                                val shouldChangeSong = (kotlin.math.abs(currentOffset) > minDistanceThreshold && velocity > velocityThreshold) ||
                                    (kotlin.math.abs(currentOffset) > autoSwipeThreshold)

                                if (shouldChangeSong) {
                                    if (currentOffset > 0 && canSkipPrevious) {
                                        if (!playerConnection.service.manualSkipToPreviousWithCrossfade()) {
                                            playerConnection.player.seekToPreviousMediaItem()
                                        }
                                    } else if (currentOffset <= 0 && canSkipNext) {
                                        if (!playerConnection.service.manualSkipToNextWithCrossfade()) {
                                            playerConnection.player.seekToNext()
                                        }
                                    }
                                }
                                coroutineScope.launch { offsetXAnimatable.animateTo(0f, animationSpec) }
                            }
                        )
                    }
                } else baseModifier
            }
    ) {
        // Progress bar - uses drawWithContent to avoid recomposition
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.dp)
                .align(Alignment.BottomCenter)
                .drawWithContent {
                    val progress = progressState.progress
                    drawRect(trackColor)
                    drawRect(primaryColor, size = Size(size.width * progress, size.height))
                }
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxSize()
                .offset { IntOffset(offsetXAnimatable.value.roundToInt(), 0) }
                .padding(end = 12.dp),
        ) {
            Box(Modifier.weight(1f)) {
                mediaMetadata?.let {
                    LegacyMiniMediaInfo(
                        mediaMetadata = it,
                        pureBlack = pureBlack,
                        modifier = Modifier.padding(horizontal = 6.dp),
                    )
                }
            }

            LegacyPlayPauseButton(
                playbackState = playbackState,
                isCasting = isCasting,
                castHandler = castHandler,
                playerConnection = playerConnection,
                listenTogetherManager = listenTogetherManager
            )

            IconButton(
                    enabled = canSkipNext && !isListenTogetherGuest,
                    onClick = if (isListenTogetherGuest) ({}) else ({ playerConnection.seekToNext() }),
            ) {
                Icon(painter = painterResource(R.drawable.skip_next), contentDescription = null)
            }
        }

        // Swipe indicator
        if (offsetXAnimatable.value.absoluteValue > 50f) {
            Box(
                modifier = Modifier
                    .align(if (offsetXAnimatable.value > 0) Alignment.CenterStart else Alignment.CenterEnd)
                    .padding(horizontal = 16.dp)
            ) {
                Icon(
                    painter = painterResource(
                        if (offsetXAnimatable.value > 0) R.drawable.skip_previous else R.drawable.skip_next
                    ),
                    contentDescription = null,
                    tint = primaryColor.copy(
                        alpha = (offsetXAnimatable.value.absoluteValue / autoSwipeThreshold).coerceIn(0f, 1f)
                    ),
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}

@Composable
private fun LegacyPlayPauseButton(
    playbackState: Int,
    isCasting: Boolean,
    castHandler: CastConnectionHandler?,
    playerConnection: PlayerConnection,
    listenTogetherManager: ListenTogetherManager?
) {
    val isPlaying by playerConnection.isPlaying.collectAsState()
    val castIsPlaying by castHandler?.castIsPlaying?.collectAsState() ?: remember { mutableStateOf(false) }
    val effectiveIsPlaying = if (isCasting) castIsPlaying else isPlaying
    val isListenTogetherGuest = listenTogetherManager?.let { it.isInRoom && !it.isHost } ?: false
    val isMuted by playerConnection.isMuted.collectAsState()


    IconButton(
        onClick = {
            if (isListenTogetherGuest) {
                playerConnection.toggleMute()
                return@IconButton
            }
            if (isCasting) {
                if (castIsPlaying) castHandler?.pause() else castHandler?.play()
            } else if (playbackState == Player.STATE_ENDED) {
                playerConnection.player.seekTo(0, 0)
                playerConnection.player.playWhenReady = true
            } else {
                playerConnection.togglePlayPause()
            }
        },
    ) {
        Icon(
            painter = painterResource(
                when {
                    isListenTogetherGuest -> if (isMuted) R.drawable.volume_off else R.drawable.volume_up
                    playbackState == Player.STATE_ENDED -> R.drawable.replay
                    effectiveIsPlaying -> R.drawable.pause
                    else -> R.drawable.play
                }
            ),
            contentDescription = null,
        )
    }
}

@Composable
private fun LegacyMiniMediaInfo(
    mediaMetadata: MediaMetadata,
    pureBlack: Boolean,
    modifier: Modifier = Modifier,
) {
    val playerConnection = LocalPlayerConnection.current
    val error by playerConnection?.error?.collectAsState() ?: remember { mutableStateOf(null) }
    val isPlaying by playerConnection?.isPlaying?.collectAsState() ?: remember { mutableStateOf(false) }
    val cropAlbumArt by rememberPreference(CropAlbumArtKey, false)
    val morphingArtwork by rememberPreference(MiniPlayerMorphingArtworkKey, defaultValue = false)
    val artworkShape = rememberMorphingArtworkShape(
        enabled = morphingArtwork,
        isPlaying = isPlaying,
        fallbackShape = RoundedCornerShape(ThumbnailCornerRadius),
    )

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier,
    ) {
        Box(
            modifier = Modifier
                .padding(6.dp)
                .size(48.dp)
                .clip(artworkShape)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            )

            val isYtLetterboxed = remember(mediaMetadata.thumbnailUrl) {
                isLetterboxedYtThumbnail(mediaMetadata.thumbnailUrl)
            }

            AsyncImage(
                model = mediaMetadata.thumbnailUrl?.resize(544, 544),
                contentDescription = null,
                contentScale = if (cropAlbumArt || morphingArtwork) ContentScale.Crop else ContentScale.Fit,
                onSuccess = {
                    Timber.d("[Thumbnail] LegacyMiniPlayer loaded: ${mediaMetadata.thumbnailUrl}")
                },
                onError = {
                    Timber.e("[Thumbnail] LegacyMiniPlayer FAILED: url=${mediaMetadata.thumbnailUrl} | error=${it.result.throwable}")
                },
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        if (cropAlbumArt && isYtLetterboxed) {
                            scaleX = 4f / 3f
                            scaleY = 4f / 3f
                        }
                    },
            )

            androidx.compose.animation.AnimatedVisibility(visible = error != null, enter = fadeIn(), exit = fadeOut()) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(
                            color = if (pureBlack) Color.Black else Color.Black.copy(alpha = 0.6f),
                            shape = RoundedCornerShape(ThumbnailCornerRadius),
                        ),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.info),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.align(Alignment.Center),
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 6.dp),
        ) {
            Text(
                text = mediaMetadata.title,
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.basicMarquee(),
            )

            if (mediaMetadata.artists.any { it.name.isNotBlank() }) {
                Text(
                    text = mediaMetadata.artists.joinToString { it.name },
                    color = MaterialTheme.colorScheme.secondary,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

// ============================================================================
// ISOLATED BUTTON COMPOSABLES - Prevent parent recomposition
// ============================================================================


@Composable
private fun FavoriteButton(
    songId: String,
    isDynamicBackground: Boolean = false,
    buttonSize: androidx.compose.ui.unit.Dp = 40.dp,
    iconSize: androidx.compose.ui.unit.Dp = 20.dp,
) {
    val database = LocalDatabase.current
    val playerConnection = LocalPlayerConnection.current ?: return
    val librarySong by database.song(songId).collectAsState(initial = null)
    val isLiked = librarySong?.song?.liked == true

    val containerColor = when {
        isLiked && isDynamicBackground -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.92f)
        isLiked -> MaterialTheme.colorScheme.primaryContainer
        isDynamicBackground -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.82f)
        else -> MaterialTheme.colorScheme.secondaryContainer
    }
    val contentColor = if (isLiked) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSecondaryContainer
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(buttonSize)
            .clip(CircleShape)
            .background(color = containerColor, shape = CircleShape)
            .clickable { playerConnection.service.toggleLike() }
    ) {
        Icon(
            painter = painterResource(if (isLiked) R.drawable.favorite else R.drawable.favorite_border),
            contentDescription = stringResource(R.string.mini_player_btn_favorite),
            tint = contentColor,
            modifier = Modifier.size(iconSize)
        )
    }
}
@Composable
internal fun MiniPlayerColorExtractor(
    mediaMetadata: MediaMetadata?,
    miniPlayerBackground: PlayerBackgroundStyle,
    onGradientColorsChange: (List<Color>) -> Unit
) {
    val context = LocalContext.current
    val fallbackColor = MaterialTheme.colorScheme.surfaceContainer.toArgb()

    LaunchedEffect(mediaMetadata?.id, miniPlayerBackground) {
        if (miniPlayerBackground == PlayerBackgroundStyle.GRADIENT || miniPlayerBackground == PlayerBackgroundStyle.GLOW_ANIMATED) {
            val currentMetadata = mediaMetadata
            if (currentMetadata?.thumbnailUrl != null) {
                withContext(Dispatchers.IO) {
                    val request = ImageRequest.Builder(context)
                        .data(currentMetadata.thumbnailUrl)
                        .size(100, 100)
                        .allowHardware(false)
                        .build()

                    val result = runCatching { context.imageLoader.execute(request) }.getOrNull()
                    if (result != null) {
                        val bitmap = result.image?.toBitmap()
                        if (bitmap != null) {
                            val palette = withContext(Dispatchers.Default) {
                                Palette.from(bitmap)
                                    .maximumColorCount(8)
                                    .resizeBitmapArea(100 * 100)
                                    .generate()
                            }
                            val extractedColors = if (miniPlayerBackground == PlayerBackgroundStyle.GLOW_ANIMATED) {
                                listOfNotNull(
                                    palette.getVibrantColor(fallbackColor).let { Color(it) },
                                    palette.getLightVibrantColor(fallbackColor).let { Color(it) },
                                    palette.getDarkVibrantColor(fallbackColor).let { Color(it) },
                                    palette.getMutedColor(fallbackColor).let { Color(it) },
                                    palette.getLightMutedColor(fallbackColor).let { Color(it) },
                                    palette.getDarkMutedColor(fallbackColor).let { Color(it) }
                                ).distinct()
                            } else {
                                PlayerColorExtractor.extractGradientColors(
                                    palette = palette,
                                    fallbackColor = fallbackColor
                                )
                            }
                            withContext(Dispatchers.Main) { onGradientColorsChange(extractedColors) }
                        }
                    }
                }
            }
        } else {
            onGradientColorsChange(emptyList())
        }
    }
}

@Composable
internal fun MiniPlayerBackgroundLayer(
    style: PlayerBackgroundStyle,
    mediaMetadata: MediaMetadata?,
    gradientColors: List<Color>,
    isPlaying: Boolean = true,
    fallbackArtworkUrl: String? = null,
) {
    val effectiveArtworkUrl = mediaMetadata?.thumbnailUrl ?: fallbackArtworkUrl
    
    when (style) {
        PlayerBackgroundStyle.BLUR -> {
            PlayerBlurBackdrop(
                artworkUri = effectiveArtworkUrl?.toUri(),
                modifier = Modifier.fillMaxSize()
            )
        }
        PlayerBackgroundStyle.GRADIENT -> {
            if (gradientColors.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.verticalGradient(gradientColors))
                        .background(Color.Black.copy(alpha = 0.2f))
                )
            }
        }
        PlayerBackgroundStyle.GLOW_ANIMATED -> {
            if (gradientColors.isNotEmpty()) {
                val infiniteTransition = rememberInfiniteTransition(label = "GlowAnimation")
                val progress = infiniteTransition.animateFloat(
                    initialValue = 0f,
                    targetValue = 1f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(20000, easing = LinearEasing),
                        repeatMode = RepeatMode.Restart
                    ),
                    label = "glowProgress"
                )

                val colors = gradientColors
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .drawBehind {
                            val p = progress.value
                            val width = size.width
                            val height = size.height
                            
                            fun rotatedColorAt(index: Int): Color {
                                val size = colors.size
                                val idx = index.toFloat() + p * size
                                val a = kotlin.math.floor(idx).toInt() % size
                                val b = (a + 1) % size
                                val frac = idx - kotlin.math.floor(idx)
                                return lerp(colors[a], colors[b], frac)
                            }

                            fun oscillate(min: Float, max: Float, phase: Float): Float {
                                val v = kotlin.math.sin(2f * kotlin.math.PI.toFloat() * (p + phase))
                                return min + (max - min) * ((v + 1f) * 0.5f)
                            }

                            val c1 = rotatedColorAt(0)
                            val c2 = rotatedColorAt(1)

                            val o1x = oscillate(0.0f, 1.0f, 0.0f)
                            val o1y = oscillate(0.0f, 0.5f, 0.1f)
                            val o2x = oscillate(1.0f, 0.0f, 0.2f)
                            val o2y = oscillate(0.5f, 1.0f, 0.3f)

                            val b1 = Brush.radialGradient(
                                colors = listOf(c1.copy(alpha = 0.8f), Color.Transparent),
                                center = Offset(width * o1x, height * o1y),
                                radius = width * 1.2f
                            )
                            val b2 = Brush.radialGradient(
                                colors = listOf(c2.copy(alpha = 0.7f), Color.Transparent),
                                center = Offset(width * o2x, height * o2y),
                                radius = width * 1.0f
                            )
                            
                            drawRect(Color(0xFF050505))
                            drawRect(b1)
                            drawRect(b2)
                        }
                )
            }
        }
        PlayerBackgroundStyle.LIVE_MESH -> {
            AndroidView<BlendView>(factory = { ctx -> BlendView(ctx, isMiniPlayer = true).apply { setBlurRadius(BlendView.SHALLOW_BLUR_RADIUS) } }, update = { blendView -> if (isPlaying) blendView.startRotationAnimation() else blendView.stopRotationAnimation(); blendView.setImageUrl(effectiveArtworkUrl) }, modifier = Modifier.fillMaxSize())
        }
        else -> {}
    }
}
