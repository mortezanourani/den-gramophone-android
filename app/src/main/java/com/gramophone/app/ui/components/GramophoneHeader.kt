package com.gramophone.app.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.gramophone.app.R

enum class HeaderLeading {
    HOME_LOGO,
    BACK,
    DISMISS_DOWN,
}

@Composable
fun GramophoneHeader(
    title: String,
    modifier: Modifier = Modifier,
    leading: HeaderLeading = HeaderLeading.BACK,
    subtitle: String? = null,
    subtitlePrefixLink: String? = null,
    onSubtitleLinkClick: (() -> Unit)? = null,
    showSettingsAction: Boolean = true,
    onLeadingClick: (() -> Unit)? = null,
    onSettingsClick: (() -> Unit)? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        when (leading) {
            HeaderLeading.HOME_LOGO -> {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("header_logo"),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_launcher_foreground),
                        contentDescription = stringResource(R.string.start_logo_content_description),
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(56.dp),
                    )
                }
            }
            HeaderLeading.BACK -> {
                IconButton(
                    onClick = { onLeadingClick?.invoke() },
                    modifier = Modifier.testTag("header_back_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }
            HeaderLeading.DISMISS_DOWN -> {
                IconButton(
                    onClick = { onLeadingClick?.invoke() },
                    modifier = Modifier.testTag("header_dismiss_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = stringResource(R.string.cd_dismiss_now_playing),
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(26.dp),
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 4.dp),
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.testTag("header_title"),
            )

            if (!subtitlePrefixLink.isNullOrBlank() || !subtitle.isNullOrBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    if (!subtitlePrefixLink.isNullOrBlank()) {
                        Text(
                            text = subtitlePrefixLink,
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .clickable(
                                    enabled = onSubtitleLinkClick != null,
                                    role = Role.Button,
                                    onClick = { onSubtitleLinkClick?.invoke() },
                                )
                                .padding(vertical = 2.dp)
                                .testTag("header_artist_link"),
                        )
                    }
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = if (!subtitlePrefixLink.isNullOrBlank()) "• $subtitle" else subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        if (showSettingsAction) {
            IconButton(
                onClick = { onSettingsClick?.invoke() },
                modifier = Modifier.testTag("header_settings_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Settings,
                    contentDescription = stringResource(R.string.cd_settings),
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(24.dp),
                )
            }
        } else {
            Spacer(modifier = Modifier.width(48.dp))
        }
    }
}
