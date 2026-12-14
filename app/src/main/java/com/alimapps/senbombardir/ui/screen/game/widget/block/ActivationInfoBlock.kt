package com.alimapps.senbombardir.ui.screen.game.widget.block

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.alimapps.senbombardir.R
import com.alimapps.senbombardir.ui.model.types.TeamQuantity
import com.alimapps.senbombardir.ui.screen.game.GameAction
import com.alimapps.senbombardir.utils.analytics.AnalyticsSource

/** Limited-version card, styled like [PremiumInfoBlock]. Tapping anywhere opens the activation flow. */
@Composable
fun ActivationInfoBlock(
    teamQuantity: TeamQuantity?,
    onAction: (GameAction) -> Unit,
) {
    GoldCard(
        onClick = { onAction(GameAction.OnLockedBlockClicked(AnalyticsSource.ACTIVATION_BLOCK)) },
        modifier = Modifier
            .padding(bottom = 16.dp)
            .padding(horizontal = 16.dp),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(id = R.string.activation_orange_text),
                color = PremiumGreenDark,
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = if (teamQuantity == TeamQuantity.Team2) {
                        stringResource(id = R.string.activation_green_text_team2)
                    } else {
                        stringResource(id = R.string.activation_green_text)
                    },
                    color = PremiumGreenDark.copy(alpha = 0.7f),
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 12.sp,
                    modifier = Modifier.weight(1f),
                )
                GradientCapsuleLabel(
                    text = stringResource(id = R.string.activation_button),
                    onClick = { onAction(GameAction.OnLockedBlockClicked(AnalyticsSource.ACTIVATION_BLOCK)) },
                )
            }
        }
    }
}
