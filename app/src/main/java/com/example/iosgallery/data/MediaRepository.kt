package com.example.iosgallery.data

import android.app.RecoverableSecurityException
import android.content.ContentUris
import android.content.Context
import android.content.IntentSender
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.exifinterface.media.ExifInterface
import com.example.iosgallery.data.models.GridEntry
import com.example.iosgallery.data.models.PhotoItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Единый источник фото для всего приложения. Список хранится в StateFlow,
 * поэтому библиотека, альбомы и просмотрщик всегда видят одни и те же данные.
 */
class MediaRepository(private val context: Context) {

    private val _photos = MutableStateFlow<List<PhotoItem>>(emptyList())
    val photos: StateFlow<List<PhotoItem>> = _photos.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val mutex = Mutex()

    private val collection: Uri =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        }

    /** Перечитывает MediaStore. Mutex не даёт запустить два сканирования одновременно. */
    suspend fun refresh(chunkSize: Int = 300) = mutex.withLock {
        _isLoading.value = true
        try {
            withContext(Dispatchers.IO) { queryInChunks(chunkSize) }
        } finally {
            _isLoading.value = false
        }
    }

    @Suppress("DEPRECATION") // MediaColumns.DATA нужен только для показа пути в инфо-панели
    private fun queryInChunks(chunkSize: Int) {
        val projection = arrayOf(
            MediaStore.Images.Media._ID,
            MediaStore.Images.Media.DISPLAY_NAME,
            MediaStore.Images.Media.DATE_TAKEN,
            MediaStore.Images.Media.DATE_ADDED,
            MediaStore.Images.Media.SIZE,
            MediaStore.Images.Media.WIDTH,
            MediaStore.Images.Media.HEIGHT,
            MediaStore.Images.Media.BUCKET_DISPLAY_NAME,
            MediaStore.Images.Media.DATA,
            MediaStore.Images.Media.MIME_TYPE,
        )
        val sortOrder = "${MediaStore.Images.Media.DATE_ADDED} DESC"
        // Чанки отдаём в UI только при первой загрузке: при повторном обновлении
        // список не должен «схлопываться» до 300 элементов.
        val firstLoad = _photos.value.isEmpty()
        val result = ArrayList<PhotoItem>()
        val titleCache = HashMap<Int, String>()
        val calendar = Calendar.getInstance()
        val monthFormat = SimpleDateFormat("LLLL yyyy", Locale.getDefault())

        context.contentResolver.query(collection, projection, null, null, sortOrder)?.use { c ->
            val idCol = c.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
            val nameCol = c.getColumnIndexOrThrow(MediaStore.Images.Media.DISPLAY_NAME)
            val takenCol = c.getColumnIndexOrThrow(MediaStore.Images.Media.DATE_TAKEN)
            val addedCol = c.getColumnIndexOrThrow(MediaStore.Images.Media.DATE_ADDED)
            val sizeCol = c.getColumnIndexOrThrow(MediaStore.Images.Media.SIZE)
            val wCol = c.getColumnIndexOrThrow(MediaStore.Images.Media.WIDTH)
            val hCol = c.getColumnIndexOrThrow(MediaStore.Images.Media.HEIGHT)
            val bucketCol = c.getColumnIndexOrThrow(MediaStore.Images.Media.BUCKET_DISPLAY_NAME)
            val dataCol = c.getColumnIndexOrThrow(MediaStore.Images.Media.DATA)
            val mimeCol = c.getColumnIndexOrThrow(MediaStore.Images.Media.MIME_TYPE)

            while (c.moveToNext()) {
                val id = c.getLong(idCol)
                val taken = c.getLong(takenCol)
                val date = if (taken > 0) taken else c.getLong(addedCol) * 1000L
                calendar.timeInMillis = date
                val key = calendar.get(Calendar.YEAR) * 100 + calendar.get(Calendar.MONTH)
                // Форматирование даты дорогое — кэшируем заголовок на каждый месяц
                val title = titleCache.getOrPut(key) {
                    monthFormat.format(calendar.time).replaceFirstChar { it.titlecase(Locale.getDefault()) }
                }
                result += PhotoItem(
                    id = id,
                    uri = ContentUris.withAppendedId(collection, id),
                    name = c.getString(nameCol) ?: "",
                    dateTaken = date,
                    size = c.getLong(sizeCol),
                    width = c.getInt(wCol),
                    height = c.getInt(hCol),
                    bucket = c.getString(bucketCol) ?: "Без названия",
                    path = c.getString(dataCol) ?: "",
                    mimeType = c.getString(mimeCol) ?: "image/*",
                    sectionKey = key,
                    sectionTitle = title,
                )
                if (firstLoad && result.size % chunkSize == 0) {
                    _photos.value = result.sortedByDescending { it.dateTaken }
                }
            }
        }
        // Сортируем по дате съёмки, чтобы секции месяцев шли строго по порядку
        _photos.value = result.sortedByDescending { it.dateTaken }
    }

    fun remove(ids: Set<Long>) {
        _photos.update { list -> list.filterNot { it.id in ids } }
    }

    /**
     * Удаление фото. На Android 11+ система сама показывает диалог подтверждения,
     * поэтому возвращаем IntentSender. На Android 10 возможен RecoverableSecurityException.
     * Возвращает null, если файл уже удалён.
     */
    suspend fun delete(photo: PhotoItem): IntentSender? = withContext(Dispatchers.IO) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            return@withContext MediaStore.createDeleteRequest(
                context.contentResolver, listOf(photo.uri)
            ).intentSender
        }
        try {
            context.contentResolver.delete(photo.uri, null, null)
            remove(setOf(photo.id))
            null
        } catch (e: SecurityException) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && e is RecoverableSecurityException) {
                e.userAction.actionIntent.intentSender
            } else {
                throw e
            }
        }
    }

    /** Читает основные EXIF-поля. Ошибки чтения не критичны — просто пустой список. */
    suspend fun readExif(photo: PhotoItem): List<Pair<String, String>> = withContext(Dispatchers.IO) {
        runCatching {
            context.contentResolver.openInputStream(photo.uri)?.use { stream ->
                val exif = ExifInterface(stream)
                buildList {
                    exif.getAttribute(ExifInterface.TAG_MAKE)?.let { add("Производитель" to it.trim()) }
                    exif.getAttribute(ExifInterface.TAG_MODEL)?.let { add("Модель" to it.trim()) }
                    exif.getAttribute(ExifInterface.TAG_LENS_MODEL)?.let { add("Объектив" to it.trim()) }
                    val focal = exif.getAttributeDouble(ExifInterface.TAG_FOCAL_LENGTH, 0.0)
                    if (focal > 0) add("Фокусное расстояние" to "${focal.roundToInt()} мм")
                    val fNumber = exif.getAttributeDouble(ExifInterface.TAG_F_NUMBER, 0.0)
                    if (fNumber > 0) add("Диафрагма" to "ƒ/$fNumber")
                    val exposure = exif.getAttributeDouble(ExifInterface.TAG_EXPOSURE_TIME, 0.0)
                    if (exposure > 0) {
                        val text = if (exposure < 1) "1/${(1 / exposure).roundToInt()} с" else "$exposure с"
                        add("Выдержка" to text)
                    }
                    exif.getAttribute(ExifInterface.TAG_PHOTOGRAPHIC_SENSITIVITY)?.let { add("ISO" to it) }
                }
            } ?: emptyList()
        }.getOrDefault(emptyList())
    }
}

/** Описание «источника» фото строкой — удобно передавать через аргументы навигации. */
object PhotoSource {
    const val ALL = "all"
    const val FAVORITES = "fav"
    private const val ALBUM_PREFIX = "album:"
    private const val QUERY_PREFIX = "q:"

    fun album(name: String) = ALBUM_PREFIX + name
    fun query(text: String) = QUERY_PREFIX + text

    fun apply(list: List<PhotoItem>, favorites: Set<Long>, source: String): List<PhotoItem> = when {
        source == FAVORITES -> list.filter { it.id in favorites }
        source.startsWith(ALBUM_PREFIX) -> {
            val name = source.removePrefix(ALBUM_PREFIX)
            list.filter { it.bucket == name }
        }
        source.startsWith(QUERY_PREFIX) -> search(list, source.removePrefix(QUERY_PREFIX))
        else -> list
    }

    fun search(list: List<PhotoItem>, query: String): List<PhotoItem> {
        val q = query.trim()
        if (q.isEmpty()) return emptyList()
        return list.filter {
            it.name.contains(q, ignoreCase = true) ||
                it.bucket.contains(q, ignoreCase = true) ||
                it.sectionTitle.contains(q, ignoreCase = true)
        }
    }

    fun title(source: String): String = when {
        source == FAVORITES -> "Избранное"
        source.startsWith(ALBUM_PREFIX) -> source.removePrefix(ALBUM_PREFIX)
        source.startsWith(QUERY_PREFIX) -> "«${source.removePrefix(QUERY_PREFIX)}»"
        else -> "Библиотека"
    }
}

/** Превращает плоский список фото в список «заголовок месяца + фото». */
fun buildGridEntries(photos: List<PhotoItem>): List<GridEntry> {
    val out = ArrayList<GridEntry>(photos.size + 32)
    var lastKey = Int.MIN_VALUE
    for (p in photos) {
        if (p.sectionKey != lastKey) {
            out += GridEntry.Header("h_${p.sectionKey}", p.sectionTitle)
            lastKey = p.sectionKey
        }
        out += GridEntry.Photo(p, p.sectionTitle)
    }
    return out
}
