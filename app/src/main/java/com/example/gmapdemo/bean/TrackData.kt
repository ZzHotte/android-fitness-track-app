package com.example.gmapdemo.bean;

import com.google.firebase.Timestamp
import com.google.firebase.firestore.GeoPoint

data class TrackData(
    var documentId: String = "",
    val userId: String = "",
    val startTime: Timestamp = Timestamp.now(),
    val endTime: Timestamp? = null,
    val distance: Double = 0.0,
    val caloriesBurned: Double = 0.0,
    val averageSpeed: Double = 0.0,
    val path: List<GeoPoint> = emptyList(),
    val photos: List<PhotoData> = listOf()
)