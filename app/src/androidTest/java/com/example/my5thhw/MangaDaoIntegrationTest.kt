package com.example.my5thhw

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.my5thhw.data.local.FavoriteMangaEntity
import com.example.my5thhw.data.local.MangaDatabase
import com.example.my5thhw.data.local.MangaDao
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MangaDaoIntegrationTest {

    private lateinit var db: MangaDatabase
    private lateinit var dao: MangaDao

    private val entity1 = FavoriteMangaEntity(1, "Naruto", "Action", 8.5, "Kishimoto", 700, "Ninja")
    private val entity2 = FavoriteMangaEntity(2, "Bleach", "Shounen", 8.1, "Kubo", 686, "Reapers")

    @Before
    fun createDb() {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            MangaDatabase::class.java
        ).allowMainThreadQueries().build()
        dao = db.mangaDao()
    }

    @After
    fun closeDb() = db.close()

    @Test
    fun insertAndReadBack() = runBlocking {
        dao.upsert(entity1)
        val found = dao.getById(1)
        assertNotNull(found)
        assertEquals("Naruto", found!!.title)
        assertEquals("Kishimoto", found.author)
        assertEquals(700, found.chapters)
    }

    @Test
    fun upsertReplacesPreviousEntry() = runBlocking {
        dao.upsert(entity1)
        val updated = entity1.copy(title = "Naruto Shippuden")
        dao.upsert(updated)

        val all = dao.getFavourites()
        assertEquals(1, all.size)
        assertEquals("Naruto Shippuden", all[0].title)
    }

    @Test
    fun deleteById_removesEntry() = runBlocking {
        dao.upsert(entity1)
        dao.upsert(entity2)
        dao.deleteById(1)

        val all = dao.getFavourites()
        assertEquals(1, all.size)
        assertEquals(2, all[0].id)
        assertNull(dao.getById(1))
    }

    @Test
    fun getFavouritesIds_returnsAllInsertedIds() = runBlocking {
        dao.upsert(entity1)
        dao.upsert(entity2)

        val ids = dao.getFavouritesIds().toSet()
        assertTrue(ids.contains(1))
        assertTrue(ids.contains(2))
        assertEquals(2, ids.size)
    }

    @Test
    fun emptyDb_returnsEmptyFavourites() = runBlocking {
        assertTrue(dao.getFavourites().isEmpty())
        assertTrue(dao.getFavouritesIds().isEmpty())
        assertNull(dao.getById(99))
    }
}
