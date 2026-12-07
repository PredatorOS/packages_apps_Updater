/*
 * SPDX-FileCopyrightText: The PredatorOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.predatoros.updater.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val PredatorCardShape = RoundedCornerShape(28.dp)
val PredatorTileShape = RoundedCornerShape(18.dp)
val PredatorPillShape = RoundedCornerShape(percent = 50)

/**
 * Monet-adaptive PredatorOS Apex canvas with a subtle top tonal atmospheric wash.
 */
@Composable
fun predatorBackdropBrush(): Brush {
    val colorScheme = MaterialTheme.colorScheme
    return Brush.verticalGradient(
        colorStops = arrayOf(
            0.0f to colorScheme.primaryContainer.copy(alpha = 0.22f),
            0.32f to colorScheme.surfaceContainerLowest,
            1.0f to colorScheme.surfaceContainerLowest,
        ),
    )
}

/**
 * PredatorOS Bento card container: elevated tonal fill with crisp hairline outline.
 */
@Composable
fun Modifier.predatorCard(
    shape: Shape = PredatorCardShape,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    borderColor: Color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
): Modifier = this
    .clip(shape)
    .background(containerColor, shape)
    .border(1.dp, borderColor, shape)

/**
 * Compact pill badge used for channel (OFFICIAL) and package mode (PATCH / FULL) tags.
 */
@Composable
fun PredatorPillBadge(
    text: String,
    containerColor: Color = MaterialTheme.colorScheme.primaryContainer,
    contentColor: Color = MaterialTheme.colorScheme.onPrimaryContainer,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .clip(PredatorPillShape)
            .background(containerColor)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            color = contentColor,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.8.sp,
            maxLines = 1,
        )
    }
}

/**
 * PredatorOS tracked uppercase section label with a vertical primary accent bar
 * (consistent with PredatorWings).
 */
@Composable
fun PredatorSectionLabel(
    text: String,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(width = 3.dp, height = 13.dp)
                .background(MaterialTheme.colorScheme.primary, PredatorPillShape),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = text.uppercase(),
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.1.sp,
            color = MaterialTheme.colorScheme.primary,
        )
    }
}
