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
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.polinazueva.mediatracker.data.MediaTrackerDatabase
import com.polinazueva.mediatracker.ui.MediaTrackerViewModel
import com.polinazueva.mediatracker.ui.components.MediaTrackerBottomBar
import com.polinazueva.mediatracker.ui.screens.CategoriesScreen
import com.polinazueva.mediatracker.ui.screens.CategorySetupScreen
import com.polinazueva.mediatracker.ui.screens.CollectionScreen
import com.polinazueva.mediatracker.ui.screens.MediaDetailsScreen
import com.polinazueva.mediatracker.ui.screens.MediaFormScreen
import com.polinazueva.mediatracker.ui.theme.MediaTrackerTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val database = MediaTrackerDatabase.getInstance(applicationContext)
        val viewModel = ViewModelProvider.create(this, MediaTrackerViewModel.factory(database))[
            MediaTrackerViewModel::class
        ]
        setContent {
            MediaTrackerTheme {
                MediaTrackerApp(viewModel)
            }
        }
    }
}

@Composable
fun MediaTrackerApp(viewModel: MediaTrackerViewModel) {
    val navController = rememberNavController()
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val currentEntry by navController.currentBackStackEntryAsState()
    val currentRoute = currentEntry?.destination?.route

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    fun runCategoryAction(errorMessage: String, action: suspend () -> Boolean) {
        scope.launch {
            val changed = try {
                action()
            } catch (_: SQLiteException) {
                false
            }
            if (!changed) snackbarHostState.showSnackbar(errorMessage)
        }
    }

    if (uiState.isLoading) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    if (!uiState.isCategorySetupComplete) {
        CategorySetupScreen(onContinue = viewModel::finishCategorySetup)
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
                    mediaItems = uiState.mediaItems,
                    categories = uiState.categories,
                    onAdd = {
                        if (uiState.categories.isEmpty()) {
                            navController.navigate("categories") { launchSingleTop = true }
                            scope.launch {
                                snackbarHostState.showSnackbar("Сначала создайте категорию")
                            }
                        } else {
                            navController.navigate("add")
                        }
                    },
                    onItemClick = { itemId ->
                        navController.navigate("details/$itemId")
                    }
                )
            }

            composable("categories") {
                CategoriesScreen(
                    categories = uiState.categories,
                    mediaItems = uiState.mediaItems,
                    onCreateCategory = { name ->
                        runCategoryAction("Не удалось создать категорию") { viewModel.createCategory(name) }
                    },
                    onRenameCategory = { id, name ->
                        runCategoryAction("Не удалось переименовать категорию") { viewModel.renameCategory(id, name) }
                    },
                    onDeleteCategory = { id ->
                        runCategoryAction("Не удалось удалить категорию") { viewModel.deleteCategory(id) }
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
                val item = uiState.mediaItems.firstOrNull { it.id == itemId }
                val categoryName = uiState.categories.firstOrNull { it.id == item?.categoryId }
                    ?.name ?: "Без категории"

                MediaDetailsScreen(
                    item = item,
                    categoryName = categoryName,
                    onBack = { navController.popBackStack() },
                    onEdit = { id -> navController.navigate("edit/$id") },
                    onDelete = { id ->
                        scope.launch {
                            try {
                                viewModel.deleteMediaItem(id)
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
                val item = uiState.mediaItems.firstOrNull { it.id == itemId }
                if (item == null) {
                    TextButton(onClick = { navController.popBackStack() }) {
                        Text("Произведение не найдено. Назад")
                    }
                    return@composable
                }

                MediaFormScreen(
                    categories = uiState.categories,
                    initialItem = item,
                    onBack = { navController.popBackStack() },
                    onSaved = { navController.popBackStack() },
                    onSave = { draft -> viewModel.updateMediaItem(item.id, draft) }
                )
            }

            composable("add") {
                MediaFormScreen(
                    categories = uiState.categories,
                    onBack = {
                        navController.popBackStack()
                    },
                    onSaved = { navController.popBackStack() },
                    onSave = viewModel::addMediaItem
                )
            }
        }
    }
}
