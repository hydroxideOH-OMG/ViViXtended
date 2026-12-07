/**
 * vivimusic Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.music.vivi.constants

/**
 * Centralized fresh-install default configuration for ViViX (`vivialpha`).
 *
 * Keys absent from DataStore resolve to these values without overwriting choices
 * already saved by upgrading users.
 */
object ViViXDefaults {
    // Theme & Font
    val THEME_PALETTE_STYLE = AppPaletteStyle.VIBRANT
    const val DYNAMIC_THEME = true
    const val PURE_BLACK = true
    const val PURE_BLACK_MINI_PLAYER = true
    val DEFAULT_FONT = AppFont.GOOGLE_SANS_FLEX

    // Navigation, MiniPlayer & Player Chrome
    const val FLOATING_NAV_BAR = true
    val PLAYER_BACKGROUND_STYLE = PlayerBackgroundStyle.APPLE_MUSIC
    val MINI_PLAYER_BACKGROUND_STYLE = PlayerBackgroundStyle.LIVE_MESH
    val PLAYER_BUTTONS_STYLE = PlayerButtonsStyle.PRIMARY
    const val USE_NEW_PLAYER_DESIGN = false
    const val USE_NEW_MINI_PLAYER_DESIGN = true
    const val USE_APPLE_MINI_PLAYER = false
    const val FROSTED_MINI_PLAYER = false
    val SLIDER_STYLE = SliderStyle.WAVY
    const val SQUIGGLY_SLIDER = true
    const val PLAYER_SLIDER_THICKNESS = DEFAULT_PLAYER_SLIDER_THICKNESS
    const val THUMBNAIL_CORNER_RADIUS = 8.0f
    const val CROP_ALBUM_ART = false
    const val ROTATING_THUMBNAIL = false
    const val QUEUE_EDIT_LOCK = true

    // Lyrics
    val LYRICS_ANIMATION_STYLE = LyricsAnimationStyle.PIE_SIGNATURE
    const val LYRICS_ACCENT_COLOR = true
    const val LYRICS_BOLD = true
    const val LYRICS_PIE_GLOW = true
    const val LYRICS_SWIPE = false
    const val LYRICS_ROMANIZE = true
    const val LYRICS_ROMANIZE_ALL = true

    // Audio & Playback
    val AUDIO_QUALITY = AudioQuality.AUTO
    const val AUDIO_NORMALIZATION = true
    const val AUDIO_TRACK_PLAYBACK_PARAMS = true
    const val CROSSFADE_ENABLED = true
    val CROSSFADE_CURVE = CrossfadeCurve.SMOOTHSTEP
    const val CROSSFADE_DURATION = 6.6f
    const val HISTORY_DURATION = 30.0f

    // Content & Backup
    const val HIDE_YOUTUBE_SHORTS = true
    const val AUTO_BACKUP_ENABLED = true
    const val AUTO_BACKUP_WEEKLY = true
}
