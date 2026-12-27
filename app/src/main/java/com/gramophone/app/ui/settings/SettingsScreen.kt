package com.gramophone.app.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.gramophone.app.R
import com.gramophone.app.data.model.LibrarySnapshot
import com.gramophone.app.data.preferences.ThemeMode
import com.gramophone.app.ui.components.GramophoneHeader
import com.gramophone.app.ui.components.HeaderLeading
import com.gramophone.app.ui.components.OrbitalAction
import com.gramophone.app.ui.components.OrbitalBadge
import com.gramophone.app.ui.components.OrbitalWheel
import com.gramophone.app.ui.components.OrbitalWheelItem
import com.gramophone.app.ui.theme.GramophoneTheme

@Composable
fun SettingsScreen(
    themeMode: ThemeMode,
    library: LibrarySnapshot,
    hasAudioPermission: Boolean,
    hasNotificationPermission: Boolean,
    onThemeModeChange: (ThemeMode) -> Unit,
    onRescanLibrary: () -> Unit,
    onRequestAudioAccess: () -> Unit,
    onRequestNotifications: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showThemeDialog by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }

    val successColor = GramophoneTheme.extendedColors.success
    val themeSubtitle = when (themeMode) {
        ThemeMode.LIGHT -> stringResource(R.string.settings_theme_subtitle_light)
        ThemeMode.DARK -> stringResource(R.string.settings_theme_subtitle_dark)
        ThemeMode.SYSTEM -> stringResource(R.string.settings_theme_subtitle_system)
    }
    val themeIcon = when (themeMode) {
        ThemeMode.LIGHT -> Icons.Rounded.LightMode
        ThemeMode.DARK -> Icons.Rounded.DarkMode
        ThemeMode.SYSTEM -> Icons.Rounded.BrightnessAuto
    }
    val rescanSubtitle = if (library.isScanning) {
        stringResource(R.string.settings_rescan_status_scanning)
    } else {
        stringResource(R.string.settings_rescan_status_ready, library.tracks.size, library.albums.size)
    }

    val rescanTitle = stringResource(R.string.settings_rescan_title)
    val notifTitle = stringResource(R.string.settings_notifications_title)
    val notifAllowed = stringResource(R.string.settings_notifications_allowed)
    val notifDenied = stringResource(R.string.settings_notifications_denied)
    val themeTitle = stringResource(R.string.settings_theme_title)
    val fileAccessTitle = stringResource(R.string.settings_file_access_title)
    val fileAllowed = stringResource(R.string.settings_file_access_allowed)
    val fileDenied = stringResource(R.string.settings_file_access_denied)
    val aboutTitle = stringResource(R.string.settings_about_title)
    val aboutSubtitle = stringResource(R.string.settings_about_subtitle)

    val wheelItems = remember(
        themeMode,
        library.isScanning,
        library.tracks.size,
        library.albums.size,
        hasAudioPermission,
        hasNotificationPermission,
    ) {
        listOf(
            OrbitalWheelItem(
                key = "settings_rescan",
                title = rescanTitle,
                subtitle = rescanSubtitle,
                badge = OrbitalBadge.IconBadge(Icons.Rounded.Refresh),
                activeAccent = true,
                action = OrbitalAction(
                    icon = Icons.Rounded.Refresh,
                    contentDescription = rescanTitle,
                    testTag = "settings_rescan_action",
                    onClick = onRescanLibrary,
                ),
            ),
            OrbitalWheelItem(
                key = "settings_notifications",
                title = notifTitle,
                subtitle = if (hasNotificationPermission) notifAllowed else notifDenied,
                subtitlePrefix = if (hasNotificationPermission) "●" else null,
                subtitlePrefixColor = if (hasNotificationPermission) successColor else null,
                badge = OrbitalBadge.IconBadge(Icons.Rounded.Notifications),
                activeAccent = true,
                action = OrbitalAction(
                    icon = Icons.Rounded.Notifications,
                    contentDescription = notifTitle,
                    testTag = "settings_notifications_action",
                    isPrimary = !hasNotificationPermission,
                    onClick = onRequestNotifications,
                ),
            ),
            OrbitalWheelItem(
                key = "settings_theme",
                title = themeTitle,
                subtitle = themeSubtitle,
                badge = OrbitalBadge.IconBadge(themeIcon),
                activeAccent = true,
                action = OrbitalAction(
                    icon = Icons.Rounded.Palette,
                    contentDescription = themeTitle,
                    testTag = "settings_theme_action",
                    onClick = { showThemeDialog = true },
                ),
            ),
            OrbitalWheelItem(
                key = "settings_file_access",
                title = fileAccessTitle,
                subtitle = if (hasAudioPermission) fileAllowed else fileDenied,
                subtitlePrefix = if (hasAudioPermission) "●" else null,
                subtitlePrefixColor = if (hasAudioPermission) successColor else null,
                badge = OrbitalBadge.IconBadge(Icons.Rounded.FolderOpen),
                activeAccent = true,
                action = OrbitalAction(
                    icon = Icons.Rounded.FolderOpen,
                    contentDescription = fileAccessTitle,
                    testTag = "settings_file_access_action",
                    isPrimary = !hasAudioPermission,
                    onClick = onRequestAudioAccess,
                ),
            ),
            OrbitalWheelItem(
                key = "settings_about",
                title = aboutTitle,
                subtitle = aboutSubtitle,
                badge = OrbitalBadge.IconBadge(Icons.Rounded.Info),
                activeAccent = true,
                action = OrbitalAction(
                    icon = Icons.Rounded.Info,
                    contentDescription = aboutTitle,
                    testTag = "settings_about_action",
                    onClick = { showAboutDialog = true },
                ),
            ),
        )
    }

    Column(modifier = modifier.fillMaxSize()) {
        GramophoneHeader(
            title = stringResource(R.string.title_settings),
            leading = HeaderLeading.BACK,
            showSettingsAction = false,
            onLeadingClick = onBack,
        )

        OrbitalWheel(
            items = wheelItems,
            initialIndex = 2, // Matches Settings/screen.png ("Theme" centered)
            onActiveItemClick = { item, _ ->
                when (item.key) {
                    "settings_rescan" -> onRescanLibrary()
                    "settings_notifications" -> onRequestNotifications()
                    "settings_theme" -> showThemeDialog = true
                    "settings_file_access" -> onRequestAudioAccess()
                    "settings_about" -> showAboutDialog = true
                }
            },
            modifier = Modifier.weight(1f),
        )
    }

    if (showThemeDialog) {
        AlertDialog(
            onDismissRequest = { showThemeDialog = false },
            title = { Text(stringResource(R.string.theme_dialog_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    ThemeOptionRow(
                        label = stringResource(R.string.theme_mode_light),
                        selected = themeMode == ThemeMode.LIGHT,
                        testTag = "theme_option_light",
                        onSelect = {
                            onThemeModeChange(ThemeMode.LIGHT)
                            showThemeDialog = false
                        },
                    )
                    ThemeOptionRow(
                        label = stringResource(R.string.theme_mode_dark),
                        selected = themeMode == ThemeMode.DARK,
                        testTag = "theme_option_dark",
                        onSelect = {
                            onThemeModeChange(ThemeMode.DARK)
                            showThemeDialog = false
                        },
                    )
                    ThemeOptionRow(
                        label = stringResource(R.string.theme_mode_system),
                        selected = themeMode == ThemeMode.SYSTEM,
                        testTag = "theme_option_system",
                        onSelect = {
                            onThemeModeChange(ThemeMode.SYSTEM)
                            showThemeDialog = false
                        },
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showThemeDialog = false }) {
                    Text(stringResource(R.string.action_close))
                }
            },
        )
    }

    if (showAboutDialog) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            title = { Text(stringResource(R.string.settings_about_title)) },
            text = {
                Text(
                    text = stringResource(
                        R.string.settings_about_dialog_body,
                        library.tracks.size,
                        library.albums.size,
                        library.artists.size,
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            confirmButton = {
                TextButton(onClick = { showAboutDialog = false }) {
                    Text(stringResource(R.string.action_close))
                }
            },
        )
    }
}

@Composable
private fun ThemeOptionRow(
    label: String,
    selected: Boolean,
    testTag: String,
    onSelect: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clickable(role = Role.RadioButton, onClick = onSelect)
            .padding(horizontal = 4.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        RadioButton(
            selected = selected,
            onClick = null,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}
