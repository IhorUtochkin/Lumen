package com.ihor.lumen.ui.checkin

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.ihor.lumen.R
import com.ihor.lumen.data.model.HabitIcon
import com.ihor.lumen.data.model.Mood
import com.ihor.lumen.ui.components.drawableRes
import com.ihor.lumen.ui.components.labelRes
import java.io.File

// The big box at the top: the photo you took, the live preview, or a message about camera permission
@Composable
fun PhotoBox(
    state: CheckInUiState,
    camera: CameraUiState,
    onFlashToggle: () -> Unit,
    onAllowCamera: () -> Unit,
    viewfinder: @Composable (Modifier) -> Unit,
    compact: Boolean,
    modifier: Modifier = Modifier
) {
    val fixed = MaterialTheme.colorScheme.primaryFixed
    val icon = state.habit?.icon ?: HabitIcon.WATER
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(28.dp))
            .background(MaterialTheme.colorScheme.scrim)
    ) {
        when {
            state.photoPath != null -> AsyncImage(
                model = File(state.photoPath),
                contentDescription = stringResource(R.string.cd_check_in_photo_preview),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )

            camera.access == CameraAccess.GRANTED -> {
                viewfinder(Modifier.fillMaxSize())
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(HINT_FADE_HEIGHT)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, MaterialTheme.colorScheme.scrim.copy(alpha = 0.6f))
                            )
                        )
                )
                FramingGuide(modifier = Modifier.fillMaxSize())
                if (camera.hasFlash) {
                    IconToggleButton(
                        checked = camera.flashOn,
                        onCheckedChange = { onFlashToggle() },
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp),
                        colors = IconButtonDefaults.iconToggleButtonColors(
                            containerColor = MaterialTheme.colorScheme.scrim.copy(alpha = 0.4f),
                            checkedContainerColor = MaterialTheme.colorScheme.scrim.copy(alpha = 0.4f)
                        )
                    ) {
                        Icon(
                            painter = painterResource(
                                if (camera.flashOn) R.drawable.ic_flash_on else R.drawable.ic_flash_off
                            ),
                            contentDescription = stringResource(R.string.cd_flash),
                            tint = fixed
                        )
                    }
                }
                Text(
                    text = stringResource(icon.checkInHintRes),
                    style = MaterialTheme.typography.bodyMedium,
                    color = fixed,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(start = 24.dp, end = 24.dp, bottom = if (compact) 16.dp else 24.dp)
                )
            }

            else -> CameraMessage(
                access = camera.access,
                icon = icon.drawableRes,
                onAllowCamera = onAllowCamera,
                compact = compact,
                modifier = Modifier.align(Alignment.Center)
            )
        }
    }
}

// Dashed square over the preview, just a hint for where to put the glass / book / whatever. Drawn on a Canvas
@Composable
private fun FramingGuide(modifier: Modifier = Modifier) {
    val color = MaterialTheme.colorScheme.primaryFixed
    Canvas(modifier = modifier) {
        val side = size.minDimension * GUIDE_RATIO
        val lift = GUIDE_LIFT.toPx()
        val stroke = 2.dp.toPx()
        drawRoundRect(
            color = color,
            topLeft = Offset((size.width - side) / 2, (size.height - side) / 2 - lift),
            size = Size(side, side),
            cornerRadius = CornerRadius(24.dp.toPx()),
            alpha = 0.7f,
            style = Stroke(
                width = stroke,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(14.dp.toPx(), 10.dp.toPx()))
            )
        )
    }
}

@Composable
private fun CameraMessage(
    access: CameraAccess,
    @DrawableRes icon: Int,
    onAllowCamera: () -> Unit,
    compact: Boolean,
    modifier: Modifier = Modifier
) {
    val fixed = MaterialTheme.colorScheme.primaryFixed
    Column(
        modifier = modifier.padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 16.dp)
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = null,
            tint = fixed,
            modifier = Modifier
                .size(if (compact) 56.dp else 72.dp)
                .alpha(0.55f)
        )
        Text(
            text = stringResource(
                when (access) {
                    CameraAccess.BLOCKED -> R.string.camera_permission_blocked
                    CameraAccess.UNAVAILABLE -> R.string.camera_unavailable
                    else -> R.string.camera_permission_needed
                }
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = fixed,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = 280.dp)
        )
        if (access != CameraAccess.UNAVAILABLE) {
            FilledTonalButton(onClick = onAllowCamera) {
                Text(
                    stringResource(
                        if (access == CameraAccess.BLOCKED) R.string.action_open_settings
                        else R.string.action_allow_camera
                    )
                )
            }
        }
    }
}

@Composable
fun CaptureControls(
    state: CheckInUiState,
    camera: CameraUiState,
    onTakePhoto: () -> Unit,
    onRetake: () -> Unit,
    onPickPhoto: () -> Unit,
    onSwitchCamera: () -> Unit,
    vertical: Boolean,
    modifier: Modifier = Modifier
) {
    val hasPhoto = state.photoPath != null
    val busy = camera.isCapturing || state.isSaving
    val gallery = @Composable {
        RoundAction(
            icon = R.drawable.ic_photo_library,
            description = R.string.cd_pick_photo,
            enabled = !busy,
            onClick = onPickPhoto
        )
    }
    val shutter = @Composable {
        Shutter(
            retake = hasPhoto,
            enabled = if (hasPhoto) !busy else camera.access == CameraAccess.GRANTED && camera.isReady && !busy,
            onClick = if (hasPhoto) onRetake else onTakePhoto
        )
    }
    val switch = @Composable {
        RoundAction(
            icon = R.drawable.ic_flip_camera_android,
            description = R.string.cd_switch_camera,
            enabled = !hasPhoto && camera.canSwitch && camera.isReady && !busy,
            onClick = onSwitchCamera
        )
    }
    if (vertical) {
        Column(
            modifier = modifier,
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterVertically)
        ) {
            switch()
            shutter()
            gallery()
        }
    } else {
        Row(
            modifier = modifier.padding(horizontal = 24.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            gallery()
            shutter()
            switch()
        }
    }
}

@Composable
private fun RoundAction(
    @DrawableRes icon: Int,
    @StringRes description: Int,
    enabled: Boolean,
    onClick: () -> Unit
) {
    FilledIconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.size(48.dp),
        colors = IconButtonDefaults.filledIconButtonColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
        )
    ) {
        Icon(painter = painterResource(icon), contentDescription = stringResource(description))
    }
}

// Same button is the shutter before a photo and "retake" after one
@Composable
private fun Shutter(retake: Boolean, enabled: Boolean, onClick: () -> Unit) {
    val description = stringResource(if (retake) R.string.cd_retake_photo else R.string.cd_take_photo)
    Box(
        modifier = Modifier
            .size(72.dp)
            .alpha(if (enabled) 1f else DISABLED_ALPHA)
            .clip(CircleShape)
            .border(4.dp, MaterialTheme.colorScheme.primary, CircleShape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(52.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary),
            contentAlignment = Alignment.Center
        ) {
            if (retake) {
                Icon(
                    painter = painterResource(R.drawable.ic_replay),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary
                )
            }
        }
    }
}

// The 5 mood faces. Picking a mood is optional
@Composable
fun MoodPicker(
    selected: Mood?,
    onSelect: (Mood) -> Unit,
    compact: Boolean,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = stringResource(R.string.check_in_mood_label),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .selectableGroup()
                .padding(horizontal = if (compact) 0.dp else 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Mood.entries.forEach { mood ->
                MoodOption(mood = mood, selected = mood == selected, onClick = { onSelect(mood) })
            }
        }
    }
}

@Composable
private fun MoodOption(mood: Mood, selected: Boolean, onClick: () -> Unit, size: Dp = 48.dp) {
    val colors = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(if (selected) colors.primaryContainer else colors.surfaceContainerHigh)
            .then(if (selected) Modifier.border(2.dp, colors.primary, CircleShape) else Modifier)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = painterResource(mood.drawableRes),
            contentDescription = stringResource(mood.labelRes),
            tint = if (selected) colors.onPrimaryContainer else colors.onSurfaceVariant
        )
    }
}

@get:StringRes
private val HabitIcon.checkInHintRes: Int
    get() = when (this) {
        HabitIcon.WATER -> R.string.check_in_hint_water
        HabitIcon.WALK -> R.string.check_in_hint_walk
        HabitIcon.SLEEP -> R.string.check_in_hint_sleep
        HabitIcon.MINDFULNESS -> R.string.check_in_hint_mindfulness
        HabitIcon.READING -> R.string.check_in_hint_reading
        HabitIcon.WORKOUT -> R.string.check_in_hint_workout
    }

private const val GUIDE_RATIO = 0.61f
private val GUIDE_LIFT = 20.dp
private val HINT_FADE_HEIGHT = 96.dp
private const val DISABLED_ALPHA = 0.38f
