package com.example.model

import androidx.annotation.DrawableRes
import androidx.annotation.Keep
import com.example.R
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.util.UUID

enum class AspectRatioOption(
    val label: String,
    val shortLabel: String,
    val ratio: Float,
    val exportWidth: Int,
    val exportHeight: Int
) {
    PORTRAIT_4_5("Portrait 4:5", "4:5", 4f / 5f, 1080, 1350),
    SQUARE_1_1("Square 1:1", "1:1", 1f, 1080, 1080),
    STORY_9_16("Story 9:16", "9:16", 9f / 16f, 1080, 1920);

    companion object {
        fun fromRaw(raw: String?): AspectRatioOption =
            entries.firstOrNull { it.name == raw } ?: PORTRAIT_4_5
    }
}

enum class BackgroundTexture(val label: String) {
    CLEAN("Clean Matte"),
    PAPER_GRAIN("Paper Grain"),
    FILM_DUST("35mm Film"),
    STUDIO_GRID("Studio Grid");

    companion object {
        fun fromRaw(raw: String?): BackgroundTexture =
            entries.firstOrNull { it.name == raw } ?: CLEAN
    }
}

enum class TemplateCategory(val label: String) {
    SEAMLESS("Seamless"),
    EDITORIAL("Editorial"),
    FILM("Film"),
    SCRAPBOOK("Scrapbook"),
    CUSTOM("Custom");

    companion object {
        fun fromRaw(raw: String?): TemplateCategory =
            entries.firstOrNull { it.name == raw } ?: CUSTOM
    }
}

enum class LayerType {
    PHOTO,
    TEXT,
    STICKER;

    companion object {
        fun fromRaw(raw: String?): LayerType =
            entries.firstOrNull { it.name == raw } ?: TEXT
    }
}

enum class PhotoFilterPreset(val label: String) {
    ORIGINAL("Original"),
    WARM_FILM("Warm Film"),
    KODAK_GOLD("Kodak Gold"),
    BW_EDITORIAL("B&W Mono"),
    FADED_MATTE("Faded Matte"),
    COOL_GALLERY("Cool Gallery");

    companion object {
        fun fromRaw(raw: String?): PhotoFilterPreset =
            entries.firstOrNull { it.name == raw } ?: ORIGINAL
    }
}

enum class PhotoFrameStyle(val label: String) {
    NONE("Borderless"),
    POLAROID("Polaroid"),
    FILM_STRIP("Film Strip"),
    ARCH("Gallery Arch"),
    SOFT_SHADOW("Soft Frame");

    companion object {
        fun fromRaw(raw: String?): PhotoFrameStyle =
            entries.firstOrNull { it.name == raw } ?: NONE
    }
}

enum class EditorialFontKey(val label: String) {
    PLAYFAIR("Editorial"),
    JAKARTA("Modern"),
    MONO("Typewriter"),
    CAVEAT("Script");

    companion object {
        fun fromRaw(raw: String?): EditorialFontKey =
            entries.firstOrNull { it.name == raw } ?: PLAYFAIR
    }
}

enum class LayerTextAlign(val label: String) {
    START("Left"),
    CENTER("Center"),
    END("Right");

    companion object {
        fun fromRaw(raw: String?): LayerTextAlign =
            entries.firstOrNull { it.name == raw } ?: START
    }
}

enum class StickerKind(val label: String, val defaultLabel: String) {
    TAPE_STRIP("Washi Tape", ""),
    SWIPE_ARROW("Swipe Cue", "SWIPE"),
    ISSUE_STAMP("Issue Stamp", "ISSUE 01"),
    STAR_BURST("Asterisk", ""),
    FILM_MARKER("35mm Code", "PORTRA 400"),
    CIRCLE_BADGE("Stamp Badge", "CURATED"),
    DIVIDER_LINE("Hairline Rule", ""),
    TORN_NOTE("Paper Note", "FIELD NOTES");

    companion object {
        fun fromRaw(raw: String?): StickerKind =
            entries.firstOrNull { it.name == raw } ?: TAPE_STRIP
    }
}

enum class BundledPhotoAsset(val key: String, val label: String, @DrawableRes val resId: Int) {
    ARCH("editorial_arch", "Travertine Arches", R.drawable.img_editorial_arch_1797093987327),
    COFFEE("editorial_coffee", "Morning Studio", R.drawable.img_editorial_coffee_1797093985687),
    COAST("editorial_coast", "Golden Coast", R.drawable.img_editorial_coast_1797093988084),
    BOTANICAL("editorial_botanical", "Olive Vessel", R.drawable.img_editorial_botanical_1797093988160);

    companion object {
        fun fromKey(key: String?): BundledPhotoAsset? =
            entries.firstOrNull { it.key == key }
    }
}

/**
 * Unified panoramic canvas layer.
 * Coordinates are normalized to single-slide units:
 * x in [0f..slideCount] (layers can bridge cleanly across integer slide seams!)
 * y in [0f..1f]
 * width in slide-width units (e.g. 0.7f = 70% of one slide width)
 * height in slide-height units (e.g. 0.55f = 55% of one slide height)
 */
@Keep
data class CanvasLayer(
    val id: String = UUID.randomUUID().toString().take(12),
    val type: LayerType = LayerType.TEXT,
    val x: Float = 0.1f,
    val y: Float = 0.15f,
    val width: Float = 0.72f,
    val height: Float = 0.2f,
    val rotationDeg: Float = 0f,
    val opacity: Float = 1f,
    val zIndex: Int = 0,
    // Photo properties
    val assetKey: String? = null,
    val localUri: String? = null,
    val filter: PhotoFilterPreset = PhotoFilterPreset.ORIGINAL,
    val brightness: Float = 0f, // -0.4f..0.4f
    val contrast: Float = 1f,   // 0.6f..1.5f
    val saturation: Float = 1f, // 0f..1.6f
    val cornerRadiusDp: Float = 0f,
    val frameStyle: PhotoFrameStyle = PhotoFrameStyle.NONE,
    // Text properties
    val text: String = "",
    val fontKey: EditorialFontKey = EditorialFontKey.PLAYFAIR,
    val fontSizeSp: Float = 26f,
    val letterSpacingSp: Float = 0f,
    val colorHex: String = "#161514",
    val highlightHex: String? = null,
    val alignment: LayerTextAlign = LayerTextAlign.START,
    // Sticker properties
    val stickerKind: StickerKind = StickerKind.TAPE_STRIP,
    val tintHex: String = "#161514",
    val label: String = ""
) {
    fun toFirestoreMap(): Map<String, Any> {
        val raw = mutableMapOf<String, Any?>(
            "id" to id,
            "type" to type.name,
            "x" to x.toDouble(),
            "y" to y.toDouble(),
            "width" to width.toDouble(),
            "height" to height.toDouble(),
            "rotationDeg" to rotationDeg.toDouble(),
            "opacity" to opacity.toDouble(),
            "zIndex" to zIndex
        )
        when (type) {
            LayerType.PHOTO -> {
                raw["assetKey"] = assetKey
                raw["localUri"] = localUri
                raw["filter"] = filter.name
                raw["brightness"] = brightness.toDouble()
                raw["contrast"] = contrast.toDouble()
                raw["saturation"] = saturation.toDouble()
                raw["cornerRadiusDp"] = cornerRadiusDp.toDouble()
                raw["frameStyle"] = frameStyle.name
            }
            LayerType.TEXT -> {
                raw["text"] = text
                raw["fontKey"] = fontKey.name
                raw["fontSizeSp"] = fontSizeSp.toDouble()
                raw["letterSpacingSp"] = letterSpacingSp.toDouble()
                raw["colorHex"] = colorHex
                raw["highlightHex"] = highlightHex
                raw["alignment"] = alignment.name
            }
            LayerType.STICKER -> {
                raw["stickerKind"] = stickerKind.name
                raw["tintHex"] = tintHex
                raw["label"] = label
            }
        }
        return raw.filterValues { it != null }.mapValues { it.value!! }
    }

    companion object {
        fun fromFirestoreMap(map: Map<String, Any?>): CanvasLayer {
            val type = LayerType.fromRaw(map["type"] as? String)
            return CanvasLayer(
                id = (map["id"] as? String)?.takeIf { it.isNotBlank() } ?: UUID.randomUUID().toString().take(12),
                type = type,
                x = (map["x"] as? Number)?.toFloat() ?: 0.1f,
                y = (map["y"] as? Number)?.toFloat() ?: 0.15f,
                width = (map["width"] as? Number)?.toFloat() ?: 0.7f,
                height = (map["height"] as? Number)?.toFloat() ?: 0.2f,
                rotationDeg = (map["rotationDeg"] as? Number)?.toFloat() ?: 0f,
                opacity = (map["opacity"] as? Number)?.toFloat()?.coerceIn(0.05f, 1f) ?: 1f,
                zIndex = (map["zIndex"] as? Number)?.toInt() ?: 0,
                assetKey = map["assetKey"] as? String,
                localUri = map["localUri"] as? String,
                filter = PhotoFilterPreset.fromRaw(map["filter"] as? String),
                brightness = (map["brightness"] as? Number)?.toFloat() ?: 0f,
                contrast = (map["contrast"] as? Number)?.toFloat() ?: 1f,
                saturation = (map["saturation"] as? Number)?.toFloat() ?: 1f,
                cornerRadiusDp = (map["cornerRadiusDp"] as? Number)?.toFloat() ?: 0f,
                frameStyle = PhotoFrameStyle.fromRaw(map["frameStyle"] as? String),
                text = map["text"] as? String ?: "",
                fontKey = EditorialFontKey.fromRaw(map["fontKey"] as? String),
                fontSizeSp = (map["fontSizeSp"] as? Number)?.toFloat() ?: 26f,
                letterSpacingSp = (map["letterSpacingSp"] as? Number)?.toFloat() ?: 0f,
                colorHex = map["colorHex"] as? String ?: "#161514",
                highlightHex = map["highlightHex"] as? String,
                alignment = LayerTextAlign.fromRaw(map["alignment"] as? String),
                stickerKind = StickerKind.fromRaw(map["stickerKind"] as? String),
                tintHex = map["tintHex"] as? String ?: "#161514",
                label = map["label"] as? String ?: ""
            )
        }
    }
}

@Keep
@IgnoreExtraProperties
data class CarouselProject(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "Untitled Carousel",
    val aspectRatio: String = AspectRatioOption.PORTRAIT_4_5.name,
    val slideCount: Int = 4,
    val backgroundColorHex: String = "#FAF9F6",
    val backgroundTexture: String = BackgroundTexture.CLEAN.name,
    val templateCategory: String = TemplateCategory.SEAMLESS.name,
    val layers: List<CanvasLayer> = emptyList(),
    val caption: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val aspectRatioEnum: AspectRatioOption get() = AspectRatioOption.fromRaw(aspectRatio)
    val textureEnum: BackgroundTexture get() = BackgroundTexture.fromRaw(backgroundTexture)
    val categoryEnum: TemplateCategory get() = TemplateCategory.fromRaw(templateCategory)
}

data class CarouselTemplate(
    val id: String,
    val name: String,
    val subtitle: String,
    val category: TemplateCategory,
    val defaultAspectRatio: AspectRatioOption,
    val slideCount: Int,
    val backgroundColorHex: String,
    val backgroundTexture: BackgroundTexture,
    val layers: List<CanvasLayer>
)

data class AiSlideCopy(
    val slideIndex: Int,
    val headline: String,
    val body: String
)

data class AiCarouselCopyResult(
    val hooks: List<String>,
    val slides: List<AiSlideCopy>,
    val caption: String,
    val hashtags: List<String>
)
