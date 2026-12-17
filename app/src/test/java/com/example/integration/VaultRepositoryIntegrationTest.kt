package com.example.integration

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.VaultDatabase
import com.example.data.model.ImageAdjustments
import com.example.data.model.ImageFilterPreset
import com.example.data.model.VaultResult
import com.example.data.repository.VaultRepository
import com.example.util.VaultBackupManager
import com.example.util.VaultLogger
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class VaultRepositoryIntegrationTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private lateinit var context: Context
    private lateinit var db: VaultDatabase
    private lateinit var repository: VaultRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, VaultDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = VaultRepository(
            context = context,
            categoryDao = db.categoryDao(),
            imageDao = db.vaultImageDao(),
            logger = VaultLogger(context)
        )
    }

    @After
    fun tearDown() {
        runBlocking {
            repository.cleanWipeVault()
        }
        db.close()
    }

    private fun createTempPngFile(name: String, w: Int = 100, h: Int = 80): File {
        val file = tempFolder.newFile(name)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        bmp.eraseColor(Color.CYAN)
        FileOutputStream(file).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        bmp.recycle()
        return file
    }

    @Test
    fun `TC-INT-01 import image into custom category and reassign on delete`() = runBlocking {
        repository.ensureDefaultCategories()
        val catResult = repository.createCategory("ئائىلە", 0xFF0E74D4L)
        assertTrue(catResult is VaultResult.Success)
        val customCat = (catResult as VaultResult.Success).data

        val sampleFile = createTempPngFile("family.png")
        val importRes = repository.importImages(listOf(Uri.fromFile(sampleFile)), customCat.id)
        assertTrue(importRes is VaultResult.Success)
        assertEquals(1, (importRes as VaultResult.Success).data)

        val active = repository.activeImages.first()
        assertEquals(1, active.size)
        assertEquals(customCat.id, active.first().categoryId)
        assertTrue(repository.getImageFile(active.first()).exists())

        // Delete custom category -> image should safely move to default category
        repository.deleteCustomCategory(customCat.id)
        val afterCatDelete = repository.activeImages.first()
        assertEquals(1, afterCatDelete.size)
        assertEquals("cat_personal", afterCatDelete.first().categoryId)
    }

    @Test
    fun `TC-INT-02 and TC-INT-03 soft delete restores cleanly and emptyTrash deletes files`() = runBlocking {
        repository.ensureDefaultCategories()
        val sampleFile = createTempPngFile("nature.png")
        repository.importImages(listOf(Uri.fromFile(sampleFile)), "cat_nature")

        val activeBefore = repository.activeImages.first()
        assertEquals(1, activeBefore.size)
        val img = activeBefore.first()

        // Move to trash
        repository.moveToTrash(img.id)
        assertEquals(0, repository.activeImages.first().size)
        assertEquals(1, repository.trashImages.first().size)

        // Restore from trash
        repository.restoreFromTrash(img.id)
        val restored = repository.activeImages.first()
        assertEquals(1, restored.size)
        assertEquals("cat_nature", restored.first().categoryId)
        assertEquals(0, repository.trashImages.first().size)

        // Move to trash again & empty trash permanently
        repository.moveToTrash(img.id)
        val physFile = repository.getImageFile(img)
        assertTrue(physFile.exists())
        repository.emptyTrash()
        assertEquals(0, repository.trashImages.first().size)
        assertFalse(physFile.exists())
    }

    @Test
    fun `TC-INT-04 edit image saves copy and overwrites existing`() = runBlocking {
        repository.ensureDefaultCategories()
        val sampleFile = createTempPngFile("edit_src.png", 120, 60)
        repository.importImages(listOf(Uri.fromFile(sampleFile)), "cat_art")
        val orig = repository.activeImages.first().first()

        val adj = ImageAdjustments(
            brightness = 15f,
            rotationDegrees = 90,
            preset = ImageFilterPreset.CLASSIC_BW
        )
        val copyRes = repository.saveEditedImage(orig.id, adj, saveAsCopy = true)
        assertTrue(copyRes is VaultResult.Success)
        val copyImg = (copyRes as VaultResult.Success).data
        assertEquals(60, copyImg.width)
        assertEquals(120, copyImg.height)
        assertEquals(2, repository.activeImages.first().size)

        val overwriteRes = repository.saveEditedImage(orig.id, adj, saveAsCopy = false)
        assertTrue(overwriteRes is VaultResult.Success)
        val updated = (overwriteRes as VaultResult.Success).data
        assertEquals(60, updated.width)
        assertEquals(120, updated.height)
        assertEquals(2, repository.activeImages.first().size)
    }

    @Test
    fun `TC-INT-05 ZIP backup export import roundtrip and Zip Slip protection`() = runBlocking {
        repository.ensureDefaultCategories()
        val sampleFile = createTempPngFile("backup_pic.png")
        repository.importImages(listOf(Uri.fromFile(sampleFile)), "cat_documents")
        val backupZip = tempFolder.newFile("vault_backup.zip")

        val exportRes = repository.exportBackupToUri(Uri.fromFile(backupZip))
        assertTrue(exportRes is VaultResult.Success)
        assertEquals(1, (exportRes as VaultResult.Success).data)

        // Wipe vault and import back
        repository.cleanWipeVault()
        assertEquals(0, repository.activeImages.first().size)

        val importRes = repository.importBackupFromUri(Uri.fromFile(backupZip))
        assertTrue(importRes is VaultResult.Success)
        assertEquals(1, (importRes as VaultResult.Success).data.importedImages)
        assertEquals(1, repository.activeImages.first().size)

        // Test malicious Zip Slip archive
        val baos = ByteArrayOutputStream()
        ZipOutputStream(baos).use { zos ->
            zos.putNextEntry(ZipEntry("images/../../evil.png"))
            zos.write("not_an_image".toByteArray())
            zos.closeEntry()
        }
        val staging = tempFolder.newFolder("staging_evil")
        val evilRes = VaultBackupManager.importVaultFromZip(
            ByteArrayInputStream(baos.toByteArray()),
            staging
        )
        assertTrue(evilRes is VaultResult.Error)
    }
}
