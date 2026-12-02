package com.example.iosgallery.ui.screens.viewer

import android.app.Application
import android.content.IntentSender
import android.os.Build
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.example.iosgallery.data.PhotoSource
import com.example.iosgallery.data.models.PhotoItem
import com.example.iosgallery.gallery
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class PhotoViewerViewModel(app: Application, savedState: SavedStateHandle) : AndroidViewModel(app) {

    private val repository = app.gallery.mediaRepository
    private val favoritesStore = app.gallery.favoritesStore

    val startId: Long = savedState.get<Long>("photoId") ?: -1L
    private val source: String = savedState.get<String>("source") ?: PhotoSource.ALL

    /** null — данные ещё не готовы; пустой список — фото больше нет (например, удалили последнее). */
    val photos: StateFlow<List<PhotoItem>?> =
        combine(repository.photos, favoritesStore.favorites) { list, favs ->
            PhotoSource.apply(list, favs, source)
        }
            .flowOn(Dispatchers.Default)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val favorites: StateFlow<Set<Long>> = favoritesStore.favorites
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    private var pendingDelete: PhotoItem? = null

    fun toggleFavorite(photo: PhotoItem) {
        viewModelScope.launch { favoritesStore.toggle(photo.id) }
    }

    /** Возвращает IntentSender, если нужно системное подтверждение удаления. */
    suspend fun requestDelete(photo: PhotoItem): IntentSender? {
        pendingDelete = photo
        val sender = runCatching { repository.delete(photo) }.getOrNull()
        if (sender == null) pendingDelete = null
        return sender
    }

    fun onDeleteConfirmed() {
        val photo = pendingDelete ?: return
        pendingDelete = null
        viewModelScope.launch {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                // На Android 11+ система уже удалила файл — убираем его из списка
                repository.remove(setOf(photo.id))
            } else {
                // На Android 10 пользователь лишь выдал доступ — удаляем повторно
                runCatching { repository.delete(photo) }
            }
        }
    }

    fun onDeleteCancelled() {
        pendingDelete = null
    }

    suspend fun readExif(photo: PhotoItem) = repository.readExif(photo)
}
