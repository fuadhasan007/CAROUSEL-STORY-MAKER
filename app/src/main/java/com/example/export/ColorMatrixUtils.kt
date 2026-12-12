package com.example.export

import android.graphics.ColorMatrix as AndroidColorMatrix
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix as ComposeColorMatrix
import com.example.model.PhotoFilterPreset

object ColorMatrixUtils {

    fun buildAndroidColorMatrix(
        preset: PhotoFilterPreset,
        brightness: Float,
        contrast: Float,
        saturation: Float
    ): AndroidColorMatrix {
        val result = AndroidColorMatrix()

        // 1. Preset matrix
        val presetMatrix = when (preset) {
            PhotoFilterPreset.ORIGINAL -> AndroidColorMatrix()
            PhotoFilterPreset.WARM_FILM -> AndroidColorMatrix(
                floatArrayOf(
                    1.08f, 0.03f, 0.00f, 0f, 8f,
                    0.01f, 1.03f, 0.00f, 0f, 4f,
                    0.00f, 0.00f, 0.90f, 0f, 0f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
            PhotoFilterPreset.KODAK_GOLD -> AndroidColorMatrix(
                floatArrayOf(
                    1.14f, 0.04f, -0.02f, 0f, 10f,
                    0.02f, 1.05f, 0.00f, 0f, 6f,
                    -0.02f, 0.02f, 0.84f, 0f, 4f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
            PhotoFilterPreset.BW_EDITORIAL -> AndroidColorMatrix().apply {
                setSaturation(0f)
                postConcat(
                    AndroidColorMatrix(
                        floatArrayOf(
                            1.18f, 0f, 0f, 0f, -14f,
                            0f, 1.18f, 0f, 0f, -14f,
                            0f, 0f, 1.18f, 0f, -14f,
                            0f, 0f, 0f, 1f, 0f
                        )
                    )
                )
            }
            PhotoFilterPreset.FADED_MATTE -> AndroidColorMatrix(
                floatArrayOf(
                    0.92f, 0.02f, 0.02f, 0f, 18f,
                    0.02f, 0.92f, 0.02f, 0f, 17f,
                    0.02f, 0.02f, 0.90f, 0f, 16f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
            PhotoFilterPreset.COOL_GALLERY -> AndroidColorMatrix(
                floatArrayOf(
                    0.94f, 0.00f, 0.02f, 0f, -2f,
                    0.00f, 1.00f, 0.02f, 0f, 2f,
                    0.02f, 0.03f, 1.10f, 0f, 6f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
        }
        result.postConcat(presetMatrix)

        // 2. Saturation
        if (saturation != 1f) {
            val satMatrix = AndroidColorMatrix()
            satMatrix.setSaturation(saturation.coerceIn(0f, 2f))
            result.postConcat(satMatrix)
        }

        // 3. Contrast + Brightness
        if (contrast != 1f || brightness != 0f) {
            val c = contrast.coerceIn(0.5f, 1.6f)
            val translate = (-0.5f * c + 0.5f + brightness.coerceIn(-0.4f, 0.4f)) * 255f
            result.postConcat(
                AndroidColorMatrix(
                    floatArrayOf(
                        c, 0f, 0f, 0f, translate,
                        0f, c, 0f, 0f, translate,
                        0f, 0f, c, 0f, translate,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            )
        }

        return result
    }

    fun buildComposeColorFilter(
        preset: PhotoFilterPreset,
        brightness: Float,
        contrast: Float,
        saturation: Float
    ): ColorFilter {
        val androidMatrix = buildAndroidColorMatrix(preset, brightness, contrast, saturation)
        return ColorFilter.colorMatrix(ComposeColorMatrix(androidMatrix.array))
    }

    fun parseHexColor(hex: String?, fallback: Color = Color(0xFFFAF9F6)): Color {
        if (hex.isNullOrBlank()) return fallback
        return try {
            Color(android.graphics.Color.parseColor(hex))
        } catch (_: Exception) {
            fallback
        }
    }

    fun parseHexColorInt(hex: String?, fallback: Int = android.graphics.Color.parseColor("#FAF9F6")): Int {
        if (hex.isNullOrBlank()) return fallback
        return try {
            android.graphics.Color.parseColor(hex)
        } catch (_: Exception) {
            fallback
        }
    }
}
