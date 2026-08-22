package com.company.attendance

data class City(
    val id: String, 
    val name: String, 
    val workerCount: Int,
    val presentCount: Int = 0,
    val isSynced: Boolean = false,
    val assistantId: String,
    val assistantUsername: String,
    var assistantStatus: String
)
