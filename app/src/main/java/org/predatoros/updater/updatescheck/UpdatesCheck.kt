/*
 * SPDX-FileCopyrightText: The LineageOS Project
 * SPDX-FileCopyrightText: The PredatorOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.predatoros.updater.updatescheck

import android.content.Context
import android.os.SystemClock
import android.text.format.DateFormat
import android.text.format.DateUtils
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import org.predatoros.updater.R
import org.predatoros.updater.ui.PredatorPillShape
import java.util.Date

private const val MIN_CHECKING_DURATION_MILLIS = 1_500L
private val PillButtonMinHeight = 52.dp
private val CompactButtonMinHeight = 40.dp

sealed interface UpdatesCheckState {
    data object Idle : UpdatesCheckState
    data object Checking : UpdatesCheckState
    data object NoInternet : UpdatesCheckState
    data object Error : UpdatesCheckState
}

data class UpdatesCheckModel(
    val state: UpdatesCheckState,
    val lastCheckedTimestamp: Long,
    val canCheckForUpdates: Boolean,
)

class UpdatesCheckUiState internal constructor(
    internal val displayedState: UpdatesCheckState,
) {
    val isStatusVisible = when (displayedState) {
        UpdatesCheckState.Idle -> false
        UpdatesCheckState.Checking,
        UpdatesCheckState.NoInternet,
        UpdatesCheckState.Error -> true
    }
}

@Composable
fun UpdatesCheck(
    model: UpdatesCheckModel,
    uiState: UpdatesCheckUiState,
    onCheckClick: () -> Unit,
    hasUpdates: Boolean = false,
    onRebootClick: (() -> Unit)? = null,
    applyNavBarPadding: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val colorScheme = MaterialTheme.colorScheme
    val lastCheckedText = remember(model.lastCheckedTimestamp) {
        if (model.lastCheckedTimestamp > 0L) {
            formatLastCheckedText(context, model.lastCheckedTimestamp)
        } else {
            ""
        }
    }

    Surface(
        color = colorScheme.surfaceContainer,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            HorizontalDivider(
                thickness = 1.dp,
                color = colorScheme.outlineVariant.copy(alpha = 0.35f),
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (applyNavBarPadding) Modifier.navigationBarsPadding() else Modifier)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                when (uiState.displayedState) {
                    UpdatesCheckState.Idle -> Unit
                    UpdatesCheckState.Checking -> CheckingStatusPill()
                    UpdatesCheckState.NoInternet -> ErrorStatusPill(
                        icon = Icons.Rounded.WifiOff,
                        textResId = R.string.check_your_internet_connection,
                    )
                    UpdatesCheckState.Error -> ErrorStatusPill(
                        icon = Icons.Rounded.ErrorOutline,
                        textResId = R.string.updates_check_failed,
                    )
                }

                when {
                    onRebootClick != null -> {
                        Text(
                            text = stringResource(R.string.installing_update_finished),
                            modifier = Modifier.fillMaxWidth(),
                            color = colorScheme.primary,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center,
                        )
                        RebootNowButton(onClick = onRebootClick)
                    }

                    hasUpdates -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Text(
                                text = lastCheckedText.ifEmpty {
                                    stringResource(R.string.new_updates_found_title)
                                },
                                modifier = Modifier.weight(1f),
                                color = colorScheme.onSurfaceVariant,
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (model.canCheckForUpdates &&
                                uiState.displayedState !is UpdatesCheckState.Checking
                            ) {
                                CompactCheckForUpdatesButton(onClick = onCheckClick)
                            }
                        }
                    }

                    else -> {
                        if (lastCheckedText.isNotEmpty()) {
                            Text(
                                text = lastCheckedText,
                                modifier = Modifier.fillMaxWidth(),
                                color = colorScheme.onSurfaceVariant,
                                style = MaterialTheme.typography.bodySmall,
                                textAlign = TextAlign.Center,
                            )
                        }

                        if (model.canCheckForUpdates &&
                            uiState.displayedState !is UpdatesCheckState.Checking
                        ) {
                            CheckForUpdatesButton(onClick = onCheckClick)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CheckingStatusPill() {
    val colorScheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .clip(PredatorPillShape)
            .background(colorScheme.secondaryContainer)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        CircularProgressIndicator(
            modifier = Modifier.size(16.dp),
            strokeWidth = 2.dp,
            color = colorScheme.onSecondaryContainer,
        )
        Text(
            text = stringResource(R.string.checking_for_updates),
            color = colorScheme.onSecondaryContainer,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Medium,
        )
    }
}

@Composable
private fun ErrorStatusPill(
    icon: ImageVector,
    @StringRes textResId: Int,
) {
    val colorScheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .clip(PredatorPillShape)
            .background(colorScheme.errorContainer)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
            tint = colorScheme.onErrorContainer,
        )
        Text(
            text = stringResource(textResId),
            color = colorScheme.onErrorContainer,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun CheckForUpdatesButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    Button(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = PillButtonMinHeight),
        shape = PredatorPillShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = colorScheme.primary,
            contentColor = colorScheme.onPrimary,
        ),
    ) {
        Icon(
            imageVector = Icons.Rounded.Refresh,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = stringResource(R.string.check_for_updates),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

@Composable
private fun CompactCheckForUpdatesButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    FilledTonalButton(
        onClick = onClick,
        modifier = modifier.heightIn(min = CompactButtonMinHeight),
        shape = PredatorPillShape,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        colors = ButtonDefaults.filledTonalButtonColors(
            containerColor = colorScheme.secondaryContainer,
            contentColor = colorScheme.onSecondaryContainer,
        ),
    ) {
        Icon(
            imageVector = Icons.Rounded.Refresh,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = stringResource(R.string.check_for_updates),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
    }
}

@Composable
private fun RebootNowButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    Button(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = PillButtonMinHeight),
        shape = PredatorPillShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = colorScheme.primary,
            contentColor = colorScheme.onPrimary,
        ),
    ) {
        Icon(
            imageVector = Icons.Rounded.RestartAlt,
            contentDescription = null,
            modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = stringResource(R.string.reboot),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

/**
 * Keeps the checking state visible long enough for the progress animation to be readable.
 */
@Composable
private fun rememberStateWithMinimumCheckingDuration(
    state: UpdatesCheckState,
): UpdatesCheckState {
    var displayedState by remember { mutableStateOf(state) }
    var checkingStartedAtMillis by remember { mutableLongStateOf(0L) }

    LaunchedEffect(state) {
        if (state == UpdatesCheckState.Checking) {
            checkingStartedAtMillis = SystemClock.elapsedRealtime()
            displayedState = state
            return@LaunchedEffect
        }

        if (displayedState == UpdatesCheckState.Checking) {
            val elapsed = SystemClock.elapsedRealtime() - checkingStartedAtMillis
            val remaining = MIN_CHECKING_DURATION_MILLIS - elapsed
            if (remaining > 0L) delay(remaining)
        }

        displayedState = state
    }

    return displayedState
}

@Composable
internal fun rememberUpdatesCheckUiState(
    state: UpdatesCheckState,
): UpdatesCheckUiState {
    val displayedState = rememberStateWithMinimumCheckingDuration(state)
    return remember(displayedState) { UpdatesCheckUiState(displayedState) }
}

/**
 * Formats the last checked time.
 *
 * Today's checks show only the time. Older checks show both date and time.
 */
private fun formatLastCheckedText(
    context: Context,
    timestampMillis: Long,
): String {
    val time = DateFormat.getTimeFormat(context).format(Date(timestampMillis))

    if (DateUtils.isToday(timestampMillis)) {
        return context.getString(R.string.header_last_updates_check_time, time)
    }

    val date = DateUtils.formatDateTime(
        context,
        timestampMillis,
        DateUtils.FORMAT_SHOW_DATE or
            DateUtils.FORMAT_ABBREV_MONTH or
            DateUtils.FORMAT_NO_YEAR,
    )

    return context.getString(R.string.header_last_updates_check, date, time)
}
