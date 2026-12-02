package com.example.iosgallery.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

// DataStore должен быть единственным на процесс — поэтому делегат на уровне файла
private val Context.favoritesDataStore: DataStore<Preferences> by preferencesDataStore(name = "favorites")

class FavoritesStore(private val context: Context) {

    private val key = stringSetPreferencesKey("favorite_ids")

    val favorites: Flow<Set<Long>> = context.favoritesDataStore.data.map { prefs ->
        prefs[key].orEmpty().mapNotNull { it.toLongOrNull() }.toSet()
    }

    suspend fun toggle(id: Long) {
        context.favoritesDataStore.edit { prefs ->
            val current = prefs[key].orEmpty()
            val value = id.toString()
            prefs[key] = if (value in current) current - value else current + value
        }
    }
}
