package com.example.iosgallery.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBackIos
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.iosgallery.ui.theme.IosText

/** Высота inline-панели навигации (как UINavigationBar). */
val InlineBarHeight = 44.dp

/** Заголовок секции месяца внутри сетки. */
@Composable
fun SectionHeader(title: String, modifier: Modifier = Modifier) {
    Text(
        title,
        style = IosText.Headline,
        color = MaterialTheme.colorScheme.onBackground,
        modifier = modifier.fillMaxWidth().padding(start = 14.dp, top = 18.dp, bottom = 6.dp),
    )
}

/** «Прилипающая» плашка текущего месяца поверх сетки. */
@Composable
fun StickyHeader(title: String, modifier: Modifier = Modifier) {
    Box(modifier.padding(start = 12.dp).clip(RoundedCornerShape(50))) {
        Box(Modifier.matchParentSize().blur(16.dp).background(MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)))
        Text(
            title,
            style = IosText.Subheadline.copy(fontWeight = IosText.Headline.fontWeight),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
        )
    }
}

/**
 * Large Title. progress 0..1 — насколько экран проскроллен:
 * заголовок плавно уменьшается и исчезает, уступая место inline-заголовку.
 */
@Composable
fun LargeTitle(title: String, progress: Float, modifier: Modifier = Modifier, subtitle: String? = null) {
    Column(
        modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 8.dp)
            .graphicsLayer {
                val s = 1f - 0.18f * progress
                scaleX = s
                scaleY = s
                alpha = 1f - progress
                transformOrigin = TransformOrigin(0f, 0f)
            }
    ) {
        Text(title, style = IosText.LargeTitle, color = MaterialTheme.colorScheme.onBackground, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (subtitle != null) {
            Text(subtitle, style = IosText.Footnote, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** Inline-панель: фон и заголовок проявляются по мере скролла (collapsing toolbar). */
@Composable
fun InlineTopBar(
    title: String,
    progress: Float,
    modifier: Modifier = Modifier,
    navigation: (@Composable () -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val colors = MaterialTheme.colorScheme
    Box(modifier.fillMaxWidth()) {
        Box(
            Modifier
                .matchParentSize()
                .graphicsLayer { alpha = progress }
                .background(colors.background.copy(alpha = 0.92f))
        )
        Box(Modifier.statusBarsPadding().fillMaxWidth().height(InlineBarHeight)) {
            Text(
                title,
                style = IosText.Headline,
                color = colors.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 96.dp)
                    .graphicsLayer { alpha = progress },
            )
            Row(
                Modifier.fillMaxWidth().align(Alignment.Center).padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                navigation?.invoke()
                Spacer(Modifier.weight(1f))
                actions()
            }
        }
        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(0.5.dp)
                .graphicsLayer { alpha = progress }
                .background(colors.outlineVariant)
        )
    }
}

/** Кнопка «‹ Назад» в стиле iOS. */
@Composable
fun IosBackButton(label: String = "Назад", onClick: () -> Unit) {
    Row(
        Modifier.clip(RoundedCornerShape(8.dp)).clickable(onClick = onClick).padding(horizontal = 4.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            Icons.AutoMirrored.Filled.ArrowBackIos, contentDescription = label,
            tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.width(2.dp))
        Text(label, style = IosText.Body, color = MaterialTheme.colorScheme.primary)
    }
}
