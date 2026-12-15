/*
 * SPDX-FileCopyrightText: The LineageOS Project
 * SPDX-FileCopyrightText: The PredatorOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.predatoros.updater.updates.button

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.android.settingslib.spa.debug.UiModePreviews
import com.android.settingslib.spa.framework.theme.SettingsDimension
import com.android.settingslib.spa.framework.theme.SettingsTheme
import com.android.settingslib.spa.widget.scaffold.MoreOptionsAction
import com.android.settingslib.spa.widget.scaffold.MoreOptionsScope
import org.predatoros.updater.ui.PredatorPillShape

private val ActionButtonMinHeight = 48.dp
private val ActionButtonContentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp)

@Composable
fun ActionBar(
    buttons: List<ActionBarButton>,
    menuContent: (@Composable MoreOptionsScope.() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        buttons.forEach { button ->
            when (button) {
                is ActionBarButton.Primary -> Button(
                    onClick = button.onClick,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = ActionButtonMinHeight),
                    enabled = button.enabled,
                    shape = PredatorPillShape,
                    contentPadding = ActionButtonContentPadding,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colorScheme.primary,
                        contentColor = colorScheme.onPrimary,
                        disabledContainerColor = colorScheme.surfaceContainerHighest,
                        disabledContentColor = colorScheme.onSurfaceVariant,
                    ),
                ) {
                    button.icon?.let { icon ->
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(
                        text = button.text,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                is ActionBarButton.Tonal -> FilledTonalButton(
                    onClick = button.onClick,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = ActionButtonMinHeight),
                    enabled = button.enabled,
                    shape = PredatorPillShape,
                    contentPadding = ActionButtonContentPadding,
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = colorScheme.secondaryContainer,
                        contentColor = colorScheme.onSecondaryContainer,
                    ),
                ) {
                    button.icon?.let { icon ->
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(
                        text = button.text,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                is ActionBarButton.Outlined -> OutlinedButton(
                    onClick = button.onClick,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = ActionButtonMinHeight),
                    enabled = button.enabled,
                    shape = PredatorPillShape,
                    contentPadding = ActionButtonContentPadding,
                    border = BorderStroke(1.dp, colorScheme.outlineVariant),
                ) {
                    button.icon?.let { icon ->
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                    }
                    Text(
                        text = button.text,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                is ActionBarButton.Icon -> FilledIconButton(
                    onClick = button.onClick,
                    modifier = Modifier.size(ActionButtonMinHeight),
                    enabled = button.enabled,
                    shape = CircleShape,
                ) {
                    Icon(
                        imageVector = button.imageVector,
                        contentDescription = button.contentDescription,
                        modifier = Modifier.size(SettingsDimension.itemIconSize),
                    )
                }
            }
        }

        if (menuContent != null) {
            Box(
                modifier = Modifier
                    .size(ActionButtonMinHeight)
                    .clip(CircleShape)
                    .background(colorScheme.surfaceContainerHighest),
                contentAlignment = Alignment.Center,
            ) {
                MoreOptionsAction(content = menuContent)
            }
        }
    }
}

sealed interface ActionBarButton {
    val enabled: Boolean
    val onClick: () -> Unit

    data class Primary(
        val text: String,
        val icon: ImageVector? = null,
        override val enabled: Boolean = true,
        override val onClick: () -> Unit,
    ) : ActionBarButton

    data class Tonal(
        val text: String,
        val icon: ImageVector? = null,
        override val enabled: Boolean = true,
        override val onClick: () -> Unit,
    ) : ActionBarButton

    data class Outlined(
        val text: String,
        val icon: ImageVector? = null,
        override val enabled: Boolean = true,
        override val onClick: () -> Unit,
    ) : ActionBarButton

    data class Icon(
        val imageVector: ImageVector,
        val contentDescription: String? = null,
        override val enabled: Boolean = true,
        override val onClick: () -> Unit,
    ) : ActionBarButton
}

@UiModePreviews
@Composable
private fun ActionBarDownloadPreview() {
    SettingsTheme {
        ActionBar(
            buttons = listOf(
                ActionBarButton.Primary(
                    text = "Download",
                    icon = Icons.Rounded.CloudDownload,
                ) {},
            ),
            menuContent = {
                MenuItem(text = "View downloads") {}
            },
        )
    }
}

@UiModePreviews
@Composable
private fun ActionBarDownloadingPreview() {
    SettingsTheme {
        ActionBar(
            buttons = listOf(
                ActionBarButton.Tonal(
                    text = "Pause",
                    icon = Icons.Outlined.Pause,
                ) {},
                ActionBarButton.Outlined(
                    text = "Cancel",
                    icon = Icons.Rounded.Close,
                ) {},
            ),
            menuContent = {
                MenuItem(text = "View downloads") {}
            },
        )
    }
}

@UiModePreviews
@Composable
private fun ActionBarPausedPreview() {
    SettingsTheme {
        ActionBar(
            buttons = listOf(
                ActionBarButton.Primary(
                    text = "Resume",
                    icon = Icons.Outlined.PlayArrow,
                ) {},
                ActionBarButton.Outlined(
                    text = "Cancel",
                    icon = Icons.Rounded.Close,
                ) {},
            ),
            menuContent = {
                MenuItem(text = "Delete") {}
                MenuItem(text = "View downloads") {}
            },
        )
    }
}

@UiModePreviews
@Composable
private fun ActionBarInstallPreview() {
    SettingsTheme {
        ActionBar(
            buttons = listOf(
                ActionBarButton.Primary(
                    text = "Install",
                    icon = Icons.Rounded.SystemUpdate,
                ) {},
            ),
            menuContent = {
                MenuItem(text = "Delete") {}
                MenuItem(text = "Export update") {}
            },
        )
    }
}
