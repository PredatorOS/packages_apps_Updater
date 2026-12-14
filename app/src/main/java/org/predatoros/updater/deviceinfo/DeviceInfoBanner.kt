/*
 * SPDX-FileCopyrightText: The LineageOS Project
 * SPDX-FileCopyrightText: The PredatorOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.predatoros.updater.deviceinfo

import android.content.res.Configuration
import android.icu.text.DateFormat
import android.icu.util.TimeZone
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.android.settingslib.spa.debug.UiModePreviews
import com.android.settingslib.spa.framework.theme.SettingsTheme
import org.predatoros.updater.R
import org.predatoros.updater.deviceinfo.actions.DeviceInfoTvAction
import org.predatoros.updater.ui.PredatorCardShape
import org.predatoros.updater.ui.PredatorPillBadge
import org.predatoros.updater.ui.PredatorTileShape
import org.predatoros.updater.ui.predatorCard
import org.predatoros.updater.util.StringUtil
import java.util.Date

private val EmblemBoxSize = 52.dp
private val EmblemIconSize = 30.dp
private val EmblemShape = RoundedCornerShape(16.dp)

@Composable
fun DeviceInfoBanner(
    modifier: Modifier = Modifier,
    onDonateClick: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val locale = remember(context, configuration.locales) { StringUtil.getCurrentLocale(context) }
    val buildVersion = remember { DeviceInfoUtils.buildVersion }
    val releaseType = remember { DeviceInfoUtils.releaseType }
    val device = remember { DeviceInfoUtils.device }
    val androidVersion = remember { DeviceInfoUtils.androidVersion }
    val buildDate = remember(locale) {
        DateFormat.getInstanceForSkeleton("MMMd", locale)
            .apply { timeZone = TimeZone.getTimeZone("UTC") }
            .format(Date(DeviceInfoUtils.buildDateTimestamp * 1000L))
    }
    val securityPatch = remember(locale) {
        val raw = DeviceInfoUtils.buildSecurityPatch
        runCatching { StringUtil.formatSecurityPatch(context, raw) }.getOrDefault(raw)
    }

    DeviceInfoBanner(
        buildVersion = buildVersion,
        releaseType = releaseType,
        device = device,
        androidVersion = androidVersion,
        buildDate = buildDate,
        securityPatch = securityPatch,
        onDonateClick = onDonateClick,
        modifier = modifier,
    )
}

@Composable
fun DeviceInfoBanner(
    buildVersion: String,
    releaseType: String,
    device: String,
    androidVersion: String,
    buildDate: String,
    securityPatch: String,
    modifier: Modifier = Modifier,
    onDonateClick: (() -> Unit)? = null,
) {
    val uiMode = LocalConfiguration.current.uiMode
    val isTv = (uiMode and Configuration.UI_MODE_TYPE_MASK) == Configuration.UI_MODE_TYPE_TELEVISION
    val colorScheme = MaterialTheme.colorScheme

    val displayVersion = remember(buildVersion, releaseType) {
        val trimmed = buildVersion.trim()
        if (releaseType.isNotBlank() && trimmed.endsWith(releaseType, ignoreCase = true)) {
            trimmed.dropLast(releaseType.length).trimEnd(' ', '-', '_')
        } else {
            trimmed
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .predatorCard(
                shape = PredatorCardShape,
                containerColor = colorScheme.surfaceContainerHigh,
            )
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        colorScheme.primaryContainer.copy(alpha = 0.22f),
                        colorScheme.surfaceContainerHigh.copy(alpha = 0f),
                    ),
                ),
            ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(EmblemBoxSize)
                        .clip(EmblemShape)
                        .background(colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        painter = painterResource(R.drawable.ic_predator),
                        contentDescription = stringResource(R.string.brand_name),
                        modifier = Modifier.size(EmblemIconSize),
                        contentScale = ContentScale.Fit,
                        colorFilter = ColorFilter.tint(colorScheme.onPrimaryContainer),
                    )
                }

                Spacer(Modifier.width(14.dp))

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = stringResource(R.string.brand_name),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (displayVersion.isNotEmpty()) {
                        Text(
                            text = displayVersion,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                if (releaseType.isNotBlank()) {
                    Spacer(Modifier.width(8.dp))
                    PredatorPillBadge(
                        text = releaseType.uppercase(),
                        containerColor = colorScheme.primaryContainer,
                        contentColor = colorScheme.onPrimaryContainer,
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SpecTile(
                        icon = Icons.Rounded.Android,
                        label = stringResource(R.string.android_label),
                        value = androidVersion,
                        modifier = Modifier.weight(1f),
                    )
                    SpecTile(
                        icon = Icons.Rounded.Security,
                        label = stringResource(R.string.security_update),
                        value = securityPatch,
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SpecTile(
                        icon = Icons.Rounded.CalendarToday,
                        label = stringResource(R.string.build_date),
                        value = buildDate,
                        modifier = Modifier.weight(1f),
                    )
                    SpecTile(
                        icon = Icons.Rounded.PhoneAndroid,
                        label = stringResource(R.string.device_label),
                        value = device.ifBlank { "—" },
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            if (onDonateClick != null) {
                DonateBannerTile(onClick = onDonateClick)
            }

            if (isTv) {
                DeviceInfoTvAction()
            }
        }
    }
}

@Composable
private fun DonateBannerTile(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(PredatorTileShape)
            .background(colorScheme.tertiaryContainer.copy(alpha = 0.72f))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Rounded.Favorite,
            contentDescription = null,
            modifier = Modifier.size(20.dp),
            tint = colorScheme.onTertiaryContainer,
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.donate_title),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = colorScheme.onTertiaryContainer,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = stringResource(R.string.donate_banner_summary),
                style = MaterialTheme.typography.bodySmall,
                color = colorScheme.onTertiaryContainer.copy(alpha = 0.85f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(10.dp))
        PredatorPillBadge(
            text = stringResource(R.string.donate_button).uppercase(),
            containerColor = colorScheme.tertiary,
            contentColor = colorScheme.onTertiary,
        )
    }
}

@Composable
private fun SpecTile(
    icon: ImageVector,
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    Row(
        modifier = modifier
            .clip(PredatorTileShape)
            .background(colorScheme.surfaceContainer)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
            tint = colorScheme.primary,
        )
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(1.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Preview(
    showBackground = true,
    uiMode = Configuration.UI_MODE_TYPE_TELEVISION or Configuration.UI_MODE_NIGHT_NO,
)
@Preview(
    showBackground = true,
    uiMode = Configuration.UI_MODE_TYPE_TELEVISION or Configuration.UI_MODE_NIGHT_YES,
)
@UiModePreviews
@Composable
private fun DeviceInfoBannerPreview() {
    SettingsTheme {
        DeviceInfoBanner(
            buildVersion = "Apex Official",
            releaseType = "official",
            device = "annibale",
            androidVersion = "17",
            buildDate = "Dec 7",
            securityPatch = "Dec 2026",
        )
    }
}
