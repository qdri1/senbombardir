package com.alimapps.senbombardir.ui.screen.results

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.alimapps.senbombardir.R
import com.alimapps.senbombardir.utils.analytics.AnalyticsSource
import com.alimapps.senbombardir.data.source.HiddenColumnsStorage
import com.alimapps.senbombardir.ui.model.BestPlayerUiModel
import com.alimapps.senbombardir.ui.model.ChampionsUiModel
import com.alimapps.senbombardir.ui.model.PlayerResultUiModel
import com.alimapps.senbombardir.ui.model.PlayerUiModel
import com.alimapps.senbombardir.ui.model.TeamResultUiModel
import com.alimapps.senbombardir.ui.navigation.NavigationItem
import com.alimapps.senbombardir.ui.screen.game.widget.block.PlayersResultsBlock
import com.alimapps.senbombardir.ui.screen.game.widget.block.TeamsResultsBlock
import com.alimapps.senbombardir.ui.screen.game.widget.bottomsheet.BestPlayersBottomSheet
import com.alimapps.senbombardir.ui.screen.game.widget.bottomsheet.ChampionsBottomSheet
import com.alimapps.senbombardir.ui.screen.game.widget.bottomsheet.ConfirmationBottomSheet
import com.alimapps.senbombardir.ui.screen.game.widget.bottomsheet.CustomizeColumnsBottomSheet
import com.alimapps.senbombardir.ui.screen.game.widget.bottomsheet.PlayerResultBottomSheet
import com.alimapps.senbombardir.ui.screen.game.widget.bottomsheet.TeamResultBottomSheet
import com.alimapps.senbombardir.ui.screen.results.widget.GameResultsFunctionsBlock
import kotlinx.coroutines.flow.collectLatest
import org.koin.compose.koinInject

@Composable
fun GameResultsScreen(
    navController: NavController,
    viewModel: GameResultsViewModel,
    hiddenColumnsStorage: HiddenColumnsStorage = koinInject(),
) {
    GameResultsScreenContent(
        navController = navController,
        viewModel = viewModel,
        hiddenColumnsStorage = hiddenColumnsStorage,
        onAction = viewModel::action,
    )
}

@Composable
private fun GameResultsScreenContent(
    navController: NavController,
    viewModel: GameResultsViewModel,
    hiddenColumnsStorage: HiddenColumnsStorage,
    onAction: (GameResultsAction) -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    LifecycleResumeEffect(Unit) {
        onAction(GameResultsAction.OnScreenResumed)
        onPauseOrDispose {}
    }

    var hiddenOptions by remember { mutableStateOf(hiddenColumnsStorage.load(viewModel.gameId)) }
    var showCustomizeColumns by remember { mutableStateOf(false) }

    var showClearResultsConfirmation by remember { mutableStateOf(false) }
    var playerResultUiModel by remember { mutableStateOf<PlayerResultUiModel?>(null) }
    var teamResultUiModel by remember { mutableStateOf<TeamResultUiModel?>(null) }
    var bestPlayers by remember { mutableStateOf<List<BestPlayerUiModel>>(emptyList()) }
    var champions by remember { mutableStateOf<ChampionsUiModel?>(null) }
    var playerToRemove by remember { mutableStateOf<PlayerUiModel?>(null) }

    LaunchedEffect(Unit) {
        viewModel.effect.collectLatest { effect ->
            when (effect) {
                is GameResultsEffect.CloseScreen -> navController.navigateUp()
                is GameResultsEffect.OpenActivationScreen -> navController.navigate(NavigationItem.Activation.createRoute(effect.source))
                is GameResultsEffect.ShowClearResultsConfirmationBottomSheet -> showClearResultsConfirmation = true
                is GameResultsEffect.ShowBestPlayersBottomSheet -> bestPlayers = effect.bestPlayers
                is GameResultsEffect.ShowChampionsBottomSheet -> champions = effect.champions
                is GameResultsEffect.ShowSnackbar -> {
                    snackbarHostState.showSnackbar(message = context.getString(effect.stringRes))
                }
                is GameResultsEffect.ShowRemovePlayerConfirmationBottomSheet -> playerToRemove = effect.playerUiModel
            }
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.ArrowBack,
                    contentDescription = "GameResultsScreenArrowBackIcon",
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable { onAction(GameResultsAction.OnBackClicked) }
                )
                Text(
                    text = stringResource(id = R.string.function_all_results),
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 4.dp)
                )
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) {
        Box(
            modifier = Modifier
                .background(MaterialTheme.colorScheme.background)
                .fillMaxSize()
                .padding(it),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 16.dp)
            ) {
                if (uiState.teamUiModelList.size > 2) {
                    TeamsResultsBlock(
                        teamUiModelList = uiState.teamUiModelList,
                        uiLimited = uiState.uiLimited,
                        onTeamResultClicked = { teamResultUiModel = it },
                        onLockedClicked = { onAction(GameResultsAction.OnLockedBlockClicked(AnalyticsSource.TEAMS_TABLE)) },
                    )
                }

                if (uiState.playerUiModelList.isNotEmpty()) {
                    PlayersResultsBlock(
                        playerUiModelList = uiState.playerUiModelList,
                        uiLimited = uiState.uiLimited,
                        hiddenOptions = hiddenOptions,
                        onPlayerResultClicked = { playerResultUiModel = it },
                        onRemovePlayerClicked = { onAction(GameResultsAction.OnRemovePlayerHistoryClicked(it)) },
                        onCustomizeClicked = { showCustomizeColumns = true },
                        onLockedClicked = { onAction(GameResultsAction.OnLockedBlockClicked(AnalyticsSource.PLAYERS_TABLE)) },
                    )
                }

                GameResultsFunctionsBlock(
                    uiLimited = uiState.uiLimited,
                    showChampions = uiState.teamUiModelList.size > 2,
                    onAction = onAction,
                )
            }
        }
    }

    when {
        teamResultUiModel != null -> teamResultUiModel?.let {
            TeamResultBottomSheet(
                teamResultUiModel = it,
                onSaveTeamResultClicked = { result, value ->
                    teamResultUiModel = null
                    onAction(GameResultsAction.OnSaveTeamResultClicked(teamResultUiModel = result, teamResultValue = value))
                },
                onDismissed = { teamResultUiModel = null },
            )
        }
        playerResultUiModel != null -> playerResultUiModel?.let {
            PlayerResultBottomSheet(
                playerResultUiModel = it,
                onSavePlayerResultClicked = { p1, p2 ->
                    playerResultUiModel = null
                    onAction(GameResultsAction.OnSavePlayerResultClicked(playerResultUiModel = p1, playerResultValue = p2))
                },
                onDismissed = { playerResultUiModel = null },
            )
        }
        showClearResultsConfirmation -> {
            ConfirmationBottomSheet(
                title = stringResource(id = R.string.clear_all_results_title),
                onPositiveClicked = {
                    showClearResultsConfirmation = false
                    onAction(GameResultsAction.OnClearResultsConfirmationClicked)
                },
                onNegativeClicked = { showClearResultsConfirmation = false },
                onDismissed = { showClearResultsConfirmation = false },
            )
        }
        playerToRemove != null -> playerToRemove?.let { player ->
            ConfirmationBottomSheet(
                title = stringResource(id = R.string.remove_player_history_title, player.name),
                onPositiveClicked = {
                    playerToRemove = null
                    onAction(GameResultsAction.OnRemovePlayerHistoryConfirmationClicked(player))
                },
                onNegativeClicked = { playerToRemove = null },
                onDismissed = { playerToRemove = null },
            )
        }
        bestPlayers.isNotEmpty() -> {
            BestPlayersBottomSheet(
                bestPlayers = bestPlayers,
                onDismissed = { bestPlayers = emptyList() },
            )
        }
        champions != null -> {
            champions?.let {
                ChampionsBottomSheet(
                    champions = it,
                    onDismissed = { champions = null },
                )
            }
        }
        showCustomizeColumns -> {
            CustomizeColumnsBottomSheet(
                hiddenOptions = hiddenOptions,
                onToggleOption = { option ->
                    hiddenOptions = if (hiddenOptions.contains(option)) {
                        hiddenOptions - option
                    } else {
                        hiddenOptions + option
                    }
                    hiddenColumnsStorage.save(viewModel.gameId, hiddenOptions)
                },
                onDismissed = { showCustomizeColumns = false },
            )
        }
    }
}