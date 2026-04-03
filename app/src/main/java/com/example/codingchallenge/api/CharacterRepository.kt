package com.example.codingchallenge.api

import com.example.codingchallenge.api.model.Character

interface CharacterRepository {
    fun store(incoming: List<Character>)
    fun get(id: Int): Character?
}