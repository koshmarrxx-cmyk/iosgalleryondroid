package com.example.iosgallery.ui.screens.search

import android.app.Application
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.iosgallery.data.PhotoSource
import com.example.iosgallery.data.models.PhotoItem
import com.example.iosgallery.gallery
import com.example.iosgallery.ui.components.LargeTitle
import com.example.iosgallery.ui.components.PhotoThumbnail
import com.example.iosgallery.ui.theme.IosText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

data class Suggestion(val text: String, val isAlbum: Boolean)

@OptIn(FlowPreview::class)
class SearchViewModel(app: Application) : AndroidViewModel(app) {
    private val repository = app.gallery.mediaRepository

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    // debounce — не пересчитываем поиск на каждый символ
    val results: StateFlow<List<PhotoItem>> = combine(repository.photos, _query.debounce(250)) { photos, q ->
        PhotoSource.search(photos, q)
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Подсказки: самые большие альбомы и последние месяцы */
    val suggestions: StateFlow<List<Suggestion>> = repository.photos.map { photos ->
        val albums = photos.groupingBy { it.bucket }.eachCount().entries
            .sortedByDescending { it.value }.take(6).map { Suggestion(it.key, true) }
        val months = photos.map { it.sectionTitle }.distinct().take(6).map { Suggestion(it, false) }
        albums + months
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun setQuery(value: String) {
        _query.value = value
    }
}

@Composable
fun SearchScreen(
    onPhotoClick: (PhotoItem, String) -> Unit,
    contentPadding: PaddingValues,
    vm: SearchViewModel = viewModel(),
) {
    val query by vm.query.collectAsStateWithLifecycle()
    val results by vm.results.collectAsStateWithLifecycle()
    val suggestions by vm.suggestions.collectAsStateWithLifecycle()
    val bottom = contentPadding.calculateBottomPadding() + 8.dp

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).statusBarsPadding()) {
        Spacer(Modifier.height(8.dp))
        LargeTitle("Поиск", progress = 0f)
        SearchField(query, vm::setQuery, Modifier.padding(horizontal = 16.dp))
        Spacer(Modifier.height(12.dp))

        when {
            query.isBlank() -> LazyColumn(contentPadding = PaddingValues(bottom = bottom)) {
                item {
                    Text(
                        "Предложения", style = IosText.Title, color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    )
                }
                items(suggestions, key = { (if (it.isAlbum) "a_" else "m_") + it.text }) { s ->
                    SuggestionRow(
                        icon = if (s.isAlbum) Icons.Outlined.Folder else Icons.Outlined.CalendarMonth,
                        text = s.text,
                        onClick = { vm.setQuery(s.text) },
                    )
                }
            }
            results.isEmpty() -> Box(Modifier.fillMaxWidth().padding(top = 48.dp), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Нет результатов", style = IosText.Title, color = MaterialTheme.colorScheme.onBackground)
                    Text("Попробуйте другой запрос", style = IosText.Subheadline, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            else -> BoxWithConstraints(Modifier.fillMaxSize()) {
                val density = LocalDensity.current
                val cellPx = remember(maxWidth) { with(density) { (maxWidth / 3).roundToPx() } }
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    contentPadding = PaddingValues(bottom = bottom),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    items(results, key = { it.id }) { photo ->
                        PhotoThumbnail(photo, cellPx, isFavorite = false, onClick = { onPhotoClick(photo, query) })
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchField(value: String, onChange: (String) -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier
            .fillMaxWidth()
            .height(38.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(colors.surfaceVariant)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Filled.Search, contentDescription = null, tint = colors.onSurfaceVariant, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(6.dp))
        Box(Modifier.weight(1f)) {
            if (value.isEmpty()) {
                Text("Фото, альбомы, месяцы", style = IosText.Body, color = colors.onSurfaceVariant)
            }
            BasicTextField(
                value = value,
                onValueChange = onChange,
                singleLine = true,
                textStyle = IosText.Body.copy(color = colors.onSurface),
                cursorBrush = SolidColor(colors.primary),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (value.isNotEmpty()) {
            Icon(
                Icons.Filled.Cancel, contentDescription = "Очистить", tint = colors.onSurfaceVariant,
                modifier = Modifier.size(18.dp).clip(RoundedCornerShape(50)).clickable { onChange("") },
            )
        }
    }
}

@Composable
private fun SuggestionRow(icon: ImageVector, text: String, onClick: () -> Unit) {
    Column(Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Row(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(14.dp))
            Text(text, style = IosText.Body, color = MaterialTheme.colorScheme.onBackground)
        }
        HorizontalDivider(Modifier.padding(start = 52.dp), thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
    }
}
