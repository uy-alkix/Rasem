package com.example.util

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.util.LruCache
import com.example.data.model.ImageAdjustments
import com.example.data.model.ImageFilterPreset
import com.example.data.model.VaultResult
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

object ImageProcessor {

    private const val MAX_OUTPUT_DIMENSION = 2560

    fun buildColorMatrix(adjustments: ImageAdjustments): ColorMatrix {
        val result = ColorMatrix()

        // 1. Preset matrix
        val presetMatrix = when (adjustments.preset) {
            ImageFilterPreset.ORIGINAL -> ColorMatrix()
            ImageFilterPreset.AZURE_CRISP -> ColorMatrix(
                floatArrayOf(
                    0.95f, 0f, 0f, 0f, 0f,
                    0f, 1.02f, 0f, 0f, 4f,
                    0f, 0f, 1.12f, 0f, 10f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
            ImageFilterPreset.ETLES_WARM -> ColorMatrix(
                floatArrayOf(
                    1.12f, 0.04f, 0f, 0f, 8f,
                    0f, 1.03f, 0f, 0f, 4f,
                    0f, 0f, 0.88f, 0f, -4f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
            ImageFilterPreset.CLASSIC_BW -> ColorMatrix().apply { setSaturation(0f) }
            ImageFilterPreset.VINTAGE_SEPIA -> ColorMatrix(
                floatArrayOf(
                    0.393f, 0.769f, 0.189f, 0f, 0f,
                    0.349f, 0.686f, 0.168f, 0f, 0f,
                    0.272f, 0.534f, 0.131f, 0f, 0f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
            ImageFilterPreset.NIGHT_COOL -> ColorMatrix(
                floatArrayOf(
                    0.85f, 0f, 0f, 0f, -6f,
                    0f, 0.94f, 0f, 0f, 2f,
                    0f, 0.05f, 1.15f, 0f, 14f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
        }
        result.postConcat(presetMatrix)

        // 2. Saturation
        if (adjustments.saturation != 1f) {
            val satMatrix = ColorMatrix().apply {
                setSaturation(adjustments.saturation.coerceIn(0f, 2.5f))
            }
            result.postConcat(satMatrix)
        }

        // 3. Contrast & Brightness
        val c = adjustments.contrast.coerceIn(0.4f, 2.2f)
        val b = adjustments.brightness.coerceIn(-120f, 120f)
        if (c != 1f || b != 0f) {
            val translate = (1f - c) * 128f + b
            val bcMatrix = ColorMatrix(
                floatArrayOf(
                    c, 0f, 0f, 0f, translate,
                    0f, c, 0f, 0f, translate,
                    0f, 0f, c, 0f, translate,
                    0f, 0f, 0f, 1f, 0f
                )
            )
            result.postConcat(bcMatrix)
        }

        // 4. Warmth (Red/Blue balance)
        val w = adjustments.warmth.coerceIn(-60f, 60f)
        if (w != 0f) {
            val warmthMatrix = ColorMatrix(
                floatArrayOf(
                    1f, 0f, 0f, 0f, w,
                    0f, 1f, 0f, 0f, w * 0.25f,
                    0f, 0f, 1f, 0f, -w,
                    0f, 0f, 0f, 1f, 0f
                )
            )
            result.postConcat(warmthMatrix)
        }

        return result
    }

    fun readImageDimensions(file: File): Pair<Int, Int> {
        if (!file.exists()) return 0 to 0
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, opts)
        return max(0, opts.outWidth) to max(0, opts.outHeight)
    }

    fun decodeSampledBitmap(file: File, maxDimension: Int): Bitmap? {
        if (!file.exists() || maxDimension <= 0) return null
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, boundsOpts)
        if (boundsOpts.outWidth <= 0 || boundsOpts.outHeight <= 0) return null

        val sampleSize = calculateInSampleSize(
            boundsOpts.outWidth,
            boundsOpts.outHeight,
            maxDimension,
            maxDimension
        )
        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        return BitmapFactory.decodeFile(file.absolutePath, decodeOpts)
    }

    fun createThumbnail(sourceFile: File, thumbFile: File, maxDim: Int = 420): Boolean {
        return try {
            val sampled = decodeSampledBitmap(sourceFile, maxDim) ?: return false
            val scale = minOf(
                maxDim.toFloat() / sampled.width.toFloat(),
                maxDim.toFloat() / sampled.height.toFloat(),
                1f
            )
            val targetW = max(1, (sampled.width * scale).roundToInt())
            val targetH = max(1, (sampled.height * scale).roundToInt())
            val scaled = if (targetW != sampled.width || targetH != sampled.height) {
                Bitmap.createScaledBitmap(sampled, targetW, targetH, true).also {
                    if (it !== sampled) sampled.recycle()
                }
            } else {
                sampled
            }
            thumbFile.parentFile?.mkdirs()
            FileOutputStream(thumbFile).use { out ->
                scaled.compress(Bitmap.CompressFormat.JPEG, 85, out)
            }
            scaled.recycle()
            true
        } catch (_: Exception) {
            false
        }
    }

    fun renderEditedBitmap(
        sourceFile: File,
        adjustments: ImageAdjustments,
        outputFile: File
    ): VaultResult<Pair<Int, Int>> {
        var sourceBitmap: Bitmap? = null
        var transformedBitmap: Bitmap? = null
        var outputBitmap: Bitmap? = null
        return try {
            sourceBitmap = decodeSampledBitmap(sourceFile, MAX_OUTPUT_DIMENSION)
                ?: return VaultResult.Error(
                    uyghurMessage = "رەسىم ھۆججىتىنى ئوقۇغىلى بولمىدى.",
                    suggestion = "ھۆججەتنىڭ بۇزۇلمىغانلىقىنى تەكشۈرۈپ قايتا سىناڭ."
                )

            val matrix = Matrix().apply {
                val sx = if (adjustments.flipHorizontal) -1f else 1f
                val sy = if (adjustments.flipVertical) -1f else 1f
                postScale(sx, sy)
                val rot = ((adjustments.rotationDegrees % 360) + 360) % 360
                if (rot != 0) {
                    postRotate(rot.toFloat())
                }
            }

            transformedBitmap = Bitmap.createBitmap(
                sourceBitmap,
                0,
                0,
                sourceBitmap.width,
                sourceBitmap.height,
                matrix,
                true
            )

            outputBitmap = Bitmap.createBitmap(
                transformedBitmap.width,
                transformedBitmap.height,
                Bitmap.Config.ARGB_8888
            )
            val canvas = Canvas(outputBitmap)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                colorFilter = ColorMatrixColorFilter(buildColorMatrix(adjustments))
            }
            canvas.drawBitmap(transformedBitmap, 0f, 0f, paint)

            outputFile.parentFile?.mkdirs()
            val format = if (outputFile.extension.equals("png", ignoreCase = true)) {
                Bitmap.CompressFormat.PNG
            } else {
                Bitmap.CompressFormat.JPEG
            }
            FileOutputStream(outputFile).use { out ->
                outputBitmap.compress(format, 92, out)
            }
            VaultResult.Success(outputBitmap.width to outputBitmap.height)
        } catch (t: Throwable) {
            VaultResult.Error(
                uyghurMessage = "رەسىمنى پىششىقلاپ ساقلاش جەريانىدا خاتالىق كۆرۈلدى.",
                suggestion = "ئۈسكۈنىدە يېتەرلىك بوشلۇق بارلىقىنى تەكشۈرۈپ قايتا سىناڭ.",
                cause = t
            )
        } finally {
            if (outputBitmap != null && outputBitmap !== transformedBitmap && outputBitmap !== sourceBitmap) {
                outputBitmap.recycle()
            }
            if (transformedBitmap != null && transformedBitmap !== sourceBitmap) {
                transformedBitmap.recycle()
            }
            sourceBitmap?.recycle()
        }
    }

    private fun calculateInSampleSize(
        width: Int,
        height: Int,
        reqWidth: Int,
        reqHeight: Int
    ): Int {
        var inSampleSize = 1
        if (height > reqHeight || width > reqWidth) {
            val halfHeight = height / 2
            val halfWidth = width / 2
            while ((halfHeight / inSampleSize) >= reqHeight &&
                (halfWidth / inSampleSize) >= reqWidth
            ) {
                inSampleSize *= 2
            }
        }
        return inSampleSize
    }
}

object LocalBitmapCache {
    private val maxKb = (Runtime.getRuntime().maxMemory() / 1024L / 8L).toInt().coerceIn(8 * 1024, 28 * 1024)

    private val cache = object : LruCache<String, Bitmap>(maxKb) {
        override fun sizeOf(key: String, value: Bitmap): Int {
            return (value.byteCount / 1024).coerceAtLeast(1)
        }
    }

    fun get(key: String): Bitmap? = cache.get(key)

    fun put(key: String, bitmap: Bitmap) {
        if (!bitmap.isRecycled) {
            cache.put(key, bitmap)
        }
    }

    fun evictByPrefix(idOrName: String) {
        val snapshot = cache.snapshot()
        snapshot.keys.filter { it.contains(idOrName) }.forEach { cache.remove(it) }
    }

    fun clear() {
        cache.evictAll()
    }
}
