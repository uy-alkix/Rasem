package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BrokenImage
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.model.KutadguWisdom
import com.example.ui.theme.LocalGlassTokens
import com.example.ui.theme.UyghurSerifFamily
import com.example.util.ImageProcessor
import com.example.util.LocalBitmapCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.cos
import kotlin.math.sin

/**
 * ئۇيغۇر ئەنئەنىۋى 8 بۇرجەكلىك گىرىھ يۇلتۇزى ۋە ئەتلەس دولقۇنى نەقىش ئارقا كۆرۈنۈشى.
 */
@Composable
fun UyghurGeometricBackdrop(
    modifier: Modifier = Modifier,
    accentAlpha: Float = 1f
) {
    val glass = LocalGlassTokens.current
    val primary = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f * accentAlpha)
    val secondary = MaterialTheme.colorScheme.secondary.copy(alpha = 0.06f * accentAlpha)
    val gold = glass.goldAccent.copy(alpha = 0.07f * accentAlpha)

    Box(
        modifier = modifier
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.16f),
                        MaterialTheme.colorScheme.background
                    )
                )
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Draw two subtle 8-pointed Uyghur Girih stars
            drawEightPointStar(
                center = Offset(w * 0.14f, h * 0.12f),
                outerRadius = w * 0.22f,
                innerRadius = w * 0.10f,
                color = primary
            )
            drawEightPointStar(
                center = Offset(w * 0.88f, h * 0.34f),
                outerRadius = w * 0.18f,
                innerRadius = w * 0.085f,
                color = gold
            )
            drawEightPointStar(
                center = Offset(w * 0.22f, h * 0.86f),
                outerRadius = w * 0.16f,
                innerRadius = w * 0.075f,
                color = secondary
            )
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawEightPointStar(
    center: Offset,
    outerRadius: Float,
    innerRadius: Float,
    color: Color
) {
    val path = Path()
    val points = 16
    for (i in 0 until points) {
        val angle = (i * Math.PI / 8.0) - Math.PI / 2.0
        val r = if (i % 2 == 0) outerRadius else innerRadius
        val x = center.x + (r * cos(angle)).toFloat()
        val y = center.y + (r * sin(angle)).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawPath(path = path, color = color, style = Stroke(width = 2.2f))

    val innerCirclePath = Path()
    for (i in 0 until 8) {
        val angle = (i * Math.PI / 4.0)
        val x = center.x + (innerRadius * 0.72f * cos(angle)).toFloat()
        val y = center.y + (innerRadius * 0.72f * sin(angle)).toFloat()
        if (i == 0) innerCirclePath.moveTo(x, y) else innerCirclePath.lineTo(x, y)
    }
    innerCirclePath.close()
    drawPath(path = innerCirclePath, color = color, style = Stroke(width = 1.4f))
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 20.dp,
    contentPadding: Dp = 16.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val glass = LocalGlassTokens.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(cornerRadius),
        color = glass.cardBackground,
        border = BorderStroke(1.dp, glass.cardBorder),
        tonalElevation = 2.dp
    ) {
        Column(
            modifier = Modifier.padding(contentPadding),
            content = content
        )
    }
}

/**
 * تورسىز يەرلىك رەسىم يۈكلىگۈچ: LocalBitmapCache ۋە Dispatchers.IO بىلەن ئىشلەيدۇ.
 */
@Composable
fun VaultLocalImage(
    file: File,
    cacheKey: String,
    maxDimension: Int,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    colorFilter: ColorFilter? = null
) {
    var bitmap by remember(cacheKey, file.lastModified()) {
        mutableStateOf(LocalBitmapCache.get(cacheKey))
    }
    var loadFailed by remember(cacheKey, file.lastModified()) { mutableStateOf(false) }

    LaunchedEffect(cacheKey, file.absolutePath, file.lastModified()) {
        val cached = LocalBitmapCache.get(cacheKey)
        if (cached != null && !cached.isRecycled) {
            bitmap = cached
            loadFailed = false
            return@LaunchedEffect
        }
        val decoded: Bitmap? = withContext(Dispatchers.IO) {
            ImageProcessor.decodeSampledBitmap(file, maxDimension)?.also { bmp ->
                LocalBitmapCache.put(cacheKey, bmp)
            }
        }
        if (decoded != null) {
            bitmap = decoded
            loadFailed = false
        } else {
            loadFailed = true
        }
    }

    val currentBmp = bitmap
    if (currentBmp != null && !currentBmp.isRecycled) {
        Image(
            bitmap = currentBmp.asImageBitmap(),
            contentDescription = contentDescription,
            modifier = modifier,
            contentScale = contentScale,
            colorFilter = colorFilter
        )
    } else if (loadFailed) {
        Box(
            modifier = modifier.background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.BrokenImage,
                contentDescription = contentDescription,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(32.dp)
            )
        }
    } else {
        Box(
            modifier = modifier.background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
        )
    }
}

@Composable
fun KutadguQuoteCard(
    wisdom: KutadguWisdom,
    modifier: Modifier = Modifier
) {
    val glass = LocalGlassTokens.current
    GlassCard(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = 18.dp,
        contentPadding = 14.dp
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = null,
                tint = glass.goldAccent,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = wisdom.source,
                style = MaterialTheme.typography.labelMedium,
                color = glass.goldAccent
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "\u2003«${wisdom.quote}»",
            style = MaterialTheme.typography.bodyMedium.copy(
                fontFamily = UyghurSerifFamily
            ),
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Justify
        )
    }
}

@Composable
fun ZerekFooter(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp, horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "زېرەك يۇمشاق دېتاللىرى • رەسىم ئامبىرى v1.0.0",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Text(
            text = "شەرقىي تۈركىستان ئۈچۈن پاكىز، %100 تورسىز قورال",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
            textAlign = TextAlign.Center
        )
    }
}
