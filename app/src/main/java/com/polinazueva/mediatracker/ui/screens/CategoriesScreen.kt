package com.polinazueva.mediatracker.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.polinazueva.mediatracker.R
import com.polinazueva.mediatracker.model.Category
import com.polinazueva.mediatracker.model.MediaItem

@Composable
fun CategoriesScreen(
    categories: List<Category>,
    mediaItems: List<MediaItem>,
    onCreateCategory: (String) -> Unit,
    onRenameCategory: (Long, String) -> Unit,
    onDeleteCategory: (Long) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    var showCreateDialog by rememberSaveable { mutableStateOf(false) }
    var editingCategoryId by rememberSaveable { mutableStateOf<Long?>(null) }
    var deletingCategoryId by rememberSaveable { mutableStateOf<Long?>(null) }
    val editingCategory = categories.firstOrNull { it.id == editingCategoryId }
    val deletingCategory = categories.firstOrNull { it.id == deletingCategoryId }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Категории", fontSize = 28.sp, fontWeight = FontWeight.Bold)
        }

        items(categories, key = { it.id }) { category ->
            val count = mediaItems.count { it.categoryId == category.id }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = colors.surface
            ) {
                Row(
                    modifier = Modifier.heightIn(min = 64.dp).padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_folder),
                        contentDescription = null
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(category.name, fontSize = 16.sp, fontWeight = FontWeight.Medium)
                        Text(
                            text = "Произведений: $count",
                            color = colors.onSurfaceVariant,
                            fontSize = 12.sp
                        )
                    }
                    IconButton(onClick = { editingCategoryId = category.id }) {
                        Icon(
                            painter = painterResource(R.drawable.ic_edit),
                            contentDescription = "Переименовать категорию «${category.name}»"
                        )
                    }
                    IconButton(onClick = { deletingCategoryId = category.id }) {
                        Icon(
                            painter = painterResource(R.drawable.ic_delete),
                            contentDescription = "Удалить категорию «${category.name}»"
                        )
                    }
                }
            }
        }

        item {
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                OutlinedButton(onClick = { showCreateDialog = true }) {
                    Text("Создать категорию")
                }
            }
        }
    }

    if (showCreateDialog || editingCategory != null) {
        val closeDialog = {
            showCreateDialog = false
            editingCategoryId = null
        }
        CategoryNameDialog(
            categories = categories,
            editingCategory = editingCategory,
            onDismiss = closeDialog,
            onSave = { name ->
                if (editingCategory == null) {
                    onCreateCategory(name)
                } else {
                    onRenameCategory(editingCategory.id, name)
                }
                closeDialog()
            }
        )
    }

    if (deletingCategory != null) {
        CategoryDeleteDialog(
            category = deletingCategory,
            hasMediaItems = mediaItems.any { it.categoryId == deletingCategory.id },
            onDismiss = { deletingCategoryId = null },
            onDelete = {
                onDeleteCategory(deletingCategory.id)
                deletingCategoryId = null
            }
        )
    }
}

@Composable
private fun CategoryDeleteDialog(
    category: Category,
    hasMediaItems: Boolean,
    onDismiss: () -> Unit,
    onDelete: () -> Unit
) {
    val colors = MaterialTheme.colorScheme

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        containerColor = colors.surface,
        textContentColor = colors.onSurfaceVariant,
        title = {
            Text(
                text = if (hasMediaItems) "Нельзя удалить категорию" else "Удалить категорию?",
                fontSize = 22.sp,
                fontWeight = FontWeight.Medium
            )
        },
        text = {
            if (hasMediaItems) {
                Text(
                    "В этой категории есть произведения. Сначала перенесите их в другую " +
                            "категорию или удалите вручную."
                )
            } else {
                Text("Категория «${category.name}» пуста и будет удалена из коллекции.")
            }
        },
        dismissButton = if (hasMediaItems) {
            null
        } else {
            { TextButton(onClick = onDismiss) { Text("Отмена") } }
        },
        confirmButton = {
            if (hasMediaItems) {
                TextButton(onClick = onDismiss) { Text("Понятно") }
            } else {
                TextButton(onClick = onDelete) { Text("Удалить", color = colors.error) }
            }
        }
    )
}

@Composable
private fun CategoryNameDialog(
    categories: List<Category>,
    editingCategory: Category?,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var name by rememberSaveable(editingCategory?.id) {
        mutableStateOf(editingCategory?.name.orEmpty())
    }
    val trimmedName = name.trim()
    val nameExists = categories.any { category ->
        category.id != editingCategory?.id && category.name.equals(trimmedName, ignoreCase = true)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text(
                text = if (editingCategory == null) "Новая категория" else "Переименовать категорию",
                fontSize = 22.sp,
                fontWeight = FontWeight.Medium
            )
        },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Название категории") },
                placeholder = { Text("Введите название") },
                shape = RoundedCornerShape(6.dp),
                singleLine = true,
                isError = nameExists,
                supportingText = if (nameExists) {
                    { Text("Категория с таким названием уже есть") }
                } else {
                    null
                }
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Отмена") }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(trimmedName) },
                enabled = trimmedName.isNotEmpty() && !nameExists
            ) {
                Text(if (editingCategory == null) "Создать" else "Сохранить")
            }
        }
    )
}
