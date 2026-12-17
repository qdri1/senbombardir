package com.alimapps.senbombardir.ui.screen.game

import android.content.Context
import android.os.Bundle
import android.os.CountDownTimer
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.annotation.RawRes
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import com.alimapps.senbombardir.ui.utils.MatchTimerService
import com.alimapps.senbombardir.data.source.HiddenColumnsStorage
import com.alimapps.senbombardir.R
import com.alimapps.senbombardir.data.model.GameHistoryActionEventModel
import com.alimapps.senbombardir.data.model.GameHistoryEntryModel
import com.alimapps.senbombardir.data.repository.BillingRepository
import com.alimapps.senbombardir.data.repository.GameHistoryRepository
import com.alimapps.senbombardir.data.repository.GameRepository
import com.alimapps.senbombardir.data.repository.LanguageRepository
import com.alimapps.senbombardir.data.repository.LiveGameRepository
import com.alimapps.senbombardir.data.repository.PlayerHistoryRepository
import com.alimapps.senbombardir.data.repository.PlayerRepository
import com.alimapps.senbombardir.data.repository.SoundSettingsRepository
import com.alimapps.senbombardir.data.repository.TeamHistoryRepository
import com.alimapps.senbombardir.data.repository.TeamRepository
import com.alimapps.senbombardir.ui.model.BestPlayerUiModel
import com.alimapps.senbombardir.ui.model.ChampionsScore
import com.alimapps.senbombardir.ui.model.ChampionsUiModel
import com.alimapps.senbombardir.ui.model.GameUiModel
import com.alimapps.senbombardir.ui.model.toGameModel
import com.alimapps.senbombardir.ui.model.LiveGameResultUiModel
import com.alimapps.senbombardir.ui.model.LiveGameUiModel
import com.alimapps.senbombardir.ui.model.OptionPlayersUiModel
import com.alimapps.senbombardir.ui.model.PlayerResultUiModel
import com.alimapps.senbombardir.ui.model.PlayerUiModel
import com.alimapps.senbombardir.ui.model.TeamResultUiModel
import com.alimapps.senbombardir.ui.model.TeamUiModel
import com.alimapps.senbombardir.ui.model.toLiveGameModel
import com.alimapps.senbombardir.ui.model.toPlayerHistoryModel
import com.alimapps.senbombardir.ui.model.toPlayerModel
import com.alimapps.senbombardir.ui.model.toTeamHistoryModel
import com.alimapps.senbombardir.ui.model.toTeamModel
import com.alimapps.senbombardir.ui.model.valueOf
import com.alimapps.senbombardir.ui.model.withValue
import com.alimapps.senbombardir.ui.model.types.BestPlayerOption
import com.alimapps.senbombardir.ui.model.types.GameFunction
import com.alimapps.senbombardir.ui.model.types.GameRuleTeam2
import com.alimapps.senbombardir.ui.model.types.GameRuleTeam3
import com.alimapps.senbombardir.ui.model.types.GameRuleTeam4
import com.alimapps.senbombardir.ui.model.types.GameSoundSetting
import com.alimapps.senbombardir.ui.model.types.GameSounds
import com.alimapps.senbombardir.ui.model.types.TeamOption
import com.alimapps.senbombardir.ui.model.types.TeamQuantity
import com.alimapps.senbombardir.ui.screen.add.game.result.UpdateGameResult
import com.alimapps.senbombardir.domain.model.AppLanguage
import com.alimapps.senbombardir.domain.model.BillingType
import com.alimapps.senbombardir.ui.model.NextPlayingTeamsUiModel
import com.alimapps.senbombardir.ui.utils.debounceEffect
import com.alimapps.senbombardir.utils.empty
import com.alimapps.senbombardir.utils.orDefault
import com.alimapps.senbombardir.utils.toMillis
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale
import com.alimapps.senbombardir.utils.analytics.Analytics
import com.alimapps.senbombardir.utils.analytics.AnalyticsEvent
import com.alimapps.senbombardir.utils.analytics.AnalyticsParam
import com.alimapps.senbombardir.utils.analytics.AnalyticsSource
import com.alimapps.senbombardir.utils.analytics.analyticsValue
import java.util.UUID
import java.util.concurrent.TimeUnit
import kotlin.random.Random
import kotlin.time.Duration.Companion.milliseconds

private const val LIMIT_PAYWALL_DELAY_MS = 500L

class GameViewModel(
    val gameId: Long,
    private val gameRepository: GameRepository,
    private val liveGameRepository: LiveGameRepository,
    private val teamRepository: TeamRepository,
    private val teamHistoryRepository: TeamHistoryRepository,
    private val playerRepository: PlayerRepository,
    private val playerHistoryRepository: PlayerHistoryRepository,
    private val languageRepository: LanguageRepository,
    private val gameHistoryRepository: GameHistoryRepository,
    private val billingRepository: BillingRepository,
    private val soundSettingsRepository: SoundSettingsRepository,
    private val hiddenColumnsStorage: HiddenColumnsStorage,
    private val analytics: Analytics,
    private val context: Context,
) : ViewModel(), TextToSpeech.OnInitListener {

    private var isGameOpenedTracked = false
    private var isLimitReachedTracked = false
    private var isBillingStateInitialized = false

    private val _uiState = MutableStateFlow(
        GameUiState(billingType = billingRepository.getCurrentBillingType())
    )
    val uiState: StateFlow<GameUiState> = _uiState

    private val _effect = MutableSharedFlow<GameEffect>()
    val effect: Flow<GameEffect> get() = _effect.debounceEffect()

    private val _timerValueState = mutableStateOf(String.empty)
    val timerValueState: State<String> = _timerValueState

    private var timer: CountDownTimer? = null
    private var timerValue: Long = 0L

    private val mediaPlayer: ExoPlayer = ExoPlayer.Builder(context).build()
    private var textToSpeech: TextToSpeech = TextToSpeech(context, this)
    private var isTextToSpeechInitialized = false

    private val isLive: Boolean
        get() = uiState.value.liveGameUiModel?.isLive ?: false

    private val uiLimited: Boolean
        get() = uiState.value.uiLimited

    private val timeInMinutes: Int
        get() = uiState.value.gameUiModel?.timeInMinutes.orDefault()

    private var oldTeamId: Long
        get() = liveGameRepository.getLastLeftTeamId(gameId) ?: 0L
        set(value) = liveGameRepository.saveLastLeftTeamId(gameId, value)

    private var pendingGameDurationSeconds: Int = 0
    private var isGameDeleted = false
    private val currentGameActions = mutableListOf<PendingGameAction>()

    private data class PendingGameAction(
        val teamName: String,
        val teamColor: String,
        val playerName: String,
        val playerNumber: Int?,
        val actionType: String,
        val elapsedSeconds: Int,
    )

    private val selectedLanguage = languageRepository.getSelectedLanguage() ?: AppLanguage.RU

    init {
        fetchGame()
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val language = if (selectedLanguage == AppLanguage.KZ) {
                AppLanguage.RU
            } else {
                selectedLanguage
            }

            textToSpeech.language = Locale.forLanguageTag(language.code)
            textToSpeech.voices
                ?.find { it.name.contains(language.code, ignoreCase = true) }
                ?.let { textToSpeech.voice = it }
            isTextToSpeechInitialized = true
        }
    }

    fun action(action: GameAction) {
        when (action) {
            is GameAction.OnBackClicked -> onBackClicked()
            is GameAction.OnScreenResumed -> setBillingType()
            is GameAction.OnGoBackConfirmationClicked -> setEffectSafely(GameEffect.CloseScreen)
            is GameAction.OnDeleteGameConfirmationClicked -> onDeleteGameConfirmationClicked()
            is GameAction.OnClearResultsConfirmationClicked -> onClearResultsConfirmationClicked()
            is GameAction.OnStartFinishButtonClicked -> onStartFinishButtonClicked()
            is GameAction.OnFinishGameConfirmationClicked -> finishGame()
            is GameAction.OnTimerClicked -> onTimerClicked()
            is GameAction.OnLeftTeamClicked -> onLeftTeamClicked()
            is GameAction.OnRightTeamClicked -> onRightTeamClicked()
            is GameAction.OnLeftTeamOptionSelected -> onLeftTeamOptionSelected(action.option)
            is GameAction.OnRightTeamOptionSelected -> onRightTeamOptionSelected(action.option)
            is GameAction.OnTeamChangeIconClicked -> onTeamChangeIconClicked()
            is GameAction.OnDopClicked -> {
                trackGameEvent(AnalyticsEvent.SOUND_PLAYED, AnalyticsParam.SOUND to GameSounds.DopTep.analyticsValue)
                playDopTepSound()
            }
            is GameAction.OnLeftTeamChangeClicked -> onLeftTeamChangeClicked(action.teamId)
            is GameAction.OnRightTeamChangeClicked -> onRightTeamChangeClicked(action.teamId)
            is GameAction.OnOptionPlayersSelected -> onOptionPlayersSelected(action.teamId, action.playerUiModel, action.option)
            is GameAction.OnOptionPlayersAutoGoalSelected -> onOptionPlayersAutoGoalSelected(action.teamId, action.text)
            is GameAction.OnStayTeamSelectionBottomSheetDismissed -> onStayTeamSelectionBottomSheetDismissed()
            is GameAction.OnLeftTeamStayClicked -> onLeftTeamStayClicked()
            is GameAction.OnRightTeamStayClicked -> onRightTeamStayClicked()
            is GameAction.OnSoundClicked -> onSoundClicked(action.sound)
            is GameAction.OnFunctionClicked -> onFunctionClicked(action.function)
            is GameAction.OnInterceptionNavigationResult -> onInterceptionNavigationResult(action.result)
            is GameAction.OnPlayerResultClicked -> setEffectSafely(GameEffect.ShowPlayerResultBottomSheet(action.playerResultUiModel))
            is GameAction.OnSavePlayerResultClicked -> onSavePlayerResultClicked(action.playerResultUiModel, action.playerResultValue)
            is GameAction.OnTeamResultClicked -> setEffectSafely(GameEffect.ShowTeamResultBottomSheet(action.teamResultUiModel))
            is GameAction.OnSaveTeamResultClicked -> onSaveTeamResultClicked(action.teamResultUiModel, action.teamResultValue)
            is GameAction.OnLiveGameResultClicked -> onLiveGameResultClicked(action.liveGameResultUiModel)
            is GameAction.OnSaveLiveGameResultClicked -> onSaveLiveGameResultClicked(action.liveGameResultUiModel, action.teamGoalsValue)
            is GameAction.OnLockedBlockClicked -> openActivationScreen(source = action.source)
            is GameAction.OnLastPlayedGamesClicked -> if (uiLimited) {
                openActivationScreen(source = AnalyticsSource.HISTORY)
            } else {
                onHistoryClicked()
            }
            is GameAction.OnPremiumBadgeClicked -> setEffectSafely(GameEffect.OpenActivationScreen(source = AnalyticsSource.GAME))
        }
    }

    private fun speak(text: String, onComplete: () -> Unit) {
        if (uiLimited) {
            return
        }

        val onVoiceComplete = {
            if (isSoundEnabled(GameSoundSetting.ActionSounds)) onComplete()
        }

        if (!isSoundEnabled(GameSoundSetting.ActionVoice)) {
            onVoiceComplete()
            return
        }

        if (isTextToSpeechInitialized) {
            val utteranceId = UUID.randomUUID().toString()

            textToSpeech.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {}
                override fun onDone(utteranceId: String?) { onVoiceComplete() }
                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {}
            })

            textToSpeech.speak(text, TextToSpeech.QUEUE_FLUSH, Bundle(), utteranceId)
        }
    }

    private fun fetchGame() {
        viewModelScope.launch {
            gameRepository.getGame(gameId)?.let { gameUiModel ->
                val teamUiModelList = teamRepository.getTeams(gameUiModel.id)
                    .sortedWith(compareByDescending<TeamUiModel> { it.points }
                        .thenByDescending { it.goalsDifference }
                        .thenBy { it.name }
                    )
                val playerUiModelList = teamUiModelList.flatMap { teamUiModel ->
                    playerRepository.getPlayers(teamUiModel.id)
                }.sortedWith(compareByDescending<PlayerUiModel> { it.goals }
                    .thenByDescending { it.assists }
                    .thenByDescending { it.saves }
                    .thenByDescending { it.tackles + it.dribbles + it.shots + it.passes }
                    .thenBy { it.redCards }
                    .thenBy { it.yellowCards }
                    .thenByDescending { it.teamPoints }
                    .thenByDescending { it.teamGoalsDifference }
                    .thenBy { it.teamName }
                    .thenBy { it.number }
                    .thenBy { it.name }
                )
                val liveGameUiModel = liveGameRepository.getLiveGame(gameId)
                setState(
                    uiState.value.copy(
                        gameUiModel = gameUiModel,
                        teamUiModelList = teamUiModelList,
                        playerUiModelList = playerUiModelList,
                        liveGameUiModel = liveGameUiModel,
                        pitchSurface = gameUiModel.pitchSurface,
                    )
                )
                setNextPlayingTeamsUiModelList()
                setTimerValue()
                setBillingType()
                if (!isGameOpenedTracked) {
                    isGameOpenedTracked = true
                    trackGameEvent(
                        AnalyticsEvent.GAME_OPENED,
                        AnalyticsParam.MATCHES_PLAYED to liveGameUiModel?.gameCount,
                        AnalyticsParam.LIMITED to uiState.value.uiLimited,
                    )
                }
            }
        }
    }

    private fun setNextPlayingTeamsUiModelList() {
        val gameUiModel = uiState.value.gameUiModel ?: return

        when (gameUiModel.teamQuantity) {
            TeamQuantity.Team2 -> Unit
            TeamQuantity.Team3 -> when (gameUiModel.gameRule) {
                GameRuleTeam3.ONLY_2_GAMES -> setTeam3Only2GamesNextPlayingTeams()
                else -> setState(uiState.value.copy(nextPlayingTeamsUiModelList = emptyList()))
            }
            TeamQuantity.Team4 -> uiState.value.liveGameUiModel?.let { liveGameUiModel ->
                val restTeamUiModelList = uiState.value.teamUiModelList.filter { teamUiModel ->
                    teamUiModel.id !in listOf(liveGameUiModel.leftTeamId, liveGameUiModel.rightTeamId)
                }
                setState(
                    uiState.value.copy(
                        restTeamUiModelList = restTeamUiModelList.sortedBy { it.id == oldTeamId },
                        nextPlayingTeamsUiModelList = when (gameUiModel.gameRule) {
                            GameRuleTeam4.ONLY_2_GAMES -> getTeam4Only2GamesNextPlayingTeams(liveGameUiModel)
                            GameRuleTeam4.ROUND_ROBIN -> getTeam4RoundRobinNextPlayingTeams(liveGameUiModel)
                            else -> emptyList()
                        },
                    )
                )
            }
            TeamQuantity.Team5, TeamQuantity.Team6, TeamQuantity.Team7, TeamQuantity.Team8, TeamQuantity.Team9, TeamQuantity.Team10, TeamQuantity.Team11, TeamQuantity.Team12 -> {
                setState(
                    uiState.value.copy(
                        restTeamUiModelList = emptyList(),
                        nextPlayingTeamsUiModelList = emptyList(),
                    )
                )
                setLastPlayedGames()
            }
        }
    }

    private fun setTeam3Only2GamesNextPlayingTeams() {
        val liveGameUiModel = uiState.value.liveGameUiModel ?: return
        val teamUiModelList = uiState.value.teamUiModelList

        val currentLeftTeam = teamUiModelList.find { it.id == liveGameUiModel.leftTeamId }
        val currentRightTeam = teamUiModelList.find { it.id == liveGameUiModel.rightTeamId }
        val restTeam = teamUiModelList.firstOrNull { teamUiModel ->
            teamUiModel.id !in listOf(liveGameUiModel.leftTeamId, liveGameUiModel.rightTeamId)
        }

        val (firstNextPlayingTeams, secondNextPlayingTeams) =
            if (liveGameUiModel.leftTeamWinCount > liveGameUiModel.rightTeamWinCount) {
                Pair(
                    first = NextPlayingTeamsUiModel(
                        leftTeam = restTeam,
                        rightTeam = currentRightTeam
                    ),
                    second = NextPlayingTeamsUiModel(
                        leftTeam = restTeam,
                        rightTeam = currentLeftTeam
                    )
                )
            } else {
                Pair(
                    first = NextPlayingTeamsUiModel(
                        leftTeam = currentLeftTeam,
                        rightTeam = restTeam
                    ),
                    second = NextPlayingTeamsUiModel(
                        leftTeam = currentRightTeam,
                        rightTeam = restTeam
                    )
                )
            }

        setState(
            uiState.value.copy(
                nextPlayingTeamsUiModelList = listOf(
                    firstNextPlayingTeams,
                    secondNextPlayingTeams,
                ),
            )
        )
    }

    private fun setTimerValue() {
        if (isLive) {
            val savedTimerValue = liveGameRepository.getTimerValue(gameId)
            timerValue = if (savedTimerValue > 0L) {
                savedTimerValue
            } else {
                timeInMinutes.toMillis()
            }
            _timerValueState.value = timerValue.toStringTime()
        } else {
            timerValue = timeInMinutes.toMillis()
            _timerValueState.value = timerValue.toStringTime()
        }
    }

    private fun setBillingType() {
        val wasLimited = uiState.value.uiLimited
        val billingType = billingRepository.getCurrentBillingType()
        val isBillingTypeChanged = uiState.value.billingType != billingType
        val teamQuantity = uiState.value.gameUiModel?.teamQuantity
        val gameCount = uiState.value.liveGameUiModel?.gameCount ?: 0
        val uiLimited = billingType == BillingType.Limited && if (teamQuantity == TeamQuantity.Team2) {
            gameCount >= 1
        } else {
            gameCount >= 5
        }
        setState(
            uiState.value.copy(
                billingType = billingType,
                uiLimited = uiLimited,
            )
        )
        if (uiLimited && !isLimitReachedTracked && !isBillingTypeChanged) {
            isLimitReachedTracked = true
            trackGameEvent(
                AnalyticsEvent.LIMIT_REACHED,
                AnalyticsParam.MATCHES_PLAYED to gameCount,
            )
        }

        if (isBillingStateInitialized && !wasLimited && uiLimited && !isBillingTypeChanged) {
            showLimitPaywall()
        }
        if (uiState.value.liveGameUiModel != null) {
            isBillingStateInitialized = true
        }
    }

    private fun showLimitPaywall() {
        viewModelScope.launch {
            delay(LIMIT_PAYWALL_DELAY_MS.milliseconds)
            setEffect(GameEffect.OpenActivationScreen(source = AnalyticsSource.LIMIT_AUTO, fromLimit = true))
        }
    }

    private fun onBackClicked() {
        if (isLive) {
            setEffectSafely(GameEffect.ShowGoBackConfirmationBottomSheet)
        } else {
            setEffectSafely(GameEffect.CloseScreen)
        }
    }

    private fun onDeleteGameClicked() {
        if (isLive) {
            setEffectSafely(GameEffect.ShowSnackbar(R.string.delete_game_snackbar_text))
            return
        }
        setEffectSafely(GameEffect.ShowDeleteGameConfirmationBottomSheet)
    }

    private fun onDeleteGameConfirmationClicked() = viewModelScope.launch {
        isGameDeleted = true
        stopTimer()
        gameRepository.deleteGame(gameId)
        liveGameRepository.clearGameData(gameId)
        hiddenColumnsStorage.clear(gameId)
        setEffect(GameEffect.CloseScreenWithResult)
    }

    private fun onClearResultsClicked() {
        if (isLive) {
            setEffectSafely(GameEffect.ShowSnackbar(R.string.finish_game_snackbar_text))
            return
        }
        setEffectSafely(GameEffect.ShowClearResultsConfirmationBottomSheet)
    }

    private fun onClearResultsConfirmationClicked() = viewModelScope.launch {
        val teams = teamRepository.getTeams(gameId)
        teams.forEach { teamUiModel ->
            val teamModel = teamUiModel.copy(
                games = 0,
                wins = 0,
                draws = 0,
                loses = 0,
                goals = 0,
                conceded = 0,
                points = 0,
            ).toTeamModel()
            teamRepository.updateTeam(teamModel)

            playerRepository.getPlayers(teamUiModel.id).forEach { playerUiModel ->
                val playerModel = playerUiModel.copy(
                    goals = 0,
                    assists = 0,
                    dribbles = 0,
                    passes = 0,
                    shots = 0,
                    saves = 0,
                    tackles = 0,
                    yellowCards = 0,
                    redCards = 0,
                ).toPlayerModel()
                playerRepository.updatePlayer(playerModel)
            }
        }

        liveGameRepository.getLiveGame(gameId)?.let { liveGameUiModel ->
            val firstTeam = teams.getOrNull(0)
            val secondTeam = teams.getOrNull(1)
            val liveGameModel = liveGameUiModel.copy(
                leftTeamId = firstTeam?.id ?: liveGameUiModel.leftTeamId,
                leftTeamName = firstTeam?.name ?: liveGameUiModel.leftTeamName,
                leftTeamColor = firstTeam?.color ?: liveGameUiModel.leftTeamColor,
                rightTeamId = secondTeam?.id ?: liveGameUiModel.rightTeamId,
                rightTeamName = secondTeam?.name ?: liveGameUiModel.rightTeamName,
                rightTeamColor = secondTeam?.color ?: liveGameUiModel.rightTeamColor,
                leftTeamGoals = 0,
                leftTeamWinCount = 0,
                rightTeamGoals = 0,
                rightTeamWinCount = 0,
                gameCount = 0,
                isLive = false,
            ).toLiveGameModel()

            liveGameRepository.updateLiveGame(liveGameModel)
        }
        liveGameRepository.clearLastLeftTeamId(gameId)
        liveGameRepository.clearTeamOrder(gameId)
        liveGameRepository.clearRoundRobinStart(gameId)

        gameHistoryRepository.deleteGameHistory(gameId)
        setModifiedAt()
        fetchGame()
    }

    private fun onBestPlayersClicked() {
        val bestPlayers = mutableListOf<BestPlayerUiModel>()
        val playerList = uiState.value.playerUiModelList

        playerList.maxByOrNull {
            (it.goals * 3) + (it.assists * 2) + (it.saves * 2) + it.tackles + it.dribbles + it.passes + it.shots - it.yellowCards - (it.redCards * 3)
        }?.let { best ->
            bestPlayers.add(
                BestPlayerUiModel(
                    option = BestPlayerOption.BestPlayer,
                    playerUiModel = best
                )
            )
        }

        val statOptions = listOf(
            Triple(BestPlayerOption.Goals, { it: PlayerUiModel -> it.goals > 0 }, { it: PlayerUiModel -> it.goals }),
            Triple(BestPlayerOption.Assists, { it: PlayerUiModel -> it.assists > 0 }, { it: PlayerUiModel -> it.assists }),
            Triple(BestPlayerOption.Saves, { it: PlayerUiModel -> it.saves > 0 }, { it: PlayerUiModel -> it.saves }),
            Triple(BestPlayerOption.Tackles, { it: PlayerUiModel -> it.tackles > 0 }, { it: PlayerUiModel -> it.tackles }),
            Triple(BestPlayerOption.Dribbles, { it: PlayerUiModel -> it.dribbles > 0 }, { it: PlayerUiModel -> it.dribbles }),
            Triple(BestPlayerOption.Passes, { it: PlayerUiModel -> it.passes > 0 }, { it: PlayerUiModel -> it.passes }),
            Triple(BestPlayerOption.Shots, { it: PlayerUiModel -> it.shots > 0 }, { it: PlayerUiModel -> it.shots }),
        )

        statOptions.forEach { (option, filter, selector) ->
            playerList.filter(filter).maxByOrNull(selector)?.let { best ->
                bestPlayers.add(
                    BestPlayerUiModel(
                        option = option,
                        playerUiModel = best
                    )
                )
            }
        }

        playerList.filter { it.yellowCards > 0 || it.redCards > 0 }
            .reversed()
            .maxByOrNull { it.yellowCards + (it.redCards * 3) }
            ?.let { aggressivePlayer ->
                bestPlayers.add(
                    BestPlayerUiModel(
                        option = BestPlayerOption.AggressivePlayer,
                        playerUiModel = aggressivePlayer
                    )
                )
            }

        setEffectSafely(GameEffect.ShowBestPlayersBottomSheet(bestPlayers = bestPlayers))
    }

    private fun onChampionsClicked() {
        if (uiState.value.gameUiModel?.teamQuantity == TeamQuantity.Team2) {
            onTeam2ChampionsClicked()
            return
        }
        val championTeam = uiState.value.teamUiModelList.firstOrNull()
        if (championTeam == null || championTeam.games == 0) {
            setEffectSafely(GameEffect.ShowSnackbar(R.string.champions_empty))
            return
        }
        val players = uiState.value.playerUiModelList.filter { it.teamId == championTeam.id }
        setEffectSafely(GameEffect.ShowChampionsBottomSheet(champions = ChampionsUiModel.make(team = championTeam, players = players)))
    }

    private fun onTeam2ChampionsClicked() {
        val liveGame = uiState.value.liveGameUiModel ?: return
        if (liveGame.leftTeamGoals == liveGame.rightTeamGoals) {
            setEffectSafely(GameEffect.ShowSnackbar(R.string.champions_draw))
            return
        }
        val isLeftLeading = liveGame.leftTeamGoals > liveGame.rightTeamGoals
        val championTeamId = if (isLeftLeading) liveGame.leftTeamId else liveGame.rightTeamId
        val championTeam = uiState.value.teamUiModelList.firstOrNull { it.id == championTeamId } ?: return
        val score = if (isLeftLeading) {
            ChampionsScore(goals = liveGame.leftTeamGoals, conceded = liveGame.rightTeamGoals)
        } else {
            ChampionsScore(goals = liveGame.rightTeamGoals, conceded = liveGame.leftTeamGoals)
        }
        val players = uiState.value.playerUiModelList.filter { it.teamId == championTeam.id }
        setEffectSafely(GameEffect.ShowChampionsBottomSheet(champions = ChampionsUiModel.make(team = championTeam, players = players, score = score)))
    }

    private fun setLastPlayedGames() = viewModelScope.launch {
        val lastPlayedGames = gameHistoryRepository.getGameHistory(gameId).takeLast(LAST_PLAYED_GAMES_COUNT).reversed()
        setState(uiState.value.copy(lastPlayedGamesUiModelList = lastPlayedGames))
    }

    private fun onHistoryClicked() = viewModelScope.launch {
        val history = gameHistoryRepository.getGameHistory(gameId)
        setEffectSafely(GameEffect.ShowGameHistoryBottomSheet(history.reversed()))
    }

    private suspend fun saveGameHistory(liveGameUiModel: LiveGameUiModel) {
        val winnerTeamName = when {
            liveGameUiModel.isLeftTeamWin -> liveGameUiModel.leftTeamName
            liveGameUiModel.isRightTeamWin -> liveGameUiModel.rightTeamName
            else -> String.empty
        }
        val entryId = gameHistoryRepository.saveGameHistoryEntry(
            GameHistoryEntryModel(
                gameId = gameId,
                gameNumber = liveGameUiModel.gameCount + 1,
                leftTeamName = liveGameUiModel.leftTeamName,
                leftTeamColor = liveGameUiModel.leftTeamColor.hexColor,
                leftTeamGoals = liveGameUiModel.leftTeamGoals,
                rightTeamName = liveGameUiModel.rightTeamName,
                rightTeamColor = liveGameUiModel.rightTeamColor.hexColor,
                rightTeamGoals = liveGameUiModel.rightTeamGoals,
                winnerTeamName = winnerTeamName,
                durationSeconds = pendingGameDurationSeconds,
            )
        )
        currentGameActions.forEach { action ->
            gameHistoryRepository.saveGameHistoryActionEvent(
                GameHistoryActionEventModel(
                    historyEntryId = entryId,
                    teamName = action.teamName,
                    teamColor = action.teamColor,
                    playerName = action.playerName,
                    playerNumber = action.playerNumber,
                    actionType = action.actionType,
                    elapsedSeconds = action.elapsedSeconds,
                )
            )
        }
        currentGameActions.clear()
    }

    private fun onEditGameClicked() {
        if (isLive) {
            setEffectSafely(GameEffect.ShowSnackbar(R.string.update_game_snackbar_text))
            return
        }
        setEffectSafely(GameEffect.OpenUpdateGame(gameId))
    }

    private fun onInfoClicked() {
        setEffectSafely(GameEffect.ShowGameInfoBottomSheet)
    }

    private fun onAllResultsClicked() {
        if (isLive) {
            setEffectSafely(GameEffect.ShowSnackbar(R.string.open_game_results_snackbar_text))
            return
        }
        setEffectSafely(GameEffect.OpenGameResultsScreen(gameId))
    }

    private fun onStartFinishButtonClicked() {
        uiState.value.liveGameUiModel?.let { liveGameUiModel ->
            if (liveGameUiModel.isLive.not()) {
                startGame(liveGameUiModel)
            } else {
                setEffectSafely(GameEffect.ShowFinishGameConfirmationBottomSheet)
            }
        }
    }

    private fun onTimerClicked() {
        if (isLive) {
            if (timer != null) {
                stopTimer()
            } else {
                startTimer()
            }
        }
    }

    private fun onTeamChangeIconClicked() = viewModelScope.launch {
        uiState.value.liveGameUiModel?.let { liveGameUiModel ->
            val copyLiveGameUiModel = liveGameUiModel.copy(
                leftTeamId = liveGameUiModel.rightTeamId,
                leftTeamName = liveGameUiModel.rightTeamName,
                leftTeamColor = liveGameUiModel.rightTeamColor,
                leftTeamGoals = liveGameUiModel.rightTeamGoals,
                leftTeamWinCount = liveGameUiModel.rightTeamWinCount,
                rightTeamId = liveGameUiModel.leftTeamId,
                rightTeamName = liveGameUiModel.leftTeamName,
                rightTeamColor = liveGameUiModel.leftTeamColor,
                rightTeamGoals = liveGameUiModel.leftTeamGoals,
                rightTeamWinCount = liveGameUiModel.leftTeamWinCount,
            )
            setState(uiState.value.copy(liveGameUiModel = copyLiveGameUiModel))
            liveGameRepository.updateLiveGame(copyLiveGameUiModel.toLiveGameModel())
            restartTeam4RoundRobinCycle(copyLiveGameUiModel)
            setNextPlayingTeamsUiModelList()
        }
    }

    private fun onLeftTeamClicked() {
        if (isLive) {
            setState(uiState.value.copy(showLeftTeamOptionsDropdown = true))
        } else {
            if (uiState.value.teamUiModelList.size > 2) {
                setState(uiState.value.copy(showLeftTeamChangeDropdown = true))
            }
        }
    }

    private fun onRightTeamClicked() {
        if (isLive) {
            setState(uiState.value.copy(showRightTeamOptionsDropdown = true))
        } else {
            if (uiState.value.teamUiModelList.size > 2) {
                setState(uiState.value.copy(showRightTeamChangeDropdown = true))
            }
        }
    }

    private fun onLeftTeamOptionSelected(option: TeamOption?) {
        setState(uiState.value.copy(showLeftTeamOptionsDropdown = false))
        option?.let {
            uiState.value.liveGameUiModel?.let { liveGameUiModel ->
                val playerUiModelList = uiState.value.playerUiModelList.filter { playerUiModel ->
                    playerUiModel.teamId == liveGameUiModel.leftTeamId
                }.sortedWith(
                    compareBy<PlayerUiModel> { it.number == null }
                        .thenBy { it.number ?: Int.MAX_VALUE }
                        .thenBy { it.name }
                )
                val optionPlayersUiModel = OptionPlayersUiModel(
                    option = option,
                    teamId = liveGameUiModel.leftTeamId,
                    playerUiModelList = playerUiModelList,
                )
                setEffectSafely(GameEffect.ShowOptionPlayersBottomSheet(optionPlayersUiModel))
            }
        }
    }

    private fun onLeftTeamChangeClicked(teamId: Long?) {
        setState(uiState.value.copy(showLeftTeamChangeDropdown = false))
        teamId?.let {
            uiState.value.liveGameUiModel?.let { liveGameUiModel ->
                viewModelScope.launch {
                    uiState.value.teamUiModelList.find { it.id == teamId }?.let { nextTeam ->
                        val copyLiveGameUiModel = liveGameUiModel.copy(
                            leftTeamId = nextTeam.id,
                            leftTeamName = nextTeam.name,
                            leftTeamColor = nextTeam.color,
                            leftTeamGoals = 0,
                            leftTeamWinCount = 0,
                        )
                        setState(uiState.value.copy(liveGameUiModel = copyLiveGameUiModel))
                        liveGameRepository.updateLiveGame(copyLiveGameUiModel.toLiveGameModel())
                        restartTeam4RoundRobinCycle(copyLiveGameUiModel)
                        setNextPlayingTeamsUiModelList()
                    }
                }
            }
        }
    }

    private fun onRightTeamChangeClicked(teamId: Long?) {
        setState(uiState.value.copy(showRightTeamChangeDropdown = false))
        teamId?.let {
            uiState.value.liveGameUiModel?.let { liveGameUiModel ->
                viewModelScope.launch {
                    uiState.value.teamUiModelList.find { it.id == teamId }?.let { nextTeam ->
                        val copyLiveGameUiModel = liveGameUiModel.copy(
                            rightTeamId = nextTeam.id,
                            rightTeamName = nextTeam.name,
                            rightTeamColor = nextTeam.color,
                            rightTeamGoals = 0,
                            rightTeamWinCount = 0,
                        )
                        setState(uiState.value.copy(liveGameUiModel = copyLiveGameUiModel))
                        liveGameRepository.updateLiveGame(copyLiveGameUiModel.toLiveGameModel())
                        restartTeam4RoundRobinCycle(copyLiveGameUiModel)
                        setNextPlayingTeamsUiModelList()
                    }
                }
            }
        }
    }

    private fun onRightTeamOptionSelected(option: TeamOption?) {
        setState(uiState.value.copy(showRightTeamOptionsDropdown = false))
        option?.let {
            uiState.value.liveGameUiModel?.let { liveGameUiModel ->
                val playerUiModelList = uiState.value.playerUiModelList.filter { playerUiModel ->
                    playerUiModel.teamId == liveGameUiModel.rightTeamId
                }.sortedWith(
                    compareBy<PlayerUiModel> { it.number == null }
                        .thenBy { it.number ?: Int.MAX_VALUE }
                        .thenBy { it.name }
                )
                val optionPlayersUiModel = OptionPlayersUiModel(
                    option = option,
                    teamId = liveGameUiModel.rightTeamId,
                    playerUiModelList = playerUiModelList,
                )
                setEffectSafely(GameEffect.ShowOptionPlayersBottomSheet(optionPlayersUiModel))
            }
        }
    }

    private fun onStayTeamSelectionBottomSheetDismissed() = viewModelScope.launch {
        uiState.value.liveGameUiModel?.let { liveGameUiModel ->
            val ids = listOf(liveGameUiModel.leftTeamId, liveGameUiModel.rightTeamId)
            findNextTeam(ids)?.let { nextTeam ->
                updateLiveGameRightTeam(nextTeam, liveGameUiModel)
                updateLiveGameBlock()
            }
        }
    }

    private fun onLeftTeamStayClicked() = viewModelScope.launch {
        uiState.value.liveGameUiModel?.let { liveGameUiModel ->
            val ids = listOf(liveGameUiModel.leftTeamId, liveGameUiModel.rightTeamId)
            findNextTeam(ids)?.let { nextTeam ->
                updateLiveGameRightTeam(nextTeam, liveGameUiModel)
                updateLiveGameBlock()
            }
        }
    }

    private fun onRightTeamStayClicked() = viewModelScope.launch {
        uiState.value.liveGameUiModel?.let { liveGameUiModel ->
            val ids = listOf(liveGameUiModel.leftTeamId, liveGameUiModel.rightTeamId)
            findNextTeam(ids)?.let { nextTeam ->
                updateLiveGameLeftTeam(nextTeam, liveGameUiModel)
                updateLiveGameBlock()
            }
        }
    }

    private fun onOptionPlayersSelected(teamId: Long, playerUiModel: PlayerUiModel, option: TeamOption) = viewModelScope.launch {
        trackGameEvent(AnalyticsEvent.GAME_ACTION_RECORDED, AnalyticsParam.TYPE to option.analyticsValue)
        when (option) {
            TeamOption.Goal -> {
                uiState.value.liveGameUiModel?.let { liveGameUiModel ->
                    when (teamId) {
                        liveGameUiModel.leftTeamId -> {
                            val copyLiveGameUiModel = liveGameUiModel.copy(leftTeamGoals = liveGameUiModel.leftTeamGoals + 1)
                            setState(uiState.value.copy(liveGameUiModel = copyLiveGameUiModel))
                            liveGameRepository.updateLiveGame(copyLiveGameUiModel.toLiveGameModel())
                        }
                        liveGameUiModel.rightTeamId -> {
                            val copyLiveGameUiModel = liveGameUiModel.copy(rightTeamGoals = liveGameUiModel.rightTeamGoals + 1)
                            setState(uiState.value.copy(liveGameUiModel = copyLiveGameUiModel))
                            liveGameRepository.updateLiveGame(copyLiveGameUiModel.toLiveGameModel())
                        }
                        else -> Unit
                    }
                }
                val copyPlayerUiModel = playerUiModel.copy(goals = playerUiModel.goals + 1)
                playerRepository.updatePlayer(copyPlayerUiModel.toPlayerModel())

                playerHistoryRepository.getPlayerHistory(playerUiModel.id)?.let { playerHistoryUiModel ->
                    val copyPlayerHistoryModel = playerHistoryUiModel.copy(
                        goals = playerHistoryUiModel.goals + 1,
                    ).toPlayerHistoryModel()
                    playerHistoryRepository.updatePlayerHistory(copyPlayerHistoryModel)
                }

                currentGameActions.add(PendingGameAction(teamName = playerUiModel.teamName, teamColor = playerUiModel.teamColor.hexColor, playerName = playerUiModel.name, playerNumber = playerUiModel.number, actionType = "goal", elapsedSeconds = currentElapsedSeconds()))
                speak(
                    text = context.getString(R.string.text_to_speech_goal, playerUiModel.name),
                    onComplete = { playGoalSound() },
                )
            }
            TeamOption.Assist -> {
                val copyPlayerUiModel = playerUiModel.copy(assists = playerUiModel.assists + 1)
                playerRepository.updatePlayer(copyPlayerUiModel.toPlayerModel())

                playerHistoryRepository.getPlayerHistory(playerUiModel.id)?.let { playerHistoryUiModel ->
                    val copyPlayerHistoryModel = playerHistoryUiModel.copy(
                        assists = playerHistoryUiModel.assists + 1,
                    ).toPlayerHistoryModel()
                    playerHistoryRepository.updatePlayerHistory(copyPlayerHistoryModel)
                }

                currentGameActions.add(PendingGameAction(teamName = playerUiModel.teamName, teamColor = playerUiModel.teamColor.hexColor, playerName = playerUiModel.name, playerNumber = playerUiModel.number, actionType = "assist", elapsedSeconds = currentElapsedSeconds()))
                speak(
                    text = context.getString(R.string.text_to_speech_assist, playerUiModel.name),
                    onComplete = { playMedia(resId = getAssistResId()) },
                )
            }
            TeamOption.Dribble -> {
                val copyPlayerUiModel = playerUiModel.copy(dribbles = playerUiModel.dribbles + 1)
                playerRepository.updatePlayer(copyPlayerUiModel.toPlayerModel())

                playerHistoryRepository.getPlayerHistory(playerUiModel.id)?.let { playerHistoryUiModel ->
                    val copyPlayerHistoryModel = playerHistoryUiModel.copy(
                        dribbles = playerHistoryUiModel.dribbles + 1,
                    ).toPlayerHistoryModel()
                    playerHistoryRepository.updatePlayerHistory(copyPlayerHistoryModel)
                }

                currentGameActions.add(PendingGameAction(teamName = playerUiModel.teamName, teamColor = playerUiModel.teamColor.hexColor, playerName = playerUiModel.name, playerNumber = playerUiModel.number, actionType = "dribble", elapsedSeconds = currentElapsedSeconds()))
                speak(
                    text = context.getString(R.string.text_to_speech_dribble, playerUiModel.name),
                    onComplete = { playMedia(resId = getDribbleResId()) },
                )
            }
            TeamOption.Pass -> {
                val copyPlayerUiModel = playerUiModel.copy(passes = playerUiModel.passes + 1)
                playerRepository.updatePlayer(copyPlayerUiModel.toPlayerModel())

                playerHistoryRepository.getPlayerHistory(playerUiModel.id)?.let { playerHistoryUiModel ->
                    val copyPlayerHistoryModel = playerHistoryUiModel.copy(
                        passes = playerHistoryUiModel.passes + 1,
                    ).toPlayerHistoryModel()
                    playerHistoryRepository.updatePlayerHistory(copyPlayerHistoryModel)
                }

                currentGameActions.add(PendingGameAction(teamName = playerUiModel.teamName, teamColor = playerUiModel.teamColor.hexColor, playerName = playerUiModel.name, playerNumber = playerUiModel.number, actionType = "pass", elapsedSeconds = currentElapsedSeconds()))
                speak(
                    text = context.getString(R.string.text_to_speech_pass, playerUiModel.name),
                    onComplete = { playMedia(resId = R.raw.stadium_applause) },
                )
            }
            TeamOption.Shot -> {
                val copyPlayerUiModel = playerUiModel.copy(shots = playerUiModel.shots + 1)
                playerRepository.updatePlayer(copyPlayerUiModel.toPlayerModel())

                playerHistoryRepository.getPlayerHistory(playerUiModel.id)?.let { playerHistoryUiModel ->
                    val copyPlayerHistoryModel = playerHistoryUiModel.copy(
                        shots = playerHistoryUiModel.shots + 1,
                    ).toPlayerHistoryModel()
                    playerHistoryRepository.updatePlayerHistory(copyPlayerHistoryModel)
                }

                currentGameActions.add(PendingGameAction(teamName = playerUiModel.teamName, teamColor = playerUiModel.teamColor.hexColor, playerName = playerUiModel.name, playerNumber = playerUiModel.number, actionType = "shot", elapsedSeconds = currentElapsedSeconds()))
                speak(
                    text = context.getString(R.string.text_to_speech_shot, playerUiModel.name),
                    onComplete = { playMedia(resId = R.raw.suiiiii) },
                )
            }
            TeamOption.Save -> {
                val copyPlayerUiModel = playerUiModel.copy(saves = playerUiModel.saves + 1)
                playerRepository.updatePlayer(copyPlayerUiModel.toPlayerModel())

                playerHistoryRepository.getPlayerHistory(playerUiModel.id)?.let { playerHistoryUiModel ->
                    val copyPlayerHistoryModel = playerHistoryUiModel.copy(
                        saves = playerHistoryUiModel.saves + 1,
                    ).toPlayerHistoryModel()
                    playerHistoryRepository.updatePlayerHistory(copyPlayerHistoryModel)
                }

                currentGameActions.add(PendingGameAction(teamName = playerUiModel.teamName, teamColor = playerUiModel.teamColor.hexColor, playerName = playerUiModel.name, playerNumber = playerUiModel.number, actionType = "save", elapsedSeconds = currentElapsedSeconds()))
                speak(
                    text = context.getString(R.string.text_to_speech_save, playerUiModel.name),
                    onComplete = { playMedia(resId = getSaveResId()) },
                )
            }
            TeamOption.Tackle -> {
                val copyPlayerUiModel = playerUiModel.copy(tackles = playerUiModel.tackles + 1)
                playerRepository.updatePlayer(copyPlayerUiModel.toPlayerModel())

                playerHistoryRepository.getPlayerHistory(playerUiModel.id)?.let { playerHistoryUiModel ->
                    val copyPlayerHistoryModel = playerHistoryUiModel.copy(
                        tackles = playerHistoryUiModel.tackles + 1,
                    ).toPlayerHistoryModel()
                    playerHistoryRepository.updatePlayerHistory(copyPlayerHistoryModel)
                }

                currentGameActions.add(PendingGameAction(teamName = playerUiModel.teamName, teamColor = playerUiModel.teamColor.hexColor, playerName = playerUiModel.name, playerNumber = playerUiModel.number, actionType = "tackle", elapsedSeconds = currentElapsedSeconds()))
                speak(
                    text = context.getString(R.string.text_to_speech_tackle, playerUiModel.name),
                    onComplete = { playMedia(resId = R.raw.stadium_applause) },
                )
            }
            TeamOption.YellowCard -> {
                val copyPlayerUiModel = playerUiModel.copy(yellowCards = playerUiModel.yellowCards + 1)
                playerRepository.updatePlayer(copyPlayerUiModel.toPlayerModel())

                playerHistoryRepository.getPlayerHistory(playerUiModel.id)?.let { playerHistoryUiModel ->
                    val copyPlayerHistoryModel = playerHistoryUiModel.copy(
                        yellowCards = playerHistoryUiModel.yellowCards + 1,
                    ).toPlayerHistoryModel()
                    playerHistoryRepository.updatePlayerHistory(copyPlayerHistoryModel)
                }

                currentGameActions.add(PendingGameAction(teamName = playerUiModel.teamName, teamColor = playerUiModel.teamColor.hexColor, playerName = playerUiModel.name, playerNumber = playerUiModel.number, actionType = "yellowCard", elapsedSeconds = currentElapsedSeconds()))
                speak(
                    text = context.getString(R.string.text_to_speech_yellow_card, playerUiModel.name),
                    onComplete = { playMedia(resId = R.raw.sound_penalty_real_madrid) },
                )
            }
            TeamOption.RedCard -> {
                val copyPlayerUiModel = playerUiModel.copy(redCards = playerUiModel.redCards + 1)
                playerRepository.updatePlayer(copyPlayerUiModel.toPlayerModel())

                playerHistoryRepository.getPlayerHistory(playerUiModel.id)?.let { playerHistoryUiModel ->
                    val copyPlayerHistoryModel = playerHistoryUiModel.copy(
                        redCards = playerHistoryUiModel.redCards + 1,
                    ).toPlayerHistoryModel()
                    playerHistoryRepository.updatePlayerHistory(copyPlayerHistoryModel)
                }

                currentGameActions.add(PendingGameAction(teamName = playerUiModel.teamName, teamColor = playerUiModel.teamColor.hexColor, playerName = playerUiModel.name, playerNumber = playerUiModel.number, actionType = "redCard", elapsedSeconds = currentElapsedSeconds()))
                speak(
                    text = context.getString(R.string.text_to_speech_red_card, playerUiModel.name),
                    onComplete = { playMedia(resId = R.raw.sound_penalty_real_madrid) },
                )
            }
        }
        updatePlayersBlock()
    }

    private fun onOptionPlayersAutoGoalSelected(teamId: Long, text: String) = viewModelScope.launch {
        trackGameEvent(AnalyticsEvent.GAME_ACTION_RECORDED, AnalyticsParam.TYPE to "own_goal")
        uiState.value.liveGameUiModel?.let { liveGameUiModel ->
            when (teamId) {
                liveGameUiModel.leftTeamId -> {
                    val copyLiveGameUiModel = liveGameUiModel.copy(leftTeamGoals = liveGameUiModel.leftTeamGoals + 1)
                    setState(uiState.value.copy(liveGameUiModel = copyLiveGameUiModel))
                    liveGameRepository.updateLiveGame(copyLiveGameUiModel.toLiveGameModel())
                    currentGameActions.add(PendingGameAction(teamName = liveGameUiModel.leftTeamName, teamColor = liveGameUiModel.leftTeamColor.hexColor, playerName = text, playerNumber = null, actionType = "goal", elapsedSeconds = currentElapsedSeconds()))
                }
                liveGameUiModel.rightTeamId -> {
                    val copyLiveGameUiModel = liveGameUiModel.copy(rightTeamGoals = liveGameUiModel.rightTeamGoals + 1)
                    setState(uiState.value.copy(liveGameUiModel = copyLiveGameUiModel))
                    liveGameRepository.updateLiveGame(copyLiveGameUiModel.toLiveGameModel())
                    currentGameActions.add(PendingGameAction(teamName = liveGameUiModel.rightTeamName, teamColor = liveGameUiModel.rightTeamColor.hexColor, playerName = text, playerNumber = null, actionType = "goal", elapsedSeconds = currentElapsedSeconds()))
                }
                else -> Unit
            }
        }
        speak(
            text = context.getString(R.string.team_option_players_auto_goal),
            onComplete = { playGoalSound() },
        )
    }

    private suspend fun setModifiedAt() {
        uiState.value.gameUiModel?.let { gameUiModel ->
            val updatedGame = gameUiModel.copy(modifiedAt = System.currentTimeMillis())
            gameRepository.updateGame(updatedGame.toGameModel())
        }
    }

    private fun currentElapsedSeconds(): Int {
        val totalMs = timeInMinutes.toMillis()
        if (totalMs == 0L) return 0
        return ((totalMs - timerValue) / 1000).toInt().coerceAtLeast(0)
    }

    private fun adjustCurrentGameActions(diffs: Int, actionType: String, playerUiModel: PlayerUiModel) {
        when {
            diffs > 0 -> repeat(diffs) {
                currentGameActions.add(
                    PendingGameAction(
                        teamName = playerUiModel.teamName,
                        teamColor = playerUiModel.teamColor.hexColor,
                        playerName = playerUiModel.name,
                        playerNumber = playerUiModel.number,
                        actionType = actionType,
                        elapsedSeconds = currentElapsedSeconds(),
                    )
                )
            }
            diffs < 0 -> repeat(-diffs) {
                val index = currentGameActions.indexOfLast { action ->
                    action.actionType == actionType &&
                        action.teamName == playerUiModel.teamName &&
                        action.playerName == playerUiModel.name &&
                        action.playerNumber == playerUiModel.number
                }
                if (index != -1) {
                    currentGameActions.removeAt(index)
                }
            }
        }
    }

    private fun startGame(liveGameUiModel: LiveGameUiModel) {
        trackGameEvent(
            AnalyticsEvent.MATCH_STARTED,
            AnalyticsParam.MATCH_NUMBER to liveGameUiModel.gameCount + 1,
            AnalyticsParam.LIMITED to uiState.value.uiLimited,
        )
        if (isSoundEnabled(GameSoundSetting.StartMatch)) {
            playMedia(resId = R.raw.start_match, free = true)
        }
        startTimer()
        currentGameActions.clear()
        viewModelScope.launch {
            val copyLiveGameUiModel = liveGameUiModel.copy(isLive = true)
            setState(uiState.value.copy(liveGameUiModel = copyLiveGameUiModel))
            liveGameRepository.updateLiveGame(copyLiveGameUiModel.toLiveGameModel())
            setModifiedAt()
        }
    }

    private fun finishGame() {
        if (isSoundEnabled(GameSoundSetting.FinishMatch)) {
            playMedia(resId = getFinishMatchResId(), free = true)
        }
        pendingGameDurationSeconds = currentElapsedSeconds()
        uiState.value.liveGameUiModel?.let { liveGameUiModel ->
            trackGameEvent(
                AnalyticsEvent.MATCH_FINISHED,
                AnalyticsParam.MATCH_NUMBER to liveGameUiModel.gameCount + 1,
                AnalyticsParam.RESULT to if (liveGameUiModel.isLeftTeamWin || liveGameUiModel.isRightTeamWin) "win" else "draw",
                AnalyticsParam.DURATION_SEC to pendingGameDurationSeconds,
                AnalyticsParam.LIMITED to uiState.value.uiLimited,
            )
        }
        resetTimer()
        uiState.value.gameUiModel?.let { gameUiModel ->
            uiState.value.liveGameUiModel?.let { liveGameUiModel ->
                when (gameUiModel.teamQuantity) {
                    TeamQuantity.Team2 -> finishTeam2Game(gameUiModel, liveGameUiModel)
                    TeamQuantity.Team3 -> finishTeam3Game(gameUiModel, liveGameUiModel)
                    TeamQuantity.Team4 -> finishTeam4Game(gameUiModel, liveGameUiModel)
                    TeamQuantity.Team5, TeamQuantity.Team6, TeamQuantity.Team7, TeamQuantity.Team8, TeamQuantity.Team9, TeamQuantity.Team10, TeamQuantity.Team11, TeamQuantity.Team12 -> finishManualGame(liveGameUiModel)
                }
            }
        }
    }

    private fun finishTeam2Game(
        gameUiModel: GameUiModel,
        liveGameUiModel: LiveGameUiModel,
    ) = viewModelScope.launch {
        saveGameHistory(liveGameUiModel)
        when (gameUiModel.gameRule) {
            GameRuleTeam2.AFTER_TIME_CHANGE_SIDE -> {
                val copyLiveGameUiModel = liveGameUiModel.copy(
                    leftTeamId = liveGameUiModel.rightTeamId,
                    leftTeamName = liveGameUiModel.rightTeamName,
                    leftTeamColor = liveGameUiModel.rightTeamColor,
                    leftTeamGoals = liveGameUiModel.rightTeamGoals,
                    leftTeamWinCount = 0,
                    rightTeamId = liveGameUiModel.leftTeamId,
                    rightTeamName = liveGameUiModel.leftTeamName,
                    rightTeamColor = liveGameUiModel.leftTeamColor,
                    rightTeamGoals = liveGameUiModel.leftTeamGoals,
                    rightTeamWinCount = 0,
                    gameCount = liveGameUiModel.gameCount + 1,
                    isLive = false,
                )
                setState(uiState.value.copy(liveGameUiModel = copyLiveGameUiModel))
                liveGameRepository.updateLiveGame(copyLiveGameUiModel.toLiveGameModel())
            }
            GameRuleTeam2.AFTER_TIME_STAY_SIDE -> {
                val copyLiveGameUiModel = liveGameUiModel.copy(
                    gameCount = liveGameUiModel.gameCount + 1,
                    isLive = false,
                )
                setState(uiState.value.copy(liveGameUiModel = copyLiveGameUiModel))
                liveGameRepository.updateLiveGame(copyLiveGameUiModel.toLiveGameModel())
            }
        }
        setBillingType()
    }

    private fun finishTeam3Game(
        gameUiModel: GameUiModel,
        liveGameUiModel: LiveGameUiModel,
    ) = viewModelScope.launch {
        saveGameHistory(liveGameUiModel)
        val ids = listOf(liveGameUiModel.leftTeamId, liveGameUiModel.rightTeamId)

        when (gameUiModel.gameRule) {
            GameRuleTeam3.ONLY_2_GAMES -> {
                when {
                    liveGameUiModel.isLeftTeamWin -> updateLeftTeamWin(liveGameUiModel)
                    liveGameUiModel.isRightTeamWin -> updateRightTeamWin(liveGameUiModel)
                    else -> updateTeamsDraw(liveGameUiModel)
                }
                findNextTeam(ids)?.let { nextTeam ->
                    if (liveGameUiModel.leftTeamWinCount > liveGameUiModel.rightTeamWinCount) {
                        updateLiveGameLeftTeam(nextTeam, liveGameUiModel)
                    } else {
                        updateLiveGameRightTeam(nextTeam, liveGameUiModel)
                    }
                }
            }
            GameRuleTeam3.WINNER_STAY_3 -> {
                finishGameRuleTeam3WinnerStay(
                    liveGameUiModel = liveGameUiModel,
                    ids = ids,
                    winCount = 2,
                )
            }
            GameRuleTeam3.WINNER_STAY_4 -> {
                finishGameRuleTeam3WinnerStay(
                    liveGameUiModel = liveGameUiModel,
                    ids = ids,
                    winCount = 3,
                )
            }
            GameRuleTeam3.WINNER_STAY_UNLIMITED -> {
                when {
                    liveGameUiModel.isLeftTeamWin -> {
                        updateLeftTeamWin(liveGameUiModel)
                        findNextTeam(ids)?.let { nextTeam -> updateLiveGameRightTeam(nextTeam, liveGameUiModel) }
                    }
                    liveGameUiModel.isRightTeamWin -> {
                        updateRightTeamWin(liveGameUiModel)
                        findNextTeam(ids)?.let { nextTeam -> updateLiveGameLeftTeam(nextTeam, liveGameUiModel) }
                    }
                    else -> {
                        updateTeamsDraw(liveGameUiModel)
                        updateLiveGameRuleTeam3WhenDraw(liveGameUiModel, ids)
                    }
                }
            }
        }
        updateTeamsBlock()
        updatePlayersBlock()
        updateLiveGameBlock()
        setBillingType()
    }

    private fun finishTeam4Game(
        gameUiModel: GameUiModel,
        liveGameUiModel: LiveGameUiModel,
    ) = viewModelScope.launch {
        saveGameHistory(liveGameUiModel)
        val ids = listOf(liveGameUiModel.leftTeamId, liveGameUiModel.rightTeamId, oldTeamId)

        when (gameUiModel.gameRule) {
            GameRuleTeam4.ONLY_2_GAMES -> {
                when {
                    liveGameUiModel.isLeftTeamWin -> updateLeftTeamWin(liveGameUiModel)
                    liveGameUiModel.isRightTeamWin -> updateRightTeamWin(liveGameUiModel)
                    else -> updateTeamsDraw(liveGameUiModel)
                }
                nextTeam4Only2GamesStep(liveGameUiModel.toTeam4Rotation())?.let { step ->
                    if (step.isLeftTeamLeaving) {
                        oldTeamId = liveGameUiModel.leftTeamId
                        updateLiveGameLeftTeam(step.nextTeam, liveGameUiModel)
                    } else {
                        oldTeamId = liveGameUiModel.rightTeamId
                        updateLiveGameRightTeam(step.nextTeam, liveGameUiModel)
                    }
                }
            }
            GameRuleTeam4.ROUND_ROBIN -> {
                when {
                    liveGameUiModel.isLeftTeamWin -> updateLeftTeamWin(liveGameUiModel)
                    liveGameUiModel.isRightTeamWin -> updateRightTeamWin(liveGameUiModel)
                    else -> updateTeamsDraw(liveGameUiModel)
                }
                getTeam4RoundRobinPair(gameIndex = liveGameUiModel.gameCount + 1)?.let { (leftTeam, rightTeam) ->
                    updateLiveGameTeams(leftTeam, rightTeam, liveGameUiModel)
                }
            }
            GameRuleTeam4.WINNER_STAY_3 -> {
                finishGameRuleTeam4WinnerStay(
                    liveGameUiModel = liveGameUiModel,
                    ids = ids,
                    winCount = 2,
                )
            }
            GameRuleTeam4.WINNER_STAY_4 -> {
                finishGameRuleTeam4WinnerStay(
                    liveGameUiModel = liveGameUiModel,
                    ids = ids,
                    winCount = 3,
                )
            }
            GameRuleTeam4.WINNER_STAY_5 -> {
                finishGameRuleTeam4WinnerStay(
                    liveGameUiModel = liveGameUiModel,
                    ids = ids,
                    winCount = 4,
                )
            }
            GameRuleTeam4.WINNER_STAY_6 -> {
                finishGameRuleTeam4WinnerStay(
                    liveGameUiModel = liveGameUiModel,
                    ids = ids,
                    winCount = 5,
                )
            }
            GameRuleTeam4.WINNER_STAY_UNLIMITED -> {
                when {
                    liveGameUiModel.isLeftTeamWin -> {
                        updateLeftTeamWin(liveGameUiModel)
                        findNextTeam(ids)?.let { nextTeam ->
                            oldTeamId = liveGameUiModel.rightTeamId
                            updateLiveGameRightTeam(nextTeam, liveGameUiModel)
                        }
                    }
                    liveGameUiModel.isRightTeamWin -> {
                        updateRightTeamWin(liveGameUiModel)
                        findNextTeam(ids)?.let { nextTeam ->
                            oldTeamId = liveGameUiModel.leftTeamId
                            updateLiveGameLeftTeam(nextTeam, liveGameUiModel)
                        }
                    }
                    else -> {
                        updateTeamsDraw(liveGameUiModel)
                        updateLiveGameRuleTeam4WhenDraw(liveGameUiModel)
                    }
                }
            }
        }
        updateTeamsBlock()
        updatePlayersBlock()
        updateLiveGameBlock()
        setBillingType()
    }

    /**
     * 5+ teams (tournament format): only records the result. Teams stay on the pitch
     * until the user changes them manually via the team change dropdown.
     */
    private fun finishManualGame(liveGameUiModel: LiveGameUiModel) = viewModelScope.launch {
        saveGameHistory(liveGameUiModel)
        when {
            liveGameUiModel.isLeftTeamWin -> updateLeftTeamWin(liveGameUiModel)
            liveGameUiModel.isRightTeamWin -> updateRightTeamWin(liveGameUiModel)
            else -> updateTeamsDraw(liveGameUiModel)
        }
        val copyLiveGameUiModel = liveGameUiModel.copy(
            leftTeamGoals = 0,
            leftTeamWinCount = 0,
            rightTeamGoals = 0,
            rightTeamWinCount = 0,
            gameCount = liveGameUiModel.gameCount + 1,
            isLive = false,
        )
        liveGameRepository.updateLiveGame(copyLiveGameUiModel.toLiveGameModel())
        updateTeamsBlock()
        updatePlayersBlock()
        updateLiveGameBlock()
        setBillingType()
    }

    private suspend fun finishGameRuleTeam3WinnerStay(
        liveGameUiModel: LiveGameUiModel,
        ids: List<Long>,
        winCount: Int,
    ) {
        when {
            liveGameUiModel.isLeftTeamWin -> {
                updateLeftTeamWin(liveGameUiModel)
                findNextTeam(ids)?.let { nextTeam ->
                    if (liveGameUiModel.leftTeamWinCount >= winCount) {
                        updateLiveGameLeftTeam(nextTeam, liveGameUiModel)
                    } else {
                        updateLiveGameRightTeam(nextTeam, liveGameUiModel)
                    }
                }
            }
            liveGameUiModel.isRightTeamWin -> {
                updateRightTeamWin(liveGameUiModel)
                findNextTeam(ids)?.let { nextTeam ->
                    if (liveGameUiModel.rightTeamWinCount >= winCount) {
                        updateLiveGameRightTeam(nextTeam, liveGameUiModel)
                    } else {
                        updateLiveGameLeftTeam(nextTeam, liveGameUiModel)
                    }
                }
            }
            else -> {
                updateTeamsDraw(liveGameUiModel)
                updateLiveGameRuleTeam3WhenDraw(liveGameUiModel, ids)
            }
        }
    }

    private suspend fun updateLiveGameRuleTeam3WhenDraw(
        liveGameUiModel: LiveGameUiModel,
        ids: List<Long>,
    ) {
        findNextTeam(ids)?.let { nextTeam ->
            when {
                liveGameUiModel.leftTeamWinCount > liveGameUiModel.rightTeamWinCount -> {
                    updateLiveGameLeftTeam(nextTeam, liveGameUiModel)
                }
                liveGameUiModel.leftTeamWinCount < liveGameUiModel.rightTeamWinCount -> {
                    updateLiveGameRightTeam(nextTeam, liveGameUiModel)
                }
                else -> setEffectSafely(GameEffect.ShowStayTeamSelectionBottomSheet)
            }
        }
    }

    private suspend fun finishGameRuleTeam4WinnerStay(
        liveGameUiModel: LiveGameUiModel,
        ids: List<Long>,
        winCount: Int,
    ) {
        when {
            liveGameUiModel.isLeftTeamWin -> {
                updateLeftTeamWin(liveGameUiModel)
                findNextTeam(ids)?.let { nextTeam ->
                    if (liveGameUiModel.leftTeamWinCount >= winCount) {
                        oldTeamId = liveGameUiModel.leftTeamId
                        updateLiveGameLeftTeam(nextTeam, liveGameUiModel)
                    } else {
                        oldTeamId = liveGameUiModel.rightTeamId
                        updateLiveGameRightTeam(nextTeam, liveGameUiModel)
                    }
                }
            }
            liveGameUiModel.isRightTeamWin -> {
                updateRightTeamWin(liveGameUiModel)
                findNextTeam(ids)?.let { nextTeam ->
                    if (liveGameUiModel.rightTeamWinCount >= winCount) {
                        oldTeamId = liveGameUiModel.rightTeamId
                        updateLiveGameRightTeam(nextTeam, liveGameUiModel)
                    } else {
                        oldTeamId = liveGameUiModel.leftTeamId
                        updateLiveGameLeftTeam(nextTeam, liveGameUiModel)
                    }
                }
            }
            else -> {
                updateTeamsDraw(liveGameUiModel)
                updateLiveGameRuleTeam4WhenDraw(liveGameUiModel)
            }
        }
    }

    private suspend fun updateLiveGameRuleTeam4WhenDraw(
        liveGameUiModel: LiveGameUiModel,
    ) {
        val nextTeams = uiState.value.teamUiModelList
            .filter { it.id !in listOf(liveGameUiModel.leftTeamId, liveGameUiModel.rightTeamId) }

        val (newTeam, oldTeam) = when (oldTeamId) {
            nextTeams.getOrNull(0)?.id -> Pair(nextTeams.getOrNull(1), nextTeams.getOrNull(0))
            nextTeams.getOrNull(1)?.id -> Pair(nextTeams.getOrNull(0), nextTeams.getOrNull(1))
            else -> Pair(nextTeams.getOrNull(0), nextTeams.getOrNull(1))
        }
        if (newTeam != null && oldTeam != null) {
            oldTeamId = when {
                liveGameUiModel.leftTeamWinCount > liveGameUiModel.rightTeamWinCount -> {
                    liveGameUiModel.leftTeamId
                }
                liveGameUiModel.leftTeamWinCount < liveGameUiModel.rightTeamWinCount -> {
                    liveGameUiModel.rightTeamId
                }
                else -> liveGameUiModel.rightTeamId
            }
            updateLiveGameBothTeam(
                newTeam = newTeam,
                oldTeam = oldTeam,
                liveGameUiModel = liveGameUiModel,
            )
        }
    }

    private fun nextTeam4Only2GamesStep(rotation: Team4Rotation): Team4RotationStep? {
        val restTeams = uiState.value.teamUiModelList
            .filter { it.id != rotation.leftTeamId && it.id != rotation.rightTeamId }
            .sortedBy { it.id }

        if (restTeams.isEmpty()) {
            return null
        }

        val isFirstGame = rotation.gameCount == 0
        val isLeftTeamLeaving = !isFirstGame && rotation.leftGamesInRow >= 1

        val nextTeam = if (!isFirstGame && restTeams.any { it.id == rotation.lastLeftTeamId }) {
            restTeams.firstOrNull { it.id != rotation.lastLeftTeamId } ?: restTeams.first()
        } else {
            restTeams.first()
        }

        val nextRotation = if (isLeftTeamLeaving) {
            Team4Rotation(
                leftTeamId = nextTeam.id,
                leftGamesInRow = 0,
                rightTeamId = rotation.rightTeamId,
                rightGamesInRow = rotation.rightGamesInRow + 1,
                gameCount = rotation.gameCount + 1,
                lastLeftTeamId = rotation.leftTeamId,
            )
        } else {
            Team4Rotation(
                leftTeamId = rotation.leftTeamId,
                leftGamesInRow = rotation.leftGamesInRow + 1,
                rightTeamId = nextTeam.id,
                rightGamesInRow = 0,
                gameCount = rotation.gameCount + 1,
                lastLeftTeamId = rotation.rightTeamId,
            )
        }

        return Team4RotationStep(isLeftTeamLeaving, nextTeam, nextRotation)
    }

    private fun getTeam4Only2GamesNextPlayingTeams(liveGameUiModel: LiveGameUiModel): List<NextPlayingTeamsUiModel> {
        val teams = uiState.value.teamUiModelList
        val nextPlayingTeams = mutableListOf<NextPlayingTeamsUiModel>()
        var rotation = liveGameUiModel.toTeam4Rotation()
        repeat(2) {
            val step = nextTeam4Only2GamesStep(rotation) ?: return nextPlayingTeams
            rotation = step.rotation
            nextPlayingTeams += NextPlayingTeamsUiModel(
                leftTeam = teams.find { it.id == rotation.leftTeamId },
                rightTeam = teams.find { it.id == rotation.rightTeamId },
            )
        }
        return nextPlayingTeams
    }

    private val team4RoundRobinSchedule = listOf(
        0 to 1, 2 to 3, 0 to 3, 1 to 2, 0 to 2, 1 to 3,
        1 to 0, 3 to 2, 3 to 0, 2 to 1, 2 to 0, 3 to 1,
    )

    private fun getTeam4Order(): List<TeamUiModel> {
        val teams = uiState.value.teamUiModelList
        val savedOrder = liveGameRepository.getTeamOrder(gameId)
            ?.mapNotNull { teamId -> teams.find { it.id == teamId } }
            ?.distinct()
        return if (savedOrder != null && savedOrder.size == teams.size) savedOrder else teams.sortedBy { it.id }
    }

    private fun restartTeam4RoundRobinCycle(liveGameUiModel: LiveGameUiModel) {
        if (uiState.value.gameUiModel?.gameRule != GameRuleTeam4.ROUND_ROBIN) return
        val order = getTeam4Order().map { it.id }
        if (order.size != 4 || liveGameUiModel.leftTeamId == liveGameUiModel.rightTeamId) return
        val otherTeamIds = order.filter { it != liveGameUiModel.leftTeamId && it != liveGameUiModel.rightTeamId }
        val newOrder = listOf(liveGameUiModel.leftTeamId, liveGameUiModel.rightTeamId) + otherTeamIds
        if (newOrder.size != 4) return
        liveGameRepository.saveTeamOrder(gameId, newOrder)
        liveGameRepository.saveRoundRobinStart(gameId, liveGameUiModel.gameCount)
    }

    private fun getTeam4RoundRobinPair(gameIndex: Int): Pair<TeamUiModel, TeamUiModel>? {
        val teams = getTeam4Order()
        val cycleIndex = Math.floorMod(gameIndex - liveGameRepository.getRoundRobinStart(gameId), team4RoundRobinSchedule.size)
        val (leftIndex, rightIndex) = team4RoundRobinSchedule[cycleIndex]
        val leftTeam = teams.getOrNull(leftIndex) ?: return null
        val rightTeam = teams.getOrNull(rightIndex) ?: return null
        return leftTeam to rightTeam
    }

    private fun getTeam4RoundRobinNextPlayingTeams(liveGameUiModel: LiveGameUiModel): List<NextPlayingTeamsUiModel> =
        (1..2).mapNotNull { offset ->
            getTeam4RoundRobinPair(liveGameUiModel.gameCount + offset)?.let { (leftTeam, rightTeam) ->
                NextPlayingTeamsUiModel(leftTeam = leftTeam, rightTeam = rightTeam)
            }
        }

    private suspend fun updateLiveGameTeams(
        leftTeam: TeamUiModel,
        rightTeam: TeamUiModel,
        liveGameUiModel: LiveGameUiModel,
    ) {
        val copyLiveGameUiModel = liveGameUiModel.copy(
            leftTeamId = leftTeam.id,
            leftTeamName = leftTeam.name,
            leftTeamColor = leftTeam.color,
            leftTeamGoals = 0,
            leftTeamWinCount = 0,
            rightTeamId = rightTeam.id,
            rightTeamName = rightTeam.name,
            rightTeamColor = rightTeam.color,
            rightTeamGoals = 0,
            rightTeamWinCount = 0,
            gameCount = liveGameUiModel.gameCount + 1,
            isLive = false,
        )
        liveGameRepository.updateLiveGame(copyLiveGameUiModel.toLiveGameModel())
    }

    private fun findNextTeam(ids: List<Long>): TeamUiModel? = uiState.value.teamUiModelList.find { it.id !in ids }

    private suspend fun updateLiveGameLeftTeam(nextTeam: TeamUiModel, liveGameUiModel: LiveGameUiModel) {
        val copyLiveGameUiModel = liveGameUiModel.copy(
            leftTeamId = nextTeam.id,
            leftTeamName = nextTeam.name,
            leftTeamColor = nextTeam.color,
            leftTeamGoals = 0,
            leftTeamWinCount = 0,
            rightTeamGoals = 0,
            rightTeamWinCount = liveGameUiModel.rightTeamWinCount + 1,
            gameCount = liveGameUiModel.gameCount + 1,
            isLive = false,
        )
        liveGameRepository.updateLiveGame(copyLiveGameUiModel.toLiveGameModel())
    }

    private suspend fun updateLiveGameRightTeam(nextTeam: TeamUiModel, liveGameUiModel: LiveGameUiModel) {
        val copyLiveGameUiModel = liveGameUiModel.copy(
            leftTeamGoals = 0,
            leftTeamWinCount = liveGameUiModel.leftTeamWinCount + 1,
            rightTeamId = nextTeam.id,
            rightTeamName = nextTeam.name,
            rightTeamColor = nextTeam.color,
            rightTeamGoals = 0,
            rightTeamWinCount = 0,
            gameCount = liveGameUiModel.gameCount + 1,
            isLive = false,
        )
        liveGameRepository.updateLiveGame(copyLiveGameUiModel.toLiveGameModel())
    }

    private suspend fun updateLiveGameBothTeam(
        newTeam: TeamUiModel,
        oldTeam: TeamUiModel,
        liveGameUiModel: LiveGameUiModel,
    ) {
        val copyLiveGameUiModel = liveGameUiModel.copy(
            leftTeamId = newTeam.id,
            leftTeamName = newTeam.name,
            leftTeamColor = newTeam.color,
            leftTeamGoals = 0,
            leftTeamWinCount = 0,
            rightTeamId = oldTeam.id,
            rightTeamName = oldTeam.name,
            rightTeamColor = oldTeam.color,
            rightTeamGoals = 0,
            rightTeamWinCount = 1,
            gameCount = liveGameUiModel.gameCount + 1,
            isLive = false,
        )
        liveGameRepository.updateLiveGame(copyLiveGameUiModel.toLiveGameModel())
    }

    private suspend fun updateLeftTeamWin(liveGameUiModel: LiveGameUiModel) {
        uiState.value.teamUiModelList.find { it.id == liveGameUiModel.leftTeamId }?.let { winnerTeam ->
            val team = winnerTeam.copy(
                games = winnerTeam.games + 1,
                wins = winnerTeam.wins + 1,
                goals = winnerTeam.goals + liveGameUiModel.leftTeamGoals,
                conceded = winnerTeam.conceded + liveGameUiModel.rightTeamGoals,
                points = winnerTeam.points + 3,
            )
            teamRepository.updateTeam(team.toTeamModel())

            teamHistoryRepository.getTeamHistory(winnerTeam.id)?.let { teamHistoryUiModel ->
                val copyTeamHistoryModel = teamHistoryUiModel.copy(
                    games = teamHistoryUiModel.games + 1,
                    wins = teamHistoryUiModel.wins + 1,
                    goals = teamHistoryUiModel.goals + liveGameUiModel.leftTeamGoals,
                    conceded = teamHistoryUiModel.conceded + liveGameUiModel.rightTeamGoals,
                    points = teamHistoryUiModel.points + 3,
                ).toTeamHistoryModel()
                teamHistoryRepository.updateTeamHistory(copyTeamHistoryModel)
            }
        }
        uiState.value.teamUiModelList.find { it.id == liveGameUiModel.rightTeamId }?.let { loserTeam ->
            val team = loserTeam.copy(
                games = loserTeam.games + 1,
                loses = loserTeam.loses + 1,
                goals = loserTeam.goals + liveGameUiModel.rightTeamGoals,
                conceded = loserTeam.conceded + liveGameUiModel.leftTeamGoals,
            )
            teamRepository.updateTeam(team.toTeamModel())

            teamHistoryRepository.getTeamHistory(loserTeam.id)?.let { teamHistoryUiModel ->
                val copyTeamHistoryModel = teamHistoryUiModel.copy(
                    games = teamHistoryUiModel.games + 1,
                    loses = teamHistoryUiModel.loses + 1,
                    goals = teamHistoryUiModel.goals + liveGameUiModel.rightTeamGoals,
                    conceded = teamHistoryUiModel.conceded + liveGameUiModel.leftTeamGoals,
                ).toTeamHistoryModel()
                teamHistoryRepository.updateTeamHistory(copyTeamHistoryModel)
            }
        }
    }

    private suspend fun updateRightTeamWin(liveGameUiModel: LiveGameUiModel) {
        uiState.value.teamUiModelList.find { it.id == liveGameUiModel.rightTeamId }?.let { winnerTeam ->
            val team = winnerTeam.copy(
                games = winnerTeam.games + 1,
                wins = winnerTeam.wins + 1,
                goals = winnerTeam.goals + liveGameUiModel.rightTeamGoals,
                conceded = winnerTeam.conceded + liveGameUiModel.leftTeamGoals,
                points = winnerTeam.points + 3,
            )
            teamRepository.updateTeam(team.toTeamModel())

            teamHistoryRepository.getTeamHistory(winnerTeam.id)?.let { teamHistoryUiModel ->
                val copyTeamHistoryModel = teamHistoryUiModel.copy(
                    games = teamHistoryUiModel.games + 1,
                    wins = teamHistoryUiModel.wins + 1,
                    goals = teamHistoryUiModel.goals + liveGameUiModel.rightTeamGoals,
                    conceded = teamHistoryUiModel.conceded + liveGameUiModel.leftTeamGoals,
                    points = teamHistoryUiModel.points + 3,
                ).toTeamHistoryModel()
                teamHistoryRepository.updateTeamHistory(copyTeamHistoryModel)
            }
        }
        uiState.value.teamUiModelList.find { it.id == liveGameUiModel.leftTeamId }?.let { loserTeam ->
            val team = loserTeam.copy(
                games = loserTeam.games + 1,
                loses = loserTeam.loses + 1,
                goals = loserTeam.goals + liveGameUiModel.leftTeamGoals,
                conceded = loserTeam.conceded + liveGameUiModel.rightTeamGoals,
            )
            teamRepository.updateTeam(team.toTeamModel())

            teamHistoryRepository.getTeamHistory(loserTeam.id)?.let { teamHistoryUiModel ->
                val copyTeamHistoryModel = teamHistoryUiModel.copy(
                    games = teamHistoryUiModel.games + 1,
                    loses = teamHistoryUiModel.loses + 1,
                    goals = teamHistoryUiModel.goals + liveGameUiModel.leftTeamGoals,
                    conceded = teamHistoryUiModel.conceded + liveGameUiModel.rightTeamGoals,
                ).toTeamHistoryModel()
                teamHistoryRepository.updateTeamHistory(copyTeamHistoryModel)
            }
        }
    }

    private suspend fun updateTeamsDraw(liveGameUiModel: LiveGameUiModel) {
        uiState.value.teamUiModelList.find { it.id == liveGameUiModel.leftTeamId }?.let { drawerTeam ->
            val team = drawerTeam.copy(
                games = drawerTeam.games + 1,
                draws = drawerTeam.draws + 1,
                goals = drawerTeam.goals + liveGameUiModel.leftTeamGoals,
                conceded = drawerTeam.conceded + liveGameUiModel.rightTeamGoals,
                points = drawerTeam.points + 1,
            )
            teamRepository.updateTeam(team.toTeamModel())

            teamHistoryRepository.getTeamHistory(drawerTeam.id)?.let { teamHistoryUiModel ->
                val copyTeamHistoryModel = teamHistoryUiModel.copy(
                    games = teamHistoryUiModel.games + 1,
                    draws = teamHistoryUiModel.draws + 1,
                    goals = teamHistoryUiModel.goals + liveGameUiModel.leftTeamGoals,
                    conceded = teamHistoryUiModel.conceded + liveGameUiModel.rightTeamGoals,
                    points = teamHistoryUiModel.points + 1,
                ).toTeamHistoryModel()
                teamHistoryRepository.updateTeamHistory(copyTeamHistoryModel)
            }
        }
        uiState.value.teamUiModelList.find { it.id == liveGameUiModel.rightTeamId }?.let { drawerTeam ->
            val team = drawerTeam.copy(
                games = drawerTeam.games + 1,
                draws = drawerTeam.draws + 1,
                goals = drawerTeam.goals + liveGameUiModel.rightTeamGoals,
                conceded = drawerTeam.conceded + liveGameUiModel.leftTeamGoals,
                points = drawerTeam.points + 1,
            )
            teamRepository.updateTeam(team.toTeamModel())

            teamHistoryRepository.getTeamHistory(drawerTeam.id)?.let { teamHistoryUiModel ->
                val copyTeamHistoryModel = teamHistoryUiModel.copy(
                    games = teamHistoryUiModel.games + 1,
                    draws = teamHistoryUiModel.draws + 1,
                    goals = teamHistoryUiModel.goals + liveGameUiModel.rightTeamGoals,
                    conceded = teamHistoryUiModel.conceded + liveGameUiModel.leftTeamGoals,
                    points = teamHistoryUiModel.points + 1,
                ).toTeamHistoryModel()
                teamHistoryRepository.updateTeamHistory(copyTeamHistoryModel)
            }
        }
    }

    private suspend fun updateLiveGameBlock() {
        val liveGameUiModel = liveGameRepository.getLiveGame(gameId)
        setState(uiState.value.copy(liveGameUiModel = liveGameUiModel))
        setNextPlayingTeamsUiModelList()
    }

    private suspend fun updateTeamsBlock() {
        val teamUiModelList = teamRepository.getTeams(gameId)
            .sortedWith(compareByDescending<TeamUiModel> { it.points }
                .thenByDescending { it.goalsDifference }
                .thenBy { it.name }
            )
        setState(uiState.value.copy(teamUiModelList = teamUiModelList))
    }

    private suspend fun updatePlayersBlock() {
        val playerUiModelList = uiState.value.teamUiModelList.flatMap { teamUiModel ->
            playerRepository.getPlayers(teamUiModel.id)
        }.sortedWith(compareByDescending<PlayerUiModel> { it.goals }
            .thenByDescending { it.assists }
            .thenByDescending { it.saves }
            .thenByDescending { it.tackles + it.dribbles + it.shots + it.passes }
            .thenBy { it.redCards }
            .thenBy { it.yellowCards }
            .thenByDescending { it.teamPoints }
            .thenByDescending { it.teamGoalsDifference }
            .thenBy { it.teamName }
            .thenBy { it.number }
            .thenBy { it.name }
        )
        setState(uiState.value.copy(playerUiModelList = playerUiModelList))
    }

    private fun onInterceptionNavigationResult(result: Any) {
        when (result) {
            is UpdateGameResult -> fetchGame()
        }
    }

    private fun onLiveGameResultClicked(liveGameResultUiModel: LiveGameResultUiModel) {
        if (isLive) {
            setEffectSafely(GameEffect.ShowLiveGameResultBottomSheet(liveGameResultUiModel))
        }
    }

    private fun onSaveLiveGameResultClicked(
        liveGameResultUiModel: LiveGameResultUiModel,
        teamGoalsValue: Int,
    ) {
        val copyLiveGameUiModel = if (liveGameResultUiModel.isLeftTeam) {
            liveGameResultUiModel.liveGameUiModel.copy(leftTeamGoals = teamGoalsValue)
        } else {
            liveGameResultUiModel.liveGameUiModel.copy(rightTeamGoals = teamGoalsValue)
        }
        setState(uiState.value.copy(liveGameUiModel = copyLiveGameUiModel))

        viewModelScope.launch {
            liveGameRepository.updateLiveGame(copyLiveGameUiModel.toLiveGameModel())
            setEffect(GameEffect.ShowSnackbar(R.string.save_success))
        }
    }

    private fun onSavePlayerResultClicked(
        playerResultUiModel: PlayerResultUiModel,
        playerResultValue: Int,
    ) = viewModelScope.launch {
        when (playerResultUiModel.option) {
            TeamOption.Goal -> {
                val diffs = playerResultValue - playerResultUiModel.playerUiModel.goals
                val playerUiModel = playerResultUiModel.playerUiModel.copy(goals = playerResultValue)
                playerRepository.updatePlayer(playerUiModel.toPlayerModel())
                adjustCurrentGameActions(diffs, "goal", playerUiModel)
                launch(Dispatchers.IO) {
                    playerHistoryRepository.getPlayerHistory(playerUiModel.id)?.let { playerHistoryUiModel ->
                        val copyPlayerHistoryUiModel = playerHistoryUiModel.copy(goals = playerHistoryUiModel.goals.plus(diffs))
                        playerHistoryRepository.updatePlayerHistory(copyPlayerHistoryUiModel.toPlayerHistoryModel())
                    }
                }
            }
            TeamOption.Assist -> {
                val diffs = playerResultValue - playerResultUiModel.playerUiModel.assists
                val playerUiModel = playerResultUiModel.playerUiModel.copy(assists = playerResultValue)
                playerRepository.updatePlayer(playerUiModel.toPlayerModel())
                adjustCurrentGameActions(diffs, "assist", playerUiModel)
                launch(Dispatchers.IO) {
                    playerHistoryRepository.getPlayerHistory(playerUiModel.id)?.let { playerHistoryUiModel ->
                        val copyPlayerHistoryUiModel = playerHistoryUiModel.copy(assists = playerHistoryUiModel.assists.plus(diffs))
                        playerHistoryRepository.updatePlayerHistory(copyPlayerHistoryUiModel.toPlayerHistoryModel())
                    }
                }
            }
            TeamOption.Save -> {
                val diffs = playerResultValue - playerResultUiModel.playerUiModel.saves
                val playerUiModel = playerResultUiModel.playerUiModel.copy(saves = playerResultValue)
                playerRepository.updatePlayer(playerUiModel.toPlayerModel())
                adjustCurrentGameActions(diffs, "save", playerUiModel)
                launch(Dispatchers.IO) {
                    playerHistoryRepository.getPlayerHistory(playerUiModel.id)?.let { playerHistoryUiModel ->
                        val copyPlayerHistoryUiModel = playerHistoryUiModel.copy(saves = playerHistoryUiModel.saves.plus(diffs))
                        playerHistoryRepository.updatePlayerHistory(copyPlayerHistoryUiModel.toPlayerHistoryModel())
                    }
                }
            }
            TeamOption.Tackle -> {
                val diffs = playerResultValue - playerResultUiModel.playerUiModel.tackles
                val playerUiModel = playerResultUiModel.playerUiModel.copy(tackles = playerResultValue)
                playerRepository.updatePlayer(playerUiModel.toPlayerModel())
                adjustCurrentGameActions(diffs, "tackle", playerUiModel)
                launch(Dispatchers.IO) {
                    playerHistoryRepository.getPlayerHistory(playerUiModel.id)?.let { playerHistoryUiModel ->
                        val copyPlayerHistoryUiModel = playerHistoryUiModel.copy(tackles = playerHistoryUiModel.tackles.plus(diffs))
                        playerHistoryRepository.updatePlayerHistory(copyPlayerHistoryUiModel.toPlayerHistoryModel())
                    }
                }
            }
            TeamOption.Dribble -> {
                val diffs = playerResultValue - playerResultUiModel.playerUiModel.dribbles
                val playerUiModel = playerResultUiModel.playerUiModel.copy(dribbles = playerResultValue)
                playerRepository.updatePlayer(playerUiModel.toPlayerModel())
                adjustCurrentGameActions(diffs, "dribble", playerUiModel)
                launch(Dispatchers.IO) {
                    playerHistoryRepository.getPlayerHistory(playerUiModel.id)?.let { playerHistoryUiModel ->
                        val copyPlayerHistoryUiModel = playerHistoryUiModel.copy(dribbles = playerHistoryUiModel.dribbles.plus(diffs))
                        playerHistoryRepository.updatePlayerHistory(copyPlayerHistoryUiModel.toPlayerHistoryModel())
                    }
                }
            }
            TeamOption.Shot -> {
                val diffs = playerResultValue - playerResultUiModel.playerUiModel.shots
                val playerUiModel = playerResultUiModel.playerUiModel.copy(shots = playerResultValue)
                playerRepository.updatePlayer(playerUiModel.toPlayerModel())
                adjustCurrentGameActions(diffs, "shot", playerUiModel)
                launch(Dispatchers.IO) {
                    playerHistoryRepository.getPlayerHistory(playerUiModel.id)?.let { playerHistoryUiModel ->
                        val copyPlayerHistoryUiModel = playerHistoryUiModel.copy(shots = playerHistoryUiModel.shots.plus(diffs))
                        playerHistoryRepository.updatePlayerHistory(copyPlayerHistoryUiModel.toPlayerHistoryModel())
                    }
                }
            }
            TeamOption.Pass -> {
                val diffs = playerResultValue - playerResultUiModel.playerUiModel.passes
                val playerUiModel = playerResultUiModel.playerUiModel.copy(passes = playerResultValue)
                playerRepository.updatePlayer(playerUiModel.toPlayerModel())
                adjustCurrentGameActions(diffs, "pass", playerUiModel)
                launch(Dispatchers.IO) {
                    playerHistoryRepository.getPlayerHistory(playerUiModel.id)?.let { playerHistoryUiModel ->
                        val copyPlayerHistoryUiModel = playerHistoryUiModel.copy(passes = playerHistoryUiModel.passes.plus(diffs))
                        playerHistoryRepository.updatePlayerHistory(copyPlayerHistoryUiModel.toPlayerHistoryModel())
                    }
                }
            }
            TeamOption.YellowCard -> {
                val diffs = playerResultValue - playerResultUiModel.playerUiModel.yellowCards
                val playerUiModel = playerResultUiModel.playerUiModel.copy(yellowCards = playerResultValue)
                playerRepository.updatePlayer(playerUiModel.toPlayerModel())
                adjustCurrentGameActions(diffs, "yellowCard", playerUiModel)
                launch(Dispatchers.IO) {
                    playerHistoryRepository.getPlayerHistory(playerUiModel.id)?.let { playerHistoryUiModel ->
                        val copyPlayerHistoryUiModel = playerHistoryUiModel.copy(yellowCards = playerHistoryUiModel.yellowCards.plus(diffs))
                        playerHistoryRepository.updatePlayerHistory(copyPlayerHistoryUiModel.toPlayerHistoryModel())
                    }
                }
            }
            TeamOption.RedCard -> {
                val diffs = playerResultValue - playerResultUiModel.playerUiModel.redCards
                val playerUiModel = playerResultUiModel.playerUiModel.copy(redCards = playerResultValue)
                playerRepository.updatePlayer(playerUiModel.toPlayerModel())
                adjustCurrentGameActions(diffs, "redCard", playerUiModel)
                launch(Dispatchers.IO) {
                    playerHistoryRepository.getPlayerHistory(playerUiModel.id)?.let { playerHistoryUiModel ->
                        val copyPlayerHistoryUiModel = playerHistoryUiModel.copy(redCards = playerHistoryUiModel.redCards.plus(diffs))
                        playerHistoryRepository.updatePlayerHistory(copyPlayerHistoryUiModel.toPlayerHistoryModel())
                    }
                }
            }
        }
        updatePlayersBlock()
        setEffect(GameEffect.ShowSnackbar(R.string.save_success))
    }

    private fun onSaveTeamResultClicked(
        teamResultUiModel: TeamResultUiModel,
        teamResultValue: Int,
    ) = viewModelScope.launch {
        val teamUiModel = teamResultUiModel.teamUiModel
        val option = teamResultUiModel.option
        val updatedTeam = teamUiModel.withValue(option, teamResultValue)
        teamRepository.updateTeam(updatedTeam.toTeamModel())
        teamHistoryRepository.getTeamHistory(teamUiModel.id)?.let { teamHistoryUiModel ->
            val diff = teamResultValue - teamResultUiModel.value
            val historyValue = (teamHistoryUiModel.valueOf(option) + diff).coerceAtLeast(0)
            teamHistoryRepository.updateTeamHistory(
                teamHistoryUiModel.withValue(option, historyValue).toTeamHistoryModel()
            )
        }
        updateTeamsBlock()
        setEffect(GameEffect.ShowSnackbar(R.string.save_success))
    }

    private fun startTimer() {
        setState(uiState.value.copy(isTimerPlay = true))
        MatchTimerService.start(context)
        timer = object : CountDownTimer(timerValue, 1000) {
            override fun onTick(millisUntilFinished: Long) {
                when (millisUntilFinished) {
                    in 60000L..60999L -> if (isSoundEnabled(GameSoundSetting.OneMinuteLeft)) {
                        playMedia(resId = getMinutaResId())
                    }
                    in 10000L..10999L -> if (isSoundEnabled(GameSoundSetting.TenSecondsLeft)) {
                        playMedia(resId = getDoAutaResId())
                    }
                }
                timerValue = millisUntilFinished
                _timerValueState.value = millisUntilFinished.toStringTime()
            }
            override fun onFinish() {
                timerValue = 0L
                _timerValueState.value = 0L.toStringTime()
                setState(uiState.value.copy(isTimerPlay = false))
                MatchTimerService.stop(context)
            }
        }
        timer?.start()
    }

    private fun stopTimer() {
        setState(uiState.value.copy(isTimerPlay = false))
        timer?.cancel()
        timer = null
        MatchTimerService.stop(context)
    }

    private fun resetTimer() {
        stopTimer()
        timerValue = timeInMinutes.toMillis()
        _timerValueState.value = timerValue.toStringTime()
        liveGameRepository.clearTimerValue(gameId)
    }

    private fun playGoalSound() {
        val resId = when (selectedLanguage) {
            AppLanguage.KZ -> listOf(
                R.raw.oooi_kandai_gol,
                R.raw.satpayev_gol,
                R.raw.sharip_gol_gol,
                R.raw.suiii_full,
                R.raw.gol_gol_gol,
                R.raw.sound_goal_fans,
            ).random()

            AppLanguage.RU -> listOf(
                R.raw.satpayev_gol,
                R.raw.sharip_gol_gol,
                R.raw.suiii_full,
                R.raw.gol_gol_gol,
                R.raw.sound_goal_fans,
            ).random()

            AppLanguage.EN -> listOf(
                R.raw.suiii_full,
                R.raw.gol_gol_gol,
                R.raw.sound_goal_fans,
            ).random()
        }

        playMedia(resId = resId)
    }

    private fun playDopTepSound() {
        when (Random.nextInt(0, 4)) {
            0 -> playMedia(resId = R.raw.sound_dop_tep_1, free = true)
            1 -> playMedia(resId = R.raw.sound_dop_tep_2, free = true)
            2 -> playMedia(resId = R.raw.sound_dop_tep_3, free = true)
            3 -> playMedia(resId = R.raw.sound_dop_tep_4, free = true)
        }
    }

    private fun isSoundEnabled(setting: GameSoundSetting): Boolean =
        soundSettingsRepository.isEnabled(setting)

    private fun onSoundClicked(sound: GameSounds) {
        trackGameEvent(AnalyticsEvent.SOUND_PLAYED, AnalyticsParam.SOUND to sound.analyticsValue)
        if (sound == GameSounds.DopTep) {
            playDopTepSound()
        } else {
            playMedia(resId = sound.rawRes, free = true)
        }
    }

    private fun onFunctionClicked(function: GameFunction) {
        trackGameEvent(
            AnalyticsEvent.FUNCTION_OPENED,
            AnalyticsParam.FUNCTION to function.analyticsValue,
            AnalyticsParam.LOCKED to uiState.value.uiLimited,
            AnalyticsParam.SOURCE to AnalyticsSource.GAME,
        )
        when (function) {
            GameFunction.BestPlayers -> onBestPlayersClicked()
            GameFunction.Champions -> onChampionsClicked()
            GameFunction.History -> onHistoryClicked()
            GameFunction.Edit -> onEditGameClicked()
            GameFunction.ClearResults -> onClearResultsClicked()
            GameFunction.Info -> onInfoClicked()
            GameFunction.AllResults -> onAllResultsClicked()
            GameFunction.Settings -> setEffectSafely(GameEffect.OpenSoundSettingsScreen)
            GameFunction.Delete -> onDeleteGameClicked()
        }
    }

    private fun openActivationScreen(source: String) {
        setEffectSafely(
            GameEffect.OpenActivationScreen(
                source = source,
                fromLimit = uiState.value.uiLimited,
            )
        )
    }

    private fun playMedia(@RawRes resId: Int, free: Boolean = false) = Handler(Looper.getMainLooper()).post {
        if (uiLimited && free.not()) {
            return@post
        }

        val url = "android.resource://${context.packageName}/$resId"

        val mediaItem = MediaItem.Builder()
            .setUri(url)
            .build()

        mediaPlayer.setMediaItem(mediaItem)
        mediaPlayer.prepare()
        mediaPlayer.play()
    }

    private fun trackGameEvent(event: String, vararg params: Pair<String, Any?>) {
        analytics.track(event, *gameContextParams(), *params)
    }

    private fun gameContextParams(): Array<Pair<String, Any?>> {
        val game = uiState.value.gameUiModel ?: return emptyArray()
        return arrayOf(
            AnalyticsParam.TEAM_QUANTITY to game.teamQuantity.quantity,
            AnalyticsParam.GAME_FORMAT to game.gameFormat.format,
            AnalyticsParam.RULE to (game.gameRule as? Enum<*>)?.name?.lowercase(),
            AnalyticsParam.MATCH_MINUTES to game.timeInMinutes,
            AnalyticsParam.PITCH_SURFACE to game.pitchSurface.analyticsValue,
        )
    }

    private fun setState(state: GameUiState) {
        _uiState.update { state }
    }

    private suspend fun setEffect(effect: GameEffect) {
        _effect.emit(effect)
    }

    private fun setEffectSafely(effect: GameEffect) {
        viewModelScope.launch {
            _effect.emit(effect)
        }
    }

    private fun getMinutaResId() = when (selectedLanguage) {
        AppLanguage.KZ -> R.raw.oiynnyn_aiaktaluyna_1_minut_kaldy
        AppLanguage.RU -> R.raw.minuta
        AppLanguage.EN -> R.raw.one_minute_remaining
    }

    private fun getDoAutaResId() = when (selectedLanguage) {
        AppLanguage.KZ -> R.raw.autka_dein_oinaimyz
        AppLanguage.RU -> R.raw.do_auta
        AppLanguage.EN -> R.raw.play_continues_until_ball_goes_out
    }

    private fun getFinishMatchResId() = when (selectedLanguage) {
        AppLanguage.KZ -> R.raw.oiyn_aiaktaldy
        AppLanguage.RU -> R.raw.finish
        AppLanguage.EN -> R.raw.full_time
    }

    private fun getAssistResId() = when (selectedLanguage) {
        AppLanguage.KZ -> R.raw.kandai_galamat_pas_jane_gol
        AppLanguage.RU -> R.raw.toni_kross_pass
        AppLanguage.EN -> R.raw.girls_applause
    }

    private fun getSaveResId() = when (selectedLanguage) {
        AppLanguage.KZ -> R.raw.goal_save
        AppLanguage.RU -> R.raw.kakoi_save
        AppLanguage.EN -> R.raw.what_a_save
    }

    private fun getDribbleResId() = when (selectedLanguage) {
        AppLanguage.KZ -> R.raw.bilgenin_istep_jatyr
        AppLanguage.RU -> R.raw.girls_applause
        AppLanguage.EN -> R.raw.girls_applause
    }

    private fun Long.toStringTime(): String =
        String.format(
            Locale.ENGLISH,
            "%02d:%02d",
            TimeUnit.MILLISECONDS.toMinutes(this),
            TimeUnit.MILLISECONDS.toSeconds(this) % TimeUnit.MINUTES.toSeconds(1)
        )

    override fun onCleared() {
        if (isLive && isGameDeleted.not()) {
            liveGameRepository.saveTimerValue(gameId, timerValue)
        }
        stopTimer()
        mediaPlayer.release()
        textToSpeech.stop()
        textToSpeech.shutdown()

        super.onCleared()
    }

    private data class Team4Rotation(
        val leftTeamId: Long,
        val leftGamesInRow: Int,
        val rightTeamId: Long,
        val rightGamesInRow: Int,
        val gameCount: Int,
        val lastLeftTeamId: Long?,
    )

    private data class Team4RotationStep(
        val isLeftTeamLeaving: Boolean,
        val nextTeam: TeamUiModel,
        val rotation: Team4Rotation,
    )

    private fun LiveGameUiModel.toTeam4Rotation() = Team4Rotation(
        leftTeamId = leftTeamId,
        leftGamesInRow = leftTeamWinCount,
        rightTeamId = rightTeamId,
        rightGamesInRow = rightTeamWinCount,
        gameCount = gameCount,
        lastLeftTeamId = liveGameRepository.getLastLeftTeamId(gameId),
    )

    private companion object {
        const val LAST_PLAYED_GAMES_COUNT = 2
    }
}
