package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.CategoryEntity
import com.example.data.local.UserPreferencesRepository
import com.example.data.local.VaultDatabase
import com.example.data.local.VaultImageEntity
import com.example.data.model.CategoryWithCount
import com.example.data.model.ImageAdjustments
import com.example.data.model.SortOrder
import com.example.data.model.ThemeMode
import com.example.data.model.VaultResult
import com.example.data.model.VaultStats
import com.example.data.repository.VaultRepository
import com.example.util.VaultLogger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

data class VaultUiState(
    val categories: List<CategoryWithCount> = emptyList(),
    val filteredImages: List<VaultImageEntity> = emptyList(),
    val allActiveImages: List<VaultImageEntity> = emptyList(),
    val trashImages: List<VaultImageEntity> = emptyList(),
    val selectedCategoryId: String? = null, // null = All, FAVORITES_FILTER_ID = Favorites
    val searchQuery: String = "",
    val sortOrder: SortOrder = SortOrder.NEWEST,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val stats: VaultStats = VaultStats(),
    val isBusy: Boolean = false,
    val statusBanner: String? = null,
    val errorState: VaultResult.Error? = null,
    val recentLogs: List<String> = emptyList()
) {
    companion object {
        const val FAVORITES_FILTER_ID = "__favorites__"
    }
}

class VaultViewModel(application: Application) : AndroidViewModel(application) {

    private val logger = VaultLogger(application)
    private val db = VaultDatabase.getInstance(application)
    private val prefsRepo = UserPreferencesRepository(application)
    val repository = VaultRepository(
        context = application,
        categoryDao = db.categoryDao(),
        imageDao = db.vaultImageDao(),
        logger = logger
    )

    private val selectedCategoryId = MutableStateFlow<String?>(null)
    private val searchQuery = MutableStateFlow("")
    private val isBusy = MutableStateFlow(false)
    private val statusBanner = MutableStateFlow<String?>(null)
    private val errorState = MutableStateFlow<VaultResult.Error?>(null)
    private val recentLogs = MutableStateFlow<List<String>>(emptyList())

    private data class CoreFlows(
        val categories: List<CategoryEntity>,
        val activeImages: List<VaultImageEntity>,
        val trashImages: List<VaultImageEntity>,
        val sortOrder: SortOrder,
        val themeMode: ThemeMode
    )

    private data class InteractionState(
        val selectedCategoryId: String?,
        val searchQuery: String,
        val isBusy: Boolean,
        val statusBanner: String?,
        val errorState: VaultResult.Error?,
        val recentLogs: List<String>
    )

    private val coreFlow = combine(
        repository.categories,
        repository.activeImages,
        repository.trashImages,
        prefsRepo.sortOrder,
        prefsRepo.themeMode
    ) { cats, active, trash, sort, theme ->
        CoreFlows(cats, active, trash, sort, theme)
    }

    private val interactionFlow = combine(
        selectedCategoryId,
        searchQuery,
        isBusy,
        statusBanner,
        errorState
    ) { selCat, query, busy, banner, err ->
        InteractionState(selCat, query, busy, banner, err, emptyList())
    }.combine(recentLogs) { inter, logs ->
        inter.copy(recentLogs = logs)
    }

    val uiState: StateFlow<VaultUiState> = combine(coreFlow, interactionFlow) { core, inter ->
        val countsByCat = core.activeImages.groupingBy { it.categoryId }.eachCount()
        val categoriesWithCounts = core.categories.map { cat ->
            CategoryWithCount(cat, countsByCat[cat.id] ?: 0)
        }

        val queryTrimmed = inter.searchQuery.trim()
        val filtered = core.activeImages
            .filter { img ->
                when (inter.selectedCategoryId) {
                    null -> true
                    VaultUiState.FAVORITES_FILTER_ID -> img.isFavorite
                    else -> img.categoryId == inter.selectedCategoryId
                }
            }
            .filter { img ->
                if (queryTrimmed.isEmpty()) true
                else img.title.contains(queryTrimmed, ignoreCase = true) ||
                    img.note.contains(queryTrimmed, ignoreCase = true)
            }
            .let { list ->
                when (core.sortOrder) {
                    SortOrder.NEWEST -> list.sortedByDescending { it.createdAt }
                    SortOrder.OLDEST -> list.sortedBy { it.createdAt }
                    SortOrder.NAME_ASC -> list.sortedBy { it.title }
                    SortOrder.SIZE_DESC -> list.sortedByDescending { it.sizeBytes }
                }
            }

        val stats = VaultStats(
            totalImages = core.activeImages.size,
            favoriteImages = core.activeImages.count { it.isFavorite },
            trashImages = core.trashImages.size,
            totalSizeBytes = (core.activeImages + core.trashImages).sumOf { it.sizeBytes }
        )

        VaultUiState(
            categories = categoriesWithCounts,
            filteredImages = filtered,
            allActiveImages = core.activeImages,
            trashImages = core.trashImages,
            selectedCategoryId = inter.selectedCategoryId,
            searchQuery = inter.searchQuery,
            sortOrder = core.sortOrder,
            themeMode = core.themeMode,
            stats = stats,
            isBusy = inter.isBusy,
            statusBanner = inter.statusBanner,
            errorState = inter.errorState,
            recentLogs = inter.recentLogs
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = VaultUiState()
    )

    init {
        viewModelScope.launch {
            repository.ensureDefaultCategories()
            refreshLogs()
        }
    }

    fun selectCategory(categoryId: String?) {
        selectedCategoryId.value = categoryId
    }

    fun updateSearchQuery(query: String) {
        searchQuery.value = query
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { prefsRepo.setThemeMode(mode) }
    }

    fun setSortOrder(order: SortOrder) {
        viewModelScope.launch { prefsRepo.setSortOrder(order) }
    }

    fun dismissBanner() {
        statusBanner.value = null
    }

    fun dismissError() {
        errorState.value = null
    }

    fun getImageFile(image: VaultImageEntity): File = repository.getImageFile(image)

    fun getThumbFile(image: VaultImageEntity): File = repository.getThumbFile(image)

    fun importImages(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            isBusy.value = true
            val targetCat = selectedCategoryId.value
                ?.takeIf { it != VaultUiState.FAVORITES_FILTER_ID }
                ?: VaultImageEntity.DEFAULT_CATEGORY_ID
            when (val res = repository.importImages(uris, targetCat)) {
                is VaultResult.Success -> {
                    statusBanner.value = "${res.data} دانە رەسىم ئامبارغا بىخەتەر ساقلاندى"
                }
                is VaultResult.Error -> errorState.value = res
            }
            isBusy.value = false
            refreshLogs()
        }
    }

    fun createCategory(name: String, colorHex: Long) {
        viewModelScope.launch {
            when (val res = repository.createCategory(name, colorHex)) {
                is VaultResult.Success -> {
                    selectedCategoryId.value = res.data.id
                    statusBanner.value = "«${res.data.name}» تۈرى قۇرۇلدى"
                }
                is VaultResult.Error -> errorState.value = res
            }
            refreshLogs()
        }
    }

    fun deleteCustomCategory(categoryId: String) {
        viewModelScope.launch {
            when (val res = repository.deleteCustomCategory(categoryId)) {
                is VaultResult.Success -> {
                    if (selectedCategoryId.value == categoryId) {
                        selectedCategoryId.value = null
                    }
                    statusBanner.value = "تۈر ئۆچۈرۈلدى، رەسىملەر «شەخسىي» تۈرىگە يۆتكەلدى"
                }
                is VaultResult.Error -> errorState.value = res
            }
            refreshLogs()
        }
    }

    fun updateImageDetails(imageId: String, title: String, note: String, categoryId: String) {
        viewModelScope.launch {
            when (val res = repository.updateImageDetails(imageId, title, note, categoryId)) {
                is VaultResult.Success -> statusBanner.value = "رەسىم ئۇچۇرى يېڭىلاندى"
                is VaultResult.Error -> errorState.value = res
            }
        }
    }

    fun toggleFavorite(image: VaultImageEntity) {
        viewModelScope.launch {
            when (val res = repository.toggleFavorite(image.id, !image.isFavorite)) {
                is VaultResult.Success -> Unit
                is VaultResult.Error -> errorState.value = res
            }
        }
    }

    fun moveToTrash(imageId: String) {
        viewModelScope.launch {
            when (val res = repository.moveToTrash(imageId)) {
                is VaultResult.Success -> {
                    statusBanner.value = "رەسىم ئەخلەت ساندۇقىغا يۆتكەلدى (خالىغاندا ئەسلىگە قايتۇرالايسىز)"
                }
                is VaultResult.Error -> errorState.value = res
            }
            refreshLogs()
        }
    }

    fun restoreFromTrash(imageId: String) {
        viewModelScope.launch {
            when (val res = repository.restoreFromTrash(imageId)) {
                is VaultResult.Success -> statusBanner.value = "رەسىم ئامبارغا ئەسلىگە قايتۇرۇلدى"
                is VaultResult.Error -> errorState.value = res
            }
            refreshLogs()
        }
    }

    fun restoreAllTrash() {
        viewModelScope.launch {
            isBusy.value = true
            when (val res = repository.restoreAllFromTrash()) {
                is VaultResult.Success -> {
                    statusBanner.value = "${res.data} دانە رەسىم تولۇق ئەسلىگە قايتۇرۇلدى"
                }
                is VaultResult.Error -> errorState.value = res
            }
            isBusy.value = false
            refreshLogs()
        }
    }

    fun deletePermanently(imageId: String) {
        viewModelScope.launch {
            when (val res = repository.deletePermanently(imageId)) {
                is VaultResult.Success -> statusBanner.value = "رەسىم مەڭگۈلۈك ئۆچۈرۈلدى"
                is VaultResult.Error -> errorState.value = res
            }
            refreshLogs()
        }
    }

    fun emptyTrash() {
        viewModelScope.launch {
            isBusy.value = true
            when (val res = repository.emptyTrash()) {
                is VaultResult.Success -> {
                    statusBanner.value = "ئەخلەت ساندۇقى پاكىز تازىلاندى (${res.data} دانە)"
                }
                is VaultResult.Error -> errorState.value = res
            }
            isBusy.value = false
            refreshLogs()
        }
    }

    fun saveEditedImage(
        imageId: String,
        adjustments: ImageAdjustments,
        saveAsCopy: Boolean,
        onSaved: (VaultImageEntity) -> Unit
    ) {
        viewModelScope.launch {
            isBusy.value = true
            when (val res = repository.saveEditedImage(imageId, adjustments, saveAsCopy)) {
                is VaultResult.Success -> {
                    statusBanner.value = if (saveAsCopy) {
                        "تەھرىرلەنگەن يېڭى نۇسخا ساقلاندى"
                    } else {
                        "رەسىم تەھرىرلىنىپ ساقلاندى"
                    }
                    onSaved(res.data)
                }
                is VaultResult.Error -> errorState.value = res
            }
            isBusy.value = false
            refreshLogs()
        }
    }

    fun exportBackup(uri: Uri) {
        viewModelScope.launch {
            isBusy.value = true
            when (val res = repository.exportBackupToUri(uri)) {
                is VaultResult.Success -> {
                    statusBanner.value = "${res.data} دانە رەسىم بىلەن زاپاس ZIP ھۆججىتى چىقىرىلدى"
                }
                is VaultResult.Error -> errorState.value = res
            }
            isBusy.value = false
            refreshLogs()
        }
    }

    fun importBackup(uri: Uri) {
        viewModelScope.launch {
            isBusy.value = true
            when (val res = repository.importBackupFromUri(uri)) {
                is VaultResult.Success -> {
                    val s = res.data
                    statusBanner.value = "زاپاس ئەسلىگە كەلتۈرۈلدى: ${s.importedImages} رەسىم، ${s.importedCategories} تۈر"
                }
                is VaultResult.Error -> errorState.value = res
            }
            isBusy.value = false
            refreshLogs()
        }
    }

    fun cleanWipeVault() {
        viewModelScope.launch {
            isBusy.value = true
            when (val res = repository.cleanWipeVault()) {
                is VaultResult.Success -> {
                    selectedCategoryId.value = null
                    statusBanner.value = "ئامبار پاكىز تازىلاندى"
                }
                is VaultResult.Error -> errorState.value = res
            }
            isBusy.value = false
            refreshLogs()
        }
    }

    fun refreshLogs() {
        viewModelScope.launch {
            recentLogs.value = withContext(Dispatchers.IO) { logger.readRecentLogs() }
        }
    }

    fun clearLogs() {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { logger.clearLogs() }
            recentLogs.value = emptyList()
            statusBanner.value = "يەرلىك خاتىرىلەر تازىلاندى"
        }
    }
}
