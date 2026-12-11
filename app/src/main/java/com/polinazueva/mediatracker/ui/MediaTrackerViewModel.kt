package com.polinazueva.mediatracker.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.room.withTransaction
import com.polinazueva.mediatracker.data.CategorySetup
import com.polinazueva.mediatracker.data.MediaTrackerDatabase
import com.polinazueva.mediatracker.model.Category
import com.polinazueva.mediatracker.model.MediaItem
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class MediaTrackerUiState(
    val categories: List<Category> = emptyList(),
    val mediaItems: List<MediaItem> = emptyList(),
    val isLoading: Boolean = true,
    val isCategorySetupComplete: Boolean = false
)

class MediaTrackerViewModel(private val database: MediaTrackerDatabase) : ViewModel() {
    private val categoryDao = database.categoryDao()
    private val mediaItemDao = database.mediaItemDao()

    val uiState: StateFlow<MediaTrackerUiState> = combine(
        categoryDao.observeAll(),
        mediaItemDao.observeAll(),
        categoryDao.observeSetupComplete()
    ) { categories, mediaItems, setupComplete ->
        MediaTrackerUiState(
            categories = categories,
            mediaItems = mediaItems,
            isLoading = false,
            isCategorySetupComplete = setupComplete
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MediaTrackerUiState()
    )

    suspend fun finishCategorySetup(names: List<String>) {
        database.withTransaction {
            if (categoryDao.markSetupComplete(CategorySetup()) == -1L) return@withTransaction
            categoryDao.insertAll(names.map { Category(name = it) })
        }
    }

    suspend fun createCategory(name: String): Boolean = database.withTransaction {
        if (categoryDao.getAll().any { it.name.equals(name, ignoreCase = true) }) {
            return@withTransaction false
        }
        categoryDao.insert(Category(name = name))
        true
    }

    suspend fun renameCategory(id: Long, name: String): Boolean = database.withTransaction {
        val nameExists = categoryDao.getAll().any {
            it.id != id && it.name.equals(name, ignoreCase = true)
        }
        !nameExists && categoryDao.rename(id, name) > 0
    }

    suspend fun deleteCategory(id: Long): Boolean = categoryDao.deleteIfEmpty(id) > 0

    suspend fun addMediaItem(item: MediaItem): Boolean {
        mediaItemDao.insert(item)
        return true
    }

    suspend fun updateMediaItem(id: Long, draft: MediaItem): Boolean {
        val previous = database.withTransaction {
            val current = mediaItemDao.findById(id) ?: return@withTransaction null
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
        } ?: return false

        if (previous.coverPath != draft.coverPath) deleteCover(previous.coverPath)
        return true
    }

    suspend fun deleteMediaItem(id: Long) {
        val coverPath = database.withTransaction {
            val item = mediaItemDao.findById(id) ?: return@withTransaction null
            mediaItemDao.deleteById(id)
            item.coverPath
        }
        deleteCover(coverPath)
    }

    private fun deleteCover(path: String?) {
        if (path != null) {
            viewModelScope.launch(Dispatchers.IO) { File(path).delete() }
        }
    }

    companion object {
        fun factory(database: MediaTrackerDatabase): ViewModelProvider.Factory = viewModelFactory {
            initializer { MediaTrackerViewModel(database) }
        }
    }
}
