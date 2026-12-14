package com.alimapps.senbombardir.ui.screen.update

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.window.DialogProperties
import com.alimapps.senbombardir.R

@Composable
fun AppUpdateDialog(
    isForceUpdate: Boolean,
    onSkip: () -> Unit,
    onUpdate: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = { if (!isForceUpdate) onSkip() },
        properties = DialogProperties(
            dismissOnBackPress = !isForceUpdate,
            dismissOnClickOutside = !isForceUpdate,
        ),
        title = {
            Text(
                text = stringResource(R.string.update_required_title),
                style = MaterialTheme.typography.bodyMedium,
            )
        },
        text = null,
        confirmButton = {
            Button(onClick = onUpdate) {
                Text(text = stringResource(R.string.update_button_update), style = MaterialTheme.typography.labelLarge)
            }
        },
        dismissButton = if (isForceUpdate) {
            null
        } else {
            {
                TextButton(onClick = onSkip) {
                    Text(text = stringResource(R.string.update_button_skip), style = MaterialTheme.typography.labelLarge)
                }
            }
        },
        containerColor = MaterialTheme.colorScheme.surface,
    )
}
