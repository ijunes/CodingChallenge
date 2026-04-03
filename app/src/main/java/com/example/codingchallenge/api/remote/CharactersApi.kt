package com.example.codingchallenge.api.remote

import com.example.codingchallenge.api.model.CharacterResponse

interface CharactersApi {
    suspend fun getCharacters(page: Int = 1, name: String?): CharacterResponse
}
