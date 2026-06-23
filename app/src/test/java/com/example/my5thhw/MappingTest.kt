package com.example.my5thhw

import com.example.my5thhw.data.local.FavoriteMangaEntity
import com.example.my5thhw.data.local.toDomain
import com.example.my5thhw.data.local.toDetailsDomain
import com.example.my5thhw.data.local.toFavoriteEntity
import com.example.my5thhw.data.remote.JikanMangaDetailsDto
import com.example.my5thhw.data.remote.JikanMangaDto
import com.example.my5thhw.data.remote.JikanNamedDto
import com.example.my5thhw.data.remote.toDomain
import com.example.my5thhw.data.remote.toDomainOrNull
import com.example.my5thhw.model.MangaDetails
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MappingTest {
    @Test
    fun `toDomainOrNull returns null when title is null`() {
        val dto = JikanMangaDto(id = 1, title = null, rating = 9.0)
        assertNull(dto.toDomainOrNull())
    }

    @Test
    fun `toDomainOrNull maps fields correctly`() {
        val dto = JikanMangaDto(
            id = 42,
            title = "One Piece",
            rating = 9.2,
            genres = listOf(JikanNamedDto("Action"), JikanNamedDto("Adventure"))
        )
        val manga = dto.toDomainOrNull()
        assertNotNull(manga)
        assertEquals(42, manga!!.id)
        assertEquals("One Piece", manga.title)
        assertEquals(9.2, manga.rating)
        assertEquals("Action, Adventure", manga.genre)
    }

    @Test
    fun `toDomainOrNull uses fallback genre when genres empty`() {
        val dto = JikanMangaDto(id = 1, title = "X", genres = emptyList())
        assertEquals("Жанр неизвестен", dto.toDomainOrNull()!!.genre)
    }

    @Test
    fun `MangaDetails toFavoriteEntity preserves all fields`() {
        val details = MangaDetails(
            id = 5, title = "Bleach", genre = "Shounen", rating = 8.1,
            author = "Kubo", chapters = 686, description = "Soul reapers"
        )
        val entity = details.toFavoriteEntity()
        assertEquals(5, entity.id)
        assertEquals("Bleach", entity.title)
        assertEquals("Kubo", entity.author)
        assertEquals(686, entity.chapters)
        assertEquals("Soul reapers", entity.description)
    }

    @Test
    fun `FavoriteMangaEntity toDetailsDomain preserves full data`() {
        val entity = FavoriteMangaEntity(
            id = 5, title = "Bleach", genre = "Shounen", rating = 8.1,
            author = "Kubo", chapters = 686, description = "Soul reapers"
        )
        val details = entity.toDetailsDomain()
        assertEquals("Kubo", details.author)
        assertEquals(686, details.chapters)
        assertEquals("Soul reapers", details.description)
    }

    @Test
    fun `FavoriteMangaEntity toDomain sets isFavourite = true`() {
        val entity = FavoriteMangaEntity(1, "X", "Y", null, "", null, "")
        val manga = entity.toDomain()
        assertTrue(manga.isFavourite)
    }

    @Test
    fun `JikanMangaDetailsDto with null authors uses fallback`() {
        val dto = JikanMangaDetailsDto(id = 1, title = "X", authors = null)
        val details = dto.toDomain()
        assertEquals("Автор неизвестен", details.author)
    }

    @Test
    fun `JikanMangaDetailsDto with null description uses fallback`() {
        val dto = JikanMangaDetailsDto(id = 1, title = "X", description = null)
        val details = dto.toDomain()
        assertEquals("Описание отсутствует", details.description)
    }
}
