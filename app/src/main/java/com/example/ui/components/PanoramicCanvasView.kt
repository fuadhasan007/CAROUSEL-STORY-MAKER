package com.example.ui.components

import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import coil.compose.AsyncImage
import com.example.export.ColorMatrixUtils
import com.example.model.BackgroundTexture
import com.example.model.BundledPhotoAsset
import com.example.model.CanvasLayer
import com.example.model.CarouselProject
import com.example.model.EditorialFontKey
import com.example.model.LayerTextAlign
import com.example.model.LayerType
import com.example.model.PhotoFrameStyle
import com.example.model.StickerKind
import com.example.ui.theme.CaveatFontFamily
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.PlayfairFontFamily
import com.example.ui.theme.PlusJakartaFontFamily
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

/**
 * Renders either the full panoramic multi-slide strip (for Editor & Template/Project cards)
 * OR a single clipped slide window [singleSlideIndex, singleSlideIndex + 1) (for Swipe Preview).
 */
@Composable
fun PanoramicArtboard(
    project: CarouselProject,
    slideWidthDp: Dp,
    modifier: Modifier = Modifier,
    singleSlideIndex: Int? = null,
    interactive: Boolean = false,
    showSeamGuides: Boolean = true,
    selectedLayerId: String? = null,
    onSelectLayer: (String?) -> Unit = {},
    onDragStart: () -> Unit = {},
    onDragLayer: (layerId: String, deltaXSlides: Float, deltaYNorm: Float) -> Unit = { _, _, _ -> }
) {
    val density = LocalDensity.current
    val ratio = project.aspectRatioEnum.ratio
    val slideHeightDp = slideWidthDp / ratio
    val slideCount = project.slideCount.coerceIn(2, 10)
    val totalWidthDp = if (singleSlideIndex != null) slideWidthDp else slideWidthDp * slideCount

    val slideWidthPx = with(density) { slideWidthDp.toPx() }
    val slideHeightPx = with(density) { slideHeightDp.toPx() }
    val scaleFactor = slideWidthDp.value / 320f

    val bgColor = ColorMatrixUtils.parseHexColor(project.backgroundColorHex)
    val sortedLayers = remember(project.layers) { project.layers.sortedBy { it.zIndex } }

    Box(
        modifier = modifier
            .size(width = totalWidthDp, height = slideHeightDp)
            .clipToBounds()
            .background(bgColor)
            .then(
                if (interactive) {
                    Modifier.clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { onSelectLayer(null) }
                } else {
                    Modifier
                }
            )
    ) {
        // 1. Background texture overlay
        TextureCanvasOverlay(
            texture = project.textureEnum,
            slideCount = if (singleSlideIndex != null) 1 else slideCount,
            modifier = Modifier.fillMaxSize()
        )

        // 2. Layers
        val shiftSlides = singleSlideIndex?.toFloat() ?: 0f
        for (layer in sortedLayers) {
            val layerXSlides = layer.x - shiftSlides
            // Cull layers completely outside single slide viewport
            if (singleSlideIndex != null) {
                if (layerXSlides + layer.width < -0.25f || layerXSlides > 1.25f) continue
            }

            val leftPx = (layerXSlides * slideWidthPx).roundToInt()
            val topPx = (layer.y * slideHeightPx).roundToInt()
            val layerWidthDp = slideWidthDp * layer.width
            val layerHeightDp = slideHeightDp * layer.height
            val isSelected = interactive && layer.id == selectedLayerId

            val latestOnDragStart by rememberUpdatedState(onDragStart)
            val latestOnDragLayer by rememberUpdatedState(onDragLayer)
            val latestOnSelectLayer by rememberUpdatedState(onSelectLayer)

            Box(
                modifier = Modifier
                    .zIndex(if (isSelected) layer.zIndex + 500f else layer.zIndex.toFloat())
                    .offset { IntOffset(leftPx, topPx) }
                    .size(width = layerWidthDp, height = layerHeightDp)
                    .rotate(layer.rotationDeg)
                    .alpha(layer.opacity.coerceIn(0.05f, 1f))
                    .then(
                        if (interactive) {
                            Modifier
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) { latestOnSelectLayer(layer.id) }
                                .pointerInput(layer.id, slideWidthPx, slideHeightPx) {
                                    detectDragGestures(
                                        onDragStart = {
                                            latestOnSelectLayer(layer.id)
                                            latestOnDragStart()
                                        },
                                        onDrag = { change, dragAmount ->
                                            change.consume()
                                            if (slideWidthPx > 0f && slideHeightPx > 0f) {
                                                latestOnDragLayer(
                                                    layer.id,
                                                    dragAmount.x / slideWidthPx,
                                                    dragAmount.y / slideHeightPx
                                                )
                                            }
                                        }
                                    )
                                }
                        } else {
                            Modifier
                        }
                    )
            ) {
                when (layer.type) {
                    LayerType.PHOTO -> PhotoLayerContent(layer = layer, scaleFactor = scaleFactor)
                    LayerType.TEXT -> TextLayerContent(layer = layer, scaleFactor = scaleFactor)
                    LayerType.STICKER -> StickerLayerContent(layer = layer, scaleFactor = scaleFactor)
                }

                if (isSelected) {
                    SelectionFrameOverlay()
                }
            }
        }

        // 3. Slide Seam Guides & Slide Numbers (in full panoramic mode only)
        if (singleSlideIndex == null && showSeamGuides) {
            val guideColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.65f)
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(900f)
            ) {
                val dash = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                for (i in 1 until slideCount) {
                    val seamX = size.width * (i.toFloat() / slideCount.toFloat())
                    drawLine(
                        color = guideColor,
                        start = Offset(seamX, 0f),
                        end = Offset(seamX, size.height),
                        strokeWidth = 2f,
                        pathEffect = dash
                    )
                }
            }

            if (interactive) {
                for (i in 0 until slideCount) {
                    Box(
                        modifier = Modifier
                            .zIndex(950f)
                            .offset { IntOffset((i * slideWidthPx + 10f).roundToInt(), 10) }
                            .clip(RoundedCornerShape(6.dp))
                            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.86f))
                            .border(
                                width = 0.75.dp,
                                color = MaterialTheme.colorScheme.outlineVariant,
                                shape = RoundedCornerShape(6.dp)
                            )
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "%02d".format(i + 1),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TextureCanvasOverlay(
    texture: BackgroundTexture,
    slideCount: Int,
    modifier: Modifier = Modifier
) {
    if (texture == BackgroundTexture.CLEAN) return
    Canvas(modifier = modifier) {
        when (texture) {
            BackgroundTexture.CLEAN -> Unit
            BackgroundTexture.PAPER_GRAIN -> {
                val rng = Random(42)
                val count = (220 * slideCount).coerceAtMost(900)
                repeat(count) {
                    val px = rng.nextFloat() * size.width
                    val py = rng.nextFloat() * size.height
                    val tint = if (rng.nextBoolean()) {
                        Color(0x112B261E)
                    } else {
                        Color(0x14FFFFFF)
                    }
                    drawCircle(color = tint, radius = rng.nextFloat() * 1.4f + 0.5f, center = Offset(px, py))
                }
            }
            BackgroundTexture.FILM_DUST -> {
                val rng = Random(99)
                val count = (180 * slideCount).coerceAtMost(720)
                repeat(count) {
                    val px = rng.nextFloat() * size.width
                    val py = rng.nextFloat() * size.height
                    drawCircle(
                        color = Color(0x1A8C8273),
                        radius = rng.nextFloat() * 1.3f + 0.4f,
                        center = Offset(px, py)
                    )
                }
            }
            BackgroundTexture.STUDIO_GRID -> {
                val gridColor = Color(0x1A6B6760)
                val singleW = size.width / slideCount.toFloat()
                val step = singleW / 6f
                var x = step
                while (x < size.width) {
                    drawLine(gridColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
                    x += step
                }
                var y = step
                while (y < size.height) {
                    drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                    y += step
                }
            }
        }
    }
}

@Composable
private fun PhotoLayerContent(
    layer: CanvasLayer,
    scaleFactor: Float
) {
    val colorFilter = remember(layer.filter, layer.brightness, layer.contrast, layer.saturation) {
        ColorMatrixUtils.buildComposeColorFilter(
            preset = layer.filter,
            brightness = layer.brightness,
            contrast = layer.contrast,
            saturation = layer.saturation
        )
    }

    val cornerDp = (layer.cornerRadiusDp * scaleFactor).dp
    val imageShape = when (layer.frameStyle) {
        PhotoFrameStyle.ARCH -> RoundedCornerShape(
            topStartPercent = 50,
            topEndPercent = 50,
            bottomStartPercent = 0,
            bottomEndPercent = 0
        )
        else -> RoundedCornerShape(cornerDp)
    }

    val frameModifier = when (layer.frameStyle) {
        PhotoFrameStyle.POLAROID -> Modifier
            .fillMaxSize()
            .shadow(elevation = (4f * scaleFactor).dp.coerceAtLeast(1.dp), shape = RoundedCornerShape(3.dp))
            .background(Color.White, RoundedCornerShape(3.dp))
            .padding(
                start = (7f * scaleFactor).dp,
                end = (7f * scaleFactor).dp,
                top = (7f * scaleFactor).dp,
                bottom = (22f * scaleFactor).dp
            )
        PhotoFrameStyle.FILM_STRIP -> Modifier
            .fillMaxSize()
            .background(Color(0xFF181716), RoundedCornerShape(4.dp))
            .padding(
                horizontal = (11f * scaleFactor).dp,
                vertical = (6f * scaleFactor).dp
            )
        PhotoFrameStyle.SOFT_SHADOW -> Modifier
            .fillMaxSize()
            .shadow(
                elevation = (8f * scaleFactor).dp.coerceAtLeast(2.dp),
                shape = imageShape
            )
        PhotoFrameStyle.ARCH, PhotoFrameStyle.NONE -> Modifier.fillMaxSize()
    }

    Box(modifier = Modifier.fillMaxSize()) {
        if (layer.frameStyle == PhotoFrameStyle.FILM_STRIP) {
            // Film sprockets along left & right frame border
            Canvas(modifier = Modifier.fillMaxSize()) {
                val padX = size.width * 0.075f
                val holes = 6
                val stepY = size.height / (holes + 1)
                val holeW = padX * 0.44f
                val holeH = stepY * 0.40f
                for (i in 1..holes) {
                    val hy = i * stepY - holeH / 2f
                    drawRoundRect(
                        color = Color(0xFFEAE6DE),
                        topLeft = Offset(padX * 0.25f, hy),
                        size = Size(holeW, holeH),
                        cornerRadius = CornerRadius(2f, 2f)
                    )
                    drawRoundRect(
                        color = Color(0xFFEAE6DE),
                        topLeft = Offset(size.width - padX * 0.70f, hy),
                        size = Size(holeW, holeH),
                        cornerRadius = CornerRadius(2f, 2f)
                    )
                }
            }
        }

        Box(modifier = frameModifier) {
            val bundled = BundledPhotoAsset.fromKey(layer.assetKey)
            if (!layer.localUri.isNullOrBlank()) {
                AsyncImage(
                    model = Uri.parse(layer.localUri),
                    contentDescription = "Carousel photo layer",
                    contentScale = ContentScale.Crop,
                    colorFilter = colorFilter,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(imageShape)
                )
            } else if (bundled != null) {
                Image(
                    painter = painterResource(id = bundled.resId),
                    contentDescription = bundled.label,
                    contentScale = ContentScale.Crop,
                    colorFilter = colorFilter,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(imageShape)
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(imageShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Tap to pick photo",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun TextLayerContent(
    layer: CanvasLayer,
    scaleFactor: Float
) {
    val fontFamily: FontFamily = when (layer.fontKey) {
        EditorialFontKey.PLAYFAIR -> PlayfairFontFamily
        EditorialFontKey.JAKARTA -> PlusJakartaFontFamily
        EditorialFontKey.MONO -> JetBrainsMonoFontFamily
        EditorialFontKey.CAVEAT -> CaveatFontFamily
    }
    val textColor = ColorMatrixUtils.parseHexColor(layer.colorHex, Color(0xFF161514))
    val highlightColor = layer.highlightHex?.let { ColorMatrixUtils.parseHexColor(it, Color.Transparent) }
    val align = when (layer.alignment) {
        LayerTextAlign.START -> TextAlign.Start
        LayerTextAlign.CENTER -> TextAlign.Center
        LayerTextAlign.END -> TextAlign.End
    }
    val fontSize = (layer.fontSizeSp * scaleFactor).coerceAtLeast(5f).sp
    val lineHeight = (layer.fontSizeSp * 1.18f * scaleFactor).coerceAtLeast(6f).sp
    val pad = if (highlightColor != null) (7f * scaleFactor).dp else (2f * scaleFactor).dp

    Box(
        modifier = Modifier
            .fillMaxSize()
            .then(
                if (highlightColor != null) {
                    Modifier
                        .clip(RoundedCornerShape((8f * scaleFactor).dp))
                        .background(highlightColor)
                } else {
                    Modifier
                }
            )
            .padding(pad),
        contentAlignment = when (layer.alignment) {
            LayerTextAlign.START -> Alignment.TopStart
            LayerTextAlign.CENTER -> Alignment.TopCenter
            LayerTextAlign.END -> Alignment.TopEnd
        }
    ) {
        Text(
            text = layer.text,
            fontFamily = fontFamily,
            fontSize = fontSize,
            lineHeight = lineHeight,
            letterSpacing = (layer.letterSpacingSp * scaleFactor).sp,
            color = textColor,
            textAlign = align
        )
    }
}

@Composable
private fun StickerLayerContent(
    layer: CanvasLayer,
    scaleFactor: Float
) {
    val tint = ColorMatrixUtils.parseHexColor(layer.tintHex, Color(0xFF161514))
    val label = layer.label.ifBlank { layer.stickerKind.defaultLabel }

    when (layer.stickerKind) {
        StickerKind.TAPE_STRIP -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(2.dp))
                    .background(tint.copy(alpha = 0.78f))
            )
        }
        StickerKind.SWIPE_ARROW -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .border((1.2f * scaleFactor).dp.coerceAtLeast(0.75.dp), tint, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "$label →",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = (9.5f * scaleFactor).coerceAtLeast(4.5f).sp,
                    letterSpacing = (0.8f * scaleFactor).sp,
                    color = tint,
                    maxLines = 1
                )
            }
        }
        StickerKind.ISSUE_STAMP, StickerKind.FILM_MARKER -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape((3f * scaleFactor).dp))
                    .border((1.2f * scaleFactor).dp.coerceAtLeast(0.75.dp), tint, RoundedCornerShape((3f * scaleFactor).dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = (9f * scaleFactor).coerceAtLeast(4.5f).sp,
                    letterSpacing = (0.9f * scaleFactor).sp,
                    color = tint,
                    maxLines = 1
                )
            }
        }
        StickerKind.STAR_BURST -> {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val r = min(size.width, size.height) * 0.44f
                val stroke = (2.2f * scaleFactor).dp.toPx().coerceAtLeast(1.5f)
                for (i in 0 until 8) {
                    val angle = Math.toRadians(i * 45.0)
                    val dx = (cos(angle) * r).toFloat()
                    val dy = (sin(angle) * r).toFloat()
                    drawLine(
                        color = tint,
                        start = Offset(center.x - dx, center.y - dy),
                        end = Offset(center.x + dx, center.y + dy),
                        strokeWidth = stroke
                    )
                }
            }
        }
        StickerKind.CIRCLE_BADGE -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val r = min(size.width, size.height) * 0.46f
                    drawCircle(
                        color = tint,
                        radius = r,
                        style = Stroke(width = (1.4f * scaleFactor).dp.toPx().coerceAtLeast(1f))
                    )
                    drawCircle(
                        color = tint.copy(alpha = 0.7f),
                        radius = r * 0.80f,
                        style = Stroke(
                            width = (0.8f * scaleFactor).dp.toPx().coerceAtLeast(0.8f),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 4f), 0f)
                        )
                    )
                }
                Text(
                    text = label,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = (8.5f * scaleFactor).coerceAtLeast(4.5f).sp,
                    letterSpacing = (0.7f * scaleFactor).sp,
                    color = tint,
                    maxLines = 1
                )
            }
        }
        StickerKind.DIVIDER_LINE -> {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawLine(
                    color = tint,
                    start = Offset(0f, size.height / 2f),
                    end = Offset(size.width, size.height / 2f),
                    strokeWidth = (1.4f * scaleFactor).dp.toPx().coerceAtLeast(1f)
                )
            }
        }
        StickerKind.TORN_NOTE -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .shadow((3f * scaleFactor).dp.coerceAtLeast(1.dp), RoundedCornerShape(2.dp))
                    .background(tint, RoundedCornerShape(2.dp))
                    .border(0.75.dp, Color(0xFFDFDCD4), RoundedCornerShape(2.dp))
                    .padding(horizontal = (6f * scaleFactor).dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = (9f * scaleFactor).coerceAtLeast(4.5f).sp,
                    letterSpacing = (0.9f * scaleFactor).sp,
                    color = Color(0xFF161514),
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun SelectionFrameOverlay() {
    val accent = MaterialTheme.colorScheme.secondary
    Box(
        modifier = Modifier
            .fillMaxSize()
            .border(1.5.dp, accent, RoundedCornerShape(2.dp))
    ) {
        val handleSize = 8.dp
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .offset((-3).dp, (-3).dp)
                .size(handleSize)
                .clip(CircleShape)
                .background(Color.White)
                .border(1.5.dp, accent, CircleShape)
        )
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(3.dp, (-3).dp)
                .size(handleSize)
                .clip(CircleShape)
                .background(Color.White)
                .border(1.5.dp, accent, CircleShape)
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .offset((-3).dp, 3.dp)
                .size(handleSize)
                .clip(CircleShape)
                .background(Color.White)
                .border(1.5.dp, accent, CircleShape)
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .offset(3.dp, 3.dp)
                .size(handleSize)
                .clip(CircleShape)
                .background(Color.White)
                .border(1.5.dp, accent, CircleShape)
        )
    }
}
