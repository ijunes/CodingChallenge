package com.example.codingchallenge.characters.ui

import com.example.codingchallenge.api.model.Character
import kotlinx.collections.immutable.ImmutableList

sealed interface CharacterScreenUiState {
    data object Loading : CharacterScreenUiState
    data class Success(val characters: ImmutableList<Character>) : CharacterScreenUiState
    data class Error(val message: String, val isRetryable: Boolean = true) : CharacterScreenUiState
}
