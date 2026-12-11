package com.polinazueva.mediatracker.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.polinazueva.mediatracker.R
import com.polinazueva.mediatracker.model.MediaItem
import com.polinazueva.mediatracker.ui.extensions.formatProgress
import com.polinazueva.mediatracker.ui.components.SavedMediaCover
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun MediaDetailsScreen(
    item: MediaItem?,
    categoryName: String,
    onBack: () -> Unit,
    onEdit: (Long) -> Unit,
    onDelete: (Long) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    var showDeleteDialog by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.semantics { contentDescription = "Назад" }
            ) {
                Text("←", fontSize = 26.sp)
            }
            Text(
                text = "Произведение",
                modifier = Modifier.weight(1f),
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold
            )
            if (item != null) {
                IconButton(onClick = { onEdit(item.id) }) {
                    Icon(
                        painter = painterResource(R.drawable.ic_edit),
                        contentDescription = "Редактировать произведение"
                    )
                }
            }
        }

        if (item == null) {
            Text("Произведение не найдено")
            return
        }

        Column(
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SavedMediaCover(
                    coverPath = item.coverPath,
                    cornerRadius = 12.dp,
                    modifier = Modifier.width(132.dp).aspectRatio(2f / 3f)
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = item.title,
                        fontSize = 23.sp,
                        lineHeight = 27.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = categoryName,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = colors.onSurfaceVariant
                    )
                    Text(
                        text = item.status.label,
                        modifier = Modifier
                            .background(colors.primaryContainer, RoundedCornerShape(16.dp))
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = colors.primary
                    )
                }
            }

            val progressText = item.formatProgress()
            if (progressText != null) {
                val current = item.currentProgress
                val total = item.totalProgress
                val fraction = if (
                    current != null && total != null && total > 0
                ) {
                    (current.toFloat() / total).coerceIn(0f, 1f)
                } else {
                    null
                }

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = colors.surface
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Прогресс", fontSize = 18.sp, fontWeight = FontWeight.Medium)
                            if (fraction != null) {
                                Text("${(fraction * 100).roundToInt()}%", color = colors.primary)
                            }
                        }
                        Text(progressText, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                        if (fraction != null) {
                            LinearProgressIndicator(
                                progress = { fraction },
                                modifier = Modifier.fillMaxWidth().height(8.dp),
                                color = colors.primary,
                                trackColor = colors.surfaceVariant,
                                strokeCap = StrokeCap.Round,
                                gapSize = 0.dp,
                                drawStopIndicator = {}
                            )
                        }
                    }
                }
            }

            val addedDate = SimpleDateFormat("dd.MM.yyyy", Locale.forLanguageTag("ru-RU"))
                .format(Date(item.createdAt))
            Text(
                text = "Дата добавления: $addedDate",
                fontSize = 12.sp,
                color = colors.onSurfaceVariant
            )
        }

        TextButton(
            onClick = { showDeleteDialog = true },
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_delete),
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = colors.onBackground
            )
            Spacer(Modifier.width(8.dp))
            Text("Удалить произведение")
        }

        if (showDeleteDialog) {
            AlertDialog(
                onDismissRequest = { showDeleteDialog = false },
                title = { Text("Удалить произведение?", fontSize = 22.sp, fontWeight = FontWeight.Medium) },
                text = {
                    Text("«${item.title}» будет удалено из коллекции. Это действие нельзя отменить.")
                },
                dismissButton = {
                    TextButton(onClick = { showDeleteDialog = false }) {
                        Text("Отмена")
                    }
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            showDeleteDialog = false
                            onDelete(item.id)
                        }
                    ) {
                        Text("Удалить")
                    }
                },
                shape = RoundedCornerShape(24.dp),
                containerColor = colors.surface,
                titleContentColor = colors.onSurface,
                textContentColor = colors.onSurfaceVariant
            )
        }
    }
}
