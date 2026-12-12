package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Redo
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.FlipToBack
import androidx.compose.material.icons.outlined.FlipToFront
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.StickyNote2
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material.icons.outlined.ViewCarousel
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.LayerType
import com.example.ui.components.AiCopyInspectorPanel
import com.example.ui.components.CanvasInspectorPanel
import com.example.ui.components.ExportProgressDialog
import com.example.ui.components.PanoramicArtboard
import com.example.ui.components.PhotoInspectorPanel
import com.example.ui.components.SlidesInspectorPanel
import com.example.ui.components.StickerInspectorPanel
import com.example.ui.components.SwipePreviewDialog
import com.example.ui.components.TextInspectorPanel
import com.example.viewmodel.EditorToolTab
import com.example.viewmodel.EditorViewModel
import com.example.viewmodel.SyncStatus
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditorScreen(
    viewModel: EditorViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    val project by viewModel.project.collectAsStateWithLifecycle()
    val selectedLayerId by viewModel.selectedLayerId.collectAsStateWithLifecycle()
    val activeTool by viewModel.activeTool.collectAsStateWithLifecycle()
    val activeSlideIndex by viewModel.activeSlideIndex.collectAsStateWithLifecycle()
    val showSeamGuides by viewModel.showSeamGuides.collectAsStateWithLifecycle()
    val syncStatus by viewModel.syncStatus.collectAsStateWithLifecycle()
    val canUndo by viewModel.canUndo.collectAsStateWithLifecycle()
    val canRedo by viewModel.canRedo.collectAsStateWithLifecycle()
    val aiCopyState by viewModel.aiCopyState.collectAsStateWithLifecycle()
    val exportState by viewModel.exportState.collectAsStateWithLifecycle()

    val selectedLayer = remember(project.layers, selectedLayerId) {
        project.layers.firstOrNull { it.id == selectedLayerId }
    }

    val canvasScrollState = rememberScrollState()
    val snackbarHostState = remember { SnackbarHostState() }

    var showSwipePreview by remember { mutableStateOf(false) }
    var showRenameDialog by remember { mutableStateOf(false) }
    var replaceSelectedOnPick by remember { mutableStateOf(false) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            if (replaceSelectedOnPick && selectedLayer?.type == LayerType.PHOTO) {
                viewModel.updateSelectedLayer {
                    it.copy(localUri = uri.toString(), assetKey = null)
                }
            } else {
                viewModel.addPhotoLayer(localUri = uri.toString())
            }
        }
    }

    val exitEditor: () -> Unit = {
        viewModel.saveNow(onComplete = onBack)
    }

    BackHandler(onBack = exitEditor)

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                ),
                navigationIcon = {
                    IconButton(
                        onClick = exitEditor,
                        modifier = Modifier.testTag("editor_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back to gallery")
                    }
                },
                title = {
                    Column(
                        modifier = Modifier
                            .clickable { showRenameDialog = true }
                            .padding(vertical = 2.dp)
                    ) {
                        Text(
                            text = project.title,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = if (syncStatus == SyncStatus.SAVED) Icons.Outlined.CloudDone else Icons.Outlined.CloudSync,
                                contentDescription = null,
                                tint = when (syncStatus) {
                                    SyncStatus.SAVED -> MaterialTheme.colorScheme.tertiary
                                    SyncStatus.SAVING -> MaterialTheme.colorScheme.onSurfaceVariant
                                    SyncStatus.ERROR -> MaterialTheme.colorScheme.error
                                },
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = when (syncStatus) {
                                    SyncStatus.SAVED -> "SYNCED · ${project.aspectRatioEnum.shortLabel}"
                                    SyncStatus.SAVING -> "SAVING..."
                                    SyncStatus.ERROR -> "SYNC RETRY"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                actions = {
                    IconButton(
                        onClick = viewModel::undo,
                        enabled = canUndo,
                        modifier = Modifier.testTag("editor_undo_button")
                    ) {
                        Icon(Icons.AutoMirrored.Outlined.Undo, contentDescription = "Undo")
                    }
                    IconButton(
                        onClick = viewModel::redo,
                        enabled = canRedo,
                        modifier = Modifier.testTag("editor_redo_button")
                    ) {
                        Icon(Icons.AutoMirrored.Outlined.Redo, contentDescription = "Redo")
                    }
                    IconButton(
                        onClick = { showSwipePreview = true },
                        modifier = Modifier.testTag("swipe_preview_button")
                    ) {
                        Icon(Icons.Outlined.PlayArrow, contentDescription = "Swipe preview")
                    }
                    IconButton(
                        onClick = { viewModel.exportProjectSlides(context) },
                        modifier = Modifier.testTag("export_slides_button")
                    ) {
                        Icon(
                            Icons.Outlined.Download,
                            contentDescription = "Export slides",
                            tint = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
            )
        },
        bottomBar = {
            EditorBottomToolDock(
                activeTool = activeTool,
                onSelectTool = viewModel::selectTool
            )
        }
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            val isWide = maxWidth >= 720.dp
            val artboardSlideWidth = when {
                isWide -> 230.dp
                project.aspectRatioEnum == com.example.model.AspectRatioOption.STORY_9_16 -> 165.dp
                project.aspectRatioEnum == com.example.model.AspectRatioOption.SQUARE_1_1 -> 236.dp
                else -> 212.dp
            }

            val jumpToSlide: (Int) -> Unit = { idx ->
                viewModel.setActiveSlide(idx)
                scope.launch {
                    val targetPx = with(density) { (artboardSlideWidth * idx).roundToPx() }
                    canvasScrollState.animateScrollTo(targetPx)
                }
            }

            val launchPhotoPicker: (Boolean) -> Unit = { replace ->
                replaceSelectedOnPick = replace
                photoPickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            }

            if (isWide) {
                Row(modifier = Modifier.fillMaxSize()) {
                    Column(
                        modifier = Modifier
                            .weight(1.3f)
                            .fillMaxHeight()
                            .background(MaterialTheme.colorScheme.surfaceContainerLow),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(canvasScrollState)
                                .padding(24.dp)
                        ) {
                            PanoramicArtboard(
                                project = project,
                                slideWidthDp = artboardSlideWidth,
                                interactive = true,
                                showSeamGuides = showSeamGuides,
                                selectedLayerId = selectedLayerId,
                                onSelectLayer = viewModel::selectLayer,
                                onDragStart = viewModel::snapshotForDragUndo,
                                onDragLayer = viewModel::moveLayerBy,
                                modifier = Modifier.clip(RoundedCornerShape(8.dp))
                            )
                        }
                        if (selectedLayer != null) {
                            SelectedLayerActionStrip(viewModel = viewModel)
                        }
                    }

                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .weight(0.9f)
                            .fillMaxHeight()
                    ) {
                        InspectorContentRouter(
                            activeTool = activeTool,
                            project = project,
                            selectedLayer = selectedLayer,
                            activeSlideIndex = activeSlideIndex,
                            showSeamGuides = showSeamGuides,
                            aiCopyState = aiCopyState,
                            viewModel = viewModel,
                            onPickPhoto = launchPhotoPicker,
                            onJumpToSlide = jumpToSlide,
                            onShowSnackbar = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } }
                        )
                    }
                }
            } else {
                Column(modifier = Modifier.fillMaxSize()) {
                    // Panoramic Canvas Gallery Tray
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1.12f)
                            .background(MaterialTheme.colorScheme.surfaceContainerLow),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(canvasScrollState)
                                .padding(horizontal = 20.dp, vertical = 14.dp)
                        ) {
                            PanoramicArtboard(
                                project = project,
                                slideWidthDp = artboardSlideWidth,
                                interactive = true,
                                showSeamGuides = showSeamGuides,
                                selectedLayerId = selectedLayerId,
                                onSelectLayer = viewModel::selectLayer,
                                onDragStart = viewModel::snapshotForDragUndo,
                                onDragLayer = viewModel::moveLayerBy,
                                modifier = Modifier.clip(RoundedCornerShape(8.dp))
                            )
                        }
                    }

                    // Selected layer quick order/duplicate/delete strip
                    if (selectedLayer != null) {
                        SelectedLayerActionStrip(viewModel = viewModel)
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    // Contextual Inspector Sheet
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(0.88f)
                    ) {
                        InspectorContentRouter(
                            activeTool = activeTool,
                            project = project,
                            selectedLayer = selectedLayer,
                            activeSlideIndex = activeSlideIndex,
                            showSeamGuides = showSeamGuides,
                            aiCopyState = aiCopyState,
                            viewModel = viewModel,
                            onPickPhoto = launchPhotoPicker,
                            onJumpToSlide = jumpToSlide,
                            onShowSnackbar = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } }
                        )
                    }
                }
            }
        }
    }

    if (showSwipePreview) {
        SwipePreviewDialog(
            project = project,
            onDismiss = { showSwipePreview = false }
        )
    }

    ExportProgressDialog(
        state = exportState,
        onDismiss = viewModel::resetExportState
    )

    if (showRenameDialog) {
        var draftTitle by remember(project.title) { mutableStateOf(project.title) }
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Rename Carousel", style = MaterialTheme.typography.headlineSmall) },
            text = {
                OutlinedTextField(
                    value = draftTitle,
                    onValueChange = { draftTitle = it.take(100) },
                    label = { Text("Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.updateTitle(draftTitle)
                    showRenameDialog = false
                }) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showRenameDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun InspectorContentRouter(
    activeTool: EditorToolTab,
    project: com.example.model.CarouselProject,
    selectedLayer: com.example.model.CanvasLayer?,
    activeSlideIndex: Int,
    showSeamGuides: Boolean,
    aiCopyState: com.example.viewmodel.AiCopyUiState,
    viewModel: EditorViewModel,
    onPickPhoto: (replaceSelected: Boolean) -> Unit,
    onJumpToSlide: (Int) -> Unit,
    onShowSnackbar: (String) -> Unit
) {
    when (activeTool) {
        EditorToolTab.SLIDES -> SlidesInspectorPanel(
            project = project,
            activeSlideIndex = activeSlideIndex,
            showSeamGuides = showSeamGuides,
            viewModel = viewModel,
            onPickPhoto = { onPickPhoto(false) },
            onJumpToSlide = onJumpToSlide
        )
        EditorToolTab.PHOTOS -> PhotoInspectorPanel(
            selectedPhoto = selectedLayer?.takeIf { it.type == LayerType.PHOTO },
            viewModel = viewModel,
            onPickPhoto = onPickPhoto
        )
        EditorToolTab.TEXT -> TextInspectorPanel(
            selectedText = selectedLayer?.takeIf { it.type == LayerType.TEXT },
            viewModel = viewModel
        )
        EditorToolTab.STICKERS -> StickerInspectorPanel(
            selectedSticker = selectedLayer?.takeIf { it.type == LayerType.STICKER },
            viewModel = viewModel
        )
        EditorToolTab.CANVAS -> CanvasInspectorPanel(
            project = project,
            viewModel = viewModel
        )
        EditorToolTab.AI_COPY -> AiCopyInspectorPanel(
            slideCount = project.slideCount,
            state = aiCopyState,
            onGenerate = viewModel::generateAiCopy,
            onApplyToSlides = { result, hook ->
                viewModel.applyAiCopyToSlides(result, hook)
                onShowSnackbar("Applied AI copy across ${project.slideCount} slides")
            },
            onCaptionCopied = onShowSnackbar
        )
    }
}

@Composable
private fun SelectedLayerActionStrip(viewModel: EditorViewModel) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = viewModel::bringSelectedForward) {
                Icon(Icons.Outlined.FlipToFront, contentDescription = "Bring forward", modifier = Modifier.size(20.dp))
            }
            IconButton(onClick = viewModel::sendSelectedBackward) {
                Icon(Icons.Outlined.FlipToBack, contentDescription = "Send backward", modifier = Modifier.size(20.dp))
            }
            IconButton(onClick = viewModel::duplicateSelectedLayer) {
                Icon(Icons.Outlined.ContentCopy, contentDescription = "Duplicate layer", modifier = Modifier.size(20.dp))
            }
            IconButton(
                onClick = viewModel::deleteSelectedLayer,
                modifier = Modifier.testTag("delete_layer_button")
            ) {
                Icon(
                    Icons.Outlined.DeleteOutline,
                    contentDescription = "Delete layer",
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun EditorBottomToolDock(
    activeTool: EditorToolTab,
    onSelectTool: (EditorToolTab) -> Unit
) {
    val toolItems: List<Pair<EditorToolTab, ImageVector>> = listOf(
        EditorToolTab.SLIDES to Icons.Outlined.ViewCarousel,
        EditorToolTab.PHOTOS to Icons.Outlined.PhotoLibrary,
        EditorToolTab.TEXT to Icons.Outlined.TextFields,
        EditorToolTab.STICKERS to Icons.Outlined.StickyNote2,
        EditorToolTab.CANVAS to Icons.Outlined.Palette,
        EditorToolTab.AI_COPY to Icons.Outlined.AutoAwesome
    )

    Surface(
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            toolItems.forEach { (tab, icon) ->
                val selected = tab == activeTool
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            if (selected) MaterialTheme.colorScheme.surfaceContainer else MaterialTheme.colorScheme.surface
                        )
                        .clickable { onSelectTool(tab) }
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                        .testTag("tool_tab_${tab.name.lowercase()}")
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = tab.label,
                        tint = if (selected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
