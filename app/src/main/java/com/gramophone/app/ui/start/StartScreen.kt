package com.gramophone.app.ui.start

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.gramophone.app.R
import com.gramophone.app.ui.theme.GramophoneTheme
import com.gramophone.app.ui.theme.PillShape

@Composable
fun StartScreen(
    onOpenHome: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = GramophoneTheme.extendedColors.isDark

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.surface,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    role = Role.Button,
                    onClick = onOpenHome,
                )
                .padding(horizontal = 16.dp, vertical = 32.dp)
                .testTag("start_screen"),
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 448.dp)
                    .fillMaxWidth()
                    .align(Alignment.Center)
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

            FilledTonalButton(
                onClick = onOpenHome,
                shape = PillShape,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .height(48.dp)
                    .testTag("start_open_home_button"),
            ) {
                Text(
                    text = stringResource(R.string.start_open_home),
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(horizontal = 12.dp),
                )
            }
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
