package com.polinazueva.mediatracker.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarDefaults
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.polinazueva.mediatracker.R
import com.polinazueva.mediatracker.ui.theme.Navigation

@Composable
fun MediaTrackerBottomBar(
    categoriesSelected: Boolean,
    onCollectionClick: () -> Unit,
    onCategoriesClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val itemColors = NavigationBarItemDefaults.colors(
        selectedIconColor = colors.onPrimaryContainer,
        selectedTextColor = colors.primary,
        indicatorColor = colors.primaryContainer,
        unselectedIconColor = colors.onSurfaceVariant,
        unselectedTextColor = colors.onSurfaceVariant
    )

    Box(
        modifier = Modifier
            .windowInsetsPadding(NavigationBarDefaults.windowInsets)
            .padding(start = 16.dp, end = 16.dp, bottom = 12.dp)
    ) {
        NavigationBar(
            modifier = Modifier.height(72.dp).clip(RoundedCornerShape(16.dp)),
            containerColor = Navigation,
            tonalElevation = 0.dp,
            windowInsets = WindowInsets(0, 0, 0, 0)
        ) {
            NavigationBarItem(
                selected = !categoriesSelected,
                onClick = onCollectionClick,
                icon = {
                    Icon(
                        painter = painterResource(R.drawable.ic_collection),
                        contentDescription = null
                    )
                },
                label = { Text("Коллекция") },
                colors = itemColors
            )
            NavigationBarItem(
                selected = categoriesSelected,
                onClick = onCategoriesClick,
                icon = {
                    val icon = if (categoriesSelected) R.drawable.ic_folder_filled else R.drawable.ic_folder
                    Icon(painter = painterResource(icon), contentDescription = null)
                },
                label = { Text("Категории") },
                colors = itemColors
            )
        }
    }
}
