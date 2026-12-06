/**
 * vivimusic Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.music.vivi.constants

/**
 * Repository coordinates and release endpoints for the ViViXtended fork (`vivialpha`).
 */
object AppRepository {
    const val OWNER = "hydroxideOH-OMG"
    const val REPO = "ViViXtended"
    const val BRANCH = "vivialpha"
    const val APP_DISPLAY_NAME = "ViViX"
    const val FULL_NAME = "$OWNER/$REPO"
    const val GITHUB_URL = "https://github.com/$FULL_NAME"
    const val ISSUES_URL = "$GITHUB_URL/issues"
    const val LICENSE_URL = "$GITHUB_URL/blob/$BRANCH/LICENSE"
    const val PRIVACY_RAW_URL = "https://raw.githubusercontent.com/$FULL_NAME/$BRANCH/docs/privacy/PRIVACY.md"
    const val API_REPO_URL = "https://api.github.com/repos/$FULL_NAME"
    const val RELEASES_API_URL = "$API_REPO_URL/releases"
    const val NIGHTLY_DOWNLOAD_URL = "https://nightly.link/$FULL_NAME/workflows/nightly.yml/$BRANCH/ViViX-gms-nightly.zip"

    fun releaseDownloadUrl(tag: String, apkFileName: String): String =
        "$GITHUB_URL/releases/download/$tag/$apkFileName"

    fun latestDownloadUrl(apkFileName: String): String =
        "$GITHUB_URL/releases/latest/download/$apkFileName"

    fun changelogUrl(tag: String, cacheBust: Boolean = false): String = buildString {
        append("$GITHUB_URL/releases/download/$tag/changelog.json")
        if (cacheBust) append("?t=${System.currentTimeMillis()}")
    }
}
