package com.polinazueva.mediatracker.ui.screens

import android.database.sqlite.SQLiteException
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.polinazueva.mediatracker.ui.theme.MediaTrackerTheme
import kotlinx.coroutines.launch

private val suggestedCategories = listOf("Манга", "Аниме", "Книги", "Фильмы", "Сериалы", "Другое")

@Composable
fun CategorySetupScreen(onContinue: suspend (List<String>) -> Unit) {
    var selectedNames by rememberSaveable { mutableStateOf(ArrayList(suggestedCategories.take(3))) }
    var customNames by rememberSaveable { mutableStateOf(arrayListOf<String>()) }
    var showCustomDialog by rememberSaveable { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }
    var saveFailed by remember { mutableStateOf(false) }

    val names = suggestedCategories + customNames
    val colors = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()

    Scaffold(containerColor = colors.background, contentWindowInsets = WindowInsets.safeDrawing) { innerPadding ->
        Column(
            modifier = Modifier.fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .padding(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                item {
                    Column(
                        modifier = Modifier.padding(bottom = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("MediaTracker", color = colors.primary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                        Text(
                            text = "Что вы хотите\nотслеживать?",
                            fontSize = 28.sp,
                            lineHeight = 33.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Выберите категории для своей коллекции. Позже их можно изменить или создать новые.",
                            color = colors.onSurfaceVariant,
                            fontSize = 14.sp,
                            lineHeight = 16.sp
                        )
                    }
                }

                items(names, key = { it }) { name ->
                    val checked = name in selectedNames
                    Row(
                        modifier = Modifier.fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(colors.surface)
                            .toggleable(
                                value = checked,
                                enabled = !isSaving,
                                role = Role.Checkbox,
                                onValueChange = { selected ->
                                    selectedNames = ArrayList(
                                        if (selected) selectedNames + name else selectedNames - name
                                    )
                                }
                            )
                            .padding(start = 14.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = checked,
                            onCheckedChange = null,
                            enabled = !isSaving,
                            modifier = Modifier.size(20.dp),
                            colors = CheckboxDefaults.colors(uncheckedColor = colors.onSurfaceVariant)
                        )
                        Text(name, fontSize = 16.sp, fontWeight = FontWeight.Medium)
                    }
                }

                item {
                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        OutlinedButton(
                            onClick = { showCustomDialog = true },
                            enabled = !isSaving,
                            border = BorderStroke(1.dp, colors.outline),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.onSurfaceVariant)
                        ) {
                            Text("Своя категория")
                        }
                    }
                }
            }

            if (saveFailed) {
                Text("Не удалось сохранить категории. Попробуйте ещё раз.", color = colors.error)
            }

            Button(
                onClick = {
                    if (isSaving) return@Button
                    isSaving = true
                    saveFailed = false
                    val selection = names.filter { it in selectedNames }
                    scope.launch {
                        try {
                            onContinue(selection)
                        } catch (_: SQLiteException) {
                            saveFailed = true
                        } finally {
                            isSaving = false
                        }
                    }
                },
                enabled = !isSaving,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                shape = RoundedCornerShape(24.dp)
            ) {
                Text(if (isSaving) "Сохранение…" else "Продолжить", fontSize = 15.sp)
            }
        }
    }

    if (showCustomDialog) {
        CategoryNameDialog(
            existingNames = names,
            onDismiss = { showCustomDialog = false },
            onSave = { name ->
                customNames = ArrayList(customNames + name)
                selectedNames = ArrayList(selectedNames + name)
                showCustomDialog = false
            }
        )
    }
}

@Preview(name = "Первый запуск", widthDp = 360, heightDp = 800, showBackground = true)
@Composable
private fun CategorySetupPreview() {
    MediaTrackerTheme {
        CategorySetupScreen(onContinue = {})
    }
}
