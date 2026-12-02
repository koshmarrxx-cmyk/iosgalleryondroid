package com.example.iosgallery.ui.screens.albums

import android.app.Application
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Photo
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.iosgallery.data.PhotoSource
import com.example.iosgallery.data.models.Album
import com.example.iosgallery.gallery
import com.example.iosgallery.ui.components.InlineBarHeight
import com.example.iosgallery.ui.components.InlineTopBar
import com.example.iosgallery.ui.components.LargeTitle
import com.example.iosgallery.ui.theme.IosText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn

class AlbumsViewModel(app: Application) : AndroidViewModel(app) {
    private val repository = app.gallery.mediaRepository
    private val favoritesStore = app.gallery.favoritesStore

    /** «Избранное» всегда первым, дальше папки MediaStore по убыванию количества фото */
    val albums: StateFlow<List<Album>> = combine(repository.photos, favoritesStore.favorites) { photos, favs ->
        val favPhotos = photos.filter { it.id in favs }
        val folders = photos.groupBy { it.bucket }
            .map { (name, items) -> Album(PhotoSource.album(name), name, items.first(), items.size) }
            .sortedByDescending { it.count }
        listOf(Album(PhotoSource.FAVORITES, "Избранное", favPhotos.firstOrNull(), favPhotos.size)) + folders
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
}

@Composable
fun AlbumsScreen(
    onAlbumClick: (String) -> Unit,
    contentPadding: PaddingValues,
    vm: AlbumsViewModel = viewModel(),
) {
    val albums by vm.albums.collectAsStateWithLifecycle()
    val gridState = rememberLazyGridState()
    val thresholdPx = with(LocalDensity.current) { 52.dp.toPx() }
    val progress by remember(thresholdPx) {
        derivedStateOf {
            if (gridState.firstVisibleItemIndex > 0) 1f
            else (gridState.firstVisibleItemScrollOffset / thresholdPx).coerceIn(0f, 1f)
        }
    }
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            state = gridState,
            contentPadding = PaddingValues(
                start = 16.dp, end = 16.dp,
                top = statusTop + InlineBarHeight,
                bottom = contentPadding.calculateBottomPadding() + 8.dp,
            ),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            item(key = "__title__", span = { GridItemSpan(maxLineSpan) }) {
                LargeTitle("Альбомы", progress)
            }
            items(albums, key = { it.source }) { album ->
                AlbumCard(album, onClick = { onAlbumClick(album.source) })
            }
        }
        InlineTopBar(title = "Альбомы", progress = progress)
    }
}

@Composable
private fun AlbumCard(album: Album, onClick: () -> Unit) {
    val context = LocalContext.current
    val request = remember(album.cover?.id) {
        album.cover?.let { ImageRequest.Builder(context).data(it.uri).size(600).crossfade(true).build() }
    }
    Column(Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center,
        ) {
            if (request != null) {
                AsyncImage(request, contentDescription = album.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            } else {
                Icon(
                    if (album.source == PhotoSource.FAVORITES) Icons.Filled.Favorite else Icons.Filled.Photo,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(40.dp),
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(album.title, style = IosText.Body, color = MaterialTheme.colorScheme.onBackground, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(album.count.toString(), style = IosText.Subheadline, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
