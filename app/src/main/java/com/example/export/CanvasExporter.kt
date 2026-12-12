package com.example.export

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrixColorFilter
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.model.BackgroundTexture
import com.example.model.BundledPhotoAsset
import com.example.model.CanvasLayer
import com.example.model.CarouselProject
import com.example.model.EditorialFontKey
import com.example.model.LayerTextAlign
import com.example.model.LayerType
import com.example.model.PhotoFrameStyle
import com.example.model.StickerKind
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

data class ExportedSlideResult(
    val slideNumber: Int,
    val uri: Uri,
    val fileName: String
)

object CanvasExporter {

    suspend fun exportProjectSlides(
        context: Context,
        project: CarouselProject,
        onProgress: (Int, Int) -> Unit = { _, _ -> }
    ): Result<List<ExportedSlideResult>> = withContext(Dispatchers.Default) {
        try {
            val aspect = project.aspectRatioEnum
            val slideW = aspect.exportWidth
            val slideH = aspect.exportHeight
            val totalSlides = project.slideCount.coerceIn(2, 10)
            val safeName = project.title
                .replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
                .take(28)
                .ifBlank { "Folio_Carousel" }
            val timestampTag = System.currentTimeMillis() / 1000L

            // Preload bitmaps for all photo layers once so cross-frame photos render fast and consistently
            val photoBitmaps = mutableMapOf<String, Bitmap>()
            for (layer in project.layers) {
                if (layer.type == LayerType.PHOTO) {
                    loadLayerBitmap(context, layer)?.let { bmp ->
                        photoBitmaps[layer.id] = bmp
                    }
                }
            }

            val exported = mutableListOf<ExportedSlideResult>()
            val sortedLayers = project.layers.sortedBy { it.zIndex }

            for (slideIdx in 0 until totalSlides) {
                onProgress(slideIdx + 1, totalSlides)
                val bitmap = Bitmap.createBitmap(slideW, slideH, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(bitmap)

                // 1. Background fill
                val bgColor = ColorMatrixUtils.parseHexColorInt(project.backgroundColorHex)
                canvas.drawColor(bgColor)

                // 2. Background texture
                drawBackgroundTexture(canvas, slideW, slideH, project.textureEnum, slideIdx)

                // 3. Translate panoramic coordinates into this slide window [slideIdx, slideIdx + 1)
                canvas.save()
                canvas.translate(-slideIdx * slideW.toFloat(), 0f)

                for (layer in sortedLayers) {
                    val left = layer.x * slideW
                    val top = layer.y * slideH
                    val width = layer.width * slideW
                    val height = layer.height * slideH
                    val right = left + width
                    val slideLeft = slideIdx * slideW.toFloat()
                    val slideRight = (slideIdx + 1) * slideW.toFloat()
                    // Skip layers completely outside this slide (with generous margin for rotation)
                    val pad = max(width, height) * 0.5f
                    if (right + pad < slideLeft || left - pad > slideRight) continue

                    canvas.save()
                    val cx = left + width / 2f
                    val cy = top + height / 2f
                    canvas.rotate(layer.rotationDeg, cx, cy)

                    when (layer.type) {
                        LayerType.PHOTO -> drawPhotoLayer(
                            canvas = canvas,
                            layer = layer,
                            bitmap = photoBitmaps[layer.id],
                            rect = RectF(left, top, right, top + height),
                            slideW = slideW.toFloat()
                        )
                        LayerType.TEXT -> drawTextLayer(
                            context = context,
                            canvas = canvas,
                            layer = layer,
                            rect = RectF(left, top, right, top + height),
                            slideW = slideW.toFloat()
                        )
                        LayerType.STICKER -> drawStickerLayer(
                            context = context,
                            canvas = canvas,
                            layer = layer,
                            rect = RectF(left, top, right, top + height),
                            slideW = slideW.toFloat()
                        )
                    }
                    canvas.restore()
                }
                canvas.restore()

                val fileName = "${safeName}_${timestampTag}_slide_${"%02d".format(slideIdx + 1)}.png"
                val uri = savePngToGallery(context, bitmap, fileName)
                bitmap.recycle()
                exported.add(ExportedSlideResult(slideIdx + 1, uri, fileName))
            }

            photoBitmaps.values.forEach { it.recycle() }
            Result.success(exported)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun loadLayerBitmap(context: Context, layer: CanvasLayer): Bitmap? {
        if (!layer.localUri.isNullOrBlank()) {
            try {
                context.contentResolver.openInputStream(Uri.parse(layer.localUri))?.use { stream ->
                    return BitmapFactory.decodeStream(stream)
                }
            } catch (_: Exception) {
                // Fall back to bundled editorial asset if local URI is unavailable
            }
        }
        val bundled = BundledPhotoAsset.fromKey(layer.assetKey) ?: return null
        return BitmapFactory.decodeResource(context.resources, bundled.resId)
    }

    private fun drawBackgroundTexture(
        canvas: Canvas,
        width: Int,
        height: Int,
        texture: BackgroundTexture,
        seed: Int
    ) {
        when (texture) {
            BackgroundTexture.CLEAN -> Unit
            BackgroundTexture.PAPER_GRAIN -> {
                val paint = Paint(Paint.ANTI_ALIAS_FLAG)
                val rng = Random(seed * 997 + 17)
                repeat(900) {
                    paint.color = if (rng.nextBoolean()) Color.argb(14, 40, 35, 28) else Color.argb(16, 255, 255, 255)
                    val px = rng.nextFloat() * width
                    val py = rng.nextFloat() * height
                    canvas.drawCircle(px, py, rng.nextFloat() * 2.2f + 0.6f, paint)
                }
            }
            BackgroundTexture.FILM_DUST -> {
                val paint = Paint(Paint.ANTI_ALIAS_FLAG)
                val rng = Random(seed * 503 + 41)
                repeat(650) {
                    paint.color = Color.argb(20, 140, 130, 115)
                    val px = rng.nextFloat() * width
                    val py = rng.nextFloat() * height
                    canvas.drawCircle(px, py, rng.nextFloat() * 1.8f + 0.5f, paint)
                }
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 1.5f
                paint.color = Color.argb(22, 230, 224, 210)
                repeat(12) {
                    val x = rng.nextFloat() * width
                    val y = rng.nextFloat() * height
                    canvas.drawLine(x, y, x + rng.nextFloat() * 18f - 9f, y + rng.nextFloat() * 28f, paint)
                }
            }
            BackgroundTexture.STUDIO_GRID -> {
                val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.argb(22, 120, 115, 108)
                    strokeWidth = 1.5f
                }
                val step = width / 8f
                var x = step
                while (x < width) {
                    canvas.drawLine(x, 0f, x, height.toFloat(), paint)
                    x += step
                }
                var y = step
                while (y < height) {
                    canvas.drawLine(0f, y, width.toFloat(), y, paint)
                    y += step
                }
            }
        }
    }

    private fun drawPhotoLayer(
        canvas: Canvas,
        layer: CanvasLayer,
        bitmap: Bitmap?,
        rect: RectF,
        slideW: Float
    ) {
        val alphaInt = (layer.opacity.coerceIn(0.05f, 1f) * 255).toInt()
        val scaleUnit = slideW / 320f
        val cornerPx = layer.cornerRadiusDp * scaleUnit

        val innerRect = when (layer.frameStyle) {
            PhotoFrameStyle.POLAROID -> {
                val pad = rect.width() * 0.055f
                val bottomPad = rect.height() * 0.16f
                val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.WHITE
                    alpha = alphaInt
                    setShadowLayer(18f, 0f, 8f, Color.argb(38, 0, 0, 0))
                }
                canvas.drawRoundRect(rect, 6f, 6f, framePaint)
                RectF(rect.left + pad, rect.top + pad, rect.right - pad, rect.bottom - bottomPad)
            }
            PhotoFrameStyle.FILM_STRIP -> {
                val padX = rect.width() * 0.075f
                val padY = rect.height() * 0.045f
                val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#181716")
                    alpha = alphaInt
                }
                canvas.drawRoundRect(rect, 8f, 8f, framePaint)
                // Draw sprockets on left & right film edges
                val holePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#EAE6DE")
                    alpha = alphaInt
                }
                val holes = 7
                val stepY = rect.height() / (holes + 1)
                val holeW = padX * 0.44f
                val holeH = stepY * 0.42f
                for (i in 1..holes) {
                    val hy = rect.top + i * stepY - holeH / 2f
                    canvas.drawRoundRect(
                        RectF(rect.left + padX * 0.28f, hy, rect.left + padX * 0.28f + holeW, hy + holeH),
                        3f, 3f, holePaint
                    )
                    canvas.drawRoundRect(
                        RectF(rect.right - padX * 0.72f, hy, rect.right - padX * 0.72f + holeW, hy + holeH),
                        3f, 3f, holePaint
                    )
                }
                RectF(rect.left + padX, rect.top + padY, rect.right - padX, rect.bottom - padY)
            }
            PhotoFrameStyle.SOFT_SHADOW -> {
                val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.WHITE
                    alpha = alphaInt
                    setShadowLayer(28f, 0f, 12f, Color.argb(46, 22, 21, 20))
                }
                canvas.drawRoundRect(rect, cornerPx, cornerPx, shadowPaint)
                rect
            }
            PhotoFrameStyle.ARCH, PhotoFrameStyle.NONE -> rect
        }

        canvas.save()
        val clipPath = Path()
        if (layer.frameStyle == PhotoFrameStyle.ARCH) {
            val archRadius = innerRect.width() / 2f
            clipPath.addRoundRect(
                innerRect,
                floatArrayOf(archRadius, archRadius, archRadius, archRadius, 0f, 0f, 0f, 0f),
                Path.Direction.CW
            )
        } else {
            clipPath.addRoundRect(innerRect, cornerPx, cornerPx, Path.Direction.CW)
        }
        canvas.clipPath(clipPath)

        if (bitmap != null) {
            val matrix = ColorMatrixUtils.buildAndroidColorMatrix(
                preset = layer.filter,
                brightness = layer.brightness,
                contrast = layer.contrast,
                saturation = layer.saturation
            )
            val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                alpha = alphaInt
                colorFilter = ColorMatrixColorFilter(matrix)
            }
            val srcRect = centerCropSrcRect(bitmap.width, bitmap.height, innerRect.width(), innerRect.height())
            canvas.drawBitmap(bitmap, srcRect, innerRect, paint)
        } else {
            val placeholderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#E5E1D8")
                alpha = alphaInt
            }
            canvas.drawRect(innerRect, placeholderPaint)
        }
        canvas.restore()
    }

    private fun centerCropSrcRect(bmpW: Int, bmpH: Int, targetW: Float, targetH: Float): Rect {
        val bmpRatio = bmpW.toFloat() / bmpH.toFloat()
        val targetRatio = targetW / targetH
        return if (bmpRatio > targetRatio) {
            val newW = (bmpH * targetRatio).toInt()
            val offsetX = (bmpW - newW) / 2
            Rect(offsetX, 0, offsetX + newW, bmpH)
        } else {
            val newH = (bmpW / targetRatio).toInt()
            val offsetY = (bmpH - newH) / 2
            Rect(0, offsetY, bmpW, offsetY + newH)
        }
    }

    private fun drawTextLayer(
        context: Context,
        canvas: Canvas,
        layer: CanvasLayer,
        rect: RectF,
        slideW: Float
    ) {
        val scaleUnit = slideW / 320f
        val alphaInt = (layer.opacity.coerceIn(0.05f, 1f) * 255).toInt()

        if (!layer.highlightHex.isNullOrBlank()) {
            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = ColorMatrixUtils.parseHexColorInt(layer.highlightHex, Color.WHITE)
                alpha = alphaInt
            }
            canvas.drawRoundRect(rect, 12f * scaleUnit, 12f * scaleUnit, bgPaint)
        }

        val typeface = resolveTypeface(context, layer.fontKey)
        val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ColorMatrixUtils.parseHexColorInt(layer.colorHex, Color.parseColor("#161514"))
            alpha = alphaInt
            textSize = layer.fontSizeSp * scaleUnit
            this.typeface = typeface
            letterSpacing = layer.letterSpacingSp / max(layer.fontSizeSp, 12f)
        }

        val alignment = when (layer.alignment) {
            LayerTextAlign.START -> Layout.Alignment.ALIGN_NORMAL
            LayerTextAlign.CENTER -> Layout.Alignment.ALIGN_CENTER
            LayerTextAlign.END -> Layout.Alignment.ALIGN_OPPOSITE
        }

        val pad = if (!layer.highlightHex.isNullOrBlank()) 10f * scaleUnit else 4f * scaleUnit
        val availWidth = max(16, (rect.width() - pad * 2).toInt())
        val layout = StaticLayout.Builder
            .obtain(layer.text, 0, layer.text.length, textPaint, availWidth)
            .setAlignment(alignment)
            .setLineSpacing(0f, 1.15f)
            .build()

        canvas.save()
        canvas.translate(rect.left + pad, rect.top + pad)
        layout.draw(canvas)
        canvas.restore()
    }

    private fun drawStickerLayer(
        context: Context,
        canvas: Canvas,
        layer: CanvasLayer,
        rect: RectF,
        slideW: Float
    ) {
        val scaleUnit = slideW / 320f
        val tint = ColorMatrixUtils.parseHexColorInt(layer.tintHex, Color.parseColor("#161514"))
        val alphaInt = (layer.opacity.coerceIn(0.05f, 1f) * 255).toInt()
        val label = layer.label.ifBlank { layer.stickerKind.defaultLabel }

        when (layer.stickerKind) {
            StickerKind.TAPE_STRIP -> {
                val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = tint
                    alpha = (alphaInt * 0.78f).toInt()
                }
                canvas.drawRoundRect(rect, 3f * scaleUnit, 3f * scaleUnit, paint)
            }
            StickerKind.SWIPE_ARROW -> {
                val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = tint
                    alpha = alphaInt
                    style = Paint.Style.STROKE
                    strokeWidth = 1.6f * scaleUnit
                }
                canvas.drawRoundRect(rect, rect.height() / 2f, rect.height() / 2f, paint)
                val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = tint
                    alpha = alphaInt
                    textSize = 11f * scaleUnit
                    typeface = resolveTypeface(context, EditorialFontKey.MONO)
                    textAlign = Paint.Align.CENTER
                }
                val textY = rect.centerY() - (tp.descent() + tp.ascent()) / 2f
                canvas.drawText("$label  →", rect.centerX(), textY, tp)
            }
            StickerKind.ISSUE_STAMP, StickerKind.FILM_MARKER -> {
                val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = tint
                    alpha = alphaInt
                    style = Paint.Style.STROKE
                    strokeWidth = 1.6f * scaleUnit
                }
                canvas.drawRoundRect(rect, 4f * scaleUnit, 4f * scaleUnit, stroke)
                val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = tint
                    alpha = alphaInt
                    textSize = 10.5f * scaleUnit
                    typeface = resolveTypeface(context, EditorialFontKey.MONO)
                    textAlign = Paint.Align.CENTER
                }
                val textY = rect.centerY() - (tp.descent() + tp.ascent()) / 2f
                canvas.drawText(label, rect.centerX(), textY, tp)
            }
            StickerKind.STAR_BURST -> {
                val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = tint
                    alpha = alphaInt
                    strokeWidth = 2.6f * scaleUnit
                    strokeCap = Paint.Cap.ROUND
                }
                val r = min(rect.width(), rect.height()) * 0.44f
                for (i in 0 until 8) {
                    val angle = Math.toRadians(i * 45.0)
                    val dx = (cos(angle) * r).toFloat()
                    val dy = (sin(angle) * r).toFloat()
                    canvas.drawLine(rect.centerX() - dx, rect.centerY() - dy, rect.centerX() + dx, rect.centerY() + dy, paint)
                }
            }
            StickerKind.CIRCLE_BADGE -> {
                val r = min(rect.width(), rect.height()) * 0.46f
                val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = tint
                    alpha = alphaInt
                    style = Paint.Style.STROKE
                    strokeWidth = 1.8f * scaleUnit
                }
                canvas.drawCircle(rect.centerX(), rect.centerY(), r, stroke)
                val dashed = Paint(stroke).apply {
                    strokeWidth = 1.0f * scaleUnit
                    pathEffect = DashPathEffect(floatArrayOf(6f * scaleUnit, 4f * scaleUnit), 0f)
                }
                canvas.drawCircle(rect.centerX(), rect.centerY(), r * 0.82f, dashed)
                val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = tint
                    alpha = alphaInt
                    textSize = 10f * scaleUnit
                    typeface = resolveTypeface(context, EditorialFontKey.MONO)
                    textAlign = Paint.Align.CENTER
                }
                val textY = rect.centerY() - (tp.descent() + tp.ascent()) / 2f
                canvas.drawText(label, rect.centerX(), textY, tp)
            }
            StickerKind.DIVIDER_LINE -> {
                val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = tint
                    alpha = alphaInt
                    strokeWidth = 1.6f * scaleUnit
                }
                canvas.drawLine(rect.left, rect.centerY(), rect.right, rect.centerY(), paint)
            }
            StickerKind.TORN_NOTE -> {
                val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = tint
                    alpha = alphaInt
                    setShadowLayer(12f, 0f, 6f, Color.argb(30, 0, 0, 0))
                }
                canvas.drawRoundRect(rect, 3f * scaleUnit, 3f * scaleUnit, fill)
                val border = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#DFDCD4")
                    style = Paint.Style.STROKE
                    strokeWidth = 1.2f * scaleUnit
                }
                canvas.drawRoundRect(rect, 3f * scaleUnit, 3f * scaleUnit, border)
                val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#161514")
                    alpha = alphaInt
                    textSize = 11f * scaleUnit
                    typeface = resolveTypeface(context, EditorialFontKey.MONO)
                    textAlign = Paint.Align.CENTER
                }
                val textY = rect.centerY() - (tp.descent() + tp.ascent()) / 2f
                canvas.drawText(label, rect.centerX(), textY, tp)
            }
        }
    }

    private fun resolveTypeface(context: Context, key: EditorialFontKey): Typeface {
        val resId = when (key) {
            EditorialFontKey.PLAYFAIR -> R.font.playfair_display
            EditorialFontKey.JAKARTA -> R.font.plus_jakarta_sans
            EditorialFontKey.MONO -> R.font.jetbrains_mono
            EditorialFontKey.CAVEAT -> R.font.caveat
        }
        return ResourcesCompat.getFont(context, resId) ?: Typeface.DEFAULT
    }

    private fun savePngToGallery(context: Context, bitmap: Bitmap, fileName: String): Uri {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/Folio")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: throw IllegalStateException("Unable to create MediaStore entry for $fileName")
            resolver.openOutputStream(uri)?.use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            } ?: throw IllegalStateException("Unable to open output stream for $fileName")
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            uri
        } else {
            val dir = File(
                context.getExternalFilesDir(Environment.DIRECTORY_PICTURES),
                "Folio"
            ).apply { mkdirs() }
            val file = File(dir, fileName)
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            Uri.fromFile(file)
        }
    }
}
