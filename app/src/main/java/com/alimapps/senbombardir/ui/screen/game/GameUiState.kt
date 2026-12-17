package com.alimapps.senbombardir.ui.screen.game

import com.alimapps.senbombardir.domain.model.BillingType
import com.alimapps.senbombardir.ui.model.GameHistoryEntryUiModel
import com.alimapps.senbombardir.ui.model.GameUiModel
import com.alimapps.senbombardir.ui.model.LiveGameUiModel
import com.alimapps.senbombardir.ui.model.NextPlayingTeamsUiModel
import com.alimapps.senbombardir.ui.model.PlayerUiModel
import com.alimapps.senbombardir.ui.model.TeamUiModel
import com.alimapps.senbombardir.ui.model.types.PitchSurface

data class GameUiState(
    val gameUiModel: GameUiModel? = null,
    val liveGameUiModel: LiveGameUiModel? = null,
    val teamUiModelList: List<TeamUiModel> = emptyList(),
    val nextPlayingTeamsUiModelList: List<NextPlayingTeamsUiModel> = emptyList(),
    val restTeamUiModelList: List<TeamUiModel> = emptyList(),
    val lastPlayedGamesUiModelList: List<GameHistoryEntryUiModel> = emptyList(),
    val playerUiModelList: List<PlayerUiModel> = emptyList(),
    val showLeftTeamOptionsDropdown: Boolean = false,
    val showRightTeamOptionsDropdown: Boolean = false,
    val showLeftTeamChangeDropdown: Boolean = false,
    val showRightTeamChangeDropdown: Boolean = false,
    val isTimerPlay: Boolean = false,
    val billingType: BillingType = BillingType.Lifetime,
    val uiLimited: Boolean = false,
    val pitchSurface: PitchSurface = PitchSurface.Grass,
)