/*
 * SPDX-FileCopyrightText: The LineageOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.predatoros.updater

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.asLiveData
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.predatoros.updater.data.Update
import org.predatoros.updater.data.source.network.ReleasePackageOptions
import org.predatoros.updater.updatescheck.UpdatesCheckModel
import org.predatoros.updater.updatescheck.UpdatesCheckState

private const val TAG = "UpdatesViewModel"

class UpdatesViewModel(
    application: Application,
) : AndroidViewModel(application) {
    data class UiState(
        val updates: List<Update> = emptyList(),
        val releaseOptions: Map<Long, ReleasePackageOptions> = emptyMap(),
        val preferFullOta: Boolean = false,
        val isCheckingForUpdates: Boolean = false,
        val isOnline: Boolean = true,
        val lastCheckedTimestamp: Long = 0L,
        val hasUpdateCheckFailed: Boolean = false,
    ) {
        val updatesCheckModel = UpdatesCheckModel(
            state = when {
                isCheckingForUpdates -> UpdatesCheckState.Checking
                !isOnline -> UpdatesCheckState.NoInternet
                hasUpdateCheckFailed -> UpdatesCheckState.Error
                else -> UpdatesCheckState.Idle
            },
            lastCheckedTimestamp = lastCheckedTimestamp,
            canCheckForUpdates = isOnline && !isCheckingForUpdates,
        )
    }

    private val _uiState = MutableStateFlow(UiState())
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()
    val uiStateLive: LiveData<UiState> = _uiState.asLiveData()

    private val updaterApplication = getApplication<UpdaterApplication>()
    private val repository = updaterApplication.updatesRepository
    private val appStateRepository = updaterApplication.appStateRepository
    private val userPreferencesRepository = updaterApplication.userPreferencesRepository
    private val networkMonitor = updaterApplication.networkMonitor

    init {
        viewModelScope.launch {
            repository.pruneInstalledUpdates()
        }

        viewModelScope.launch {
            appStateRepository.lastCheckedTimestampFlow.collect { ts ->
                _uiState.update { it.copy(lastCheckedTimestamp = ts) }
            }
        }

        viewModelScope.launch {
            repository.observeLocalUpdates().collect { updates ->
                _uiState.update { it.copy(updates = updates) }
            }
        }

        viewModelScope.launch {
            repository.releasePackageOptions.collect { options ->
                _uiState.update { it.copy(releaseOptions = options) }
            }
        }

        viewModelScope.launch {
            userPreferencesRepository.preferFullOtaFlow
                .distinctUntilChanged()
                .onEach { preferFull ->
                    _uiState.update { it.copy(preferFullOta = preferFull) }
                }
                .drop(1)
                .collect { preferFull ->
                    try {
                        repository.reapplyPackagePreference(preferFull)
                    } catch (e: Exception) {
                        Log.e(TAG, "Failed to reapply package preference", e)
                    }
                }
        }

        viewModelScope.launch {
            networkMonitor.networkState
                .distinctUntilChangedBy { it.isOnline }
                .onEach { networkState ->
                    _uiState.update { it.copy(isOnline = networkState.isOnline) }
                }
                .filter { it.isOnline }
                .collect { fetchUpdates() }
        }
    }

    fun setPreferFullOta(preferFull: Boolean) {
        viewModelScope.launch {
            userPreferencesRepository.setPreferFullOta(preferFull)
        }
    }

    fun fetchUpdates() {
        if (_uiState.value.isCheckingForUpdates) return

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isCheckingForUpdates = true,
                    hasUpdateCheckFailed = false,
                )
            }
            try {
                val fetchedAt = repository.fetchUpdates(notifyNew = false)
                fetchedAt?.let { fetchedAt ->
                    appStateRepository.setLastCheckedTimestamp(fetchedAt)
                }
                _uiState.update { it.copy(isCheckingForUpdates = false) }
            } catch (e: Exception) {
                Log.e(TAG, "Failed to fetch updates", e)
                _uiState.update {
                    it.copy(
                        isCheckingForUpdates = false,
                        hasUpdateCheckFailed = true,
                    )
                }
            }
        }
    }
}
