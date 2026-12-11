package com.polinazueva.mediatracker.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.polinazueva.mediatracker.model.Category
import kotlinx.coroutines.flow.Flow

@Dao
interface CategoryDao {
    @Query("SELECT * FROM categories ORDER BY id")
    fun observeAll(): Flow<List<Category>>

    @Query("SELECT * FROM categories")
    suspend fun getAll(): List<Category>

    @Insert
    suspend fun insert(category: Category): Long

    @Query("UPDATE categories SET name = :name WHERE id = :id")
    suspend fun rename(id: Long, name: String): Int

    @Query(
        """
        DELETE FROM categories
        WHERE id = :id
          AND NOT EXISTS (SELECT 1 FROM media_items WHERE categoryId = :id)
        """
    )
    suspend fun deleteIfEmpty(id: Long): Int
}
