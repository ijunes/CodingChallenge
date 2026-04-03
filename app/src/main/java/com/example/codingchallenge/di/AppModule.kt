package com.example.codingchallenge.di

import com.example.codingchallenge.api.CharacterRepository
import com.example.codingchallenge.api.remote.CharactersApi
import com.example.codingchallenge.api.remote.CharactersApiImpl
import com.example.codingchallenge.api.CharacterRepositoryImpl
import com.example.codingchallenge.characters.ui.CharacterScreenViewModel
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.logging.LogLevel
import io.ktor.client.plugins.logging.Logging
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val networkModule = module {
    single {
        HttpClient(OkHttp) {
            expectSuccess = false
            install(Logging) {
                level = LogLevel.INFO
            }
            install(ContentNegotiation) {
                json(Json { ignoreUnknownKeys = true })
            }
        }
    }
    single<CharactersApi> { CharactersApiImpl(get()) }
}

val viewModelModule = module {
    single<CharacterRepository> { CharacterRepositoryImpl() }
    viewModel { CharacterScreenViewModel(get(), get()) }
}
