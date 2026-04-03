package com.example.codingchallenge.api

import com.example.codingchallenge.api.model.Character

class CharacterRepositoryImpl: CharacterRepository {
    private val characters = HashMap<Int, Character>()

    override fun store(incoming: List<Character>) {
        incoming.forEach { characters[it.id] = it }
    }

    override fun get(id: Int): Character? = characters[id]
}
