package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface CategoryDao {
    @Query("SELECT * FROM categories ORDER BY sortOrder ASC, createdAt ASC")
    fun observeCategories(): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM categories ORDER BY sortOrder ASC, createdAt ASC")
    suspend fun getAllCategoriesSync(): List<CategoryEntity>

    @Query("SELECT * FROM categories WHERE id = :id LIMIT 1")
    suspend fun getCategoryById(id: String): CategoryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCategory(category: CategoryEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCategoriesIgnore(categories: List<CategoryEntity>)

    @Update
    suspend fun updateCategory(category: CategoryEntity)

    @Query("DELETE FROM categories WHERE id = :id AND isSystemDefault = 0")
    suspend fun deleteCustomCategory(id: String)

    @Query("DELETE FROM categories")
    suspend fun deleteAllCategories()
}

@Dao
interface VaultImageDao {
    @Query("SELECT * FROM vault_images WHERE isDeleted = 0 ORDER BY createdAt DESC")
    fun observeActiveImages(): Flow<List<VaultImageEntity>>

    @Query("SELECT * FROM vault_images WHERE isDeleted = 1 ORDER BY deletedAt DESC")
    fun observeTrashImages(): Flow<List<VaultImageEntity>>

    @Query("SELECT * FROM vault_images")
    suspend fun getAllImagesSync(): List<VaultImageEntity>

    @Query("SELECT * FROM vault_images WHERE isDeleted = 0")
    suspend fun getActiveImagesSync(): List<VaultImageEntity>

    @Query("SELECT * FROM vault_images WHERE isDeleted = 1")
    suspend fun getTrashImagesSync(): List<VaultImageEntity>

    @Query("SELECT * FROM vault_images WHERE id = :id LIMIT 1")
    suspend fun getImageById(id: String): VaultImageEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertImage(image: VaultImageEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertImagesIgnore(images: List<VaultImageEntity>)

    @Update
    suspend fun updateImage(image: VaultImageEntity)

    @Query("UPDATE vault_images SET categoryId = :newCategoryId, updatedAt = :now WHERE categoryId = :oldCategoryId")
    suspend fun reassignCategory(oldCategoryId: String, newCategoryId: String, now: Long)

    @Query("UPDATE vault_images SET isFavorite = :isFavorite, updatedAt = :now WHERE id = :id")
    suspend fun setFavorite(id: String, isFavorite: Boolean, now: Long)

    @Query("UPDATE vault_images SET isDeleted = 1, deletedAt = :deletedAt, updatedAt = :deletedAt WHERE id = :id")
    suspend fun softDeleteImage(id: String, deletedAt: Long)

    @Query("UPDATE vault_images SET isDeleted = 0, deletedAt = NULL, updatedAt = :now WHERE id = :id")
    suspend fun restoreImage(id: String, now: Long)

    @Query("UPDATE vault_images SET isDeleted = 0, deletedAt = NULL, updatedAt = :now WHERE isDeleted = 1")
    suspend fun restoreAllTrash(now: Long)

    @Query("DELETE FROM vault_images WHERE id = :id")
    suspend fun deletePermanentlyById(id: String)

    @Query("DELETE FROM vault_images WHERE isDeleted = 1")
    suspend fun deleteAllTrashPermanently()

    @Query("DELETE FROM vault_images")
    suspend fun deleteAllImages()
}
