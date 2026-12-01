package com.firmtrack.pro.ui.graphics

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.firmtrack.pro.data.AppDestination
import com.firmtrack.pro.ui.theme.EmeraldBright
import com.firmtrack.pro.ui.theme.EmeraldPrimary
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Interactive card with physical spring compression & elevation feedback on press.
 */
@Composable
fun SpringBouncyCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    shape: RoundedCornerShape = RoundedCornerShape(22.dp),
    containerColor: Color = MaterialTheme.colorScheme.surface,
    border: BorderStroke? = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
    elevation: Dp = 2.dp,
    content: @Composable () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.972f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "card_spring_scale"
    )

    Surface(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        shape = shape,
        color = containerColor,
        border = border,
        shadowElevation = elevation
    ) {
        content()
    }
}

/**
 * Staggered entrance animation wrapper for smooth cascading list reveals.
 */
@Composable
fun StaggeredSlideIn(
    index: Int,
    content: @Composable () -> Unit
) {
    val progress = remember(index) { Animatable(0f) }
    LaunchedEffect(index) {
        kotlinx.coroutines.delay((index * 45L).coerceAtMost(280L))
        progress.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioLowBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        )
    }

    Box(
        modifier = Modifier.graphicsLayer {
            alpha = progress.value.coerceIn(0f, 1f)
            translationY = (1f - progress.value) * 34f
        }
    ) {
        content()
    }
}

/**
 * Floating Glassmorphic Pill Navigation Dock.
 * Tap center Radar orb -> Instant FOTA scan.
 * Long-press center Radar orb -> Opens Magnetic Radial Command Menu.
 */
@Composable
fun FloatingGlassNavigationDock(
    currentDestination: AppDestination,
    newUpdatesCount: Int,
    isScanning: Boolean,
    hapticsEnabled: Boolean,
    onSelect: (AppDestination) -> Unit,
    onQuickScan: () -> Unit,
    onOpenRadialMenu: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val isDark = MaterialTheme.colorScheme.background.red < 0.2f

    val dockSurface = if (isDark) Color(0xE611211E) else Color(0xEBFFFFFF)
    val dockBorder = if (isDark) Color(0x4534D399) else Color(0x5CA7E4D1)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(
                    elevation = 18.dp,
                    shape = RoundedCornerShape(32.dp),
                    ambientColor = EmeraldPrimary.copy(alpha = 0.22f),
                    spotColor = EmeraldPrimary.copy(alpha = 0.25f)
                ),
            shape = RoundedCornerShape(32.dp),
            color = dockSurface,
            border = BorderStroke(1.2.dp, dockBorder)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 7.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                DockNavItem(
                    icon = Icons.Rounded.Home,
                    label = "Home",
                    selected = currentDestination == AppDestination.HOME,
                    badgeCount = newUpdatesCount,
                    onClick = {
                        if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelect(AppDestination.HOME)
                    }
                )
                DockNavItem(
                    icon = Icons.Rounded.Devices,
                    label = "Devices",
                    selected = currentDestination == AppDestination.DEVICES,
                    badgeCount = 0,
                    onClick = {
                        if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelect(AppDestination.DEVICES)
                    }
                )

                // Center Glowing Radar Quick-Scan Orb (Tap = Scan, Long-Press = Radial Menu)
                val scanScale by animateFloatAsState(
                    targetValue = if (isScanning) 1.1f else 1f,
                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                    label = "orb_scale"
                )
                Box(
                    modifier = Modifier
                        .size(50.dp)
                        .graphicsLayer {
                            scaleX = scanScale
                            scaleY = scanScale
                        }
                        .shadow(10.dp, CircleShape, spotColor = EmeraldBright)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                colors = listOf(EmeraldBright, EmeraldPrimary)
                            )
                        )
                        .combinedClickable(
                            onClick = {
                                if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onQuickScan()
                            },
                            onLongClick = {
                                if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onOpenRadialMenu()
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Radar,
                        contentDescription = "Quick Scan or Hold for Radial Menu",
                        tint = Color.White,
                        modifier = Modifier.size(25.dp)
                    )
                }

                DockNavItem(
                    icon = Icons.Rounded.History,
                    label = "History",
                    selected = currentDestination == AppDestination.HISTORY,
                    badgeCount = 0,
                    onClick = {
                        if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelect(AppDestination.HISTORY)
                    }
                )
                DockNavItem(
                    icon = Icons.Rounded.Settings,
                    label = "Settings",
                    selected = currentDestination == AppDestination.SETTINGS,
                    badgeCount = 0,
                    onClick = {
                        if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelect(AppDestination.SETTINGS)
                    }
                )
            }
        }
    }
}

@Composable
private fun DockNavItem(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    badgeCount: Int,
    onClick: () -> Unit
) {
    val bgColor by animateColorAsState(
        targetValue = if (selected) EmeraldPrimary.copy(alpha = 0.14f) else Color.Transparent,
        animationSpec = tween(220),
        label = "dock_bg"
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) EmeraldPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = tween(220),
        label = "dock_fg"
    )
    val horizontalPad by animateDpAsState(
        targetValue = if (selected) 12.dp else 8.dp,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "dock_pad"
    )

    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(22.dp))
            .background(bgColor)
            .clickable(onClick = onClick)
            .padding(horizontal = horizontalPad, vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = contentColor,
                    modifier = Modifier.size(22.dp)
                )
                if (badgeCount > 0) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(EmeraldBright)
                    )
                }
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                color = contentColor,
                fontSize = 10.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            )
        }
    }
}

/**
 * Particle energy burst overlay triggered whenever a New OTA or Major One UI update is captured.
 */
@Composable
fun OtaCelebrationParticles(
    triggerKey: Int,
    modifier: Modifier = Modifier
) {
    if (triggerKey <= 0) return

    val progress = remember(triggerKey) { Animatable(0f) }
    val particles = remember(triggerKey) {
        val rng = Random(triggerKey * 919)
        List(38) {
            Triple(
                rng.nextFloat() * 6.2831f,
                160f + rng.nextFloat() * 440f,
                listOf(
                    Color(0xFF10B981),
                    Color(0xFF0B8F74),
                    Color(0xFFF5B841),
                    Color(0xFF34D399),
                    Color(0xFF38BDF8)
                )[rng.nextInt(5)]
            )
        }
    }

    LaunchedEffect(triggerKey) {
        progress.snapTo(0f)
        progress.animateTo(1f, animationSpec = tween(durationMillis = 1250))
    }

    if (progress.value < 1f) {
        Canvas(modifier = modifier.fillMaxSize()) {
            val origin = Offset(size.width / 2f, size.height * 0.28f)
            val t = progress.value
            val alpha = (1f - t).coerceIn(0f, 1f)
            particles.forEachIndexed { idx, (angle, speed, color) ->
                val dist = speed * (1f - (1f - t) * (1f - t))
                val x = origin.x + cos(angle) * dist
                val y = origin.y + sin(angle) * dist + t * t * 180f
                val r = (7f - t * 4f).coerceAtLeast(2f) + (idx % 3)
                drawCircle(
                    color = color.copy(alpha = alpha),
                    radius = r,
                    center = Offset(x, y)
                )
            }
        }
    }
}
