package com.firmtrack.pro.ui.graphics

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.firmtrack.pro.data.DeviceCategory

/**
 * Custom 2.5D procedural hardware renderer for Samsung devices:
 * Phone (S Ultra quad-camera), Foldable (Z Fold dual panel), Buds Pro, Watch, Tablet.
 * Features animated specular metallic sheen across the chassis.
 */
@Composable
fun DeviceHardwareIcon(
    category: DeviceCategory,
    highlighted: Boolean = false,
    size: Dp = 50.dp,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "sheen")
    val sheenProgress by transition.animateFloat(
        initialValue = -0.5f,
        targetValue = 1.6f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (highlighted) 2600 else 5200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sheen_pos"
    )

    val bodyTop = if (highlighted) Color(0xFFD5E6F6) else Color(0xFFDCE4EE)
    val bodyBottom = if (highlighted) Color(0xFFBACFE8) else Color(0xFFC7D3E3)
    val frameStroke = if (highlighted) Color(0xFF7EA2C7) else Color(0xFF9EB0C4)
    val lensDark = Color(0xFF2F3E4E)

    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height

        val chassisBrush = Brush.linearGradient(
            colors = listOf(bodyTop, Color(0xFFF3F8FD), bodyBottom),
            start = Offset(w * sheenProgress, 0f),
            end = Offset(w * (sheenProgress - 0.5f), h)
        )

        when (category) {
            DeviceCategory.PHONE -> {
                val phoneW = w * 0.56f
                val phoneH = h * 0.88f
                val left = (w - phoneW) / 2f
                val top = (h - phoneH) / 2f
                val r = w * 0.11f

                drawRoundRect(
                    brush = chassisBrush,
                    topLeft = Offset(left, top),
                    size = Size(phoneW, phoneH),
                    cornerRadius = CornerRadius(r, r)
                )
                drawRoundRect(
                    color = frameStroke,
                    topLeft = Offset(left, top),
                    size = Size(phoneW, phoneH),
                    cornerRadius = CornerRadius(r, r),
                    style = Stroke(width = w * 0.03f)
                )

                // Triple vertical camera lenses + laser AF dot (Galaxy S Ultra style)
                val camX = left + phoneW * 0.28f
                val camR = w * 0.048f
                for (i in 0..2) {
                    val cy = top + phoneH * (0.20f + i * 0.16f)
                    drawCircle(color = lensDark, radius = camR, center = Offset(camX, cy))
                    drawCircle(color = Color(0xFF6082A3), radius = camR * 0.42f, center = Offset(camX - 0.5f, cy - 0.5f))
                }
                // Laser sensor & flash
                drawCircle(color = Color(0xFF56687A), radius = camR * 0.58f, center = Offset(camX + phoneW * 0.28f, top + phoneH * 0.28f))
                drawCircle(color = Color(0xFFE7C98A), radius = camR * 0.45f, center = Offset(camX + phoneW * 0.28f, top + phoneH * 0.44f))
            }

            DeviceCategory.FOLDABLE -> {
                val foldW = w * 0.84f
                val foldH = h * 0.72f
                val left = (w - foldW) / 2f
                val top = (h - foldH) / 2f
                val r = w * 0.09f

                drawRoundRect(
                    brush = chassisBrush,
                    topLeft = Offset(left, top),
                    size = Size(foldW, foldH),
                    cornerRadius = CornerRadius(r, r)
                )
                drawRoundRect(
                    color = frameStroke,
                    topLeft = Offset(left, top),
                    size = Size(foldW, foldH),
                    cornerRadius = CornerRadius(r, r),
                    style = Stroke(width = w * 0.03f)
                )
                // Center hinge seam
                drawLine(
                    color = frameStroke.copy(alpha = 0.85f),
                    start = Offset(w / 2f, top + 2f),
                    end = Offset(w / 2f, top + foldH - 2f),
                    strokeWidth = w * 0.04f
                )
                // Camera pill on left rear wing
                val camX = left + foldW * 0.18f
                val camR = w * 0.042f
                for (i in 0..2) {
                    drawCircle(
                        color = lensDark,
                        radius = camR,
                        center = Offset(camX, top + foldH * (0.24f + i * 0.20f))
                    )
                }
            }

            DeviceCategory.BUDS -> {
                // Charging case top rounded body
                val caseW = w * 0.74f
                val caseH = h * 0.40f
                val left = (w - caseW) / 2f
                val top = h * 0.14f
                drawRoundRect(
                    brush = chassisBrush,
                    topLeft = Offset(left, top),
                    size = Size(caseW, caseH),
                    cornerRadius = CornerRadius(w * 0.18f, w * 0.18f)
                )
                drawRoundRect(
                    color = frameStroke,
                    topLeft = Offset(left, top),
                    size = Size(caseW, caseH),
                    cornerRadius = CornerRadius(w * 0.18f, w * 0.18f),
                    style = Stroke(width = w * 0.025f)
                )
                // Two blade-stem earbuds below (Buds 3/4 Pro silhouette)
                val budY = h * 0.68f
                drawCircle(brush = chassisBrush, radius = w * 0.11f, center = Offset(w * 0.34f, budY))
                drawCircle(brush = chassisBrush, radius = w * 0.11f, center = Offset(w * 0.66f, budY))
                drawRoundRect(
                    color = frameStroke,
                    topLeft = Offset(w * 0.32f, budY),
                    size = Size(w * 0.07f, h * 0.22f),
                    cornerRadius = CornerRadius(4f, 4f)
                )
                drawRoundRect(
                    color = frameStroke,
                    topLeft = Offset(w * 0.61f, budY),
                    size = Size(w * 0.07f, h * 0.22f),
                    cornerRadius = CornerRadius(4f, 4f)
                )
            }

            DeviceCategory.WATCH -> {
                // Top and bottom strap
                val strapW = w * 0.28f
                drawRoundRect(
                    color = Color(0xFFC9D5E3),
                    topLeft = Offset((w - strapW) / 2f, h * 0.06f),
                    size = Size(strapW, h * 0.88f),
                    cornerRadius = CornerRadius(w * 0.08f, w * 0.08f)
                )
                // Watch bezel
                val bezelR = w * 0.30f
                val center = Offset(w / 2f, h / 2f)
                drawCircle(brush = chassisBrush, radius = bezelR, center = center)
                drawCircle(color = frameStroke, radius = bezelR, center = center, style = Stroke(width = w * 0.04f))
                // Dial interior
                drawCircle(color = Color(0xFFF6FAFD), radius = bezelR * 0.74f, center = center)
                // Clock hands
                drawLine(
                    color = lensDark,
                    start = center,
                    end = Offset(center.x, center.y - bezelR * 0.48f),
                    strokeWidth = w * 0.045f
                )
                drawLine(
                    color = Color(0xFF0B8F74),
                    start = center,
                    end = Offset(center.x + bezelR * 0.36f, center.y + bezelR * 0.1f),
                    strokeWidth = w * 0.04f
                )
            }

            DeviceCategory.TABLET -> {
                val tabW = w * 0.86f
                val tabH = h * 0.66f
                val left = (w - tabW) / 2f
                val top = (h - tabH) / 2f
                val r = w * 0.09f
                drawRoundRect(
                    brush = chassisBrush,
                    topLeft = Offset(left, top),
                    size = Size(tabW, tabH),
                    cornerRadius = CornerRadius(r, r)
                )
                drawRoundRect(
                    color = frameStroke,
                    topLeft = Offset(left, top),
                    size = Size(tabW, tabH),
                    cornerRadius = CornerRadius(r, r),
                    style = Stroke(width = w * 0.03f)
                )
                // S-Pen magnetic strip & dual camera
                drawCircle(color = lensDark, radius = w * 0.045f, center = Offset(left + tabW * 0.16f, top + tabH * 0.25f))
                drawCircle(color = lensDark, radius = w * 0.045f, center = Offset(left + tabW * 0.16f, top + tabH * 0.45f))
            }
        }
    }
}
