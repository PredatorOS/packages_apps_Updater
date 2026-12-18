/*
 * SPDX-FileCopyrightText: The LineageOS Project
 * SPDX-FileCopyrightText: The PredatorOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.predatoros.updater.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.predatoros.updater.deviceinfo.DeviceInfoUtils
import java.io.IOException
import kotlin.time.Duration.Companion.seconds

private const val APP_STATE_DATASTORE_NAME = "app_state"

private val Context.appStatePreferencesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = APP_STATE_DATASTORE_NAME,
    corruptionHandler = ReplaceFileCorruptionHandler {
        emptyPreferences()
    },
)

private object AppStatePreferencesKeys {
    val LAST_CHECKED_TIMESTAMP = longPreferencesKey("last_checked_timestamp")
    val LAST_NOTIFIED_DOWNLOAD_ID = stringPreferencesKey("last_notified_download_id")
}

class AppStateRepository(context: Context) {
    private val appState = context.applicationContext.appStatePreferencesDataStore
    private val appStateFlow = appState.data.catch { exception ->
        if (exception is IOException) emit(emptyPreferences()) else throw exception
    }

    val lastCheckedTimestampFlow: Flow<Long> = appStateFlow.map { preferences ->
        preferences[AppStatePreferencesKeys.LAST_CHECKED_TIMESTAMP]
            ?: DeviceInfoUtils.buildDateTimestamp.seconds.inWholeMilliseconds
    }

    suspend fun getLastCheckedTimestamp(): Long = lastCheckedTimestampFlow.first()

    suspend fun setLastCheckedTimestamp(timestamp: Long) {
        appState.edit { preferences ->
            preferences[AppStatePreferencesKeys.LAST_CHECKED_TIMESTAMP] = timestamp
        }
    }

    suspend fun getLastNotifiedDownloadId(): String? =
        appStateFlow.map { it[AppStatePreferencesKeys.LAST_NOTIFIED_DOWNLOAD_ID] }.first()

    suspend fun setLastNotifiedDownloadId(downloadId: String) {
        appState.edit { preferences ->
            preferences[AppStatePreferencesKeys.LAST_NOTIFIED_DOWNLOAD_ID] = downloadId
        }
    }
}
