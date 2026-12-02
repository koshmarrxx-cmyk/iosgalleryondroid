package com.example.iosgallery

import android.app.Application
import com.example.iosgallery.data.FavoritesStore
import com.example.iosgallery.data.MediaRepository

/** Простейший DI: зависимости живут в Application и общие для всех ViewModel. */
class GalleryApp : Application() {
    val mediaRepository by lazy { MediaRepository(this) }
    val favoritesStore by lazy { FavoritesStore(this) }
}

val Application.gallery: GalleryApp get() = this as GalleryApp
