package com.ihor.lumen.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

// Numbers roll up (or down) when they change instead of just swapping, e.g. the step count and the streak
@Composable
fun RollingNumber(text: String, style: TextStyle, color: Color, modifier: Modifier = Modifier) {
    var previous by remember { mutableStateOf(text) }
    val rising = remember(text) { numberIn(text) >= numberIn(previous) }
    SideEffect { previous = text }
    Row(modifier.clearAndSetSemantics { this.text = AnnotatedString(text) }) {
        text.forEachIndexed { index, char ->
            key(text.length - index) {
                AnimatedContent(
                    targetState = char,
                    transitionSpec = {
                        val direction = if (rising) 1 else -1
                        (slideInVertically { it * direction } + fadeIn()) togetherWith
                            (slideOutVertically { -it * direction } + fadeOut()) using
                            SizeTransform(clip = true)
                    },
                    label = "digit"
                ) { shown ->
                    Text(text = shown.toString(), style = style, color = color)
                }
            }
        }
    }
}

private fun numberIn(text: String): Long = text.filter(Char::isDigit).take(18).toLongOrNull() ?: 0L

// Lumi's message fades in word by word, like it's being said
@Composable
fun RevealText(
    text: String,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
    textAlign: TextAlign? = null
) {
    val words = remember(text) { text.split(' ') }
    val progress = remember { Animatable(0f) }
    LaunchedEffect(text) {
        progress.snapTo(0f)
        progress.animateTo(1f, tween(durationMillis = 160 + words.size * 55, easing = LinearEasing))
    }
    val reveal = progress.value * (words.size + 2)
    val shown = buildAnnotatedString {
        words.forEachIndexed { index, word ->
            val alpha = ((reveal - index) / 2f).coerceIn(0f, 1f)
            withStyle(SpanStyle(color = color.copy(alpha = color.alpha * alpha))) { append(word) }
            if (index < words.lastIndex) append(' ')
        }
    }
    Text(text = shown, style = style, modifier = modifier, textAlign = textAlign)
}

private class ConfettiPiece(
    val vx: Float,
    val vy: Float,
    val width: Float,
    val height: Float,
    val spin: Float,
    val angle: Float,
    val round: Boolean,
    val color: Int
)

// Confetti for finishing all of today's habits. Changing `trigger` starts a new burst,
// and Random(trigger) gives each burst its own pattern.
@Composable
fun ConfettiBurst(trigger: Int, modifier: Modifier = Modifier) {
    if (trigger == 0) return
    val scheme = MaterialTheme.colorScheme
    val palette = listOf(scheme.primary, scheme.tertiary, scheme.secondary, ConfettiGold, scheme.primaryContainer)
    val pieces = remember(trigger) {
        val random = Random(trigger)
        List(56) {
            ConfettiPiece(
                vx = random.nextFloat() * 0.9f - 0.45f,
                vy = -(0.35f + random.nextFloat() * 0.6f),
                width = 6f + random.nextFloat() * 4f,
                height = 10f + random.nextFloat() * 6f,
                spin = (random.nextFloat() - 0.5f) * 1440f,
                angle = random.nextFloat() * 360f,
                round = random.nextInt(4) == 0,
                color = random.nextInt(5)
            )
        }
    }
    val progress = remember(trigger) { Animatable(0f) }
    LaunchedEffect(trigger) {
        progress.animateTo(1f, tween(CONFETTI_MILLIS, easing = LinearEasing))
    }
    if (progress.value >= 1f) return
    Canvas(modifier) {
        val t = progress.value * CONFETTI_MILLIS / 1000f
        val fade = ((1f - progress.value) / 0.3f).coerceIn(0f, 1f)
        val unit = 1.dp.toPx()
        pieces.forEach { piece ->
            val center = Offset(
                x = size.width * (0.5f + piece.vx * t),
                y = size.height * (0.28f + piece.vy * t + 0.7f * t * t)
            )
            val color = palette[piece.color].copy(alpha = fade)
            if (piece.round) {
                drawCircle(color, radius = piece.width * unit / 2f, center = center)
            } else {
                rotate(piece.angle + piece.spin * t, pivot = center) {
                    val w = piece.width * unit
                    val h = piece.height * unit * (0.4f + 0.6f * kotlin.math.abs(cos(t * 6f + piece.angle)))
                    drawRect(color, topLeft = Offset(center.x - w / 2f, center.y - h / 2f), size = Size(w, h))
                }
            }
        }
    }
}

private const val CONFETTI_MILLIS = 1800
private val ConfettiGold = Color(0xFFFFD978)

// Fades the top and bottom edges of a scrolling list so the content fades out instead of being cut off
fun Modifier.fadingEdges(state: ScrollableState, length: Dp = 24.dp): Modifier = this
    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
    .drawWithContent {
        drawContent()
        val edge = length.toPx().coerceAtMost(size.height / 3f)
        if (state.canScrollBackward) {
            drawRect(
                brush = Brush.verticalGradient(0f to Color.Transparent, 1f to Color.Black, startY = 0f, endY = edge),
                size = Size(size.width, edge),
                blendMode = BlendMode.DstIn
            )
        }
        if (state.canScrollForward) {
            drawRect(
                brush = Brush.verticalGradient(
                    0f to Color.Black,
                    1f to Color.Transparent,
                    startY = size.height - edge,
                    endY = size.height
                ),
                topLeft = Offset(0f, size.height - edge),
                size = Size(size.width, edge),
                blendMode = BlendMode.DstIn
            )
        }
    }

@Composable
fun Modifier.fadingVerticalScroll(state: ScrollState = rememberScrollState()): Modifier =
    fadingEdges(state).verticalScroll(state)

// Used by the habit form: fields with an error shake left and right
class ShakeState {
    val offset = Animatable(0f)

    suspend fun shake() {
        offset.snapTo(0f)
        offset.animateTo(0f, keyframes {
            durationMillis = 420
            -10f at 50
            10f at 110
            -8f at 170
            7f at 230
            -4f at 300
            3f at 360
        })
    }
}

fun Modifier.shake(state: ShakeState, active: Boolean = true): Modifier =
    if (!active) this else graphicsLayer { translationX = state.offset.value * density }

// Points around a circle, for the little sparks around the tick button
internal fun sparkPoint(center: Offset, index: Int, count: Int, radius: Float): Offset {
    val angle = 2.0 * PI * (index + 0.5) / count
    return Offset(center.x + radius * cos(angle).toFloat(), center.y + radius * sin(angle).toFloat())
}
