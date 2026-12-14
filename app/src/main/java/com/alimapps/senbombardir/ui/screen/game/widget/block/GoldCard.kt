package com.alimapps.senbombardir.ui.screen.game.widget.block

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

// Paywall / Activated palette, shared by the premium badge and the gold cards on the game screen.
internal val PremiumGreen = Color(0xFF1E7F2F)
internal val PremiumGreenDark = Color(0xFF0B3D16)
internal val PremiumGold = Color(0xFFFFC83D)

internal val PremiumGreenGradient = Brush.linearGradient(
    colors = listOf(PremiumGreen, PremiumGreenDark),
    start = Offset.Zero,
    end = Offset.Infinite,
)

private val GoldCardShape = RoundedCornerShape(16.dp)

/**
 * Soft gold card used by the premium / limited-version blocks on the game screen.
 * The whole card is the tap target.
 */
@Composable
internal fun GoldCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(GoldCardShape)
            .background(
                Brush.linearGradient(
                    colors = listOf(PremiumGold.copy(alpha = 0.28f), PremiumGold.copy(alpha = 0.08f)),
                    start = Offset.Zero,
                    end = Offset.Infinite,
                )
            )
            .border(width = 1.dp, color = PremiumGold.copy(alpha = 0.7f), shape = GoldCardShape)
            .clickable(onClick = onClick)
            .padding(16.dp),
        content = content,
    )
}

/** Green gradient capsule button used inside the gold cards. */
@Composable
internal fun GradientCapsuleLabel(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        color = Color.White,
        style = MaterialTheme.typography.labelMedium,
        maxLines = 1,
        modifier = modifier
            .clip(CircleShape)
            .background(PremiumGreenGradient)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
    )
}
