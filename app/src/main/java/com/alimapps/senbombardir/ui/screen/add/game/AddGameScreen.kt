package com.alimapps.senbombardir.ui.screen.add.game

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.IconButton
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import java.text.SimpleDateFormat
import java.util.Date
import com.alimapps.senbombardir.R
import com.alimapps.senbombardir.ui.model.types.GameFormat
import com.alimapps.senbombardir.ui.model.types.GameRule
import com.alimapps.senbombardir.ui.model.types.PitchSurface
import com.alimapps.senbombardir.ui.model.types.GameRuleTeam2
import com.alimapps.senbombardir.ui.model.types.GameRuleTeam3
import com.alimapps.senbombardir.ui.model.types.GameRuleTeam4
import com.alimapps.senbombardir.ui.model.types.GameRuleTeamManual
import com.alimapps.senbombardir.ui.model.types.TeamColor
import com.alimapps.senbombardir.ui.model.types.TeamQuantity
import com.alimapps.senbombardir.ui.navigation.NavigationResultManager
import com.alimapps.senbombardir.ui.screen.add.game.result.UpdateGameResult
import com.alimapps.senbombardir.ui.utils.parseHexColor
import kotlinx.coroutines.flow.collectLatest
import org.koin.compose.koinInject

@Composable
fun AddGameScreen(
    navController: NavController,
    viewModel: AddGameViewModel,
    navigationResultManager: NavigationResultManager = koinInject(),
) {
    AddGameScreenContent(
        navController = navController,
        navigationResultManager = navigationResultManager,
        viewModel = viewModel,
        onAction = viewModel::action,
    )
}

@Composable
private fun AddGameScreenContent(
    navController: NavController,
    navigationResultManager: NavigationResultManager,
    viewModel: AddGameViewModel,
    onAction: (AddGameAction) -> Unit,
) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    var showColorsBottomSheet by remember { mutableStateOf(false) }
    var showRulesBottomSheet by remember { mutableStateOf(false) }
    var showTimeInfoDialog by remember { mutableStateOf(false) }

    BackHandler { onAction(AddGameAction.CloseScreen) }

    LaunchedEffect(Unit) {
        viewModel.effect.collectLatest { effect ->
            when (effect) {
                is AddGameEffect.ShowColorsBottomSheet -> showColorsBottomSheet = true
                is AddGameEffect.ShowSnackbar -> {
                    snackbarHostState.showSnackbar(message = context.getString(effect.stringRes))
                }
                is AddGameEffect.CloseScreen -> navController.navigateUp()
                is AddGameEffect.CloseScreenWithResult -> {
                    navigationResultManager.sendResult(
                        result = UpdateGameResult,
                        key = UpdateGameResult::class.java.name,
                    )
                    navController.navigateUp()
                }
            }
        }
    }

    Scaffold(
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(elevation = 4.dp)
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(vertical = 8.dp)
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Filled.ArrowBack,
                    contentDescription = "AddGameScreenArrowBackIcon",
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable { onAction(AddGameAction.CloseScreen) }
                )
                Text(
                    text = when (viewModel.screenStateType.value) {
                        ScreenStateType.Add -> stringResource(id = R.string.add_game)
                        ScreenStateType.Update -> stringResource(id = R.string.update_game)
                    },
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 16.dp),
                )
                TextButton(onClick = {
                    onAction(
                        AddGameAction.OnFinishClicked(
                            defaultGameName = defaultGameName(context),
                            defaultTeamNames = defaultTeamNames(context, viewModel.teamColors.map { it.value }),
                            defaultPlayerNameFormat = context.getString(R.string.player_default_name),
                        )
                    )
                }) {
                    Text(
                        text = stringResource(R.string.done),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) {
        Column(
            modifier = Modifier
                .background(MaterialTheme.colorScheme.background)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(it),
        ) {
            TextFieldWidget(
                value = viewModel.gameNameFieldState.value,
                onValueChange = { value -> onAction(AddGameAction.OnGameTextValueChanged(value)) },
                hint = stringResource(id = R.string.game_name),
                placeholder = if (viewModel.screenStateType.value == ScreenStateType.Add) defaultGameName(context) else null,
                imeAction = ImeAction.Next,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextFieldWidget(
                    value = viewModel.timeInMinuteFieldState.value,
                    onValueChange = { value -> onAction(AddGameAction.OnTimeTextValueChanged(value)) },
                    hint = stringResource(id = R.string.game_time),
                    placeholder = if (viewModel.screenStateType.value == ScreenStateType.Add) DEFAULT_TIME_IN_MINUTES.toString() else null,
                    keyboardType = KeyboardType.Decimal,
                    imeAction = ImeAction.Done,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { showTimeInfoDialog = true }) {
                    Icon(
                        imageVector = Icons.Outlined.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp)
                    .background(MaterialTheme.colorScheme.surface),
            ) {
                Text(
                    text = stringResource(id = R.string.pitch_surface),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier
                        .padding(horizontal = 16.dp)
                        .padding(top = 16.dp),
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    PitchSurface.entries.forEach { pitchSurface ->
                        val isSelected = pitchSurface == viewModel.pitchSurfaceState.value
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                            ) { onAction(AddGameAction.OnPitchSurfaceSelected(pitchSurface)) },
                        ) {
                            RadioButton(
                                selected = isSelected,
                                onClick = { onAction(AddGameAction.OnPitchSurfaceSelected(pitchSurface)) },
                                colors = RadioButtonDefaults.colors(
                                    unselectedColor = MaterialTheme.colorScheme.surfaceVariant,
                                ),
                            )
                            Text(
                                text = stringResource(id = pitchSurface.stringRes),
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant
                                },
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .padding(top = 16.dp)
                    .background(MaterialTheme.colorScheme.surface),
            ) {
                Text(
                    text = stringResource(id = R.string.game_format),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier
                        .padding(horizontal = 16.dp)
                        .padding(top = 16.dp)
                        .padding(bottom = 8.dp),
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    GameFormat.entries.forEach { format ->
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                text = format.format,
                                color = if (format == viewModel.gameFormatState.value) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant
                                },
                                style = MaterialTheme.typography.bodyMedium,
                            )
                            RadioButton(
                                selected = format == viewModel.gameFormatState.value,
                                onClick = { onAction(AddGameAction.OnGameFormatSelected(format)) },
                                colors = RadioButtonDefaults.colors(
                                    unselectedColor = MaterialTheme.colorScheme.surfaceVariant,
                                ),
                            )
                        }
                    }
                }
            }

            if (viewModel.screenStateType.value == ScreenStateType.Add) {
                Column(
                    modifier = Modifier
                        .padding(top = 16.dp)
                        .background(MaterialTheme.colorScheme.surface),
                ) {
                    Text(
                        text = stringResource(id = R.string.team_quantity),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier
                            .padding(horizontal = 16.dp)
                            .padding(top = 16.dp)
                            .padding(bottom = 8.dp),
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        TeamQuantity.entries.forEach { teamQuantity ->
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Text(
                                    text = "${teamQuantity.quantity}",
                                    color = if (teamQuantity == viewModel.teamQuantityState.value) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                                RadioButton(
                                    selected = teamQuantity == viewModel.teamQuantityState.value,
                                    onClick = { onAction(AddGameAction.OnTeamQuantitySelected(teamQuantity)) },
                                    colors = RadioButtonDefaults.colors(
                                        unselectedColor = MaterialTheme.colorScheme.surfaceVariant,
                                    ),
                                )
                            }
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .padding(top = 16.dp)
                    .background(MaterialTheme.colorScheme.surface),
            ) {
                Text(
                    text = stringResource(id = R.string.game_rules),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier
                        .padding(horizontal = 16.dp)
                        .padding(top = 16.dp),
                )
                if (viewModel.gameRuleState.value is GameRuleTeamManual) {
                    Text(
                        text = stringResource(id = R.string.game_rule_description_manual),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(16.dp),
                    )
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(8.dp),
                    ) {
                        currentGameRules(viewModel.gameRuleState.value).forEach { rule ->
                            GameRulesItemWidget(
                                rule = rule,
                                selectedGameRule = viewModel.gameRuleState.value,
                                onAction = onAction,
                            )
                        }
                    }
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.background,
                        modifier = Modifier
                            .padding(horizontal = 16.dp)
                            .padding(vertical = 8.dp)
                            .align(Alignment.CenterHorizontally),
                    )
                    TextButton(
                        onClick = { showRulesBottomSheet = true },
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurface),
                        modifier = Modifier.padding(start = 8.dp, bottom = 8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = stringResource(id = R.string.game_rules_info),
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.padding(start = 8.dp),
                        )
                    }
                }
            }

            TabWithTextFields(
                viewModel = viewModel,
                onAction = onAction,
            )
        }
    }

    if (showTimeInfoDialog) {
        AlertDialog(
            onDismissRequest = { showTimeInfoDialog = false },
            title = {
                Text(
                    text = stringResource(id = R.string.game_time),
                    style = MaterialTheme.typography.titleMedium,
                )
            },
            text = {
                Text(
                    text = stringResource(id = R.string.game_time_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            },
            confirmButton = {
                TextButton(onClick = { showTimeInfoDialog = false }) {
                    Text(
                        text = stringResource(id = R.string.billing_message_close),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            },
            containerColor = MaterialTheme.colorScheme.surface,
        )
    }

    if (showRulesBottomSheet) {
        GameRulesBottomSheet(
            rules = currentGameRules(viewModel.gameRuleState.value),
            selectedRule = viewModel.gameRuleState.value,
            onDismissed = { showRulesBottomSheet = false },
        )
    }

    if (showColorsBottomSheet) {
        TeamColorsBottomSheet(
            onColorSelected = {
                showColorsBottomSheet = false
                onAction(AddGameAction.OnTeamColorSelected(it))
            },
            onDismissed = { showColorsBottomSheet = false },
        )
    }
}

@Composable
fun GameRulesItemWidget(
    rule: GameRule,
    selectedGameRule: GameRule,
    onAction: (AddGameAction) -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(
            selected = rule == selectedGameRule,
            onClick = { onAction(AddGameAction.OnGameRuleSelected(rule)) },
            colors = RadioButtonDefaults.colors(
                unselectedColor = MaterialTheme.colorScheme.surfaceVariant,
            ),
        )
        Text(
            text = stringResource(id = rule.stringRes),
            color = if (rule == selectedGameRule) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.surfaceVariant
            },
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                ) {
                    onAction(AddGameAction.OnGameRuleSelected(rule))
                }
        )
    }
}

@Composable
fun TabWithTextFields(
    viewModel: AddGameViewModel,
    onAction: (AddGameAction) -> Unit,
) {
    val tabTitles = mutableListOf<String>().apply {
        repeat(viewModel.teamQuantityState.value.quantity) { index -> add(stringResource(id = R.string.team_number, "${index + 1}")) }
    }

    Column(
        modifier = Modifier.padding(top = 16.dp)
    ) {
        val tabs: @Composable () -> Unit = {
            tabTitles.forEachIndexed { index, title ->
                Tab(
                    selected = viewModel.selectedTeamTabIndex.value == index,
                    onClick = { onAction(AddGameAction.OnTeamTabClicked(index)) },
                    text = {
                        Text(
                            text = title,
                            color = MaterialTheme.colorScheme.onSurface,
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                )
            }
        }
        // Up to 4 teams the tabs fit the screen width; with more they scroll.
        if (viewModel.teamQuantityState.value.isManual) {
            ScrollableTabRow(
                selectedTabIndex = viewModel.selectedTeamTabIndex.value,
                edgePadding = 0.dp,
                tabs = tabs,
            )
        } else {
            TabRow(
                selectedTabIndex = viewModel.selectedTeamTabIndex.value,
                tabs = tabs,
            )
        }

        TabContent(
            viewModel = viewModel,
            onAction = onAction,
        )
    }
}

@Composable
fun TabContent(
    viewModel: AddGameViewModel,
    onAction: (AddGameAction) -> Unit,
) {

    val tabIndex = viewModel.selectedTeamTabIndex.value
    val tabTeamNameFieldValue = viewModel.teamNameFields[tabIndex]
    val tabTeamColor = viewModel.teamColors[tabIndex]
    val context = LocalContext.current
    val tabTeamNamePlaceholder = if (viewModel.screenStateType.value == ScreenStateType.Add) {
        defaultTeamNames(context, viewModel.teamColors.map { it.value }).getOrNull(tabIndex)
    } else {
        null
    }
    val tabPlayersTextFields = viewModel.playersTextFields[tabIndex]
    val tabPlayersNumberFields = viewModel.playersNumberFields[tabIndex]

    // "Next" on the keyboard: team name -> player names one by one,
    // player number -> next player number (names and numbers are separate chains).
    val playersCount = tabPlayersTextFields.size
    val playerNameFocusRequesters = remember(tabIndex, playersCount) { List(playersCount) { FocusRequester() } }
    val playerNumberFocusRequesters = remember(tabIndex, playersCount) { List(playersCount) { FocusRequester() } }
    val focusManager = LocalFocusManager.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .background(
                        color = parseHexColor(tabTeamColor.value.hexColor),
                        shape = RoundedCornerShape(16.dp),
                    )
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { onAction(AddGameAction.OnTeamColorClicked) }
            )
            TextFieldWidget(
                value = tabTeamNameFieldValue.value,
                onValueChange = { value -> onAction(AddGameAction.OnTeamNameValueChanged(tabIndex, value)) },
                hint = stringResource(id = R.string.team_name),
                placeholder = tabTeamNamePlaceholder,
                imeAction = if (playersCount > 0) ImeAction.Next else ImeAction.Done,
                onNext = { playerNameFocusRequesters.firstOrNull()?.requestFocus() ?: focusManager.clearFocus() },
                modifier = Modifier.fillMaxWidth()
            )
        }

        tabPlayersTextFields.forEachIndexed { fieldIndex, fieldValue ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextFieldWidget(
                    value = tabPlayersNumberFields.getOrElse(fieldIndex) { "" },
                    onValueChange = { value ->
                        if (value.length <= 2) {
                            onAction(AddGameAction.OnPlayerNumberValueChanged(tabIndex, fieldIndex, value))
                        }
                    },
                    hint = "№",
                    isTrailingIconNeed = false,
                    keyboardType = KeyboardType.Number,
                    imeAction = if (fieldIndex < tabPlayersTextFields.lastIndex) ImeAction.Next else ImeAction.Done,
                    onNext = {
                        playerNumberFocusRequesters.getOrNull(fieldIndex + 1)?.requestFocus()
                            ?: focusManager.clearFocus()
                    },
                    modifier = Modifier
                        .width(56.dp)
                        .focusRequester(playerNumberFocusRequesters[fieldIndex])
                )
                TextFieldWidget(
                    value = fieldValue,
                    onValueChange = { value -> onAction(AddGameAction.OnPlayerNameValueChanged(tabIndex, fieldIndex, value)) },
                    hint = stringResource(id = R.string.player_number, "${fieldIndex + 1}"),
                    imeAction = if (fieldIndex < tabPlayersTextFields.lastIndex) ImeAction.Next else ImeAction.Done,
                    onNext = {
                        playerNameFocusRequesters.getOrNull(fieldIndex + 1)?.requestFocus()
                            ?: focusManager.clearFocus()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .focusRequester(playerNameFocusRequesters[fieldIndex])
                )
            }
        }

        AddPlayerButton(
            onClick = { onAction(AddGameAction.OnAddPlayerClicked(tabIndex)) },
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .padding(top = 4.dp)
                .padding(bottom = 16.dp)
        )
    }
}

@Composable
private fun AddPlayerButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primary)
            .clickable(onClick = onClick)
            .padding(horizontal = 28.dp, vertical = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Filled.Add,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier.size(20.dp),
        )
        Text(
            text = stringResource(id = R.string.add_player),
            color = MaterialTheme.colorScheme.onPrimary,
            style = MaterialTheme.typography.bodyLarge,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TeamColorsBottomSheet(
    onColorSelected: (TeamColor) -> Unit,
    onDismissed: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = { onDismissed() },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Text(
            text = stringResource(id = R.string.choose_team_color),
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier
                .padding(horizontal = 16.dp)
                .padding(top = 16.dp)
                .padding(bottom = 8.dp),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(vertical = 8.dp)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TeamColor.entries.forEach { color ->
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .background(
                            color = parseHexColor(color.hexColor),
                            shape = RoundedCornerShape(16.dp),
                        )
                        .clip(RoundedCornerShape(16.dp))
                        .border(
                            width = 1.dp,
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(16.dp),
                        )
                        .clickable { onColorSelected(color) }
                )
            }
        }
        Spacer(
            modifier = Modifier
                .fillMaxWidth()
                .height(32.dp)
        )
    }
}

@Composable
private fun TextFieldWidget(
    value: String,
    onValueChange: (String) -> Unit,
    hint: String,
    placeholder: String? = null,
    isTrailingIconNeed: Boolean = true,
    keyboardType: KeyboardType = KeyboardType.Unspecified,
    imeAction: ImeAction = ImeAction.Default,
    onNext: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val focusManager = LocalFocusManager.current

    // Keep selection/composition locally so we can put the cursor at the end
    // when the field gains focus (e.g. via "Next" on the keyboard).
    var textFieldValueState by remember { mutableStateOf(TextFieldValue(value, TextRange(value.length))) }
    val textFieldValue = if (textFieldValueState.text == value) {
        textFieldValueState
    } else {
        TextFieldValue(value, TextRange(value.length))
    }
    var isFocused by remember { mutableStateOf(false) }

    TextField(
        value = textFieldValue,
        onValueChange = { newValue ->
            textFieldValueState = newValue
            if (newValue.text != value) onValueChange(newValue.text)
        },
        textStyle = MaterialTheme.typography.bodyMedium,
        label = {
            Text(
                text = hint,
                color = MaterialTheme.colorScheme.surfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
            )
        },
        placeholder = placeholder?.let {
            {
                Text(
                    text = it,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        },
        trailingIcon = if (isTrailingIconNeed) {
            {
                if (value.isNotEmpty()) {
                    IconButton(onClick = { onValueChange("") }) {
                        Icon(
                            imageVector = Icons.Filled.Clear,
                            contentDescription = null,
                            tint = Color.Black,
                        )
                    }
                }
            }
        } else {
            null
        },
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.Sentences,
            keyboardType = keyboardType,
            imeAction = imeAction,
        ),
        keyboardActions = KeyboardActions(
            onNext = { onNext?.invoke() ?: focusManager.moveFocus(FocusDirection.Next) },
            onDone = { focusManager.clearFocus() },
        ),
        colors = TextFieldDefaults.colors(
            focusedTextColor = Color.Black,
            unfocusedTextColor = Color.Black,
            cursorColor = Color.Black,
            focusedContainerColor = Color.White,
            unfocusedContainerColor = Color.White,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
        ),
        shape = RoundedCornerShape(16.dp),
        singleLine = true,
        modifier = modifier.onFocusChanged { focusState ->
            if (focusState.isFocused && !isFocused) {
                textFieldValueState = textFieldValue.copy(selection = TextRange(textFieldValue.text.length))
            }
            isFocused = focusState.isFocused
        },
    )
}

/** Default game name, e.g. "Игра 9 декабря", in the app's language. */
private fun defaultGameName(context: Context): String {
    val locale = context.resources.configuration.locales[0]
    val date = SimpleDateFormat("d MMMM", locale).format(Date())
    return context.getString(R.string.game_default_name, date)
}

/** Each team is named by its color ("Красные"); a repeated color gets a number ("Красные 2"). */
private fun defaultTeamNames(context: Context, colors: List<TeamColor>): List<String> {
    val seen = mutableMapOf<String, Int>()
    return colors.map { color ->
        val name = context.getString(color.defaultNameRes())
        val count = (seen[name] ?: 0) + 1
        seen[name] = count
        if (count == 1) name else "$name $count"
    }
}

@StringRes
private fun TeamColor.defaultNameRes(): Int = when (this) {
    TeamColor.Red -> R.string.team_color_red
    TeamColor.Blue -> R.string.team_color_blue
    TeamColor.Green -> R.string.team_color_green
    TeamColor.LightGreen -> R.string.team_color_light_green
    TeamColor.Orange -> R.string.team_color_orange
    TeamColor.Yellow -> R.string.team_color_yellow
    TeamColor.Black -> R.string.team_color_black
    TeamColor.White -> R.string.team_color_white
    TeamColor.Grey -> R.string.team_color_grey
    TeamColor.Purple -> R.string.team_color_purple
    TeamColor.Pink -> R.string.team_color_pink
    TeamColor.Brown -> R.string.team_color_brown
    TeamColor.Cyan -> R.string.team_color_cyan
}

private fun currentGameRules(gameRule: GameRule?): List<GameRule> = when (gameRule) {
    is GameRuleTeam2 -> GameRuleTeam2.entries
    is GameRuleTeam3 -> GameRuleTeam3.entries
    is GameRuleTeam4 -> GameRuleTeam4.entries
    else -> emptyList()
}
