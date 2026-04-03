package com.example.codingchallenge.characters.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.codingchallenge.api.CharacterRepository
import com.example.codingchallenge.api.remote.CharactersApi
import com.example.codingchallenge.api.remote.NotFoundException
import com.example.codingchallenge.api.remote.RateLimitException
import kotlinx.collections.immutable.toImmutableList
import kotlin.random.Random
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch

@OptIn(FlowPreview::class)
class CharacterScreenViewModel(
    private val api: CharactersApi,
    private val repository: CharacterRepository
) : ViewModel() {

    private val _pageUiState = MutableStateFlow<CharacterScreenUiState>(CharacterScreenUiState.Loading)
    val pageUiState: StateFlow<CharacterScreenUiState> = _pageUiState.asStateFlow()

    private val _isPaginating = MutableStateFlow(false)
    val isPaginating: StateFlow<Boolean> = _isPaginating.asStateFlow()

    private val _paginationError = MutableStateFlow<String?>(null)
    val paginationError: StateFlow<String?> = _paginationError.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _isSearching = MutableStateFlow(false)
    val isSearching: StateFlow<Boolean> = _isSearching.asStateFlow()

    private var currentPage = 1
    private var hasNextPage = true
    private var lastFetchedQuery: String? = null

    private suspend fun <T> retryOnRateLimit(block: suspend () -> T): T {
        var attempt = 0
        while (true) {
            try {
                return block()
            } catch (e: RateLimitException) {
                if (++attempt >= MAX_RATE_LIMIT_RETRIES) throw e
                val delayMs = if (e.retryAfterSeconds != null) {
                    e.retryAfterSeconds * 1_000L
                } else {
                    val base = RATE_LIMIT_RETRY_DELAY_MS * (1L shl attempt)
                    val jitter = Random.nextLong(0, base / 2)
                    minOf(base + jitter, MAX_RATE_LIMIT_DELAY_MS)
                }
                delay(delayMs)
            }
        }
    }

    init {
        fetchCharacters()
        viewModelScope.launch {
            _searchQuery
                .drop(1)
                .debounce(1000)
                .distinctUntilChanged()
                .collect { query -> if (query != lastFetchedQuery) resetAndFetch(query) }
        }
    }

    fun onSearchQueryChanged(query: String) {
        _searchQuery.value = query
        _isSearching.value = true
    }

    fun clearSearch() {
        _searchQuery.value = ""
        resetAndFetch("")
    }

    private fun resetAndFetch(query: String) {
        lastFetchedQuery = query
        currentPage = 1
        hasNextPage = true
        fetchCharacters(query)
    }

    private fun fetchCharacters(query: String = _searchQuery.value) {
        viewModelScope.launch {
            try {
                val response = retryOnRateLimit {
                    api.getCharacters(page = currentPage, name = query.takeIf { it.isNotBlank() })
                }
                repository.store(response.results)
                _pageUiState.value = CharacterScreenUiState.Success(response.results.toImmutableList())
                hasNextPage = response.info.next != null
            } catch (e: NotFoundException) {
                _pageUiState.value = CharacterScreenUiState.Error(e.message ?: "Not found", isRetryable = false)
            } catch (e: Exception) {
                _pageUiState.value = CharacterScreenUiState.Error(e.message ?: "Something went wrong")
            } finally {
                _isSearching.value = false
            }
        }
    }

    fun retry() {
        when (_pageUiState.value) {
            is CharacterScreenUiState.Error -> fetchCharacters()
            is CharacterScreenUiState.Success -> {
                _paginationError.value = null
                loadNextPage()
            }
            CharacterScreenUiState.Loading -> Unit
        }
    }

    fun loadNextPage() {
        if (_pageUiState.value !is CharacterScreenUiState.Success) return
        if (!hasNextPage || _isPaginating.value || _paginationError.value != null) return
        viewModelScope.launch {
            _isPaginating.value = true
            _paginationError.value = null
            try {
                val currentState = _pageUiState.value as CharacterScreenUiState.Success
                val query = _searchQuery.value
                val nextPage = currentPage + 1
                val response = retryOnRateLimit {
                    api.getCharacters(page = nextPage, name = query.takeIf { it.isNotBlank() })
                }
                repository.store(response.results)
                currentPage = nextPage
                _pageUiState.value = CharacterScreenUiState.Success((currentState.characters + response.results).toImmutableList())
                hasNextPage = response.info.next != null
            } catch (e: Exception) {
                _paginationError.value = e.message
            } finally {
                _isPaginating.value = false
            }
        }
    }

    private companion object {
        const val MAX_RATE_LIMIT_RETRIES = 5
        const val RATE_LIMIT_RETRY_DELAY_MS = 2_000L
        const val MAX_RATE_LIMIT_DELAY_MS = 30_000L
    }
}
