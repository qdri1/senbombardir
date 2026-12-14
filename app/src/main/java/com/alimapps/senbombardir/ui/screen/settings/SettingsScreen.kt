package com.alimapps.senbombardir.ui.screen.settings

import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.alimapps.senbombardir.data.source.NotificationPermissionStorage
import com.alimapps.senbombardir.ui.utils.areNotificationsEnabled
import com.alimapps.senbombardir.ui.utils.requestNotificationPermissionOrOpenSettings
import org.koin.compose.koinInject
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.alimapps.senbombardir.R
import com.alimapps.senbombardir.ui.model.types.SettingsItemType
import com.alimapps.senbombardir.utils.empty
import com.alimapps.senbombardir.BuildConfig
import kotlinx.coroutines.flow.collectLatest
import org.koin.androidx.compose.koinViewModel
import androidx.core.net.toUri
import com.alimapps.senbombardir.GOOGLE_PLAY_URL
import com.alimapps.senbombardir.ui.navigation.NavigationItem
import com.alimapps.senbombardir.utils.analytics.AnalyticsSource
import com.alimapps.senbombardir.ui.utils.RemoteConfig

@Composable
fun SettingsScreen(
    navController: NavController,
    onLanguageClick: () -> Unit,
    viewModel: SettingsViewModel = koinViewModel(),
) {
    SettingsScreenContent(
        navController = navController,
        viewModel = viewModel,
        onAction = viewModel::action,
        onLanguageClick = onLanguageClick,
    )
}

@Composable
private fun SettingsScreenContent(
    navController: NavController,
    viewModel: SettingsViewModel,
    onAction: (SettingsAction) -> Unit,
    onLanguageClick: () -> Unit,
) {
    val context = LocalContext.current
    var tapCount by remember { mutableIntStateOf(0) }
    var showCodeDialog by remember { mutableStateOf(false) }
    val isPremium by viewModel.isPremium.collectAsStateWithLifecycle()

    LifecycleResumeEffect(Unit) {
        onAction(SettingsAction.OnScreenResumed)
        onPauseOrDispose {}
    }

    LaunchedEffect(Unit) {
        viewModel.effect.collectLatest { effect ->
            when (effect) {
                is SettingsEffect.ShowSelectLanguage -> onLanguageClick()
                is SettingsEffect.Share -> openShareIntent(context)
                is SettingsEffect.OpenPlayMarket -> openPlayMarket(context)
                is SettingsEffect.OpenActivationScreen -> navController.navigate(NavigationItem.Activation.createRoute(AnalyticsSource.SETTINGS))
                is SettingsEffect.ActivationSuccess -> {
                    showCodeDialog = false
                    Toast.makeText(context, context.getString(R.string.activation_code_success), Toast.LENGTH_SHORT).show()
                }
                is SettingsEffect.ActivationError -> {
                    Toast.makeText(context, context.getString(R.string.activation_code_error), Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    if (showCodeDialog) {
        ActivationCodeDialog(
            onDismiss = {
                showCodeDialog = false
                tapCount = 0
            },
            onConfirm = { code ->
                onAction(SettingsAction.OnActivationCodeSubmitted(code))
            },
        )
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        SettingsItemType.entries.forEach { item ->
            SettingsItemContent(
                painter = painterResource(item.iconRes),
                text = if (item == SettingsItemType.Activation && !isPremium) {
                    stringResource(R.string.settings_item_activate_full)
                } else {
                    stringResource(item.stringRes)
                },
                onItemClicked = { onAction(SettingsAction.OnSettingsItemClicked(item)) },
            )
        }

        NotificationSettingsItem()

        if (RemoteConfig.telegramUrl.isNotEmpty()) {
            SettingsItemContent(
                painter = painterResource(R.drawable.ic_telegram),
                text = stringResource(R.string.settings_item_telegram),
                onItemClicked = { openTelegram(context) },
            )
        }

        if (RemoteConfig.whatsappUrl.isNotEmpty()) {
            SettingsItemContent(
                painter = painterResource(R.drawable.ic_feedback),
                text = stringResource(R.string.settings_item_whatsapp),
                onItemClicked = { openWhatsapp(context) },
            )
        }

        val versionName = if (BuildConfig.DEBUG) {
            "${stringResource(id = R.string.settings_version)}: ${BuildConfig.VERSION_NAME} - ${BuildConfig.BUILD_TYPE}"
        } else {
            "${stringResource(id = R.string.settings_version)}: ${BuildConfig.VERSION_NAME}"
        }
        Text(
            text = versionName,
            color = MaterialTheme.colorScheme.outline,
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier
                .padding(top = 12.dp)
                .align(Alignment.CenterHorizontally)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                ) {
                    tapCount++
                    if (tapCount >= ACTIVATION_CODE_TAP_COUNT) {
                        tapCount = 0
                        showCodeDialog = true
                        onAction(SettingsAction.OnActivationCodeDialogOpened)
                    }
                }
        )
    }
}

@Composable
private fun SettingsItemContent(
    painter: Painter,
    text: String,
    onItemClicked: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surface)
            .clickable { onItemClicked() }
            .padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painter,
            contentDescription = String.empty,
            modifier = Modifier
        )
        Text(
            text = text,
            color = MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.labelSmall,
        )
    }
}

@Composable
private fun NotificationSettingsItem(
    storage: NotificationPermissionStorage = koinInject(),
) {
    val context = LocalContext.current
    var isEnabled by remember { mutableStateOf(context.areNotificationsEnabled()) }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        isEnabled = context.areNotificationsEnabled()
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        isEnabled = context.areNotificationsEnabled()
    }

    val onClick = {
        context.requestNotificationPermissionOrOpenSettings(
            storage = storage,
            launcher = permissionLauncher,
        )
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surface)
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Outlined.Notifications,
            contentDescription = String.empty,
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = stringResource(R.string.settings_item_notifications),
                color = MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.labelSmall,
            )
            Text(
                text = stringResource(R.string.settings_notifications_desc),
                color = MaterialTheme.colorScheme.outline,
                style = MaterialTheme.typography.labelSmall,
            )
        }
        Switch(
            checked = isEnabled,
            onCheckedChange = { onClick() },
            colors = SwitchDefaults.colors(checkedTrackColor = MaterialTheme.colorScheme.primary),
        )
    }
}

@Composable
private fun ActivationCodeDialog(
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var code by remember { mutableStateOf(if (BuildConfig.DEBUG) RemoteConfig.activationCode else "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(R.string.activation_code_dialog_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
        },
        text = {
            TextField(
                value = code,
                onValueChange = { code = it },
                placeholder = {
                    Text(
                        text = stringResource(R.string.activation_code_dialog_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.outline,
                    )
                },
                singleLine = true,
                colors = TextFieldDefaults.colors(
                    focusedTextColor = MaterialTheme.colorScheme.onSurface,
                    unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                ),
            )
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(code) },
                enabled = code.isNotBlank(),
            ) {
                Text(text = stringResource(R.string.activation_code_button_confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(R.string.activation_code_button_cancel))
            }
        },
        containerColor = MaterialTheme.colorScheme.surface,
    )
}

private fun openShareIntent(context: Context) {
    val intent = Intent.createChooser(
        Intent().prepareShareIntent(GOOGLE_PLAY_URL),
        context.getString(R.string.settings_item_share)
    )
    context.startActivity(intent)
}

private fun openPlayMarket(context: Context) {
    context.startActivity(
        Intent(Intent.ACTION_VIEW).apply {
            data = GOOGLE_PLAY_URL.toUri()
        }
    )
}

private fun openTelegram(context: Context) {
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, RemoteConfig.telegramUrl.toUri()))
    } catch (_: Exception) {
        Toast.makeText(context, context.getString(R.string.telegram_not_installed), Toast.LENGTH_LONG).show()
    }
}

private fun openWhatsapp(context: Context) {
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, RemoteConfig.whatsappUrl.toUri()))
    } catch (_: Exception) {
        Toast.makeText(context, context.getString(R.string.whatsapp_not_installed), Toast.LENGTH_LONG).show()
    }
}

private fun Intent.prepareShareIntent(text: String): Intent {
    action = Intent.ACTION_SEND
    putExtra(Intent.EXTRA_TEXT, text)
    type = "text/plain"
    return this
}

private val ACTIVATION_CODE_TAP_COUNT = if (BuildConfig.DEBUG) 1 else 7
