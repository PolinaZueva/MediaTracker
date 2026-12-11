package com.polinazueva.mediatracker.model

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "media_items",
    foreignKeys = [
        ForeignKey(
            entity = Category::class,
            parentColumns = ["id"],
            childColumns = ["categoryId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [Index("categoryId")]
)
data class MediaItem(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val categoryId: Long,
    val status: MediaStatus = MediaStatus.PLANNED,
    val progressUnit: ProgressUnit? = null,
    val currentProgress: Int? = null,
    val totalProgress: Int? = null,
    val coverPath: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = createdAt
) {
    fun formatProgress(): String? {
        val unit = progressUnit ?: return null
        val current = currentProgress ?: return null

        return if (totalProgress != null) {
            "$current / $totalProgress ${unit.shortLabel}"
        } else {
            "$current ${unit.shortLabel}"
        }
    }
}
