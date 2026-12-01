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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.firmtrack.pro.data.DeviceCategory
import com.firmtrack.pro.data.SamsungIconStyle
import com.firmtrack.pro.data.SamsungModelCatalog

/**
 * Official Samsung Galaxy Model Icon Pack Renderer.
 * Draws accurate, model-specific silhouettes (S Ultra 5-lens Titanium, A36/A56 pill island + Key Island,
 * A34/A54 floating chrome rings, F07/M dual-cam glossy back, Z Flip Flex Window, Z Fold, Watch Ultra orange crown,
 * Buds 3/4 Pro blade lights, Tab S Ultra S-Pen strip) with dynamic metallic sheen.
 */
@Composable
fun DeviceHardwareIcon(
    category: DeviceCategory,
    modelCode: String = "",
    iconStyle: SamsungIconStyle? = null,
    highlighted: Boolean = false,
    size: Dp = 54.dp,
    modifier: Modifier = Modifier
) {
    val resolvedStyle = iconStyle ?: SamsungModelCatalog.inferStyle(modelCode, category)
    val (colorTop, colorBottom, accent) = SamsungModelCatalog.colorsFor(modelCode, resolvedStyle)

    val transition = rememberInfiniteTransition(label = "icon_sheen")
    val sheen by transition.animateFloat(
        initialValue = -0.6f,
        targetValue = 1.7f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (highlighted) 2600 else 5600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sheen_pos"
    )

    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val chassisBrush = Brush.linearGradient(
            colors = listOf(colorTop, Color(0xFFF6FAFD), colorBottom),
            start = Offset(w * sheen, 0f),
            end = Offset(w * (sheen - 0.55f), h)
        )
        val borderCol = colorBottom.copy(alpha = 0.95f)
        val lensOuter = Color(0xFF1F2937)
        val lensGlass = Color(0xFF47698A)

        when (resolvedStyle) {
            SamsungIconStyle.S_ULTRA_TITANIUM -> {
                // Sharp squared Titanium corners + 3 big rings + 2 right-side sensors + S-Pen slot
                val pw = w * 0.58f
                val ph = h * 0.90f
                val l = (w - pw) / 2f
                val t = (h - ph) / 2f
                val cr = w * 0.055f

                drawRoundRect(chassisBrush, Offset(l, t), Size(pw, ph), CornerRadius(cr, cr))
                drawRoundRect(borderCol, Offset(l, t), Size(pw, ph), CornerRadius(cr, cr), style = Stroke(w * 0.032f))

                // 3 primary vertical titanium-ring lenses
                val cx = l + pw * 0.27f
                val r = w * 0.054f
                for (i in 0..2) {
                    val cy = t + ph * (0.17f + i * 0.165f)
                    drawCameraLens(Offset(cx, cy), r, lensOuter, lensGlass, ringColor = Color(0xFF94A3B8))
                }
                // Right-column Laser AF + LED flash + 3x Telephoto lens
                val rx = l + pw * 0.54f
                drawCameraLens(Offset(rx, t + ph * 0.17f), r * 0.68f, lensOuter, Color(0xFF7C2D12), Color(0xFF94A3B8))
                drawCircle(Color(0xFFFEF08A), radius = r * 0.42f, center = Offset(rx, t + ph * 0.30f))
                drawCameraLens(Offset(rx, t + ph * 0.43f), r * 0.72f, lensOuter, lensGlass, Color(0xFF94A3B8))
                // Subtle S-Pen bottom indicator
                drawLine(accent.copy(alpha = 0.7f), Offset(l + pw * 0.18f, t + ph - 3f), Offset(l + pw * 0.32f, t + ph - 3f), strokeWidth = 3f)
            }

            SamsungIconStyle.S_FLAGSHIP_FLOATING -> {
                val pw = w * 0.56f
                val ph = h * 0.88f
                val l = (w - pw) / 2f
                val t = (h - ph) / 2f
                val cr = w * 0.13f

                drawRoundRect(chassisBrush, Offset(l, t), Size(pw, ph), CornerRadius(cr, cr))
                drawRoundRect(borderCol, Offset(l, t), Size(pw, ph), CornerRadius(cr, cr), style = Stroke(w * 0.03f))

                val cx = l + pw * 0.28f
                val r = w * 0.048f
                for (i in 0..2) {
                    drawCameraLens(Offset(cx, t + ph * (0.19f + i * 0.155f)), r, lensOuter, lensGlass, Color(0xFFCBD5E1))
                }
                drawCircle(Color(0xFFFEF08A), radius = r * 0.4f, center = Offset(l + pw * 0.52f, t + ph * 0.27f))
            }

            SamsungIconStyle.A_SERIES_PILL_ISLAND -> {
                // 2025/2026 Galaxy A36 / A56 / A26 official glossy black vertical pill island + Key Island
                val pw = w * 0.56f
                val ph = h * 0.88f
                val l = (w - pw) / 2f
                val t = (h - ph) / 2f
                val cr = w * 0.12f

                // Key Island bump on right side rail
                drawRoundRect(
                    color = borderCol,
                    topLeft = Offset(l + pw - 2f, t + ph * 0.28f),
                    size = Size(w * 0.055f, ph * 0.26f),
                    cornerRadius = CornerRadius(4f, 4f)
                )

                drawRoundRect(chassisBrush, Offset(l, t), Size(pw, ph), CornerRadius(cr, cr))
                drawRoundRect(borderCol, Offset(l, t), Size(pw, ph), CornerRadius(cr, cr), style = Stroke(w * 0.03f))

                // Glossy black raised vertical camera pill island
                val pillW = pw * 0.30f
                val pillH = ph * 0.44f
                val pillL = l + pw * 0.12f
                val pillT = t + ph * 0.09f
                drawRoundRect(
                    color = Color(0xFF151C24),
                    topLeft = Offset(pillL, pillT),
                    size = Size(pillW, pillH),
                    cornerRadius = CornerRadius(pillW / 2f, pillW / 2f)
                )
                drawRoundRect(
                    color = Color(0xFF64748B),
                    topLeft = Offset(pillL, pillT),
                    size = Size(pillW, pillH),
                    cornerRadius = CornerRadius(pillW / 2f, pillW / 2f),
                    style = Stroke(w * 0.018f)
                )

                val cx = pillL + pillW / 2f
                val r = pillW * 0.33f
                for (i in 0..2) {
                    drawCameraLens(Offset(cx, pillT + pillH * (0.20f + i * 0.30f)), r, Color(0xFF0F172A), lensGlass, Color(0xFF94A3B8))
                }
                // Flash outside pill to the right
                drawCircle(Color(0xFFFEF08A), radius = r * 0.45f, center = Offset(pillL + pillW + pw * 0.14f, pillT + pillH * 0.32f))
            }

            SamsungIconStyle.A_SERIES_TRIPLE_RINGS -> {
                // Official Galaxy A34 / A54 / A35 / A55 clean separated chrome-rimmed lenses
                val pw = w * 0.56f
                val ph = h * 0.88f
                val l = (w - pw) / 2f
                val t = (h - ph) / 2f
                val cr = w * 0.13f

                drawRoundRect(chassisBrush, Offset(l, t), Size(pw, ph), CornerRadius(cr, cr))
                drawRoundRect(borderCol, Offset(l, t), Size(pw, ph), CornerRadius(cr, cr), style = Stroke(w * 0.03f))

                val cx = l + pw * 0.28f
                val r = w * 0.052f
                for (i in 0..2) {
                    drawCameraLens(Offset(cx, t + ph * (0.18f + i * 0.165f)), r, lensOuter, lensGlass, Color(0xFFE2E8F0))
                }
                drawCircle(Color(0xFFFDE68A), radius = r * 0.42f, center = Offset(l + pw * 0.54f, t + ph * 0.26f))
                // Subtle SAMSUNG back horizontal accent bar
                drawLine(borderCol.copy(alpha = 0.5f), Offset(l + pw * 0.32f, t + ph * 0.78f), Offset(l + pw * 0.68f, t + ph * 0.78f), strokeWidth = 2.2f)
            }

            SamsungIconStyle.F_M_SERIES_DUAL_CAM -> {
                // Official Galaxy F07 / F / M Series: sleek glossy back + dual prominent vertical cameras
                val pw = w * 0.56f
                val ph = h * 0.88f
                val l = (w - pw) / 2f
                val t = (h - ph) / 2f
                val cr = w * 0.12f

                drawRoundRect(chassisBrush, Offset(l, t), Size(pw, ph), CornerRadius(cr, cr))
                drawRoundRect(borderCol, Offset(l, t), Size(pw, ph), CornerRadius(cr, cr), style = Stroke(w * 0.03f))

                // Subtle diagonal F-series shimmer stripe
                drawLine(
                    color = accent.copy(alpha = 0.22f),
                    start = Offset(l + pw * 0.15f, t + ph * 0.90f),
                    end = Offset(l + pw * 0.92f, t + ph * 0.35f),
                    strokeWidth = w * 0.09f
                )

                val cx = l + pw * 0.29f
                val r = w * 0.056f
                drawCameraLens(Offset(cx, t + ph * 0.20f), r, lensOuter, lensGlass, Color(0xFFE2E8F0))
                drawCameraLens(Offset(cx, t + ph * 0.39f), r, lensOuter, lensGlass, Color(0xFFE2E8F0))
                drawCircle(Color(0xFFFEF08A), radius = r * 0.42f, center = Offset(l + pw * 0.56f, t + ph * 0.29f))
            }

            SamsungIconStyle.Z_FOLD_UNFOLDED -> {
                val fw = w * 0.86f
                val fh = h * 0.74f
                val l = (w - fw) / 2f
                val t = (h - fh) / 2f
                val cr = w * 0.08f

                drawRoundRect(chassisBrush, Offset(l, t), Size(fw, fh), CornerRadius(cr, cr))
                drawRoundRect(borderCol, Offset(l, t), Size(fw, fh), CornerRadius(cr, cr), style = Stroke(w * 0.03f))

                // Armored aluminum center hinge
                drawRoundRect(
                    color = borderCol,
                    topLeft = Offset(w / 2f - w * 0.035f, t),
                    size = Size(w * 0.07f, fh),
                    cornerRadius = CornerRadius(3f, 3f)
                )

                // Dark raised vertical camera pill on left wing
                val pillW = fw * 0.16f
                val pillH = fh * 0.52f
                val pillL = l + fw * 0.09f
                val pillT = t + fh * 0.11f
                drawRoundRect(Color(0xFF151C24), Offset(pillL, pillT), Size(pillW, pillH), CornerRadius(pillW / 2f, pillW / 2f))
                for (i in 0..2) {
                    drawCameraLens(Offset(pillL + pillW / 2f, pillT + pillH * (0.20f + i * 0.30f)), pillW * 0.30f, Color(0xFF0F172A), lensGlass, Color(0xFF94A3B8))
                }
            }

            SamsungIconStyle.Z_FLIP_FLEX_WINDOW -> {
                // Folded Z Flip square clamshell with iconic folder-shaped black Flex Window + dual horizontal lenses
                val cw = w * 0.74f
                val ch = h * 0.74f
                val l = (w - cw) / 2f
                val t = (h - ch) / 2f
                val cr = w * 0.14f

                drawRoundRect(chassisBrush, Offset(l, t), Size(cw, ch), CornerRadius(cr, cr))
                drawRoundRect(borderCol, Offset(l, t), Size(cw, ch), CornerRadius(cr, cr), style = Stroke(w * 0.032f))

                // Folder-shaped Flex Window cover display
                val fwPath = Path().apply {
                    val fl = l + cw * 0.10f
                    val ft = t + ch * 0.10f
                    val fr = l + cw * 0.90f
                    val fb = t + ch * 0.88f
                    moveTo(fl, ft)
                    lineTo(fr, ft)
                    lineTo(fr, fb - ch * 0.16f)
                    lineTo(l + cw * 0.56f, fb - ch * 0.16f)
                    lineTo(l + cw * 0.48f, fb)
                    lineTo(fl, fb)
                    close()
                }
                drawPath(fwPath, color = Color(0xFF131B23))
                // Accent wallpaper glow inside Flex Window
                drawCircle(accent.copy(alpha = 0.55f), radius = cw * 0.18f, center = Offset(l + cw * 0.35f, t + ch * 0.40f))

                // Dual horizontal camera lenses at bottom-right notch
                val camY = t + ch * 0.80f
                val r = cw * 0.085f
                drawCameraLens(Offset(l + cw * 0.65f, camY), r, lensOuter, lensGlass, Color(0xFFE2E8F0))
                drawCameraLens(Offset(l + cw * 0.83f, camY), r, lensOuter, lensGlass, Color(0xFFE2E8F0))
            }

            SamsungIconStyle.TAB_S_ULTRA -> {
                val tw = w * 0.88f
                val th = h * 0.64f
                val l = (w - tw) / 2f
                val t = (h - th) / 2f
                val cr = w * 0.07f

                drawRoundRect(chassisBrush, Offset(l, t), Size(tw, th), CornerRadius(cr, cr))
                drawRoundRect(borderCol, Offset(l, t), Size(tw, th), CornerRadius(cr, cr), style = Stroke(w * 0.028f))

                // Dark magnetic S-Pen strip
                drawRoundRect(
                    color = Color(0xFF1F2937),
                    topLeft = Offset(l + tw * 0.12f, t + th * 0.14f),
                    size = Size(tw * 0.56f, th * 0.12f),
                    cornerRadius = CornerRadius(4f, 4f)
                )
                drawCameraLens(Offset(l + tw * 0.18f, t + th * 0.44f), w * 0.044f, lensOuter, lensGlass, Color(0xFFCBD5E1))
                drawCameraLens(Offset(l + tw * 0.32f, t + th * 0.44f), w * 0.044f, lensOuter, lensGlass, Color(0xFFCBD5E1))
            }

            SamsungIconStyle.WATCH_ULTRA -> {
                // Iconic Galaxy Watch Ultra squircle titanium cushion case + signature orange Quick Button
                val strapW = w * 0.32f
                drawRoundRect(Color(0xFF334155), Offset((w - strapW) / 2f, h * 0.04f), Size(strapW, h * 0.92f), CornerRadius(w * 0.08f, w * 0.08f))

                val caseS = w * 0.66f
                val l = (w - caseS) / 2f
                val t = (h - caseS) / 2f
                drawRoundRect(chassisBrush, Offset(l, t), Size(caseS, caseS), CornerRadius(caseS * 0.32f, caseS * 0.32f))
                drawRoundRect(borderCol, Offset(l, t), Size(caseS, caseS), CornerRadius(caseS * 0.32f, caseS * 0.32f), style = Stroke(w * 0.036f))

                // Orange Quick Button on right edge
                drawRoundRect(Color(0xFFF97316), Offset(l + caseS - 2f, h * 0.42f), Size(w * 0.09f, h * 0.16f), CornerRadius(4f, 4f))

                val center = Offset(w / 2f, h / 2f)
                val dialR = caseS * 0.38f
                drawCircle(Color(0xFF0F172A), radius = dialR, center = center)
                drawCircle(Color(0xFFF97316), radius = dialR, center = center, style = Stroke(w * 0.025f))
                drawLine(Color.White, center, Offset(center.x, center.y - dialR * 0.55f), strokeWidth = w * 0.04f)
                drawLine(Color(0xFFF97316), center, Offset(center.x + dialR * 0.42f, center.y + dialR * 0.12f), strokeWidth = w * 0.035f)
            }

            SamsungIconStyle.WATCH_CLASSIC -> {
                val strapW = w * 0.28f
                drawRoundRect(Color(0xFFC2CFD9), Offset((w - strapW) / 2f, h * 0.05f), Size(strapW, h * 0.90f), CornerRadius(w * 0.08f, w * 0.08f))
                val center = Offset(w / 2f, h / 2f)
                val bezelR = w * 0.31f
                drawCircle(chassisBrush, radius = bezelR, center = center)
                drawCircle(borderCol, radius = bezelR, center = center, style = Stroke(w * 0.038f))
                drawCircle(Color(0xFF111C19), radius = bezelR * 0.78f, center = center)
                drawLine(Color.White, center, Offset(center.x, center.y - bezelR * 0.46f), strokeWidth = w * 0.04f)
                drawLine(accent, center, Offset(center.x + bezelR * 0.36f, center.y + bezelR * 0.14f), strokeWidth = w * 0.035f)
            }

            SamsungIconStyle.BUDS_PRO_BLADE -> {
                // Galaxy Buds 3/4 Pro translucent-lid charging case + angular blade-light stems
                val cw = w * 0.76f
                val ch = h * 0.40f
                val l = (w - cw) / 2f
                val t = h * 0.10f
                drawRoundRect(chassisBrush, Offset(l, t), Size(cw, ch), CornerRadius(w * 0.16f, w * 0.16f))
                drawRoundRect(borderCol, Offset(l, t), Size(cw, ch), CornerRadius(w * 0.16f, w * 0.16f), style = Stroke(w * 0.025f))
                // Translucent lid horizon line + LED dot
                drawLine(borderCol, Offset(l + 4f, t + ch * 0.45f), Offset(l + cw - 4f, t + ch * 0.45f), strokeWidth = 2f)
                drawCircle(accent, radius = w * 0.03f, center = Offset(w / 2f, t + ch * 0.68f))

                // Two Buds3/4 Pro blade earbuds
                val by = h * 0.66f
                drawCircle(chassisBrush, radius = w * 0.105f, center = Offset(w * 0.33f, by))
                drawCircle(chassisBrush, radius = w * 0.105f, center = Offset(w * 0.67f, by))
                drawRoundRect(borderCol, Offset(w * 0.30f, by), Size(w * 0.075f, h * 0.24f), CornerRadius(4f, 4f))
                drawRoundRect(borderCol, Offset(w * 0.625f, by), Size(w * 0.075f, h * 0.24f), CornerRadius(4f, 4f))
                // Signature white/cyan Blade Lights on stems
                drawLine(Color.White, Offset(w * 0.337f, by + 4f), Offset(w * 0.337f, by + h * 0.19f), strokeWidth = 2.5f)
                drawLine(Color.White, Offset(w * 0.662f, by + 4f), Offset(w * 0.662f, by + h * 0.19f), strokeWidth = 2.5f)
            }
        }
    }
}

private fun DrawScope.drawCameraLens(
    center: Offset,
    radius: Float,
    bodyColor: Color,
    glassColor: Color,
    ringColor: Color
) {
    drawCircle(color = ringColor, radius = radius * 1.15f, center = center)
    drawCircle(color = bodyColor, radius = radius, center = center)
    drawCircle(color = glassColor, radius = radius * 0.46f, center = Offset(center.x - radius * 0.14f, center.y - radius * 0.14f))
    drawCircle(color = Color.White.copy(alpha = 0.55f), radius = radius * 0.16f, center = Offset(center.x - radius * 0.28f, center.y - radius * 0.28f))
}
