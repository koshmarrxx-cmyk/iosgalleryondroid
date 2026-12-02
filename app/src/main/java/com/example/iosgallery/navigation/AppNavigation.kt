package com.example.iosgallery.navigation

import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.iosgallery.GalleryApp
import com.example.iosgallery.data.PhotoSource
import com.example.iosgallery.data.models.PhotoItem
import com.example.iosgallery.ui.components.FloatingTabBar
import com.example.iosgallery.ui.components.GalleryTab
import com.example.iosgallery.ui.screens.albums.AlbumsScreen
import com.example.iosgallery.ui.screens.library.LibraryScreen
import com.example.iosgallery.ui.screens.search.SearchScreen
import com.example.iosgallery.ui.screens.viewer.PhotoViewerScreen
import kotlinx.coroutines.launch

object Routes {
    const val MAIN = "main"
    const val ALBUM = "album/{source}"
    const val VIEWER = "viewer/{photoId}?source={source}"

    fun album(source: String) = "album/${Uri.encode(source)}"
    fun viewer(photoId: Long, source: String) = "viewer/$photoId?source=${Uri.encode(source)}"
}

@Composable
fun AppNavigation() {
    val navController = rememberNavController()
    val app = LocalContext.current.applicationContext as GalleryApp
    val scope = rememberCoroutineScope()

    // Перечитываем медиатеку при каждом возвращении в приложение (новые снимки и т.п.)
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        scope.launch { app.mediaRepository.refresh() }
    }

    val slideSpec = spring<androidx.compose.ui.unit.IntOffset>(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow)

    NavHost(
        navController = navController,
        startDestination = Routes.MAIN,
        enterTransition = { slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.Start, slideSpec) },
        exitTransition = { slideOutOfContainer(AnimatedContentTransitionScope.SlideDirection.Start, slideSpec) { it / 4 } },
        popEnterTransition = { slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.End, slideSpec) { it / 4 } },
        popExitTransition = { slideOutOfContainer(AnimatedContentTransitionScope.SlideDirection.End, slideSpec) },
    ) {
        composable(Routes.MAIN) {
            MainTabs(
                onOpenPhoto = { photo, source -> navController.navigate(Routes.viewer(photo.id, source)) },
                onOpenAlbum = { source -> navController.navigate(Routes.album(source)) },
            )
        }
        composable(
            Routes.ALBUM,
            arguments = listOf(navArgument("source") { type = NavType.StringType }),
        ) { entry ->
            val source = entry.arguments?.getString("source") ?: PhotoSource.ALL
            LibraryScreen(
                title = PhotoSource.title(source),
                onPhotoClick = { navController.navigate(Routes.viewer(it.id, source)) },
                contentPadding = WindowInsets.navigationBars.asPaddingValues(),
                onBack = { navController.popBackStack() },
            )
        }
        composable(
            Routes.VIEWER,
            arguments = listOf(
                navArgument("photoId") { type = NavType.LongType },
                navArgument("source") { type = NavType.StringType; defaultValue = PhotoSource.ALL },
            ),
            // Просмотрщик открывается «из миниатюры»: лёгкий зум + fade на пружине
            enterTransition = { fadeIn(spring(dampingRatio = 0.8f)) + scaleIn(spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow), initialScale = 0.9f) },
            exitTransition = { fadeOut(spring(dampingRatio = 0.8f)) },
            popEnterTransition = { fadeIn(spring(dampingRatio = 0.8f)) },
            popExitTransition = { fadeOut(spring(dampingRatio = 0.8f)) + scaleOut(spring(dampingRatio = 0.8f), targetScale = 0.9f) },
        ) {
            PhotoViewerScreen(onBack = { navController.popBackStack() })
        }
    }
}

@Composable
private fun MainTabs(
    onOpenPhoto: (PhotoItem, String) -> Unit,
    onOpenAlbum: (String) -> Unit,
) {
    var tab by rememberSaveable { mutableStateOf(GalleryTab.LIBRARY) }
    // Состояние скролла библиотеки живёт выше вкладок — не теряется при переключении
    val libraryGrid = rememberLazyGridState()
    val bottomPadding = PaddingValues(
        bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 86.dp
    )

    Box(Modifier.fillMaxSize()) {
        AnimatedContent(
            targetState = tab,
            transitionSpec = {
                fadeIn(spring(stiffness = Spring.StiffnessMediumLow)) togetherWith fadeOut(spring(stiffness = Spring.StiffnessMediumLow))
            },
            label = "tabs",
        ) { current ->
            when (current) {
                GalleryTab.LIBRARY -> LibraryScreen(
                    title = "Библиотека",
                    onPhotoClick = { onOpenPhoto(it, PhotoSource.ALL) },
                    contentPadding = bottomPadding,
                    gridState = libraryGrid,
                )
                GalleryTab.ALBUMS -> AlbumsScreen(onAlbumClick = onOpenAlbum, contentPadding = bottomPadding)
                GalleryTab.SEARCH -> SearchScreen(
                    onPhotoClick = { photo, query -> onOpenPhoto(photo, PhotoSource.query(query)) },
                    contentPadding = bottomPadding,
                )
            }
        }
        FloatingTabBar(
            selected = tab,
            onSelect = { tab = it },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 12.dp),
        )
    }
}
