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
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import org.predatoros.updater.R

private sealed interface DonateAction {
    data class OpenUrl(val url: String) : DonateAction
    data class CopyText(val label: String, val value: String) : DonateAction
}

private data class DonateChannel(
    val name: String,
    @DrawableRes val iconRes: Int,
    val action: DonateAction,
)

private const val BINANCE_ID = "1151335203"

private val PredatorDonateChannels = listOf(
    DonateChannel(
        name = "PayPal",
        iconRes = R.drawable.ic_donate_paypal,
        action = DonateAction.OpenUrl("https://paypal.me/SMGLaboratory"),
    ),
    DonateChannel(
        name = "Saweria",
        iconRes = R.drawable.ic_donate_saweria,
        action = DonateAction.OpenUrl("https://saweria.co/SMGLaboratory"),
    ),
    DonateChannel(
        name = "Buy Me a Coffee",
        iconRes = R.drawable.ic_donate_buymeacoffee,
        action = DonateAction.OpenUrl("https://buymeacoffee.com/vherawidatn"),
    ),
    DonateChannel(
        name = "GitHub Sponsors",
        iconRes = R.drawable.ic_donate_github,
        action = DonateAction.OpenUrl("https://github.com/sponsors/vherawidatama"),
    ),
    DonateChannel(
        name = "SociaBuzz",
        iconRes = R.drawable.ic_donate_sociabuzz,
        action = DonateAction.OpenUrl("https://sociabuzz.com/smgreborn/tribe"),
    ),
    DonateChannel(
        name = "Binance",
        iconRes = R.drawable.ic_donate_binance,
        action = DonateAction.CopyText("Binance ID", BINANCE_ID),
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
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = stringResource(R.string.donate_dialog_message),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(4.dp))
                PredatorDonateChannels.chunked(3).forEach { rowChannels ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        rowChannels.forEach { channel ->
                            DonateLogoButton(
                                channel = channel,
                                onClick = { handleDonateAction(context, channel.action) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
                Text(
                    text = "Binance ID: $BINANCE_ID",
                    style = MaterialTheme.typography.labelSmall,
                    color = colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 2.dp),
                )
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
private fun DonateLogoButton(
    channel: DonateChannel,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .aspectRatio(1f)
            .clip(PredatorTileShape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .clickable(
                role = Role.Button,
                onClickLabel = channel.name,
                onClick = onClick,
            )
            .padding(10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(channel.iconRes),
            contentDescription = channel.name,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .size(52.dp)
                .clip(RoundedCornerShape(14.dp)),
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
