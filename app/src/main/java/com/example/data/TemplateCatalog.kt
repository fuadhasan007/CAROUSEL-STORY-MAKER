package com.example.data

import com.example.model.AspectRatioOption
import com.example.model.BackgroundTexture
import com.example.model.BundledPhotoAsset
import com.example.model.CanvasLayer
import com.example.model.CarouselProject
import com.example.model.CarouselTemplate
import com.example.model.EditorialFontKey
import com.example.model.LayerTextAlign
import com.example.model.LayerType
import com.example.model.PhotoFilterPreset
import com.example.model.PhotoFrameStyle
import com.example.model.StickerKind
import com.example.model.TemplateCategory

object TemplateCatalog {

    val templates: List<CarouselTemplate> = listOf(
        // 1. SEAMLESS — Panoramic Architecture Issue (cross-frame bridging photos!)
        CarouselTemplate(
            id = "tpl_seamless_atelier",
            name = "Quiet Atelier",
            subtitle = "Seamless panoramic spread with cross-frame arches",
            category = TemplateCategory.SEAMLESS,
            defaultAspectRatio = AspectRatioOption.PORTRAIT_4_5,
            slideCount = 4,
            backgroundColorHex = "#FAF9F6",
            backgroundTexture = BackgroundTexture.PAPER_GRAIN,
            layers = listOf(
                CanvasLayer(
                    id = "s1_photo_bridge",
                    type = LayerType.PHOTO,
                    x = 0.52f, y = 0.14f, width = 0.88f, height = 0.68f,
                    zIndex = 1,
                    assetKey = BundledPhotoAsset.ARCH.key,
                    filter = PhotoFilterPreset.WARM_FILM,
                    frameStyle = PhotoFrameStyle.SOFT_SHADOW
                ),
                CanvasLayer(
                    id = "s1_title",
                    type = LayerType.TEXT,
                    x = 0.08f, y = 0.14f, width = 0.56f, height = 0.28f,
                    zIndex = 4,
                    text = "Quiet\nSpaces",
                    fontKey = EditorialFontKey.PLAYFAIR,
                    fontSizeSp = 34f,
                    letterSpacingSp = -0.4f,
                    colorHex = "#161514"
                ),
                CanvasLayer(
                    id = "s1_issue",
                    type = LayerType.STICKER,
                    x = 0.08f, y = 0.06f, width = 0.34f, height = 0.06f,
                    zIndex = 5,
                    stickerKind = StickerKind.ISSUE_STAMP,
                    tintHex = "#C84B31",
                    label = "ISSUE 04"
                ),
                CanvasLayer(
                    id = "s1_swipe",
                    type = LayerType.STICKER,
                    x = 0.08f, y = 0.86f, width = 0.34f, height = 0.06f,
                    zIndex = 5,
                    stickerKind = StickerKind.SWIPE_ARROW,
                    tintHex = "#161514",
                    label = "SWIPE"
                ),
                CanvasLayer(
                    id = "s2_caption",
                    type = LayerType.TEXT,
                    x = 1.46f, y = 0.24f, width = 0.46f, height = 0.34f,
                    zIndex = 4,
                    text = "Light moves gently across travertine stone before noon.",
                    fontKey = EditorialFontKey.JAKARTA,
                    fontSizeSp = 15f,
                    colorHex = "#4A4742"
                ),
                CanvasLayer(
                    id = "s2_photo_bridge",
                    type = LayerType.PHOTO,
                    x = 1.72f, y = 0.46f, width = 0.72f, height = 0.44f,
                    zIndex = 2,
                    assetKey = BundledPhotoAsset.COFFEE.key,
                    filter = PhotoFilterPreset.FADED_MATTE,
                    frameStyle = PhotoFrameStyle.NONE,
                    cornerRadiusDp = 4f
                ),
                CanvasLayer(
                    id = "s3_photo",
                    type = LayerType.PHOTO,
                    x = 2.48f, y = 0.12f, width = 0.86f, height = 0.62f,
                    zIndex = 2,
                    assetKey = BundledPhotoAsset.BOTANICAL.key,
                    filter = PhotoFilterPreset.ORIGINAL,
                    frameStyle = PhotoFrameStyle.ARCH
                ),
                CanvasLayer(
                    id = "s3_headline",
                    type = LayerType.TEXT,
                    x = 2.10f, y = 0.14f, width = 0.64f, height = 0.16f,
                    zIndex = 5,
                    text = "03 / RITUALS",
                    fontKey = EditorialFontKey.MONO,
                    fontSizeSp = 14f,
                    letterSpacingSp = 1.8f,
                    colorHex = "#C84B31"
                ),
                CanvasLayer(
                    id = "s4_outro",
                    type = LayerType.TEXT,
                    x = 3.16f, y = 0.36f, width = 0.70f, height = 0.26f,
                    zIndex = 4,
                    text = "Save this study for your next visual story.",
                    fontKey = EditorialFontKey.PLAYFAIR,
                    fontSizeSp = 24f,
                    colorHex = "#161514",
                    alignment = LayerTextAlign.CENTER
                ),
                CanvasLayer(
                    id = "s4_badge",
                    type = LayerType.STICKER,
                    x = 3.38f, y = 0.66f, width = 0.24f, height = 0.18f,
                    zIndex = 5,
                    stickerKind = StickerKind.CIRCLE_BADGE,
                    tintHex = "#4A6B5D",
                    label = "FOLIO"
                )
            )
        ),

        // 2. FILM — 35mm Kodak Portra Strip
        CarouselTemplate(
            id = "tpl_film_portra",
            name = "35mm Portra",
            subtitle = "Analog contact sheet with film borders & timecodes",
            category = TemplateCategory.FILM,
            defaultAspectRatio = AspectRatioOption.PORTRAIT_4_5,
            slideCount = 4,
            backgroundColorHex = "#F4F1EA",
            backgroundTexture = BackgroundTexture.FILM_DUST,
            layers = listOf(
                CanvasLayer(
                    id = "f1_photo",
                    type = LayerType.PHOTO,
                    x = 0.08f, y = 0.10f, width = 0.84f, height = 0.66f,
                    zIndex = 1,
                    assetKey = BundledPhotoAsset.COAST.key,
                    filter = PhotoFilterPreset.KODAK_GOLD,
                    frameStyle = PhotoFrameStyle.FILM_STRIP
                ),
                CanvasLayer(
                    id = "f1_code",
                    type = LayerType.STICKER,
                    x = 0.08f, y = 0.80f, width = 0.44f, height = 0.07f,
                    zIndex = 3,
                    stickerKind = StickerKind.FILM_MARKER,
                    tintHex = "#C84B31",
                    label = "PORTRA 400 · 01A"
                ),
                CanvasLayer(
                    id = "f1_title",
                    type = LayerType.TEXT,
                    x = 0.08f, y = 0.87f, width = 0.82f, height = 0.10f,
                    zIndex = 4,
                    text = "MEDITERRANEAN SUMMER ROLL",
                    fontKey = EditorialFontKey.MONO,
                    fontSizeSp = 13f,
                    letterSpacingSp = 1.4f,
                    colorHex = "#161514"
                ),
                CanvasLayer(
                    id = "f2_bridge",
                    type = LayerType.PHOTO,
                    x = 0.90f, y = 0.22f, width = 0.72f, height = 0.56f,
                    zIndex = 2,
                    assetKey = BundledPhotoAsset.ARCH.key,
                    filter = PhotoFilterPreset.WARM_FILM,
                    frameStyle = PhotoFrameStyle.FILM_STRIP
                ),
                CanvasLayer(
                    id = "f2_note",
                    type = LayerType.TEXT,
                    x = 1.18f, y = 0.81f, width = 0.72f, height = 0.12f,
                    zIndex = 4,
                    text = "Golden hour light along the limestone steps.",
                    fontKey = EditorialFontKey.CAVEAT,
                    fontSizeSp = 22f,
                    colorHex = "#2A2825"
                ),
                CanvasLayer(
                    id = "f3_photo",
                    type = LayerType.PHOTO,
                    x = 2.10f, y = 0.12f, width = 0.80f, height = 0.64f,
                    zIndex = 2,
                    assetKey = BundledPhotoAsset.COFFEE.key,
                    filter = PhotoFilterPreset.KODAK_GOLD,
                    frameStyle = PhotoFrameStyle.FILM_STRIP
                ),
                CanvasLayer(
                    id = "f3_stamp",
                    type = LayerType.STICKER,
                    x = 2.52f, y = 0.79f, width = 0.38f, height = 0.07f,
                    zIndex = 4,
                    stickerKind = StickerKind.FILM_MARKER,
                    tintHex = "#161514",
                    label = "EXP 24 / 36"
                ),
                CanvasLayer(
                    id = "f4_photo",
                    type = LayerType.PHOTO,
                    x = 3.12f, y = 0.16f, width = 0.76f, height = 0.58f,
                    zIndex = 2,
                    assetKey = BundledPhotoAsset.BOTANICAL.key,
                    filter = PhotoFilterPreset.BW_EDITORIAL,
                    frameStyle = PhotoFrameStyle.FILM_STRIP
                ),
                CanvasLayer(
                    id = "f4_end",
                    type = LayerType.TEXT,
                    x = 3.12f, y = 0.79f, width = 0.76f, height = 0.12f,
                    zIndex = 4,
                    text = "END OF ROLL — ARCHIVE 2026",
                    fontKey = EditorialFontKey.MONO,
                    fontSizeSp = 12f,
                    letterSpacingSp = 1.6f,
                    colorHex = "#66635D",
                    alignment = LayerTextAlign.CENTER
                )
            )
        ),

        // 3. SCRAPBOOK — Layered Polaroids & Washi Tape
        CarouselTemplate(
            id = "tpl_scrapbook_journal",
            name = "Field Journal",
            subtitle = "Tactile Polaroids, washi tape, and handwritten notes",
            category = TemplateCategory.SCRAPBOOK,
            defaultAspectRatio = AspectRatioOption.PORTRAIT_4_5,
            slideCount = 4,
            backgroundColorHex = "#F7F3EB",
            backgroundTexture = BackgroundTexture.PAPER_GRAIN,
            layers = listOf(
                CanvasLayer(
                    id = "sc1_polaroid",
                    type = LayerType.PHOTO,
                    x = 0.14f, y = 0.18f, width = 0.74f, height = 0.62f,
                    rotationDeg = -4f,
                    zIndex = 1,
                    assetKey = BundledPhotoAsset.COFFEE.key,
                    filter = PhotoFilterPreset.WARM_FILM,
                    frameStyle = PhotoFrameStyle.POLAROID
                ),
                CanvasLayer(
                    id = "sc1_tape",
                    type = LayerType.STICKER,
                    x = 0.34f, y = 0.14f, width = 0.32f, height = 0.08f,
                    rotationDeg = 5f,
                    zIndex = 4,
                    stickerKind = StickerKind.TAPE_STRIP,
                    tintHex = "#D8C8AE"
                ),
                CanvasLayer(
                    id = "sc1_hand",
                    type = LayerType.TEXT,
                    x = 0.16f, y = 0.82f, width = 0.72f, height = 0.12f,
                    zIndex = 5,
                    text = "sunday morning espresso & sketches",
                    fontKey = EditorialFontKey.CAVEAT,
                    fontSizeSp = 25f,
                    colorHex = "#161514",
                    alignment = LayerTextAlign.CENTER
                ),
                CanvasLayer(
                    id = "sc2_bridge_note",
                    type = LayerType.STICKER,
                    x = 0.82f, y = 0.44f, width = 0.46f, height = 0.14f,
                    rotationDeg = -3f,
                    zIndex = 5,
                    stickerKind = StickerKind.TORN_NOTE,
                    tintHex = "#FFFFFF",
                    label = "NOTES FROM THE COAST"
                ),
                CanvasLayer(
                    id = "sc2_photo",
                    type = LayerType.PHOTO,
                    x = 1.24f, y = 0.16f, width = 0.68f, height = 0.56f,
                    rotationDeg = 3.5f,
                    zIndex = 2,
                    assetKey = BundledPhotoAsset.COAST.key,
                    filter = PhotoFilterPreset.FADED_MATTE,
                    frameStyle = PhotoFrameStyle.POLAROID
                ),
                CanvasLayer(
                    id = "sc2_tape",
                    type = LayerType.STICKER,
                    x = 1.46f, y = 0.12f, width = 0.28f, height = 0.07f,
                    rotationDeg = -7f,
                    zIndex = 4,
                    stickerKind = StickerKind.TAPE_STRIP,
                    tintHex = "#C84B31"
                ),
                CanvasLayer(
                    id = "sc3_photo",
                    type = LayerType.PHOTO,
                    x = 2.08f, y = 0.24f, width = 0.74f, height = 0.60f,
                    rotationDeg = -2.5f,
                    zIndex = 2,
                    assetKey = BundledPhotoAsset.BOTANICAL.key,
                    filter = PhotoFilterPreset.ORIGINAL,
                    frameStyle = PhotoFrameStyle.POLAROID
                ),
                CanvasLayer(
                    id = "sc3_star",
                    type = LayerType.STICKER,
                    x = 2.74f, y = 0.14f, width = 0.18f, height = 0.14f,
                    zIndex = 5,
                    stickerKind = StickerKind.STAR_BURST,
                    tintHex = "#C84B31"
                ),
                CanvasLayer(
                    id = "sc4_photo",
                    type = LayerType.PHOTO,
                    x = 3.12f, y = 0.14f, width = 0.74f, height = 0.56f,
                    rotationDeg = 2f,
                    zIndex = 2,
                    assetKey = BundledPhotoAsset.ARCH.key,
                    filter = PhotoFilterPreset.WARM_FILM,
                    frameStyle = PhotoFrameStyle.POLAROID
                ),
                CanvasLayer(
                    id = "sc4_text",
                    type = LayerType.TEXT,
                    x = 3.14f, y = 0.75f, width = 0.72f, height = 0.15f,
                    zIndex = 4,
                    text = "keep collecting quiet moments.",
                    fontKey = EditorialFontKey.CAVEAT,
                    fontSizeSp = 26f,
                    colorHex = "#4A6B5D",
                    alignment = LayerTextAlign.CENTER
                )
            )
        ),

        // 4. EDITORIAL — Magazine Monograph
        CarouselTemplate(
            id = "tpl_editorial_mono",
            name = "Monograph",
            subtitle = "Crisp Swiss typography with architectural grids",
            category = TemplateCategory.EDITORIAL,
            defaultAspectRatio = AspectRatioOption.SQUARE_1_1,
            slideCount = 4,
            backgroundColorHex = "#FFFFFF",
            backgroundTexture = BackgroundTexture.STUDIO_GRID,
            layers = listOf(
                CanvasLayer(
                    id = "ed1_kicker",
                    type = LayerType.TEXT,
                    x = 0.08f, y = 0.08f, width = 0.84f, height = 0.08f,
                    zIndex = 3,
                    text = "NO. 12 — VISUAL ESSAY",
                    fontKey = EditorialFontKey.MONO,
                    fontSizeSp = 12f,
                    letterSpacingSp = 2.0f,
                    colorHex = "#66635D"
                ),
                CanvasLayer(
                    id = "ed1_line",
                    type = LayerType.STICKER,
                    x = 0.08f, y = 0.16f, width = 0.84f, height = 0.02f,
                    zIndex = 3,
                    stickerKind = StickerKind.DIVIDER_LINE,
                    tintHex = "#161514"
                ),
                CanvasLayer(
                    id = "ed1_head",
                    type = LayerType.TEXT,
                    x = 0.08f, y = 0.22f, width = 0.84f, height = 0.34f,
                    zIndex = 4,
                    text = "The Art of Visual Restraint.",
                    fontKey = EditorialFontKey.PLAYFAIR,
                    fontSizeSp = 34f,
                    colorHex = "#161514"
                ),
                CanvasLayer(
                    id = "ed1_swipe",
                    type = LayerType.STICKER,
                    x = 0.08f, y = 0.82f, width = 0.36f, height = 0.07f,
                    zIndex = 4,
                    stickerKind = StickerKind.SWIPE_ARROW,
                    tintHex = "#C84B31",
                    label = "READ ON"
                ),
                CanvasLayer(
                    id = "ed2_photo",
                    type = LayerType.PHOTO,
                    x = 1.08f, y = 0.10f, width = 0.84f, height = 0.56f,
                    zIndex = 1,
                    assetKey = BundledPhotoAsset.BOTANICAL.key,
                    filter = PhotoFilterPreset.COOL_GALLERY,
                    frameStyle = PhotoFrameStyle.NONE
                ),
                CanvasLayer(
                    id = "ed2_body",
                    type = LayerType.TEXT,
                    x = 1.08f, y = 0.72f, width = 0.84f, height = 0.20f,
                    zIndex = 3,
                    text = "01 / Leave generous margins so every photograph has room to breathe.",
                    fontKey = EditorialFontKey.JAKARTA,
                    fontSizeSp = 15f,
                    colorHex = "#161514"
                ),
                CanvasLayer(
                    id = "ed3_photo",
                    type = LayerType.PHOTO,
                    x = 2.08f, y = 0.34f, width = 0.84f, height = 0.56f,
                    zIndex = 1,
                    assetKey = BundledPhotoAsset.ARCH.key,
                    filter = PhotoFilterPreset.BW_EDITORIAL,
                    frameStyle = PhotoFrameStyle.NONE
                ),
                CanvasLayer(
                    id = "ed3_body",
                    type = LayerType.TEXT,
                    x = 2.08f, y = 0.10f, width = 0.84f, height = 0.20f,
                    zIndex = 3,
                    text = "02 / Pair classic serifs with technical monospace captions.",
                    fontKey = EditorialFontKey.JAKARTA,
                    fontSizeSp = 15f,
                    colorHex = "#161514"
                ),
                CanvasLayer(
                    id = "ed4_quote",
                    type = LayerType.TEXT,
                    x = 3.10f, y = 0.30f, width = 0.80f, height = 0.36f,
                    zIndex = 3,
                    text = "\"Simplicity is clarity made visible.\"",
                    fontKey = EditorialFontKey.PLAYFAIR,
                    fontSizeSp = 28f,
                    colorHex = "#161514",
                    alignment = LayerTextAlign.CENTER
                )
            )
        ),

        // 5. SEAMLESS STORIES — Vertical 9:16 Connected Story
        CarouselTemplate(
            id = "tpl_story_sunlit",
            name = "Sunlit Story",
            subtitle = "Connected 9:16 Instagram Story sequence",
            category = TemplateCategory.SEAMLESS,
            defaultAspectRatio = AspectRatioOption.STORY_9_16,
            slideCount = 3,
            backgroundColorHex = "#FAF9F6",
            backgroundTexture = BackgroundTexture.CLEAN,
            layers = listOf(
                CanvasLayer(
                    id = "st1_photo",
                    type = LayerType.PHOTO,
                    x = 0.10f, y = 0.14f, width = 0.80f, height = 0.52f,
                    zIndex = 1,
                    assetKey = BundledPhotoAsset.BOTANICAL.key,
                    filter = PhotoFilterPreset.WARM_FILM,
                    frameStyle = PhotoFrameStyle.ARCH
                ),
                CanvasLayer(
                    id = "st1_title",
                    type = LayerType.TEXT,
                    x = 0.10f, y = 0.70f, width = 0.80f, height = 0.14f,
                    zIndex = 3,
                    text = "Weekend\nLookbook",
                    fontKey = EditorialFontKey.PLAYFAIR,
                    fontSizeSp = 32f,
                    colorHex = "#161514",
                    alignment = LayerTextAlign.CENTER
                ),
                CanvasLayer(
                    id = "st2_bridge",
                    type = LayerType.PHOTO,
                    x = 0.78f, y = 0.24f, width = 0.82f, height = 0.44f,
                    zIndex = 2,
                    assetKey = BundledPhotoAsset.COAST.key,
                    filter = PhotoFilterPreset.KODAK_GOLD,
                    frameStyle = PhotoFrameStyle.SOFT_SHADOW
                ),
                CanvasLayer(
                    id = "st2_caption",
                    type = LayerType.TEXT,
                    x = 1.12f, y = 0.72f, width = 0.76f, height = 0.12f,
                    zIndex = 4,
                    text = "TAP TO CONTINUE THE JOURNEY",
                    fontKey = EditorialFontKey.MONO,
                    fontSizeSp = 12f,
                    letterSpacingSp = 1.5f,
                    colorHex = "#66635D",
                    alignment = LayerTextAlign.CENTER
                ),
                CanvasLayer(
                    id = "st3_photo",
                    type = LayerType.PHOTO,
                    x = 2.12f, y = 0.18f, width = 0.76f, height = 0.48f,
                    zIndex = 2,
                    assetKey = BundledPhotoAsset.COFFEE.key,
                    filter = PhotoFilterPreset.FADED_MATTE,
                    frameStyle = PhotoFrameStyle.POLAROID
                ),
                CanvasLayer(
                    id = "st3_note",
                    type = LayerType.TEXT,
                    x = 2.12f, y = 0.70f, width = 0.76f, height = 0.12f,
                    zIndex = 4,
                    text = "New collection now in studio.",
                    fontKey = EditorialFontKey.PLAYFAIR,
                    fontSizeSp = 22f,
                    colorHex = "#161514",
                    alignment = LayerTextAlign.CENTER
                )
            )
        ),

        // 6. EDITORIAL — Dark Gallery Contrast
        CarouselTemplate(
            id = "tpl_editorial_noir",
            name = "Gallery Noir",
            subtitle = "High-contrast obsidian monograph with warm accents",
            category = TemplateCategory.EDITORIAL,
            defaultAspectRatio = AspectRatioOption.PORTRAIT_4_5,
            slideCount = 3,
            backgroundColorHex = "#1A1918",
            backgroundTexture = BackgroundTexture.FILM_DUST,
            layers = listOf(
                CanvasLayer(
                    id = "nr1_stamp",
                    type = LayerType.STICKER,
                    x = 0.08f, y = 0.08f, width = 0.36f, height = 0.06f,
                    zIndex = 4,
                    stickerKind = StickerKind.ISSUE_STAMP,
                    tintHex = "#FAF9F6",
                    label = "EXHIBITION"
                ),
                CanvasLayer(
                    id = "nr1_photo",
                    type = LayerType.PHOTO,
                    x = 0.40f, y = 0.18f, width = 0.88f, height = 0.58f,
                    zIndex = 1,
                    assetKey = BundledPhotoAsset.ARCH.key,
                    filter = PhotoFilterPreset.BW_EDITORIAL,
                    frameStyle = PhotoFrameStyle.NONE
                ),
                CanvasLayer(
                    id = "nr1_head",
                    type = LayerType.TEXT,
                    x = 0.08f, y = 0.78f, width = 0.84f, height = 0.16f,
                    zIndex = 5,
                    text = "Shadow & Stone",
                    fontKey = EditorialFontKey.PLAYFAIR,
                    fontSizeSp = 32f,
                    colorHex = "#FAF9F6"
                ),
                CanvasLayer(
                    id = "nr2_copy",
                    type = LayerType.TEXT,
                    x = 1.36f, y = 0.24f, width = 0.54f, height = 0.32f,
                    zIndex = 4,
                    text = "Monochrome studies captured in morning gallery light.",
                    fontKey = EditorialFontKey.JAKARTA,
                    fontSizeSp = 16f,
                    colorHex = "#DFDCD4"
                ),
                CanvasLayer(
                    id = "nr3_photo",
                    type = LayerType.PHOTO,
                    x = 2.10f, y = 0.14f, width = 0.80f, height = 0.62f,
                    zIndex = 2,
                    assetKey = BundledPhotoAsset.BOTANICAL.key,
                    filter = PhotoFilterPreset.BW_EDITORIAL,
                    frameStyle = PhotoFrameStyle.SOFT_SHADOW
                ),
                CanvasLayer(
                    id = "nr3_end",
                    type = LayerType.STICKER,
                    x = 2.34f, y = 0.80f, width = 0.32f, height = 0.06f,
                    zIndex = 4,
                    stickerKind = StickerKind.FILM_MARKER,
                    tintHex = "#C84B31",
                    label = "ILFORD HP5"
                )
            )
        )
    )

    fun instantiateFromTemplate(
        template: CarouselTemplate,
        aspectRatio: AspectRatioOption = template.defaultAspectRatio
    ): CarouselProject {
        return CarouselProject(
            title = template.name,
            aspectRatio = aspectRatio.name,
            slideCount = template.slideCount,
            backgroundColorHex = template.backgroundColorHex,
            backgroundTexture = template.backgroundTexture.name,
            templateCategory = template.category.name,
            layers = template.layers
        )
    }

    fun createBlankProject(
        title: String = "New Carousel",
        aspectRatio: AspectRatioOption = AspectRatioOption.PORTRAIT_4_5,
        slideCount: Int = 4
    ): CarouselProject {
        return CarouselProject(
            title = title,
            aspectRatio = aspectRatio.name,
            slideCount = slideCount.coerceIn(2, 10),
            backgroundColorHex = "#FAF9F6",
            backgroundTexture = BackgroundTexture.CLEAN.name,
            templateCategory = TemplateCategory.CUSTOM.name,
            layers = listOf(
                CanvasLayer(
                    id = "blank_title_1",
                    type = LayerType.TEXT,
                    x = 0.10f, y = 0.34f, width = 0.80f, height = 0.24f,
                    zIndex = 2,
                    text = "Your Story\nBegins Here",
                    fontKey = EditorialFontKey.PLAYFAIR,
                    fontSizeSp = 32f,
                    colorHex = "#161514",
                    alignment = LayerTextAlign.CENTER
                ),
                CanvasLayer(
                    id = "blank_swipe_1",
                    type = LayerType.STICKER,
                    x = 0.32f, y = 0.82f, width = 0.36f, height = 0.06f,
                    zIndex = 3,
                    stickerKind = StickerKind.SWIPE_ARROW,
                    tintHex = "#C84B31",
                    label = "SWIPE"
                )
            )
        )
    }
}
