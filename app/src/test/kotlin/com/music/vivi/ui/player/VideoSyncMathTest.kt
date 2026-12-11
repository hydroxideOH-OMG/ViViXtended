/**
 * vivimusic Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */
package com.music.vivi.ui.player

import androidx.media3.common.C
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VideoSyncMathTest {

    @Test
    fun bufferingOrNotReady_neverTriggersSeekAndResetsNudgedSpeed() {
        val bufferingAction = computeVideoSyncAction(
            audioPositionMs = 95_000L,
            videoPositionMs = 90_000L,
            videoDurationMs = 200_000L,
            isVideoReady = true,
            isVideoBuffering = true,
            isVideoPlaying = true,
            currentPlaybackSpeed = 1.12f,
            msSinceLastSeek = 10_000L,
        )
        assertEquals(VideoSyncAction.SetPlaybackSpeed(1f), bufferingAction)

        val notReadyAction = computeVideoSyncAction(
            audioPositionMs = 95_000L,
            videoPositionMs = 0L,
            videoDurationMs = 200_000L,
            isVideoReady = false,
            isVideoBuffering = false,
            isVideoPlaying = true,
            currentPlaybackSpeed = 1f,
            msSinceLastSeek = 10_000L,
        )
        assertEquals(VideoSyncAction.None, notReadyAction)
    }

    @Test
    fun moderateKeyframeDrift_nudgesSpeedWithoutSeeking() {
        val action = computeVideoSyncAction(
            audioPositionMs = 12_000L,
            videoPositionMs = 10_800L, // 1.2s behind (e.g. GOP offset)
            videoDurationMs = 180_000L,
            isVideoReady = true,
            isVideoBuffering = false,
            isVideoPlaying = true,
            currentPlaybackSpeed = 1f,
            msSinceLastSeek = 5_000L,
        )
        assertEquals(VideoSyncAction.SetPlaybackSpeed(1.12f), action)

        val aheadAction = computeVideoSyncAction(
            audioPositionMs = 10_000L,
            videoPositionMs = 10_500L,
            videoDurationMs = 180_000L,
            isVideoReady = true,
            isVideoBuffering = false,
            isVideoPlaying = true,
            currentPlaybackSpeed = 1f,
            msSinceLastSeek = 5_000L,
        )
        assertEquals(VideoSyncAction.SetPlaybackSpeed(0.95f), aheadAction)
    }

    @Test
    fun insideDeadband_restoresBaseSpeedAndAvoidsFlutter() {
        val restore = computeVideoSyncAction(
            audioPositionMs = 10_150L,
            videoPositionMs = 10_000L,
            videoDurationMs = 180_000L,
            isVideoReady = true,
            isVideoBuffering = false,
            isVideoPlaying = true,
            currentPlaybackSpeed = 1.05f,
            msSinceLastSeek = 5_000L,
        )
        assertEquals(VideoSyncAction.SetPlaybackSpeed(1f), restore)

        val steady = computeVideoSyncAction(
            audioPositionMs = 10_280L,
            videoPositionMs = 10_000L,
            videoDurationMs = 180_000L,
            isVideoReady = true,
            isVideoBuffering = false,
            isVideoPlaying = true,
            currentPlaybackSpeed = 1f,
            msSinceLastSeek = 5_000L,
        )
        assertEquals(VideoSyncAction.None, steady)
    }

    @Test
    fun hardSeek_respectsCooldownForModerateJumps_andFastRecoversLargeJumps() {
        val blockedDuringCooldown = computeVideoSyncAction(
            audioPositionMs = 52_200L,
            videoPositionMs = 50_000L, // 2.2s drift
            videoDurationMs = 200_000L,
            isVideoReady = true,
            isVideoBuffering = false,
            isVideoPlaying = true,
            currentPlaybackSpeed = 1f,
            msSinceLastSeek = 1_000L, // inside 2.5s cooldown
        )
        assertEquals(VideoSyncAction.SetPlaybackSpeed(1.12f), blockedDuringCooldown)

        val seekAfterCooldown = computeVideoSyncAction(
            audioPositionMs = 52_200L,
            videoPositionMs = 50_000L,
            videoDurationMs = 200_000L,
            isVideoReady = true,
            isVideoBuffering = false,
            isVideoPlaying = true,
            currentPlaybackSpeed = 1f,
            msSinceLastSeek = 2_600L,
        )
        assertEquals(VideoSyncAction.SeekTo(52_200L), seekAfterCooldown)

        val largeUserScrub = computeVideoSyncAction(
            audioPositionMs = 95_000L,
            videoPositionMs = 80_000L, // 15s scrub
            videoDurationMs = 200_000L,
            isVideoReady = true,
            isVideoBuffering = false,
            isVideoPlaying = true,
            currentPlaybackSpeed = 1f,
            msSinceLastSeek = 600L, // clears 450ms large-jump debounce
        )
        assertTrue(largeUserScrub is VideoSyncAction.SeekTo)
        assertEquals(95_000L, (largeUserScrub as VideoSyncAction.SeekTo).positionMs)
    }

    @Test
    fun audioPastVideoDuration_doesNotSeekPastEof() {
        val action = computeVideoSyncAction(
            audioPositionMs = 205_000L,
            videoPositionMs = 199_500L,
            videoDurationMs = 200_000L,
            isVideoReady = true,
            isVideoBuffering = false,
            isVideoPlaying = true,
            currentPlaybackSpeed = 1.05f,
            msSinceLastSeek = 10_000L,
        )
        assertEquals(VideoSyncAction.SetPlaybackSpeed(1f), action)

        val unknownDurationSeek = computeVideoSyncAction(
            audioPositionMs = 50_000L,
            videoPositionMs = 40_000L,
            videoDurationMs = C.TIME_UNSET,
            isVideoReady = true,
            isVideoBuffering = false,
            isVideoPlaying = true,
            currentPlaybackSpeed = 1f,
            msSinceLastSeek = 5_000L,
        )
        assertEquals(VideoSyncAction.SeekTo(50_000L), unknownDurationSeek)
    }
}
