package com.alimapps.senbombardir.ui.screen.game

import com.alimapps.senbombardir.ui.model.BestPlayerUiModel
import com.alimapps.senbombardir.ui.model.ChampionsUiModel
import com.alimapps.senbombardir.ui.model.GameHistoryEntryUiModel
import com.alimapps.senbombardir.ui.model.LiveGameResultUiModel
import com.alimapps.senbombardir.ui.model.OptionPlayersUiModel
import com.alimapps.senbombardir.ui.model.PlayerResultUiModel
import com.alimapps.senbombardir.ui.model.TeamResultUiModel
import com.alimapps.senbombardir.ui.utils.DebounceEffect

sealed interface GameEffect : DebounceEffect {
    data object CloseScreen : GameEffect
    data object CloseScreenWithResult : GameEffect
    class OpenUpdateGame(val gameId: Long) : GameEffect
    class OpenGameResultsScreen(val gameId: Long) : GameEffect
    data object OpenSoundSettingsScreen : GameEffect
    class ShowOptionPlayersBottomSheet(val optionPlayersUiModel: OptionPlayersUiModel) : GameEffect
    class ShowPlayerResultBottomSheet(val playerResultUiModel: PlayerResultUiModel) : GameEffect
    class ShowTeamResultBottomSheet(val teamResultUiModel: TeamResultUiModel) : GameEffect
    class ShowLiveGameResultBottomSheet(val liveGameResultUiModel: LiveGameResultUiModel) : GameEffect
    data object ShowStayTeamSelectionBottomSheet : GameEffect
    data object ShowDeleteGameConfirmationBottomSheet : GameEffect
    data object ShowClearResultsConfirmationBottomSheet : GameEffect
    data object ShowFinishGameConfirmationBottomSheet : GameEffect
    data object ShowGoBackConfirmationBottomSheet : GameEffect
    data object ShowGameInfoBottomSheet : GameEffect
    class OpenActivationScreen(val source: String, val fromLimit: Boolean = false) : GameEffect
    class ShowBestPlayersBottomSheet(val bestPlayers: List<BestPlayerUiModel>) : GameEffect
    class ShowChampionsBottomSheet(val champions: ChampionsUiModel) : GameEffect
    class ShowGameHistoryBottomSheet(val gameHistory: List<GameHistoryEntryUiModel>) : GameEffect
    class ShowSnackbar(val stringRes: Int) : GameEffect
}