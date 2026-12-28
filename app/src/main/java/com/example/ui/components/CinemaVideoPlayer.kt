@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.example.ui.components

import android.app.Activity
import android.app.PictureInPictureParams
import android.content.Context
import android.content.pm.ActivityInfo
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.util.Rational
import android.view.LayoutInflater
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.BrightnessMedium
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Loop
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.mediacodec.MediaCodecSelector
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.R
import com.example.data.model.formatDuration
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import kotlin.math.abs

private enum class ResizeOption(val label: String, val mode: Int) {
    FIT("Fit", AspectRatioFrameLayout.RESIZE_MODE_FIT),
    FILL("Zoom", AspectRatioFrameLayout.RESIZE_MODE_ZOOM),
    STRETCH("Stretch", AspectRatioFrameLayout.RESIZE_MODE_FILL),
}

private data class SimpleTrackOption(
    val label: String,
    val group: Tracks.Group,
    val trackIndex: Int,
    val selected: Boolean,
)

private val PLAYER_BG = Color(0xFF0A0D14)
private val SHEET_CARD = Color(0xFF141924)
private val SHEET_BORDER = Color(0xFF283246)
private val SHEET_ACCENT = Color(0xFF38BDF8)

private fun formatSpeed(speed: Float): String {
    val value = if (speed % 1f == 0f) speed.toInt().toString() else speed.toString()
    return "${value}×"
}

@OptIn(UnstableApi::class)
@Composable
fun CinemaVideoPlayer(
    filePath: String,
    useHardwareAccel: Boolean,
    controlsVisible: Boolean,
    onControlsVisibilityChange: (Boolean) -> Unit,
    onLockedChange: (Boolean) -> Unit,
    onCaptureFrame: (Long) -> Unit,
    onAutoSwitchSoftwareDecode: () -> Unit,
    onPlaybackError: (String) -> Unit,
    onSettingsSheetVisibilityChange: (Boolean) -> Unit = {},
) {
    val context = LocalContext.current
    val activity = remember(context) { context as? Activity }
    val audioManager = remember(context) {
        context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    }

    var isPlaying by remember { mutableStateOf(true) }
    var isBuffering by remember { mutableStateOf(true) }
    var currentPosMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(0L) }
    var isSeeking by remember { mutableStateOf(false) }
    var seekSliderMs by remember { mutableLongStateOf(0L) }
    var swipeSeekDeltaMs by remember { mutableLongStateOf(0L) }
    var showRemainingTime by remember { mutableStateOf(true) }

    var playbackSpeed by remember { mutableFloatStateOf(1f) }
    var isHoldSpeed2x by remember { mutableStateOf(false) }
    var isLooping by remember { mutableStateOf(true) }
    var isMuted by remember { mutableStateOf(false) }
    var isLocked by remember { mutableStateOf(false) }
    var isLandscape by remember { mutableStateOf(false) }
    var resizeIndex by remember { mutableIntStateOf(0) }
    var showSettingsSheet by remember { mutableStateOf(false) }
    var videoWidth by remember { mutableIntStateOf(16) }
    var videoHeight by remember { mutableIntStateOf(9) }
    var didAutoFallback by remember { mutableStateOf(false) }
    var audioTracks by remember { mutableStateOf<List<SimpleTrackOption>>(emptyList()) }
    var subtitleTracks by remember { mutableStateOf<List<SimpleTrackOption>>(emptyList()) }

    // Gesture feedback HUDs
    var doubleTapText by remember { mutableStateOf<String?>(null) }
    var brightnessHud by remember { mutableStateOf<Float?>(null) }
    var volumeHud by remember { mutableStateOf<Float?>(null) }
    var volumeFloatAccumulator by remember {
        mutableFloatStateOf(
            audioManager?.let {
                it.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() /
                    it.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
            } ?: 0.5f,
        )
    }
    var currentBrightness by remember {
        mutableFloatStateOf(
            activity?.window?.attributes?.screenBrightness?.takeIf { it in 0.05f..1f } ?: 0.55f,
        )
    }

    // Gesture handler must always see the latest visibility state.
    val latestControlsVisible by rememberUpdatedState(controlsVisible)

    val resizeOption = ResizeOption.entries[resizeIndex % ResizeOption.entries.size]

    BackHandler(enabled = showSettingsSheet) { showSettingsSheet = false }

    LaunchedEffect(showSettingsSheet) {
        onSettingsSheetVisibilityChange(showSettingsSheet)
    }
    DisposableEffect(Unit) {
        onDispose { onSettingsSheetVisibilityChange(false) }
    }

    // True Netflix immersive fullscreen system bars sync
    LaunchedEffect(controlsVisible, isLocked) {
        val window = activity?.window ?: return@LaunchedEffect
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        if (controlsVisible && !isLocked) {
            controller.show(WindowInsetsCompat.Type.systemBars())
        } else {
            controller.hide(WindowInsetsCompat.Type.systemBars())
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            activity?.window?.let { window ->
                val controller = WindowCompat.getInsetsController(window, window.decorView)
                controller.show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    val exoPlayer = remember(filePath, useHardwareAccel) {
        val trackSelector = DefaultTrackSelector(context).apply {
            parameters = buildUponParameters()
                .clearVideoSizeConstraints()
                .setMaxVideoSize(Int.MAX_VALUE, Int.MAX_VALUE)
                .setForceHighestSupportedBitrate(true)
                .setAllowVideoNonSeamlessAdaptiveness(true)
                .build()
        }

        val codecSelector = if (useHardwareAccel) {
            MediaCodecSelector.DEFAULT
        } else {
            MediaCodecSelector { mimeType, requiresSecureDecoder, requiresTunnelingDecoder ->
                val all = MediaCodecSelector.DEFAULT.getDecoderInfos(
                    mimeType,
                    requiresSecureDecoder,
                    requiresTunnelingDecoder,
                )
                val sw = all.filter { info ->
                    val name = info.name.lowercase()
                    name.startsWith("c2.android.") || name.startsWith("omx.google.") || info.softwareOnly
                }
                if (sw.isNotEmpty()) sw + (all - sw.toSet()) else all
            }
        }

        val renderersFactory = DefaultRenderersFactory(context)
            .setExtensionRendererMode(DefaultRenderersFactory.EXTENSION_RENDERER_MODE_ON)
            .setEnableDecoderFallback(true)
            .setAllowedVideoJoiningTimeMs(5000L)
            .setMediaCodecSelector(codecSelector)

        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(15_000, 60_000, 1_200, 2_500)
            .setPrioritizeTimeOverSizeThresholds(true)
            .build()

        val audioAttrs = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
            .build()

        ExoPlayer.Builder(context, renderersFactory)
            .setTrackSelector(trackSelector)
            .setLoadControl(loadControl)
            .setAudioAttributes(audioAttrs, true)
            .setHandleAudioBecomingNoisy(true)
            .build()
            .apply {
                videoScalingMode = C.VIDEO_SCALING_MODE_SCALE_TO_FIT
                setVideoChangeFrameRateStrategy(C.VIDEO_CHANGE_FRAME_RATE_STRATEGY_ONLY_IF_SEAMLESS)
                setMediaItem(MediaItem.fromUri(Uri.fromFile(File(filePath))))
                repeatMode = Player.REPEAT_MODE_ONE
                prepare()
                playWhenReady = true
            }
    }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onPlaybackStateChanged(state: Int) {
                isBuffering = state == Player.STATE_BUFFERING
                if (exoPlayer.duration > 0L) durationMs = exoPlayer.duration
            }

            override fun onVideoSizeChanged(videoSize: VideoSize) {
                if (videoSize.width > 0 && videoSize.height > 0) {
                    videoWidth = videoSize.width
                    videoHeight = videoSize.height
                }
            }

            override fun onTracksChanged(tracks: Tracks) {
                val aList = mutableListOf<SimpleTrackOption>()
                val sList = mutableListOf<SimpleTrackOption>()
                tracks.groups.forEach { group ->
                    if (group.type == C.TRACK_TYPE_AUDIO) {
                        for (i in 0 until group.length) {
                            val fmt = group.getTrackFormat(i)
                            val label = listOfNotNull(fmt.language?.uppercase(), fmt.label)
                                .joinToString(" · ")
                                .ifBlank { "Audio ${aList.size + 1}" }
                            aList.add(SimpleTrackOption(label, group, i, group.isTrackSelected(i)))
                        }
                    } else if (group.type == C.TRACK_TYPE_TEXT) {
                        for (i in 0 until group.length) {
                            val fmt = group.getTrackFormat(i)
                            val label = listOfNotNull(fmt.language?.uppercase(), fmt.label)
                                .joinToString(" · ")
                                .ifBlank { "Subtitle ${sList.size + 1}" }
                            sList.add(SimpleTrackOption(label, group, i, group.isTrackSelected(i)))
                        }
                    }
                }
                audioTracks = aList
                subtitleTracks = sList
            }

            override fun onPlayerError(error: PlaybackException) {
                if (useHardwareAccel && !didAutoFallback) {
                    didAutoFallback = true
                    onAutoSwitchSoftwareDecode()
                } else {
                    val ext = File(filePath).extension.lowercase()
                    val hint = if (ext in setOf("mkv", "webm", "avi", "mov")) {
                        " This file may use a codec your phone cannot decode. Convert it to MP4 (H.264) and try again."
                    } else {
                        ""
                    }
                    onPlaybackError(
                        (error.localizedMessage ?: "Playback error (${error.errorCodeName}).") + hint,
                    )
                }
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            exoPlayer.removeListener(listener)
            exoPlayer.release()
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    LaunchedEffect(playbackSpeed, isHoldSpeed2x) {
        exoPlayer.setPlaybackSpeed(if (isHoldSpeed2x) 2.0f else playbackSpeed)
    }
    LaunchedEffect(isLooping) {
        exoPlayer.repeatMode = if (isLooping) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
    }
    LaunchedEffect(isMuted) { exoPlayer.volume = if (isMuted) 0f else 1f }
    LaunchedEffect(isLocked) { onLockedChange(isLocked) }

    // Like a native player: controls come back when the user pauses.
    LaunchedEffect(isPlaying, isBuffering, isLocked) {
        if (!isPlaying && !isBuffering && !isLocked) {
            onControlsVisibilityChange(true)
        }
    }

    LaunchedEffect(exoPlayer, isSeeking) {
        while (true) {
            if (!isSeeking) {
                currentPosMs = exoPlayer.currentPosition.coerceAtLeast(0L)
                if (exoPlayer.duration > 0L) durationMs = exoPlayer.duration
            }
            delay(200L)
        }
    }

    LaunchedEffect(controlsVisible, isPlaying, isSeeking, showSettingsSheet, isHoldSpeed2x) {
        if (controlsVisible && isPlaying && !isSeeking && !showSettingsSheet && !isHoldSpeed2x) {
            delay(3600L)
            onControlsVisibilityChange(false)
        }
    }

    LaunchedEffect(doubleTapText) {
        if (doubleTapText != null) {
            delay(650L)
            doubleTapText = null
        }
    }
    LaunchedEffect(brightnessHud) {
        if (brightnessHud != null) {
            delay(750L)
            brightnessHud = null
        }
    }
    LaunchedEffect(volumeHud) {
        if (volumeHud != null) {
            delay(750L)
            volumeHud = null
        }
    }

    val playButtonScale by animateFloatAsState(
        targetValue = if (controlsVisible) 1f else 0.85f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "playScale",
    )

    fun seekBy(deltaMs: Long) {
        val limit = exoPlayer.duration.takeIf { it > 0L } ?: Long.MAX_VALUE
        val next = (exoPlayer.currentPosition + deltaMs).coerceIn(0L, limit)
        exoPlayer.seekTo(next)
        currentPosMs = next
    }

    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        // Native zero-copy SurfaceView hardware video renderer
        AndroidView(
            factory = { ctx ->
                (LayoutInflater.from(ctx).inflate(R.layout.player_surface_view, null, false) as PlayerView).apply {
                    player = exoPlayer
                    resizeMode = resizeOption.mode
                }
            },
            update = { view ->
                if (view.player !== exoPlayer) view.player = exoPlayer
                view.resizeMode = resizeOption.mode
            },
            modifier = Modifier.fillMaxSize(),
        )

        // One full-screen gesture layer. Single tap always toggles controls,
        // double tap seeks left/right (or plays/pauses in the middle).
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(isLocked) {
                    if (isLocked) return@pointerInput
                    val slop = viewConfiguration.touchSlop
                    var lastTapTime = 0L
                    var lastTapPos = Offset.Zero
                    var controlsBeforeTap = true

                    coroutineScope {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            val width = size.width.toFloat()
                            val startPos = down.position
                            var dragMode = 0 // 0 = none, 1 = seek, 2 = brightness, 3 = volume
                            var longPressFired = false

                            val longPressJob = launch {
                                delay(480L)
                                if (dragMode == 0) {
                                    longPressFired = true
                                    isHoldSpeed2x = true
                                }
                            }

                            var upChange: androidx.compose.ui.input.pointer.PointerInputChange? = null
                            var normalEnd = false
                            try {
                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                if (change.changedToUpIgnoreConsumed()) {
                                    upChange = change
                                    break
                                }
                                if (!change.pressed) break

                                val dx = change.position.x - startPos.x
                                val dy = change.position.y - startPos.y
                                if (dragMode == 0 && !longPressFired &&
                                    (abs(dx) > slop || abs(dy) > slop)
                                ) {
                                    longPressJob.cancel()
                                    dragMode = if (abs(dx) > abs(dy)) 1 else if (startPos.x < width / 2f) 2 else 3
                                    if (dragMode == 1) {
                                        isSeeking = true
                                        seekSliderMs = exoPlayer.currentPosition.coerceAtLeast(0L)
                                        swipeSeekDeltaMs = 0L
                                    }
                                }

                                val step = change.positionChange()
                                when (dragMode) {
                                    1 -> {
                                        swipeSeekDeltaMs += (step.x * 140f).toLong()
                                        val maxDur = durationMs.coerceAtLeast(1L)
                                        seekSliderMs = (exoPlayer.currentPosition + swipeSeekDeltaMs)
                                            .coerceIn(0L, maxDur)
                                    }
                                    2 -> {
                                        val updated = (currentBrightness - step.y / 480f).coerceIn(0.04f, 1f)
                                        currentBrightness = updated
                                        activity?.window?.let { window ->
                                            window.attributes = window.attributes.apply {
                                                screenBrightness = updated
                                            }
                                        }
                                        brightnessHud = updated
                                    }
                                    3 -> {
                                        audioManager?.let { manager ->
                                            val maxVol = manager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                                            volumeFloatAccumulator = (volumeFloatAccumulator - step.y / 480f).coerceIn(0f, 1f)
                                            val targetStep = (volumeFloatAccumulator * maxVol).toInt().coerceIn(0, maxVol)
                                            manager.setStreamVolume(AudioManager.STREAM_MUSIC, targetStep, 0)
                                            volumeHud = volumeFloatAccumulator
                                        }
                                    }
                                }
                                if (dragMode != 0) change.consume()
                            }
                            normalEnd = true
                            } finally {
                                if (!normalEnd) {
                                    longPressJob.cancel()
                                    if (longPressFired) isHoldSpeed2x = false
                                    if (dragMode == 1) {
                                        swipeSeekDeltaMs = 0L
                                        isSeeking = false
                                    }
                                }
                            }

                            longPressJob.cancel()
                            if (longPressFired) {
                                isHoldSpeed2x = false
                            } else if (dragMode == 1) {
                                if (abs(swipeSeekDeltaMs) > 600L) {
                                    exoPlayer.seekTo(seekSliderMs)
                                    currentPosMs = seekSliderMs
                                }
                                swipeSeekDeltaMs = 0L
                                isSeeking = false
                            } else if (dragMode == 0 && upChange != null) {
                                val upTime = upChange.uptimeMillis
                                val upPos = upChange.position
                                val isDoubleTap = lastTapTime != 0L &&
                                    (upTime - lastTapTime) < 320L &&
                                    (upPos - lastTapPos).getDistance() < 120.dp.toPx()

                                if (isDoubleTap) {
                                    lastTapTime = 0L
                                    onControlsVisibilityChange(controlsBeforeTap)
                                    when {
                                        upPos.x < width * 0.38f -> {
                                            seekBy(-10_000L)
                                            doubleTapText = "−10s"
                                        }
                                        upPos.x > width * 0.62f -> {
                                            seekBy(10_000L)
                                            doubleTapText = "+10s"
                                        }
                                        else -> {
                                            val wasPlaying = exoPlayer.isPlaying
                                            if (wasPlaying) exoPlayer.pause() else exoPlayer.play()
                                            doubleTapText = if (wasPlaying) "Paused" else "Playing"
                                        }
                                    }
                                } else {
                                    controlsBeforeTap = latestControlsVisible
                                    lastTapTime = upTime
                                    lastTapPos = upPos
                                    onControlsVisibilityChange(!latestControlsVisible)
                                }
                            }
                        }
                    }
                },
        )

        // Buffering overlay with custom cinematic loader
        AnimatedVisibility(
            visible = isBuffering && !isSeeking,
            enter = fadeIn(tween(160)),
            exit = fadeOut(tween(220)),
            modifier = Modifier.align(Alignment.Center),
        ) {
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = Color.Black.copy(alpha = 0.55f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
            ) {
                CinematicLoader(
                    label = "Buffering…",
                    modifier = Modifier.padding(horizontal = 26.dp, vertical = 22.dp),
                )
            }
        }

        // Hold-to-Speed 2× pill
        AnimatedVisibility(
            visible = isHoldSpeed2x,
            enter = fadeIn(tween(120)) + scaleIn(initialScale = 0.9f),
            exit = fadeOut(tween(150)) + scaleOut(targetScale = 0.9f),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 68.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = Color.Black.copy(alpha = 0.78f),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FastForward,
                        contentDescription = null,
                        tint = SHEET_ACCENT,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = "2× Speed",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White,
                    )
                }
            }
        }

        // Horizontal Swipe-to-Seek Live Preview Pill
        AnimatedVisibility(
            visible = isSeeking && abs(swipeSeekDeltaMs) > 600L,
            enter = fadeIn(tween(100)),
            exit = fadeOut(tween(140)),
            modifier = Modifier.align(Alignment.Center),
        ) {
            val deltaSign = if (swipeSeekDeltaMs >= 0) "+" else "−"
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color.Black.copy(alpha = 0.82f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.1f)),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = formatDuration(seekSliderMs),
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White,
                    )
                    Text(
                        text = "$deltaSign${formatDuration(abs(swipeSeekDeltaMs))}",
                        style = MaterialTheme.typography.labelMedium,
                        color = SHEET_ACCENT,
                    )
                }
            }
        }

        // Double-tap seek/play feedback pill
        AnimatedVisibility(
            visible = doubleTapText != null,
            enter = fadeIn(tween(120)) + scaleIn(initialScale = 0.82f),
            exit = fadeOut(tween(180)) + scaleOut(targetScale = 1.08f),
            modifier = Modifier.align(Alignment.Center),
        ) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = Color.Black.copy(alpha = 0.74f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.1f)),
            ) {
                Text(
                    text = doubleTapText ?: "",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = SHEET_ACCENT,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp),
                )
            }
        }

        // Vertical Brightness HUD
        AnimatedVisibility(
            visible = brightnessHud != null,
            enter = fadeIn(tween(100)),
            exit = fadeOut(tween(180)),
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 26.dp),
        ) {
            VerticalGaugeHud(
                fraction = brightnessHud ?: 0.5f,
                icon = Icons.Rounded.BrightnessMedium,
                accent = MaterialTheme.colorScheme.secondary,
            )
        }

        // Vertical Volume HUD
        AnimatedVisibility(
            visible = volumeHud != null,
            enter = fadeIn(tween(100)),
            exit = fadeOut(tween(180)),
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 26.dp),
        ) {
            VerticalGaugeHud(
                fraction = volumeHud ?: 0.5f,
                icon = Icons.AutoMirrored.Rounded.VolumeUp,
                accent = SHEET_ACCENT,
            )
        }

        // Locked Screen Minimal Unlock Chip
        if (isLocked) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 48.dp, end = 16.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color.Black.copy(alpha = 0.72f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) {
                        isLocked = false
                        onControlsVisibilityChange(true)
                    }
                    .padding(horizontal = 14.dp, vertical = 10.dp)
                    .testTag("player_unlock_button"),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = "Unlock player controls",
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = "Tap to Unlock",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White,
                    )
                }
            }
        }

        // Center Transport Controls
        AnimatedVisibility(
            visible = controlsVisible && !isLocked && !isBuffering && !isHoldSpeed2x && !(isSeeking && abs(swipeSeekDeltaMs) > 600L),
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(220)),
            modifier = Modifier.align(Alignment.Center),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(32.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.scale(playButtonScale),
            ) {
                IconButton(
                    onClick = { seekBy(-10_000L) },
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.45f)),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Replay10,
                        contentDescription = "Rewind 10 seconds",
                        tint = Color.White,
                        modifier = Modifier.size(30.dp),
                    )
                }

                IconButton(
                    onClick = {
                        if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                    },
                    modifier = Modifier
                        .size(74.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.95f))
                        .testTag("player_play_pause_button"),
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (isPlaying) "Pause" else "Play",
                        tint = Color.Black,
                        modifier = Modifier.size(40.dp),
                    )
                }

                IconButton(
                    onClick = { seekBy(10_000L) },
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.45f)),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Forward10,
                        contentDescription = "Forward 10 seconds",
                        tint = Color.White,
                        modifier = Modifier.size(30.dp),
                    )
                }
            }
        }

        // Bottom transport bar: clean primary controls + arrow for all extra options
        AnimatedVisibility(
            visible = controlsVisible && !isLocked,
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(240)),
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color(0xBB05070B), Color(0xEE05070B)),
                        ),
                    )
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
            ) {
                val shownPos = if (isSeeking) seekSliderMs else currentPosMs
                val remainingMs = (durationMs - shownPos).coerceAtLeast(0L)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = formatDuration(shownPos),
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White,
                    )
                    Text(
                        text = if (showRemainingTime && durationMs > 0L) {
                            "−${formatDuration(remainingMs)}"
                        } else {
                            formatDuration(durationMs)
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.78f),
                        modifier = Modifier.clickable { showRemainingTime = !showRemainingTime },
                    )
                }

                Slider(
                    value = shownPos.toFloat(),
                    onValueChange = { valMs ->
                        isSeeking = true
                        seekSliderMs = valMs.toLong()
                    },
                    onValueChangeFinished = {
                        exoPlayer.seekTo(seekSliderMs)
                        currentPosMs = seekSliderMs
                        isSeeking = false
                    },
                    valueRange = 0f..durationMs.coerceAtLeast(1L).toFloat(),
                    colors = SliderDefaults.colors(
                        thumbColor = SHEET_ACCENT,
                        activeTrackColor = SHEET_ACCENT,
                        inactiveTrackColor = Color.White.copy(alpha = 0.28f),
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(30.dp),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        IconButton(onClick = { if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play() }) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (isPlaying) "Pause" else "Play",
                                tint = Color.White,
                                modifier = Modifier.size(24.dp),
                            )
                        }
                        IconButton(onClick = { isMuted = !isMuted }) {
                            Icon(
                                imageVector = if (isMuted) {
                                    Icons.AutoMirrored.Rounded.VolumeOff
                                } else {
                                    Icons.AutoMirrored.Rounded.VolumeUp
                                },
                                contentDescription = if (isMuted) "Unmute" else "Mute",
                                tint = if (isMuted) MaterialTheme.colorScheme.secondary else Color.White,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(Color.White.copy(alpha = 0.10f))
                                .clickable { showSettingsSheet = true }
                                .padding(horizontal = 11.dp, vertical = 6.dp),
                        ) {
                            Text(
                                text = formatSpeed(if (isHoldSpeed2x) 2f else playbackSpeed),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = if (playbackSpeed != 1f) SHEET_ACCENT else Color.White,
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        IconButton(
                            onClick = { isLocked = true },
                            modifier = Modifier.size(40.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LockOpen,
                                contentDescription = "Lock controls",
                                tint = Color.White.copy(alpha = 0.9f),
                                modifier = Modifier.size(21.dp),
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(Color.White.copy(alpha = 0.12f))
                                .clickable { showSettingsSheet = true }
                                .padding(start = 10.dp, end = 14.dp, top = 8.dp, bottom = 8.dp)
                                .testTag("player_settings_button"),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ExpandLess,
                                    contentDescription = "Open player options",
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp),
                                )
                                Text(
                                    text = "Options",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = Color.White,
                                )
                            }
                        }
                    }
                }
            }
        }

        // All extra options live in a proper settings sheet, opened by the arrow.
        AnimatedVisibility(
            visible = showSettingsSheet,
            enter = fadeIn(tween(180)) + slideInVertically(tween(260)) { it / 4 },
            exit = fadeOut(tween(180)) + slideOutVertically(tween(220)) { it / 4 },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxSize(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.55f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) { showSettingsSheet = false },
                contentAlignment = Alignment.BottomCenter,
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight(0.88f)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {},
                        ),
                    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                    color = PLAYER_BG,
                    border = BorderStroke(1.dp, SHEET_BORDER),
                ) {
            PlayerSettingsSheet(
                playbackSpeed = playbackSpeed,
                onSpeedChange = { playbackSpeed = it },
                isLooping = isLooping,
                onLoopChange = { isLooping = it },
                audioTracks = audioTracks,
                subtitleTracks = subtitleTracks,
                onSelectAudio = { track ->
                    exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                        .buildUpon()
                        .setOverrideForType(
                            TrackSelectionOverride(track.group.mediaTrackGroup, track.trackIndex),
                        )
                        .build()
                },
                onSubtitlesOff = {
                    exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                        .buildUpon()
                        .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                        .build()
                },
                onSelectSubtitle = { track ->
                    exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                        .buildUpon()
                        .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                        .setOverrideForType(
                            TrackSelectionOverride(track.group.mediaTrackGroup, track.trackIndex),
                        )
                        .build()
                },
                resizeOption = resizeOption,
                onResizeChange = { option ->
                    resizeIndex = ResizeOption.entries.indexOf(option)
                },
                isLandscape = isLandscape,
                canUsePip = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && activity != null,
                onRotate = {
                    isLandscape = !isLandscape
                    activity?.requestedOrientation = if (isLandscape) {
                        ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                    } else {
                        ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                    }
                },
                onPip = {
                    val ratio = Rational(
                        videoWidth.coerceIn(1, 10000),
                        videoHeight.coerceIn(1, 10000),
                    )
                    runCatching {
                        activity?.enterPictureInPictureMode(
                            PictureInPictureParams.Builder()
                                .setAspectRatio(ratio)
                                .build(),
                        )
                    }
                },
                onCaptureFrame = { onCaptureFrame(exoPlayer.currentPosition) },
                onLock = {
                    showSettingsSheet = false
                    isLocked = true
                },
                onDismiss = { showSettingsSheet = false },
            )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlayerSettingsSheet(
    playbackSpeed: Float,
    onSpeedChange: (Float) -> Unit,
    isLooping: Boolean,
    onLoopChange: (Boolean) -> Unit,
    audioTracks: List<SimpleTrackOption>,
    subtitleTracks: List<SimpleTrackOption>,
    onSelectAudio: (SimpleTrackOption) -> Unit,
    onSubtitlesOff: () -> Unit,
    onSelectSubtitle: (SimpleTrackOption) -> Unit,
    resizeOption: ResizeOption,
    onResizeChange: (ResizeOption) -> Unit,
    isLandscape: Boolean,
    canUsePip: Boolean,
    onRotate: () -> Unit,
    onPip: () -> Unit,
    onCaptureFrame: () -> Unit,
    onLock: () -> Unit,
    onDismiss: () -> Unit,
) {
    var selectedAudioIndex by remember(audioTracks) {
        mutableIntStateOf(audioTracks.indexOfFirst { it.selected })
    }
    var selectedSubtitleIndex by remember(subtitleTracks) {
        mutableIntStateOf(subtitleTracks.indexOfFirst { it.selected })
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp)
            .navigationBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 10.dp),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .width(40.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color.White.copy(alpha = 0.25f)),
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Player settings",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = Color.White,
                    )
                    Text(
                        text = "Playback, tracks, display and tools",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.6f),
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(SHEET_ACCENT.copy(alpha = 0.16f))
                        .padding(horizontal = 11.dp, vertical = 5.dp),
                ) {
                    Text(
                        text = formatSpeed(playbackSpeed),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = SHEET_ACCENT,
                    )
                }
            }

            // ── Playback ─────────────────────────────────────────────
            SheetSection(title = "Playback") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Speed",
                        style = MaterialTheme.typography.titleSmall,
                        color = Color.White,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        listOf(0.25f, 0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f).forEach { sp ->
                            FilterChip(
                                selected = playbackSpeed == sp,
                                onClick = { onSpeedChange(sp) },
                                label = { Text(formatSpeed(sp)) },
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = Color.White.copy(alpha = 0.06f),
                                    labelColor = Color.White.copy(alpha = 0.85f),
                                    selectedContainerColor = SHEET_ACCENT.copy(alpha = 0.24f),
                                    selectedLabelColor = SHEET_ACCENT,
                                ),
                            )
                        }
                    }
                    HorizontalDivider(color = SHEET_BORDER)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Loop,
                                contentDescription = null,
                                tint = if (isLooping) SHEET_ACCENT else Color.White.copy(alpha = 0.55f),
                                modifier = Modifier.size(20.dp),
                            )
                            Column {
                                Text(
                                    text = "Loop video",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = Color.White,
                                )
                                Text(
                                    text = "Restart automatically when it ends",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.55f),
                                )
                            }
                        }
                        Switch(
                            checked = isLooping,
                            onCheckedChange = onLoopChange,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color(0xFF041E2F),
                                checkedTrackColor = SHEET_ACCENT,
                                uncheckedThumbColor = Color.White.copy(alpha = 0.7f),
                                uncheckedTrackColor = Color.White.copy(alpha = 0.16f),
                                uncheckedBorderColor = Color.Transparent,
                            ),
                        )
                    }
                }
            }

            // ── Audio ────────────────────────────────────────────────
            SheetSection(title = "Audio") {
                if (audioTracks.size > 1) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        audioTracks.forEachIndexed { index, track ->
                            ChoiceRow(
                                label = track.label,
                                selected = index == selectedAudioIndex,
                                onClick = {
                                    selectedAudioIndex = index
                                    onSelectAudio(track)
                                },
                            )
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = audioTracks.firstOrNull()?.label ?: "Default audio",
                                style = MaterialTheme.typography.bodyLarge,
                                color = Color.White,
                            )
                            Text(
                                text = "The best available track is selected automatically",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.55f),
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = SHEET_ACCENT.copy(alpha = 0.8f),
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }

            // ── Subtitles ────────────────────────────────────────────
            SheetSection(title = "Subtitles") {
                if (subtitleTracks.isEmpty()) {
                    Text(
                        text = "No subtitle tracks in this file",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.55f),
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        ChoiceRow(
                            label = "Off",
                            selected = selectedSubtitleIndex < 0,
                            onClick = {
                                selectedSubtitleIndex = -1
                                onSubtitlesOff()
                            },
                        )
                        subtitleTracks.forEachIndexed { index, track ->
                            ChoiceRow(
                                label = track.label,
                                selected = index == selectedSubtitleIndex,
                                onClick = {
                                    selectedSubtitleIndex = index
                                    onSelectSubtitle(track)
                                },
                            )
                        }
                    }
                }
            }

            // ── Display ──────────────────────────────────────────────
            SheetSection(title = "Display") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Aspect ratio",
                        style = MaterialTheme.typography.titleSmall,
                        color = Color.White,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ResizeOption.entries.forEach { option ->
                            FilterChip(
                                selected = resizeOption == option,
                                onClick = { onResizeChange(option) },
                                label = { Text(option.label) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.AspectRatio,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = Color.White.copy(alpha = 0.06f),
                                    labelColor = Color.White.copy(alpha = 0.85f),
                                    iconColor = Color.White.copy(alpha = 0.8f),
                                    selectedContainerColor = SHEET_ACCENT.copy(alpha = 0.24f),
                                    selectedLabelColor = SHEET_ACCENT,
                                    selectedLeadingIconColor = SHEET_ACCENT,
                                ),
                            )
                        }
                    }
                }
            }

            // ── Tools ────────────────────────────────────────────────
            SheetSection(title = "Tools") {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    ActionRow(
                        icon = Icons.Rounded.ScreenRotation,
                        label = if (isLandscape) "Switch to portrait" else "Switch to landscape",
                        onClick = onRotate,
                    )
                    if (canUsePip) {
                        ActionRow(
                            icon = Icons.Rounded.PictureInPictureAlt,
                            label = "Picture in picture",
                            onClick = {
                                onDismiss()
                                onPip()
                            },
                        )
                    }
                    ActionRow(
                        icon = Icons.Rounded.CameraAlt,
                        label = "Capture current frame",
                        onClick = {
                            onDismiss()
                            onCaptureFrame()
                        },
                        modifier = Modifier.testTag("player_capture_frame_button"),
                    )
                    ActionRow(
                        icon = Icons.Rounded.LockOpen,
                        label = "Lock screen controls",
                        onClick = onLock,
                    )
                }
            }
        }
}

@Composable
private fun SheetSection(
    title: String,
    content: @Composable () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title.uppercase(),
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = SHEET_ACCENT.copy(alpha = 0.85f),
            modifier = Modifier.padding(horizontal = 4.dp),
        )
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = SHEET_CARD,
            border = BorderStroke(1.dp, SHEET_BORDER),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
            ) {
                content()
            }
        }
    }
}

@Composable
private fun ChoiceRow(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = if (selected) Color.White else Color.White.copy(alpha = 0.78f),
            modifier = Modifier.weight(1f),
        )
        Icon(
            imageVector = if (selected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
            contentDescription = null,
            tint = if (selected) SHEET_ACCENT else Color.White.copy(alpha = 0.3f),
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
private fun ActionRow(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = SHEET_ACCENT,
            modifier = Modifier.size(20.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = Color.White,
        )
    }
}

@Composable
private fun VerticalGaugeHud(
    fraction: Float,
    icon: ImageVector,
    accent: Color,
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = Color.Black.copy(alpha = 0.72f),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(20.dp),
            )
            Box(
                modifier = Modifier
                    .width(5.dp)
                    .height(110.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color.White.copy(alpha = 0.22f)),
                contentAlignment = Alignment.BottomCenter,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight(fraction.coerceIn(0f, 1f))
                        .clip(RoundedCornerShape(999.dp))
                        .background(accent),
                )
            }
            Text(
                text = "${(fraction * 100).toInt()}",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White,
            )
        }
    }
}
