package com.example.data.repository

import android.content.Context
import android.net.Uri
import com.example.data.local.CategoryDao
import com.example.data.local.CategoryEntity
import com.example.data.local.VaultDatabase
import com.example.data.local.VaultImageDao
import com.example.data.local.VaultImageEntity
import com.example.data.model.ImageAdjustments
import com.example.data.model.ImportedBackupSummary
import com.example.data.model.VaultResult
import com.example.util.ImageProcessor
import com.example.util.LocalBitmapCache
import com.example.util.PathSecurity
import com.example.util.VaultBackupManager
import com.example.util.VaultLogger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

class VaultRepository(
    private val context: Context,
    private val categoryDao: CategoryDao,
    private val imageDao: VaultImageDao,
    private val logger: VaultLogger
) {
    val imagesDir: File = File(context.filesDir, "vault/images").apply { mkdirs() }
    val thumbsDir: File = File(context.filesDir, "vault/thumbs").apply { mkdirs() }
    private val stagingDir: File = File(context.filesDir, "vault/staging")

    val categories: Flow<List<CategoryEntity>> = categoryDao.observeCategories()
    val activeImages: Flow<List<VaultImageEntity>> = imageDao.observeActiveImages()
    val trashImages: Flow<List<VaultImageEntity>> = imageDao.observeTrashImages()

    suspend fun ensureDefaultCategories() = withContext(Dispatchers.IO) {
        try {
            if (categoryDao.getAllCategoriesSync().isEmpty()) {
                categoryDao.insertCategoriesIgnore(VaultDatabase.DEFAULT_CATEGORIES)
            }
        } catch (t: Throwable) {
            logger.error("Repo", "كۆڭۈلدىكى تۈرلەرنى قۇرۇشتا خاتالىق", t)
        }
    }

    fun getImageFile(image: VaultImageEntity): File {
        return PathSecurity.resolveSafeChild(imagesDir, image.fileName)
    }

    fun getThumbFile(image: VaultImageEntity): File {
        return PathSecurity.resolveSafeChild(thumbsDir, image.thumbFileName)
    }

    suspend fun importImages(
        uris: List<Uri>,
        targetCategoryId: String
    ): VaultResult<Int> = withContext(Dispatchers.IO) {
        if (uris.isEmpty()) {
            return@withContext VaultResult.Success(0)
        }
        try {
            ensureDefaultCategories()
            val resolvedCategoryId = if (categoryDao.getCategoryById(targetCategoryId) != null) {
                targetCategoryId
            } else {
                VaultImageEntity.DEFAULT_CATEGORY_ID
            }

            var importedCount = 0
            val resolver = context.contentResolver

            for (uri in uris) {
                val id = UUID.randomUUID().toString()
                val mime = resolver.getType(uri) ?: "image/jpeg"
                val ext = when {
                    mime.contains("png", ignoreCase = true) -> "png"
                    mime.contains("webp", ignoreCase = true) -> "webp"
                    else -> "jpg"
                }
                val fileName = PathSecurity.sanitizeFilename("$id.$ext")
                val thumbName = PathSecurity.sanitizeFilename("thumb_$id.jpg")
                val destFile = PathSecurity.resolveSafeChild(imagesDir, fileName)
                val thumbFile = PathSecurity.resolveSafeChild(thumbsDir, thumbName)

                val copied = resolver.openInputStream(uri)?.use { input ->
                    val buffer = ByteArray(16 * 1024)
                    val firstRead = input.read(buffer)
                    if (firstRead <= 0) return@use false
                    if (!PathSecurity.isValidImageMagicBytes(buffer.copyOf(minOf(firstRead, 16)))) {
                        return@use false
                    }
                    FileOutputStream(destFile).use { out ->
                        out.write(buffer, 0, firstRead)
                        var read: Int
                        while (input.read(buffer).also { read = it } != -1) {
                            out.write(buffer, 0, read)
                        }
                    }
                    true
                } ?: false

                if (!copied || !destFile.exists()) {
                    destFile.delete()
                    continue
                }

                val (w, h) = ImageProcessor.readImageDimensions(destFile)
                if (w <= 0 || h <= 0) {
                    destFile.delete()
                    continue
                }

                ImageProcessor.createThumbnail(destFile, thumbFile)

                val now = System.currentTimeMillis()
                val defaultTitle = "رەسىم_${importedCount + 1}"
                val entity = VaultImageEntity(
                    id = id,
                    categoryId = resolvedCategoryId,
                    title = defaultTitle,
                    note = "",
                    fileName = fileName,
                    thumbFileName = thumbName,
                    width = w,
                    height = h,
                    sizeBytes = destFile.length(),
                    mimeType = mime,
                    isFavorite = false,
                    isDeleted = false,
                    deletedAt = null,
                    createdAt = now,
                    updatedAt = now
                )
                imageDao.insertImage(entity)
                importedCount++
            }

            if (importedCount == 0) {
                VaultResult.Error(
                    uyghurMessage = "تاللانغان ھۆججەتلەر ئىناۋەتلىك رەسىم ئەمەس ياكى ئوقۇغىلى بولمىدى.",
                    suggestion = "PNG، JPG ياكى WEBP فورماتىدىكى رەسىمنى تاللاپ قايتا سىناڭ."
                )
            } else {
                logger.info("Repo", "$importedCount دانە رەسىم ئامبارغا كىرگۈزۈلدى")
                VaultResult.Success(importedCount)
            }
        } catch (t: Throwable) {
            logger.error("Repo", "رەسىم كىرگۈزۈش مەغلۇپ بولدى", t)
            VaultResult.Error(
                uyghurMessage = "رەسىمنى ئامبارغا ساقلاش مەغلۇپ بولدى.",
                suggestion = "ئۈسكۈنىدىكى بوش ساقلىغۇچنى تەكشۈرۈپ قايتا سىناڭ.",
                cause = t
            )
        }
    }

    suspend fun createCategory(name: String, colorHex: Long): VaultResult<CategoryEntity> =
        withContext(Dispatchers.IO) {
            val trimmed = name.trim()
            if (trimmed.isEmpty()) {
                return@withContext VaultResult.Error(
                    uyghurMessage = "تۈر ئىسمى قۇرۇق بولسا بولمايدۇ.",
                    suggestion = "ئاز دېگەندە بىر ھەرپ كىرگۈزۈڭ."
                )
            }
            try {
                val existing = categoryDao.getAllCategoriesSync()
                val category = CategoryEntity(
                    id = "cat_${UUID.randomUUID().toString().take(8)}",
                    name = trimmed.take(30),
                    iconKey = "folder",
                    colorHex = colorHex,
                    isSystemDefault = false,
                    sortOrder = existing.size,
                    createdAt = System.currentTimeMillis()
                )
                categoryDao.insertCategory(category)
                logger.info("Repo", "يېڭى تۈر قۇرۇلدى: ${category.id}")
                VaultResult.Success(category)
            } catch (t: Throwable) {
                logger.error("Repo", "تۈر قۇرۇش مەغلۇپ بولدى", t)
                VaultResult.Error(
                    uyghurMessage = "يېڭى تۈر قۇرۇش مەغلۇپ بولدى.",
                    suggestion = "باشقا ئىسىم بىلەن قايتا سىناڭ.",
                    cause = t
                )
            }
        }

    suspend fun deleteCustomCategory(categoryId: String): VaultResult<Unit> =
        withContext(Dispatchers.IO) {
            try {
                val cat = categoryDao.getCategoryById(categoryId)
                    ?: return@withContext VaultResult.Success(Unit)
                if (cat.isSystemDefault) {
                    return@withContext VaultResult.Error(
                        uyghurMessage = "ئاساسىي سىستېما تۈرىنى ئۆچۈرگىلى بولمايدۇ.",
                        suggestion = "پەقەت ئۆزىڭىز قۇرغان خاس تۈرلەرنىلا ئۆچۈرەلەيسىز."
                    )
                }
                imageDao.reassignCategory(
                    oldCategoryId = categoryId,
                    newCategoryId = VaultImageEntity.DEFAULT_CATEGORY_ID,
                    now = System.currentTimeMillis()
                )
                categoryDao.deleteCustomCategory(categoryId)
                logger.info("Repo", "خاس تۈر ئۆچۈرۈلدى: $categoryId")
                VaultResult.Success(Unit)
            } catch (t: Throwable) {
                logger.error("Repo", "تۈر ئۆچۈرۈش مەغلۇپ بولدى", t)
                VaultResult.Error(
                    uyghurMessage = "تۈرنى ئۆچۈرۈشتە خاتالىق كۆرۈلدى.",
                    suggestion = "ئەپنى قايتا ئېچىپ سىناپ بېقىڭ.",
                    cause = t
                )
            }
        }

    suspend fun updateImageDetails(
        imageId: String,
        newTitle: String,
        newNote: String,
        newCategoryId: String
    ): VaultResult<Unit> = withContext(Dispatchers.IO) {
        try {
            val existing = imageDao.getImageById(imageId)
                ?: return@withContext VaultResult.Error(
                    uyghurMessage = "رەسىم تېپىلمىدى.",
                    suggestion = "تىزىملىكنى يېڭىلاپ قايتا تاللاڭ."
                )
            val safeTitle = newTitle.trim().ifEmpty { existing.title }.take(80)
            imageDao.updateImage(
                existing.copy(
                    title = safeTitle,
                    note = newNote.trim().take(300),
                    categoryId = newCategoryId,
                    updatedAt = System.currentTimeMillis()
                )
            )
            VaultResult.Success(Unit)
        } catch (t: Throwable) {
            logger.error("Repo", "رەسىم ئۇچۇرىنى يېڭىلاش مەغلۇپ بولدى", t)
            VaultResult.Error(
                uyghurMessage = "رەسىم ئۇچۇرىنى ساقلىغىلى بولمىدى.",
                suggestion = "قايتا سىناپ بېقىڭ.",
                cause = t
            )
        }
    }

    suspend fun toggleFavorite(imageId: String, favorite: Boolean): VaultResult<Unit> =
        withContext(Dispatchers.IO) {
            try {
                imageDao.setFavorite(imageId, favorite, System.currentTimeMillis())
                VaultResult.Success(Unit)
            } catch (t: Throwable) {
                logger.error("Repo", "ياقتۇرۇش بەلگىسىنى ئۆزگەرتىش مەغلۇپ بولدى", t)
                VaultResult.Error(
                    uyghurMessage = "ھالەتنى يېڭىلىغىلى بولمىدى.",
                    suggestion = "قايتا سىناڭ.",
                    cause = t
                )
            }
        }

    suspend fun moveToTrash(imageId: String): VaultResult<Unit> = withContext(Dispatchers.IO) {
        try {
            imageDao.softDeleteImage(imageId, System.currentTimeMillis())
            logger.info("Repo", "رەسىم ئەخلەت ساندۇقىغا يۆتكەلدى: $imageId")
            VaultResult.Success(Unit)
        } catch (t: Throwable) {
            logger.error("Repo", "ئەخلەت ساندۇقىغا يۆتكەش مەغلۇپ بولدى", t)
            VaultResult.Error(
                uyghurMessage = "رەسىمنى ئەخلەت ساندۇقىغا يۆتكىگىلى بولمىدى.",
                suggestion = "قايتا سىناپ بېقىڭ.",
                cause = t
            )
        }
    }

    suspend fun restoreFromTrash(imageId: String): VaultResult<Unit> = withContext(Dispatchers.IO) {
        try {
            val image = imageDao.getImageById(imageId)
                ?: return@withContext VaultResult.Error(
                    uyghurMessage = "ئەسلىگە قايتۇرىدىغان رەسىم تېپىلمىدى.",
                    suggestion = "ئەخلەت ساندۇقىنى يېڭىلاڭ."
                )
            // Ensure category still exists; fallback to default if deleted
            val catExists = categoryDao.getCategoryById(image.categoryId) != null
            if (!catExists) {
                imageDao.updateImage(
                    image.copy(
                        categoryId = VaultImageEntity.DEFAULT_CATEGORY_ID,
                        isDeleted = false,
                        deletedAt = null,
                        updatedAt = System.currentTimeMillis()
                    )
                )
            } else {
                imageDao.restoreImage(imageId, System.currentTimeMillis())
            }
            logger.info("Repo", "رەسىم ئەسلىگە قايتۇرۇلدى: $imageId")
            VaultResult.Success(Unit)
        } catch (t: Throwable) {
            logger.error("Repo", "رەسىمنى ئەسلىگە قايتۇرۇش مەغلۇپ بولدى", t)
            VaultResult.Error(
                uyghurMessage = "رەسىمنى ئەسلىگە قايتۇرۇش مەغلۇپ بولدى.",
                suggestion = "قايتا سىناپ بېقىڭ.",
                cause = t
            )
        }
    }

    suspend fun restoreAllFromTrash(): VaultResult<Int> = withContext(Dispatchers.IO) {
        try {
            val trash = imageDao.getTrashImagesSync()
            imageDao.restoreAllTrash(System.currentTimeMillis())
            logger.info("Repo", "${trash.size} دانە رەسىم تولۇق ئەسلىگە قايتۇرۇلدى")
            VaultResult.Success(trash.size)
        } catch (t: Throwable) {
            logger.error("Repo", "بارلىق رەسىمنى ئەسلىگە قايتۇرۇش مەغلۇپ بولدى", t)
            VaultResult.Error(
                uyghurMessage = "بارلىق رەسىملەرنى ئەسلىگە قايتۇرغىلى بولمىدى.",
                suggestion = "قايتا سىناڭ.",
                cause = t
            )
        }
    }

    suspend fun deletePermanently(imageId: String): VaultResult<Unit> = withContext(Dispatchers.IO) {
        try {
            val image = imageDao.getImageById(imageId) ?: return@withContext VaultResult.Success(Unit)
            val file = getImageFile(image)
            val thumb = getThumbFile(image)
            if (file.exists()) file.delete()
            if (thumb.exists()) thumb.delete()
            LocalBitmapCache.evictByPrefix(image.id)
            LocalBitmapCache.evictByPrefix(image.fileName)
            imageDao.deletePermanentlyById(imageId)
            logger.info("Repo", "رەسىم مەڭگۈلۈك ئۆچۈرۈلدى: $imageId")
            VaultResult.Success(Unit)
        } catch (t: Throwable) {
            logger.error("Repo", "مەڭگۈلۈك ئۆچۈرۈش مەغلۇپ بولدى", t)
            VaultResult.Error(
                uyghurMessage = "رەسىمنى مەڭگۈلۈك ئۆچۈرگىلى بولمىدى.",
                suggestion = "قايتا سىناپ بېقىڭ.",
                cause = t
            )
        }
    }

    suspend fun emptyTrash(): VaultResult<Int> = withContext(Dispatchers.IO) {
        try {
            val trash = imageDao.getTrashImagesSync()
            trash.forEach { img ->
                val file = getImageFile(img)
                val thumb = getThumbFile(img)
                if (file.exists()) file.delete()
                if (thumb.exists()) thumb.delete()
                LocalBitmapCache.evictByPrefix(img.id)
                LocalBitmapCache.evictByPrefix(img.fileName)
            }
            imageDao.deleteAllTrashPermanently()
            logger.info("Repo", "ئەخلەت ساندۇقى تازىلاندى (${trash.size} دانە)")
            VaultResult.Success(trash.size)
        } catch (t: Throwable) {
            logger.error("Repo", "ئەخلەت ساندۇقىنى تازىلاش مەغلۇپ بولدى", t)
            VaultResult.Error(
                uyghurMessage = "ئەخلەت ساندۇقىنى تازىلاش مەغلۇپ بولدى.",
                suggestion = "قايتا سىناڭ.",
                cause = t
            )
        }
    }

    suspend fun saveEditedImage(
        imageId: String,
        adjustments: ImageAdjustments,
        saveAsCopy: Boolean
    ): VaultResult<VaultImageEntity> = withContext(Dispatchers.IO) {
        try {
            val original = imageDao.getImageById(imageId)
                ?: return@withContext VaultResult.Error(
                    uyghurMessage = "تەھرىرلىنىدىغان رەسىم تېپىلمىدى.",
                    suggestion = "ئامبارغا قايتىپ رەسىمنى قايتا تاللاڭ."
                )
            val sourceFile = getImageFile(original)
            if (!sourceFile.exists()) {
                return@withContext VaultResult.Error(
                    uyghurMessage = "رەسىمنىڭ ئەسلى ھۆججىتى تېپىلمىدى.",
                    suggestion = "زاپاس نۇسخىدىن ئەسلىگە كەلتۈرۈپ سىناڭ."
                )
            }

            if (saveAsCopy) {
                val newId = UUID.randomUUID().toString()
                val ext = sourceFile.extension.ifBlank { "jpg" }
                val newFileName = PathSecurity.sanitizeFilename("$newId.$ext")
                val newThumbName = PathSecurity.sanitizeFilename("thumb_$newId.jpg")
                val outFile = PathSecurity.resolveSafeChild(imagesDir, newFileName)
                val outThumb = PathSecurity.resolveSafeChild(thumbsDir, newThumbName)

                when (val rendered = ImageProcessor.renderEditedBitmap(sourceFile, adjustments, outFile)) {
                    is VaultResult.Error -> return@withContext rendered
                    is VaultResult.Success -> {
                        ImageProcessor.createThumbnail(outFile, outThumb)
                        val now = System.currentTimeMillis()
                        val copyEntity = original.copy(
                            id = newId,
                            title = "${original.title} (تەھرىرلەنگەن)",
                            fileName = newFileName,
                            thumbFileName = newThumbName,
                            width = rendered.data.first,
                            height = rendered.data.second,
                            sizeBytes = outFile.length(),
                            createdAt = now,
                            updatedAt = now
                        )
                        imageDao.insertImage(copyEntity)
                        logger.info("Repo", "تەھرىرلەنگەن يېڭى نۇسخا ساقلاندى: $newId")
                        return@withContext VaultResult.Success(copyEntity)
                    }
                }
            } else {
                val tempFile = PathSecurity.resolveSafeChild(imagesDir, "tmp_${original.fileName}")
                when (val rendered = ImageProcessor.renderEditedBitmap(sourceFile, adjustments, tempFile)) {
                    is VaultResult.Error -> {
                        tempFile.delete()
                        return@withContext rendered
                    }
                    is VaultResult.Success -> {
                        if (sourceFile.exists()) sourceFile.delete()
                        tempFile.renameTo(sourceFile)
                        val thumbFile = getThumbFile(original)
                        ImageProcessor.createThumbnail(sourceFile, thumbFile)
                        LocalBitmapCache.evictByPrefix(original.id)
                        LocalBitmapCache.evictByPrefix(original.fileName)

                        val updated = original.copy(
                            width = rendered.data.first,
                            height = rendered.data.second,
                            sizeBytes = sourceFile.length(),
                            updatedAt = System.currentTimeMillis()
                        )
                        imageDao.updateImage(updated)
                        logger.info("Repo", "رەسىم تەھرىرلىنىپ ئۈستىگە ساقلاندى: $imageId")
                        return@withContext VaultResult.Success(updated)
                    }
                }
            }
        } catch (t: Throwable) {
            logger.error("Repo", "تەھرىرلەنگەن رەسىمنى ساقلاش مەغلۇپ بولدى", t)
            VaultResult.Error(
                uyghurMessage = "تەھرىرلەنگەن رەسىمنى ساقلىغىلى بولمىدى.",
                suggestion = "يېتەرلىك بوشلۇق بارلىقىنى تەكشۈرۈپ قايتا سىناڭ.",
                cause = t
            )
        }
    }

    suspend fun exportBackupToUri(uri: Uri): VaultResult<Int> = withContext(Dispatchers.IO) {
        try {
            val categories = categoryDao.getAllCategoriesSync()
            val images = imageDao.getAllImagesSync()
            context.contentResolver.openOutputStream(uri)?.use { out ->
                val result = VaultBackupManager.exportVaultToZip(out, categories, images, imagesDir)
                if (result is VaultResult.Success) {
                    logger.info("Backup", "${result.data} دانە رەسىم زاپاسلاندى")
                }
                result
            } ?: VaultResult.Error(
                uyghurMessage = "زاپاس ھۆججەت يېزىش يولىنى ئاچقىلى بولمىدى.",
                suggestion = "باشقا ساقلاش ئورنىنى تاللاپ سىناڭ."
            )
        } catch (t: Throwable) {
            logger.error("Backup", "زاپاس چىقىرىش مەغلۇپ بولدى", t)
            VaultResult.Error(
                uyghurMessage = "زاپاس ھۆججەت چىقىرىش جەريانىدا خاتالىق كۆرۈلدى.",
                suggestion = "ساقلاش بوشلۇقىنى تەكشۈرۈپ قايتا سىناڭ.",
                cause = t
            )
        }
    }

    suspend fun importBackupFromUri(uri: Uri): VaultResult<ImportedBackupSummary> =
        withContext(Dispatchers.IO) {
            try {
                val bundleResult = context.contentResolver.openInputStream(uri)?.use { input ->
                    VaultBackupManager.importVaultFromZip(input, stagingDir)
                } ?: return@withContext VaultResult.Error(
                    uyghurMessage = "زاپاس ھۆججەتنى ئوقۇغىلى بولمىدى.",
                    suggestion = "ھۆججەتنى قايتا تاللاڭ."
                )

                val bundle = when (bundleResult) {
                    is VaultResult.Error -> return@withContext bundleResult
                    is VaultResult.Success -> bundleResult.data
                }

                ensureDefaultCategories()
                var addedCategories = 0
                bundle.categories.forEach { cat ->
                    if (categoryDao.getCategoryById(cat.id) == null) {
                        categoryDao.insertCategory(cat)
                        addedCategories++
                    }
                }

                var addedImages = 0
                var skipped = 0
                bundle.images.forEach { img ->
                    if (imageDao.getImageById(img.id) != null) {
                        skipped++
                    } else {
                        val staged = bundle.extractedImageFiles[img.fileName]
                        if (staged != null && staged.exists()) {
                            val destImg = PathSecurity.resolveSafeChild(imagesDir, img.fileName)
                            val destThumb = PathSecurity.resolveSafeChild(thumbsDir, img.thumbFileName)
                            staged.copyTo(destImg, overwrite = true)
                            ImageProcessor.createThumbnail(destImg, destThumb)
                            imageDao.insertImage(img)
                            addedImages++
                        }
                    }
                }
                if (stagingDir.exists()) stagingDir.deleteRecursively()
                logger.info("Backup", "زاپاس ئەسلىگە كەلتۈرۈلدى: $addedImages رەسىم، $addedCategories تۈر")
                VaultResult.Success(ImportedBackupSummary(addedCategories, addedImages, skipped))
            } catch (t: Throwable) {
                if (stagingDir.exists()) stagingDir.deleteRecursively()
                logger.error("Backup", "زاپاستىن ئەسلىگە كەلتۈرۈش مەغلۇپ بولدى", t)
                VaultResult.Error(
                    uyghurMessage = "زاپاس ھۆججەتتىن ئەسلىگە كەلتۈرۈش مەغلۇپ بولدى.",
                    suggestion = "زاپاس ھۆججەتنىڭ بۇزۇلمىغانلىقىنى تەكشۈرۈڭ.",
                    cause = t
                )
            }
        }

    suspend fun cleanWipeVault(): VaultResult<Unit> = withContext(Dispatchers.IO) {
        try {
            imageDao.deleteAllImages()
            categoryDao.deleteAllCategories()
            if (imagesDir.exists()) imagesDir.deleteRecursively()
            if (thumbsDir.exists()) thumbsDir.deleteRecursively()
            if (stagingDir.exists()) stagingDir.deleteRecursively()
            imagesDir.mkdirs()
            thumbsDir.mkdirs()
            LocalBitmapCache.clear()
            categoryDao.insertCategoriesIgnore(VaultDatabase.DEFAULT_CATEGORIES)
            logger.info("Repo", "بارلىق ئامبار پاكىز تازىلاندى")
            VaultResult.Success(Unit)
        } catch (t: Throwable) {
            logger.error("Repo", "پاكىز تازىلاش مەغلۇپ بولدى", t)
            VaultResult.Error(
                uyghurMessage = "ئامبارنى پاكىز تازىلاش جەريانىدا خاتالىق كۆرۈلدى.",
                suggestion = "قايتا سىناپ بېقىڭ.",
                cause = t
            )
        }
    }
}
