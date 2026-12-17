package com.arshfaris.xflox.model

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ColorMatrixColorFilter
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.graphics.Paint
import android.net.Uri
import android.os.Build
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix as ComposeColorMatrix
import android.media.ExifInterface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

enum class CaptureDestination(val label: String) {
    FEED("Feed"),
    REELS("Reels"),
    STORY("Story")
}

enum class CameraFilterPreset(
    val displayName: String,
    val matrixValues: FloatArray,
    val overlayTint: Color,
    val overlayAlpha: Float,
    val glowAccent: Color
) {
    ORIGINAL(
        displayName = "Original",
        matrixValues = floatArrayOf(
            1f, 0f, 0f, 0f, 0f,
            0f, 1f, 0f, 0f, 0f,
            0f, 0f, 1f, 0f, 0f,
            0f, 0f, 0f, 1f, 0f
        ),
        overlayTint = Color.Transparent,
        overlayAlpha = 0f,
        glowAccent = Color(0xFF00F5FF)
    ),
    NEON_CYBER(
        displayName = "Neon Cyber",
        matrixValues = floatArrayOf(
            1.22f, -0.08f, 0.14f, 0f, -8f,
            -0.06f, 1.10f, 0.20f, 0f, 4f,
            0.16f, 0.12f, 1.38f, 0f, 14f,
            0f, 0f, 0f, 1f, 0f
        ),
        overlayTint = Color(0xFF00F5FF),
        overlayAlpha = 0.12f,
        glowAccent = Color(0xFF00F5FF)
    ),
    GOLDEN_HOUR(
        displayName = "Golden Hour",
        matrixValues = floatArrayOf(
            1.26f, 0.12f, 0f, 0f, 18f,
            0.06f, 1.12f, 0f, 0f, 10f,
            0f, 0f, 0.78f, 0f, -10f,
            0f, 0f, 0f, 1f, 0f
        ),
        overlayTint = Color(0xFFFF6B00),
        overlayAlpha = 0.14f,
        glowAccent = Color(0xFFFF6B00)
    ),
    NOIR_BW(
        displayName = "Noir B&W",
        matrixValues = floatArrayOf(
            0.38f, 0.72f, 0.14f, 0f, -22f,
            0.38f, 0.72f, 0.14f, 0f, -22f,
            0.38f, 0.72f, 0.14f, 0f, -22f,
            0f, 0f, 0f, 1f, 0f
        ),
        overlayTint = Color(0xFF0D0D14),
        overlayAlpha = 0.14f,
        glowAccent = Color(0xFFE2E8F0)
    ),
    VIVID_POP(
        displayName = "Vivid Pop",
        matrixValues = floatArrayOf(
            1.35f, -0.14f, -0.08f, 0f, -10f,
            -0.10f, 1.32f, -0.08f, 0f, -8f,
            -0.08f, -0.12f, 1.38f, 0f, -6f,
            0f, 0f, 0f, 1f, 0f
        ),
        overlayTint = Color(0xFFFF007F),
        overlayAlpha = 0.08f,
        glowAccent = Color(0xFFFF007F)
    ),
    DREAMY_GLOW(
        displayName = "Dreamy Glow",
        matrixValues = floatArrayOf(
            1.06f, 0.08f, 0.08f, 0f, 16f,
            0.05f, 1.04f, 0.08f, 0f, 14f,
            0.08f, 0.08f, 1.14f, 0f, 20f,
            0f, 0f, 0f, 1f, 0f
        ),
        overlayTint = Color(0xFFA855F7),
        overlayAlpha = 0.13f,
        glowAccent = Color(0xFFC084FC)
    ),
    VINTAGE_FILM(
        displayName = "Vintage Film",
        matrixValues = floatArrayOf(
            0.96f, 0.18f, 0.06f, 0f, 14f,
            0.08f, 0.92f, 0.06f, 0f, 10f,
            0.04f, 0.10f, 0.72f, 0f, 6f,
            0f, 0f, 0f, 1f, 0f
        ),
        overlayTint = Color(0xFFFCD34D),
        overlayAlpha = 0.10f,
        glowAccent = Color(0xFFFCD34D)
    ),
    COOL_AQUA(
        displayName = "Cool Aqua",
        matrixValues = floatArrayOf(
            0.84f, 0.02f, 0.10f, 0f, -6f,
            0.04f, 1.14f, 0.14f, 0f, 8f,
            0.08f, 0.16f, 1.28f, 0f, 16f,
            0f, 0f, 0f, 1f, 0f
        ),
        overlayTint = Color(0xFF00F5FF),
        overlayAlpha = 0.11f,
        glowAccent = Color(0xFF38BDF8)
    ),
    SUNSET_ROSE(
        displayName = "Sunset Rose",
        matrixValues = floatArrayOf(
            1.28f, 0.04f, 0.12f, 0f, 12f,
            0.02f, 0.94f, 0.08f, 0f, 2f,
            0.10f, 0.04f, 1.16f, 0f, 10f,
            0f, 0f, 0f, 1f, 0f
        ),
        overlayTint = Color(0xFFFF007F),
        overlayAlpha = 0.14f,
        glowAccent = Color(0xFFFF007F)
    );

    fun toComposeColorFilter(): ColorFilter? =
        if (this == ORIGINAL) null else ColorFilter.colorMatrix(ComposeColorMatrix(matrixValues))

    companion object {
        fun fromName(raw: String?): CameraFilterPreset =
            entries.firstOrNull {
                it.displayName.equals(raw, ignoreCase = true) || it.name.equals(raw, ignoreCase = true)
            } ?: ORIGINAL
    }
}

suspend fun bakeColorFilterToJpeg(
    context: Context,
    sourceUri: Uri,
    preset: CameraFilterPreset
): Uri = withContext(Dispatchers.IO) {
    if (preset == CameraFilterPreset.ORIGINAL) return@withContext sourceUri

    val decoded = loadOrientedBitmap(context, sourceUri) ?: return@withContext sourceUri
    val maxDim = 1600
    val scale = minOf(1f, maxDim.toFloat() / maxOf(decoded.width, decoded.height).coerceAtLeast(1))
    val targetW = (decoded.width * scale).toInt().coerceAtLeast(1)
    val targetH = (decoded.height * scale).toInt().coerceAtLeast(1)

    val scaledBitmap = if (scale < 0.99f) {
        Bitmap.createScaledBitmap(decoded, targetW, targetH, true).also {
            if (it !== decoded) decoded.recycle()
        }
    } else {
        decoded
    }

    val output = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(output)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        colorFilter = ColorMatrixColorFilter(preset.matrixValues)
    }
    canvas.drawBitmap(scaledBitmap, 0f, 0f, paint)
    if (scaledBitmap !== output) {
        scaledBitmap.recycle()
    }

    if (preset.overlayAlpha > 0f) {
        val tintPaint = Paint().apply {
            val c = preset.overlayTint
            color = android.graphics.Color.argb(
                (preset.overlayAlpha * 255).toInt().coerceIn(0, 255),
                (c.red * 255).toInt().coerceIn(0, 255),
                (c.green * 255).toInt().coerceIn(0, 255),
                (c.blue * 255).toInt().coerceIn(0, 255)
            )
        }
        canvas.drawRect(0f, 0f, targetW.toFloat(), targetH.toFloat(), tintPaint)
    }

    val outFile = File(context.cacheDir, "xflox_filtered_${System.currentTimeMillis()}.jpg")
    FileOutputStream(outFile).use { stream ->
        output.compress(Bitmap.CompressFormat.JPEG, 92, stream)
    }
    output.recycle()
    Uri.fromFile(outFile)
}

private fun loadOrientedBitmap(context: Context, uri: Uri): Bitmap? {
    return try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val src = ImageDecoder.createSource(context.contentResolver, uri)
            ImageDecoder.decodeBitmap(src) { decoder, _, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                decoder.isMutableRequired = true
            }
        } else {
            val raw = context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it)
            } ?: return null
            val orientation = context.contentResolver.openInputStream(uri)?.use { stream ->
                ExifInterface(stream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            } ?: ExifInterface.ORIENTATION_NORMAL

            val matrix = Matrix()
            when (orientation) {
                ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
                ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
                ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            }
            if (!matrix.isIdentity) {
                Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, matrix, true).also {
                    if (it !== raw) raw.recycle()
                }
            } else {
                raw
            }
        }
    } catch (_: Exception) {
        null
    }
}
