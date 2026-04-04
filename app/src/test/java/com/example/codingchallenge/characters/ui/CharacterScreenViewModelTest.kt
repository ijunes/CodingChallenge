package com.example.codingchallenge.characters.ui

import com.example.codingchallenge.api.CharacterRepository
import com.example.codingchallenge.api.model.Character
import com.example.codingchallenge.api.model.CharacterResponse
import com.example.codingchallenge.api.model.Info
import com.example.codingchallenge.api.model.Location
import com.example.codingchallenge.api.remote.CharactersApi
import com.example.codingchallenge.api.remote.NotFoundException
import com.example.codingchallenge.api.remote.RateLimitException
import com.example.codingchallenge.characters.CharacterScreenUiState
import com.example.codingchallenge.characters.CharacterScreenViewModel
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CharacterScreenViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var api: CharactersApi
    private lateinit var repository: CharacterRepository

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        api = mockk()
        repository = mockk(relaxed = true)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    // region helpers

    private fun makeCharacter(id: Int = 1, name: String = "Rick") = Character(
        id = id,
        name = name,
        status = "Alive",
        species = "Human",
        type = "",
        gender = "Male",
        origin = Location("Earth", ""),
        location = Location("Earth", ""),
        image = "https://example.com/$id.png",
        episode = emptyList(),
        url = "",
        created = "2017-11-04T18:48:46.250Z"
    )

    private fun makeResponse(
        characters: List<Character>,
        nextPage: String? = null
    ) = CharacterResponse(
        info = Info(count = characters.size, pages = 1, next = nextPage, prev = null),
        results = characters
    )

    // endregion

    // region initial fetch

    @Test
    fun `initial state is Loading`() = runTest(testDispatcher) {
        val dispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(dispatcher)
        coEvery { api.getCharacters(any(), any()) } coAnswers {
            kotlinx.coroutines.delay(1_000)
            makeResponse(listOf(makeCharacter()))
        }
        val vm = CharacterScreenViewModel(api, repository)
        assertEquals(CharacterScreenUiState.Loading, vm.pageUiState.value)
    }

    @Test
    fun `successful initial fetch transitions to Success`() = runTest(testDispatcher) {
        val characters = listOf(makeCharacter(1), makeCharacter(2))
        coEvery { api.getCharacters(page = 1, name = null) } returns makeResponse(characters)

        val vm = CharacterScreenViewModel(api, repository)

        assertEquals(CharacterScreenUiState.Success(characters.toImmutableList()), vm.pageUiState.value)
    }

    @Test
    fun `fetch stores results in repository`() = runTest(testDispatcher) {
        val characters = listOf(makeCharacter())
        coEvery { api.getCharacters(page = 1, name = null) } returns makeResponse(characters)

        CharacterScreenViewModel(api, repository)

        coVerify { repository.store(characters) }
    }

    @Test
    fun `NotFoundException sets non-retryable Error`() = runTest(testDispatcher) {
        coEvery { api.getCharacters(any(), any()) } throws NotFoundException("Not found")

        val vm = CharacterScreenViewModel(api, repository)

        val state = vm.pageUiState.value as CharacterScreenUiState.Error
        assertEquals("Not found", state.message)
        assertFalse(state.isRetryable)
    }

    @Test
    fun `generic exception sets retryable Error`() = runTest(testDispatcher) {
        coEvery { api.getCharacters(any(), any()) } throws RuntimeException("Network error")

        val vm = CharacterScreenViewModel(api, repository)

        val state = vm.pageUiState.value as CharacterScreenUiState.Error
        assertEquals("Network error", state.message)
        assertTrue(state.isRetryable)
    }

    @Test
    fun `isSearching resets to false after fetch completes`() = runTest(testDispatcher) {
        coEvery { api.getCharacters(any(), any()) } returns makeResponse(listOf(makeCharacter()))

        val vm = CharacterScreenViewModel(api, repository)

        assertFalse(vm.isSearching.value)
    }

    // endregion

    // region loadNextPage

    @Test
    fun `loadNextPage appends characters`() = runTest(testDispatcher) {
        val page1 = listOf(makeCharacter(1))
        val page2 = listOf(makeCharacter(2))
        coEvery { api.getCharacters(page = 1, name = null) } returns makeResponse(page1, nextPage = "url")
        coEvery { api.getCharacters(page = 2, name = null) } returns makeResponse(page2)

        val vm = CharacterScreenViewModel(api, repository)
        vm.loadNextPage()

        val state = vm.pageUiState.value as CharacterScreenUiState.Success
        assertEquals((page1 + page2).toImmutableList(), state.characters)
    }

    @Test
    fun `loadNextPage is no-op when hasNextPage is false`() = runTest(testDispatcher) {
        val page1 = listOf(makeCharacter(1))
        coEvery { api.getCharacters(page = 1, name = null) } returns makeResponse(page1, nextPage = null)

        val vm = CharacterScreenViewModel(api, repository)
        vm.loadNextPage()

        coVerify(exactly = 1) { api.getCharacters(any(), any()) }
    }

    @Test
    fun `loadNextPage is no-op when state is Error`() = runTest(testDispatcher) {
        coEvery { api.getCharacters(any(), any()) } throws RuntimeException("error")

        val vm = CharacterScreenViewModel(api, repository)
        vm.loadNextPage()

        coVerify(exactly = 1) { api.getCharacters(any(), any()) }
    }

    @Test
    fun `loadNextPage sets paginationError on failure`() = runTest(testDispatcher) {
        coEvery { api.getCharacters(page = 1, name = null) } returns makeResponse(listOf(makeCharacter()), nextPage = "url")
        coEvery { api.getCharacters(page = 2, name = null) } throws RuntimeException("page 2 error")

        val vm = CharacterScreenViewModel(api, repository)
        vm.loadNextPage()

        assertEquals("page 2 error", vm.paginationError.value)
    }

    @Test
    fun `loadNextPage is no-op when paginationError is set`() = runTest(testDispatcher) {
        coEvery { api.getCharacters(page = 1, name = null) } returns makeResponse(listOf(makeCharacter()), nextPage = "url")
        coEvery { api.getCharacters(page = 2, name = null) } throws RuntimeException("error")

        val vm = CharacterScreenViewModel(api, repository)
        vm.loadNextPage() // sets paginationError
        vm.loadNextPage() // should be skipped

        coVerify(exactly = 2) { api.getCharacters(any(), any()) } // page 1 + page 2 attempt
    }

    @Test
    fun `isPaginating resets to false after loadNextPage`() = runTest(testDispatcher) {
        coEvery { api.getCharacters(page = 1, name = null) } returns makeResponse(listOf(makeCharacter()), nextPage = "url")
        coEvery { api.getCharacters(page = 2, name = null) } returns makeResponse(listOf(makeCharacter(2)))

        val vm = CharacterScreenViewModel(api, repository)
        vm.loadNextPage()

        assertFalse(vm.isPaginating.value)
    }

    // endregion

    // region retry

    @Test
    fun `retry from Error state re-fetches`() = runTest(testDispatcher) {
        coEvery { api.getCharacters(any(), any()) } throws RuntimeException("first fail")
        val vm = CharacterScreenViewModel(api, repository)
        assertTrue(vm.pageUiState.value is CharacterScreenUiState.Error)

        coEvery { api.getCharacters(any(), any()) } returns makeResponse(listOf(makeCharacter()))
        vm.retry()

        assertTrue(vm.pageUiState.value is CharacterScreenUiState.Success)
    }

    @Test
    fun `retry from Loading state is no-op`() = runTest(testDispatcher) {
        val dispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(dispatcher)
        coEvery { api.getCharacters(any(), any()) } coAnswers {
            kotlinx.coroutines.delay(10000)
            makeResponse(listOf(makeCharacter()))
        }

        val vm = CharacterScreenViewModel(api, repository)
        assertEquals(CharacterScreenUiState.Loading, vm.pageUiState.value)

        vm.retry()
        advanceUntilIdle()

        // Only one real fetch completes (the initial one); retry was no-op
        coVerify(exactly = 1) { api.getCharacters(any(), any()) }
    }

    @Test
    fun `retry from Success state clears paginationError and loads next page`() = runTest(testDispatcher) {
        coEvery { api.getCharacters(page = 1, name = null) } returns makeResponse(listOf(makeCharacter()), nextPage = "url")
        coEvery { api.getCharacters(page = 2, name = null) } throws RuntimeException("error")

        val vm = CharacterScreenViewModel(api, repository)
        vm.loadNextPage()
        assertEquals("error", vm.paginationError.value)

        coEvery { api.getCharacters(page = 2, name = null) } returns makeResponse(listOf(makeCharacter(2)))
        vm.retry()

        assertNull(vm.paginationError.value)
        val state = vm.pageUiState.value as CharacterScreenUiState.Success
        assertEquals(2, state.characters.size)
    }

    // endregion

    // region search

    @Test
    fun `onSearchQueryChanged updates searchQuery`() = runTest(testDispatcher) {
        coEvery { api.getCharacters(any(), any()) } returns makeResponse(emptyList())

        val vm = CharacterScreenViewModel(api, repository)
        vm.onSearchQueryChanged("Rick")

        assertEquals("Rick", vm.searchQuery.value)
    }

    @Test
    fun `search is debounced and triggers fetch after 1000ms`() = runTest(testDispatcher) {
        val dispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(dispatcher)
        coEvery { api.getCharacters(any(), any()) } returns makeResponse(emptyList())

        val vm = CharacterScreenViewModel(api, repository)
        advanceUntilIdle() // complete initial fetch

        vm.onSearchQueryChanged("R")
        vm.onSearchQueryChanged("Ri")
        vm.onSearchQueryChanged("Ric")

        advanceTimeBy(999)
        // debounce not yet fired — still only the initial fetch
        coVerify(exactly = 1) { api.getCharacters(any(), any()) }

        advanceTimeBy(2) // cross 1000ms
        advanceUntilIdle()

        coVerify(exactly = 2) { api.getCharacters(any(), any()) }
        coVerify { api.getCharacters(page = 1, name = "Ric") }
    }

    @Test
    fun `clearSearch resets query and fetches without filter`() = runTest(testDispatcher) {
        coEvery { api.getCharacters(any(), any()) } returns makeResponse(emptyList())

        val vm = CharacterScreenViewModel(api, repository)
        vm.clearSearch()

        coVerify { api.getCharacters(page = 1, name = null) }
        assertEquals("", vm.searchQuery.value)
    }

    // endregion

    // region rate limiting

    @Test
    fun `retryOnRateLimit uses Retry-After header delay`() = runTest(testDispatcher) {
        val dispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(dispatcher)

        val retryAfterSeconds = 5L
        var callCount = 0
        coEvery { api.getCharacters(any(), any()) } coAnswers {
            callCount++
            if (callCount == 1) throw RateLimitException(retryAfterSeconds)
            else makeResponse(listOf(makeCharacter()))
        }

        val vm = CharacterScreenViewModel(api, repository)
        advanceTimeBy((retryAfterSeconds * 1000L) + 100)
        advanceUntilIdle()

        assertTrue(vm.pageUiState.value is CharacterScreenUiState.Success)
        coVerify(exactly = 2) { api.getCharacters(any(), any()) }
    }

    @Test
    fun `retryOnRateLimit uses exponential backoff when no Retry-After`() = runTest(testDispatcher) {
        val dispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(dispatcher)

        var callCount = 0
        coEvery { api.getCharacters(any(), any()) } coAnswers {
            callCount++
            if (callCount <= 2) throw RateLimitException(retryAfterSeconds = null)
            else makeResponse(listOf(makeCharacter()))
        }

        val vm = CharacterScreenViewModel(api, repository)
        // After 2 rate limit failures the backoff is up to 2s + 4s = 6s (before jitter)
        // Advance well past the max possible delay for 2 retries
        advanceTimeBy(15000)
        advanceUntilIdle()

        assertTrue(vm.pageUiState.value is CharacterScreenUiState.Success)
        coVerify(exactly = 3) { api.getCharacters(any(), any()) }
    }

    @Test
    fun `retryOnRateLimit throws after MAX_RATE_LIMIT_RETRIES exhausted`() = runTest(testDispatcher) {
        val dispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(dispatcher)

        coEvery { api.getCharacters(any(), any()) } throws RateLimitException(retryAfterSeconds = 1L)

        val vm = CharacterScreenViewModel(api, repository)
        // 1 initial + 4 retries = 5 calls (throws before attempting a 5th retry)
        advanceTimeBy(10_000)
        advanceUntilIdle()

        assertTrue(vm.pageUiState.value is CharacterScreenUiState.Error)
        coVerify(exactly = 5) { api.getCharacters(any(), any()) }
    }

    // endregion
}
