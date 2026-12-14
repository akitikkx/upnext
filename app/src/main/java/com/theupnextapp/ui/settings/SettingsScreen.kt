package com.theupnextapp.ui.settings

import android.Manifest
import android.net.Uri
import android.os.Build
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberPermissionState
import com.theupnextapp.BuildConfig
import com.theupnextapp.R
import com.theupnextapp.common.utils.TraktConstants
import com.theupnextapp.domain.Theme

@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun SettingsScreen(viewModel: SettingsViewModel = hiltViewModel()) {
    val theme by viewModel.themeStream.collectAsState()
    val dataSaver by viewModel.dataSaverStream.collectAsState()
    val reducedMotion by viewModel.reducedMotionStream.collectAsState()
    val hideSpoilers by viewModel.hideSpoilersStream.collectAsState()
    val notificationsEnabled by viewModel.areNotificationsEnabled.collectAsState()
    val traktToken by viewModel.traktAccessToken.collectAsState()
    val context = LocalContext.current

    val notificationsPermissionState =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            rememberPermissionState(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            null
        }

    LaunchedEffect(notificationsPermissionState?.status) {
        if (notificationsPermissionState?.status?.isGranted == false && notificationsEnabled) {
            viewModel.onNotificationsToggled(false)
        }
    }

    SettingsContent(
        theme = theme,
        dataSaver = dataSaver,
        reducedMotion = reducedMotion,
        hideSpoilers = hideSpoilers,
        notificationsEnabled = notificationsEnabled,
        isTraktConnected = traktToken != null,
        onNotificationsToggled = { isChecked ->
            if (isChecked) {
                if (notificationsPermissionState != null && !notificationsPermissionState.status.isGranted) {
                    notificationsPermissionState.launchPermissionRequest()
                } else {
                    viewModel.onNotificationsToggled(true)
                }
            } else {
                viewModel.onNotificationsToggled(false)
            }
        },
        onThemeSelected = viewModel::onThemeSelected,
        onDataSaverToggled = viewModel::onDataSaverToggled,
        onHideSpoilersToggled = viewModel::onHideSpoilersToggled,
        onReducedMotionToggled = viewModel::onReducedMotionToggled,
        onConnectTraktClick = {
            val builder = CustomTabsIntent.Builder()
            val customTabsIntent = builder.build()
            customTabsIntent.launchUrl(context, Uri.parse(TraktConstants.TRAKT_AUTH_URL))
        },
        onDisconnectTraktConfirm = viewModel::onDisconnectTrakt,
    )
}

@Suppress("LongMethod", "LongParameterList")
@Composable
internal fun SettingsContent(
    theme: Theme,
    dataSaver: Boolean,
    reducedMotion: Boolean,
    hideSpoilers: Boolean,
    notificationsEnabled: Boolean,
    isTraktConnected: Boolean,
    onNotificationsToggled: (Boolean) -> Unit,
    onThemeSelected: (Theme) -> Unit,
    onDataSaverToggled: (Boolean) -> Unit,
    onHideSpoilersToggled: (Boolean) -> Unit,
    onReducedMotionToggled: (Boolean) -> Unit,
    onConnectTraktClick: () -> Unit,
    onDisconnectTraktConfirm: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier =
            modifier
                .fillMaxSize()
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
    ) {
        // General Section
        SettingsSectionHeader(title = stringResource(id = R.string.settings_general))

        ListItem(
            headlineContent = { Text(stringResource(id = R.string.settings_episode_notifications)) },
            supportingContent = {
                Text(
                    text =
                        if (isTraktConnected) {
                            stringResource(id = R.string.settings_episode_notifications_desc)
                        } else {
                            stringResource(id = R.string.settings_episode_notifications_requires_trakt)
                        },
                )
            },
            trailingContent = {
                Switch(
                    checked = isTraktConnected && notificationsEnabled,
                    onCheckedChange = onNotificationsToggled,
                    enabled = isTraktConnected,
                    modifier = Modifier.testTag("settings_notifications_switch"),
                )
            },
        )

        // Theme Setting
        var showThemeDialog by remember { mutableStateOf(false) }
        ListItem(
            headlineContent = { Text(stringResource(id = R.string.settings_app_theme)) },
            supportingContent = { Text(theme.name) },
            modifier = Modifier.clickable { showThemeDialog = !showThemeDialog },
        )

        if (showThemeDialog) {
            Column(modifier = Modifier.padding(start = 32.dp, end = 16.dp)) {
                Theme.values().forEach { themeOption ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .clickable {
                                    onThemeSelected(themeOption)
                                    showThemeDialog = false
                                }
                                .padding(vertical = 12.dp),
                    ) {
                        Text(text = themeOption.name, modifier = Modifier.weight(1f))
                        if (theme == themeOption) {
                            Icon(
                                Icons.Default.Check,
                                contentDescription = stringResource(id = R.string.settings_theme_selected),
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }
            }
        }

        ListItem(
            headlineContent = { Text(stringResource(id = R.string.settings_data_saver)) },
            supportingContent = { Text(stringResource(id = R.string.settings_data_saver_desc)) },
            trailingContent = {
                Switch(checked = dataSaver, onCheckedChange = onDataSaverToggled)
            },
        )

        ListItem(
            headlineContent = { Text(stringResource(id = R.string.settings_hide_spoilers)) },
            supportingContent = { Text(stringResource(id = R.string.settings_hide_spoilers_desc)) },
            trailingContent = {
                Switch(
                    checked = hideSpoilers,
                    onCheckedChange = onHideSpoilersToggled,
                    modifier = Modifier.testTag("settings_hide_spoilers_switch"),
                )
            },
        )

        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

        // Account Section
        SettingsSectionHeader(title = stringResource(id = R.string.settings_account))

        var showDisconnectDialog by remember { mutableStateOf(false) }

        if (isTraktConnected) {
            ListItem(
                headlineContent = { Text(stringResource(id = R.string.settings_trakt_connection)) },
                supportingContent = { Text(stringResource(id = R.string.settings_connected)) },
                trailingContent = {
                    Text(
                        text = stringResource(id = R.string.settings_disconnect),
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.minimumInteractiveComponentSize().clickable { showDisconnectDialog = true },
                    )
                },
            )

            if (showDisconnectDialog) {
                DisconnectTraktDialog(
                    onDismissed = { showDisconnectDialog = false },
                    onConfirmed = {
                        onDisconnectTraktConfirm()
                        showDisconnectDialog = false
                    },
                )
            }
        } else {
            ListItem(
                headlineContent = { Text(stringResource(id = R.string.settings_trakt_connection)) },
                supportingContent = { Text(stringResource(id = R.string.settings_trakt_not_connected)) },
                trailingContent = {
                    Text(
                        text = stringResource(id = R.string.settings_connect),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.minimumInteractiveComponentSize().clickable { onConnectTraktClick() },
                    )
                },
            )
        }

        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

        // Accessibility & Sensory Section
        SettingsSectionHeader(title = stringResource(id = R.string.settings_accessibility))

        ListItem(
            headlineContent = { Text(stringResource(id = R.string.settings_reduced_motion)) },
            supportingContent = { Text(stringResource(id = R.string.settings_reduced_motion_desc)) },
            trailingContent = {
                Switch(
                    checked = reducedMotion,
                    onCheckedChange = onReducedMotionToggled,
                )
            },
        )

        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

        // About Section
        SettingsSectionHeader(title = stringResource(id = R.string.settings_about))
        ListItem(
            headlineContent = { Text(stringResource(id = R.string.settings_version)) },
            supportingContent = { Text(BuildConfig.VERSION_NAME) },
        )
    }
}

@Composable
fun SettingsSectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(start = 16.dp, top = 24.dp, bottom = 8.dp),
    )
}

@Composable
private fun DisconnectTraktDialog(
    onDismissed: () -> Unit,
    onConfirmed: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = { onDismissed() },
        title = {
            Text(
                text = stringResource(id = R.string.disconnect_from_trakt_dialog_title),
            )
        },
        text = {
            Text(
                text = stringResource(id = R.string.disconnect_from_trakt_dialog_message),
            )
        },
        confirmButton = {
            TextButton(onClick = { onConfirmed() }) {
                Text(text = stringResource(id = R.string.disconnect_from_trakt_dialog_confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = { onDismissed() }) {
                Text(text = stringResource(id = R.string.disconnect_from_trakt_dialog_cancel))
            }
        },
    )
}
