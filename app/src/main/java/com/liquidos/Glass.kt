package com.liquidos

import android.graphics.*
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

// Runs on the graphics chip, once for every pixel of a glass card
private const val GLASS = """
uniform shader bg;
uniform float2 size;
uniform float2 origin;
uniform float r;
uniform float edge;
half4 main(float2 p) {
    float2 c = p - size * 0.5;
    float2 q = abs(c) - (size * 0.5 - r);
    float d = length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - r;  // below 0 = inside the card
    if (d > 0.0) return half4(0);
    float s = clamp(1.0 + d / edge, 0.0, 1.0);
    float2 n = (q.x > 0.0 && q.y > 0.0) ? normalize(q) : (q.x > q.y ? float2(1, 0) : float2(0, 1));
    n *= sign(c);
    float2 at = origin + p - n * s * s * edge * 1.6;              // bend near the edge
    float4 col = float4(0);
    for (int i = 0; i < 12; i++) {                                // average neighbours = blur
        float a = float(i) * 0.5236;
        float dist = mod(float(i), 2.0) == 0.0 ? 12.0 : 6.0;
        col += float4(bg.eval(at + float2(cos(a), sin(a)) * dist));
    }
    col /= 12.0;
    col.rgb = mix(col.rgb, float3(1), 0.1);
    float light = 0.3 + 0.7 * abs(dot(n, float2(0.707, 0.707)));
    col.rgb += smoothstep(-3.0, 0.0, d) * light * 0.7;            // bright rim
    return half4(col * clamp(-d, 0.0, 1.0));
}
"""

val LocalWallpaper = staticCompositionLocalOf<Bitmap> { error("no wallpaper") }

@Composable
fun Glass(modifier: Modifier, corner: Dp = 30.dp, content: @Composable BoxScope.() -> Unit) {
    val wall = LocalWallpaper.current
    val density = LocalDensity.current
    val shader = remember(wall) {
        RuntimeShader(GLASS).apply {
            setInputShader("bg", BitmapShader(wall, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP))
        }
    }
    val brush = remember(shader) { ShaderBrush(shader) }
    var origin by remember { mutableStateOf(Offset.Zero) }
    Box(modifier.onGloballyPositioned { origin = it.positionInRoot() }.drawBehind {
        shader.setFloatUniform("size", size.width, size.height)
        shader.setFloatUniform("origin", origin.x, origin.y)
        shader.setFloatUniform("r", with(density) { corner.toPx() }.coerceAtMost(size.minDimension / 2))
        shader.setFloatUniform("edge", with(density) { 18.dp.toPx() })
        drawRect(brush)
    }, contentAlignment = Alignment.Center, content = content)
}

fun paintWallpaper(w: Int, h: Int): Bitmap {
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    fun fill(a: Long, b: Long, top: Float, bottom: Float) {
        paint.shader = LinearGradient(0f, top, w.toFloat(), bottom, a.toInt(), b.toInt(), Shader.TileMode.CLAMP)
    }
    fill(0xFF1746D1, 0xFF07061A, 0f, h.toFloat()); canvas.drawPaint(paint)
    listOf(0.28f to (0xFFFF5FA2 to 0xFFFFC15E), 0.5f to (0xFFFFC15E to 0xFF1746D1), 0.72f to (0xFFFF5FA2 to 0xFF5B7CFF))
        .forEach { (at, colors) ->
            val y = h * at
            val path = Path().apply {
                moveTo(0f, y); cubicTo(w * .3f, y - h * .2f, w * .6f, y + h * .2f, w.toFloat(), y - h * .1f)
                lineTo(w.toFloat(), y + h * .06f); cubicTo(w * .6f, y + h * .36f, w * .3f, y - h * .02f, 0f, y + h * .15f); close()
            }
            fill(colors.first, colors.second, y, y + h * .2f); canvas.drawPath(path, paint)
        }
    return bmp
}
