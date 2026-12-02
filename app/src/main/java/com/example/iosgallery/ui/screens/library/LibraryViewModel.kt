package com.example.iosgallery.ui.screens.library

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.example.iosgallery.data.PhotoSource
import com.example.iosgallery.data.buildGridEntries
import com.example.iosgallery.data.models.GridEntry
import com.example.iosgallery.gallery
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

/**
 * ViewModel сетки фото. Используется и для «Библиотеки», и для экрана альбома:
 * источник (все фото / альбом / избранное) приходит аргументом навигации "source".
 */
class LibraryViewModel(app: Application, savedState: SavedStateHandle) : AndroidViewModel(app) {

    private val repository = app.gallery.mediaRepository
    private val favoritesStore = app.gallery.favoritesStore

    val source: String = savedState.get<String>("source") ?: PhotoSource.ALL

    val favorites: StateFlow<Set<Long>> = favoritesStore.favorites
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    private val photos = combine(repository.photos, favoritesStore.favorites) { list, favs ->
        PhotoSource.apply(list, favs, source)
    }.flowOn(Dispatchers.Default)

    // Группировка по месяцам — на фоновом потоке, UI получает готовый список
    val entries: StateFlow<List<GridEntry>> = photos
        .map { buildGridEntries(it) }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val photoCount: StateFlow<Int> = photos.map { it.size }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    val isLoading: StateFlow<Boolean> = repository.isLoading

    private val _columns = MutableStateFlow(3)
    val columns: StateFlow<Int> = _columns.asStateFlow()

    /** Меньше колонок — крупнее миниатюры */
    fun zoomIn() = _columns.update { (it - 1).coerceAtLeast(MIN_COLUMNS) }
    fun zoomOut() = _columns.update { (it + 1).coerceAtMost(MAX_COLUMNS) }

    companion object {
        const val MIN_COLUMNS = 2
        const val MAX_COLUMNS = 4
    }
}
