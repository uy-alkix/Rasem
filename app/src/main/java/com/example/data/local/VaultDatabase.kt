package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [CategoryEntity::class, VaultImageEntity::class],
    version = 1,
    exportSchema = false
)
abstract class VaultDatabase : RoomDatabase() {
    abstract fun categoryDao(): CategoryDao
    abstract fun vaultImageDao(): VaultImageDao

    companion object {
        @Volatile
        private var INSTANCE: VaultDatabase? = null

        val DEFAULT_CATEGORIES = listOf(
            CategoryEntity(
                id = "cat_personal",
                name = "شەخسىي",
                iconKey = "person",
                colorHex = 0xFF0E74D4L,
                isSystemDefault = true,
                sortOrder = 0
            ),
            CategoryEntity(
                id = "cat_documents",
                name = "ھۆججەتلەر",
                iconKey = "description",
                colorHex = 0xFF0097A7L,
                isSystemDefault = true,
                sortOrder = 1
            ),
            CategoryEntity(
                id = "cat_nature",
                name = "تەبىئەت",
                iconKey = "landscape",
                colorHex = 0xFF15803DL,
                isSystemDefault = true,
                sortOrder = 2
            ),
            CategoryEntity(
                id = "cat_art",
                name = "سەنئەت ۋە ئەتلەس",
                iconKey = "palette",
                colorHex = 0xFFD97706L,
                isSystemDefault = true,
                sortOrder = 3
            )
        )

        fun getInstance(context: Context): VaultDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    VaultDatabase::class.java,
                    "resim_ambiri_vault.db"
                )
                    .addCallback(object : Callback() {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            super.onCreate(db)
                            CoroutineScope(Dispatchers.IO).launch {
                                INSTANCE?.categoryDao()?.insertCategoriesIgnore(DEFAULT_CATEGORIES)
                            }
                        }
                    })
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
