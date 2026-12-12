package com.example.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AiCopyRepository
import com.example.data.CarouselProjectRepository
import com.example.export.CanvasExporter
import com.example.export.ExportedSlideResult
import com.example.model.AiCarouselCopyResult
import com.example.model.AspectRatioOption
import com.example.model.BackgroundTexture
import com.example.model.BundledPhotoAsset
import com.example.model.CanvasLayer
import com.example.model.CarouselProject
import com.example.model.EditorialFontKey
import com.example.model.LayerTextAlign
import com.example.model.LayerType
import com.example.model.PhotoFrameStyle
import com.example.model.StickerKind
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.UUID

enum class EditorToolTab(val label: String) {
    SLIDES("Slides"),
    PHOTOS("Photos"),
    TEXT("Text"),
    STICKERS("Stickers"),
    CANVAS("Canvas"),
    AI_COPY("AI Copy")
}

enum class SyncStatus {
    SAVED,
    SAVING,
    ERROR
}

sealed interface AiCopyUiState {
    data object Idle : AiCopyUiState
    data object Loading : AiCopyUiState
    data class Success(val result: AiCarouselCopyResult) : AiCopyUiState
    data class Error(val message: String) : AiCopyUiState
}

sealed interface ExportUiState {
    data object Idle : ExportUiState
    data class Exporting(val current: Int, val total: Int) : ExportUiState
    data class Success(val slides: List<ExportedSlideResult>) : ExportUiState
    data class Error(val message: String) : ExportUiState
}

class EditorViewModel(
    initialProject: CarouselProject,
    private val projectRepository: CarouselProjectRepository,
    private val aiCopyRepository: AiCopyRepository
) : ViewModel() {

    private val _project = MutableStateFlow(initialProject)
    val project: StateFlow<CarouselProject> = _project.asStateFlow()

    private val _selectedLayerId = MutableStateFlow<String?>(null)
    val selectedLayerId: StateFlow<String?> = _selectedLayerId.asStateFlow()

    private val _activeTool = MutableStateFlow(EditorToolTab.SLIDES)
    val activeTool: StateFlow<EditorToolTab> = _activeTool.asStateFlow()

    private val _activeSlideIndex = MutableStateFlow(0)
    val activeSlideIndex: StateFlow<Int> = _activeSlideIndex.asStateFlow()

    private val _showSeamGuides = MutableStateFlow(true)
    val showSeamGuides: StateFlow<Boolean> = _showSeamGuides.asStateFlow()

    private val _syncStatus = MutableStateFlow(SyncStatus.SAVED)
    val syncStatus: StateFlow<SyncStatus> = _syncStatus.asStateFlow()

    private val _syncErrorMessage = MutableStateFlow<String?>(null)
    val syncErrorMessage: StateFlow<String?> = _syncErrorMessage.asStateFlow()

    private val _aiCopyState = MutableStateFlow<AiCopyUiState>(AiCopyUiState.Idle)
    val aiCopyState: StateFlow<AiCopyUiState> = _aiCopyState.asStateFlow()

    private val _exportState = MutableStateFlow<ExportUiState>(ExportUiState.Idle)
    val exportState: StateFlow<ExportUiState> = _exportState.asStateFlow()

    private val undoStack = ArrayDeque<CarouselProject>()
    private val redoStack = ArrayDeque<CarouselProject>()

    private val _canUndo = MutableStateFlow(false)
    val canUndo: StateFlow<Boolean> = _canUndo.asStateFlow()

    private val _canRedo = MutableStateFlow(false)
    val canRedo: StateFlow<Boolean> = _canRedo.asStateFlow()

    private var saveJob: Job? = null

    fun selectTool(tool: EditorToolTab) {
        _activeTool.value = tool
    }

    fun setActiveSlide(index: Int) {
        _activeSlideIndex.value = index.coerceIn(0, _project.value.slideCount - 1)
    }

    fun toggleSeamGuides() {
        _showSeamGuides.value = !_showSeamGuides.value
    }

    fun selectLayer(layerId: String?) {
        _selectedLayerId.value = layerId
        val selected = _project.value.layers.firstOrNull { it.id == layerId }
        if (selected != null) {
            _activeTool.value = when (selected.type) {
                LayerType.PHOTO -> EditorToolTab.PHOTOS
                LayerType.TEXT -> EditorToolTab.TEXT
                LayerType.STICKER -> EditorToolTab.STICKERS
            }
        }
    }

    private fun commitEdit(recordUndo: Boolean = true, transform: (CarouselProject) -> CarouselProject) {
        val previous = _project.value
        val updated = transform(previous)
        if (updated == previous) return
        if (recordUndo) {
            undoStack.addLast(previous)
            if (undoStack.size > 30) undoStack.removeFirst()
            redoStack.clear()
            updateHistoryFlags()
        }
        _project.value = updated
        scheduleAutoSave()
    }

    private fun updateHistoryFlags() {
        _canUndo.value = undoStack.isNotEmpty()
        _canRedo.value = redoStack.isNotEmpty()
    }

    fun undo() {
        if (undoStack.isEmpty()) return
        val current = _project.value
        val prev = undoStack.removeLast()
        redoStack.addLast(current)
        _project.value = prev
        if (_selectedLayerId.value != null && prev.layers.none { it.id == _selectedLayerId.value }) {
            _selectedLayerId.value = null
        }
        updateHistoryFlags()
        scheduleAutoSave()
    }

    fun redo() {
        if (redoStack.isEmpty()) return
        val current = _project.value
        val next = redoStack.removeLast()
        undoStack.addLast(current)
        _project.value = next
        updateHistoryFlags()
        scheduleAutoSave()
    }

    private fun scheduleAutoSave() {
        saveJob?.cancel()
        _syncStatus.value = SyncStatus.SAVING
        saveJob = viewModelScope.launch {
            delay(650L)
            persistProjectNow()
        }
    }

    fun saveNow(onComplete: () -> Unit = {}) {
        saveJob?.cancel()
        viewModelScope.launch {
            persistProjectNow()
            onComplete()
        }
    }

    private suspend fun persistProjectNow() {
        val current = _project.value
        if (current.id.isBlank()) return
        _syncStatus.value = SyncStatus.SAVING
        val result = projectRepository.updateProject(current)
        result.fold(
            onSuccess = {
                _syncStatus.value = SyncStatus.SAVED
                _syncErrorMessage.value = null
            },
            onFailure = { err ->
                _syncStatus.value = SyncStatus.ERROR
                _syncErrorMessage.value = err.localizedMessage ?: "Cloud sync paused."
            }
        )
    }

    // --- Canvas & Slide Operations ---

    fun updateTitle(title: String) {
        val cleaned = title.take(100)
        commitEdit(recordUndo = false) { it.copy(title = cleaned.ifBlank { "Untitled Carousel" }) }
    }

    fun setAspectRatio(option: AspectRatioOption) {
        commitEdit { it.copy(aspectRatio = option.name) }
    }

    fun setBackgroundColor(hex: String) {
        commitEdit { it.copy(backgroundColorHex = hex) }
    }

    fun setBackgroundTexture(texture: BackgroundTexture) {
        commitEdit { it.copy(backgroundTexture = texture.name) }
    }

    fun updateCaption(caption: String) {
        commitEdit(recordUndo = false) { it.copy(caption = caption.take(2200)) }
    }

    fun addSlide() {
        val current = _project.value
        if (current.slideCount >= 10) return
        commitEdit { it.copy(slideCount = (it.slideCount + 1).coerceAtMost(10)) }
        _activeSlideIndex.value = _project.value.slideCount - 1
    }

    fun removeLastSlide() {
        val current = _project.value
        if (current.slideCount <= 2) return
        val newCount = current.slideCount - 1
        commitEdit { proj ->
            val filteredLayers = proj.layers.filter { layer ->
                layer.x < newCount.toFloat() - 0.05f
            }
            proj.copy(slideCount = newCount, layers = filteredLayers)
        }
        _activeSlideIndex.value = _activeSlideIndex.value.coerceAtMost(newCount - 1)
    }

    // --- Layer Creation & Manipulation ---

    private fun nextZIndex(): Int = (_project.value.layers.maxOfOrNull { it.zIndex } ?: 0) + 1

    fun addPhotoLayer(localUri: String? = null, asset: BundledPhotoAsset? = null) {
        if (_project.value.layers.size >= 40) return
        val slide = _activeSlideIndex.value
        val newLayer = CanvasLayer(
            id = "ph_${UUID.randomUUID().toString().take(10)}",
            type = LayerType.PHOTO,
            x = slide + 0.12f,
            y = 0.16f,
            width = 0.76f,
            height = 0.56f,
            zIndex = nextZIndex(),
            assetKey = asset?.key ?: if (localUri == null) BundledPhotoAsset.ARCH.key else null,
            localUri = localUri,
            frameStyle = PhotoFrameStyle.SOFT_SHADOW
        )
        commitEdit { it.copy(layers = it.layers + newLayer) }
        _selectedLayerId.value = newLayer.id
        _activeTool.value = EditorToolTab.PHOTOS
    }

    fun addTextLayer(
        initialText: String = "Editorial Headline",
        fontKey: EditorialFontKey = EditorialFontKey.PLAYFAIR
    ) {
        if (_project.value.layers.size >= 40) return
        val slide = _activeSlideIndex.value
        val isDarkBg = _project.value.backgroundColorHex.equals("#1A1918", ignoreCase = true)
        val newLayer = CanvasLayer(
            id = "tx_${UUID.randomUUID().toString().take(10)}",
            type = LayerType.TEXT,
            x = slide + 0.10f,
            y = 0.36f,
            width = 0.80f,
            height = 0.22f,
            zIndex = nextZIndex(),
            text = initialText,
            fontKey = fontKey,
            fontSizeSp = 28f,
            colorHex = if (isDarkBg) "#FAF9F6" else "#161514",
            alignment = LayerTextAlign.START
        )
        commitEdit { it.copy(layers = it.layers + newLayer) }
        _selectedLayerId.value = newLayer.id
        _activeTool.value = EditorToolTab.TEXT
    }

    fun addStickerLayer(kind: StickerKind) {
        if (_project.value.layers.size >= 40) return
        val slide = _activeSlideIndex.value
        val isDarkBg = _project.value.backgroundColorHex.equals("#1A1918", ignoreCase = true)
        val defaultTint = when (kind) {
            StickerKind.TAPE_STRIP -> "#D8C8AE"
            StickerKind.TORN_NOTE -> "#FFFFFF"
            StickerKind.STAR_BURST -> "#C84B31"
            else -> if (isDarkBg) "#FAF9F6" else "#161514"
        }
        val (w, h) = when (kind) {
            StickerKind.TAPE_STRIP -> 0.34f to 0.08f
            StickerKind.STAR_BURST, StickerKind.CIRCLE_BADGE -> 0.24f to 0.19f
            StickerKind.DIVIDER_LINE -> 0.72f to 0.03f
            StickerKind.TORN_NOTE -> 0.50f to 0.13f
            else -> 0.40f to 0.075f
        }
        val newLayer = CanvasLayer(
            id = "st_${UUID.randomUUID().toString().take(10)}",
            type = LayerType.STICKER,
            x = slide + (1f - w) / 2f,
            y = 0.44f,
            width = w,
            height = h,
            zIndex = nextZIndex(),
            stickerKind = kind,
            tintHex = defaultTint,
            label = kind.defaultLabel
        )
        commitEdit { it.copy(layers = it.layers + newLayer) }
        _selectedLayerId.value = newLayer.id
        _activeTool.value = EditorToolTab.STICKERS
    }

    fun moveLayerBy(layerId: String, deltaXSlides: Float, deltaYNorm: Float) {
        val maxSlide = _project.value.slideCount.toFloat()
        commitEdit(recordUndo = false) { proj ->
            proj.copy(
                layers = proj.layers.map { layer ->
                    if (layer.id != layerId) layer
                    else {
                        val nextX = (layer.x + deltaXSlides).coerceIn(-layer.width * 0.6f, maxSlide - layer.width * 0.4f)
                        val nextY = (layer.y + deltaYNorm).coerceIn(-layer.height * 0.5f, 1f - layer.height * 0.3f)
                        layer.copy(x = nextX, y = nextY)
                    }
                }
            )
        }
    }

    fun snapshotForDragUndo() {
        undoStack.addLast(_project.value)
        if (undoStack.size > 30) undoStack.removeFirst()
        redoStack.clear()
        updateHistoryFlags()
    }

    fun updateSelectedLayer(recordUndo: Boolean = true, transform: (CanvasLayer) -> CanvasLayer) {
        val id = _selectedLayerId.value ?: return
        commitEdit(recordUndo = recordUndo) { proj ->
            proj.copy(layers = proj.layers.map { if (it.id == id) transform(it) else it })
        }
    }

    fun bringSelectedForward() {
        val id = _selectedLayerId.value ?: return
        val maxZ = _project.value.layers.maxOfOrNull { it.zIndex } ?: 0
        updateSelectedLayer { it.copy(zIndex = maxZ + 1) }
    }

    fun sendSelectedBackward() {
        val id = _selectedLayerId.value ?: return
        val minZ = _project.value.layers.minOfOrNull { it.zIndex } ?: 0
        updateSelectedLayer { it.copy(zIndex = minZ - 1) }
    }

    fun duplicateSelectedLayer() {
        val id = _selectedLayerId.value ?: return
        if (_project.value.layers.size >= 40) return
        val source = _project.value.layers.firstOrNull { it.id == id } ?: return
        val copy = source.copy(
            id = "cp_${UUID.randomUUID().toString().take(10)}",
            x = (source.x + 0.08f).coerceAtMost(_project.value.slideCount - 0.2f),
            y = (source.y + 0.06f).coerceAtMost(0.82f),
            zIndex = nextZIndex()
        )
        commitEdit { it.copy(layers = it.layers + copy) }
        _selectedLayerId.value = copy.id
    }

    fun deleteSelectedLayer() {
        val id = _selectedLayerId.value ?: return
        commitEdit { proj -> proj.copy(layers = proj.layers.filterNot { it.id == id }) }
        _selectedLayerId.value = null
    }

    // --- Gemini AI Copy Assistant ---

    fun generateAiCopy(topic: String, tone: String, platform: String) {
        if (topic.isBlank()) {
            _aiCopyState.value = AiCopyUiState.Error("Enter a topic or story idea first.")
            return
        }
        viewModelScope.launch {
            _aiCopyState.value = AiCopyUiState.Loading
            val result = aiCopyRepository.generateCarouselCopy(
                topic = topic,
                tone = tone,
                slideCount = _project.value.slideCount,
                platform = platform
            )
            result.fold(
                onSuccess = { copyResult ->
                    _aiCopyState.value = AiCopyUiState.Success(copyResult)
                },
                onFailure = { err ->
                    _aiCopyState.value = AiCopyUiState.Error(
                        err.localizedMessage ?: "AI generation failed. Please try again."
                    )
                }
            )
        }
    }

    fun applyAiCopyToSlides(result: AiCarouselCopyResult, selectedHook: String? = null) {
        val isDarkBg = _project.value.backgroundColorHex.equals("#1A1918", ignoreCase = true)
        val inkColor = if (isDarkBg) "#FAF9F6" else "#161514"
        val subColor = if (isDarkBg) "#D8D4CC" else "#585550"

        commitEdit { proj ->
            // Keep all non-AI-generated layers; replace any prior AI text layers so re-applying stays clean
            val preserved = proj.layers.filterNot { it.id.startsWith("ai_") }
            val startZ = (preserved.maxOfOrNull { it.zIndex } ?: 0) + 1
            val newTextLayers = mutableListOf<CanvasLayer>()
            var zCursor = startZ

            result.slides.take(proj.slideCount).forEachIndexed { idx, slideCopy ->
                val slidePos = slideCopy.slideIndex.coerceIn(0, proj.slideCount - 1)
                val headlineText = if (idx == 0 && !selectedHook.isNullOrBlank()) selectedHook else slideCopy.headline
                if (headlineText.isNotBlank()) {
                    newTextLayers.add(
                        CanvasLayer(
                            id = "ai_h_$slidePos",
                            type = LayerType.TEXT,
                            x = slidePos + 0.08f,
                            y = 0.08f,
                            width = 0.84f,
                            height = 0.20f,
                            zIndex = zCursor++,
                            text = headlineText,
                            fontKey = EditorialFontKey.PLAYFAIR,
                            fontSizeSp = if (idx == 0) 30f else 24f,
                            colorHex = inkColor,
                            highlightHex = if (isDarkBg) "#CC1A1918" else "#E6FAF9F6",
                            alignment = LayerTextAlign.START
                        )
                    )
                }
                if (slideCopy.body.isNotBlank()) {
                    newTextLayers.add(
                        CanvasLayer(
                            id = "ai_b_$slidePos",
                            type = LayerType.TEXT,
                            x = slidePos + 0.08f,
                            y = 0.76f,
                            width = 0.84f,
                            height = 0.16f,
                            zIndex = zCursor++,
                            text = slideCopy.body,
                            fontKey = EditorialFontKey.JAKARTA,
                            fontSizeSp = 14f,
                            colorHex = subColor,
                            highlightHex = if (isDarkBg) "#CC1A1918" else "#E6FAF9F6",
                            alignment = LayerTextAlign.START
                        )
                    )
                }
            }

            val fullCaption = buildString {
                append(result.caption)
                if (result.hashtags.isNotEmpty()) {
                    append("\n\n")
                    append(result.hashtags.joinToString(" "))
                }
            }.take(2200)

            proj.copy(
                layers = (preserved + newTextLayers).take(40),
                caption = fullCaption
            )
        }
    }

    // --- High-Resolution Slide Export ---

    fun exportProjectSlides(context: Context) {
        viewModelScope.launch {
            val current = _project.value
            _exportState.value = ExportUiState.Exporting(1, current.slideCount)
            val result = CanvasExporter.exportProjectSlides(
                context = context,
                project = current,
                onProgress = { step, total ->
                    _exportState.value = ExportUiState.Exporting(step, total)
                }
            )
            result.fold(
                onSuccess = { slides ->
                    _exportState.value = ExportUiState.Success(slides)
                },
                onFailure = { err ->
                    _exportState.value = ExportUiState.Error(
                        err.localizedMessage ?: "Export failed. Please try again."
                    )
                }
            )
        }
    }

    fun resetExportState() {
        _exportState.value = ExportUiState.Idle
    }
}
