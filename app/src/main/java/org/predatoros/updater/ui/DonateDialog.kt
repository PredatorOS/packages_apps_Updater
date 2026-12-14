/*
 * SPDX-FileCopyrightText: The PredatorOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.predatoros.updater.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.VolunteerActivism
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import org.predatoros.updater.R

private sealed interface DonateAction {
    data class OpenUrl(val url: String) : DonateAction
    data class CopyText(val label: String, val value: String) : DonateAction
}

private data class DonateChannel(
    val name: String,
    val detail: String,
    val icon: ImageVector,
    val action: DonateAction,
)

private val PredatorDonateChannels = listOf(
    DonateChannel(
        name = "PayPal",
        detail = "paypal.me/SMGLaboratory",
        icon = Icons.Rounded.Payments,
        action = DonateAction.OpenUrl("https://paypal.me/SMGLaboratory"),
    ),
    DonateChannel(
        name = "Saweria",
        detail = "saweria.co/SMGLaboratory",
        icon = Icons.Rounded.VolunteerActivism,
        action = DonateAction.OpenUrl("https://saweria.co/SMGLaboratory"),
    ),
    DonateChannel(
        name = "Buy Me a Coffee",
        detail = "buymeacoffee.com/vherawidatn",
        icon = Icons.Rounded.LocalCafe,
        action = DonateAction.OpenUrl("https://buymeacoffee.com/vherawidatn"),
    ),
    DonateChannel(
        name = "GitHub Sponsors",
        detail = "github.com/sponsors/vherawidatama",
        icon = Icons.Rounded.Favorite,
        action = DonateAction.OpenUrl("https://github.com/sponsors/vherawidatama"),
    ),
    DonateChannel(
        name = "SociaBuzz",
        detail = "sociabuzz.com/smgreborn/tribe",
        icon = Icons.Rounded.CardGiftcard,
        action = DonateAction.OpenUrl("https://sociabuzz.com/smgreborn/tribe"),
    ),
    DonateChannel(
        name = "Binance ID",
        detail = "1151335203",
        icon = Icons.Rounded.AccountBalanceWallet,
        action = DonateAction.CopyText("Binance ID", "1151335203"),
    ),
)

@Composable
fun DonateDialog(
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val colorScheme = MaterialTheme.colorScheme

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = PredatorCardShape,
        icon = {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(PredatorPillShape)
                    .background(colorScheme.tertiaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Favorite,
                    contentDescription = null,
                    tint = colorScheme.onTertiaryContainer,
                    modifier = Modifier.size(22.dp),
                )
            }
        },
        title = {
            Text(
                text = stringResource(R.string.donate_dialog_title),
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = stringResource(R.string.donate_dialog_message),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(4.dp))
                PredatorDonateChannels.forEach { channel ->
                    DonateChannelRow(
                        channel = channel,
                        onClick = { handleDonateAction(context, channel.action) },
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(R.string.donate_dialog_close))
            }
        },
    )
}

@Composable
private fun DonateChannelRow(
    channel: DonateChannel,
    onClick: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val isCopy = channel.action is DonateAction.CopyText

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(PredatorTileShape)
            .background(colorScheme.surfaceContainerHigh)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(PredatorTileShape)
                .background(colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = channel.icon,
                contentDescription = null,
                tint = colorScheme.onPrimaryContainer,
                modifier = Modifier.size(18.dp),
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = channel.name,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = channel.detail,
                style = MaterialTheme.typography.bodySmall,
                color = colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(8.dp))
        Icon(
            imageVector = if (isCopy) Icons.Rounded.ContentCopy else Icons.AutoMirrored.Rounded.OpenInNew,
            contentDescription = null,
            tint = colorScheme.primary,
            modifier = Modifier.size(18.dp),
        )
    }
}

private fun handleDonateAction(context: Context, action: DonateAction) {
    when (action) {
        is DonateAction.OpenUrl -> {
            runCatching {
                context.startActivity(Intent(Intent.ACTION_VIEW, action.url.toUri()))
            }.onFailure {
                Toast.makeText(context, R.string.donate_open_failed, Toast.LENGTH_SHORT).show()
            }
        }
        is DonateAction.CopyText -> {
            val clipboard = context.getSystemService(ClipboardManager::class.java)
            clipboard?.setPrimaryClip(ClipData.newPlainText(action.label, action.value))
            Toast.makeText(
                context,
                context.getString(R.string.donate_copied_id, action.label, action.value),
                Toast.LENGTH_SHORT,
            ).show()
        }
    }
}
