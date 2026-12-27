package com.gramophone.app.ui.start

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.gramophone.app.R
import com.gramophone.app.data.preferences.ThemeMode
import com.gramophone.app.ui.theme.GramophoneTheme
import com.gramophone.app.ui.theme.PillShape

@Composable
fun StartScreen(
    themeMode: ThemeMode,
    onThemeModeChange: (ThemeMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = GramophoneTheme.extendedColors.isDark
    val animatedSurface by animateColorAsState(
        targetValue = MaterialTheme.colorScheme.surface,
        animationSpec = tween(durationMillis = 200),
        label = "start_surface_color",
    )

    Surface(
        modifier = modifier.fillMaxSize(),
        color = animatedSurface,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 16.dp, vertical = 24.dp),
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 448.dp)
                    .fillMaxWidth()
                    .align(Alignment.Center)
                    .padding(bottom = 32.dp)
                    .testTag("start_hero_section"),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(24.dp),
            ) {
                GramophoneLogoBadge(isDark = isDark)

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.displayMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.testTag("start_title_text"),
                    )
                    Text(
                        text = stringResource(R.string.start_tagline),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .widthIn(max = 280.dp)
                            .testTag("start_tagline_text"),
                    )
                }
            }

            ThemeModePillSelector(
                selectedMode = themeMode,
                onSelectMode = onThemeModeChange,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .widthIn(max = 360.dp)
                    .fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun GramophoneLogoBadge(
    isDark: Boolean,
    modifier: Modifier = Modifier,
) {
    val logoDescription = stringResource(R.string.start_logo_content_description)
    if (isDark) {
        // Matches design/Start Screen/code.html dark mode disc backdrop behind the navy vinyl disc.
        Box(
            modifier = modifier
                .size(176.dp)
                .testTag("start_logo_badge"),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .offset(x = (-5).dp, y = 7.dp)
                    .size(130.dp)
                    .clip(CircleShape)
                    .background(GramophoneTheme.extendedColors.logoDiscBackdrop)
                    .border(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.outlineVariant,
                        shape = CircleShape,
                    ),
            )
            Image(
                painter = painterResource(id = R.drawable.ic_launcher_foreground),
                contentDescription = logoDescription,
                contentScale = ContentScale.Fit,
                modifier = Modifier.requiredSize(261.dp),
            )
        }
    } else {
        // Matches design/Start Screen/screen.png crisp light mode circular vinyl mark.
        Box(
            modifier = modifier
                .size(192.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.55f))
                .testTag("start_logo_badge"),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                painter = painterResource(id = R.drawable.ic_launcher_foreground),
                contentDescription = logoDescription,
                contentScale = ContentScale.Fit,
                modifier = Modifier.requiredSize(261.dp),
            )
        }
    }
}

@Composable
private fun ThemeModePillSelector(
    selectedMode: ThemeMode,
    onSelectMode: (ThemeMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Surface(
            shape = PillShape,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            tonalElevation = 0.dp,
            modifier = Modifier.testTag("theme_mode_selector"),
        ) {
            Row(
                modifier = Modifier.padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ThemeModeOptionChip(
                    label = stringResource(R.string.theme_mode_light),
                    icon = Icons.Rounded.LightMode,
                    isSelected = selectedMode == ThemeMode.LIGHT,
                    testTag = "theme_mode_light",
                    onClick = { onSelectMode(ThemeMode.LIGHT) },
                    modifier = Modifier.weight(1f),
                )
                ThemeModeOptionChip(
                    label = stringResource(R.string.theme_mode_dark),
                    icon = Icons.Rounded.DarkMode,
                    isSelected = selectedMode == ThemeMode.DARK,
                    testTag = "theme_mode_dark",
                    onClick = { onSelectMode(ThemeMode.DARK) },
                    modifier = Modifier.weight(1f),
                )
                ThemeModeOptionChip(
                    label = stringResource(R.string.theme_mode_system),
                    icon = Icons.Rounded.BrightnessAuto,
                    isSelected = selectedMode == ThemeMode.SYSTEM,
                    testTag = "theme_mode_system",
                    onClick = { onSelectMode(ThemeMode.SYSTEM) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun ThemeModeOptionChip(
    label: String,
    icon: ImageVector,
    isSelected: Boolean,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val containerColor by animateColorAsState(
        targetValue = if (isSelected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            Color.Transparent
        },
        animationSpec = tween(durationMillis = 120),
        label = "theme_chip_container",
    )
    val contentColor by animateColorAsState(
        targetValue = if (isSelected) {
            MaterialTheme.colorScheme.onPrimaryContainer
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = tween(durationMillis = 120),
        label = "theme_chip_content",
    )
    val description = stringResource(R.string.theme_mode_switch_description, label)

    Box(
        modifier = modifier
            .height(48.dp)
            .clip(PillShape)
            .background(containerColor)
            .clickable(
                role = Role.RadioButton,
                onClick = onClick,
            )
            .semantics {
                selected = isSelected
                contentDescription = description
            }
            .testTag(testTag),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(horizontal = 8.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = contentColor,
                maxLines = 1,
            )
        }
    }
}

@Preview(showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun StartScreenLightPreview() {
    GramophoneTheme(themeMode = ThemeMode.LIGHT) {
        StartScreen(
            themeMode = ThemeMode.LIGHT,
            onThemeModeChange = {},
        )
    }
}

@Preview(showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun StartScreenDarkPreview() {
    GramophoneTheme(themeMode = ThemeMode.DARK) {
        StartScreen(
            themeMode = ThemeMode.DARK,
            onThemeModeChange = {},
        )
    }
}
