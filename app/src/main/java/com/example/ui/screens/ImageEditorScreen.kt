package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.RotateLeft
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Compare
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.SaveAs
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.VaultImageEntity
import com.example.data.model.ImageAdjustments
import com.example.data.model.ImageFilterPreset
import com.example.ui.components.GlassCard
import com.example.ui.components.VaultLocalImage
import com.example.util.ImageProcessor
import java.io.File
import kotlin.math.roundToInt

@Composable
fun ImageEditorScreen(
    image: VaultImageEntity,
    imageFile: File,
    isBusy: Boolean,
    onClose: () -> Unit,
    onSave: (ImageAdjustments, Boolean) -> Unit
) {
    BackHandler(onBack = onClose)

    var adjustments by remember(image.id) { mutableStateOf(ImageAdjustments()) }
    var compareOriginal by remember { mutableStateOf(false) }
    var selectedTab by remember { mutableIntStateOf(0) }
    var showSaveDialog by remember { mutableStateOf(false) }

    val activeFilter = remember(adjustments, compareOriginal) {
        if (compareOriginal) {
            null
        } else {
            val androidMatrix = ImageProcessor.buildColorMatrix(adjustments)
            ColorFilter.colorMatrix(ColorMatrix(androidMatrix.array))
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("image_editor_screen")
    ) {
        // Top editor bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("editor_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "تەھرىرلەشتىن چىقىش",
                        modifier = Modifier.size(24.dp)
                    )
                }
                Text(
                    text = "رەسىم تەھرىرلىگۈچ",
                    style = MaterialTheme.typography.titleMedium
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                IconButton(
                    onClick = { compareOriginal = !compareOriginal },
                    modifier = Modifier.testTag("editor_compare_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Compare,
                        contentDescription = "ئەسلى بىلەن سېلىشتۇرۇش",
                        tint = if (compareOriginal) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(22.dp)
                    )
                }

                IconButton(
                    onClick = { adjustments = ImageAdjustments() },
                    enabled = !adjustments.isDefault,
                    modifier = Modifier.testTag("editor_reset_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.RestartAlt,
                        contentDescription = "ئەسلىگە قايتۇرۇش",
                        modifier = Modifier.size(22.dp)
                    )
                }

                Button(
                    onClick = { showSaveDialog = true },
                    enabled = !isBusy,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    modifier = Modifier.testTag("editor_save_button")
                ) {
                    Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("ساقلاش")
                }
            }
        }

        // Live preview canvas
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 16.dp, vertical = 6.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
            contentAlignment = Alignment.Center
        ) {
            VaultLocalImage(
                file = imageFile,
                cacheKey = "editor_${image.id}_${image.updatedAt}",
                maxDimension = 1400,
                contentDescription = image.title,
                contentScale = ContentScale.Fit,
                colorFilter = activeFilter,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(10.dp)
                    .graphicsLayer {
                        if (!compareOriginal) {
                            rotationZ = adjustments.rotationDegrees.toFloat()
                            scaleX = if (adjustments.flipHorizontal) -1f else 1f
                            scaleY = if (adjustments.flipVertical) -1f else 1f
                        }
                    }
            )

            if (compareOriginal) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.9f),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 12.dp)
                ) {
                    Text(
                        text = "ئەسلى كۆرۈنۈش",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }
            }
        }

        // Bottom controls panel
        GlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            cornerRadius = 24.dp,
            contentPadding = 12.dp
        ) {
            TabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("سۈزگۈچلەر") },
                    icon = { Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    modifier = Modifier.testTag("editor_tab_presets")
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("رەڭ تەڭشەش") },
                    icon = { Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    modifier = Modifier.testTag("editor_tab_sliders")
                )
                Tab(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    text = { Text("ئايلاندۇرۇش") },
                    icon = { Icon(Icons.AutoMirrored.Rounded.RotateRight, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    modifier = Modifier.testTag("editor_tab_transform")
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            when (selectedTab) {
                0 -> {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(vertical = 8.dp)
                    ) {
                        items(ImageFilterPreset.entries) { preset ->
                            FilterChip(
                                selected = adjustments.preset == preset,
                                onClick = { adjustments = adjustments.copy(preset = preset) },
                                label = { Text(preset.labelUy) },
                                modifier = Modifier.testTag("preset_${preset.name.lowercase()}")
                            )
                        }
                    }
                }

                1 -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(190.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        AdjustmentSliderRow(
                            label = "يورۇقلۇق",
                            valueText = "${adjustments.brightness.roundToInt()}",
                            value = adjustments.brightness,
                            range = -100f..100f,
                            onValueChange = { adjustments = adjustments.copy(brightness = it) },
                            tag = "slider_brightness"
                        )
                        AdjustmentSliderRow(
                            label = "سېلىشتۇرما",
                            valueText = String.format(java.util.Locale.US, "%.2fx", adjustments.contrast),
                            value = adjustments.contrast,
                            range = 0.5f..2.0f,
                            onValueChange = { adjustments = adjustments.copy(contrast = it) },
                            tag = "slider_contrast"
                        )
                        AdjustmentSliderRow(
                            label = "رەڭ تويۇنۇشى",
                            valueText = String.format(java.util.Locale.US, "%.2fx", adjustments.saturation),
                            value = adjustments.saturation,
                            range = 0f..2.0f,
                            onValueChange = { adjustments = adjustments.copy(saturation = it) },
                            tag = "slider_saturation"
                        )
                        AdjustmentSliderRow(
                            label = "ئىللىقلىق",
                            valueText = "${adjustments.warmth.roundToInt()}",
                            value = adjustments.warmth,
                            range = -50f..50f,
                            onValueChange = { adjustments = adjustments.copy(warmth = it) },
                            tag = "slider_warmth"
                        )
                    }
                }

                2 -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                adjustments = adjustments.copy(
                                    rotationDegrees = (adjustments.rotationDegrees - 90 + 360) % 360
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("rotate_left_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.RotateLeft, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("سولغا 90°")
                        }

                        OutlinedButton(
                            onClick = {
                                adjustments = adjustments.copy(
                                    rotationDegrees = (adjustments.rotationDegrees + 90) % 360
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("rotate_right_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.RotateRight, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("ئوڭغا 90°")
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = adjustments.flipHorizontal,
                            onClick = {
                                adjustments = adjustments.copy(flipHorizontal = !adjustments.flipHorizontal)
                            },
                            label = { Text("توغرىسىغا ئاغدۇرۇش") },
                            leadingIcon = { Icon(Icons.Rounded.Flip, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("flip_horizontal_button")
                        )
                        FilterChip(
                            selected = adjustments.flipVertical,
                            onClick = {
                                adjustments = adjustments.copy(flipVertical = !adjustments.flipVertical)
                            },
                            label = { Text("تىك ئاغدۇرۇش") },
                            leadingIcon = { Icon(Icons.Rounded.Flip, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("flip_vertical_button")
                        )
                    }
                }
            }
        }
    }

    if (showSaveDialog) {
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.SaveAs, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("تەھرىرلەنگەن رەسىمنى ساقلاش")
                }
            },
            text = {
                Text("بۇ ئۆزگەرتىشلەرنى يېڭى رەسىم نۇسخىسى قىلىپ ساقلامسىز ياكى ئەسلى رەسىم ئۈستىگە يازامسىز؟")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showSaveDialog = false
                        onSave(adjustments, true)
                    },
                    modifier = Modifier.testTag("save_as_copy_button")
                ) {
                    Text("يېڭى نۇسخا ساقلاش")
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextButton(onClick = { showSaveDialog = false }) {
                        Text("بىكار قىلىش")
                    }
                    OutlinedButton(
                        onClick = {
                            showSaveDialog = false
                            onSave(adjustments, false)
                        },
                        modifier = Modifier.testTag("save_overwrite_button")
                    ) {
                        Text("ئۈستىگە ساقلاش")
                    }
                }
            }
        )
    }
}

@Composable
private fun AdjustmentSliderRow(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    tag: String
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = label, style = MaterialTheme.typography.labelMedium)
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            modifier = Modifier.testTag(tag)
        )
    }
}
