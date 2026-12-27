package com.gramophone.app.ui.settings

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudQueue
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.FolderOff
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.gramophone.app.R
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
    hasAudioPermission: Boolean,
    hasNotificationPermission: Boolean,
    isDriveConnected: Boolean,
    isDriveAuthLoading: Boolean,
    driveUserName: String?,
    driveUserEmail: String?,
    driveTrackCount: Int,
    onDriveAuthClick: () -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onRequestAudioAccess: () -> Unit,
    onRequestNotifications: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var aboutExpanded by remember { mutableStateOf(false) }
    val systemIsDark = isSystemInDarkTheme()
    val successColor = GramophoneTheme.extendedColors.success

    val cycleThemeMode: () -> Unit = {
        val next = when (themeMode) {
            ThemeMode.LIGHT -> ThemeMode.DARK
            ThemeMode.DARK -> ThemeMode.SYSTEM
            ThemeMode.SYSTEM -> ThemeMode.LIGHT
        }
        onThemeModeChange(next)
    }

    val themeSubtitle = when (themeMode) {
        ThemeMode.LIGHT -> stringResource(R.string.settings_theme_subtitle_light)
        ThemeMode.DARK -> stringResource(R.string.settings_theme_subtitle_dark)
        ThemeMode.SYSTEM -> stringResource(
            R.string.settings_theme_subtitle_system,
            if (systemIsDark) {
                stringResource(R.string.theme_mode_dark)
            } else {
                stringResource(R.string.theme_mode_light)
            },
        )
    }
    val themeIcon = when (themeMode) {
        ThemeMode.LIGHT -> Icons.Rounded.LightMode
        ThemeMode.DARK -> Icons.Rounded.DarkMode
        ThemeMode.SYSTEM -> Icons.Rounded.Contrast
    }

    val driveDefaultTitle = stringResource(R.string.settings_drive_title)
    val driveTitle = if (isDriveConnected && !driveUserName.isNullOrBlank()) {
        driveUserName
    } else {
        driveDefaultTitle
    }
    val driveConnectedLabel = stringResource(R.string.settings_drive_connected)
    val driveSubtitleDisconnected = stringResource(R.string.settings_drive_subtitle_disconnected)
    val driveSubtitleSigningIn = stringResource(R.string.settings_drive_subtitle_signing_in)
    val driveSubtitleTracks = stringResource(R.string.settings_drive_subtitle_connected_tracks, driveTrackCount)
    val driveSubtitle = when {
        isDriveAuthLoading -> driveSubtitleSigningIn
        isDriveConnected && driveTrackCount > 0 -> " • $driveSubtitleTracks"
        isDriveConnected && !driveUserEmail.isNullOrBlank() -> " • $driveUserEmail"
        isDriveConnected -> ""
        else -> driveSubtitleDisconnected
    }
    val driveActionCd = if (isDriveConnected) {
        stringResource(R.string.settings_drive_sign_out)
    } else {
        stringResource(R.string.settings_drive_sign_in)
    }

    val notifTitle = stringResource(R.string.settings_notifications_title)
    val notifAllowed = stringResource(R.string.settings_notifications_allowed)
    val notifDenied = stringResource(R.string.settings_notifications_denied)
    val notifToggleCd = stringResource(R.string.settings_notifications_toggle)

    val themeTitle = stringResource(R.string.settings_theme_title)
    val themeSwitchCd = stringResource(R.string.settings_theme_switch)

    val fileAccessTitle = stringResource(R.string.settings_file_access_title)
    val fileAllowed = stringResource(R.string.settings_file_access_allowed)
    val fileDenied = stringResource(R.string.settings_file_access_denied)
    val fileToggleCd = stringResource(R.string.settings_file_access_toggle)

    val aboutTitle = stringResource(R.string.settings_about_title)
    val aboutSubtitle = if (aboutExpanded) {
        stringResource(R.string.settings_about_subtitle_expanded)
    } else {
        stringResource(R.string.settings_about_subtitle)
    }
    val aboutToggleCd = stringResource(R.string.settings_about_toggle)

    val wheelItems = remember(
        themeMode,
        themeSubtitle,
        themeIcon,
        hasAudioPermission,
        hasNotificationPermission,
        isDriveConnected,
        isDriveAuthLoading,
        driveTitle,
        driveSubtitle,
        driveConnectedLabel,
        driveActionCd,
        aboutExpanded,
        aboutSubtitle,
        successColor,
    ) {
        listOf(
            OrbitalWheelItem(
                key = "settings_drive",
                title = driveTitle,
                subtitle = driveSubtitle,
                subtitlePrefix = if (isDriveConnected && !isDriveAuthLoading) driveConnectedLabel else null,
                subtitlePrefixColor = if (isDriveConnected && !isDriveAuthLoading) successColor else null,
                badge = OrbitalBadge.IconBadge(
                    if (isDriveConnected) Icons.Rounded.CloudDone else Icons.Rounded.CloudQueue,
                ),
                activeAccent = true,
                action = OrbitalAction(
                    icon = if (isDriveConnected) {
                        Icons.AutoMirrored.Rounded.Logout
                    } else {
                        Icons.AutoMirrored.Rounded.Login
                    },
                    contentDescription = driveActionCd,
                    testTag = "settings_drive_action",
                    isPrimary = !isDriveConnected,
                    isDestructive = isDriveConnected,
                    onClick = onDriveAuthClick,
                ),
            ),
            OrbitalWheelItem(
                key = "settings_notifications",
                title = notifTitle,
                subtitle = if (hasNotificationPermission) notifAllowed else notifDenied,
                badge = OrbitalBadge.IconBadge(
                    if (hasNotificationPermission) {
                        Icons.Rounded.Notifications
                    } else {
                        Icons.Rounded.NotificationsOff
                    },
                ),
                activeAccent = true,
                customTrailingContent = {
                    IosToggleSwitch(
                        checked = hasNotificationPermission,
                        contentDescription = notifToggleCd,
                        onCheckedChange = { onRequestNotifications() },
                        testTag = "settings_notifications_switch",
                    )
                },
            ),
            OrbitalWheelItem(
                key = "settings_theme",
                title = themeTitle,
                subtitle = themeSubtitle,
                badge = OrbitalBadge.IconBadge(themeIcon),
                activeAccent = true,
                action = OrbitalAction(
                    icon = Icons.Rounded.Palette,
                    contentDescription = themeSwitchCd,
                    testTag = "settings_theme_action",
                    isPrimary = themeMode != ThemeMode.LIGHT,
                    onClick = cycleThemeMode,
                ),
            ),
            OrbitalWheelItem(
                key = "settings_file_access",
                title = fileAccessTitle,
                subtitle = if (hasAudioPermission) fileAllowed else fileDenied,
                badge = OrbitalBadge.IconBadge(
                    if (hasAudioPermission) Icons.Rounded.FolderOpen else Icons.Rounded.FolderOff,
                ),
                activeAccent = true,
                customTrailingContent = {
                    IosToggleSwitch(
                        checked = hasAudioPermission,
                        contentDescription = fileToggleCd,
                        onCheckedChange = { onRequestAudioAccess() },
                        testTag = "settings_file_access_switch",
                    )
                },
            ),
            OrbitalWheelItem(
                key = "settings_about",
                title = aboutTitle,
                subtitle = aboutSubtitle,
                badge = OrbitalBadge.IconBadge(Icons.Rounded.Info),
                activeAccent = true,
                action = OrbitalAction(
                    icon = if (aboutExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.Info,
                    contentDescription = aboutToggleCd,
                    testTag = "settings_about_action",
                    isPrimary = aboutExpanded,
                    onClick = { aboutExpanded = !aboutExpanded },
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
                    "settings_drive" -> onDriveAuthClick()
                    "settings_notifications" -> onRequestNotifications()
                    "settings_theme" -> cycleThemeMode()
                    "settings_file_access" -> onRequestAudioAccess()
                    "settings_about" -> aboutExpanded = !aboutExpanded
                }
            },
            modifier = Modifier.weight(1f),
        )
    }
}

/**
 * Exact iOS-style On/Off switch matching design/Settings/code.html:
 * 28.dp x 48.dp rounded pill track with a 24.dp white circular thumb sliding 0.dp <-> 20.dp,
 * wrapped in a minimum 48.dp touch target for accessibility.
 */
@Composable
private fun IosToggleSwitch(
    checked: Boolean,
    contentDescription: String,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
) {
    val trackColor by animateColorAsState(
        targetValue = if (checked) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.outlineVariant
        },
        animationSpec = tween(durationMillis = 200),
        label = "ios_switch_track",
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 20.dp else 0.dp,
        animationSpec = tween(durationMillis = 200),
        label = "ios_switch_thumb",
    )
    val thumbColor = MaterialTheme.colorScheme.surfaceContainerLowest
    val stateText = if (checked) "On" else "Off"

    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Switch,
                onClick = { onCheckedChange(!checked) },
            )
            .semantics {
                this.contentDescription = contentDescription
                this.stateDescription = stateText
            }
            .testTag(testTag),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .width(48.dp)
                .height(28.dp)
                .clip(RoundedCornerShape(percent = 50))
                .background(trackColor)
                .padding(2.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            Box(
                modifier = Modifier
                    .offset(x = thumbOffset)
                    .size(24.dp)
                    .shadow(elevation = 2.dp, shape = CircleShape)
                    .clip(CircleShape)
                    .background(thumbColor),
            )
        }
    }
}
