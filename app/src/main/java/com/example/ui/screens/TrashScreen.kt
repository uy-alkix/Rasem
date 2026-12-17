package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.RestoreFromTrash
import androidx.compose.material.icons.rounded.RestorePage
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.VaultImageEntity
import com.example.data.model.CulturalWisdoms
import com.example.ui.VaultUiState
import com.example.ui.components.GlassCard
import com.example.ui.components.KutadguQuoteCard
import com.example.ui.components.VaultLocalImage
import com.example.ui.components.ZerekFooter
import com.example.ui.theme.LocalGlassTokens
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun TrashScreen(
    state: VaultUiState,
    imageFileProvider: (VaultImageEntity) -> File,
    thumbFileProvider: (VaultImageEntity) -> File,
    onRestore: (String) -> Unit,
    onRestoreAll: () -> Unit,
    onDeleteForever: (String) -> Unit,
    onEmptyTrash: () -> Unit
) {
    var confirmEmptyDialog by remember { mutableStateOf(false) }
    var imageToDeleteForever by remember { mutableStateOf<VaultImageEntity?>(null) }

    val categoryMap = remember(state.categories) {
        state.categories.associateBy { it.category.id }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("trash_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 22.dp,
                contentPadding = 16.dp
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.RestoreFromTrash,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(26.dp)
                    )
                    Column {
                        Text(
                            text = "يۇيۇلغان رەسىملەرنى ئەسلىگە قايتۇرۇش",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "ئەخلەت ساندۇقىدا ${state.trashImages.size} دانە رەسىم بار",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (state.trashImages.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onRestoreAll,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("restore_all_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.RestorePage,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("ھەممىسىنى قايتۇرۇش")
                        }

                        OutlinedButton(
                            onClick = { confirmEmptyDialog = true },
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = MaterialTheme.colorScheme.error
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("empty_trash_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteForever,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("ساندۇقنى تازىلاش")
                        }
                    }
                }
            }
        }

        if (state.trashImages.isEmpty()) {
            item {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 22.dp,
                    contentPadding = 22.dp
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.RestoreFromTrash,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                            modifier = Modifier.size(54.dp)
                        )
                        Text(
                            text = "ئەخلەت ساندۇقى پاكىز",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "\u2003ئامباردىن ئۆچۈرگەن رەسىملىرىڭىز دەرھال يوقاپ كەتمەي، بۇ يەردە بىخەتەر ساقلىنىدۇ. خالىغان ۋاقىتتا بىر كۇنۇپكا بىلەن ئەسلى تۈرىگە قايتۇرالايسىز.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Justify
                        )
                    }
                }
            }
            item {
                KutadguQuoteCard(wisdom = CulturalWisdoms.quotes[3])
            }
        } else {
            items(state.trashImages, key = { it.id }) { image ->
                val catName = categoryMap[image.categoryId]?.category?.name ?: "شەخسىي"
                val thumb = thumbFileProvider(image)
                val displayFile = if (thumb.exists()) thumb else imageFileProvider(image)
                val deletedDate = image.deletedAt?.let {
                    SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date(it))
                } ?: ""

                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = LocalGlassTokens.current.cardBackground,
                    border = BorderStroke(1.dp, LocalGlassTokens.current.cardBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("trash_item_${image.id}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        VaultLocalImage(
                            file = displayFile,
                            cacheKey = "thumb_${image.id}_${image.updatedAt}",
                            maxDimension = 300,
                            contentDescription = image.title,
                            modifier = Modifier
                                .size(82.dp)
                                .clip(RoundedCornerShape(14.dp))
                        )

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = image.title,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "تۈرى: $catName • ${formatFileSize(image.sizeBytes)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (deletedDate.isNotEmpty()) {
                                Text(
                                    text = "ئۆچۈرۈلگەن ۋاقتى: $deletedDate",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Spacer(modifier = Modifier.height(4.dp))

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { onRestore(image.id) },
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    modifier = Modifier.testTag("restore_button_${image.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.RestoreFromTrash,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("قايتۇرۇش", style = MaterialTheme.typography.labelMedium)
                                }

                                OutlinedButton(
                                    onClick = { imageToDeleteForever = image },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        contentColor = MaterialTheme.colorScheme.error
                                    ),
                                    modifier = Modifier.testTag("delete_forever_button_${image.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteForever,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("مەڭگۈلۈك", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            ZerekFooter()
        }
    }

    if (confirmEmptyDialog) {
        AlertDialog(
            onDismissRequest = { confirmEmptyDialog = false },
            title = { Text("ئەخلەت ساندۇقىنى پاكىز تازىلامسىز؟") },
            text = {
                Text(
                    "بۇ مەشغۇلات ئەخلەت ساندۇقىدىكى بارلىق رەسىملەرنى ئۈسكۈنىدىن مەڭگۈلۈك ئۆچۈرىدۇ ۋە قايتا ئەسلىگە كەلتۈرگىلى بولمايدۇ.",
                    textAlign = TextAlign.Justify
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onEmptyTrash()
                        confirmEmptyDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.testTag("confirm_empty_trash_button")
                ) {
                    Text("مەڭگۈلۈك ئۆچۈرۈش")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmEmptyDialog = false }) {
                    Text("بىكار قىلىش")
                }
            }
        )
    }

    imageToDeleteForever?.let { img ->
        AlertDialog(
            onDismissRequest = { imageToDeleteForever = null },
            title = { Text("«${img.title}» نى مەڭگۈلۈك ئۆچۈرەمسىز؟") },
            text = { Text("بۇ رەسىم ئۈسكۈنىدىن پۈتۈنلەي ئۆچۈرۈلىدۇ، قايتا ئەسلىگە كەلتۈرگىلى بولمايدۇ.") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteForever(img.id)
                        imageToDeleteForever = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("ئۆچۈرۈش")
                }
            },
            dismissButton = {
                TextButton(onClick = { imageToDeleteForever = null }) {
                    Text("بىكار قىلىش")
                }
            }
        )
    }
}
