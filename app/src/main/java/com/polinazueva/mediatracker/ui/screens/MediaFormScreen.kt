
package com.polinazueva.mediatracker.ui.screens

import android.database.sqlite.SQLiteException
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.polinazueva.mediatracker.model.*
import com.polinazueva.mediatracker.ui.theme.Cover
import coil3.compose.AsyncImage
import java.io.File
import java.io.IOException
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun MediaFormScreen(
    categories: List<Category>,
    onBack: () -> Unit,
    onSave: suspend (MediaItem) -> Boolean,
    onSaved: () -> Unit,
    initialItem: MediaItem? = null
) {
    var title by rememberSaveable { mutableStateOf(initialItem?.title.orEmpty()) }
    var categoryId by rememberSaveable { mutableStateOf(initialItem?.categoryId) }
    var status by rememberSaveable {
        mutableStateOf(initialItem?.status ?: MediaStatus.PLANNED)
    }
    var progressUnit by rememberSaveable { mutableStateOf(initialItem?.progressUnit) }
    var current by rememberSaveable {
        mutableStateOf(initialItem?.currentProgress?.toString().orEmpty())
    }
    var total by rememberSaveable {
        mutableStateOf(initialItem?.totalProgress?.toString().orEmpty())
    }

    var coverUri by rememberSaveable { mutableStateOf<Uri?>(null) }
    var coverPath by rememberSaveable { mutableStateOf(initialItem?.coverPath) }
    var isSaving by remember { mutableStateOf(false) }
    var saveError by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    BackHandler(enabled = isSaving) {}

    val currentValue = current.toIntOrNull()
    val totalValue = total.toIntOrNull()

    val validProgress = progressUnit == null ||
            (currentValue != null &&
                    currentValue >= 0 &&
                    (total.isBlank() ||
                            (totalValue != null &&
                                    totalValue > 0 &&
                                    currentValue <= totalValue)))

    val canSave = title.isNotBlank() &&
            categoryId != null &&
            validProgress

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, enabled = !isSaving) {
                Text("←", fontSize = 26.sp)
            }
            Text(
                text = if (initialItem == null) "Добавить" else "Редактировать",
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CoverPicker(
                coverUri = coverUri,
                coverPath = coverPath,
                enabled = !isSaving,
                onPhotoSelected = { uri ->
                    coverUri = uri
                    saveError = null
                },
                onRemoveCover = if (initialItem != null) {
                    {
                        coverUri = null
                        coverPath = null
                        saveError = null
                    }
                } else {
                    null
                }
            )

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Название *") },
                placeholder = { Text("Введите название") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            SelectionField(
                label = "Категория *",
                value = categories.firstOrNull {
                    it.id == categoryId
                }?.name ?: "Выбрать категорию",
                options = categories,
                optionLabel = { it.name },
                onSelect = { categoryId = it.id }
            )

            SelectionField(
                label = "Статус *",
                value = status.label,
                options = MediaStatus.entries,
                optionLabel = { it.label },
                onSelect = { status = it }
            )

            SelectionField(
                label = "Единица прогресса",
                value = progressUnit?.label
                    ?: "Без числового прогресса",
                options = listOf<ProgressUnit?>(null) +
                        ProgressUnit.entries,
                optionLabel = {
                    it?.label ?: "Без числового прогресса"
                },
                onSelect = { progressUnit = it }
            )

            if (progressUnit != null) {
                Row(
                    horizontalArrangement =
                        Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = current,
                        onValueChange = { current = it },
                        label = { Text("Просмотрено") },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Number
                        ),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = total,
                        onValueChange = { total = it },
                        label = { Text("Всего") },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Number
                        ),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                if (!validProgress && current.isNotBlank()) {
                    Text(
                        text = "Проверьте значения прогресса",
                        color = MaterialTheme.colorScheme.error,
                        fontSize = 12.sp
                    )
                }
            } else {
                Text(
                    text = "Выберите серии, главы или страницы, " +
                            "если хотите отслеживать количество.",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        saveError?.let { message ->
            Text(message, color = MaterialTheme.colorScheme.error)
        }

        Button(
            onClick = {
                if (isSaving) return@Button
                val id = categoryId ?: return@Button
                val draft = MediaItem(
                    title = title.trim(),
                    categoryId = id,
                    status = status,
                    progressUnit = progressUnit,
                    currentProgress = if (progressUnit != null) currentValue else null,
                    totalProgress = if (progressUnit != null) totalValue else null,
                    coverPath = coverPath
                )
                val selectedUri = coverUri
                val coverFile = selectedUri?.let {
                    File(context.filesDir, "cover-${UUID.randomUUID()}.img")
                }
                isSaving = true
                saveError = null
                scope.launch {
                    var saved = false
                    try {
                        if (selectedUri != null && coverFile != null) {
                            withContext(Dispatchers.IO) {
                                val input = context.contentResolver.openInputStream(selectedUri)
                                    ?: throw IOException("Could not open photo")
                                input.use { source ->
                                    coverFile.outputStream().use { target ->
                                        if (source.copyTo(target) == 0L) throw IOException("Photo is empty")
                                    }
                                }
                            }
                        }
                        val itemToSave = if (coverFile == null) draft else {
                            draft.copy(coverPath = coverFile.absolutePath)
                        }
                        // Once the database write starts, keep the file if the write succeeds.
                        withContext(NonCancellable) {
                            saved = onSave(itemToSave)
                        }
                        ensureActive()
                        if (saved) {
                            onSaved()
                        } else {
                            saveError = "Произведение больше не найдено."
                        }
                    } catch (_: IOException) {
                        saveError = "Не удалось сохранить обложку. Попробуйте ещё раз."
                    } catch (_: SecurityException) {
                        saveError = "Не удалось открыть выбранное фото."
                    } catch (_: SQLiteException) {
                        saveError = "Не удалось сохранить произведение. Попробуйте ещё раз."
                    } finally {
                        if (!saved && coverFile != null) {
                            withContext(NonCancellable + Dispatchers.IO) { coverFile.delete() }
                        }
                        isSaving = false
                    }
                }
            },
            enabled = canSave && !isSaving,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            shape = RoundedCornerShape(24.dp)
        ) {
            Text(if (isSaving) "Сохранение…" else "Сохранить", fontSize = 15.sp)
        }
    }
}

@Composable
private fun CoverPicker(
    coverUri: Uri?,
    coverPath: String?,
    enabled: Boolean,
    onPhotoSelected: (Uri) -> Unit,
    onRemoveCover: (() -> Unit)?
) {
    val photoPicker = rememberLauncherForActivityResult(PickVisualMedia()) { uri ->
        if (uri != null) onPhotoSelected(uri)
    }
    val model = coverUri ?: coverPath?.let { File(it) }
    var previewFailed by remember(model) { mutableStateOf(false) }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(72.dp, 108.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Cover),
            contentAlignment = Alignment.Center
        ) {
            if (model == null || previewFailed) {
                Text("Обложка", fontSize = 12.sp)
            }
            if (model != null) {
                AsyncImage(
                    model = model,
                    contentDescription = "Предпросмотр обложки",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                    onSuccess = { previewFailed = false },
                    onError = { previewFailed = true }
                )
            }
        }

        Column {
            Text("Обложка", fontWeight = FontWeight.Medium)
            if (previewFailed) {
                Text(
                    "Не удалось открыть фото",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.error
                )
            } else {
                Text(
                    "Необязательно",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            OutlinedButton(
                onClick = { photoPicker.launch(PickVisualMediaRequest(PickVisualMedia.ImageOnly)) },
                enabled = enabled
            ) {
                Text("Выбрать из галереи")
            }
            if (model != null && onRemoveCover != null) {
                TextButton(onClick = onRemoveCover, enabled = enabled) {
                    Text("Убрать обложку")
                }
            }
        }
    }
}

@Composable
private fun <T> SelectionField(
    label: String,
    value: String,
    options: List<T>,
    optionLabel: (T) -> String,
    onSelect: (T) -> Unit
) {
    var showDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .border(
                1.dp,
                MaterialTheme.colorScheme.outline,
                RoundedCornerShape(6.dp)
            )
            .clickable { showDialog = true }
            .heightIn(min = 56.dp)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = value,
                fontSize = 15.sp,
                modifier = Modifier.weight(1f)
            )
            Text("▾")
        }
    }

    if (showDialog) {
        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text(label.removeSuffix(" *")) },
            containerColor = MaterialTheme.colorScheme.surface,
            text = {
                Column(
                    modifier = Modifier.verticalScroll(
                        rememberScrollState()
                    )
                ) {
                    options.forEach { option ->
                        val selected = optionLabel(option) == value

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    if (selected)
                                        MaterialTheme.colorScheme.primaryContainer
                                    else
                                        MaterialTheme.colorScheme.surface,
                                    RoundedCornerShape(10.dp)
                                )
                                .clickable {
                                    onSelect(option)
                                    showDialog = false
                                }
                                .heightIn(min = 48.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = selected,
                                onClick = null,
                                modifier = Modifier.padding(12.dp)
                            )
                            Text(optionLabel(option))
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { showDialog = false }
                ) {
                    Text("Отмена")
                }
            }
        )
    }
}
