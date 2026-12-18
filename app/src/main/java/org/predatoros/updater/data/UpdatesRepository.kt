/*
 * SPDX-FileCopyrightText: The LineageOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.predatoros.updater.data

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import org.predatoros.updater.data.source.local.UpdatesLocalDataSource
import org.predatoros.updater.data.source.network.NetworkUpdate
import org.predatoros.updater.data.source.network.ReleasePackageOptions
import org.predatoros.updater.data.source.network.UpdatesNetworkDataSource
import org.predatoros.updater.data.source.network.releasePackageOptions
import org.predatoros.updater.data.source.network.toUpdate
import org.predatoros.updater.deviceinfo.DeviceInfoUtils
import org.predatoros.updater.notifications.NotificationHelper
import org.predatoros.updater.util.NetworkMonitor
import java.io.IOException

private const val TAG = "UpdatesRepository"

class UpdatesRepository(
    private val networkMonitor: NetworkMonitor,
    private val notificationHelper: NotificationHelper,
    private val networkDataSource: UpdatesNetworkDataSource,
    private val localDataSource: UpdatesLocalDataSource,
    private val preferFullOta: suspend () -> Boolean = { false },
    private val blockedIncrementalIds: () -> Set<String> = { emptySet() },
    private val getLastNotifiedDownloadId: suspend () -> String? = { null },
    private val setLastNotifiedDownloadId: suspend (String) -> Unit = {},
) {
    @Volatile
    private var cachedNetworkFeed: List<NetworkUpdate> = emptyList()

    private val _releasePackageOptions =
        MutableStateFlow<Map<Long, ReleasePackageOptions>>(emptyMap())
    val releasePackageOptions: StateFlow<Map<Long, ReleasePackageOptions>> =
        _releasePackageOptions.asStateFlow()

    fun observeLocalUpdates(): Flow<List<Update>> =
        localDataSource.observeUpdates().map { updates ->
            updates.filter { update ->
                update.downloadId == Update.LOCAL_ID || !isAlreadyInstalled(update)
            }
        }

    /**
     * Removes any online updates stored in Room that are already installed (or older than the
     * running build, unless downgrading is enabled). Called on startup so an installed update
     * disappears immediately after reboot.
     */
    suspend fun pruneInstalledUpdates() {
        withContext(Dispatchers.IO) {
            localDataSource.getUpdates()
                .filter { it.downloadId != Update.LOCAL_ID && isAlreadyInstalled(it) }
                .forEach { stale ->
                    stale.file?.delete()
                    localDataSource.removeUpdate(stale.downloadId)
                }
        }
    }

    /**
     * Re-applies the user's Patch vs Full package preference against the cached server feed
     * (or fetches fresh metadata if none is cached yet).
     */
    suspend fun reapplyPackagePreference(preferFull: Boolean) {
        val rawFeed = cachedNetworkFeed
        if (rawFeed.isEmpty()) {
            if (networkMonitor.currentNetworkState.isOnline) {
                fetchUpdates(notifyNew = false)
            }
            return
        }
        syncFeed(rawFeed, preferFull, notifyNew = false)
    }

    /**
     * Fetches available updates from the server, syncs the local database, and posts a
     * notification if new updates are found. Callers observe [observeLocalUpdates] for results —
     * Room only emits when the stored data actually changes.
     *
     * @param notifyNew whether to post a system notification when unseen updates are discovered.
     * @return the timestamp of the fetch, or null if skipped due to no network.
     * @throws IOException on network or HTTP errors.
     * @throws SerializationException if the response cannot be parsed.
     */
    suspend fun fetchUpdates(notifyNew: Boolean = true): Long? {
        val online = if (notifyNew) {
            networkMonitor.hasInternetCapability
        } else {
            networkMonitor.currentNetworkState.isOnline
        }
        if (!online) return null

        val rawFeed = withContext(Dispatchers.IO) {
            networkDataSource.fetchUpdates()
        }
        cachedNetworkFeed = rawFeed

        val preferFull = preferFullOta()
        syncFeed(rawFeed, preferFull, notifyNew = notifyNew)

        return System.currentTimeMillis()
    }

    private suspend fun syncFeed(
        rawFeed: List<NetworkUpdate>,
        preferFull: Boolean,
        notifyNew: Boolean,
    ) {
        val currentIncremental = DeviceInfoUtils.buildVersionIncremental
        val blocked = blockedIncrementalIds()

        val optionsMap = rawFeed.associate { raw ->
            raw.datetime to raw.releasePackageOptions(currentIncremental, blocked)
        }
        _releasePackageOptions.value = optionsMap

        val networkUpdates = rawFeed
            .mapNotNull { it.toUpdate(currentIncremental, blocked, preferFull) }
            .filter { filterUpdates(it) }

        val networkIds = networkUpdates.map { it.downloadId }.toSet()

        val localUpdates = withContext(Dispatchers.IO) {
            localDataSource.getUpdates()
        }.associateBy { it.downloadId }

        val latestUpdate = networkUpdates.maxByOrNull { it.timestamp }
        if (latestUpdate != null) {
            val lastNotifiedId = getLastNotifiedDownloadId()
            if (notifyNew) {
                if (latestUpdate.downloadId != lastNotifiedId) {
                    val posted = notificationHelper.showNewUpdatesNotification(latestUpdate)
                    if (posted) {
                        setLastNotifiedDownloadId(latestUpdate.downloadId)
                    } else {
                        Log.w(TAG, "Skipped OTA notification because notifications are disabled")
                    }
                }
            } else {
                // User fetched directly inside the app and can see the update on screen.
                if (latestUpdate.downloadId != lastNotifiedId) {
                    setLastNotifiedDownloadId(latestUpdate.downloadId)
                }
            }
        }

        withContext(Dispatchers.IO) {
            // Merge local state into each network update and upsert into the DB.
            // Room's observeUpdates() Flow will emit automatically if anything changed.
            networkUpdates.forEach { networkUpdate ->
                val local = localUpdates[networkUpdate.downloadId]
                val update = if (local != null && local.status.persistentStatus > 0) {
                    networkUpdate.copy(status = local.status, file = local.file)
                } else {
                    networkUpdate
                }
                localDataSource.addUpdate(update)
            }

            // Delete temp files and DB entries for updates no longer advertised by the server
            // or already installed on this device (also runs when networkUpdates is empty!).
            localUpdates.values.filter {
                it.downloadId != Update.LOCAL_ID &&
                    ((it.downloadId !in networkIds && it.downloadUrl != null) ||
                        isAlreadyInstalled(it))
            }.forEach {
                it.file?.delete()
                localDataSource.removeUpdate(it.downloadId)
            }
        }
    }

    private fun isAlreadyInstalled(update: Update): Boolean {
        if (DeviceInfoUtils.isDowngradingAllowed) return false
        return update.timestamp <= DeviceInfoUtils.buildDateTimestamp
    }

    private fun filterUpdates(update: Update): Boolean {
        if (isAlreadyInstalled(update)) {
            Log.d(TAG, "${update.name} is not newer than the current build")
            return false
        }

        if (update.osSdkLevel < DeviceInfoUtils.sdkLevel) {
            Log.d(TAG, "${update.name} is older than current Android version")
            return false
        }

        if (!update.type.equals(DeviceInfoUtils.releaseType, ignoreCase = true)) {
            Log.d(TAG, "${update.name} has type ${update.type}")
            return false
        }
        return true
    }
}
