/*
 * SPDX-FileCopyrightText: The PredatorOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.predatoros.updater.ui

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.net.toUri
import org.predatoros.updater.R
import org.predatoros.updater.data.source.network.SourceChangelogCommit
import org.predatoros.updater.data.source.network.SourceChangelogFetcher
import org.predatoros.updater.data.source.network.SourceChangelogResponse
import org.predatoros.updater.deviceinfo.DeviceInfoUtils

private sealed interface ChangelogUiState {
    data object Loading : ChangelogUiState
    data class Loaded(val data: SourceChangelogResponse) : ChangelogUiState
    data object Error : ChangelogUiState
}

@Composable
fun SourceChangelogDialog(
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val colorScheme = MaterialTheme.colorScheme
    val runningBuildTimestamp = remember { DeviceInfoUtils.buildDateTimestamp }

    var uiState by remember { mutableStateOf<ChangelogUiState>(ChangelogUiState.Loading) }
    var refreshNonce by remember { mutableIntStateOf(0) }
    var showOnlyNew by remember { mutableStateOf(true) }
    var initializedFilter by remember { mutableStateOf(false) }

    LaunchedEffect(refreshNonce) {
        uiState = ChangelogUiState.Loading
        uiState = runCatching {
            SourceChangelogFetcher.fetch(context, forceRefresh = refreshNonce > 0)
        }.fold(
            onSuccess = { response ->
                if (!initializedFilter) {
                    val hasNew = response.commits.any { it.timestamp > runningBuildTimestamp }
                    showOnlyNew = hasNew
                    initializedFilter = true
                }
                ChangelogUiState.Loaded(response)
            },
            onFailure = { ChangelogUiState.Error },
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .fillMaxHeight(0.84f),
            shape = PredatorCardShape,
            color = colorScheme.surfaceContainerLow,
            tonalElevation = 6.dp,
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 8.dp, top = 16.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(PredatorTileShape)
                            .background(colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.History,
                            contentDescription = null,
                            tint = colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.changelog_title),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        val subtitle = when (val s = uiState) {
                            is ChangelogUiState.Loaded ->
                                "${stringResource(R.string.brand_name)} · ${s.data.branch}"
                            else -> stringResource(R.string.changelog_subtitle)
                        }
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    IconButton(onClick = { refreshNonce++ }) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = stringResource(R.string.changelog_refresh),
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.donate_dialog_close),
                        )
                    }
                }

                when (val state = uiState) {
                    ChangelogUiState.Loading -> {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                CircularProgressIndicator()
                                Text(
                                    text = stringResource(R.string.changelog_loading),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    ChangelogUiState.Error -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ErrorOutline,
                                    contentDescription = null,
                                    tint = colorScheme.error,
                                    modifier = Modifier.size(36.dp),
                                )
                                Text(
                                    text = stringResource(R.string.changelog_error),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                )
                                Button(
                                    onClick = { refreshNonce++ },
                                    shape = PredatorPillShape,
                                ) {
                                    Text(text = stringResource(R.string.changelog_retry))
                                }
                            }
                        }
                    }

                    is ChangelogUiState.Loaded -> {
                        val allCommits = state.data.commits
                        val newCommits = remember(allCommits, runningBuildTimestamp) {
                            allCommits.filter { it.timestamp > runningBuildTimestamp }
                        }
                        val displayed = if (showOnlyNew) newCommits else allCommits
                        val groupedByDate = remember(displayed) {
                            displayed.groupBy { it.date }
                        }

                        // Filter pill row
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            ChangelogFilterPill(
                                label = stringResource(
                                    R.string.changelog_filter_new,
                                    newCommits.size,
                                ),
                                selected = showOnlyNew,
                                onClick = { showOnlyNew = true },
                                modifier = Modifier.weight(1f),
                            )
                            ChangelogFilterPill(
                                label = stringResource(
                                    R.string.changelog_filter_all,
                                    allCommits.size,
                                ),
                                selected = !showOnlyNew,
                                onClick = { showOnlyNew = false },
                                modifier = Modifier.weight(1f),
                            )
                        }

                        if (displayed.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(24.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Verified,
                                        contentDescription = null,
                                        tint = colorScheme.primary,
                                        modifier = Modifier.size(36.dp),
                                    )
                                    Text(
                                        text = stringResource(
                                            if (showOnlyNew) {
                                                R.string.changelog_empty_new
                                            } else {
                                                R.string.changelog_empty_all
                                            },
                                        ),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center,
                                    )
                                }
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(
                                    start = 16.dp,
                                    end = 16.dp,
                                    top = 8.dp,
                                    bottom = 20.dp,
                                ),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                groupedByDate.forEach { (date, commits) ->
                                    item(key = "header_$date") {
                                        PredatorSectionLabel(
                                            text = date,
                                            modifier = Modifier.padding(top = 8.dp, bottom = 2.dp),
                                        )
                                    }
                                    items(
                                        items = commits,
                                        key = { "${it.repo}_${it.sha}_${it.timestamp}" },
                                    ) { commit ->
                                        ChangelogCommitTile(
                                            commit = commit,
                                            onOpenUrl = { url ->
                                                runCatching {
                                                    context.startActivity(
                                                        Intent(Intent.ACTION_VIEW, url.toUri())
                                                    )
                                                }
                                            },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChangelogFilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    Box(
        modifier = modifier
            .clip(PredatorPillShape)
            .background(
                if (selected) colorScheme.primary else colorScheme.surfaceContainerHigh,
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = if (selected) colorScheme.onPrimary else colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun ChangelogCommitTile(
    commit: SourceChangelogCommit,
    onOpenUrl: (String) -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val hasUrl = commit.url.isNotBlank()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(PredatorTileShape)
            .background(colorScheme.surfaceContainerHigh)
            .then(
                if (hasUrl) {
                    Modifier.clickable { onOpenUrl(commit.url) }
                } else {
                    Modifier
                },
            )
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PredatorPillBadge(
                text = commit.component,
                containerColor = colorScheme.secondaryContainer,
                contentColor = colorScheme.onSecondaryContainer,
            )
            Spacer(Modifier.weight(1f))
            if (commit.sha.isNotBlank()) {
                Text(
                    text = commit.sha,
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = FontFamily.Monospace,
                    color = colorScheme.onSurfaceVariant,
                )
            }
            if (hasUrl) {
                Spacer(Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                    contentDescription = null,
                    tint = colorScheme.primary,
                    modifier = Modifier.size(14.dp),
                )
            }
        }
        Text(
            text = commit.title,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = colorScheme.onSurface,
        )
        if (commit.author.isNotBlank()) {
            Text(
                text = commit.author,
                style = MaterialTheme.typography.labelSmall,
                color = colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
