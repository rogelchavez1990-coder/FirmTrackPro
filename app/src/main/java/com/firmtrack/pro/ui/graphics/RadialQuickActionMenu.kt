package com.firmtrack.pro.ui.graphics

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.firmtrack.pro.ui.theme.AmberMajorBorder
import com.firmtrack.pro.ui.theme.EmeraldBright
import com.firmtrack.pro.ui.theme.EmeraldDeep
import com.firmtrack.pro.ui.theme.EmeraldPrimary
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

data class RadialActionItem(
    val id: String,
    val label: String,
    val icon: ImageVector,
    val accent: Color
)

/**
 * Spring-animated arc radial menu deployed by long-pressing the central Radar Orb in the dock.
 */
@Composable
fun RadialQuickActionMenu(
    visible: Boolean,
    onDismiss: () -> Unit,
    onTurboScan: () -> Unit,
    onDetectThisPhone: () -> Unit,
    onOpenDiagnostics: () -> Unit,
    onSimulateMajorOta: () -> Unit
) {
    val actions = remember {
        listOf(
            RadialActionItem("scan", "Turbo Scan", Icons.Rounded.Radar, EmeraldBright),
            RadialActionItem("detect", "Add This Phone", Icons.Rounded.PhoneAndroid, Color(0xFF38BDF8)),
            RadialActionItem("diag", "Device Pulse", Icons.Rounded.Memory, Color(0xFFA78BFA)),
            RadialActionItem("sim", "Major One UI", Icons.Rounded.AutoAwesome, AmberMajorBorder)
        )
    }

    val expansion by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "radial_expansion"
    )

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = Modifier.fillMaxSize()
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xA6041612))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
                .navigationBarsPadding()
                .padding(bottom = 34.dp),
            contentAlignment = Alignment.BottomCenter
        ) {
            // Hint pill above arc
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 225.dp)
                    .graphicsLayer {
                        alpha = expansion.coerceIn(0f, 1f)
                        scaleX = 0.85f + 0.15f * expansion
                        scaleY = 0.85f + 0.15f * expansion
                    },
                shape = RoundedCornerShape(20.dp),
                color = EmeraldDeep.copy(alpha = 0.92f),
                border = BorderStroke(1.dp, EmeraldBright.copy(alpha = 0.45f))
            ) {
                Text(
                    text = "Quick Command Radial",
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp)
                )
            }

            // 4 orbiting action orbs arranged in a 150-degree fan above the Radar orb
            val startDeg = 165.0
            val endDeg = 15.0
            val radiusPx = 330f * expansion

            actions.forEachIndexed { idx, item ->
                val fraction = idx.toDouble() / (actions.size - 1).coerceAtLeast(1)
                val angleRad = (startDeg + (endDeg - startDeg) * fraction) * (PI / 180.0)
                val dx = (cos(angleRad) * radiusPx).roundToInt()
                val dy = (-sin(angleRad) * radiusPx).roundToInt() - 48

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .offset { IntOffset(dx, dy) }
                        .graphicsLayer {
                            scaleX = (0.3f + 0.7f * expansion).coerceAtLeast(0.01f)
                            scaleY = (0.3f + 0.7f * expansion).coerceAtLeast(0.01f)
                            alpha = expansion.coerceIn(0f, 1f)
                        }
                        .clickable {
                            onDismiss()
                            when (item.id) {
                                "scan" -> onTurboScan()
                                "detect" -> onDetectThisPhone()
                                "diag" -> onOpenDiagnostics()
                                "sim" -> onSimulateMajorOta()
                            }
                        }
                ) {
                    Surface(
                        modifier = Modifier
                            .size(58.dp)
                            .shadow(12.dp, CircleShape, spotColor = item.accent),
                        shape = CircleShape,
                        color = Color(0xFF0E231F),
                        border = BorderStroke(1.8.dp, item.accent)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = item.label,
                                tint = item.accent,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xCC071A16)
                    ) {
                        Text(
                            text = item.label,
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            // Center Close Orb aligned over the Radar button
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .shadow(12.dp, CircleShape, spotColor = EmeraldBright)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(EmeraldBright, EmeraldPrimary)))
                    .clickable(onClick = onDismiss),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Close radial menu",
                    tint = Color.White,
                    modifier = Modifier.size(26.dp)
                )
            }
        }
    }
}
