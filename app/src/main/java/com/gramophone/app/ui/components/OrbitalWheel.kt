package com.gramophone.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import coil.compose.AsyncImage
import com.gramophone.app.ui.theme.GramophoneTheme
import com.gramophone.app.ui.theme.PillShape
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private val WHEEL_RADIUS: Dp = 460.dp
private const val STEP_DEG = 15.4
private val BASE_X: Dp = 24.dp
private val INACTIVE_BADGE_SIZE: Dp = 74.dp
private val ACTIVE_BADGE_SIZE: Dp = 84.dp
private val PILL_HEIGHT: Dp = 68.dp
private const val MAX_VISIBLE_SIDE = 3 // Up to 7 pills: -3, -2, -1, 0, +1, +2, +3
private const val DRAG_PX_PER_ITEM = 96f

sealed interface OrbitalBadge {
    data class Artwork(
        val uri: String?,
        val fallbackIcon: ImageVector = Icons.Rounded.MusicNote,
    ) : OrbitalBadge

    data class IconBadge(
        val icon: ImageVector,
        val tintActive: Boolean = true,
    ) : OrbitalBadge

    data class NumberBadge(
        val label: String,
    ) : OrbitalBadge
}

@Immutable
data class OrbitalAction(
    val icon: ImageVector,
    val contentDescription: String,
    val testTag: String,
    val isPrimary: Boolean = false,
    val isDestructive: Boolean = false,
    val onClick: () -> Unit,
)

@Immutable
data class OrbitalWheelItem(
    val key: String,
    val title: String,
    val subtitle: String,
    val badge: OrbitalBadge,
    val subtitleIsMono: Boolean = false,
    val subtitlePrefix: String? = null,
    val subtitlePrefixColor: Color? = null,
    val activeAccent: Boolean = false,
    val action: OrbitalAction? = null,
    val actionMenuContent: (@Composable (expanded: Boolean, onDismiss: () -> Unit) -> Unit)? = null,
    val customTrailingContent: (@Composable () -> Unit)? = null,
    val activePillContentOverride: (@Composable () -> Unit)? = null,
    val activePillBottomOverlay: (@Composable () -> Unit)? = null,
)

/**
 * Reusable orbital curved-arc wheel matching the Gramophone prototypes.
 *
 * Rules enforced:
 * - Accepts a dynamic list of ANY size (0..N items).
 * - Infinite circular rotation in both directions for lists of 2 or more items:
 *   last items appear seamlessly before the first item, and scrolling never stops at either end.
 * - Displays at most 7 distinct pills visible along the arc (-3..+3 around center) at rest.
 * - Fewer than 7 items keep the exact same arc spacing/angle with NO placeholders or duplicates at rest.
 */
@Composable
fun OrbitalWheel(
    items: List<OrbitalWheelItem>,
    onActiveItemClick: (item: OrbitalWheelItem, index: Int) -> Unit,
    modifier: Modifier = Modifier,
    initialIndex: Int = (items.size / 2).coerceIn(0, (items.size - 1).coerceAtLeast(0)),
    focusedIndexOverride: Int? = null,
    onFocusedIndexChanged: ((Int) -> Unit)? = null,
    emptyContent: @Composable (() -> Unit)? = null,
) {
    if (items.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .testTag("orbital_wheel_empty"),
            contentAlignment = Alignment.Center,
        ) {
            emptyContent?.invoke()
        }
        return
    }

    val count = items.size
    val lastIndex = items.lastIndex
    val isInfinite = count >= 2
    val clampedInitial = initialIndex.coerceIn(0, lastIndex).toFloat()
    val scrollOffset = remember { Animatable(clampedInitial) }
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    val animateToVirtual: (Int) -> Unit = { targetVirtual ->
        val wrappedIndex = positiveMod(targetVirtual, count)
        scope.launch {
            scrollOffset.animateTo(
                targetValue = targetVirtual.toFloat(),
                animationSpec = spring(
                    dampingRatio = 0.82f,
                    stiffness = Spring.StiffnessMedium,
                ),
            )
            // Keep virtual float offset bounded near 0 after long infinite spinning for float precision
            if (isInfinite && abs(targetVirtual) > count * 100) {
                scrollOffset.snapTo(wrappedIndex.toFloat())
            }
            onFocusedIndexChanged?.invoke(wrappedIndex)
        }
    }

    // Keep single-item wheels centered and re-emit wrapped focused index when list size changes
    LaunchedEffect(count) {
        if (!isInfinite && scrollOffset.value != 0f) {
            scrollOffset.snapTo(0f)
        }
        onFocusedIndexChanged?.invoke(positiveMod(scrollOffset.value.roundToInt(), count))
    }

    // Smoothly focus using the shortest circular path when caller requests a specific index
    LaunchedEffect(focusedIndexOverride, count) {
        if (focusedIndexOverride != null) {
            val targetReal = positiveMod(focusedIndexOverride, count)
            if (!isInfinite) {
                if (abs(scrollOffset.value) > 0.01f) {
                    scrollOffset.animateTo(
                        targetValue = 0f,
                        animationSpec = spring(
                            dampingRatio = 0.85f,
                            stiffness = Spring.StiffnessMediumLow,
                        ),
                    )
                }
            } else {
                val currentVirtual = scrollOffset.value.roundToInt()
                val delta = shortestCircularDelta(currentVirtual, targetReal, count)
                val targetVirtual = (currentVirtual + delta).toFloat()
                if (abs(scrollOffset.value - targetVirtual) > 0.01f) {
                    scrollOffset.animateTo(
                        targetValue = targetVirtual,
                        animationSpec = spring(
                            dampingRatio = 0.85f,
                            stiffness = Spring.StiffnessMediumLow,
                        ),
                    )
                    if (abs(targetVirtual) > count * 100) {
                        scrollOffset.snapTo(targetReal.toFloat())
                    }
                }
            }
        }
    }

    val virtualCenter by remember {
        derivedStateOf { scrollOffset.value.roundToInt() }
    }
    val centeredIndex by remember(count) {
        derivedStateOf { positiveMod(virtualCenter, count) }
    }

    val radiusPx = with(density) { WHEEL_RADIUS.toPx() }
    val baseXPx = with(density) { BASE_X.toPx() }
    val dragScalePx = with(density) { 96.dp.toPx() }.coerceAtLeast(DRAG_PX_PER_ITEM)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .clipToBounds()
            .testTag("orbital_wheel")
            .pointerInput(count, dragScalePx) {
                val velocityTracker = VelocityTracker()
                detectVerticalDragGestures(
                    onDragStart = {
                        velocityTracker.resetTracking()
                        scope.launch { scrollOffset.stop() }
                    },
                    onVerticalDrag = { change, dragAmount ->
                        change.consume()
                        velocityTracker.addPosition(change.uptimeMillis, change.position)
                        val deltaItems = -dragAmount / dragScalePx
                        val next = if (isInfinite) {
                            scrollOffset.value + deltaItems
                        } else {
                            (scrollOffset.value + deltaItems).coerceIn(-0.18f, 0.18f)
                        }
                        scope.launch { scrollOffset.snapTo(next) }
                    },
                    onDragEnd = {
                        if (!isInfinite) {
                            animateToVirtual(0)
                            return@detectVerticalDragGestures
                        }
                        val velocityY = velocityTracker.calculateVelocity().y
                        val momentumItems = (-velocityY / 1600f).coerceIn(-3.5f, 3.5f)
                        val targetVirtual = (scrollOffset.value + momentumItems).roundToInt()
                        animateToVirtual(targetVirtual)
                    },
                    onDragCancel = {
                        val targetVirtual = if (isInfinite) scrollOffset.value.roundToInt() else 0
                        animateToVirtual(targetVirtual)
                    },
                )
            },
    ) {
        val stageHeightPx = with(density) { maxHeight.toPx() }
        val centerYPx = stageHeightPx / 2f
        val activeItem = items.getOrNull(centeredIndex)
        val frac = scrollOffset.value - virtualCenter
        val activePillOpacity = (1f - abs(frac) * 1.85f).coerceIn(0f, 1f)
        val activePillDyPx = with(density) { (-frac * 26f).dp.toPx() }

        // Determine resting distinct window: up to 7 items, no duplicates at rest for N < 7
        val visibleCount = count.coerceAtMost(MAX_VISIBLE_SIDE * 2 + 1)
        val minRestOffset = -((visibleCount - 1) / 2)
        val maxRestOffset = minRestOffset + visibleCount - 1
        val loopStart = if (isInfinite) virtualCenter + minRestOffset - 1 else 0
        val loopEnd = if (isInfinite) virtualCenter + maxRestOffset + 1 else 0

        for (virtualIndex in loopStart..loopEnd) {
            val realIndex = positiveMod(virtualIndex, count)
            val item = items[realIndex]
            val slot = virtualIndex - scrollOffset.value
            val absSlot = abs(slot)
            if (isInfinite && (slot < minRestOffset - 1f || slot > maxRestOffset + 1f)) continue

            val rad = Math.toRadians(slot * STEP_DEG)
            val xPx = baseXPx + radiusPx * (1.0 - cos(rad)).toFloat()
            val yPx = centerYPx + radiusPx * sin(rad).toFloat()
            // Positive tilt (clockwise) above center, negative tilt (CCW) below center
            val rotationDeg = -(slot * STEP_DEG).toFloat()

            val wrapFade = if (!isInfinite) {
                1f
            } else when {
                slot < minRestOffset -> (slot - (minRestOffset - 1f)).coerceIn(0f, 1f)
                slot > maxRestOffset -> ((maxRestOffset + 1f) - slot).coerceIn(0f, 1f)
                else -> 1f
            }
            val baseOpacity = opacityForSlot(slot) * wrapFade
            // Smoothly fade the centered ghost out while the elevated active pill is visible
            val nearCenterFactor = if (virtualIndex == virtualCenter) {
                (abs(frac) * 2.2f).coerceIn(0f, 1f)
            } else {
                1f
            }
            val itemOpacity = (baseOpacity * nearCenterFactor).coerceIn(0f, 1f)

            if (itemOpacity > 0.01f) {
                key(virtualIndex) {
                    OrbitalInactiveRow(
                        item = item,
                        opacity = itemOpacity,
                        centerX = xPx,
                        centerY = yPx,
                        rotationDeg = rotationDeg,
                        onClick = {
                            if (isInfinite) {
                                animateToVirtual(virtualIndex)
                            }
                        },
                        modifier = Modifier.zIndex(10f - absSlot),
                    )
                }
            }
        }

        // Elevated Active Pill anchored at slot 0°
        if (activeItem != null && activePillOpacity > 0.01f) {
            OrbitalActivePill(
                item = activeItem,
                opacity = activePillOpacity,
                offsetY = activePillDyPx,
                onClick = { onActiveItemClick(activeItem, centeredIndex) },
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .zIndex(30f),
            )

            // Optional anchored dropdown directly beneath the active pill (used for Home inline search)
            if (activeItem.activePillBottomOverlay != null) {
                val halfActivePillPx = with(density) { (PILL_HEIGHT / 2f).toPx() }
                val dropdownGapPx = with(density) { 8.dp.toPx() }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopStart)
                        .padding(start = BASE_X + 48.dp, end = 16.dp)
                        .offset {
                            IntOffset(
                                x = 0,
                                y = (centerYPx + halfActivePillPx + dropdownGapPx + activePillDyPx).roundToInt(),
                            )
                        }
                        .graphicsLayer { alpha = activePillOpacity }
                        .zIndex(40f),
                ) {
                    activeItem.activePillBottomOverlay.invoke()
                }
            }
        }
    }
}

private fun positiveMod(value: Int, size: Int): Int {
    if (size <= 0) return 0
    return ((value % size) + size) % size
}

private fun shortestCircularDelta(fromVirtual: Int, targetIndex: Int, size: Int): Int {
    if (size <= 1) return 0
    val fromMod = positiveMod(fromVirtual, size)
    var diff = targetIndex - fromMod
    if (diff > size / 2) diff -= size
    else if (diff < -size / 2) diff += size
    return diff
}

private fun opacityForSlot(slot: Float): Float {
    val absS = abs(slot)
    return when {
        absS <= 1f -> 1f - 0.15f * absS
        absS <= 2f -> 0.85f - 0.25f * (absS - 1f)
        absS <= 3f -> 0.60f - 0.27f * (absS - 2f)
        absS <= 4f -> (0.33f * (4f - absS)).coerceAtLeast(0f)
        else -> 0f
    }
}

@Composable
private fun OrbitalInactiveRow(
    item: OrbitalWheelItem,
    opacity: Float,
    centerX: Float,
    centerY: Float,
    rotationDeg: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val badgeSizePx = with(density) { INACTIVE_BADGE_SIZE.toPx() }
    val halfBadgePx = badgeSizePx / 2f

    Row(
        modifier = modifier
            .offset {
                IntOffset(
                    x = centerX.roundToInt(),
                    y = (centerY - halfBadgePx).roundToInt(),
                )
            }
            .graphicsLayer {
                alpha = opacity
                rotationZ = rotationDeg
                transformOrigin = TransformOrigin(
                    pivotFractionX = (halfBadgePx / size.width.coerceAtLeast(1f)),
                    pivotFractionY = 0.5f,
                )
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics {
                contentDescription = "${item.title}, ${item.subtitle}"
            }
            .padding(end = 24.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        OrbitalBadgeCircle(
            badge = item.badge,
            isActive = false,
            activeAccent = false,
            size = INACTIVE_BADGE_SIZE,
        )

        Column(
            modifier = Modifier
                .widthIn(max = 220.dp)
                .padding(end = 12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = item.title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            OrbitalSubtitleText(
                subtitle = item.subtitle,
                isMono = item.subtitleIsMono,
                prefix = item.subtitlePrefix,
                prefixColor = item.subtitlePrefixColor,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun OrbitalActivePill(
    item: OrbitalWheelItem,
    opacity: Float,
    offsetY: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = GramophoneTheme.extendedColors.isDark
    val pillSolidColor = if (isDark) {
        MaterialTheme.colorScheme.surfaceContainer
    } else {
        MaterialTheme.colorScheme.surfaceContainerLowest
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = BASE_X, end = 16.dp)
            .offset { IntOffset(x = 0, y = offsetY.roundToInt()) }
            .graphicsLayer { alpha = opacity }
            .testTag("orbital_active_pill"),
        contentAlignment = Alignment.CenterStart,
    ) {
        // Gradient capsule backdrop anchored right of the badge edge so the circular badge overlaps it smoothly
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 18.dp)
                .height(PILL_HEIGHT)
                .shadow(
                    elevation = if (isDark) 8.dp else 10.dp,
                    shape = PillShape,
                    ambientColor = MaterialTheme.colorScheme.scrim.copy(alpha = if (isDark) 0.35f else 0.14f),
                    spotColor = MaterialTheme.colorScheme.scrim.copy(alpha = if (isDark) 0.40f else 0.16f),
                )
                .clip(PillShape)
                .background(
                    Brush.horizontalGradient(
                        0.0f to pillSolidColor.copy(alpha = 0f),
                        0.12f to pillSolidColor.copy(alpha = 0.45f),
                        0.45f to pillSolidColor.copy(alpha = 0.88f),
                        0.82f to pillSolidColor,
                        1.0f to pillSolidColor,
                    ),
                )
                .clickable(
                    role = Role.Button,
                    onClick = onClick,
                ),
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(ACTIVE_BADGE_SIZE)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    role = Role.Button,
                    onClick = onClick,
                ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OrbitalBadgeCircle(
                badge = item.badge,
                isActive = true,
                activeAccent = item.activeAccent,
                size = ACTIVE_BADGE_SIZE,
            )

            if (item.activePillContentOverride != null) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 14.dp, end = 14.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    item.activePillContentOverride.invoke()
                }
            } else {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(
                            start = 14.dp,
                            end = if (item.action != null || item.customTrailingContent != null) 4.dp else 18.dp,
                        ),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    OrbitalSubtitleText(
                        subtitle = item.subtitle,
                        isMono = item.subtitleIsMono,
                        prefix = item.subtitlePrefix,
                        prefixColor = item.subtitlePrefixColor,
                        maxLines = 1,
                    )
                }

                if (item.customTrailingContent != null) {
                    Box(
                        modifier = Modifier.padding(end = 12.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        item.customTrailingContent.invoke()
                    }
                } else {
                    item.action?.let { action ->
                        val hasMenu = item.actionMenuContent != null
                        val menuExpanded = remember(item.key) { androidx.compose.runtime.mutableStateOf(false) }

                        Box(modifier = Modifier.padding(end = 10.dp)) {
                            val containerColor = when {
                                action.isDestructive -> MaterialTheme.colorScheme.error
                                action.isPrimary -> MaterialTheme.colorScheme.primary
                                else -> MaterialTheme.colorScheme.surfaceContainerHigh
                            }
                            val iconTint = when {
                                action.isDestructive -> MaterialTheme.colorScheme.onError
                                action.isPrimary -> MaterialTheme.colorScheme.onPrimary
                                else -> MaterialTheme.colorScheme.onSurface
                            }

                            IconButton(
                                onClick = {
                                    if (hasMenu) {
                                        menuExpanded.value = true
                                    } else {
                                        action.onClick()
                                    }
                                },
                                modifier = Modifier.testTag(action.testTag),
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = containerColor,
                                    modifier = Modifier.size(40.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = action.icon,
                                            contentDescription = action.contentDescription,
                                            tint = iconTint,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                }
                            }

                            item.actionMenuContent?.invoke(menuExpanded.value) {
                                menuExpanded.value = false
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OrbitalBadgeCircle(
    badge: OrbitalBadge,
    isActive: Boolean,
    activeAccent: Boolean,
    size: Dp,
) {
    val ringColor = MaterialTheme.colorScheme.surfaceContainerLowest
    val isDark = GramophoneTheme.extendedColors.isDark

    val containerColor = when {
        isActive && (badge is OrbitalBadge.NumberBadge || (badge is OrbitalBadge.IconBadge && badge.tintActive) || activeAccent) -> {
            MaterialTheme.colorScheme.primary
        }
        isDark -> MaterialTheme.colorScheme.surfaceContainer
        else -> MaterialTheme.colorScheme.surfaceContainerLow
    }

    val contentColor = when {
        isActive && (badge is OrbitalBadge.NumberBadge || (badge is OrbitalBadge.IconBadge && badge.tintActive) || activeAccent) -> {
            MaterialTheme.colorScheme.onPrimary
        }
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    val borderStrokeColor = if (isActive && containerColor == MaterialTheme.colorScheme.primary) {
        MaterialTheme.colorScheme.surfaceContainerLowest
    } else {
        ringColor
    }

    Box(
        modifier = Modifier
            .size(size)
            .shadow(
                elevation = if (isActive) 12.dp else 6.dp,
                shape = CircleShape,
                ambientColor = MaterialTheme.colorScheme.scrim.copy(alpha = if (isDark) 0.40f else 0.16f),
                spotColor = if (isActive && containerColor == MaterialTheme.colorScheme.primary) {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.42f)
                } else {
                    MaterialTheme.colorScheme.scrim.copy(alpha = if (isDark) 0.40f else 0.16f)
                },
            )
            .clip(CircleShape)
            .background(containerColor)
            .border(width = 2.dp, color = borderStrokeColor, shape = CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        when (badge) {
            is OrbitalBadge.Artwork -> {
                if (!badge.uri.isNullOrBlank()) {
                    AsyncImage(
                        model = badge.uri,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Icon(
                        imageVector = badge.fallbackIcon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(if (isActive) 30.dp else 26.dp),
                    )
                }
            }
            is OrbitalBadge.IconBadge -> {
                Icon(
                    imageVector = badge.icon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(if (isActive) 32.dp else 28.dp),
                )
            }
            is OrbitalBadge.NumberBadge -> {
                Text(
                    text = badge.label,
                    style = GramophoneTheme.monoTypography.monoMedium.copy(
                        fontSize = if (isActive) {
                            MaterialTheme.typography.titleLarge.fontSize
                        } else {
                            MaterialTheme.typography.titleMedium.fontSize
                        },
                        fontWeight = FontWeight.Medium,
                    ),
                    color = contentColor,
                )
            }
        }
    }
}

@Composable
private fun OrbitalSubtitleText(
    subtitle: String,
    isMono: Boolean,
    prefix: String?,
    prefixColor: Color?,
    maxLines: Int,
) {
    val baseStyle = if (isMono) {
        GramophoneTheme.monoTypography.monoSmall
    } else {
        MaterialTheme.typography.bodySmall
    }
    if (!prefix.isNullOrBlank() && prefixColor != null) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = prefix,
                style = baseStyle.copy(fontWeight = FontWeight.Bold),
                color = prefixColor,
                maxLines = 1,
            )
            Text(
                text = subtitle,
                style = baseStyle,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = maxLines,
                overflow = TextOverflow.Ellipsis,
            )
        }
    } else {
        Text(
            text = subtitle,
            style = baseStyle,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
