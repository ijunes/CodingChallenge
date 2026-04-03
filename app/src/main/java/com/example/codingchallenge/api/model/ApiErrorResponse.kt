package com.example.codingchallenge.api.model

import kotlinx.serialization.Serializable

@Serializable
data class ApiErrorResponse(val error: String)
