package com.example.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.RestoreFromTrash
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.local.VaultImageEntity
import com.example.data.model.ThemeMode
import com.example.ui.components.UyghurGeometricBackdrop
import com.example.ui.screens.AboutDialog
import com.example.ui.screens.ImageDetailDialog
import com.example.ui.screens.ImageEditorScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.TrashScreen
import com.example.ui.screens.VaultScreen
import com.example.ui.theme.LocalGlassTokens
import com.example.ui.theme.ResimAmbiriTheme

enum class VaultTab(val labelUy: String) {
    VAULT("ئامبار"),
    TRASH("ئەسلىگە قايتۇرۇش"),
    SETTINGS("تەڭشەك")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VaultApp(
    viewModel: VaultViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showSplash by rememberSaveable { mutableStateOf(true) }
    var currentTab by rememberSaveable { mutableStateOf(VaultTab.VAULT) }
    var showAboutDialog by remember { mutableStateOf(false) }
    var selectedImageForDetail by remember { mutableStateOf<VaultImageEntity?>(null) }
    var editingImage by remember { mutableStateOf<VaultImageEntity?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(20)
    ) { uris: List<Uri> ->
        if (uris.isNotEmpty()) {
            viewModel.importImages(uris)
        }
    }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri: Uri? ->
        if (uri != null) viewModel.exportBackup(uri)
    }

    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) viewModel.importBackup(uri)
    }

    LaunchedEffect(state.statusBanner) {
        val msg = state.statusBanner
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.dismissBanner()
        }
    }

    ResimAmbiriTheme(themeMode = state.themeMode) {
        if (showSplash) {
            SplashScreen(onFinished = { showSplash = false })
            return@ResimAmbiriTheme
        }

        val activeEditing = editingImage
        if (activeEditing != null) {
            ImageEditorScreen(
                image = activeEditing,
                imageFile = viewModel.getImageFile(activeEditing),
                isBusy = state.isBusy,
                onClose = { editingImage = null },
                onSave = { adjustments, saveAsCopy ->
                    viewModel.saveEditedImage(
                        imageId = activeEditing.id,
                        adjustments = adjustments,
                        saveAsCopy = saveAsCopy
                    ) {
                        editingImage = null
                    }
                }
            )
            return@ResimAmbiriTheme
        }

        val isDarkNow = LocalGlassTokens.current.isDark

        Box(modifier = Modifier.fillMaxSize()) {
            UyghurGeometricBackdrop(modifier = Modifier.fillMaxSize())

            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val isWideScreen = maxWidth >= 640.dp

                Row(modifier = Modifier.fillMaxSize()) {
                    if (isWideScreen) {
                        NavigationRail(
                            modifier = Modifier
                                .fillMaxHeight()
                                .windowInsetsPadding(WindowInsets.statusBars)
                        ) {
                            VaultTab.entries.forEach { tab ->
                                NavigationRailItem(
                                    selected = currentTab == tab,
                                    onClick = { currentTab = tab },
                                    icon = { TabIcon(tab, state.stats.trashImages) },
                                    label = { Text(tab.labelUy) },
                                    modifier = Modifier.testTag("nav_rail_${tab.name.lowercase()}")
                                )
                            }
                        }
                    }

                    Scaffold(
                        modifier = Modifier.weight(1f),
                        containerColor = Color.Transparent,
                        contentWindowInsets = WindowInsets(0, 0, 0, 0),
                        snackbarHost = {
                            SnackbarHost(
                                hostState = snackbarHostState,
                                modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                            )
                        },
                        topBar = {
                            TopAppBar(
                                title = {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = "رەسىم ئامبىرى",
                                            style = MaterialTheme.typography.titleLarge
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.WifiOff,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                                    modifier = Modifier.size(13.dp)
                                                )
                                                Text(
                                                    text = "تورسىز",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                                )
                                            }
                                        }
                                    }
                                },
                                actions = {
                                    IconButton(
                                        onClick = {
                                            val next = if (isDarkNow) ThemeMode.LIGHT else ThemeMode.DARK
                                            viewModel.setThemeMode(next)
                                        },
                                        modifier = Modifier.testTag("quick_theme_toggle")
                                    ) {
                                        Icon(
                                            imageVector = if (isDarkNow) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                                            contentDescription = "كۈندۈز/كېچە ئۇسلۇبىنى ئالماشتۇرۇش",
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = { showAboutDialog = true },
                                        modifier = Modifier.testTag("top_about_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Info,
                                            contentDescription = "ھەققىدە",
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                },
                                colors = TopAppBarDefaults.topAppBarColors(
                                    containerColor = LocalGlassTokens.current.cardBackground
                                )
                            )
                        },
                        floatingActionButton = {
                            if (currentTab == VaultTab.VAULT) {
                                ExtendedFloatingActionButton(
                                    onClick = {
                                        photoPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    icon = {
                                        Icon(
                                            imageVector = Icons.Rounded.AddPhotoAlternate,
                                            contentDescription = null,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    },
                                    text = { Text("رەسىم قوشۇش") },
                                    modifier = Modifier
                                        .then(
                                            if (isWideScreen) Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                                            else Modifier
                                        )
                                        .testTag("fab_import_image")
                                )
                            }
                        },
                        bottomBar = {
                            if (!isWideScreen) {
                                NavigationBar(
                                    containerColor = LocalGlassTokens.current.cardBackground
                                ) {
                                    VaultTab.entries.forEach { tab ->
                                        NavigationBarItem(
                                            selected = currentTab == tab,
                                            onClick = { currentTab = tab },
                                            icon = { TabIcon(tab, state.stats.trashImages) },
                                            label = { Text(tab.labelUy) },
                                            modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
                                        )
                                    }
                                }
                            }
                        }
                    ) { innerPadding ->
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            AnimatedVisibility(visible = state.isBusy) {
                                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                            }

                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .widthIn(max = 960.dp)
                            ) {
                                when (currentTab) {
                                    VaultTab.VAULT -> VaultScreen(
                                        state = state,
                                        imageFileProvider = viewModel::getImageFile,
                                        thumbFileProvider = viewModel::getThumbFile,
                                        onSelectCategory = viewModel::selectCategory,
                                        onSearchChange = viewModel::updateSearchQuery,
                                        onSortChange = viewModel::setSortOrder,
                                        onImportClick = {
                                            photoPickerLauncher.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        },
                                        onCreateCategory = viewModel::createCategory,
                                        onDeleteCategory = viewModel::deleteCustomCategory,
                                        onImageClick = { selectedImageForDetail = it },
                                        onEditImageClick = { editingImage = it },
                                        onToggleFavorite = viewModel::toggleFavorite,
                                        onMoveToTrash = viewModel::moveToTrash
                                    )

                                    VaultTab.TRASH -> TrashScreen(
                                        state = state,
                                        imageFileProvider = viewModel::getImageFile,
                                        thumbFileProvider = viewModel::getThumbFile,
                                        onRestore = viewModel::restoreFromTrash,
                                        onRestoreAll = viewModel::restoreAllTrash,
                                        onDeleteForever = viewModel::deletePermanently,
                                        onEmptyTrash = viewModel::emptyTrash
                                    )

                                    VaultTab.SETTINGS -> SettingsScreen(
                                        state = state,
                                        onThemeChange = viewModel::setThemeMode,
                                        onExportBackup = {
                                            exportBackupLauncher.launch("resim-ambiri-backup.zip")
                                        },
                                        onImportBackup = {
                                            importBackupLauncher.launch(
                                                arrayOf("application/zip", "application/x-zip-compressed")
                                            )
                                        },
                                        onCleanWipe = viewModel::cleanWipeVault,
                                        onRefreshLogs = viewModel::refreshLogs,
                                        onClearLogs = viewModel::clearLogs,
                                        onOpenAbout = { showAboutDialog = true }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        selectedImageForDetail?.let { img ->
            val latest = state.allActiveImages.firstOrNull { it.id == img.id } ?: img
            ImageDetailDialog(
                image = latest,
                imageFile = viewModel.getImageFile(latest),
                categories = state.categories.map { it.category },
                onDismiss = { selectedImageForDetail = null },
                onSaveDetails = { title, note, catId ->
                    viewModel.updateImageDetails(latest.id, title, note, catId)
                },
                onToggleFavorite = { viewModel.toggleFavorite(latest) },
                onOpenEditor = {
                    selectedImageForDetail = null
                    editingImage = latest
                },
                onMoveToTrash = { viewModel.moveToTrash(latest.id) }
            )
        }

        if (showAboutDialog) {
            AboutDialog(onDismiss = { showAboutDialog = false })
        }

        state.errorState?.let { err ->
            AlertDialog(
                onDismissRequest = viewModel::dismissError,
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ErrorOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error
                        )
                        Text("خاتالىق كۆرۈلدى")
                    }
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(err.uyghurMessage, textAlign = TextAlign.Justify)
                        Text(
                            text = "تەۋسىيە: ${err.suggestion}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                confirmButton = {
                    Button(onClick = viewModel::dismissError) {
                        Text("ماقۇل")
                    }
                }
            )
        }
    }
}

@Composable
private fun TabIcon(tab: VaultTab, trashCount: Int) {
    when (tab) {
        VaultTab.VAULT -> Icon(
            imageVector = Icons.Rounded.PhotoLibrary,
            contentDescription = tab.labelUy,
            modifier = Modifier.size(22.dp)
        )
        VaultTab.TRASH -> BadgedBox(
            badge = {
                if (trashCount > 0) {
                    Badge { Text("$trashCount") }
                }
            }
        ) {
            Icon(
                imageVector = Icons.Rounded.RestoreFromTrash,
                contentDescription = tab.labelUy,
                modifier = Modifier.size(22.dp)
            )
        }
        VaultTab.SETTINGS -> Icon(
            imageVector = Icons.Rounded.Settings,
            contentDescription = tab.labelUy,
            modifier = Modifier.size(22.dp)
        )
    }
}
