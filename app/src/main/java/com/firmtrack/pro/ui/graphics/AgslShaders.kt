package com.firmtrack.pro.ui.graphics

import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.cos
import kotlin.math.sin

/**
 * AGSL (Android Graphics Shading Language) GPU Shader for a smooth, liquid emerald aurora mesh.
 * Runs directly on the Skia/Vulkan GPU pipeline on Android 13+ (API 33+).
 */
private const val AURORA_MESH_AGSL = """
    uniform float2 iResolution;
    uniform float iTime;
    uniform float iDark;

    half4 main(float2 fragCoord) {
        float2 uv = fragCoord / max(iResolution, float2(1.0));
        float t = iTime * 0.45;

        float wave1 = sin(uv.x * 3.8 + t) * cos(uv.y * 2.6 - t * 0.7);
        float wave2 = sin((uv.x * 2.4 - uv.y * 3.1) + t * 1.1);
        float blend = clamp(0.5 + 0.25 * wave1 + 0.25 * wave2, 0.0, 1.0);

        // Top ambient fade so cards below stay razor clean
        float verticalMask = smoothstep(0.62, 0.0, uv.y);

        half3 lightBase = half3(0.953, 0.969, 0.965);
        half3 lightMint = half3(0.815, 0.955, 0.915);
        half3 lightTeal = half3(0.760, 0.935, 0.905);

        half3 darkBase  = half3(0.039, 0.078, 0.070);
        half3 darkMint  = half3(0.043, 0.245, 0.195);
        half3 darkTeal  = half3(0.025, 0.170, 0.145);

        half3 baseCol = mix(lightBase, darkBase, iDark);
        half3 glowA   = mix(lightMint, darkMint, iDark);
        half3 glowB   = mix(lightTeal, darkTeal, iDark);

        half3 aurora = mix(glowA, glowB, blend);
        half3 finalCol = mix(baseCol, aurora, verticalMask * 0.85);
        return half4(finalCol, 1.0);
    }
"""

/**
 * AGSL GPU Shader for the holographic emerald shimmer aura on New Update cards.
 */
private const val HOLO_SHIMMER_AGSL = """
    uniform float2 iResolution;
    uniform float iTime;

    half4 main(float2 fragCoord) {
        float2 uv = fragCoord / max(iResolution, float2(1.0));
        float diag = uv.x * 0.7 + uv.y * 0.35;
        float sweep = fract(iTime * 0.32);
        float band = exp(-pow((diag - sweep) * 7.5, 2.0));
        half3 col = mix(half3(0.90, 0.99, 0.95), half3(0.66, 0.96, 0.85), band);
        return half4(col, 0.38 + band * 0.32);
    }
"""

@Composable
fun AuroraGpuBackground(
    isDark: Boolean,
    shadersEnabled: Boolean,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "aurora_time")
    val time by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 62.8318f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 28000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shader_t"
    )

    if (shadersEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        AuroraAgslLayer(time = time, isDark = isDark, modifier = modifier)
    } else {
        // High-FPS Compose Canvas Fallback for Android 8 - 12 or shader-off mode
        Canvas(modifier = modifier.fillMaxSize()) {
            val base = if (isDark) Color(0xFF0A1412) else Color(0xFFF3F7F6)
            val orb1 = if (isDark) Color(0x3810B981) else Color(0x4534D399)
            val orb2 = if (isDark) Color(0x300B8F74) else Color(0x3514B8A6)

            drawRect(color = base)
            val cx1 = size.width * (0.25f + 0.15f * cos(time * 0.4f))
            val cy1 = size.height * (0.10f + 0.04f * sin(time * 0.5f))
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(orb1, Color.Transparent),
                    center = Offset(cx1, cy1),
                    radius = size.width * 0.85f
                ),
                center = Offset(cx1, cy1),
                radius = size.width * 0.85f
            )

            val cx2 = size.width * (0.80f + 0.12f * sin(time * 0.35f))
            val cy2 = size.height * (0.16f + 0.04f * cos(time * 0.45f))
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(orb2, Color.Transparent),
                    center = Offset(cx2, cy2),
                    radius = size.width * 0.70f
                ),
                center = Offset(cx2, cy2),
                radius = size.width * 0.70f
            )
        }
    }
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
@Composable
private fun AuroraAgslLayer(
    time: Float,
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    val shader = remember { RuntimeShader(AURORA_MESH_AGSL) }
    Box(
        modifier = modifier
            .fillMaxSize()
            .drawWithCache {
                val brush = ShaderBrush(shader)
                onDrawBehind {
                    shader.setFloatUniform("iResolution", size.width, size.height)
                    shader.setFloatUniform("iTime", time)
                    shader.setFloatUniform("iDark", if (isDark) 1f else 0f)
                    drawRect(brush = brush)
                }
            }
    )
}

@Composable
fun NewUpdateShimmerOverlay(
    shadersEnabled: Boolean,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "shimmer")
    val time by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 10f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer_t"
    )

    if (shadersEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        HoloShimmerAgslBox(time = time, modifier = modifier)
    } else {
        Canvas(modifier = modifier.fillMaxSize()) {
            val sweepX = size.width * ((time % 1f) * 1.8f - 0.4f)
            drawRect(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color(0x2810B981),
                        Color.Transparent
                    ),
                    start = Offset(sweepX - 140f, 0f),
                    end = Offset(sweepX + 140f, size.height)
                )
            )
        }
    }
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
@Composable
private fun HoloShimmerAgslBox(
    time: Float,
    modifier: Modifier = Modifier
) {
    val shader = remember { RuntimeShader(HOLO_SHIMMER_AGSL) }
    Box(
        modifier = modifier
            .fillMaxSize()
            .drawWithCache {
                val brush = ShaderBrush(shader)
                onDrawBehind {
                    shader.setFloatUniform("iResolution", size.width, size.height)
                    shader.setFloatUniform("iTime", time)
                    drawRect(brush = brush)
                }
            }
    )
}

/**
 * Animated GPU/Canvas Radar Wave Tile used in the Auto-Scan card (matches screenshots 1 & 3).
 */
@Composable
fun AnimatedRadarBadge(
    isScanning: Boolean,
    isActive: Boolean,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "radar_wave")
    val pulse by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = if (isScanning) 1100 else 2400,
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "radar_pulse"
    )

    val sweepAngle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = if (isScanning) 1400 else 4200,
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "radar_sweep"
    )

    Canvas(modifier = modifier) {
        val corner = size.minDimension * 0.28f
        val bgBrush = if (isActive) {
            Brush.linearGradient(
                colors = listOf(Color(0xFF0E9F80), Color(0xFF07735D)),
                start = Offset.Zero,
                end = Offset(size.width, size.height)
            )
        } else {
            Brush.linearGradient(
                colors = listOf(Color(0xFF8AA09B), Color(0xFF687B76)),
                start = Offset.Zero,
                end = Offset(size.width, size.height)
            )
        }

        drawRoundRect(
            brush = bgBrush,
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(corner, corner)
        )

        val center = Offset(size.width / 2f, size.height / 2f)
        val maxR = size.minDimension * 0.36f

        if (isActive) {
            // Expanding concentric pulse ring
            val waveR = maxR * (0.28f + 0.72f * pulse)
            drawCircle(
                color = Color.White.copy(alpha = (1f - pulse) * 0.75f),
                radius = waveR,
                center = center,
                style = Stroke(width = size.minDimension * 0.055f)
            )

            // Secondary delayed wave
            val p2 = (pulse + 0.5f) % 1f
            val waveR2 = maxR * (0.28f + 0.72f * p2)
            drawCircle(
                color = Color.White.copy(alpha = (1f - p2) * 0.55f),
                radius = waveR2,
                center = center,
                style = Stroke(width = size.minDimension * 0.045f)
            )

            if (isScanning) {
                // Active radar sweep beam
                drawArc(
                    brush = Brush.sweepGradient(
                        0.0f to Color.Transparent,
                        0.72f to Color.Transparent,
                        1.0f to Color.White.copy(alpha = 0.7f),
                        center = center
                    ),
                    startAngle = sweepAngle,
                    sweepAngle = 95f,
                    useCenter = true,
                    topLeft = Offset(center.x - maxR, center.y - maxR),
                    size = androidx.compose.ui.geometry.Size(maxR * 2, maxR * 2)
                )
            }
        }

        // Static inner concentric rings + center emitter dot (icon core)
        drawCircle(
            color = Color.White.copy(alpha = 0.85f),
            radius = maxR * 0.58f,
            center = center,
            style = Stroke(width = size.minDimension * 0.05f)
        )
        drawCircle(
            color = Color.White,
            radius = size.minDimension * 0.09f,
            center = center
        )
    }
}
