package com.music.vivi.ui.theme

import com.music.vivi.constants.AppFont
import com.music.vivi.constants.AppPaletteStyle
import com.music.vivi.constants.AudioQuality
import com.music.vivi.constants.CrossfadeCurve
import com.music.vivi.constants.LyricsAnimationStyle
import com.music.vivi.constants.PlayerBackgroundStyle
import com.music.vivi.constants.PlayerButtonsStyle
import com.music.vivi.constants.SliderStyle
import com.music.vivi.constants.ViViXDefaults
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ViViXDefaultsAndFontsTest {

    @Test
    fun freshInstallDefaultsMatchApprovedPreset() {
        assertEquals(AppPaletteStyle.VIBRANT, ViViXDefaults.THEME_PALETTE_STYLE)
        assertTrue(ViViXDefaults.DYNAMIC_THEME)
        assertTrue(ViViXDefaults.PURE_BLACK)
        assertTrue(ViViXDefaults.PURE_BLACK_MINI_PLAYER)
        assertEquals(AppFont.GOOGLE_SANS_FLEX, ViViXDefaults.DEFAULT_FONT)

        assertTrue(ViViXDefaults.FLOATING_NAV_BAR)
        assertEquals(PlayerBackgroundStyle.APPLE_MUSIC, ViViXDefaults.PLAYER_BACKGROUND_STYLE)
        assertEquals(PlayerBackgroundStyle.LIVE_MESH, ViViXDefaults.MINI_PLAYER_BACKGROUND_STYLE)
        assertEquals(PlayerButtonsStyle.PRIMARY, ViViXDefaults.PLAYER_BUTTONS_STYLE)
        assertEquals(SliderStyle.WAVY, ViViXDefaults.SLIDER_STYLE)
        assertTrue(ViViXDefaults.SQUIGGLY_SLIDER)
        assertEquals(8.0f, ViViXDefaults.THUMBNAIL_CORNER_RADIUS, 0.001f)
        assertTrue(ViViXDefaults.QUEUE_EDIT_LOCK)

        assertEquals(LyricsAnimationStyle.PIE_SIGNATURE, ViViXDefaults.LYRICS_ANIMATION_STYLE)
        assertTrue(ViViXDefaults.LYRICS_ACCENT_COLOR)
        assertTrue(ViViXDefaults.LYRICS_BOLD)
        assertTrue(ViViXDefaults.LYRICS_ROMANIZE)
        assertTrue(ViViXDefaults.LYRICS_ROMANIZE_ALL)

        assertEquals(AudioQuality.AUTO, ViViXDefaults.AUDIO_QUALITY)
        assertTrue(ViViXDefaults.CROSSFADE_ENABLED)
        assertEquals(CrossfadeCurve.SMOOTHSTEP, ViViXDefaults.CROSSFADE_CURVE)
        assertEquals(6.6f, ViViXDefaults.CROSSFADE_DURATION, 0.001f)
        assertEquals(30.0f, ViViXDefaults.HISTORY_DURATION, 0.001f)

        assertTrue(ViViXDefaults.HIDE_YOUTUBE_SHORTS)
        assertTrue(ViViXDefaults.AUTO_BACKUP_ENABLED)
        assertTrue(ViViXDefaults.AUTO_BACKUP_WEEKLY)
    }

    @Test
    fun appFontResolvesGoogleSansFlexByDefault() {
        assertEquals(AppFont.GOOGLE_SANS_FLEX, AppFont.fromValue(""))
        assertEquals(AppFont.GOOGLE_SANS_FLEX, AppFont.fromValue("unknown_font"))
        assertEquals(AppFont.GOOGLE_SANS_FLEX, AppFont.fromValue(AppFont.GOOGLE_SANS_FLEX.value))
        assertEquals(AppFont.POPPINS, AppFont.fromValue(AppFont.POPPINS.value))
        assertEquals(AppFont.OUTFIT, AppFont.fromValue(AppFont.OUTFIT.value))
        assertEquals(AppFont.PLUS_JAKARTA_SANS, AppFont.fromValue(AppFont.PLUS_JAKARTA_SANS.value))
    }

    @Test
    fun downloadableFontSpecsExposeExpectedFontsAndWeights() {
        assertFalse(DownloadableFontManager.isDownloadable(AppFont.GOOGLE_SANS_FLEX))
        assertFalse(DownloadableFontManager.isDownloadable(AppFont.SYSTEM))
        assertFalse(DownloadableFontManager.isDownloadable(AppFont.CUSTOM))

        assertTrue(DownloadableFontManager.isDownloadable(AppFont.POPPINS))
        assertTrue(DownloadableFontManager.isDownloadable(AppFont.OUTFIT))
        assertTrue(DownloadableFontManager.isDownloadable(AppFont.PLUS_JAKARTA_SANS))

        val poppinsSpec = DownloadableFontManager.specs.getValue(AppFont.POPPINS)
        assertEquals(5, poppinsSpec.files.size)
        assertEquals(setOf(300, 500, 600, 700), poppinsSpec.files.mapNotNull { it.weightSlot }.toSet())
        assertTrue(
            DownloadableFontManager.specs.values.flatMap { it.files }.all {
                it.url.startsWith("https://")
            }
        )
    }
}
