package com.example.iosgallery.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.iosgallery.data.models.GridEntry
import com.example.iosgallery.data.models.PhotoItem

/**
 * Сетка фото с заголовками месяцев. Первый элемент — произвольный header (Large Title).
 * При смене числа колонок элементы плавно «переезжают» за счёт animateItem со spring.
 */
@Composable
fun SectionedPhotoGrid(
    entries: List<GridEntry>,
    columns: Int,
    favorites: Set<Long>,
    state: LazyGridState,
    onPhotoClick: (PhotoItem) -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
    header: @Composable () -> Unit,
) {
    val density = LocalDensity.current
    BoxWithConstraints(modifier) {
        // Размер миниатюры в пикселях: Coil декодирует уменьшенную копию, а не оригинал
        val cellPx = remember(maxWidth, columns) { with(density) { (maxWidth / columns).roundToPx() } }
        LazyVerticalGrid(
            columns = GridCells.Fixed(columns),
            state = state,
            contentPadding = contentPadding,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            item(key = "__header__", span = { GridItemSpan(maxLineSpan) }, contentType = "title") { header() }
            items(
                items = entries,
                key = { it.key },
                span = { entry -> if (entry is GridEntry.Header) GridItemSpan(maxLineSpan) else GridItemSpan(1) },
                contentType = { if (it is GridEntry.Header) 0 else 1 },
            ) { entry ->
                val anim = Modifier.animateItem(
                    fadeInSpec = null,
                    fadeOutSpec = null,
                    placementSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow),
                )
                when (entry) {
                    is GridEntry.Header -> SectionHeader(entry.section, anim)
                    is GridEntry.Photo -> PhotoThumbnail(
                        photo = entry.photo,
                        sizePx = cellPx,
                        isFavorite = entry.photo.id in favorites,
                        onClick = { onPhotoClick(entry.photo) },
                        modifier = anim,
                    )
                }
            }
        }
    }
}

@Composable
fun PhotoThumbnail(
    photo: PhotoItem,
    sizePx: Int,
    isFavorite: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    // ImageRequest пересоздаём только при смене фото/размера
    val request = remember(photo.id, sizePx) {
        ImageRequest.Builder(context)
            .data(photo.uri)
            .size(sizePx.coerceAtLeast(1))
            .crossfade(150)
            .build()
    }
    Box(
        modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(2.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .clickable(onClick = onClick)
    ) {
        AsyncImage(
            model = request,
            contentDescription = photo.name,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        if (isFavorite) {
            Icon(
                Icons.Filled.Favorite, contentDescription = null, tint = Color.White,
                modifier = Modifier.align(Alignment.BottomStart).padding(4.dp).size(14.dp),
            )
        }
    }
}
