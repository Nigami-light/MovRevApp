package com.example.moviereviewapp.models

data class Movie(
    val id: String? = null,
    val title: String? = null,
    val description: String? = null,
    val genre: String? = null,
    val releaseYear: Int = 0,
    val averageRating: Float = 0.0f
) {
    // Конструктор без аргументов для Firebase
    constructor() : this(null, null, null, null, 0, 0.0f)
}
