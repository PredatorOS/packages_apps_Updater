/*
 * SPDX-FileCopyrightText: The LineageOS Project
 * SPDX-FileCopyrightText: The PredatorOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.predatoros.updater.updates

import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.android.settingslib.spa.debug.UiModePreviews
import com.android.settingslib.spa.framework.theme.SettingsTheme
import org.predatoros.updater.R
import org.predatoros.updater.ui.PredatorCardShape
import org.predatoros.updater.ui.PredatorPillBadge
import org.predatoros.updater.ui.PredatorPillShape
import org.predatoros.updater.ui.PredatorTileShape
import org.predatoros.updater.ui.predatorCard
import org.predatoros.updater.updates.action.UpdateAction
import org.predatoros.updater.updates.action.UpdateActionType
import org.predatoros.updater.updates.action.UpdateActions
import org.predatoros.updater.updates.button.ActionBar
import org.predatoros.updater.updates.button.ActionBarButton
import org.predatoros.updater.updates.state.ProgressState
import org.predatoros.updater.updates.state.UpdateItemState

private val HeaderIconBoxSize = 44.dp
private val HeaderIconShape = RoundedCornerShape(14.dp)
private val SwitcherOuterShape = RoundedCornerShape(16.dp)
private val SwitcherSegmentShape = RoundedCornerShape(12.dp)
private val CalloutShape = RoundedCornerShape(14.dp)

@Composable
fun UpdateItem(
    state: UpdateItemState,
    expanded: Boolean,
    onExpandToggle: (() -> Unit)?,
    onAction: (UpdateAction) -> Unit,
    onSelectPackageMode: (preferFull: Boolean) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val colorScheme = MaterialTheme.colorScheme

    key(state.stableKey) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .predatorCard(
                    shape = PredatorCardShape,
                    containerColor = colorScheme.surfaceContainerHigh,
                    borderColor = colorScheme.primary.copy(alpha = 0.28f),
                ),
        ) {
            // Card Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (onExpandToggle != null) {
                            Modifier.clickable(onClick = onExpandToggle)
                        } else {
                            Modifier
                        },
                    )
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(HeaderIconBoxSize)
                        .clip(HeaderIconShape)
                        .background(colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    val icon = when {
                        state.isLocal -> Icons.Rounded.Archive
                        state.isIncremental -> Icons.Rounded.Bolt
                        else -> Icons.Rounded.SystemUpdate
                    }
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp),
                        tint = colorScheme.onPrimaryContainer,
                    )
                }

                Spacer(Modifier.width(14.dp))

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = state.buildVersion,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val subtitle = buildString {
                        append(state.buildDate)
                        if (state.status.isNotEmpty()) {
                            append(" · ")
                            append(state.status)
                        }
                    }
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (state.status.isNotEmpty()) {
                            colorScheme.primary
                        } else {
                            colorScheme.onSurfaceVariant
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Spacer(Modifier.width(8.dp))

                PredatorPillBadge(
                    text = stringResource(
                        if (state.isIncremental) R.string.badge_patch else R.string.badge_full,
                    ),
                    containerColor = if (state.isIncremental) {
                        colorScheme.primaryContainer
                    } else {
                        colorScheme.secondaryContainer
                    },
                    contentColor = if (state.isIncremental) {
                        colorScheme.onPrimaryContainer
                    } else {
                        colorScheme.onSecondaryContainer
                    },
                )

                if (onExpandToggle != null) {
                    Spacer(Modifier.width(4.dp))
                    Icon(
                        imageVector = if (expanded) {
                            Icons.Rounded.ExpandLess
                        } else {
                            Icons.Rounded.ExpandMore
                        },
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                        tint = colorScheme.onSurfaceVariant,
                    )
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 18.dp, end = 18.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    // Option A: Inline Patch vs Full segmented switcher
                    if (state.hasPackageChoice && state.progress == null && !state.isWaitingForReboot) {
                        PackageModeSwitcher(
                            isIncremental = state.isIncremental,
                            patchSize = state.patchSizeLabel.orEmpty(),
                            fullSize = state.fullSizeLabel.orEmpty(),
                            enabled = !state.isBusy,
                            onSelectPreferFull = onSelectPackageMode,
                        )
                    }

                    when (val progress = state.progress) {
                        is ProgressState.Determinate -> {
                            DeterminateProgressSection(progress = progress)
                        }

                        ProgressState.Indeterminate -> {
                            LinearProgressIndicator(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(PredatorPillShape),
                                color = colorScheme.primary,
                                trackColor = colorScheme.surfaceContainerHighest,
                            )
                        }

                        null -> {
                            if (state.isWaitingForReboot) {
                                ReadyToRebootBanner()
                            } else {
                                MetadataTileBlock(state = state)
                                InstallNoteBanner(installNote = state.installNote)
                            }
                        }
                    }

                    ActionBar(
                        buttons = listOfNotNull(
                            state.actions.primary.toActionBarButton(
                                context = context,
                                onAction = onAction,
                                isPrimary = true,
                            ),
                            state.actions.secondary?.toActionBarButton(
                                context = context,
                                onAction = onAction,
                            ),
                        ),
                        menuContent = if (state.actions.overflow.isEmpty()) {
                            null
                        } else {
                            {
                                state.actions.overflow.forEach { action ->
                                    MenuItem(
                                        text = action.type.title(context),
                                        enabled = action.enabled,
                                    ) {
                                        onAction(action)
                                    }
                                }
                            }
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun PackageModeSwitcher(
    isIncremental: Boolean,
    patchSize: String,
    fullSize: String,
    enabled: Boolean,
    onSelectPreferFull: (preferFull: Boolean) -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.5f)
            .clip(SwitcherOuterShape)
            .background(colorScheme.surfaceContainerHighest)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        PackageModeSegment(
            icon = Icons.Rounded.Bolt,
            label = stringResource(R.string.package_chip_patch, patchSize),
            selected = isIncremental,
            enabled = enabled,
            onClick = { if (!isIncremental) onSelectPreferFull(false) },
            modifier = Modifier.weight(1f),
        )
        PackageModeSegment(
            icon = Icons.Rounded.CloudDownload,
            label = stringResource(R.string.package_chip_full, fullSize),
            selected = !isIncremental,
            enabled = enabled,
            onClick = { if (isIncremental) onSelectPreferFull(true) },
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun PackageModeSegment(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val backgroundColor by animateColorAsState(
        targetValue = if (selected) colorScheme.primary else Color.Transparent,
        label = "segmentBg",
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) colorScheme.onPrimary else colorScheme.onSurfaceVariant,
        label = "segmentFg",
    )

    Row(
        modifier = modifier
            .clip(SwitcherSegmentShape)
            .background(backgroundColor)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
            tint = contentColor,
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun DeterminateProgressSection(progress: ProgressState.Determinate) {
    val colorScheme = MaterialTheme.colorScheme
    val fraction by animateFloatAsState(
        targetValue = (progress.percent / 100f).coerceIn(0f, 1f),
        label = "itemProgress",
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(PredatorTileShape)
            .background(colorScheme.surfaceContainer)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Bottom,
        ) {
            Text(
                text = buildAnnotatedString {
                    withStyle(
                        MaterialTheme.typography.headlineSmall
                            .copy(fontWeight = FontWeight.Bold)
                            .toSpanStyle(),
                    ) {
                        append(progress.percent.toInt().toString())
                    }
                    append("%")
                },
                color = colorScheme.primary,
                modifier = Modifier.alignByBaseline(),
            )

            if (progress.downloadedSize.isNotEmpty()) {
                Text(
                    text = " · ${progress.downloadedSize}",
                    style = MaterialTheme.typography.bodySmall,
                    color = colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .weight(1f)
                        .alignByBaseline(),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            } else {
                Spacer(Modifier.weight(1f))
            }

            if (progress.eta.isNotEmpty()) {
                Text(
                    text = progress.eta,
                    style = MaterialTheme.typography.labelMedium,
                    color = colorScheme.onSurfaceVariant,
                    modifier = Modifier.alignByBaseline(),
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(PredatorPillShape)
                .background(colorScheme.surfaceContainerHighest),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction)
                    .fillMaxHeight()
                    .clip(PredatorPillShape)
                    .background(colorScheme.primary),
            )
        }
    }
}

@Composable
private fun MetadataTileBlock(state: UpdateItemState) {
    val colorScheme = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(PredatorTileShape)
            .background(colorScheme.surfaceContainer)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        MetaRow(
            icon = Icons.Rounded.Storage,
            text = stringResource(
                if (state.isIncremental) {
                    R.string.list_update_size_incremental
                } else {
                    R.string.list_update_size
                },
                state.fileSize,
            ),
        )
        if (state.androidUpdateInfo.isNotEmpty()) {
            MetaRow(
                icon = Icons.Rounded.Android,
                text = state.androidUpdateInfo,
            )
        }
        if (state.securityUpdate.isNotEmpty()) {
            MetaRow(
                icon = Icons.Rounded.Security,
                text = stringResource(
                    R.string.list_security_update,
                    state.securityUpdate,
                ),
            )
        }
    }
}

@Composable
private fun MetaRow(
    icon: ImageVector,
    text: String,
) {
    val colorScheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
            tint = colorScheme.primary,
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = colorScheme.onSurface,
        )
    }
}

@Composable
private fun InstallNoteBanner(installNote: Int) {
    val colorScheme = MaterialTheme.colorScheme
    val isWarning = installNote == R.string.list_downgrade_blocked ||
        installNote == R.string.list_major_upgrade_recovery_install

    val containerColor = if (isWarning) {
        colorScheme.errorContainer
    } else {
        colorScheme.secondaryContainer.copy(alpha = 0.5f)
    }
    val contentColor = if (isWarning) {
        colorScheme.onErrorContainer
    } else {
        colorScheme.onSecondaryContainer
    }

    val noteText = if (installNote == R.string.list_major_upgrade_recovery_install) {
        stringResource(installNote, stringResource(R.string.brand_name))
    } else {
        stringResource(installNote)
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(CalloutShape)
            .background(containerColor)
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Text(
            text = noteText,
            style = MaterialTheme.typography.bodySmall,
            color = contentColor,
        )
    }
}

@Composable
private fun ReadyToRebootBanner() {
    val colorScheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(CalloutShape)
            .background(colorScheme.primaryContainer.copy(alpha = 0.7f))
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(
            imageVector = Icons.Rounded.Verified,
            contentDescription = null,
            modifier = Modifier.size(20.dp),
            tint = colorScheme.onPrimaryContainer,
        )
        Text(
            text = stringResource(R.string.list_ready_to_reboot),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = colorScheme.onPrimaryContainer,
        )
    }
}

private fun UpdateAction.toActionBarButton(
    context: Context,
    onAction: (UpdateAction) -> Unit,
    isPrimary: Boolean = false,
): ActionBarButton = when (type) {
    UpdateActionType.PAUSE_DOWNLOAD,
    UpdateActionType.PAUSE_INSTALL -> ActionBarButton.Tonal(
        text = type.title(context),
        icon = Icons.Outlined.Pause,
        enabled = enabled,
        onClick = { onAction(this) },
    )

    UpdateActionType.RESUME_DOWNLOAD,
    UpdateActionType.RESUME_INSTALL -> ActionBarButton.Primary(
        text = type.title(context),
        icon = Icons.Outlined.PlayArrow,
        enabled = enabled,
        onClick = { onAction(this) },
    )

    UpdateActionType.CANCEL_DOWNLOAD,
    UpdateActionType.CANCEL_INSTALL -> ActionBarButton.Outlined(
        text = type.title(context),
        icon = Icons.Rounded.Close,
        enabled = enabled,
        onClick = { onAction(this) },
    )

    UpdateActionType.START_DOWNLOAD -> ActionBarButton.Primary(
        text = type.title(context),
        icon = Icons.Rounded.CloudDownload,
        enabled = enabled,
        onClick = { onAction(this) },
    )

    UpdateActionType.START_INSTALL -> ActionBarButton.Primary(
        text = type.title(context),
        icon = Icons.Rounded.SystemUpdate,
        enabled = enabled,
        onClick = { onAction(this) },
    )

    UpdateActionType.REBOOT -> ActionBarButton.Primary(
        text = type.title(context),
        icon = Icons.Rounded.RestartAlt,
        enabled = enabled,
        onClick = { onAction(this) },
    )

    UpdateActionType.OPEN_GUIDE -> ActionBarButton.Primary(
        text = type.title(context),
        icon = Icons.AutoMirrored.Rounded.OpenInNew,
        enabled = enabled,
        onClick = { onAction(this) },
    )

    UpdateActionType.DELETE -> ActionBarButton.Primary(
        text = type.title(context),
        icon = Icons.Rounded.DeleteOutline,
        enabled = enabled,
        onClick = { onAction(this) },
    )

    UpdateActionType.SHOW_INFO -> ActionBarButton.Tonal(
        text = type.title(context),
        icon = Icons.Rounded.Info,
        enabled = enabled,
        onClick = { onAction(this) },
    )

    else -> if (isPrimary) {
        ActionBarButton.Primary(
            text = type.title(context),
            enabled = enabled,
            onClick = { onAction(this) },
        )
    } else {
        ActionBarButton.Outlined(
            text = type.title(context),
            enabled = enabled,
            onClick = { onAction(this) },
        )
    }
}

@UiModePreviews
@Composable
private fun UpdateItemPatchFullPreview() {
    SettingsTheme {
        UpdateItem(
            state = UpdateItemState(
                downloadId = "preview",
                timestamp = 1796661457L,
                buildDate = "Dec 7",
                buildVersion = "PredatorOS 1.0",
                status = "",
                isLocal = false,
                fileSize = "40 MB",
                isIncremental = true,
                patchSizeLabel = "40 MB",
                fullSizeLabel = "5.1 GB",
                androidUpdateInfo = "Android 17",
                securityUpdate = "Dec 2026",
                installNote = R.string.list_incremental_install,
                progress = null,
                actions = UpdateActions(
                    primary = UpdateAction(
                        type = UpdateActionType.START_INSTALL,
                    ),
                    overflow = listOf(
                        UpdateAction(
                            type = UpdateActionType.VIEW_DOWNLOADS,
                        ),
                    ),
                ),
            ),
            expanded = true,
            onExpandToggle = {},
            onAction = {},
        )
    }
}

@UiModePreviews
@Composable
private fun UpdateItemDownloadingPreview() {
    SettingsTheme {
        UpdateItem(
            state = UpdateItemState(
                downloadId = "preview",
                timestamp = 1796661457L,
                buildDate = "Dec 7",
                buildVersion = "PredatorOS 1.0",
                status = "Downloading",
                isLocal = false,
                fileSize = "5.1 GB",
                androidUpdateInfo = "Android 17",
                securityUpdate = "Dec 2026",
                installNote = R.string.list_full_install,
                progress = ProgressState.Determinate(
                    percent = 65f,
                    downloadedSize = "3.3 GB of 5.1 GB",
                    eta = "3 min left",
                ),
                actions = UpdateActions(
                    primary = UpdateAction(
                        type = UpdateActionType.PAUSE_DOWNLOAD,
                    ),
                    secondary = UpdateAction(
                        type = UpdateActionType.CANCEL_DOWNLOAD,
                    ),
                ),
            ),
            expanded = true,
            onExpandToggle = null,
            onAction = {},
        )
    }
}
