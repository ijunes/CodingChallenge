package com.example.codingchallenge.api.remote

import com.example.codingchallenge.api.model.ApiErrorResponse
import com.example.codingchallenge.api.model.CharacterResponse
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode

class CharactersApiImpl(private val httpClient: HttpClient) : CharactersApi {

    override suspend fun getCharacters(page: Int, name: String?): CharacterResponse {
        val response = httpClient.get(BASE_URL) {
            parameter(PARAM_PAGE, page)
            name?.let { parameter(PARAM_NAME, it) }
        }
        return when (response.status) {
            HttpStatusCode.TooManyRequests -> {
                val retryAfter = response.headers[HttpHeaders.RetryAfter]?.toLongOrNull()?.plus(1)
                throw RateLimitException(retryAfter)
            }
            HttpStatusCode.NotFound -> throw NotFoundException(response.body<ApiErrorResponse>().error)
            else -> response.body()
        }
    }

    companion object {
        private const val BASE_URL = "https://rickandmortyapi.com/api/character/"
        private const val PARAM_PAGE = "page"
        private const val PARAM_NAME = "name"
    }
}
