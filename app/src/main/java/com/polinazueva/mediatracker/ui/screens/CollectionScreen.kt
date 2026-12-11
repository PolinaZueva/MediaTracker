
package com.polinazueva.mediatracker.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.draw.clip
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.polinazueva.mediatracker.R
import com.polinazueva.mediatracker.model.Category
import com.polinazueva.mediatracker.model.MediaStatus
import com.polinazueva.mediatracker.ui.components.MediaCard
import com.polinazueva.mediatracker.ui.extensions.formatProgress
import com.polinazueva.mediatracker.model.MediaItem
import com.polinazueva.mediatracker.ui.theme.AddButton

private enum class CollectionSort(val label: String) {
    DATE_ADDED("По дате добавления"),
    TITLE("По названию"),
    DATE_UPDATED("По дате изменения")
}

@Composable
fun CollectionScreen(
    mediaItems: List<MediaItem>,
    categories: List<Category>,
    onAdd: () -> Unit,
    onItemClick: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var query by rememberSaveable { mutableStateOf("") }
    var selectedCategoryId by rememberSaveable {
        mutableStateOf<Long?>(null)
    }
    var selectedStatus by rememberSaveable {
        mutableStateOf<MediaStatus?>(null)
    }
    var sort by rememberSaveable {
        mutableStateOf(CollectionSort.DATE_ADDED)
    }

    LaunchedEffect(categories, selectedCategoryId) {
        if (selectedCategoryId != null && categories.none { it.id == selectedCategoryId }) {
            selectedCategoryId = null
        }
    }

    val filteredItems = mediaItems.filter { item ->
        item.title.contains(query, ignoreCase = true) &&
                (selectedCategoryId == null || item.categoryId == selectedCategoryId) &&
                (selectedStatus == null || item.status == selectedStatus)
    }

    val visibleItems = when (sort) {
        CollectionSort.DATE_ADDED -> filteredItems.sortedByDescending { it.createdAt }
        CollectionSort.TITLE -> filteredItems.sortedBy { it.title.lowercase() }
        CollectionSort.DATE_UPDATED -> filteredItems.sortedByDescending { it.updatedAt }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Text(
            text = "Моя коллекция",
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )

        Spacer(Modifier.height(12.dp))

        val colors = MaterialTheme.colorScheme
        TextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("Поиск произведений") },
            leadingIcon = {
                Icon(
                    painter = painterResource(R.drawable.ic_search),
                    contentDescription = null
                )
            },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            shape = CircleShape,
            colors = TextFieldDefaults.colors(
                focusedContainerColor = colors.surfaceVariant,
                unfocusedContainerColor = colors.surfaceVariant,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent
            )
        )

        Spacer(Modifier.height(12.dp))

        Row(
            modifier = Modifier.horizontalScroll(
                rememberScrollState()
            ),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            val options = listOf<Category?>(null) + categories

            options.forEach { category ->
                val selected = category?.id == selectedCategoryId

                Box(
                    modifier = Modifier
                        .widthIn(min = 76.dp)
                        .height(32.dp)
                        .background(
                            color = if (selected)
                                MaterialTheme.colorScheme.primaryContainer
                            else
                                MaterialTheme.colorScheme.background,
                            shape = RoundedCornerShape(8.dp)
                        )
                        .border(
                            width = 1.dp,
                            color = if (selected)
                                MaterialTheme.colorScheme.primaryContainer
                            else
                                MaterialTheme.colorScheme.outline,
                            shape = RoundedCornerShape(8.dp)
                        )
                        .clickable {
                            selectedCategoryId = category?.id
                        }
                        .padding(horizontal = 5.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = (if (selected) "✓ " else "") +
                                (category?.name ?: "Все"),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (selected)
                            MaterialTheme.colorScheme.onPrimaryContainer
                        else
                            MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            CollectionOptionPicker(
                title = "Статус",
                selected = selectedStatus,
                options = listOf<MediaStatus?>(null) + MediaStatus.entries,
                label = { it?.label ?: "Все статусы" },
                onSelected = { selectedStatus = it }
            )

            CollectionOptionPicker(
                title = "Сортировка",
                selected = sort,
                options = CollectionSort.entries,
                label = { it.label },
                onSelected = { sort = it }
            )
        }

        if (visibleItems.isEmpty()) {
            if (mediaItems.isEmpty()) {
                Text("В коллекции пока нет произведений")
            } else {
                Text("Ничего не найдено")

                TextButton(
                    onClick = {
                        query = ""
                        selectedCategoryId = null
                        selectedStatus = null
                    }
                ) {
                    Text("Сбросить фильтры")
                }
            }

            Spacer(modifier = Modifier.weight(1f))
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(bottom = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(
                    items = visibleItems,
                    key = { it.id }
                ) { item ->
                    val categoryName = categories
                        .firstOrNull { it.id == item.categoryId }
                        ?.name ?: "Без категории"

                    MediaCard(
                        title = item.title,
                        category = categoryName,
                        status = item.status.label,
                        progress = item.formatProgress(),
                        coverPath = item.coverPath,
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(role = Role.Button) { onItemClick(item.id) }
                    )
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().height(56.dp).padding(end = 4.dp),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            FloatingActionButton(
                onClick = onAdd,
                containerColor = AddButton,
                contentColor = MaterialTheme.colorScheme.onBackground,
                shape = CircleShape,
                elevation = FloatingActionButtonDefaults.elevation(
                    defaultElevation = 0.dp,
                    pressedElevation = 0.dp,
                    focusedElevation = 0.dp,
                    hoveredElevation = 0.dp
                ),
                modifier = Modifier.size(52.dp)
            ) {
                Text("+", fontSize = 26.sp)
            }
        }
    }
}

@Composable
private fun <T> CollectionOptionPicker(
    title: String,
    selected: T,
    options: List<T>,
    label: (T) -> String,
    onSelected: (T) -> Unit
) {
    var showDialog by rememberSaveable { mutableStateOf(false) }
    val colors = MaterialTheme.colorScheme

    Box(
        modifier = Modifier
            .heightIn(min = 32.dp)
            .clickable(role = Role.Button) { showDialog = true },
        contentAlignment = Alignment.CenterStart
    ) {
        Text(
            text = label(selected) + "  ▾",
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = colors.onSurfaceVariant
        )
    }

    if (showDialog) {
        Dialog(
            onDismissRequest = { showDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                modifier = Modifier.padding(horizontal = 16.dp).width(328.dp),
                shape = RoundedCornerShape(24.dp),
                color = colors.surface
            ) {
                Column(
                    modifier = Modifier.padding(start = 20.dp, top = 20.dp, end = 20.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = title,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Medium
                    )

                    Column(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState())
                            .selectableGroup(),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        options.forEach { option ->
                            val isSelected = option == selected

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        if (isSelected) colors.primaryContainer else Color.Transparent
                                    )
                                    .selectable(
                                        selected = isSelected,
                                        role = Role.RadioButton,
                                        onClick = {
                                            onSelected(option)
                                            showDialog = false
                                        }
                                    )
                                    .padding(horizontal = 12.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = isSelected,
                                    onClick = null,
                                    modifier = Modifier.size(20.dp),
                                    colors = RadioButtonDefaults.colors(
                                        selectedColor = colors.primary,
                                        unselectedColor = colors.onSurfaceVariant
                                    )
                                )
                                Text(
                                    text = label(option),
                                    fontSize = 15.sp,
                                    color = if (isSelected) colors.primary else colors.onSurface
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = { showDialog = false }) {
                            Text("Отмена")
                        }
                    }
                }
            }
        }
    }
}
