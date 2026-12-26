package com.example

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.FolderCopy
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.FolderCopy
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.model.JobStatus
import com.example.data.model.MediaKind
import com.example.data.model.OutputFormat
import com.example.ui.screens.ConvertScreen
import com.example.ui.screens.PreviewScreen
import com.example.ui.screens.QueueScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StudioScreen
import com.example.ui.screens.VaultScreen
import com.example.ui.state.FrameShiftViewModel
import com.example.ui.theme.FrameShiftTheme

enum class FrameShiftRoute(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    STUDIO("studio", "Studio", Icons.Rounded.Home, Icons.Outlined.Home),
    CONVERT("convert", "Convert", Icons.Rounded.SwapHoriz, Icons.Outlined.SwapHoriz),
    QUEUE("queue", "Queue", Icons.Rounded.Bolt, Icons.Outlined.Bolt),
    VAULT("vault", "Vault", Icons.Rounded.FolderCopy, Icons.Outlined.FolderCopy),
    SETTINGS("settings", "Settings", Icons.Rounded.Settings, Icons.Outlined.Settings),
}

class MainActivity : ComponentActivity() {
    private lateinit var viewModel: FrameShiftViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val vm: FrameShiftViewModel = viewModel(
                factory = FrameShiftViewModel.Factory(application),
            )
            viewModel = vm

            LaunchedEffect(Unit) {
                handleIncomingIntent(intent, vm)
            }

            val uiState by vm.uiState.collectAsStateWithLifecycle()

            FrameShiftTheme(themeMode = uiState.preferences.themeMode) {
                FrameShiftAppShell(vm = vm)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (::viewModel.isInitialized) {
            handleIncomingIntent(intent, viewModel)
        }
    }

    private fun handleIncomingIntent(intent: Intent?, vm: FrameShiftViewModel) {
        if (intent == null) return
        val uris = mutableListOf<Uri>()
        when (intent.action) {
            Intent.ACTION_VIEW -> intent.data?.let { uris.add(it) }
            Intent.ACTION_SEND -> {
                val streamUri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableExtra(Intent.EXTRA_STREAM)
                }
                streamUri?.let { uris.add(it) }
            }
            Intent.ACTION_SEND_MULTIPLE -> {
                val list = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableArrayListExtra(Intent.EXTRA_STREAM, Uri::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableArrayListExtra(Intent.EXTRA_STREAM)
                }
                list?.let { uris.addAll(it) }
            }
        }
        if (uris.isNotEmpty()) {
            vm.importUris(uris, openFirstInPreview = true)
            intent.action = Intent.ACTION_MAIN
        }
    }
}

@Composable
private fun FrameShiftAppShell(vm: FrameShiftViewModel) {
    val uiState by vm.uiState.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route ?: FrameShiftRoute.STUDIO.route
    val snackbarHostState = remember { SnackbarHostState() }

    val activeQueueCount = uiState.jobs.count {
        it.status == JobStatus.QUEUED.name || it.status == JobStatus.PROCESSING.name
    }

    LaunchedEffect(uiState.snackbarMessage) {
        val msg = uiState.snackbarMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            vm.clearSnackbar()
        }
    }

    // Zero-permission Android Photo Picker (multiple videos & images)
    val galleryPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 20),
    ) { uris ->
        if (uris.isNotEmpty()) {
            vm.importUris(uris)
        }
    }

    // Zero-permission Storage Access Framework picker (for MOV, HEIC, HEIF, arbitrary folders)
    val documentPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments(),
    ) { uris ->
        if (uris.isNotEmpty()) {
            vm.importUris(uris)
        }
    }

    val launchGalleryPicker: () -> Unit = {
        galleryPickerLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo),
        )
    }

    val launchDocumentPicker: () -> Unit = {
        documentPickerLauncher.launch(
            arrayOf(
                "video/*",
                "image/*",
                "video/quicktime",
                "image/heic",
                "image/heif",
            ),
        )
    }

    val navigateTo: (FrameShiftRoute) -> Unit = { dest ->
        if (currentRoute != dest.route) {
            navController.navigate(dest.route) {
                popUpTo(FrameShiftRoute.STUDIO.route) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    ) {
                        FrameShiftRoute.entries.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTo(dest) },
                                icon = {
                                    BadgedBox(
                                        badge = {
                                            if (dest == FrameShiftRoute.QUEUE && activeQueueCount > 0) {
                                                Badge { Text("$activeQueueCount") }
                                            }
                                        },
                                    ) {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = dest.label,
                                        )
                                    }
                                },
                                label = { Text(dest.label, maxLines = 1) },
                                modifier = Modifier.testTag("nav_${dest.route}"),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxHeight(),
                    ) {
                        FrameShiftRoute.entries.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTo(dest) },
                                icon = {
                                    BadgedBox(
                                        badge = {
                                            if (dest == FrameShiftRoute.QUEUE && activeQueueCount > 0) {
                                                Badge { Text("$activeQueueCount") }
                                            }
                                        },
                                    ) {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = dest.label,
                                        )
                                    }
                                },
                                label = { Text(dest.label, maxLines = 1) },
                                modifier = Modifier.testTag("rail_${dest.route}"),
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = FrameShiftRoute.STUDIO.route,
                        enterTransition = { fadeIn(animationSpec = tween(220)) },
                        exitTransition = { fadeOut(animationSpec = tween(180)) },
                        popEnterTransition = { fadeIn(animationSpec = tween(220)) },
                        popExitTransition = { fadeOut(animationSpec = tween(180)) },
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 840.dp),
                    ) {
                        composable(FrameShiftRoute.STUDIO.route) {
                            StudioScreen(
                                uiState = uiState,
                                onPickGallery = launchGalleryPicker,
                                onPickDocuments = launchDocumentPicker,
                                onOpenPreview = { vm.openMediaPreview(it) },
                                onToggleSelect = { vm.toggleSelectMedia(it) },
                                onQuickConvert = { item ->
                                    vm.selectSingleMedia(item.id)
                                    navigateTo(FrameShiftRoute.CONVERT)
                                },
                                onDeleteMedia = { vm.deleteMedia(it) },
                                onFilterChange = { vm.setStudioFilter(it) },
                                onGoToConvert = { navigateTo(FrameShiftRoute.CONVERT) },
                            )
                        }
                        composable(FrameShiftRoute.CONVERT.route) {
                            ConvertScreen(
                                uiState = uiState,
                                onPickDocuments = launchDocumentPicker,
                                onPickGallery = launchGalleryPicker,
                                onSelectAll = { vm.selectAllMedia() },
                                onClearSelection = { vm.clearSelection() },
                                onApplyPreset = { vm.applyPreset(it) },
                                onUpdateConfig = { vm.updateBatchConfig(it) },
                                onSaveCustomPreset = { name, kind, fmt, w, h, q, b ->
                                    vm.saveCustomPreset(name, kind, fmt, w, h, q, b)
                                },
                                onDeleteCustomPreset = { vm.deleteCustomPreset(it) },
                                onStartConversion = {
                                    vm.enqueueSelectedAndStart(startImmediately = true) {
                                        navigateTo(FrameShiftRoute.QUEUE)
                                    }
                                },
                            )
                        }
                        composable(FrameShiftRoute.QUEUE.route) {
                            QueueScreen(
                                uiState = uiState,
                                onStartQueue = { vm.startBatchQueue() },
                                onCancelActive = { vm.cancelActiveConversion() },
                                onClearFinished = { vm.clearFinishedJobs() },
                                onRetryJob = { vm.retryJob(it) },
                                onDeleteJob = { vm.deleteJob(it) },
                                onPreviewExport = { vm.openExportPreview(it) },
                                onSaveToGallery = { job ->
                                    val path = job.outputPath ?: return@QueueScreen
                                    val outFmt = OutputFormat.fromName(job.outputFormat)
                                    val kind = if (job.mediaKind == MediaKind.VIDEO.name) MediaKind.VIDEO else MediaKind.IMAGE
                                    vm.saveExportToGallery(path, job.outputName ?: job.sourceName, outFmt.mimeType, kind)
                                },
                                onShareExport = { job ->
                                    val path = job.outputPath ?: return@QueueScreen
                                    val outFmt = OutputFormat.fromName(job.outputFormat)
                                    vm.shareExport(path, outFmt.mimeType, job.outputName ?: job.sourceName)
                                },
                                onGoToConvert = { navigateTo(FrameShiftRoute.CONVERT) },
                            )
                        }
                        composable(FrameShiftRoute.VAULT.route) {
                            VaultScreen(
                                uiState = uiState,
                                onFilterChange = { vm.setVaultFilter(it) },
                                onPreviewExport = { vm.openExportPreview(it) },
                                onSaveToGallery = { job ->
                                    val path = job.outputPath ?: return@VaultScreen
                                    val outFmt = OutputFormat.fromName(job.outputFormat)
                                    val kind = if (job.mediaKind == MediaKind.VIDEO.name) MediaKind.VIDEO else MediaKind.IMAGE
                                    vm.saveExportToGallery(path, job.outputName ?: job.sourceName, outFmt.mimeType, kind)
                                },
                                onShareExport = { job ->
                                    val path = job.outputPath ?: return@VaultScreen
                                    val outFmt = OutputFormat.fromName(job.outputFormat)
                                    vm.shareExport(path, outFmt.mimeType, job.outputName ?: job.sourceName)
                                },
                                onDeleteExport = { vm.deleteJob(it) },
                                onGoToStudio = { navigateTo(FrameShiftRoute.STUDIO) },
                            )
                        }
                        composable(FrameShiftRoute.SETTINGS.route) {
                            SettingsScreen(
                                uiState = uiState,
                                onThemeModeChange = { vm.setThemeMode(it) },
                                onHardwareAccelChange = { vm.setHardwareAcceleration(it) },
                                onPreserveMetadataChange = { vm.setPreserveMetadata(it) },
                                onAutoSaveGalleryChange = { vm.setAutoSaveToGallery(it) },
                                onRemoveAudioDefaultChange = { vm.setRemoveAudioDefault(it) },
                                onDefaultVideoFormatChange = { vm.setDefaultVideoFormat(it) },
                                onDefaultImageFormatChange = { vm.setDefaultImageFormat(it) },
                                onDefaultQualityChange = { vm.setDefaultQuality(it) },
                                onWipeAllData = { vm.wipeAllLocalData() },
                            )
                        }
                    }
                }
            }
        }

        // Full-screen Preview Player / Zoomable Image Viewer Overlay
        AnimatedVisibility(
            visible = uiState.previewTarget != null,
            enter = fadeIn(tween(240)) + scaleIn(initialScale = 0.96f, animationSpec = tween(240)),
            exit = fadeOut(tween(200)) + scaleOut(targetScale = 0.96f, animationSpec = tween(200)),
        ) {
            uiState.previewTarget?.let { target ->
                PreviewScreen(
                    target = target,
                    useHardwareAccel = uiState.preferences.hardwareAcceleration,
                    onToggleHardwareAccel = { enabled ->
                        vm.setHardwareAcceleration(enabled)
                        vm.showMessage(
                            if (enabled) "Switched to Hardware GPU Decode"
                            else "Switched to Software Safe Decode",
                        )
                    },
                    onClose = { vm.closePreview() },
                    onConvertNow = { mediaId ->
                        vm.closePreview()
                        vm.selectSingleMedia(mediaId)
                        navigateTo(FrameShiftRoute.CONVERT)
                    },
                    onSaveToGallery = { t ->
                        vm.saveExportToGallery(t.filePath, t.title, t.mimeType, t.mediaKind)
                    },
                    onShare = { t ->
                        vm.shareExport(t.filePath, t.mimeType, t.title)
                    },
                    onCaptureFrame = { t, posMs ->
                        vm.captureFrame(t, posMs)
                    },
                    onPlaybackError = { err ->
                        vm.showMessage(err)
                    },
                )
            }
        }
    }
}
