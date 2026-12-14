package com.alimapps.senbombardir.ui.screen.game.widget.block

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.alimapps.senbombardir.R

/** Bottom mini block for premium users. Tapping anywhere opens the Activated screen. */
@Composable
fun PremiumInfoBlock(
    onClick: () -> Unit,
) {
    GoldCard(
        onClick = onClick,
        modifier = Modifier
            .padding(top = 16.dp)
            .padding(horizontal = 16.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = stringResource(R.string.activation_plan_activated_text),
                    color = PremiumGreenDark,
                    style = MaterialTheme.typography.bodyMedium,
                )
                PremiumBadge()
            }
            GradientCapsuleLabel(
                text = stringResource(R.string.premium_info_details),
                onClick = onClick,
            )
        }
    }
}

@Preview
@Composable
private fun PremiumInfoBlockPreview() {
    PremiumInfoBlock(onClick = {})
}
