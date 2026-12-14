package com.alimapps.senbombardir.ui.screen.game.widget.block

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.alimapps.senbombardir.R
import com.alimapps.senbombardir.utils.analytics.AnalyticsSource
import com.alimapps.senbombardir.ui.model.types.GameFunction
import com.alimapps.senbombardir.ui.model.types.TeamColor
import com.alimapps.senbombardir.ui.screen.game.GameAction
import com.alimapps.senbombardir.ui.utils.parseHexColor

@Composable
fun FunctionsBlock(
    uiLimited: Boolean,
    onAction: (GameAction) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 16.dp)
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        GameFunction.entries.forEach { function ->
            val isFunctionLimited = (function == GameFunction.BestPlayers || function == GameFunction.Champions || function == GameFunction.History) && uiLimited
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .clickable {
                        if (isFunctionLimited) {
                            onAction(GameAction.OnLockedBlockClicked(function.lockedSource()))
                        } else {
                            onAction(GameAction.OnFunctionClicked(function))
                        }
                    }
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                val color = if (function == GameFunction.Delete) {
                    parseHexColor(TeamColor.Red.hexColor)
                } else if (isFunctionLimited) {
                    MaterialTheme.colorScheme.outline
                } else {
                    MaterialTheme.colorScheme.secondary
                }
                Icon(
                    imageVector = function.icon,
                    contentDescription = "GameScreenEditIcon",
                    tint = color,
                )
                Text(
                    text = stringResource(id = function.stringRes),
                    color = color,
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.weight(1f),
                )
                if (isFunctionLimited) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_lock),
                        contentDescription = "GameScreenLockIcon",
                        tint = MaterialTheme.colorScheme.outline,
                    )
                }
            }
        }
    }
}

/** Paywall source for a locked function (only best players, champions and history are ever locked). */
private fun GameFunction.lockedSource(): String = when (this) {
    GameFunction.BestPlayers -> AnalyticsSource.BEST_PLAYERS
    GameFunction.Champions -> AnalyticsSource.CHAMPIONS
    GameFunction.History -> AnalyticsSource.HISTORY
    else -> AnalyticsSource.GAME
}
