package com.example.gmapdemo.bean

data class PlaylistResponse(
    val data: List<Track>,
    val total: Int,
    val next: String?
)