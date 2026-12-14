/*
 * SPDX-FileCopyrightText: The LineageOS Project
 * SPDX-FileCopyrightText: The PredatorOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.predatoros.updater

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.android.settingslib.spa.framework.compose.LocalNavController
import com.android.settingslib.spa.framework.compose.NavControllerWrapper
import com.android.settingslib.spa.framework.theme.SettingsTheme
import com.android.settingslib.spa.widget.scaffold.MoreOptionsAction
import org.predatoros.updater.controller.UpdaterController
import org.predatoros.updater.data.Update
import org.predatoros.updater.data.UpdateStatus
import org.predatoros.updater.data.source.network.ReleasePackageOptions
import org.predatoros.updater.deviceinfo.DeviceInfoBanner
import org.predatoros.updater.preferences.PreferencesActivity
import org.predatoros.updater.ui.DonateDialog
import org.predatoros.updater.ui.InstallProgressScreen
import org.predatoros.updater.ui.SourceChangelogDialog
import org.predatoros.updater.ui.predatorBackdropBrush
import org.predatoros.updater.updates.UpdateList
import org.predatoros.updater.updates.action.AlertDialogState
import org.predatoros.updater.updates.action.UpdateActionDialog
import org.predatoros.updater.updates.action.UpdateActionHandler
import org.predatoros.updater.updates.state.UpdateItemStateMapper
import org.predatoros.updater.updatescheck.UpdatesCheck
import org.predatoros.updater.updatescheck.UpdatesCheckModel
import org.predatoros.updater.updatescheck.rememberUpdatesCheckUiState

abstract class UpdatesScaffoldActivity : ComponentActivity() {
    private val viewModel by viewModels<UpdatesViewModel>()
    private var activeUpdaterController: UpdaterController? by mutableStateOf(null)
    private var controllerStateVersion: Int by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
    }

    protected fun setupCompose() {
        setContent {
            val navController = remember {
                object : NavControllerWrapper {
                    override fun navigate(route: String, popUpCurrent: Boolean) {}
                    override fun navigateBack() = finish()
                }
            }

            CompositionLocalProvider(LocalNavController provides navController) {
                SettingsTheme {
                    val uiState by viewModel.uiState.collectAsState()
                    UpdatesScaffoldContent(
                        uiState = uiState,
                        updaterController = activeUpdaterController,
                        controllerStateVersion = controllerStateVersion,
                        onRefreshClick = { onRefreshClick() },
                        onLocalUpdateClick = { onLocalUpdateClick() },
                        onPreferencesClick = {
                            startActivity(
                                Intent(
                                    this@UpdatesScaffoldActivity,
                                    PreferencesActivity::class.java,
                                )
                            )
                        },
                        onSelectPackageMode = { preferFull ->
                            viewModel.setPreferFullOta(preferFull)
                        },
                        onControllerStateChanged = { notifyControllerStateChanged() },
                    )
                }
            }
        }
    }

    protected fun setUpdaterController(controller: UpdaterController?) {
        activeUpdaterController = controller
        notifyControllerStateChanged()
    }

    protected fun notifyControllerStateChanged() {
        controllerStateVersion++
    }

    open fun onRefreshClick() {}
    open fun onLocalUpdateClick() {}
    open fun exportUpdate(update: Update) {}
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun UpdatesScaffoldContent(
    uiState: UpdatesViewModel.UiState,
    updaterController: UpdaterController?,
    controllerStateVersion: Int,
    onRefreshClick: () -> Unit,
    onLocalUpdateClick: () -> Unit,
    onPreferencesClick: () -> Unit,
    onSelectPackageMode: (preferFull: Boolean) -> Unit,
    onControllerStateChanged: () -> Unit,
) {
    val title = getTitleForUpdateStatus(uiState.updates)

    val installingUpdate = remember(uiState.updates, updaterController, controllerStateVersion) {
        val controller = updaterController ?: return@remember null
        uiState.updates.firstNotNullOfOrNull { update ->
            controller.getUpdate(update.downloadId)?.takeIf {
                it.status == UpdateStatus.INSTALLING ||
                    it.status == UpdateStatus.INSTALLATION_SUSPENDED
            }
        }
    }
    if (installingUpdate != null) {
        InstallProgressScreen(
            version = installingUpdate.version,
            installProgress = installingUpdate.installProgress,
            isFinalizing = installingUpdate.isFinalizing,
            modifier = Modifier.fillMaxSize(),
        )
        return
    }

    val actionDialogState = remember { mutableStateOf<AlertDialogState?>(null) }
    actionDialogState.value?.let { dialog ->
        UpdateActionDialog(
            dialog = dialog,
            onDismiss = { actionDialogState.value = null },
        )
    }

    var showDonateDialog by remember { mutableStateOf(false) }
    if (showDonateDialog) {
        DonateDialog(onDismiss = { showDonateDialog = false })
    }

    var showChangelogDialog by remember { mutableStateOf(false) }
    if (showChangelogDialog) {
        SourceChangelogDialog(onDismiss = { showChangelogDialog = false })
    }

    val context = LocalContext.current
    val activity = context as UpdatesScaffoldActivity
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    LaunchedEffect(title) { activity.title = title }

    Box(modifier = Modifier.fillMaxSize().background(predatorBackdropBrush())) {
        Scaffold(
            modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets.safeDrawing,
            topBar = {
                LargeTopAppBar(
                    title = {
                        Text(
                            text = title,
                            fontWeight = FontWeight.SemiBold,
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = { activity.finish() }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(R.string.navigate_up),
                            )
                        }
                    },
                    actions = {
                        IconButton(onClick = { showChangelogDialog = true }) {
                            Icon(
                                imageVector = Icons.Rounded.History,
                                contentDescription = stringResource(R.string.show_changelog),
                            )
                        }
                        UpdaterOverflowMenu(
                            onChangelogClick = { showChangelogDialog = true },
                            onDonateClick = { showDonateDialog = true },
                            onLocalUpdateClick = onLocalUpdateClick,
                            onPreferencesClick = onPreferencesClick,
                        )
                    },
                    colors = TopAppBarDefaults.largeTopAppBarColors(
                        containerColor = Color.Transparent,
                        scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                    ),
                    scrollBehavior = scrollBehavior,
                )
            },
        ) { paddingValues ->
            if (isWideScreen()) {
                WideUpdatesScaffold(
                    paddingValues = paddingValues,
                    updatesCheckModel = uiState.updatesCheckModel,
                    updates = uiState.updates,
                    releaseOptions = uiState.releaseOptions,
                    updaterController = updaterController,
                    controllerStateVersion = controllerStateVersion,
                    showDialog = { actionDialogState.value = it },
                    onControllerStateChanged = onControllerStateChanged,
                    onRefreshClick = onRefreshClick,
                    onSelectPackageMode = onSelectPackageMode,
                    onDonateClick = { showDonateDialog = true },
                )
            } else {
                UpdatesScaffold(
                    paddingValues = paddingValues,
                    updatesCheckModel = uiState.updatesCheckModel,
                    updates = uiState.updates,
                    releaseOptions = uiState.releaseOptions,
                    updaterController = updaterController,
                    controllerStateVersion = controllerStateVersion,
                    showDialog = { actionDialogState.value = it },
                    onControllerStateChanged = onControllerStateChanged,
                    onRefreshClick = onRefreshClick,
                    onSelectPackageMode = onSelectPackageMode,
                    onDonateClick = { showDonateDialog = true },
                )
            }
        }
    }
}

@Composable
private fun UpdaterOverflowMenu(
    onChangelogClick: () -> Unit,
    onDonateClick: () -> Unit,
    onLocalUpdateClick: () -> Unit,
    onPreferencesClick: () -> Unit,
) {
    val context = LocalContext.current
    MoreOptionsAction {
        MenuItem(text = stringResource(R.string.show_changelog)) { onChangelogClick() }
        MenuItem(text = stringResource(R.string.donate_title)) { onDonateClick() }
        MenuItem(text = stringResource(R.string.report_issues)) {
            val url = context.getString(R.string.report_issue_url)
            context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri()))
        }
        MenuItem(text = stringResource(R.string.local_update_import)) { onLocalUpdateClick() }
        MenuItem(text = stringResource(R.string.menu_preferences)) { onPreferencesClick() }
    }
}

@Composable
private fun WideUpdatesScaffold(
    paddingValues: PaddingValues,
    updatesCheckModel: UpdatesCheckModel,
    updates: List<Update>,
    releaseOptions: Map<Long, ReleasePackageOptions>,
    updaterController: UpdaterController?,
    controllerStateVersion: Int,
    showDialog: (AlertDialogState) -> Unit,
    onControllerStateChanged: () -> Unit,
    onRefreshClick: () -> Unit,
    onSelectPackageMode: (preferFull: Boolean) -> Unit,
    onDonateClick: () -> Unit,
) {
    val layoutDirection = LocalLayoutDirection.current
    val updatesCheckUiState = rememberUpdatesCheckUiState(updatesCheckModel.state)

    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(
                top = paddingValues.calculateTopPadding(),
                start = paddingValues.calculateStartPadding(layoutDirection),
                end = paddingValues.calculateEndPadding(layoutDirection),
                bottom = paddingValues.calculateBottomPadding(),
            ),
    ) {
        DeviceInfoBanner(
            onDonateClick = onDonateClick,
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .verticalScroll(rememberScrollState()),
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
        ) {
            UpdateListSection(
                updates = updates,
                releaseOptions = releaseOptions,
                updaterController = updaterController,
                controllerStateVersion = controllerStateVersion,
                isUpdatesCheckStatusVisible = updatesCheckUiState.isStatusVisible,
                showDialog = showDialog,
                onControllerStateChanged = onControllerStateChanged,
                onSelectPackageMode = onSelectPackageMode,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
            )
            UpdatesCheck(
                model = updatesCheckModel,
                uiState = updatesCheckUiState,
                onCheckClick = onRefreshClick,
            )
        }
    }
}

@Composable
private fun UpdatesScaffold(
    paddingValues: PaddingValues,
    updatesCheckModel: UpdatesCheckModel,
    updates: List<Update>,
    releaseOptions: Map<Long, ReleasePackageOptions>,
    updaterController: UpdaterController?,
    controllerStateVersion: Int,
    showDialog: (AlertDialogState) -> Unit,
    onControllerStateChanged: () -> Unit,
    onRefreshClick: () -> Unit,
    onSelectPackageMode: (preferFull: Boolean) -> Unit,
    onDonateClick: () -> Unit,
) {
    val updatesCheckUiState = rememberUpdatesCheckUiState(updatesCheckModel.state)

    Column(
        Modifier
            .fillMaxSize()
            .padding(paddingValues),
    ) {
        // At least a screen tall, so the list below the banner can centre its empty state.
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .heightIn(min = maxHeight),
            ) {
                DeviceInfoBanner(onDonateClick = onDonateClick)
                UpdateListSection(
                    updates = updates,
                    releaseOptions = releaseOptions,
                    updaterController = updaterController,
                    controllerStateVersion = controllerStateVersion,
                    isUpdatesCheckStatusVisible = updatesCheckUiState.isStatusVisible,
                    showDialog = showDialog,
                    onControllerStateChanged = onControllerStateChanged,
                    onSelectPackageMode = onSelectPackageMode,
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                )
            }
        }
        UpdatesCheck(
            model = updatesCheckModel,
            uiState = updatesCheckUiState,
            onCheckClick = onRefreshClick,
        )
    }
}

@Composable
private fun UpdateListSection(
    updates: List<Update>,
    releaseOptions: Map<Long, ReleasePackageOptions>,
    updaterController: UpdaterController?,
    controllerStateVersion: Int,
    isUpdatesCheckStatusVisible: Boolean,
    showDialog: (AlertDialogState) -> Unit,
    onControllerStateChanged: () -> Unit,
    onSelectPackageMode: (preferFull: Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val activity = context as UpdatesScaffoldActivity
    val networkMonitor =
        remember { (context.applicationContext as UpdaterApplication).networkMonitor }
    val networkState by networkMonitor.networkState.collectAsState(
        initial = networkMonitor.currentNetworkState,
    )
    val userPreferencesRepository =
        remember { (context.applicationContext as UpdaterApplication).userPreferencesRepository }
    val streamUpdatesEnabled by userPreferencesRepository.streamUpdatesFlow.collectAsState(
        initial = true,
    )

    val updateItems = remember(
        updates,
        releaseOptions,
        updaterController,
        networkState,
        streamUpdatesEnabled,
        controllerStateVersion,
    ) {
        val controller = updaterController ?: return@remember emptyList()
        val mapper = UpdateItemStateMapper(context, controller, streamUpdatesEnabled)
        updates.map { update ->
            val resolved = controller.getUpdate(update.downloadId) ?: update
            mapper.map(resolved, networkState, releaseOptions[resolved.timestamp])
        }
    }

    val actionHandler = remember(updaterController) {
        updaterController?.let { controller ->
            UpdateActionHandler(
                activity = activity,
                updaterController = controller,
                exportUpdate = { update -> activity.exportUpdate(update) },
                showDialog = showDialog,
            )
        }
    }

    UpdateList(
        items = updateItems,
        isUpdatesCheckStatusVisible = isUpdatesCheckStatusVisible,
        onAction = { action, downloadId ->
            val controller = updaterController ?: return@UpdateList
            val update = controller.getUpdate(downloadId) ?: return@UpdateList
            actionHandler?.perform(action, update)
            onControllerStateChanged()
        },
        onSelectPackageMode = onSelectPackageMode,
        modifier = modifier,
    )
}

@Composable
private fun isWideScreen(): Boolean {
    val minWideScreenWidth = 600.dp
    val density = LocalDensity.current
    val windowSize = LocalWindowInfo.current.containerSize

    return with(density) { windowSize.width.toDp() >= minWideScreenWidth }
}

@Composable
private fun getTitleForUpdateStatus(updates: List<Update>): String = when {
    updates.any { it.status == UpdateStatus.UPDATED_NEED_REBOOT } ->
        stringResource(R.string.installing_update_finished)

    updates.any { it.status == UpdateStatus.INSTALLATION_FAILED } ->
        stringResource(R.string.installing_update_error)

    updates.any {
        it.status == UpdateStatus.INSTALLING ||
            it.status == UpdateStatus.INSTALLATION_SUSPENDED
    } -> stringResource(R.string.installing_update)

    else -> stringResource(R.string.display_name)
}
