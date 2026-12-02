package com.example.iosgallery.data.models

import android.net.Uri
import androidx.compose.runtime.Immutable

@Immutable
data class PhotoItem(
    val id: Long,
    val uri: Uri,
    val name: String,
    /** Дата съёмки в миллисекундах (или дата добавления, если EXIF-даты нет) */
    val dateTaken: Long,
    val size: Long,
    val width: Int,
    val height: Int,
    val bucket: String,
    val path: String,
    val mimeType: String,
    /** Ключ секции: год * 100 + месяц — для группировки по месяцам */
    val sectionKey: Int,
    /** Готовый заголовок секции, например «Сентябрь 2025» */
    val sectionTitle: String,
)

@Immutable
data class Album(
    /** Источник фото (см. PhotoSource), используется в навигации */
    val source: String,
    val title: String,
    val cover: PhotoItem?,
    val count: Int,
)

/** Элемент сетки библиотеки: заголовок месяца или фото */
@Immutable
sealed interface GridEntry {
    val key: String
    val section: String

    data class Header(override val key: String, override val section: String) : GridEntry

    data class Photo(val photo: PhotoItem, override val section: String) : GridEntry {
        override val key: String get() = "p_${photo.id}"
    }
}
