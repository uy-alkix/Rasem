package com.example.unit

import android.graphics.Bitmap
import android.graphics.Color
import com.example.data.model.ImageAdjustments
import com.example.data.model.ImageFilterPreset
import com.example.data.model.VaultResult
import com.example.util.ImageProcessor
import com.example.util.PathSecurity
import com.example.util.VaultLogger
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.FileOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ImageProcessorUnitTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun `TC-UNIT-01 color matrix reflects brightness contrast and grayscale`() {
        val defaults = ImageAdjustments()
        assertTrue(defaults.isDefault)

        val edited = ImageAdjustments(
            brightness = 40f,
            contrast = 1.2f,
            saturation = 0f,
            warmth = 15f,
            preset = ImageFilterPreset.AZURE_CRISP
        )
        assertFalse(edited.isDefault)

        val matrix = ImageProcessor.buildColorMatrix(edited)
        val arr = matrix.array
        assertEquals(20, arr.size)
        // Contrast scaling + brightness translation should make translation values non-zero
        assertTrue(arr[4] != 0f || arr[9] != 0f || arr[14] != 0f)
    }

    @Test
    fun `TC-UNIT-02 renderEditedBitmap rotates 90 degrees and saves output`() {
        val src = tempFolder.newFile("sample.png")
        val out = tempFolder.newFile("edited.jpg")

        val bmp = Bitmap.createBitmap(120, 80, Bitmap.Config.ARGB_8888)
        bmp.eraseColor(Color.BLUE)
        FileOutputStream(src).use { fos ->
            bmp.compress(Bitmap.CompressFormat.PNG, 100, fos)
        }
        bmp.recycle()

        val adj = ImageAdjustments(
            brightness = 20f,
            rotationDegrees = 90,
            flipHorizontal = true,
            preset = ImageFilterPreset.ETLES_WARM
        )
        val result = ImageProcessor.renderEditedBitmap(src, adj, out)
        assertTrue(result is VaultResult.Success)
        val (newW, newH) = (result as VaultResult.Success).data
        assertEquals(80, newW)
        assertEquals(120, newH)
        assertTrue(out.exists() && out.length() > 0L)
    }

    @Test
    fun `TC-UNIT-03 PathSecurity prevents path traversal and rejects non-image magic bytes`() {
        val baseDir = tempFolder.newFolder("vault")

        val safe = PathSecurity.resolveSafeChild(baseDir, "photo_1.jpg")
        assertTrue(safe.canonicalPath.startsWith(baseDir.canonicalPath))

        var threw = false
        try {
            PathSecurity.resolveSafeChild(baseDir, "../../etc/passwd")
        } catch (_: SecurityException) {
            threw = true
        }
        assertTrue("Expected SecurityException on path traversal", threw)

        val jpegMagic = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE0.toByte())
        val pngMagic = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A)
        val fakeHtml = "<!DOCTYPE html>".toByteArray()

        assertTrue(PathSecurity.isValidImageMagicBytes(jpegMagic))
        assertTrue(PathSecurity.isValidImageMagicBytes(pngMagic))
        assertFalse(PathSecurity.isValidImageMagicBytes(fakeHtml))
    }

    @Test
    fun `TC-UNIT-04 VaultLogger sanitizes local paths and emails`() {
        val raw = "Failed at /data/user/0/com.example/files/photo.jpg for user@example.com"
        val clean = VaultLogger.sanitizePii(raw)
        assertFalse(clean.contains("/data/user/0"))
        assertFalse(clean.contains("user@example.com"))
        assertTrue(clean.contains("[يەرلىك_يول]"))
        assertTrue(clean.contains("[ئېلخەت]"))
    }
}
