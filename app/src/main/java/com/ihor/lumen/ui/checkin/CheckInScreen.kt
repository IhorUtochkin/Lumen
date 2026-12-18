package com.ihor.lumen.ui.checkin

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.compose.CameraXViewfinder
import androidx.camera.core.CameraSelector
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfo
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.window.core.layout.WindowSizeClass
import com.ihor.lumen.R
import com.ihor.lumen.data.model.Mood
import com.ihor.lumen.ui.AppViewModelProvider
import kotlinx.coroutines.launch

@Composable
fun CheckInScreen(
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: CheckInViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val activity = LocalActivity.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    // The camera lives as long as this screen. lensFacing is rememberSaveable so the chosen camera survives rotation
    val camera = remember { CheckInCamera() }
    val cameraStatus by camera.status.collectAsStateWithLifecycle()
    val surfaceRequest by camera.surfaceRequest.collectAsStateWithLifecycle()
    var lensFacing by rememberSaveable { mutableIntStateOf(CameraSelector.LENS_FACING_BACK) }
    var isCapturing by remember { mutableStateOf(false) }

    // Camera permission flow: ask once when the screen opens. If the user says no, show an "Allow camera" button.
    // If Android won't show the popup any more (denied too often), that button opens the app's settings instead.
    var hasPermission by remember { mutableStateOf(context.hasCameraPermission()) }
    var askedForPermission by rememberSaveable { mutableStateOf(false) }
    var denials by rememberSaveable { mutableIntStateOf(0) }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasPermission = granted
        if (!granted) denials++
    }
    val photoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri -> uri?.let { viewModel.importPhoto(it.toString()) } }

    // Coming back from the phone's settings, check again in case the camera was allowed there
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        hasPermission = context.hasCameraPermission()
    }
    LaunchedEffect(Unit) {
        if (!hasPermission && !askedForPermission) {
            askedForPermission = true
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }
    // Saved (or the habit was deleted in the meantime) -> close the screen
    LaunchedEffect(state.isFinished, state.isGone) {
        if (state.isFinished || state.isGone) onClose()
    }
    val photoFailedText = stringResource(R.string.photo_failed)
    LaunchedEffect(state.photoFailed) {
        if (state.photoFailed) {
            viewModel.photoFailureShown()
            snackbarHostState.showSnackbar(photoFailedText)
        }
    }

    // Only run the camera while there's no photo yet, the preview stops once a photo is taken.
    // Switching lens changes lensFacing, which restarts this effect with the other camera.
    if (hasPermission && state.habit != null && state.photoPath == null) {
        LaunchedEffect(lensFacing, lifecycleOwner) {
            camera.bind(context.applicationContext, lifecycleOwner, lensFacing)
        }
    }

    val blocked = denials > 0 && activity != null &&
        !ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.CAMERA)
    val access = when {
        hasPermission && cameraStatus.isUnavailable -> CameraAccess.UNAVAILABLE
        hasPermission -> CameraAccess.GRANTED
        blocked -> CameraAccess.BLOCKED
        else -> CameraAccess.NEEDS_PERMISSION
    }

    CheckInContent(
        state = state,
        note = viewModel.note,
        camera = CameraUiState(
            access = access,
            isReady = cameraStatus.isReady,
            hasFlash = cameraStatus.hasFlash,
            flashOn = cameraStatus.flashOn,
            canSwitch = cameraStatus.canSwitch,
            isCapturing = isCapturing
        ),
        onClose = onClose,
        onSave = viewModel::save,
        onMoodSelect = viewModel::selectMood,
        onNoteChange = viewModel::updateNote,
        // isCapturing stops a double tap on the shutter from taking two photos
        onTakePhoto = {
            if (!isCapturing) {
                isCapturing = true
                scope.launch {
                    val file = viewModel.newPhotoFile()
                    if (camera.takePicture(context, file)) {
                        viewModel.onPhotoTaken(file)
                    } else {
                        viewModel.onPhotoFailed(file)
                    }
                    isCapturing = false
                }
            }
        },
        onRetake = viewModel::removePhoto,
        // Photo Picker: choose a gallery photo without the app needing any storage permission
        onPickPhoto = {
            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        },
        onSwitchCamera = {
            lensFacing = if (cameraStatus.lensFacing == CameraSelector.LENS_FACING_BACK) {
                CameraSelector.LENS_FACING_FRONT
            } else {
                CameraSelector.LENS_FACING_BACK
            }
        },
        onFlashToggle = camera::toggleFlash,
        onAllowCamera = {
            if (access == CameraAccess.BLOCKED) {
                context.startActivity(
                    Intent(
                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.fromParts("package", context.packageName, null)
                    )
                )
            } else {
                askedForPermission = true
                permissionLauncher.launch(Manifest.permission.CAMERA)
            }
        },
        snackbarHostState = snackbarHostState,
        // The live preview is passed in as a slot, so the UI tests can run CheckInContent without a real camera
        viewfinder = { viewfinderModifier ->
            surfaceRequest?.let { request ->
                CameraXViewfinder(
                    surfaceRequest = request,
                    modifier = viewfinderModifier,
                    contentScale = ContentScale.Crop
                )
            }
        },
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CheckInContent(
    state: CheckInUiState,
    note: String,
    camera: CameraUiState,
    onClose: () -> Unit,
    onSave: () -> Unit,
    onMoodSelect: (Mood) -> Unit,
    onNoteChange: (String) -> Unit,
    onTakePhoto: () -> Unit,
    onRetake: () -> Unit,
    onPickPhoto: () -> Unit,
    onSwitchCamera: () -> Unit,
    onFlashToggle: () -> Unit,
    onAllowCamera: () -> Unit,
    modifier: Modifier = Modifier,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    viewfinder: @Composable (Modifier) -> Unit = {}
) {
    val wide = currentWindowAdaptiveInfo().windowSizeClass
        .isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND)
    val habit = state.habit

    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.surface,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (habit != null) {
                            stringResource(R.string.check_in_title, habit.name)
                        } else {
                            stringResource(R.string.title_check_in)
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onClose) {
                        Icon(
                            painter = painterResource(R.drawable.ic_close),
                            contentDescription = stringResource(R.string.cd_close)
                        )
                    }
                }
            )
        },
        bottomBar = {
            if (!wide) {
                Surface(color = MaterialTheme.colorScheme.surfaceContainer) {
                    Box(
                        Modifier
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        SaveButton(enabled = state.canSave && !camera.isCapturing, onSave = onSave)
                    }
                }
            }
        }
    ) { innerPadding ->
        if (habit == null) return@Scaffold
        // Landscape: three columns (preview | camera buttons | mood and note). Portrait: everything in one scrolling column
        if (wide) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .consumeWindowInsets(innerPadding)
                    .padding(start = 16.dp, top = 4.dp, end = 24.dp, bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                PhotoBox(
                    state = state,
                    camera = camera,
                    onFlashToggle = onFlashToggle,
                    onAllowCamera = onAllowCamera,
                    viewfinder = viewfinder,
                    compact = true,
                    modifier = Modifier
                        .weight(PREVIEW_WEIGHT)
                        .fillMaxHeight()
                )
                CaptureControls(
                    state = state,
                    camera = camera,
                    onTakePhoto = onTakePhoto,
                    onRetake = onRetake,
                    onPickPhoto = onPickPhoto,
                    onSwitchCamera = onSwitchCamera,
                    vertical = true,
                    modifier = Modifier
                        .width(72.dp)
                        .fillMaxHeight()
                )
                Column(
                    modifier = Modifier
                        .weight(DETAILS_WEIGHT)
                        .fillMaxHeight()
                        .imePadding()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    MoodPicker(selected = state.mood, onSelect = onMoodSelect, compact = true)
                    NoteField(note = note, onNoteChange = onNoteChange)
                    SaveButton(enabled = state.canSave && !camera.isCapturing, onSave = onSave)
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .consumeWindowInsets(innerPadding)
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                PhotoBox(
                    state = state,
                    camera = camera,
                    onFlashToggle = onFlashToggle,
                    onAllowCamera = onAllowCamera,
                    viewfinder = viewfinder,
                    compact = false,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(PREVIEW_ASPECT_RATIO)
                )
                CaptureControls(
                    state = state,
                    camera = camera,
                    onTakePhoto = onTakePhoto,
                    onRetake = onRetake,
                    onPickPhoto = onPickPhoto,
                    onSwitchCamera = onSwitchCamera,
                    vertical = false,
                    modifier = Modifier.fillMaxWidth()
                )
                MoodPicker(selected = state.mood, onSelect = onMoodSelect, compact = false)
                NoteField(note = note, onNoteChange = onNoteChange)
            }
        }
    }
}

@Composable
private fun NoteField(note: String, onNoteChange: (String) -> Unit) {
    val focusManager = LocalFocusManager.current
    OutlinedTextField(
        value = note,
        onValueChange = onNoteChange,
        modifier = Modifier.fillMaxWidth(),
        label = { Text(stringResource(R.string.check_in_note)) },
        supportingText = { Text(stringResource(R.string.check_in_note_support)) },
        maxLines = 3,
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.Sentences,
            imeAction = ImeAction.Done
        ),
        keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() })
    )
}

@Composable
private fun SaveButton(enabled: Boolean, onSave: () -> Unit) {
    Button(onClick = onSave, enabled = enabled, modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.action_save_check_in))
    }
}

private fun Context.hasCameraPermission(): Boolean =
    ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) ==
        PackageManager.PERMISSION_GRANTED

private const val PREVIEW_ASPECT_RATIO = 380f / 360f
private const val PREVIEW_WEIGHT = 400f
private const val DETAILS_WEIGHT = 373f
