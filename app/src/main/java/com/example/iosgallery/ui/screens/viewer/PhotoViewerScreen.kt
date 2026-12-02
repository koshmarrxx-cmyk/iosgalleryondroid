package com.example.iosgallery.ui.screens.viewer

import android.app.Activity
import android.content.Intent
import android.os.Build
import android.text.format.Formatter
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.IosShare
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.request.ImageRequest
import com.example.iosgallery.data.models.PhotoItem
import com.example.iosgallery.ui.components.IosBackButton
import com.example.iosgallery.ui.components.ZoomableImage
import com.example.iosgallery.ui.theme.IosText
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhotoViewerScreen(onBack: () -> Unit, vm: PhotoViewerViewModel = viewModel()) {
    val photosOrNull by vm.photos.collectAsStateWithLifecycle()
    val favorites by vm.favorites.collectAsStateWithLifecycle()

    val photos = photosOrNull
    if (photos == null) {
        Box(Modifier.fillMaxSize().background(Color.Black))
        return
    }
    if (photos.isEmpty()) {
        LaunchedEffect(Unit) { onBack() }
        Box(Modifier.fillMaxSize().background(Color.Black))
        return
    }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    // Стартовую страницу вычисляем один раз — дальше пейджер сам хранит позицию
    val initialPage = remember { photos.indexOfFirst { it.id == vm.startId }.coerceAtLeast(0) }
    val pagerState = rememberPagerState(initialPage = initialPage) { photos.size }
    val current = photos.getOrNull(pagerState.currentPage) ?: photos.last()
    val isFavorite = current.id in favorites

    var uiVisible by rememberSaveable { mutableStateOf(true) }
    var zoomed by remember { mutableStateOf(false) }
    var showInfo by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf<PhotoItem?>(null) }

    val background by animateColorAsState(
        if (uiVisible) MaterialTheme.colorScheme.background else Color.Black,
        animationSpec = spring(dampingRatio = 0.8f), label = "viewerBg",
    )

    SystemBarsVisibility(visible = uiVisible)

    val deleteLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) vm.onDeleteConfirmed() else vm.onDeleteCancelled()
    }
    fun performDelete(photo: PhotoItem) {
        scope.launch {
            val sender = vm.requestDelete(photo)
            if (sender != null) deleteLauncher.launch(IntentSenderRequest.Builder(sender).build())
        }
    }

    Box(Modifier.fillMaxSize().background(background)) {
        HorizontalPager(
            state = pagerState,
            beyondViewportPageCount = 1,
            pageSpacing = 16.dp,
            userScrollEnabled = !zoomed,
            key = { index -> photos[index].id },
            modifier = Modifier.fillMaxSize(),
        ) { page ->
            val photo = photos[page]
            val request = remember(photo.id) {
                ImageRequest.Builder(context).data(photo.uri).size(2560).crossfade(true).build()
            }
            ZoomableImage(
                model = request,
                contentDescription = photo.name,
                isActive = page == pagerState.currentPage,
                onTap = { uiVisible = !uiVisible },
                onZoomChange = { zoomed = it },
            )
        }

        AnimatedVisibility(
            visible = uiVisible,
            enter = fadeIn(spring(dampingRatio = 0.8f)),
            exit = fadeOut(spring(dampingRatio = 0.8f)),
            modifier = Modifier.align(Alignment.TopCenter),
        ) {
            ViewerTopBar(current, onBack)
        }

        AnimatedVisibility(
            visible = uiVisible,
            enter = fadeIn(spring(dampingRatio = 0.8f)),
            exit = fadeOut(spring(dampingRatio = 0.8f)),
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            ViewerBottomBar(
                isFavorite = isFavorite,
                onShare = {
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = current.mimeType
                        putExtra(Intent.EXTRA_STREAM, current.uri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    context.startActivity(Intent.createChooser(intent, "Поделиться"))
                },
                onFavorite = { vm.toggleFavorite(current) },
                onInfo = { showInfo = true },
                onDelete = {
                    // На Android 11+ система сама спросит подтверждение — свой диалог не нужен
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) performDelete(current) else confirmDelete = current
                },
            )
        }
    }

    if (showInfo) {
        ModalBottomSheet(
            onDismissRequest = { showInfo = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false),
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
            shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
        ) {
            PhotoInfoContent(current, vm)
        }
    }

    confirmDelete?.let { photo ->
        AlertDialog(
            onDismissRequest = { confirmDelete = null },
            title = { Text("Удалить фото?") },
            text = { Text("Фото будет удалено с устройства без возможности восстановления.") },
            confirmButton = {
                TextButton(onClick = { confirmDelete = null; performDelete(photo) }) {
                    Text("Удалить", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = null }) { Text("Отменить") } },
        )
    }
}

/** Прячет статус-бар и навигацию в режиме «только фото», как iOS. */
@Composable
private fun SystemBarsVisibility(visible: Boolean) {
    val view = LocalView.current
    val window = (view.context as? Activity)?.window
    LaunchedEffect(visible, window) {
        if (window == null) return@LaunchedEffect
        val controller = WindowCompat.getInsetsController(window, view)
        if (visible) {
            controller.show(WindowInsetsCompat.Type.systemBars())
        } else {
            controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsetsCompat.Type.systemBars())
        }
    }
    DisposableEffect(window) {
        onDispose {
            if (window != null) WindowCompat.getInsetsController(window, view).show(WindowInsetsCompat.Type.systemBars())
        }
    }
}

@Composable
private fun ViewerTopBar(photo: PhotoItem, onBack: () -> Unit) {
    val dateText = remember(photo.dateTaken) { SimpleDateFormat("d MMMM yyyy", Locale.getDefault()).format(Date(photo.dateTaken)) }
    val timeText = remember(photo.dateTaken) { SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(photo.dateTaken)) }
    Box(
        Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background.copy(alpha = 0.9f))
            .statusBarsPadding()
            .height(52.dp)
    ) {
        Box(Modifier.align(Alignment.CenterStart).padding(start = 8.dp)) {
            IosBackButton(onClick = onBack)
        }
        Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(dateText, style = IosText.Headline, color = MaterialTheme.colorScheme.onBackground)
            Text(timeText, style = IosText.Footnote, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun ViewerBottomBar(
    isFavorite: Boolean,
    onShare: () -> Unit,
    onFavorite: () -> Unit,
    onInfo: () -> Unit,
    onDelete: () -> Unit,
) {
    val tint = MaterialTheme.colorScheme.primary
    // Сердечко «подпрыгивает» при добавлении в избранное
    val heartScale by animateFloatAsState(
        if (isFavorite) 1.15f else 1f,
        animationSpec = spring(dampingRatio = 0.4f, stiffness = Spring.StiffnessMedium), label = "heart",
    )
    Row(
        Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background.copy(alpha = 0.9f))
            .navigationBarsPadding()
            .height(56.dp)
            .padding(horizontal = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onShare) { Icon(Icons.Outlined.IosShare, "Поделиться", tint = tint) }
        IconButton(onClick = onFavorite) {
            Icon(
                if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                contentDescription = "Избранное",
                tint = tint,
                modifier = Modifier.graphicsLayer { scaleX = heartScale; scaleY = heartScale },
            )
        }
        IconButton(onClick = onInfo) { Icon(Icons.Outlined.Info, "Информация", tint = tint) }
        IconButton(onClick = onDelete) { Icon(Icons.Outlined.Delete, "Удалить", tint = tint) }
    }
}

@Composable
private fun PhotoInfoContent(photo: PhotoItem, vm: PhotoViewerViewModel) {
    val context = LocalContext.current
    val exif by produceState(initialValue = emptyList<Pair<String, String>>(), photo.id) {
        value = vm.readExif(photo)
    }
    val fullDate = remember(photo.dateTaken) {
        SimpleDateFormat("EEEE, d MMMM yyyy, HH:mm", Locale.getDefault()).format(Date(photo.dateTaken))
            .replaceFirstChar { it.titlecase(Locale.getDefault()) }
    }
    val megapixels = photo.width.toLong() * photo.height / 1_000_000.0
    val main = buildList {
        add("Дата" to fullDate)
        add("Имя файла" to photo.name)
        add("Размер" to Formatter.formatShortFileSize(context, photo.size))
        if (photo.width > 0 && photo.height > 0) {
            add("Разрешение" to "${photo.width} × ${photo.height} (${String.format(Locale.getDefault(), "%.1f", megapixels)} Мп)")
        }
        add("Альбом" to photo.bucket)
        add("Тип" to photo.mimeType)
        if (photo.path.isNotEmpty()) add("Путь" to photo.path)
    }

    Column(
        Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(bottom = 32.dp)
    ) {
        Text("Информация", style = IosText.Title, color = MaterialTheme.colorScheme.onSurface)
        Spacer(Modifier.height(12.dp))
        InfoCard(main)
        if (exif.isNotEmpty()) {
            Spacer(Modifier.height(20.dp))
            Text("КАМЕРА", style = IosText.Footnote, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 16.dp, bottom = 6.dp))
            InfoCard(exif)
        }
    }
}

/** Сгруппированная карточка в стиле iOS Settings (inset grouped). */
@Composable
private fun InfoCard(rows: List<Pair<String, String>>) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.background)
    ) {
        rows.forEachIndexed { index, (label, value) ->
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 11.dp)) {
                Text(label, style = IosText.Body, color = MaterialTheme.colorScheme.onSurface)
                Spacer(Modifier.width(16.dp))
                Text(
                    value,
                    style = IosText.Body,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                    textAlign = androidx.compose.ui.text.style.TextAlign.End,
                )
            }
            if (index != rows.lastIndex) {
                HorizontalDivider(Modifier.padding(start = 16.dp), thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
            }
        }
    }
}

