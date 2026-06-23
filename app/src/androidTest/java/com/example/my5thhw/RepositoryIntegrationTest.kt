package com.example.my5thhw

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.my5thhw.data.MangaRepository
import com.example.my5thhw.data.local.MangaDatabase
import com.example.my5thhw.data.remote.JikanApi
import com.example.my5thhw.data.remote.JikanMangaDetailsDto
import com.example.my5thhw.data.remote.JikanMangaDetailsResponse
import com.example.my5thhw.data.remote.JikanMangaDto
import com.example.my5thhw.data.remote.JikanMangaListResponse
import com.example.my5thhw.data.remote.JikanNamedDto
import com.example.my5thhw.model.Manga
import com.example.my5thhw.model.MangaDetails
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

class FakeJikanApi(
    private val listResponse: JikanMangaListResponse = JikanMangaListResponse(),
    private val detailsResponse: JikanMangaDetailsResponse? = null,
    private val shouldThrow: Boolean = false,
) : JikanApi {

    override suspend fun getMangaList(page: Int): JikanMangaListResponse {
        if (shouldThrow) throw RuntimeException("network error")
        return listResponse
    }

    override suspend fun searchManga(query: String): JikanMangaListResponse {
        if (shouldThrow) throw RuntimeException("network error")
        return listResponse
    }

    override suspend fun getMangaDetails(id: Int): JikanMangaDetailsResponse {
        if (shouldThrow) throw RuntimeException("network error")
        return detailsResponse ?: throw RuntimeException("no details configured")
    }
}

@RunWith(AndroidJUnit4::class)
class RepositoryIntegrationTest {

    private lateinit var db: MangaDatabase
    private lateinit var repository: MangaRepository

    private val detailsDto = JikanMangaDetailsDto(
        id = 1, title = "Naruto",
        rating = 8.5, chapters = 700,
        description = "Ninja story",
        genres = listOf(JikanNamedDto("Action")),
        authors = listOf(JikanNamedDto("Kishimoto Masashi"))
    )

    private val listDto = JikanMangaListResponse(
        data = listOf(
            JikanMangaDto(id = 1, title = "Naruto", rating = 8.5,
                genres = listOf(JikanNamedDto("Action")))
        )
    )

    private val detailsResponse = JikanMangaDetailsResponse(data = detailsDto)

    @Before
    fun setup() {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            MangaDatabase::class.java
        ).allowMainThreadQueries().build()
    }

    @After
    fun teardown() = db.close()

    @Test
    fun toggleFavouriteDetails_savesFullDataAndReadsBack() = runBlocking {
        repository = MangaRepository(FakeJikanApi(), db.mangaDao())
        val details = MangaDetails(1, "Naruto", "Action", 8.5, "Kishimoto", 700, "Ninja")

        repository.toggleFavourite(details)

        val cached = repository.getDetailsFromCache(1)
        assertNotNull(cached)
        assertEquals("Kishimoto", cached!!.author)
        assertEquals(700, cached.chapters)
        assertEquals("Ninja", cached.description)
    }

    @Test
    fun toggleFavourite_toggleSemantics_addRemoveAdd() = runBlocking {
        repository = MangaRepository(FakeJikanApi(), db.mangaDao())
        val details = MangaDetails(1, "Naruto", "Action", 8.5, "Kishimoto", 700, "Ninja")

        repository.toggleFavourite(details)
        assertEquals(1, repository.getFavourites().size)

        repository.toggleFavourite(details)
        assertEquals(0, repository.getFavourites().size)

        repository.toggleFavourite(details)
        val favs = repository.getFavourites()
        assertEquals(1, favs.size)
        assertEquals(1, favs[0].id)
    }

    @Test
    fun toggleFavouriteManga_fetchesFullDetailsFromApi() = runBlocking {
        repository = MangaRepository(
            FakeJikanApi(listResponse = listDto, detailsResponse = detailsResponse),
            db.mangaDao()
        )
        val manga = Manga(1, "Naruto", "Action", 8.5)

        repository.toggleFavourite(manga)

        val cached = repository.getDetailsFromCache(1)
        assertNotNull(cached)
        assertEquals(
            "Author must match API response",
            "Kishimoto Masashi",
            cached!!.author
        )
        assertEquals(
            "Chapters must match API response",
            700,
            cached.chapters
        )
        assertEquals(
            "Description must match API response",
            "Ninja story",
            cached.description
        )
    }

    @Test
    fun getMangaList_marksAlreadyFavouritedItems() = runBlocking {
        val api = FakeJikanApi(listResponse = listDto, detailsResponse = detailsResponse)
        repository = MangaRepository(api, db.mangaDao())

        val details = MangaDetails(1, "Naruto", "Action", 8.5, "Kishimoto", 700, "Ninja")
        repository.toggleFavourite(details)

        val list = repository.getMangaList()
        assertEquals(1, list.size)
        assertTrue(list[0].isFavourite)
    }

    @Test
    fun getDetailsFromCache_returnsNullForUnknownId() = runBlocking {
        repository = MangaRepository(FakeJikanApi(), db.mangaDao())
        val result = repository.getDetailsFromCache(999)
        assertTrue(result == null)
    }

    @Test
    fun isFavourite_reflectsToggleState() = runBlocking {
        repository = MangaRepository(FakeJikanApi(), db.mangaDao())
        val details = MangaDetails(1, "Naruto", "Action", 8.5, "Kishimoto", 700, "Ninja")

        assertFalse(repository.isFavourite(1))
        repository.toggleFavourite(details)
        assertTrue(repository.isFavourite(1))
        repository.toggleFavourite(details)
        assertFalse(repository.isFavourite(1))
    }
}
