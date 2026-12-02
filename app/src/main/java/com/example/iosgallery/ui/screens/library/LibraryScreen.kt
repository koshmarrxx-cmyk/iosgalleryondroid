package com.example.iosgallery.ui.screens.library

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.iosgallery.data.models.PhotoItem
import com.example.iosgallery.ui.components.InlineBarHeight
import com.example.iosgallery.ui.components.InlineTopBar
import com.example.iosgallery.ui.components.IosBackButton
import com.example.iosgallery.ui.components.LargeTitle
import com.example.iosgallery.ui.components.SectionedPhotoGrid
import com.example.iosgallery.ui.components.StickyHeader
import com.example.iosgallery.ui.theme.IosText

@Composable
fun LibraryScreen(
    title: String,
    onPhotoClick: (PhotoItem) -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    gridState: LazyGridState = rememberLazyGridState(),
    vm: LibraryViewModel = viewModel(),
) {
    val entries by vm.entries.collectAsStateWithLifecycle()
    val favorites by vm.favorites.collectAsStateWithLifecycle()
    val columns by vm.columns.collectAsStateWithLifecycle()
    val count by vm.photoCount.collectAsStateWithLifecycle()
    val loading by vm.isLoading.collectAsStateWithLifecycle()

    val thresholdPx = with(LocalDensity.current) { 52.dp.toPx() }
    // 0 — Large Title полностью виден, 1 — свернулся в inline-заголовок
    val progress by remember(thresholdPx) {
        derivedStateOf {
            if (gridState.firstVisibleItemIndex > 0) 1f
            else (gridState.firstVisibleItemScrollOffset / thresholdPx).coerceIn(0f, 1f)
        }
    }
    // Месяц первой видимой строки (индекс 0 в сетке — это Large Title)
    val currentSection by remember(entries) {
        derivedStateOf { entries.getOrNull(gridState.firstVisibleItemIndex - 1)?.section }
    }
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

    Box(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        if (entries.isEmpty()) {
            Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                if (loading) {
                    CircularProgressIndicator()
                } else {
                    Text("Нет фото", style = IosText.Title, color = MaterialTheme.colorScheme.onBackground)
                    Spacer(Modifier.height(4.dp))
                    Text("Снятые фото появятся здесь", style = IosText.Subheadline, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        } else {
            SectionedPhotoGrid(
                entries = entries,
                columns = columns,
                favorites = favorites,
                state = gridState,
                onPhotoClick = onPhotoClick,
                contentPadding = PaddingValues(
                    top = statusTop + InlineBarHeight,
                    bottom = contentPadding.calculateBottomPadding() + 8.dp,
                ),
                header = { LargeTitle(title, progress, subtitle = "$count фото") },
            )
        }

        InlineTopBar(
            title = title,
            progress = progress,
            navigation = onBack?.let { back -> @Composable { IosBackButton(onClick = back) } },
            actions = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ZoomButton(Icons.Filled.Remove, "Уменьшить", enabled = columns < LibraryViewModel.MAX_COLUMNS, onClick = vm::zoomOut)
                    ZoomButton(Icons.Filled.Add, "Увеличить", enabled = columns > LibraryViewModel.MIN_COLUMNS, onClick = vm::zoomIn)
                }
            },
        )

        AnimatedVisibility(
            visible = currentSection != null && progress >= 1f,
            enter = fadeIn(spring(dampingRatio = 0.8f)) + slideInVertically(spring(dampingRatio = 0.8f)) { -it / 2 },
            exit = fadeOut(spring(dampingRatio = 0.8f)) + slideOutVertically(spring(dampingRatio = 0.8f)) { -it / 2 },
            modifier = Modifier.align(Alignment.TopStart).padding(top = statusTop + InlineBarHeight + 6.dp),
        ) {
            StickyHeader(currentSection.orEmpty())
        }
    }
}

@Composable
private fun ZoomButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.size(32.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.9f)),
        colors = IconButtonDefaults.iconButtonColors(contentColor = MaterialTheme.colorScheme.primary),
    ) {
        Icon(icon, contentDescription = description, modifier = Modifier.size(18.dp))
    }
}
