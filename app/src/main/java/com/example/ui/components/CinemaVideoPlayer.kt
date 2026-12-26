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
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.BrightnessMedium
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Loop
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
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
import kotlinx.coroutines.delay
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
    var showSpeedMenu by remember { mutableStateOf(false) }
    var showTracksMenu by remember { mutableStateOf(false) }
    var isLooping by remember { mutableStateOf(true) }
    var isMuted by remember { mutableStateOf(false) }
    var isLocked by remember { mutableStateOf(false) }
    var isLandscape by remember { mutableStateOf(false) }
    var resizeIndex by remember { mutableIntStateOf(0) }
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

    val resizeOption = ResizeOption.entries[resizeIndex % ResizeOption.entries.size]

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
                    onPlaybackError(
                        error.localizedMessage ?: "Playback error (${error.errorCodeName}).",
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

    LaunchedEffect(exoPlayer, isSeeking) {
        while (true) {
            if (!isSeeking) {
                currentPosMs = exoPlayer.currentPosition.coerceAtLeast(0L)
                if (exoPlayer.duration > 0L) durationMs = exoPlayer.duration
            }
            delay(200L)
        }
    }

    LaunchedEffect(controlsVisible, isPlaying, isSeeking, showSpeedMenu, showTracksMenu) {
        if (controlsVisible && isPlaying && !isSeeking && !showSpeedMenu && !showTracksMenu) {
            delay(3200L)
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
    val trackHeight by animateDpAsState(
        targetValue = if (isSeeking) 8.dp else 4.dp,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "trackHeight",
    )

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

        // Full-screen smooth gesture layer
        Row(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(isLocked) {
                    if (isLocked) return@pointerInput
                    detectHorizontalDragGestures(
                        onDragStart = {
                            isSeeking = true
                            seekSliderMs = exoPlayer.currentPosition.coerceAtLeast(0L)
                            swipeSeekDeltaMs = 0L
                        },
                        onHorizontalDrag = { _, dragAmount ->
                            val delta = (dragAmount * 140f).toLong()
                            swipeSeekDeltaMs += delta
                            val maxDur = durationMs.coerceAtLeast(1L)
                            seekSliderMs = (exoPlayer.currentPosition + swipeSeekDeltaMs).coerceIn(0L, maxDur)
                        },
                        onDragEnd = {
                            if (abs(swipeSeekDeltaMs) > 600L) {
                                exoPlayer.seekTo(seekSliderMs)
                                currentPosMs = seekSliderMs
                            }
                            swipeSeekDeltaMs = 0L
                            isSeeking = false
                        },
                        onDragCancel = {
                            swipeSeekDeltaMs = 0L
                            isSeeking = false
                        },
                    )
                },
        ) {
            // Left half: tap, double-tap -10s, hold 2x, vertical swipe brightness
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .pointerInput(isLocked) {
                        detectTapGestures(
                            onTap = {
                                if (!isLocked) onControlsVisibilityChange(!controlsVisible)
                            },
                            onDoubleTap = {
                                if (isLocked) return@detectTapGestures
                                val next = (exoPlayer.currentPosition - 10_000L).coerceAtLeast(0L)
                                exoPlayer.seekTo(next)
                                currentPosMs = next
                                doubleTapText = "−10s"
                            },
                            onLongPress = {
                                if (!isLocked) isHoldSpeed2x = true
                            },
                            onPress = {
                                tryAwaitRelease()
                                isHoldSpeed2x = false
                            },
                        )
                    }
                    .pointerInput(isLocked) {
                        if (isLocked) return@pointerInput
                        detectVerticalDragGestures { _, dragAmount ->
                            val delta = -dragAmount / 480f
                            val updated = (currentBrightness + delta).coerceIn(0.04f, 1f)
                            currentBrightness = updated
                            activity?.window?.attributes = activity.window.attributes.apply {
                                screenBrightness = updated
                            }
                            brightnessHud = updated
                        }
                    },
            )
            // Right half: tap, double-tap +10s, hold 2x, vertical swipe volume
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .pointerInput(isLocked) {
                        detectTapGestures(
                            onTap = {
                                if (!isLocked) onControlsVisibilityChange(!controlsVisible)
                            },
                            onDoubleTap = {
                                if (isLocked) return@detectTapGestures
                                val limit = exoPlayer.duration.takeIf { it > 0L } ?: Long.MAX_VALUE
                                val next = (exoPlayer.currentPosition + 10_000L).coerceAtMost(limit)
                                exoPlayer.seekTo(next)
                                currentPosMs = next
                                doubleTapText = "+10s"
                            },
                            onLongPress = {
                                if (!isLocked) isHoldSpeed2x = true
                            },
                            onPress = {
                                tryAwaitRelease()
                                isHoldSpeed2x = false
                            },
                        )
                    }
                    .pointerInput(isLocked) {
                        if (isLocked || audioManager == null) return@pointerInput
                        detectVerticalDragGestures { _, dragAmount ->
                            val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                            volumeFloatAccumulator = (volumeFloatAccumulator - dragAmount / 480f).coerceIn(0f, 1f)
                            val targetStep = (volumeFloatAccumulator * maxVol).toInt().coerceIn(0, maxVol)
                            audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, targetStep, 0)
                            volumeHud = volumeFloatAccumulator
                        }
                    },
            )
        }

        // Buffering spinner
        if (isBuffering && !isSeeking) {
            CircularProgressIndicator(
                color = MaterialTheme.colorScheme.primary,
                strokeWidth = 3.dp,
                modifier = Modifier.align(Alignment.Center),
            )
        }

        // Hold-to-Speed 2× Netflix pill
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
                        tint = MaterialTheme.colorScheme.primary,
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
                shape = RoundedCornerShape(16.dp),
                color = Color.Black.copy(alpha = 0.80f),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 22.dp, vertical = 12.dp),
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
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }

        // Double-tap seek feedback pill
        AnimatedVisibility(
            visible = doubleTapText != null,
            enter = fadeIn(tween(120)) + scaleIn(initialScale = 0.82f),
            exit = fadeOut(tween(180)) + scaleOut(targetScale = 1.08f),
            modifier = Modifier.align(Alignment.Center),
        ) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = Color.Black.copy(alpha = 0.72f),
            ) {
                Text(
                    text = doubleTapText ?: "",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp),
                )
            }
        }

        // Sleek vertical Brightness HUD (Left drag shows on right side for thumb visibility)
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

        // Sleek vertical Volume HUD (Right drag shows on left side for thumb visibility)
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
                accent = MaterialTheme.colorScheme.primary,
            )
        }

        // Locked Screen Minimal Unlock Chip
        if (isLocked) {
            Surface(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 48.dp, end = 16.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) {
                        isLocked = false
                        onControlsVisibilityChange(true)
                    }
                    .testTag("player_unlock_button"),
                shape = RoundedCornerShape(999.dp),
                color = Color.Black.copy(alpha = 0.72f),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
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

        // Center Netflix Transport Controls
        AnimatedVisibility(
            visible = controlsVisible && !isLocked && !isHoldSpeed2x && !(isSeeking && abs(swipeSeekDeltaMs) > 600L),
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
                    onClick = {
                        val next = (exoPlayer.currentPosition - 10_000L).coerceAtLeast(0L)
                        exoPlayer.seekTo(next)
                        currentPosMs = next
                    },
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.42f)),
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
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.94f))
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
                    onClick = {
                        val limit = exoPlayer.duration.takeIf { it > 0L } ?: Long.MAX_VALUE
                        val next = (exoPlayer.currentPosition + 10_000L).coerceAtMost(limit)
                        exoPlayer.seekTo(next)
                        currentPosMs = next
                    },
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.42f)),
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

        // Bottom Netflix Scrubber + Clean Icon Bar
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
                            colors = listOf(Color.Transparent, Color(0xBB05070B), Color(0xEB05070B)),
                        ),
                    )
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
            ) {
                // Timecodes + sleek animated scrubber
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
                        thumbColor = MaterialTheme.colorScheme.primary,
                        activeTrackColor = MaterialTheme.colorScheme.primary,
                        inactiveTrackColor = Color.White.copy(alpha = 0.28f),
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(32.dp.coerceAtLeast(trackHeight)),
                )

                // Clean single-row cinema utilities
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = { isMuted = !isMuted }) {
                        Icon(
                            imageVector = if (isMuted) {
                                Icons.AutoMirrored.Rounded.VolumeOff
                            } else {
                                Icons.AutoMirrored.Rounded.VolumeUp
                            },
                            contentDescription = if (isMuted) "Unmute" else "Mute",
                            tint = if (isMuted) MaterialTheme.colorScheme.secondary else Color.White,
                            modifier = Modifier.size(21.dp),
                        )
                    }

                    // Speed Menu
                    Box {
                        IconButton(onClick = { showSpeedMenu = true }) {
                            Icon(
                                imageVector = Icons.Rounded.Speed,
                                contentDescription = "Playback speed",
                                tint = if (playbackSpeed != 1f) MaterialTheme.colorScheme.primary else Color.White,
                                modifier = Modifier.size(21.dp),
                            )
                        }
                        DropdownMenu(
                            expanded = showSpeedMenu,
                            onDismissRequest = { showSpeedMenu = false },
                        ) {
                            listOf(0.25f, 0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f).forEach { sp ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = "${sp}×",
                                            color = if (playbackSpeed == sp) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.onSurface
                                            },
                                        )
                                    },
                                    onClick = {
                                        playbackSpeed = sp
                                        showSpeedMenu = false
                                    },
                                )
                            }
                        }
                    }

                    // Audio & Subtitle Tracks (shown when multiple tracks exist!)
                    if (audioTracks.size > 1 || subtitleTracks.isNotEmpty()) {
                        Box {
                            IconButton(onClick = { showTracksMenu = true }) {
                                Icon(
                                    imageVector = Icons.Rounded.Subtitles,
                                    contentDescription = "Audio and subtitles",
                                    tint = Color.White,
                                    modifier = Modifier.size(21.dp),
                                )
                            }
                            DropdownMenu(
                                expanded = showTracksMenu,
                                onDismissRequest = { showTracksMenu = false },
                            ) {
                                audioTracks.forEach { t ->
                                    DropdownMenuItem(
                                        text = { Text("Audio: ${t.label}${if (t.selected) " ✓" else ""}") },
                                        onClick = {
                                            exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                                                .buildUpon()
                                                .setOverrideForType(
                                                    TrackSelectionOverride(t.group.mediaTrackGroup, t.trackIndex),
                                                )
                                                .build()
                                            showTracksMenu = false
                                        },
                                    )
                                }
                                if (subtitleTracks.isNotEmpty()) {
                                    DropdownMenuItem(
                                        text = { Text("Subtitles: Off") },
                                        onClick = {
                                            exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                                                .buildUpon()
                                                .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                                                .build()
                                            showTracksMenu = false
                                        },
                                    )
                                    subtitleTracks.forEach { s ->
                                        DropdownMenuItem(
                                            text = { Text("Sub: ${s.label}${if (s.selected) " ✓" else ""}") },
                                            onClick = {
                                                exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                                                    .buildUpon()
                                                    .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                                                    .setOverrideForType(
                                                        TrackSelectionOverride(s.group.mediaTrackGroup, s.trackIndex),
                                                    )
                                                    .build()
                                                showTracksMenu = false
                                            },
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Aspect Fit / Zoom / Stretch
                    IconButton(onClick = { resizeIndex++ }) {
                        Icon(
                            imageVector = Icons.Rounded.AspectRatio,
                            contentDescription = "Aspect mode: ${resizeOption.label}",
                            tint = if (resizeOption != ResizeOption.FIT) MaterialTheme.colorScheme.primary else Color.White,
                            modifier = Modifier.size(21.dp),
                        )
                    }

                    // Sharp Full-Res Frame Snapshot
                    IconButton(
                        onClick = { onCaptureFrame(exoPlayer.currentPosition) },
                        modifier = Modifier.testTag("player_capture_frame_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CameraAlt,
                            contentDescription = "Capture full-resolution frame",
                            tint = Color.White,
                            modifier = Modifier.size(21.dp),
                        )
                    }

                    // Loop
                    IconButton(onClick = { isLooping = !isLooping }) {
                        Icon(
                            imageVector = Icons.Rounded.Loop,
                            contentDescription = "Loop",
                            tint = if (isLooping) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.55f),
                            modifier = Modifier.size(21.dp),
                        )
                    }

                    // Lock Controls
                    IconButton(onClick = { isLocked = true }) {
                        Icon(
                            imageVector = Icons.Rounded.LockOpen,
                            contentDescription = "Lock controls",
                            tint = Color.White,
                            modifier = Modifier.size(21.dp),
                        )
                    }

                    // Picture-in-Picture
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && activity != null) {
                        IconButton(
                            onClick = {
                                val ratio = Rational(
                                    videoWidth.coerceIn(1, 10000),
                                    videoHeight.coerceIn(1, 10000),
                                )
                                runCatching {
                                    activity.enterPictureInPictureMode(
                                        PictureInPictureParams.Builder()
                                            .setAspectRatio(ratio)
                                            .build(),
                                    )
                                }
                            },
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PictureInPictureAlt,
                                contentDescription = "Picture in picture",
                                tint = Color.White,
                                modifier = Modifier.size(21.dp),
                            )
                        }
                    }

                    // Landscape / Portrait Rotate
                    IconButton(
                        onClick = {
                            isLandscape = !isLandscape
                            activity?.requestedOrientation = if (isLandscape) {
                                ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                            } else {
                                ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                            }
                        },
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ScreenRotation,
                            contentDescription = "Rotate orientation",
                            tint = if (isLandscape) MaterialTheme.colorScheme.primary else Color.White,
                            modifier = Modifier.size(21.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VerticalGaugeHud(
    fraction: Float,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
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
