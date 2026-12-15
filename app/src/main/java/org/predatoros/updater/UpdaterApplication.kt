/*
 * SPDX-FileCopyrightText: The LineageOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.predatoros.updater

import android.app.Application
import com.android.settingslib.spa.framework.common.SettingsPageProviderRepository
import com.android.settingslib.spa.framework.common.SpaEnvironment
import com.android.settingslib.spa.framework.common.SpaEnvironmentFactory
import kotlinx.coroutines.MainScope
import org.predatoros.updater.data.AppStateRepository
import org.predatoros.updater.data.UpdatesRepository
import org.predatoros.updater.data.UserPreferencesRepository
import org.predatoros.updater.data.source.local.UpdatesDatabase
import org.predatoros.updater.data.source.local.UpdatesLocalDataSource
import org.predatoros.updater.data.source.network.UpdatesNetworkDataSource
import org.predatoros.updater.misc.IncrementalBlocklist
import org.predatoros.updater.notifications.NotificationHelper
import org.predatoros.updater.updatescheck.UpdatesCheckWorker
import org.predatoros.updater.util.BatteryMonitor
import org.predatoros.updater.util.NetworkMonitor

class UpdaterApplication : Application() {
    private val coroutineScope = MainScope()
    private val database by lazy { UpdatesDatabase.getInstance(applicationContext) }
    private val networkDataSource by lazy { UpdatesNetworkDataSource(applicationContext) }
    private val localDataSource by lazy { UpdatesLocalDataSource(database.updateDao()) }


    val batteryMonitor by lazy {
        BatteryMonitor(applicationContext, coroutineScope, userPreferencesRepository)
    }
    val networkMonitor by lazy { NetworkMonitor(applicationContext, coroutineScope) }
    val notificationHelper by lazy { NotificationHelper(applicationContext) }
    val appStateRepository by lazy { AppStateRepository(applicationContext) }
    val userPreferencesRepository by lazy { UserPreferencesRepository(applicationContext) }
    val updatesRepository by lazy {
        UpdatesRepository(
            networkMonitor = networkMonitor,
            notificationHelper = notificationHelper,
            networkDataSource = networkDataSource,
            localDataSource = localDataSource,
            preferFullOta = { userPreferencesRepository.getPreferFullOta() },
            blockedIncrementalIds = { IncrementalBlocklist.get(applicationContext) },
            getLastNotifiedDownloadId = { appStateRepository.getLastNotifiedDownloadId() },
            setLastNotifiedDownloadId = { appStateRepository.setLastNotifiedDownloadId(it) },
        )
    }

    override fun onCreate() {
        super.onCreate()
        notificationHelper.setUpNotificationChannels()
        UpdatesCheckWorker.schedulePeriodicCheck(this)
        SpaEnvironmentFactory.reset(object : SpaEnvironment(applicationContext) {
            override val pageProviderRepository = lazy {
                SettingsPageProviderRepository(emptyList())
            }

            override val isSpaExpressiveEnabled = true
        })
    }
}
