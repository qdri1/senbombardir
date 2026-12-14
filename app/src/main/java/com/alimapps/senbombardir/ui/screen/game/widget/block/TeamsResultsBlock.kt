package com.alimapps.senbombardir.ui.screen.game.widget.block

import com.alimapps.senbombardir.ui.composable.TableBadgeSize
import com.alimapps.senbombardir.ui.composable.tableCell
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.res.painterResource
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.alimapps.senbombardir.R
import com.alimapps.senbombardir.ui.model.TeamResultUiModel
import com.alimapps.senbombardir.ui.model.TeamUiModel
import com.alimapps.senbombardir.ui.model.types.TeamColor
import com.alimapps.senbombardir.ui.model.types.TeamResultOption
import com.alimapps.senbombardir.ui.utils.parseHexColor

@Composable
fun TeamsResultsBlock(
    teamUiModelList: List<TeamUiModel>,
    uiLimited: Boolean,
    onTeamResultClicked: (TeamResultUiModel) -> Unit,
    onLockedClicked: () -> Unit,
) {
    // Same lock as the players table once the free limit is used up.
    if (uiLimited) {
        TeamsResultsLockedBlock(onClick = onLockedClicked)
        return
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 16.dp)
            .padding(horizontal = 16.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surface)
            .padding(vertical = 12.dp)
            .padding(horizontal = 12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        val verticalSpace = 8.dp
        val headerTextColor = MaterialTheme.colorScheme.outline
        val headerTextStyle = MaterialTheme.typography.labelSmall
        val textColor = MaterialTheme.colorScheme.onSurface
        val textStyle = MaterialTheme.typography.labelSmall
        val textStyleBold = MaterialTheme.typography.labelLarge

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(verticalSpace),
            ) {
                Text(
                    text = stringResource(id = R.string.team_result_place),
                    color = headerTextColor,
                    style = headerTextStyle,
                )
                teamUiModelList.forEachIndexed { index, _ ->
                    Text(
                        text = (index + 1).toString(),
                        color = textColor,
                        style = textStyle,
                        modifier = Modifier.tableCell(),
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(verticalSpace),
            ) {
                Text(
                    text = stringResource(id = R.string.team_result_name),
                    color = headerTextColor,
                    style = headerTextStyle,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                teamUiModelList.forEach { teamUiModel ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(TableBadgeSize)
                                .background(
                                    color = parseHexColor(teamUiModel.color.hexColor),
                                    shape = RoundedCornerShape(4.dp),
                                )
                                .clip(RoundedCornerShape(4.dp))
                                .border(
                                    width = if (teamUiModel.color == TeamColor.White) 1.dp else 0.dp,
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(4.dp),
                                )
                        )
                        Box(
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = teamUiModel.name,
                                color = textColor,
                                style = textStyle,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.fillMaxWidth().alpha(0f)
                            )
                            Text(
                                text = teamUiModel.name,
                                autoSize = TextAutoSize.StepBased(
                                    minFontSize = 10.sp,
                                    maxFontSize = 14.sp,
                                    stepSize = 1.sp
                                ),
                                color = textColor,
                                style = textStyle,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(verticalSpace),
            ) {
                Text(
                    text = stringResource(id = R.string.team_result_games),
                    color = headerTextColor,
                    style = headerTextStyle,
                )
                teamUiModelList.forEach { teamUiModel ->
                    TeamResultValueText(
                        text = teamUiModel.games.toString(),
                        color = textColor,
                        style = textStyle,
                        onClick = { onTeamResultClicked(TeamResultUiModel(teamUiModel, TeamResultOption.Games)) },
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(verticalSpace),
            ) {
                Text(
                    text = stringResource(id = R.string.team_result_wins),
                    color = headerTextColor,
                    style = headerTextStyle,
                )
                teamUiModelList.forEach { teamUiModel ->
                    TeamResultValueText(
                        text = teamUiModel.wins.toString(),
                        color = textColor,
                        style = textStyle,
                        onClick = { onTeamResultClicked(TeamResultUiModel(teamUiModel, TeamResultOption.Wins)) },
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(verticalSpace),
            ) {
                Text(
                    text = stringResource(id = R.string.team_result_draws),
                    color = headerTextColor,
                    style = headerTextStyle,
                )
                teamUiModelList.forEach { teamUiModel ->
                    TeamResultValueText(
                        text = teamUiModel.draws.toString(),
                        color = textColor,
                        style = textStyle,
                        onClick = { onTeamResultClicked(TeamResultUiModel(teamUiModel, TeamResultOption.Draws)) },
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(verticalSpace),
            ) {
                Text(
                    text = stringResource(id = R.string.team_result_loses),
                    color = headerTextColor,
                    style = headerTextStyle,
                )
                teamUiModelList.forEach { teamUiModel ->
                    TeamResultValueText(
                        text = teamUiModel.loses.toString(),
                        color = textColor,
                        style = textStyle,
                        onClick = { onTeamResultClicked(TeamResultUiModel(teamUiModel, TeamResultOption.Loses)) },
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(verticalSpace),
            ) {
                Text(
                    text = stringResource(id = R.string.team_result_goals_conceded),
                    color = headerTextColor,
                    style = headerTextStyle,
                )
                teamUiModelList.forEach { teamUiModel ->
                    Row(modifier = Modifier.tableCell()) {
                        TeamResultValueText(
                            text = teamUiModel.goals.toString(),
                            color = textColor,
                            style = textStyle,
                            onClick = { onTeamResultClicked(TeamResultUiModel(teamUiModel, TeamResultOption.Goals)) },
                        )
                        Text(
                            text = "-",
                            color = textColor,
                            style = textStyle,
                        )
                        TeamResultValueText(
                            text = teamUiModel.conceded.toString(),
                            color = textColor,
                            style = textStyle,
                            onClick = { onTeamResultClicked(TeamResultUiModel(teamUiModel, TeamResultOption.Conceded)) },
                        )
                    }
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(verticalSpace),
            ) {
                Text(
                    text = stringResource(id = R.string.team_result_goals_difference),
                    color = headerTextColor,
                    style = headerTextStyle,
                )
                teamUiModelList.forEach { teamUiModel ->
                    Text(
                        text = if (teamUiModel.goalsDifference > 0) {
                            "+${teamUiModel.goalsDifference}"
                        } else {
                            "${teamUiModel.goalsDifference}"
                        },
                        color = textColor,
                        style = textStyle,
                        modifier = Modifier.tableCell(),
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(verticalSpace),
            ) {
                Text(
                    text = stringResource(id = R.string.team_result_points),
                    color = headerTextColor,
                    style = headerTextStyle,
                )
                teamUiModelList.forEach { teamUiModel ->
                    TeamResultValueText(
                        text = teamUiModel.points.toString(),
                        color = textColor,
                        style = textStyleBold,
                        onClick = { onTeamResultClicked(TeamResultUiModel(teamUiModel, TeamResultOption.Points)) },
                    )
                }
            }
        }
    }
}

@Composable
private fun TeamResultValueText(
    text: String,
    color: Color,
    style: TextStyle,
    onClick: () -> Unit,
) {
    Text(
        text = text,
        color = color,
        style = style,
        modifier = Modifier
            .tableCell()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            )
    )
}

@Composable
private fun TeamsResultsLockedBlock(onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 16.dp)
            .padding(horizontal = 16.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surface)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(vertical = 48.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                painter = painterResource(id = R.drawable.ic_lock),
                contentDescription = "GameScreenTeamsLockIcon",
                tint = MaterialTheme.colorScheme.outline,
                modifier = Modifier.size(48.dp),
            )
            Text(
                text = stringResource(id = R.string.team_result_limited_text),
                color = MaterialTheme.colorScheme.outline,
                style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.Center,
            )
        }
    }
}
