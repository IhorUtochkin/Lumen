package com.ihor.lumen.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform

// Lumi's moods. GLOWING = long streak or a great week, CHEERING = everything done today,
// SLEEPY = dark room (light sensor), SAD = the two delete dialogs.
enum class MascotMood { HAPPY, GLOWING, CHEERING, SLEEPY, SAD }

// Lumi is drawn in code on a Canvas (shapes copied from the Figma design), not loaded from an image,
// so the moods can change and animate. It floats up and down and the glow pulses.
@Composable
fun Lumi(mood: MascotMood, modifier: Modifier = Modifier) {
    // Sleepy and sad Lumi move slower and bob less
    val calm = mood == MascotMood.SLEEPY || mood == MascotMood.SAD
    val motion = rememberInfiniteTransition(label = "lumi")
    val float by motion.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            tween(durationMillis = if (calm) 3200 else 1900, easing = FastOutSlowInEasing),
            RepeatMode.Reverse
        ),
        label = "lumiFloat"
    )
    val pulse by motion.animateFloat(
        initialValue = 0.8f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            tween(durationMillis = if (calm) 2600 else 1300, easing = FastOutSlowInEasing),
            RepeatMode.Reverse
        ),
        label = "lumiPulse"
    )
    val lift = if (calm) 1.5f else 4f
    Canvas(modifier) {
        val scale = size.minDimension / ARTBOARD
        withTransform({
            translate(
                (size.width - ARTBOARD * scale) / 2f,
                (size.height - ARTBOARD * scale) / 2f + float * lift * scale
            )
            scale(scale, scale, pivot = Offset.Zero)
        }) {
            drawLumi(mood, pulse)
        }
    }
}

// All the coordinates below come from a 160x160 frame in Figma and get scaled to whatever size Lumi is drawn at
private const val ARTBOARD = 160f

private val Body = Color(0xFF424178)
private val Head = Color(0xFF5A5892)
private val Ink = Color(0xFF16134A)
private val Amber = Color(0xFFF5B301)
private val Gold = Color(0xFFECC06C)
private val Lilac = Color(0xFFC3C0FF)
private val Blush = Color(0xFFFFB4AB)
private val WingFill = Color(0xFFE2DFFF)
private val GlowCore = Color(0xFFFFD978)
private val Dream = Color(0xFF8A88DA)

private fun DrawScope.drawLumi(mood: MascotMood, pulse: Float) {
    when (mood) {
        MascotMood.HAPPY -> glow(34f, 66f, 92f, 92f, 0.55f * pulse)
        MascotMood.GLOWING -> glow(16f, 48f, 128f, 112f, (0.95f * pulse).coerceAtMost(1f))
        MascotMood.CHEERING -> glow(22f, 52f, 116f, 108f, (0.80f * pulse).coerceAtMost(1f))
        MascotMood.SLEEPY -> glow(40f, 72f, 80f, 80f, 0.25f * pulse)
        MascotMood.SAD -> Unit
    }
    wing(Offset(50f, 78f), -28f)
    wing(Offset(110f, 78f), 28f)
    tail(mood)
    drawOval(Body, topLeft = Offset(59f, 73f), size = Size(42f, 26f))
    antennae(mood)
    drawCircle(Head, radius = 30f, center = Offset(80f, 56f))
    eyes(mood)
    drawOval(Blush, topLeft = Offset(55f, 63f), size = Size(11f, 7f), alpha = 0.75f)
    drawOval(Blush, topLeft = Offset(95f, 63f), size = Size(11f, 7f), alpha = 0.75f)
    mouth(mood)
    extras(mood)
}

private fun DrawScope.glow(x: Float, y: Float, width: Float, height: Float, strength: Float) {
    val center = Offset(x + width / 2f, y + height / 2f)
    withTransform({ scale(1f, height / width, pivot = center) }) {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(GlowCore.copy(alpha = strength), Amber.copy(alpha = 0f)),
                center = center,
                radius = width / 2f
            ),
            radius = width / 2f,
            center = center
        )
    }
}

private fun DrawScope.wing(center: Offset, degrees: Float) {
    rotate(degrees, pivot = center) {
        val topLeft = Offset(center.x - 26f, center.y - 15f)
        val size = Size(52f, 30f)
        drawOval(WingFill, topLeft = topLeft, size = size, alpha = 0.85f)
        drawOval(Lilac, topLeft = topLeft, size = size, style = Stroke(width = 2f))
    }
}

private fun DrawScope.tail(mood: MascotMood) {
    val (core, edge, stripe) = when (mood) {
        MascotMood.HAPPY, MascotMood.CHEERING -> Triple(Color(0xFFFFF3C4), Amber, Color(0xFFDDA100))
        MascotMood.GLOWING -> Triple(Color(0xFFFFF8E1), Amber, Color(0xFFDDA100))
        MascotMood.SLEEPY -> Triple(Color(0xFFFFE9C2), Gold, Color(0xFFD9C4A0))
        MascotMood.SAD -> Triple(Color(0xFFE5E1E9), Color(0xFFB5AA99), Color(0xFF9A8F80))
    }
    drawOval(
        brush = Brush.radialGradient(listOf(core, edge), center = Offset(80f, 109.7f), radius = 29f),
        topLeft = Offset(55f, 89f),
        size = Size(50f, 46f)
    )
    val stroke = Stroke(width = 3f, cap = StrokeCap.Round)
    drawPath(curve(60f, 106f, 73.33f, 110.67f, 86.67f, 110.67f, 100f, 106f), stripe, style = stroke)
    drawPath(curve(63f, 119f, 74.33f, 123f, 85.67f, 123f, 97f, 119f), stripe, style = stroke)
}

private fun DrawScope.antennae(mood: MascotMood) {
    val stroke = Stroke(width = 4f, cap = StrokeCap.Round)
    val tips = when (mood) {
        MascotMood.HAPPY, MascotMood.GLOWING -> {
            drawPath(curve(71f, 30f, 67.67f, 20.67f, 63.33f, 14.33f, 58f, 11f), Body, style = stroke)
            drawPath(curve(89f, 30f, 92.33f, 20.67f, 96.67f, 14.33f, 102f, 11f), Body, style = stroke)
            listOf(Offset(58f, 11f), Offset(102f, 11f))
        }
        MascotMood.CHEERING -> {
            drawPath(curve(71f, 30f, 66.33f, 18f, 60.67f, 10f, 54f, 6f), Body, style = stroke)
            drawPath(curve(89f, 30f, 93.67f, 18f, 99.33f, 10f, 106f, 6f), Body, style = stroke)
            listOf(Offset(54f, 6f), Offset(106f, 6f))
        }
        MascotMood.SLEEPY, MascotMood.SAD -> {
            drawPath(curve(71f, 30.2f, 63.67f, 22.2f, 57.33f, 20.87f, 52f, 26.2f), Body, style = stroke)
            drawPath(curve(89f, 30.2f, 96.33f, 22.2f, 102.67f, 20.87f, 108f, 26.2f), Body, style = stroke)
            listOf(Offset(52f, 26f), Offset(108f, 26f))
        }
    }
    tips.forEach { drawCircle(Gold, radius = 5f, center = it) }
}

private fun DrawScope.eyes(mood: MascotMood) {
    val closed = Stroke(width = 3.5f, cap = StrokeCap.Round)
    when (mood) {
        MascotMood.HAPPY -> openEyes(whiteY = 54f, pupilY = 55f, shine = Offset(3f, -2f), shineRadius = 2f)
        MascotMood.GLOWING, MascotMood.CHEERING -> {
            drawPath(curve(62f, 57.5f, 66.67f, 51.5f, 71.33f, 51.5f, 76f, 57.5f), Ink, style = closed)
            drawPath(curve(84f, 57.5f, 88.67f, 51.5f, 93.33f, 51.5f, 98f, 57.5f), Ink, style = closed)
        }
        MascotMood.SLEEPY -> {
            drawPath(curve(62f, 54f, 66.67f, 58f, 71.33f, 58f, 76f, 54f), Ink, style = closed)
            drawPath(curve(84f, 54f, 88.67f, 58f, 93.33f, 58f, 98f, 54f), Ink, style = closed)
        }
        MascotMood.SAD -> {
            openEyes(whiteY = 55f, pupilY = 58f, shine = Offset(2.8f, 0.8f), shineRadius = 1.8f)
            drawLine(Ink, Offset(61f, 45f), Offset(74f, 40f), strokeWidth = 3f, cap = StrokeCap.Round)
            drawLine(Ink, Offset(99f, 45f), Offset(86f, 40f), strokeWidth = 3f, cap = StrokeCap.Round)
            val tear = Path().apply {
                moveTo(62.48f, 65f)
                cubicTo(59.48f, 71f, 61.48f, 75f, 64.48f, 75f)
                cubicTo(67.48f, 75f, 69.48f, 71f, 62.48f, 65f)
                close()
            }
            drawPath(tear, Lilac)
        }
    }
}

private fun DrawScope.openEyes(whiteY: Float, pupilY: Float, shine: Offset, shineRadius: Float) {
    for (x in floatArrayOf(69f, 91f)) {
        drawCircle(Color.White, radius = 9f, center = Offset(x, whiteY))
        drawCircle(Ink, radius = 5f, center = Offset(x + 1f, pupilY))
        drawCircle(Color.White, radius = shineRadius, center = Offset(x + shine.x, whiteY + shine.y))
    }
}

private fun DrawScope.mouth(mood: MascotMood) {
    val line = Stroke(width = 3f, cap = StrokeCap.Round)
    when (mood) {
        MascotMood.HAPPY ->
            drawPath(curve(72f, 68f, 77.33f, 73.33f, 82.67f, 73.33f, 88f, 68f), Ink, style = line)
        MascotMood.GLOWING ->
            drawPath(closedCurve(70f, 66f, 76.67f, 75.33f, 83.33f, 75.33f, 90f, 66f), Ink)
        MascotMood.CHEERING -> {
            drawPath(closedCurve(69f, 65f, 76.33f, 77f, 83.67f, 77f, 91f, 65f), Ink)
            drawOval(Blush, topLeft = Offset(75f, 71f), size = Size(10f, 6f))
        }
        MascotMood.SLEEPY ->
            drawCircle(Ink, radius = 3.5f, center = Offset(80.5f, 70.5f), style = Stroke(width = 2.5f))
        MascotMood.SAD ->
            drawPath(curve(72f, 73.5f, 77.33f, 68.83f, 82.67f, 68.83f, 88f, 73.5f), Ink, style = line)
    }
}

private fun DrawScope.extras(mood: MascotMood) {
    when (mood) {
        MascotMood.GLOWING -> {
            sparkle(28f, 40f, 7f, Amber)
            sparkle(132f, 44f, 6f, Amber)
            sparkle(126f, 124f, 5f, Gold)
            sparkle(32f, 120f, 5f, Gold)
        }
        MascotMood.CHEERING -> {
            val arm = Stroke(width = 4f, cap = StrokeCap.Round)
            drawPath(curve(62f, 88f, 52.67f, 81.33f, 46.67f, 72.67f, 44f, 62f), Body, style = arm)
            drawPath(curve(98f, 88f, 107.33f, 81.33f, 113.33f, 72.67f, 116f, 62f), Body, style = arm)
            drawCircle(Body, radius = 4.5f, center = Offset(44.5f, 60.5f))
            drawCircle(Body, radius = 4.5f, center = Offset(116.5f, 60.5f))
            drawCircle(Gold, radius = 3f, center = Offset(28f, 30f))
            drawCircle(Lilac, radius = 3f, center = Offset(134f, 28f))
            drawCircle(Blush, radius = 2.5f, center = Offset(22.5f, 80.5f))
            drawCircle(Gold, radius = 2.5f, center = Offset(140.5f, 84.5f))
            sparkle(34f, 108f, 5f, Amber)
            sparkle(128f, 112f, 5f, Lilac)
        }
        MascotMood.SLEEPY -> {
            drawPath(zigzag(112f, 22f, 10f), Dream, style = Stroke(2.5f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            drawPath(zigzag(126f, 8f, 6f), Dream, style = Stroke(2f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
        MascotMood.HAPPY, MascotMood.SAD -> Unit
    }
}

private fun DrawScope.sparkle(cx: Float, cy: Float, radius: Float, color: Color) {
    val k = radius / 3f
    val path = Path().apply {
        moveTo(cx, cy - radius)
        cubicTo(cx, cy - k, cx + k, cy, cx + radius, cy)
        cubicTo(cx + k, cy, cx, cy + k, cx, cy + radius)
        cubicTo(cx, cy + k, cx - k, cy, cx - radius, cy)
        cubicTo(cx - k, cy, cx, cy - k, cx, cy - radius)
        close()
    }
    drawPath(path, color)
}

private fun zigzag(x: Float, y: Float, size: Float) = Path().apply {
    moveTo(x, y)
    lineTo(x + size, y)
    lineTo(x, y + size)
    lineTo(x + size, y + size)
}

private fun curve(
    x0: Float, y0: Float,
    x1: Float, y1: Float,
    x2: Float, y2: Float,
    x3: Float, y3: Float
) = Path().apply {
    moveTo(x0, y0)
    cubicTo(x1, y1, x2, y2, x3, y3)
}

private fun closedCurve(
    x0: Float, y0: Float,
    x1: Float, y1: Float,
    x2: Float, y2: Float,
    x3: Float, y3: Float
) = curve(x0, y0, x1, y1, x2, y2, x3, y3).apply { close() }
