package com.example.codingchallenge.api.remote

class NotFoundException(message: String) : Exception(message)
class RateLimitException(val retryAfterSeconds: Long? = null) : Exception("Rate limit exceeded")
