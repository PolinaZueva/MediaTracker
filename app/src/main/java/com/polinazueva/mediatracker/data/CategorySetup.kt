package com.polinazueva.mediatracker.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "category_setup")
data class CategorySetup(@PrimaryKey val id: Int = 1)
