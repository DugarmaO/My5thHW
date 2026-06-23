package com.example.my5thhw.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [FavoriteMangaEntity::class],
    version = 1,
)

abstract class MangaDatabase : RoomDatabase() {
    abstract fun mangaDao(): MangaDao
}