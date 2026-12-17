package com.bearbones.kumalift.core.media

import android.content.Context
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil.ImageLoader
import coil.compose.AsyncImage
import coil.compose.SubcomposeAsyncImage
import coil.decode.GifDecoder
import coil.decode.ImageDecoderDecoder
import coil.request.ImageRequest
import com.bearbones.kumalift.core.designsystem.LocalKumaColors
import java.io.File

private val customMediaLoaderLock = Any()
@Volatile
private var cachedCustomMediaLoader: ImageLoader? = null

internal fun getCustomExerciseMediaImageLoader(context: Context): ImageLoader {
    cachedCustomMediaLoader?.let { return it }
    return synchronized(customMediaLoaderLock) {
        cachedCustomMediaLoader ?: ImageLoader.Builder(context.applicationContext ?: context)
            .components {
                if (Build.VERSION.SDK_INT >= 28) {
                    add(ImageDecoderDecoder.Factory())
                } else {
                    add(GifDecoder.Factory())
                }
            }
            .crossfade(false)
            .build()
            .also { cachedCustomMediaLoader = it }
    }
}

internal fun resolveLocalMediaFile(assetPath: String?): File? {
    val raw = assetPath?.trim()?.takeIf { it.isNotBlank() } ?: return null
    if (CustomExerciseMediaValidator.isBuiltInAssetPath(raw)) return null
    val cleanPath = raw.removePrefix("file://")
    val file = File(cleanPath)
    return if (file.isAbsolute && file.isFile && file.length() > 0L) file else null
}

@Composable
actual fun ExerciseThumbnailMedia(
    assetPath: String?,
    contentDescription: String?,
    modifier: Modifier
) {
    if (assetPath.isNullOrBlank()) {
        ThumbnailFallback(modifier)
        return
    }

    val context = LocalContext.current
    val placeholderColor = LocalKumaColors.current.mediaPlaceholder
    val localFile = remember(assetPath) { resolveLocalMediaFile(assetPath) }

    if (localFile != null) {
        val imageLoader = remember(context) { getCustomExerciseMediaImageLoader(context) }
        val localRequest = remember(localFile.absolutePath, localFile.lastModified()) {
            ImageRequest.Builder(context)
                .data(localFile)
                .crossfade(false)
                .build()
        }
        AsyncImage(
            model = localRequest,
            imageLoader = imageLoader,
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = modifier,
            placeholder = remember(placeholderColor) { ColorPainter(placeholderColor) },
            error = remember(placeholderColor) { ColorPainter(placeholderColor) }
        )
        return
    }

    if (!CustomExerciseMediaValidator.isBuiltInAssetPath(assetPath)) {
        ThumbnailFallback(modifier)
        return
    }

    val normalizedPath = assetPath.removePrefix("/")
    val assetUri = "file:///android_asset/$normalizedPath"

    // Native 180x180 resolution with hardware bitmaps; allowHardware(true) renders via GPU hardware buffers without UI-thread texture upload stalls
    val imageRequest = remember(assetUri) {
        ImageRequest.Builder(context)
            .data(assetUri)
            .allowHardware(true)
            .memoryCacheKey(assetUri)
            .crossfade(false)
            .build()
    }

    AsyncImage(
        model = imageRequest,
        contentDescription = contentDescription,
        contentScale = ContentScale.Crop,
        modifier = modifier,
        placeholder = remember { ColorPainter(Color.White) },
        error = remember(placeholderColor) { ColorPainter(placeholderColor) }
    )
}

@Composable
actual fun ExerciseGifMedia(
    assetPath: String?,
    contentDescription: String?,
    modifier: Modifier
) {
    ControllableGifPlayer(
        assetPath = assetPath,
        contentDescription = contentDescription,
        isPlaying = true,
        modifier = modifier
    )
}

@Composable
internal fun ThumbnailFallback(modifier: Modifier = Modifier) {
    val colors = LocalKumaColors.current
    Box(
        modifier = modifier.background(colors.mediaPlaceholder),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Default.FitnessCenter,
            contentDescription = null,
            tint = colors.mediaPlaceholderIcon,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
internal fun GifFallback(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.background(LocalKumaColors.current.mediaPlaceholder),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Default.FitnessCenter,
            contentDescription = null,
            tint = LocalKumaColors.current.mediaPlaceholderIcon,
            modifier = Modifier.size(48.dp)
        )
    }
}
