package com.example.codingchallenge.characters.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.codingchallenge.api.model.Character
import com.example.codingchallenge.characters.ui.components.CharacterCard
import com.example.codingchallenge.characters.ui.components.SearchField
import com.example.codingchallenge.ui.theme.CodingChallengeTheme
import org.koin.androidx.compose.koinViewModel

private val CardModifier = Modifier.padding(4.dp)

@Composable
fun CharacterListScreen(
    onCharacterClick: (Character) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: CharacterScreenViewModel = koinViewModel()
) {
    val pageUiState by viewModel.pageUiState.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val isSearching by viewModel.isSearching.collectAsState()

    val gridState = rememberLazyGridState()

    LaunchedEffect(gridState) {
        snapshotFlow {
            val lastVisible = gridState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1
            val total = gridState.layoutInfo.totalItemsCount
            total > 0 && lastVisible >= total - 4
        }
            .distinctUntilChanged()
            .filter { it }
            .collect { viewModel.loadNextPage() }
    }

    val focusManager = LocalFocusManager.current
    val density = LocalDensity.current
    val imeInsets = WindowInsets.ime

    LaunchedEffect(Unit) {
        snapshotFlow { imeInsets.getBottom(density) }
            .distinctUntilChanged()
            .filter { it == 0 }
            .collect { focusManager.clearFocus() }
    }

    Column(modifier = modifier.fillMaxSize()) {
        SearchField(
            query = searchQuery,
            onQueryChange = viewModel::onSearchQueryChanged,
            onClearQuery = viewModel::clearSearch,
            isSearching = isSearching
        )

        when (val state = pageUiState) {
            CharacterScreenUiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            is CharacterScreenUiState.Error -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(text = state.message)
                        if (state.isRetryable) {
                            Button(onClick = viewModel::retry) { Text("Retry") }
                        }
                    }
                }
            }
            is CharacterScreenUiState.Success -> {
                val isPaginating by viewModel.isPaginating.collectAsState()
                val paginationError by viewModel.paginationError.collectAsState()
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 160.dp),
                    state = gridState,
                    contentPadding = PaddingValues(8.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(state.characters, key = { it.id }, contentType = { "character" }) { character ->
                        CharacterCard(
                            character = character,
                            onClick = { onCharacterClick(character) },
                            modifier = CardModifier
                        )
                    }

                    if (isPaginating) {
                        item(key = "pagination_spinner", span = { GridItemSpan(maxLineSpan) }) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator()
                            }
                        }
                    }

                    if (paginationError != null) {
                        item(key = "retry_button", span = { GridItemSpan(maxLineSpan) }) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Button(onClick = viewModel::retry) { Text("Retry") }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun CharacterListScreenPreview() {
    CodingChallengeTheme {
        CharacterListScreen(onCharacterClick = {})
    }
}
