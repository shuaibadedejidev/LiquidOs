package com.liquidos

import android.graphics.RenderEffect
import android.graphics.Shader
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

data class GlassTheme(
    val fillBrush: Brush,
    val rimBrush: Brush,
    val textColor: Color,
    val subtleColor: Color,
    val blurRadiusPx: Float
)

val LiquidDarkGlass = GlassTheme(
    fillBrush = Brush.linearGradient(
        colors = listOf(
            Color(0x38FFFFFF),
            Color(0x12FFFFFF),
            Color(0x22FFFFFF)
        )
    ),
    rimBrush = Brush.linearGradient(
        colors = listOf(
            Color(0xC8FFFFFF),
            Color(0x26FFFFFF),
            Color(0x99FFFFFF)
        )
    ),
    textColor = Color.White,
    subtleColor = Color(0xB8FFFFFF),
    blurRadiusPx = 18f
)

val LiquidFrostLightGlass = GlassTheme(
    fillBrush = Brush.linearGradient(
        colors = listOf(
            Color(0xB8FFFFFF),
            Color(0x8CFFFFFF)
        )
    ),
    rimBrush = Brush.linearGradient(
        colors = listOf(
            Color(0xE6FFFFFF),
            Color(0x66FFFFFF)
        )
    ),
    textColor = Color(0xFF14161C),
    subtleColor = Color(0xA614161C),
    blurRadiusPx = 14f
)

@Composable
fun LiquidGlassSurface(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 28.dp,
    theme: GlassTheme = LiquidDarkGlass,
    enableBlur: Boolean = true,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    val interaction = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .clip(shape)
            .graphicsLayer {
                if (enableBlur && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && theme.blurRadiusPx > 0f) {
                    renderEffect = RenderEffect.createBlurEffect(
                        theme.blurRadiusPx,
                        theme.blurRadiusPx,
                        Shader.TileMode.CLAMP
                    ).asComposeRenderEffect()
                }
            }
            .background(theme.fillBrush, shape)
            .border(width = 1.2.dp, brush = theme.rimBrush, shape = shape)
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = interaction,
                        indication = null,
                        onClick = onClick
                    )
                } else {
                    Modifier
                }
            ),
        content = content
    )
}
