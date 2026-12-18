package com.ihor.lumen.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.ihor.lumen.R

// The big "3/5" ring on Today: a grey track arc plus a coloured progress arc. animateFloatAsState makes it fill smoothly
@Composable
fun ProgressRing(done: Int, total: Int, modifier: Modifier = Modifier) {
    val target = if (total == 0) 0f else done.toFloat() / total
    val progress by animateFloatAsState(targetValue = target, label = "ringProgress")
    val track = MaterialTheme.colorScheme.surfaceContainerHighest
    val indicator = MaterialTheme.colorScheme.primary
    Box(
        modifier = modifier
            .size(120.dp)
            .semantics(mergeDescendants = true) {
                progressBarRangeInfo = ProgressBarRangeInfo(target, 0f..1f)
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.size(120.dp)) {
            val strokeWidth = 9.6.dp.toPx()
            val topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f)
            val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
            drawArc(track, 0f, 360f, false, topLeft, arcSize, style = Stroke(strokeWidth))
            drawArc(indicator, -90f, 360f * progress, false, topLeft, arcSize, style = Stroke(strokeWidth))
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            RollingNumber(
                text = stringResource(R.string.today_ring_value, done, total),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = stringResource(R.string.today_ring_caption),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
