package com.company.attendance

data class Assistant(
    val id: String,
    val username: String,
    val cityName: String,
    val cityId: String,
    val status: String // "active" or "blocked"
)
