/**
 * vivimusic Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.music.vivi.utils

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.music.vivi.constants.AutoBackupEnabledKey
import com.music.vivi.constants.AutoBackupWeeklyKey
import com.music.vivi.constants.ViViXDefaults

class AutoBackupWorker(private val context: Context, workerParams: WorkerParameters) :
    CoroutineWorker(context, workerParams) {

    override suspend fun doWork(): Result {
        val autoBackupEnabled = context.dataStore[AutoBackupEnabledKey] ?: ViViXDefaults.AUTO_BACKUP_ENABLED
        val weeklyBackupEnabled = context.dataStore[AutoBackupWeeklyKey] ?: ViViXDefaults.AUTO_BACKUP_WEEKLY

        if (!autoBackupEnabled || !weeklyBackupEnabled) {
            return Result.success()
        }

        val success = AutoBackupHelper.performBackup(context, "weekly")
        return if (success) {
            Result.success()
        } else {
            Result.retry()
        }
    }
}
