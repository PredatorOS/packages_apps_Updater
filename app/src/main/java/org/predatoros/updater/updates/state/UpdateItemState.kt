/*
 * SPDX-FileCopyrightText: The LineageOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.predatoros.updater.updates.state

import androidx.annotation.StringRes
import org.predatoros.updater.data.Update
import org.predatoros.updater.updates.action.UpdateActions

data class UpdateItemState(
    val downloadId: String,
    val timestamp: Long = 0L,
    val isLocal: Boolean,

    val buildDate: String,
    val buildVersion: String,
    val status: String,

    val fileSize: String,
    val isIncremental: Boolean = false,
    val isBusy: Boolean = false,
    val isWaitingForReboot: Boolean = false,
    val patchSizeLabel: String? = null,
    val fullSizeLabel: String? = null,
    val androidUpdateInfo: String,
    val securityUpdate: String,
    @param:StringRes val installNote: Int,

    val progress: ProgressState?,
    val actions: UpdateActions,
) {
    val hasPackageChoice: Boolean
        get() = patchSizeLabel != null && fullSizeLabel != null

    val stableKey: String
        get() = if (downloadId == Update.LOCAL_ID) Update.LOCAL_ID else "release_$timestamp"
}

sealed interface ProgressState {
    data class Determinate(
        val percent: Float,
        val downloadedSize: String,
        val eta: String,
    ) : ProgressState

    data object Indeterminate : ProgressState
}
