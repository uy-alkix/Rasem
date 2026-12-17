package com.example.util

import com.example.data.local.CategoryEntity
import com.example.data.local.VaultImageEntity
import com.example.data.model.VaultResult
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/**
 * ئوچۇق فورماتتىكى زاپاسلاش ماتورى (ZIP + manifest.json).
 * Zip Slip، Zip Bomb ۋە يولسىز ھۆججەت يوللىرىدىن قوغدالغان.
 */
object VaultBackupManager {

    private const val MANIFEST_NAME = "manifest.json"
    private const val MAX_ENTRIES = 1000
    private const val MAX_SINGLE_ENTRY_BYTES = 40L * 1024 * 1024 // 40 MB
    private const val MAX_TOTAL_BYTES = 512L * 1024 * 1024      // 512 MB

    data class BackupBundle(
        val categories: List<CategoryEntity>,
        val images: List<VaultImageEntity>,
        val extractedImageFiles: Map<String, File>
    )

    fun exportVaultToZip(
        outputStream: OutputStream,
        categories: List<CategoryEntity>,
        images: List<VaultImageEntity>,
        imagesDir: File
    ): VaultResult<Int> {
        return try {
            val manifest = JSONObject().apply {
                put("formatVersion", 1)
                put("appName", "رەسىم ئامبىرى")
                put("group", "زېرەك يۇمشاق دېتاللىرى")
                put("exportedAt", System.currentTimeMillis())

                val catArr = JSONArray()
                categories.forEach { cat ->
                    catArr.put(JSONObject().apply {
                        put("id", cat.id)
                        put("name", cat.name)
                        put("iconKey", cat.iconKey)
                        put("colorHex", cat.colorHex)
                        put("isSystemDefault", cat.isSystemDefault)
                        put("sortOrder", cat.sortOrder)
                        put("createdAt", cat.createdAt)
                    })
                }
                put("categories", catArr)

                val imgArr = JSONArray()
                images.forEach { img ->
                    imgArr.put(JSONObject().apply {
                        put("id", img.id)
                        put("categoryId", img.categoryId)
                        put("title", img.title)
                        put("note", img.note)
                        put("fileName", img.fileName)
                        put("width", img.width)
                        put("height", img.height)
                        put("sizeBytes", img.sizeBytes)
                        put("mimeType", img.mimeType)
                        put("isFavorite", img.isFavorite)
                        put("isDeleted", img.isDeleted)
                        put("deletedAt", img.deletedAt ?: JSONObject.NULL)
                        put("createdAt", img.createdAt)
                        put("updatedAt", img.updatedAt)
                    })
                }
                put("images", imgArr)
            }

            var exportedCount = 0
            ZipOutputStream(BufferedOutputStream(outputStream)).use { zos ->
                // 1. Write manifest.json
                zos.putNextEntry(ZipEntry(MANIFEST_NAME))
                zos.write(manifest.toString(2).toByteArray(Charsets.UTF_8))
                zos.closeEntry()

                // 2. Write each existing image file
                val buffer = ByteArray(16 * 1024)
                images.forEach { img ->
                    val file = PathSecurity.resolveSafeChild(imagesDir, img.fileName)
                    if (file.exists() && file.isFile) {
                        zos.putNextEntry(ZipEntry("images/${img.fileName}"))
                        FileInputStream(file).use { fis ->
                            var read: Int
                            while (fis.read(buffer).also { read = it } != -1) {
                                zos.write(buffer, 0, read)
                            }
                        }
                        zos.closeEntry()
                        exportedCount++
                    }
                }
            }
            VaultResult.Success(exportedCount)
        } catch (t: Throwable) {
            VaultResult.Error(
                uyghurMessage = "زاپاس ھۆججەت چىقىرىش مەغلۇپ بولدى.",
                suggestion = "تاللانغان ساقلاش ئورنىدا بوشلۇق بارلىقىنى تەكشۈرۈڭ.",
                cause = t
            )
        }
    }

    fun importVaultFromZip(
        inputStream: InputStream,
        stagingDir: File
    ): VaultResult<BackupBundle> {
        return try {
            if (stagingDir.exists()) stagingDir.deleteRecursively()
            stagingDir.mkdirs()

            var manifestJson: String? = null
            val extractedFiles = mutableMapOf<String, File>()
            var entryCount = 0
            var totalBytes = 0L
            val buffer = ByteArray(16 * 1024)

            ZipInputStream(BufferedInputStream(inputStream)).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    entryCount++
                    if (entryCount > MAX_ENTRIES) {
                        return VaultResult.Error(
                            uyghurMessage = "زاپاس ئارخىپىدىكى ھۆججەت سانى چەكتىن ئېشىپ كەتتى.",
                            suggestion = "پەقەت ئىشەنچلىك «رەسىم ئامبىرى» زاپاس ھۆججىتىنى تاللاڭ."
                        )
                    }
                    if (!entry.isDirectory) {
                        val entryName = entry.name
                        if (entryName == MANIFEST_NAME) {
                            val bytes = readBoundedBytes(zis, MAX_SINGLE_ENTRY_BYTES)
                            totalBytes += bytes.size
                            manifestJson = bytes.toString(Charsets.UTF_8)
                        } else if (entryName.startsWith("images/")) {
                            val cleanName = PathSecurity.sanitizeFilename(entryName.removePrefix("images/"))
                            val outFile = PathSecurity.resolveSafeChild(stagingDir, cleanName)
                            var entryBytes = 0L
                            FileOutputStream(outFile).use { fos ->
                                var read: Int
                                while (zis.read(buffer).also { read = it } != -1) {
                                    entryBytes += read
                                    totalBytes += read
                                    if (entryBytes > MAX_SINGLE_ENTRY_BYTES || totalBytes > MAX_TOTAL_BYTES) {
                                        throw SecurityException("ھۆججەت چوڭلۇقى بىخەتەرلىك چەكلىمىسىدىن ئاشتى")
                                    }
                                    fos.write(buffer, 0, read)
                                }
                            }
                            // Validate image magic bytes
                            val header = ByteArray(16)
                            val readLen = FileInputStream(outFile).use { it.read(header) }
                            if (readLen >= 4 && PathSecurity.isValidImageMagicBytes(header)) {
                                extractedFiles[cleanName] = outFile
                            } else {
                                outFile.delete()
                            }
                        }
                    }
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }

            val rawManifest = manifestJson
                ?: return VaultResult.Error(
                    uyghurMessage = "زاپاس ھۆججىتى ئىچىدە manifest.json تېپىلمىدى.",
                    suggestion = "ئەپ ئارقىلىق چىقىرىلغان توغرا ZIP زاپاس ھۆججىتىنى تاللاڭ."
                )

            val root = JSONObject(rawManifest)
            val categories = mutableListOf<CategoryEntity>()
            val catArr = root.optJSONArray("categories") ?: JSONArray()
            for (i in 0 until catArr.length()) {
                val obj = catArr.getJSONObject(i)
                categories.add(
                    CategoryEntity(
                        id = obj.getString("id"),
                        name = obj.getString("name"),
                        iconKey = obj.optString("iconKey", "folder"),
                        colorHex = obj.optLong("colorHex", 0xFF0E74D4L),
                        isSystemDefault = obj.optBoolean("isSystemDefault", false),
                        sortOrder = obj.optInt("sortOrder", i),
                        createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                    )
                )
            }

            val images = mutableListOf<VaultImageEntity>()
            val imgArr = root.optJSONArray("images") ?: JSONArray()
            for (i in 0 until imgArr.length()) {
                val obj = imgArr.getJSONObject(i)
                val fileName = PathSecurity.sanitizeFilename(obj.getString("fileName"))
                if (extractedFiles.containsKey(fileName)) {
                    images.add(
                        VaultImageEntity(
                            id = obj.getString("id"),
                            categoryId = obj.optString("categoryId", VaultImageEntity.DEFAULT_CATEGORY_ID),
                            title = obj.optString("title", "رەسىم"),
                            note = obj.optString("note", ""),
                            fileName = fileName,
                            thumbFileName = "thumb_$fileName",
                            width = obj.optInt("width", 0),
                            height = obj.optInt("height", 0),
                            sizeBytes = obj.optLong("sizeBytes", 0L),
                            mimeType = obj.optString("mimeType", "image/jpeg"),
                            isFavorite = obj.optBoolean("isFavorite", false),
                            isDeleted = obj.optBoolean("isDeleted", false),
                            deletedAt = if (obj.isNull("deletedAt")) null else obj.optLong("deletedAt"),
                            createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
                            updatedAt = obj.optLong("updatedAt", System.currentTimeMillis())
                        )
                    )
                }
            }

            VaultResult.Success(BackupBundle(categories, images, extractedFiles))
        } catch (t: Throwable) {
            VaultResult.Error(
                uyghurMessage = "زاپاس ھۆججەتنى ئوقۇپ ئەسلىگە كەلتۈرگىلى بولمىدى.",
                suggestion = "ھۆججەتنىڭ بۇزۇلمىغانلىقىنى تەكشۈرۈپ قايتا سىناڭ.",
                cause = t
            )
        }
    }

    private fun readBoundedBytes(zis: ZipInputStream, maxBytes: Long): ByteArray {
        val out = java.io.ByteArrayOutputStream()
        val buf = ByteArray(8192)
        var total = 0L
        var read: Int
        while (zis.read(buf).also { read = it } != -1) {
            total += read
            if (total > maxBytes) {
                throw SecurityException("Manifest چوڭلۇقى چەكتىن ئېشىپ كەتتى")
            }
            out.write(buf, 0, read)
        }
        return out.toByteArray()
    }
}
