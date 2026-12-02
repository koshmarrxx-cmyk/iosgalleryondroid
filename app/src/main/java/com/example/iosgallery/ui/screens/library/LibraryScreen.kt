package com.example.iosgallery.ui.screens.library

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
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
import kotlinx.coroutines.launch

// Насколько нужно «развести» или «свести» пальцы, чтобы сменить число колонок
private const val PINCH_OUT_STEP = 1.3f
private const val PINCH_IN_STEP = 0.77f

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
                modifier = Modifier.pinchToChangeColumns(
                    onZoomIn = vm::zoomIn,
                    onZoomOut = vm::zoomOut,
                ),
                header = { LargeTitle(title, progress, subtitle = "$count фото") },
            )
        }

        InlineTopBar(
            title = title,
            progress = progress,
            navigation = onBack?.let { back -> @Composable { IosBackButton(onClick = back) } },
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

/**
 * Щипок двумя пальцами меняет масштаб сетки, как в «Фото» на iPhone:
 * развести пальцы — миниатюры крупнее (меньше колонок), свести — мельче.
 * Пока пальцы двигаются, сетка слегка «тянется» за ними, при каждом шаге
 * колонки перестраиваются с пружинной анимацией и коротким виброоткликом.
 */
@Composable
private fun Modifier.pinchToChangeColumns(onZoomIn: () -> Unit, onZoomOut: () -> Unit): Modifier {
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val visualScale = remember { Animatable(1f) }
    val zoomIn by rememberUpdatedState(onZoomIn)
    val zoomOut by rememberUpdatedState(onZoomOut)

    return this
        .graphicsLayer {
            scaleX = visualScale.value
            scaleY = visualScale.value
        }
        .pointerInput(Unit) {
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false)
                var accumulated = 1f
                var pinching = false
                do {
                    // Проход Initial: перехватываем жест раньше, чем сетка начнёт скроллиться
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    val fingers = event.changes.count { it.pressed }
                    if (fingers >= 2) {
                        pinching = true
                        accumulated *= event.calculateZoom()
                        when {
                            accumulated > PINCH_OUT_STEP -> {
                                zoomIn()
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                accumulated = 1f
                            }
                            accumulated < PINCH_IN_STEP -> {
                                zoomOut()
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                accumulated = 1f
                            }
                        }
                        // Лёгкое визуальное «растяжение» сетки вслед за пальцами
                        val target = accumulated.coerceIn(0.9f, 1.1f)
                        scope.launch { visualScale.snapTo(target) }
                        event.changes.forEach { it.consume() }
                    } else if (pinching) {
                        // Один палец остался после щипка — не даём ему скроллить или тапать
                        event.changes.forEach { it.consume() }
                    }
                } while (event.changes.any { it.pressed })

                if (pinching) {
                    scope.launch {
                        visualScale.animateTo(1f, spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow))
                    }
                }
            }
        }
}
