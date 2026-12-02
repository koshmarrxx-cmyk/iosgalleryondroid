package com.example.iosgallery.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.example.iosgallery.ui.theme.IosElevatedDark
import com.example.iosgallery.ui.theme.IosText

enum class GalleryTab(val title: String, val icon: ImageVector) {
    LIBRARY("Библиотека", Icons.Filled.PhotoLibrary),
    ALBUMS("Альбомы", Icons.Filled.Collections),
    SEARCH("Поиск", Icons.Filled.Search),
}

/** Плавающая «стеклянная» капсула вкладок, как в iOS 18. */
@Composable
fun FloatingTabBar(
    selected: GalleryTab,
    onSelect: (GalleryTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val dark = isSystemInDarkTheme()
    val shape = RoundedCornerShape(50)
    val glass = if (dark) IosElevatedDark.copy(alpha = 0.72f) else Color.White.copy(alpha = 0.78f)
    val stroke = (if (dark) Color.White else Color.Black).copy(alpha = 0.08f)

    Box(
        modifier
            .shadow(18.dp, shape, ambientColor = Color.Black.copy(0.25f), spotColor = Color.Black.copy(0.25f))
            .clip(shape)
            .height(62.dp)
    ) {
        // Слой «стекла»: Modifier.blur размывает сам слой (Android 12+), сверху полупрозрачная заливка
        Box(Modifier.matchParentSize().blur(24.dp).background(glass))
        Box(Modifier.matchParentSize().border(0.5.dp, stroke, shape))
        Row(
            Modifier.fillMaxHeight().padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            GalleryTab.entries.forEach { tab ->
                TabItem(tab, tab == selected, shape) { onSelect(tab) }
            }
        }
    }
}

@Composable
private fun TabItem(tab: GalleryTab, isSelected: Boolean, shape: RoundedCornerShape, onClick: () -> Unit) {
    val primary = MaterialTheme.colorScheme.primary
    val bg by animateColorAsState(
        if (isSelected) primary.copy(alpha = 0.14f) else Color.Transparent,
        animationSpec = spring(dampingRatio = 0.8f), label = "tabBg",
    )
    val tint by animateColorAsState(
        if (isSelected) primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
        animationSpec = spring(dampingRatio = 0.8f), label = "tabTint",
    )
    val scale by animateFloatAsState(
        if (isSelected) 1f else 0.94f,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow), label = "tabScale",
    )
    Column(
        Modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(shape)
            .background(bg)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClick)
            .width(96.dp)
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(tab.icon, contentDescription = tab.title, tint = tint, modifier = Modifier.size(24.dp))
        Text(tab.title, style = IosText.Caption, color = tint, maxLines = 1)
    }
}
