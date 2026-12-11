package com.polinazueva.mediatracker

import android.database.sqlite.SQLiteException
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.navigation.NavType
import androidx.navigation.navArgument
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.room.withTransaction
import com.polinazueva.mediatracker.data.MediaTrackerDatabase
import com.polinazueva.mediatracker.model.Category
import com.polinazueva.mediatracker.ui.components.MediaTrackerBottomBar
import com.polinazueva.mediatracker.ui.screens.CategoriesScreen
import com.polinazueva.mediatracker.ui.screens.CollectionScreen
import com.polinazueva.mediatracker.ui.screens.MediaDetailsScreen
import com.polinazueva.mediatracker.ui.screens.MediaFormScreen
import com.polinazueva.mediatracker.ui.theme.MediaTrackerTheme
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val database = MediaTrackerDatabase.getInstance(applicationContext)
        setContent {
            MediaTrackerTheme {
                MediaTrackerApp(database)
            }
        }
    }
}

@Composable
fun MediaTrackerApp(database: MediaTrackerDatabase) {
    val navController = rememberNavController()
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val currentEntry by navController.currentBackStackEntryAsState()
    val currentRoute = currentEntry?.destination?.route

    val categoryDao = remember(database) { database.categoryDao() }
    val categoryFlow = remember(categoryDao) { categoryDao.observeAll() }
    val loadedCategories by categoryFlow.collectAsState(initial = null)
    val categories by remember { derivedStateOf { loadedCategories.orEmpty() } }

    val mediaItemDao = remember(database) { database.mediaItemDao() }
    val mediaItemFlow = remember(mediaItemDao) { mediaItemDao.observeAll() }
    val loadedMediaItems by mediaItemFlow.collectAsState(initial = null)
    val mediaItems by remember { derivedStateOf { loadedMediaItems.orEmpty() } }

    if (loadedCategories == null || loadedMediaItems == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            if (currentRoute == "collection" || currentRoute == "categories") {
                MediaTrackerBottomBar(
                    categoriesSelected = currentRoute == "categories",
                    onCollectionClick = {
                        if (currentRoute == "categories") {
                            navController.popBackStack()
                        }
                    },
                    onCategoriesClick = {
                        if (currentRoute == "collection") {
                            navController.navigate("categories") {
                                launchSingleTop = true
                            }
                        }
                    }
                )
            }
        }
    ) { innerPadding ->

        NavHost(
            navController = navController,
            startDestination = "collection",
            modifier = Modifier
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
        ) {
            composable("collection") {
                CollectionScreen(
                    mediaItems = mediaItems,
                    categories = categories,
                    onAdd = {
                        navController.navigate("add")
                    },
                    onItemClick = { itemId ->
                        navController.navigate("details/$itemId")
                    }
                )
            }

            composable("categories") {
                CategoriesScreen(
                    categories = categories,
                    mediaItems = mediaItems,
                    onCreateCategory = { name ->
                        scope.launch {
                            database.withTransaction {
                                if (categoryDao.getAll().none { it.name.equals(name, ignoreCase = true) }) {
                                    categoryDao.insert(Category(name = name))
                                }
                            }
                        }
                    },
                    onRenameCategory = { id, name ->
                        scope.launch {
                            database.withTransaction {
                                val nameExists = categoryDao.getAll().any {
                                    it.id != id && it.name.equals(name, ignoreCase = true)
                                }
                                if (!nameExists) categoryDao.rename(id, name)
                            }
                        }
                    },
                    onDeleteCategory = { id ->
                        scope.launch {
                            categoryDao.deleteIfEmpty(id)
                        }
                    }
                )
            }

            composable(
                route = "details/{itemId}",
                arguments = listOf(
                    navArgument("itemId") {
                        type = NavType.LongType
                    }
                )
            ) { entry ->
                val itemId = entry.arguments?.getLong("itemId")
                val item = mediaItems.firstOrNull { it.id == itemId }
                val categoryName = categories.firstOrNull { it.id == item?.categoryId }
                    ?.name ?: "Без категории"

                MediaDetailsScreen(
                    item = item,
                    categoryName = categoryName,
                    onBack = { navController.popBackStack() },
                    onEdit = { id -> navController.navigate("edit/$id") },
                    onDelete = { id ->
                        scope.launch {
                            try {
                                val coverPath = database.withTransaction {
                                    val record = mediaItemDao.findById(id) ?: return@withTransaction null
                                    mediaItemDao.deleteById(id)
                                    record.coverPath
                                }
                                if (coverPath != null) scope.launch(Dispatchers.IO) { File(coverPath).delete() }
                                if (navController.currentBackStackEntry == entry) navController.popBackStack()
                            } catch (_: SQLiteException) {
                                snackbarHostState.showSnackbar("Не удалось удалить произведение")
                            }
                        }
                    }
                )
            }

            composable(
                route = "edit/{itemId}",
                arguments = listOf(navArgument("itemId") { type = NavType.LongType })
            ) { entry ->
                val itemId = entry.arguments?.getLong("itemId")
                val item = mediaItems.firstOrNull { it.id == itemId }
                if (item == null) {
                    TextButton(onClick = { navController.popBackStack() }) {
                        Text("Произведение не найдено. Назад")
                    }
                    return@composable
                }

                MediaFormScreen(
                    categories = categories,
                    initialItem = item,
                    onBack = { navController.popBackStack() },
                    onSaved = { navController.popBackStack() },
                    onSave = { draft ->
                        val previous = database.withTransaction {
                            val current = mediaItemDao.findById(item.id) ?: return@withTransaction null
                            val edited = current.copy(
                                title = draft.title,
                                categoryId = draft.categoryId,
                                status = draft.status,
                                progressUnit = draft.progressUnit,
                                currentProgress = draft.currentProgress,
                                totalProgress = draft.totalProgress,
                                coverPath = draft.coverPath
                            )
                            if (edited != current) {
                                mediaItemDao.update(edited.copy(updatedAt = System.currentTimeMillis()))
                            }
                            current
                        }
                        val oldCoverPath = previous?.coverPath
                        if (oldCoverPath != null && oldCoverPath != draft.coverPath) {
                            scope.launch(Dispatchers.IO) { File(oldCoverPath).delete() }
                        }
                        previous != null
                    }
                )
            }

            composable("add") {
                MediaFormScreen(
                    categories = categories,
                    onBack = {
                        navController.popBackStack()
                    },
                    onSaved = { navController.popBackStack() },
                    onSave = { item ->
                        mediaItemDao.insert(item)
                        true
                    }
                )
            }
        }
    }
}
