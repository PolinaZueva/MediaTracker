package com.polinazueva.mediatracker.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.polinazueva.mediatracker.model.Category
import com.polinazueva.mediatracker.model.MediaItem
import com.polinazueva.mediatracker.model.sampleCategories

@Database(
    entities = [Category::class, MediaItem::class],
    version = 1,
    exportSchema = true
)
abstract class MediaTrackerDatabase : RoomDatabase() {
    abstract fun categoryDao(): CategoryDao
    abstract fun mediaItemDao(): MediaItemDao

    companion object {
        private var instance: MediaTrackerDatabase? = null

        @Synchronized
        fun getInstance(context: Context): MediaTrackerDatabase {
            return instance ?: Room.databaseBuilder(
                context.applicationContext,
                MediaTrackerDatabase::class.java,
                "media-tracker.db"
            ).addCallback(object : Callback() {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    sampleCategories.forEach { category ->
                        db.execSQL(
                            "INSERT INTO categories (id, name) VALUES (?, ?)",
                            arrayOf<Any>(category.id, category.name)
                        )
                    }
                }
            }).build().also { instance = it }
        }
    }
}
