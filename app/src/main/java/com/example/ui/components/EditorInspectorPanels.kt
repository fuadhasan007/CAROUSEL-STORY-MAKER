package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.FormatAlignCenter
import androidx.compose.material.icons.outlined.FormatAlignLeft
import androidx.compose.material.icons.outlined.FormatAlignRight
import androidx.compose.material.icons.outlined.GridOn
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.export.ColorMatrixUtils
import com.example.model.AspectRatioOption
import com.example.model.BackgroundTexture
import com.example.model.BundledPhotoAsset
import com.example.model.CanvasLayer
import com.example.model.CarouselProject
import com.example.model.EditorialFontKey
import com.example.model.LayerTextAlign
import com.example.model.LayerType
import com.example.model.PhotoFilterPreset
import com.example.model.PhotoFrameStyle
import com.example.model.StickerKind
import com.example.viewmodel.EditorViewModel
import kotlin.math.roundToInt

private val EditorialInkSwatches = listOf(
    "#161514", "#66635D", "#FAF9F6", "#FFFFFF",
    "#C84B31", "#4A6B5D", "#2E4057", "#B88A44"
)

private val CanvasBackgroundSwatches = listOf(
    "#FAF9F6" to "Alabaster",
    "#FFFFFF" to "Museum",
    "#F4F1EA" to "Warm Film",
    "#EAE5DC" to "Linen",
    "#E7F0EC" to "Soft Sage",
    "#1A1918" to "Obsidian"
)

@Composable
fun SlidesInspectorPanel(
    project: CarouselProject,
    activeSlideIndex: Int,
    showSeamGuides: Boolean,
    viewModel: EditorViewModel,
    onPickPhoto: () -> Unit,
    onJumpToSlide: (Int) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("Panoramic Slides", style = MaterialTheme.typography.titleSmall)
                Text(
                    text = "${project.slideCount} connected frames · Drag layers across seams",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = viewModel::removeLastSlide,
                    enabled = project.slideCount > 2,
                    modifier = Modifier.testTag("remove_slide_button")
                ) {
                    Icon(Icons.Outlined.Remove, contentDescription = "Remove last slide")
                }
                Text(
                    text = "${project.slideCount}",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(horizontal = 6.dp)
                )
                IconButton(
                    onClick = viewModel::addSlide,
                    enabled = project.slideCount < 10,
                    modifier = Modifier.testTag("add_slide_button")
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = "Add slide")
                }
            }
        }

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(project.slideCount) { idx ->
                val selected = idx == activeSlideIndex
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(
                        1.dp,
                        if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier.clickable { onJumpToSlide(idx) }
                ) {
                    Text(
                        text = "SLIDE %02d".format(idx + 1),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = onPickPhoto,
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Outlined.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Add Photo", maxLines = 1)
            }
            OutlinedButton(
                onClick = { viewModel.addTextLayer() },
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Outlined.TextFields, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Add Text", maxLines = 1)
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    Icons.Outlined.GridOn,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
                Text("Show slide seam guides", style = MaterialTheme.typography.bodyMedium)
            }
            Switch(
                checked = showSeamGuides,
                onCheckedChange = { viewModel.toggleSeamGuides() }
            )
        }
    }
}

@Composable
fun PhotoInspectorPanel(
    selectedPhoto: CanvasLayer?,
    viewModel: EditorViewModel,
    onPickPhoto: (replaceSelected: Boolean) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = { onPickPhoto(false) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("pick_gallery_photo_button")
            ) {
                Icon(Icons.Outlined.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("From Gallery")
            }
            if (selectedPhoto != null) {
                OutlinedButton(
                    onClick = { onPickPhoto(true) },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Replace Selected")
                }
            }
        }

        Text("Editorial Stock", style = MaterialTheme.typography.labelLarge)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(BundledPhotoAsset.entries) { asset ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(
                        width = if (selectedPhoto?.assetKey == asset.key) 2.dp else 1.dp,
                        color = if (selectedPhoto?.assetKey == asset.key) {
                            MaterialTheme.colorScheme.secondary
                        } else {
                            MaterialTheme.colorScheme.outlineVariant
                        }
                    ),
                    modifier = Modifier
                        .size(width = 68.dp, height = 78.dp)
                        .clickable {
                            if (selectedPhoto != null) {
                                viewModel.updateSelectedLayer {
                                    it.copy(assetKey = asset.key, localUri = null)
                                }
                            } else {
                                viewModel.addPhotoLayer(asset = asset)
                            }
                        }
                ) {
                    Image(
                        painter = painterResource(id = asset.resId),
                        contentDescription = asset.label,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.clip(RoundedCornerShape(10.dp))
                    )
                }
            }
        }

        if (selectedPhoto == null) {
            Text(
                text = "Tap any photo on the artboard to adjust filters, Polaroid/Film frames, brightness, contrast, or size.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            return
        }

        Text("Color Filter", style = MaterialTheme.typography.labelLarge)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(PhotoFilterPreset.entries) { preset ->
                FilterChip(
                    selected = selectedPhoto.filter == preset,
                    onClick = { viewModel.updateSelectedLayer { it.copy(filter = preset) } },
                    label = { Text(preset.label) }
                )
            }
        }

        Text("Frame Style", style = MaterialTheme.typography.labelLarge)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(PhotoFrameStyle.entries) { frame ->
                FilterChip(
                    selected = selectedPhoto.frameStyle == frame,
                    onClick = { viewModel.updateSelectedLayer { it.copy(frameStyle = frame) } },
                    label = { Text(frame.label) }
                )
            }
        }

        CompactSliderRow(
            label = "Size",
            valueText = "${(selectedPhoto.width * 100).roundToInt()}%",
            value = selectedPhoto.width,
            valueRange = 0.25f..1.35f,
            onValueChange = { nextW ->
                val aspectScale = selectedPhoto.height / selectedPhoto.width.coerceAtLeast(0.1f)
                viewModel.updateSelectedLayer(recordUndo = false) {
                    it.copy(width = nextW, height = (nextW * aspectScale).coerceIn(0.18f, 0.96f))
                }
            }
        )

        CompactSliderRow(
            label = "Rotation",
            valueText = "${selectedPhoto.rotationDeg.roundToInt()}°",
            value = selectedPhoto.rotationDeg,
            valueRange = -25f..25f,
            onValueChange = { deg ->
                viewModel.updateSelectedLayer(recordUndo = false) { it.copy(rotationDeg = deg) }
            }
        )

        CompactSliderRow(
            label = "Brightness",
            valueText = "%+.0f".format(selectedPhoto.brightness * 100),
            value = selectedPhoto.brightness,
            valueRange = -0.35f..0.35f,
            onValueChange = { b ->
                viewModel.updateSelectedLayer(recordUndo = false) { it.copy(brightness = b) }
            }
        )

        CompactSliderRow(
            label = "Contrast",
            valueText = "${(selectedPhoto.contrast * 100).roundToInt()}%",
            value = selectedPhoto.contrast,
            valueRange = 0.65f..1.45f,
            onValueChange = { c ->
                viewModel.updateSelectedLayer(recordUndo = false) { it.copy(contrast = c) }
            }
        )

        CompactSliderRow(
            label = "Saturation",
            valueText = "${(selectedPhoto.saturation * 100).roundToInt()}%",
            value = selectedPhoto.saturation,
            valueRange = 0f..1.5f,
            onValueChange = { s ->
                viewModel.updateSelectedLayer(recordUndo = false) { it.copy(saturation = s) }
            }
        )

        CompactSliderRow(
            label = "Corners",
            valueText = "${selectedPhoto.cornerRadiusDp.roundToInt()}dp",
            value = selectedPhoto.cornerRadiusDp,
            valueRange = 0f..36f,
            onValueChange = { r ->
                viewModel.updateSelectedLayer(recordUndo = false) { it.copy(cornerRadiusDp = r) }
            }
        )
    }
}

@Composable
fun TextInspectorPanel(
    selectedText: CanvasLayer?,
    viewModel: EditorViewModel
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Button(
            onClick = { viewModel.addTextLayer() },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("add_text_layer_button")
        ) {
            Icon(Icons.Outlined.TextFields, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Add New Text Block")
        }

        if (selectedText == null) {
            Text(
                text = "Tap any headline or caption on the artboard to edit its wording, typeface, color, and alignment.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            return
        }

        OutlinedTextField(
            value = selectedText.text,
            onValueChange = { next ->
                viewModel.updateSelectedLayer(recordUndo = false) { it.copy(text = next.take(280)) }
            },
            label = { Text("Slide Copy") },
            minLines = 2,
            maxLines = 4,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("edit_text_layer_input")
        )

        Text("Typeface", style = MaterialTheme.typography.labelLarge)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(EditorialFontKey.entries) { font ->
                FilterChip(
                    selected = selectedText.fontKey == font,
                    onClick = { viewModel.updateSelectedLayer { it.copy(fontKey = font) } },
                    label = { Text(font.label) }
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                IconButton(onClick = { viewModel.updateSelectedLayer { it.copy(alignment = LayerTextAlign.START) } }) {
                    Icon(
                        Icons.Outlined.FormatAlignLeft,
                        contentDescription = "Align left",
                        tint = if (selectedText.alignment == LayerTextAlign.START) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = { viewModel.updateSelectedLayer { it.copy(alignment = LayerTextAlign.CENTER) } }) {
                    Icon(
                        Icons.Outlined.FormatAlignCenter,
                        contentDescription = "Align center",
                        tint = if (selectedText.alignment == LayerTextAlign.CENTER) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = { viewModel.updateSelectedLayer { it.copy(alignment = LayerTextAlign.END) } }) {
                    Icon(
                        Icons.Outlined.FormatAlignRight,
                        contentDescription = "Align right",
                        tint = if (selectedText.alignment == LayerTextAlign.END) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Highlight Pill", style = MaterialTheme.typography.bodySmall)
                Spacer(modifier = Modifier.width(6.dp))
                Switch(
                    checked = !selectedText.highlightHex.isNullOrBlank(),
                    onCheckedChange = { enabled ->
                        viewModel.updateSelectedLayer {
                            it.copy(highlightHex = if (enabled) "#E6FAF9F6" else null)
                        }
                    }
                )
            }
        }

        Text("Ink Color", style = MaterialTheme.typography.labelLarge)
        ColorSwatchRow(
            swatches = EditorialInkSwatches,
            selectedHex = selectedText.colorHex,
            onSelect = { hex -> viewModel.updateSelectedLayer { it.copy(colorHex = hex) } }
        )

        CompactSliderRow(
            label = "Font Size",
            valueText = "${selectedText.fontSizeSp.roundToInt()}sp",
            value = selectedText.fontSizeSp,
            valueRange = 11f..46f,
            onValueChange = { sp ->
                viewModel.updateSelectedLayer(recordUndo = false) { it.copy(fontSizeSp = sp) }
            }
        )

        CompactSliderRow(
            label = "Box Width",
            valueText = "${(selectedText.width * 100).roundToInt()}%",
            value = selectedText.width,
            valueRange = 0.25f..1.20f,
            onValueChange = { w ->
                viewModel.updateSelectedLayer(recordUndo = false) { it.copy(width = w) }
            }
        )
    }
}

@Composable
fun StickerInspectorPanel(
    selectedSticker: CanvasLayer?,
    viewModel: EditorViewModel
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Add Editorial Elements", style = MaterialTheme.typography.labelLarge)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(StickerKind.entries) { kind ->
                OutlinedButton(
                    onClick = { viewModel.addStickerLayer(kind) },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text(kind.label, style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        if (selectedSticker == null) {
            Text(
                text = "Tap any sticker or tape strip on the artboard to customize its tint, text label, size, or rotation.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            return
        }

        if (selectedSticker.stickerKind != StickerKind.TAPE_STRIP &&
            selectedSticker.stickerKind != StickerKind.STAR_BURST &&
            selectedSticker.stickerKind != StickerKind.DIVIDER_LINE
        ) {
            OutlinedTextField(
                value = selectedSticker.label,
                onValueChange = { next ->
                    viewModel.updateSelectedLayer(recordUndo = false) { it.copy(label = next.take(36)) }
                },
                label = { Text("Stamp / Cue Label") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }

        Text("Tint", style = MaterialTheme.typography.labelLarge)
        ColorSwatchRow(
            swatches = listOf("#161514", "#C84B31", "#4A6B5D", "#D8C8AE", "#FAF9F6", "#FFFFFF", "#2E4057"),
            selectedHex = selectedSticker.tintHex,
            onSelect = { hex -> viewModel.updateSelectedLayer { it.copy(tintHex = hex) } }
        )

        CompactSliderRow(
            label = "Rotation",
            valueText = "${selectedSticker.rotationDeg.roundToInt()}°",
            value = selectedSticker.rotationDeg,
            valueRange = -30f..30f,
            onValueChange = { deg ->
                viewModel.updateSelectedLayer(recordUndo = false) { it.copy(rotationDeg = deg) }
            }
        )
    }
}

@Composable
fun CanvasInspectorPanel(
    project: CarouselProject,
    viewModel: EditorViewModel
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Format & Aspect Ratio", style = MaterialTheme.typography.labelLarge)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AspectRatioOption.entries.forEach { option ->
                val selected = project.aspectRatioEnum == option
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(
                        1.dp,
                        if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .clickable { viewModel.setAspectRatio(option) }
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = option.shortLabel,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${option.exportWidth}×${option.exportHeight}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f) else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        Text("Gallery Paper Tone", style = MaterialTheme.typography.labelLarge)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(CanvasBackgroundSwatches) { (hex, name) ->
                val selected = project.backgroundColorHex.equals(hex, ignoreCase = true)
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.clickable { viewModel.setBackgroundColor(hex) }
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(ColorMatrixUtils.parseHexColor(hex))
                            .border(
                                width = if (selected) 2.5.dp else 1.dp,
                                color = if (selected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outlineVariant,
                                shape = CircleShape
                            )
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = name,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Text("Surface Texture", style = MaterialTheme.typography.labelLarge)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(BackgroundTexture.entries) { texture ->
                FilterChip(
                    selected = project.textureEnum == texture,
                    onClick = { viewModel.setBackgroundTexture(texture) },
                    label = { Text(texture.label) }
                )
            }
        }
    }
}

@Composable
private fun ColorSwatchRow(
    swatches: List<String>,
    selectedHex: String,
    onSelect: (String) -> Unit
) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        items(swatches) { hex ->
            val selected = selectedHex.equals(hex, ignoreCase = true)
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(ColorMatrixUtils.parseHexColor(hex, Color.Black))
                    .border(
                        width = if (selected) 2.5.dp else 1.dp,
                        color = if (selected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outlineVariant,
                        shape = CircleShape
                    )
                    .clickable { onSelect(hex) }
            )
        }
    }
}

@Composable
private fun CompactSliderRow(
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(valueText, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface)
        }
        Slider(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            onValueChange = onValueChange,
            valueRange = valueRange,
            modifier = Modifier.height(30.dp)
        )
    }
}
