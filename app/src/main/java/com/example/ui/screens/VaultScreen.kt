package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.CategoryEntity
import com.example.data.local.VaultImageEntity
import com.example.data.model.CulturalWisdoms
import com.example.data.model.SortOrder
import com.example.ui.VaultUiState
import com.example.ui.components.GlassCard
import com.example.ui.components.KutadguQuoteCard
import com.example.ui.components.VaultLocalImage
import com.example.ui.components.ZerekFooter
import com.example.ui.theme.LocalGlassTokens
import java.io.File

@Composable
fun VaultScreen(
    state: VaultUiState,
    imageFileProvider: (VaultImageEntity) -> File,
    thumbFileProvider: (VaultImageEntity) -> File,
    onSelectCategory: (String?) -> Unit,
    onSearchChange: (String) -> Unit,
    onSortChange: (SortOrder) -> Unit,
    onImportClick: () -> Unit,
    onCreateCategory: (String, Long) -> Unit,
    onDeleteCategory: (String) -> Unit,
    onImageClick: (VaultImageEntity) -> Unit,
    onEditImageClick: (VaultImageEntity) -> Unit,
    onToggleFavorite: (VaultImageEntity) -> Unit,
    onMoveToTrash: (String) -> Unit
) {
    var showCreateCatDialog by remember { mutableStateOf(false) }
    var categoryToDelete by remember { mutableStateOf<CategoryEntity?>(null) }
    var sortMenuExpanded by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("vault_screen")
    ) {
        // Search + Sort row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = state.searchQuery,
                onValueChange = onSearchChange,
                modifier = Modifier
                    .weight(1f)
                    .testTag("search_input"),
                placeholder = { Text("ئىسمى ياكى ئىزاھاتى بويىچە ئىزدەش...") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = "ئىزدەش",
                        modifier = Modifier.size(20.dp)
                    )
                },
                trailingIcon = {
                    if (state.searchQuery.isNotEmpty()) {
                        IconButton(
                            onClick = { onSearchChange("") },
                            modifier = Modifier.testTag("clear_search_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "ئىزدەشنى تازىلاش",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp)
            )

            Box {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = LocalGlassTokens.current.cardBackground,
                    border = BorderStroke(1.dp, LocalGlassTokens.current.cardBorder)
                ) {
                    IconButton(
                        onClick = { sortMenuExpanded = true },
                        modifier = Modifier.testTag("sort_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Sort,
                            contentDescription = "تەرتىپلەش",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                DropdownMenu(
                    expanded = sortMenuExpanded,
                    onDismissRequest = { sortMenuExpanded = false }
                ) {
                    SortOrder.entries.forEach { order ->
                        DropdownMenuItem(
                            text = { Text(order.labelUy) },
                            onClick = {
                                onSortChange(order)
                                sortMenuExpanded = false
                            },
                            trailingIcon = {
                                if (state.sortOrder == order) {
                                    Text("✓", color = MaterialTheme.colorScheme.primary)
                                }
                            }
                        )
                    }
                }
            }
        }

        // Category horizontal chips
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("category_chips_row"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            item {
                FilterChip(
                    selected = state.selectedCategoryId == null,
                    onClick = { onSelectCategory(null) },
                    label = { Text("ھەممىسى (${state.stats.totalImages})") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.PhotoLibrary,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    modifier = Modifier.testTag("chip_all")
                )
            }

            item {
                FilterChip(
                    selected = state.selectedCategoryId == VaultUiState.FAVORITES_FILTER_ID,
                    onClick = { onSelectCategory(VaultUiState.FAVORITES_FILTER_ID) },
                    label = { Text("ياقتۇرغانلار (${state.stats.favoriteImages})") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Favorite,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    modifier = Modifier.testTag("chip_favorites")
                )
            }

            items(state.categories, key = { it.category.id }) { catWithCount ->
                val cat = catWithCount.category
                val selected = state.selectedCategoryId == cat.id
                FilterChip(
                    selected = selected,
                    onClick = { onSelectCategory(cat.id) },
                    label = { Text("${cat.name} (${catWithCount.imageCount})") },
                    leadingIcon = {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(Color(cat.colorHex))
                        )
                    },
                    trailingIcon = if (!cat.isSystemDefault && selected) {
                        {
                            IconButton(
                                onClick = { categoryToDelete = cat },
                                modifier = Modifier.testTag("delete_cat_${cat.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "تۈرنى ئۆچۈرۈش",
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    } else null,
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = Color(cat.colorHex).copy(alpha = 0.16f),
                        selectedLabelColor = MaterialTheme.colorScheme.onSurface
                    ),
                    modifier = Modifier.testTag("chip_cat_${cat.id}")
                )
            }

            item {
                OutlinedButton(
                    onClick = { showCreateCatDialog = true },
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("add_category_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CreateNewFolder,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("يېڭى تۈر")
                }
            }
        }

        // Main content area
        if (state.filteredImages.isEmpty()) {
            VaultEmptyState(
                hasAnyImagesInVault = state.allActiveImages.isNotEmpty(),
                isSearching = state.searchQuery.isNotBlank(),
                onImportClick = onImportClick,
                onClearFilter = {
                    onSearchChange("")
                    onSelectCategory(null)
                }
            )
        } else {
            val categoryMap = remember(state.categories) {
                state.categories.associateBy { it.category.id }
            }
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 160.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("vault_image_grid"),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(state.filteredImages, key = { it.id }) { image ->
                    val catName = categoryMap[image.categoryId]?.category?.name ?: "شەخسىي"
                    val catColor = Color(categoryMap[image.categoryId]?.category?.colorHex ?: 0xFF0E74D4L)
                    val thumb = thumbFileProvider(image)
                    val displayFile = if (thumb.exists()) thumb else imageFileProvider(image)

                    VaultImageCard(
                        image = image,
                        displayFile = displayFile,
                        categoryName = catName,
                        categoryColor = catColor,
                        onClick = { onImageClick(image) },
                        onEditClick = { onEditImageClick(image) },
                        onToggleFavorite = { onToggleFavorite(image) },
                        onDeleteClick = { onMoveToTrash(image.id) }
                    )
                }

                item(span = { GridItemSpan(maxLineSpan) }) {
                    ZerekFooter()
                }
            }
        }
    }

    if (showCreateCatDialog) {
        CreateCategoryDialog(
            onDismiss = { showCreateCatDialog = false },
            onCreate = { name, colorHex ->
                onCreateCategory(name, colorHex)
                showCreateCatDialog = false
            }
        )
    }

    categoryToDelete?.let { cat ->
        AlertDialog(
            onDismissRequest = { categoryToDelete = null },
            title = { Text("«${cat.name}» تۈرىنى ئۆچۈرەمسىز؟") },
            text = {
                Text(
                    "بۇ تۈردىكى بارلىق رەسىملەر ئۆچۈرۈلمەيدۇ، بەلكى بىخەتەر ھالدا «شەخسىي» تۈرىگە يۆتكىلىدۇ.",
                    textAlign = TextAlign.Justify
                )
            },
            confirmButton = {
                Button(onClick = {
                    onDeleteCategory(cat.id)
                    categoryToDelete = null
                }) {
                    Text("ئۆچۈرۈش")
                }
            },
            dismissButton = {
                TextButton(onClick = { categoryToDelete = null }) {
                    Text("بىكار قىلىش")
                }
            }
        )
    }
}

@Composable
private fun VaultImageCard(
    image: VaultImageEntity,
    displayFile: File,
    categoryName: String,
    categoryColor: Color,
    onClick: () -> Unit,
    onEditClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val glass = LocalGlassTokens.current
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = glass.cardBackground,
        border = BorderStroke(1.dp, glass.cardBorder),
        tonalElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("image_card_${image.id}")
            .clickable(onClick = onClick)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.08f)
                    .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
            ) {
                VaultLocalImage(
                    file = displayFile,
                    cacheKey = "thumb_${image.id}_${image.updatedAt}",
                    maxDimension = 420,
                    contentDescription = image.title,
                    modifier = Modifier.fillMaxSize()
                )

                // Subtle bottom gradient for badge readability
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .align(Alignment.BottomCenter)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.45f))
                            )
                        )
                )

                // Category pill at top-start
                Surface(
                    shape = RoundedCornerShape(50),
                    color = categoryColor.copy(alpha = 0.88f),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                ) {
                    Text(
                        text = categoryName,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }

                // Favorite button at top-end (full 48dp touch target)
                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .testTag("favorite_button_${image.id}")
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.35f),
                        modifier = Modifier.size(32.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (image.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                contentDescription = "ياقتۇرۇش",
                                tint = if (image.isFavorite) Color(0xFFFF5A79) else Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = image.title,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = formatFileSize(image.sizeBytes),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onEditClick,
                            modifier = Modifier.testTag("edit_button_${image.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = "رەسىم تەھرىرلەش",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        IconButton(
                            onClick = onDeleteClick,
                            modifier = Modifier.testTag("trash_button_${image.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "ئەخلەت ساندۇقىغا يۆتكەش",
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VaultEmptyState(
    hasAnyImagesInVault: Boolean,
    isSearching: Boolean,
    onImportClick: () -> Unit,
    onClearFilter: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 24.dp,
            contentPadding = 18.dp
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_vault_hero),
                contentDescription = "رەسىم ئامبىرى بوپقالغان ھالەت تەسۋىرى",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
                    .clip(RoundedCornerShape(16.dp))
            )

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = when {
                    isSearching -> "ئىزدەشكە ماس كېلىدىغان رەسىم تېپىلمىدى"
                    hasAnyImagesInVault -> "بۇ تۈردە تېخى رەسىم يوق"
                    else -> "رەسىم ئامبىرىڭىز تېخى بوش"
                },
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = if (isSearching || hasAnyImagesInVault) {
                    "\u2003باشقا تۈرلەرنى كۆرۈپ بېقىڭ ياكى بۇ تۈرگە يېڭى رەسىم قوشۇڭ."
                } else {
                    "\u2003ئۈسكۈنىڭىزدىكى رەسىملەرنى %100 تورسىز، رۇخسەتسىز Photo Picker ئارقىلىق ئەپ ئىچىدىكى شەخسىي ئامبارغا بىخەتەر كىرگۈزۈڭ، تۈرلەڭ ۋە رەڭگىنى تەڭشەڭ."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Justify
            )

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onImportClick,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("empty_import_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AddPhotoAlternate,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("رەسىم قوشۇش")
                }

                AnimatedVisibility(visible = isSearching || hasAnyImagesInVault) {
                    OutlinedButton(onClick = onClearFilter) {
                        Text("ھەممىسىنى كۆرسىتىش")
                    }
                }
            }
        }

        KutadguQuoteCard(wisdom = CulturalWisdoms.quotes[2])
        ZerekFooter()
    }
}

@Composable
private fun CreateCategoryDialog(
    onDismiss: () -> Unit,
    onCreate: (String, Long) -> Unit
) {
    var name by remember { mutableStateOf("") }
    val palette = listOf(
        0xFF0E74D4L, // Azure
        0xFF0097A7L, // Turquoise
        0xFFD97706L, // Etles Gold
        0xFF15803DL, // Jade Green
        0xFF9333EAL, // Amethyst
        0xFFBE123CL  // Etles Crimson
    )
    var selectedColor by remember { mutableLongStateOf(palette.first()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.Folder, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text("يېڭى تۈر قۇرۇش")
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("تۈر ئىسمى") },
                    placeholder = { Text("مەسىلەن: ئائىلە، ساياھەت...") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("new_category_name_input")
                )

                Text(
                    text = "بەلگە رەڭگىنى تاللاڭ:",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    palette.forEach { hex ->
                        Surface(
                            shape = CircleShape,
                            color = Color(hex),
                            border = if (selectedColor == hex) {
                                BorderStroke(3.dp, MaterialTheme.colorScheme.onSurface)
                            } else null,
                            modifier = Modifier
                                .size(38.dp)
                                .clickable { selectedColor = hex }
                        ) {}
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onCreate(name, selectedColor) },
                enabled = name.isNotBlank(),
                modifier = Modifier.testTag("confirm_create_category_button")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("قۇرۇش")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("بىكار قىلىش")
            }
        }
    )
}

fun formatFileSize(bytes: Long): String {
    if (bytes < 1024L) return "$bytes B"
    val kb = bytes / 1024.0
    if (kb < 1024.0) return String.format(java.util.Locale.US, "%.0f KB", kb)
    val mb = kb / 1024.0
    return String.format(java.util.Locale.US, "%.1f MB", mb)
}
