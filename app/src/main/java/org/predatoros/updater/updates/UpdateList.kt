/*
 * SPDX-FileCopyrightText: The LineageOS Project
 * SPDX-FileCopyrightText: The PredatorOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.predatoros.updater.updates

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import org.predatoros.updater.R
import org.predatoros.updater.ui.CollapseBar
import org.predatoros.updater.ui.PredatorSectionLabel
import org.predatoros.updater.updates.action.UpdateAction
import org.predatoros.updater.updates.state.UpdateItemState

@Composable
fun UpdateList(
    items: List<UpdateItemState>,
    isUpdatesCheckStatusVisible: Boolean,
    onAction: (UpdateAction, String) -> Unit,
    onSelectPackageMode: (preferFull: Boolean) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    if (items.isEmpty()) {
        if (!isUpdatesCheckStatusVisible) {
            Box(modifier = modifier, contentAlignment = Alignment.Center) {
                UpdateZeroStatePreference(
                    text = stringResource(R.string.updates_zero_state_title),
                    description = stringResource(R.string.updates_zero_state_description),
                )
            }
        }
        return
    }

    var expanded by rememberSaveable { mutableStateOf(false) }
    // Track user expand/collapse overrides by stableKey (release timestamp / local) so toggling
    // between Patch and Full packages for the same release keeps the card smoothly expanded.
    var toggledKeys by rememberSaveable { mutableStateOf(emptySet<String>()) }

    val activeItems = items.filter { it.progress != null || it.isWaitingForReboot }
    val collapsedVisibleItems =
        (activeItems + listOf(items.first())).distinctBy { it.stableKey }
    val hiddenItemCount = items.size - collapsedVisibleItems.size
    val visibleKeys = if (expanded) {
        items.map { it.stableKey }.toSet()
    } else {
        collapsedVisibleItems.map { it.stableKey }.toSet()
    }

    Column(
        modifier = modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        PredatorSectionLabel(
            text = stringResource(R.string.new_updates_found_title),
            modifier = Modifier.padding(start = 6.dp, top = 4.dp),
        )

        items.forEachIndexed { index, item ->
            AnimatedVisibility(visible = item.stableKey in visibleKeys) {
                val staysExpanded = item.progress != null || item.isWaitingForReboot
                val defaultExpanded = index == 0
                val itemExpanded = staysExpanded || if (item.stableKey in toggledKeys) {
                    !defaultExpanded
                } else {
                    defaultExpanded
                }
                val onExpandToggle = if (staysExpanded) {
                    null
                } else {
                    {
                        toggledKeys = if (item.stableKey in toggledKeys) {
                            toggledKeys - item.stableKey
                        } else {
                            toggledKeys + item.stableKey
                        }
                    }
                }

                UpdateItem(
                    state = item,
                    expanded = itemExpanded,
                    onExpandToggle = onExpandToggle,
                    onAction = { action -> onAction(action, item.downloadId) },
                    onSelectPackageMode = onSelectPackageMode,
                )
            }
        }

        AnimatedVisibility(visible = hiddenItemCount > 0) {
            CollapseBar(
                expanded = expanded,
                hiddenItemCount = hiddenItemCount,
                onExpandedChange = {
                    expanded = it
                    if (!it) toggledKeys = emptySet()
                },
            )
        }
    }
}
