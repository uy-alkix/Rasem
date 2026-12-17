package com.example.util

import java.io.File
import java.io.IOException

/**
 * بىخەتەرلىك ياردەمچىسى: Path Traversal ۋە Zip Slip ھۇجۇملىرىنىڭ ئالدىنى ئالىدۇ،
 * شۇنداقلا رەسىم ھۆججەتلىرىنىڭ ئەسلى Magic Bytes ئىمزاسىنى دەلىللەيدۇ.
 */
object PathSecurity {

    private val SAFE_FILENAME_REGEX = Regex("[^A-Za-z0-9._-]")

    fun sanitizeFilename(rawName: String): String {
        val base = rawName.substringAfterLast('/').substringAfterLast('\\').trim()
        val cleaned = base.replace(SAFE_FILENAME_REGEX, "_").trimStart('.')
        return if (cleaned.isBlank()) "img_${System.currentTimeMillis()}.jpg" else cleaned.take(120)
    }

    @Throws(SecurityException::class, IOException::class)
    fun resolveSafeChild(baseDir: File, relativePath: String): File {
        val normalized = relativePath.trimStart('/', '\\')
        if (normalized.isBlank() || normalized.contains("..")) {
            throw SecurityException("خەتەرلىك ھۆججەت يولى بايقالدى")
        }
        val baseCanonical = baseDir.canonicalFile
        val targetFile = File(baseCanonical, normalized).canonicalFile
        val basePrefix = baseCanonical.path.let {
            if (it.endsWith(File.separator)) it else it + File.separator
        }
        if (!targetFile.path.startsWith(basePrefix)) {
            throw SecurityException("ھۆججەت يولى ئاساسىي مۇندەرىجىدىن چىقىپ كەتتى (Path Traversal)")
        }
        return targetFile
    }

    fun isValidImageMagicBytes(header: ByteArray): Boolean {
        if (header.size < 4) return false
        // JPEG: FF D8 FF
        if (header[0] == 0xFF.toByte() && header[1] == 0xD8.toByte() && header[2] == 0xFF.toByte()) {
            return true
        }
        // PNG: 89 50 4E 47
        if (header[0] == 0x89.toByte() &&
            header[1] == 0x50.toByte() &&
            header[2] == 0x4E.toByte() &&
            header[3] == 0x47.toByte()
        ) {
            return true
        }
        // WEBP: RIFF....WEBP
        if (header.size >= 12 &&
            header[0] == 'R'.code.toByte() &&
            header[1] == 'I'.code.toByte() &&
            header[2] == 'F'.code.toByte() &&
            header[3] == 'F'.code.toByte() &&
            header[8] == 'W'.code.toByte() &&
            header[9] == 'E'.code.toByte() &&
            header[10] == 'B'.code.toByte() &&
            header[11] == 'P'.code.toByte()
        ) {
            return true
        }
        // GIF: GIF8
        if (header[0] == 'G'.code.toByte() &&
            header[1] == 'I'.code.toByte() &&
            header[2] == 'F'.code.toByte() &&
            header[3] == '8'.code.toByte()
        ) {
            return true
        }
        // BMP: BM
        if (header[0] == 'B'.code.toByte() && header[1] == 'M'.code.toByte()) {
            return true
        }
        return false
    }
}
