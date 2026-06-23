package com.example.my5thhw

import app.cash.turbine.test
import com.example.my5thhw.data.MangaRepository
import com.example.my5thhw.model.Manga
import com.example.my5thhw.model.MangaDetails
import com.example.my5thhw.uii.MangaDetailsUiState
import com.example.my5thhw.uii.MangaListUiState
import com.example.my5thhw.uii.MangaViewModel
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class MangaViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var repository: MangaRepository
    private lateinit var viewModel: MangaViewModel

    private val sampleManga = Manga(1, "Naruto", "Action", 8.5)
    private val sampleDetails = MangaDetails(1, "Naruto", "Action", 8.5, "Kishimoto", 700, "Ninja story")

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        repository = mockk(relaxed = true)
        coEvery { repository.getFavourites() } returns emptyList()
        coEvery { repository.getMangaList() } returns emptyList()
    }

    @After
    fun teardown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `loadInitial emits Loading then Success with items`() = runTest {
        coEvery { repository.getMangaList() } returns listOf(sampleManga)
        viewModel = MangaViewModel(repository)
        viewModel.uiState.test {
            skipItems(1)
            val loading = awaitItem()
            assertTrue("First emission must be Loading", loading.isLoading)
            assertFalse(loading.isError)

            advanceUntilIdle()

            val success = awaitItem()
            assertFalse(success.isLoading)
            assertFalse(success.isError)
            assertEquals(1, success.items.size)
            assertEquals("Naruto", success.items[0].title)

            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `loadInitial sets isError on exception`() = runTest {
        coEvery { repository.getMangaList() } throws RuntimeException("network error")
        viewModel = MangaViewModel(repository)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state.isError)
        assertFalse(state.isLoading)
        assertTrue(state.items.isEmpty())
    }

    @Test
    fun `retry after error transitions from Error to Success`() = runTest {
        coEvery { repository.getMangaList() } throws RuntimeException("fail") andThen listOf(sampleManga)

        viewModel = MangaViewModel(repository)
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.isError)

        viewModel.uiState.test {
            awaitItem()

            viewModel.loadInitial()

            val loadingState = awaitItem()
            assertTrue("После retry должен появиться Loading", loadingState.isLoading)
            assertFalse(loadingState.isError)

            advanceUntilIdle()

            val successState = awaitItem()
            assertFalse(successState.isError)
            assertFalse(successState.isLoading)
            assertEquals(1, successState.items.size)
            assertEquals("Naruto", successState.items[0].title)

            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `loadDetails falls back to cache on network error`() = runTest {
        coEvery { repository.getDetails(1) } throws RuntimeException("timeout")
        coEvery { repository.getDetailsFromCache(1) } returns sampleDetails
        coEvery { repository.isFavourite(1) } returns true
        viewModel = MangaViewModel(repository)
        advanceUntilIdle()

        viewModel.loadDetails(1)
        advanceUntilIdle()

        val state = viewModel.detailsState.value
        assertTrue(state is MangaDetailsUiState.Success)
        assertEquals("Naruto", (state as MangaDetailsUiState.Success).manga.title)
        assertTrue(state.isFavourite)
    }

    @Test
    fun `loadDetails emits Error when network fails and cache is empty`() = runTest {
        coEvery { repository.getDetails(1) } throws RuntimeException("timeout")
        coEvery { repository.getDetailsFromCache(1) } returns null
        viewModel = MangaViewModel(repository)
        advanceUntilIdle()

        viewModel.loadDetails(1)
        advanceUntilIdle()

        assertTrue(viewModel.detailsState.value is MangaDetailsUiState.Error)
    }

    @Test
    fun `onFavouriteToggle updates detailsState isFavourite`() = runTest {
        coEvery { repository.getDetails(1) } returns sampleDetails
        coEvery { repository.isFavourite(1) } returnsMany listOf(false, true)
        viewModel = MangaViewModel(repository)
        advanceUntilIdle()

        viewModel.loadDetails(1)
        advanceUntilIdle()

        assertFalse((viewModel.detailsState.value as MangaDetailsUiState.Success).isFavourite)

        viewModel.onFavouriteToggle(sampleDetails)
        advanceUntilIdle()

        assertTrue((viewModel.detailsState.value as MangaDetailsUiState.Success).isFavourite)
    }

    @Test
    fun `rapid search changes cancel stale requests and emit no stale results`() = runTest {
        coEvery { repository.searchManga("a") } returns listOf(sampleManga)
        coEvery { repository.searchManga("ab") } returns listOf(sampleManga.copy(id = 2, title = "ab result"))

        viewModel = MangaViewModel(repository)
        advanceUntilIdle()

        viewModel.uiState.test {
            awaitItem()

            viewModel.onSearchChange("a")
            viewModel.onSearchChange("ab")

            testScheduler.advanceTimeBy(500)
            advanceUntilIdle()

            val allStates = mutableListOf<MangaListUiState>()
            cancelAndConsumeRemainingEvents()
                .filterIsInstance<app.cash.turbine.Event.Item<*>>()
                .forEach { event ->
                    @Suppress("UNCHECKED_CAST")
                    allStates.add(event.value as MangaListUiState)
                }

            val finalState = allStates.lastOrNull()
            assertFalse(
                "Stale 'Naruto' result from query 'a' must not appear in any emitted state",
                allStates.any { state -> state.items.any { it.title == "Naruto" } }
            )
            assertTrue(
                "Final state must contain 'ab result'",
                finalState?.items?.any { it.title == "ab result" } == true
            )
        }
    }

    @Test
    fun `loadFavourites error emits exactly one error state without clearing items`() = runTest {
        coEvery { repository.getMangaList() } returns listOf(sampleManga)
        coEvery { repository.getFavourites() } throws RuntimeException("db error")

        viewModel = MangaViewModel(repository)
        advanceUntilIdle()

        val states = mutableListOf<com.example.my5thhw.uii.MangaListUiState>()
        viewModel.uiState.test {
            states.add(awaitItem())

            viewModel.loadFavourites()
            advanceUntilIdle()

            cancelAndConsumeRemainingEvents()
                .filterIsInstance<app.cash.turbine.Event.Item<*>>()
                .forEach {
                    @Suppress("UNCHECKED_CAST")
                    states.add(it.value as com.example.my5thhw.uii.MangaListUiState)
                }
        }

        val errorStates = states.filter { it.isFavouritesError }
        assertEquals(
            "Должно быть ровно одно состояние с isFavouritesError=true, а не ${errorStates.size}",
            1,
            errorStates.size
        )
        assertTrue("items не должны очищаться при ошибке избранного",
            states.last().items.isNotEmpty())

        val duplicates = states.zipWithNext().count { (a, b) -> a == b }
        assertEquals("Не должно быть дублирующихся эмиссий подряд", 0, duplicates)
    }
}