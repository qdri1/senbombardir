package com.alimapps.senbombardir.ui.screen.results

import com.alimapps.senbombardir.ui.model.BestPlayerUiModel
import com.alimapps.senbombardir.ui.model.ChampionsUiModel
import com.alimapps.senbombardir.ui.model.PlayerUiModel
import com.alimapps.senbombardir.ui.utils.DebounceEffect

sealed interface GameResultsEffect : DebounceEffect {
    data object CloseScreen : GameResultsEffect
    class OpenActivationScreen(val source: String) : GameResultsEffect
    data object ShowClearResultsConfirmationBottomSheet : GameResultsEffect
    class ShowBestPlayersBottomSheet(val bestPlayers: List<BestPlayerUiModel>) : GameResultsEffect
    class ShowChampionsBottomSheet(val champions: ChampionsUiModel) : GameResultsEffect
    class ShowSnackbar(val stringRes: Int) : GameResultsEffect
    class ShowRemovePlayerConfirmationBottomSheet(val playerUiModel: PlayerUiModel) : GameResultsEffect
}