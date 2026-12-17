package com.example.data.model

import com.example.data.local.CategoryEntity
import com.example.data.local.VaultImageEntity

sealed class VaultResult<out T> {
    data class Success<T>(val data: T) : VaultResult<T>()
    data class Error(
        val uyghurMessage: String,
        val suggestion: String,
        val cause: Throwable? = null
    ) : VaultResult<Nothing>()
}

enum class ThemeMode(val labelUy: String) {
    SYSTEM("سىستېما بويىچە"),
    LIGHT("كۈندۈزلۈك (سۈزۈك)"),
    DARK("كېچىلىك (قاراڭغۇ)")
}

enum class SortOrder(val labelUy: String) {
    NEWEST("ئەڭ يېڭىسى ئالدىدا"),
    OLDEST("ئەڭ كونىسى ئالدىدا"),
    NAME_ASC("ئىسىم تەرتىپى بويىچە"),
    SIZE_DESC("چوڭلۇقى بويىچە")
}

enum class ImageFilterPreset(val labelUy: String) {
    ORIGINAL("ئەسلى رەڭ"),
    AZURE_CRISP("كۆك-ئاق ساپ"),
    ETLES_WARM("ئەتلەس ئىللىق"),
    CLASSIC_BW("قارا-ئاق"),
    VINTAGE_SEPIA("كونا سۈرەت"),
    NIGHT_COOL("تۈن سۈزگۈچى")
}

data class ImageAdjustments(
    val brightness: Float = 0f,       // -100f .. +100f
    val contrast: Float = 1f,         // 0.5f .. 2.0f
    val saturation: Float = 1f,       // 0.0f .. 2.0f
    val warmth: Float = 0f,           // -50f .. +50f
    val rotationDegrees: Int = 0,     // 0, 90, 180, 270
    val flipHorizontal: Boolean = false,
    val flipVertical: Boolean = false,
    val preset: ImageFilterPreset = ImageFilterPreset.ORIGINAL
) {
    val isDefault: Boolean
        get() = brightness == 0f &&
            contrast == 1f &&
            saturation == 1f &&
            warmth == 0f &&
            rotationDegrees % 360 == 0 &&
            !flipHorizontal &&
            !flipVertical &&
            preset == ImageFilterPreset.ORIGINAL
}

data class CategoryWithCount(
    val category: CategoryEntity,
    val imageCount: Int
)

data class VaultStats(
    val totalImages: Int = 0,
    val favoriteImages: Int = 0,
    val trashImages: Int = 0,
    val totalSizeBytes: Long = 0L
)

data class ImportedBackupSummary(
    val importedCategories: Int,
    val importedImages: Int,
    val skippedDuplicates: Int
)

data class KutadguWisdom(
    val quote: String,
    val source: String = "يۈسۈپ خاس ھاجىپ — «قۇتادغۇبىلىك»"
)

object CulturalWisdoms {
    val quotes = listOf(
        KutadguWisdom("بىلىم بىلەن كىشى ئۇلۇغ بولۇر، ئەقىل بىلەن ئىش پۈتۈن بولۇر."),
        KutadguWisdom("ئۆز سىرىڭنى ئۆزۈڭ ساقلا، بىخەتەرلىك ھوشيارلىقتىن كېلۇر."),
        KutadguWisdom("ياخشى ئىش قىل، ئىسمىڭ ياخشىلىق بىلەن مەڭگۈ قالۇر."),
        KutadguWisdom("ھۈنەر-بىلىم ئۆگەن، گۈزەل ئەخلاق بىلەن ئىززەت تاپارسەن.")
    )
}
