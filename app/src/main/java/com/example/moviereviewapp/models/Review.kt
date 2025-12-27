package com.example.moviereviewapp.models

data class Review(
    val id: String? = null,
    val movieId: String? = null,
    val author: String? = null,
    val rating: Float = 0.0f,
    val text: String? = null
)
