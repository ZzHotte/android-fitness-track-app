package com.example.gmapdemo.ui.member

import android.content.Intent
import android.content.res.Configuration
import android.os.Bundle
import android.os.Handler
import android.util.Log
import android.view.MenuItem
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.gmapdemo.adapter.TrackAdapter
import com.example.gmapdemo.bean.PhotoData
import com.example.gmapdemo.bean.TrackData
import com.example.gmapdemo.databinding.ActivityRecordBinding
import com.example.gmapdemo.ui.record.TrackDetailActivity
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.GeoPoint
import com.google.firebase.firestore.Query

import java.util.Date

class MemberRecordActivity : AppCompatActivity() {

    private lateinit var binding: ActivityRecordBinding


    private lateinit var firestore: FirebaseFirestore
    private lateinit var auth: FirebaseAuth
    private lateinit var trackAdapter: TrackAdapter
    private val trackList = mutableListOf<TrackData>()


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityRecordBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val actionBar = supportActionBar
        if (actionBar != null) {
            actionBar.setDisplayHomeAsUpEnabled(true)
            actionBar.title = "Member Record"
        }

        // Initialize Firebase
        firestore = FirebaseFirestore.getInstance()
        auth = FirebaseAuth.getInstance()

        // Set RecyclerView
        trackAdapter = TrackAdapter(trackList) { track ->
            val intent = Intent(this, TrackDetailActivity::class.java)
            intent.putExtra("trackId", track.documentId)
            intent.putExtra("isFromMemberList",true)
            startActivity(intent)
        }

        binding.recyclerView.apply {
            layoutManager = LinearLayoutManager(this@MemberRecordActivity)
            adapter = trackAdapter
        }

        binding.buttonBack.setOnClickListener {
            finish()
        }

        val nightModeFlags = resources.configuration.uiMode and
                Configuration.UI_MODE_NIGHT_MASK

        val arrowColor = when (nightModeFlags) {
            Configuration.UI_MODE_NIGHT_YES -> ContextCompat.getColor(this, android.R.color.white)
            Configuration.UI_MODE_NIGHT_NO -> ContextCompat.getColor(this, android.R.color.black)
            else -> ContextCompat.getColor(this, android.R.color.black)
        }
        binding.buttonBack.setColorFilter(arrowColor)

         fetchTracks()
        // [Testing Purpose] Simulated data
        // generateFetchTracks()
    }




    private fun generateFetchTracks() {
        // Simulated data
        val simulatedTracks = listOf(
            TrackData(
                documentId = "1",
                userId = "userId1",
                startTime = Timestamp(Date(2024 - 1900, 9, 20, 10, 0)),
                endTime = Timestamp(Date(2024 - 1900, 9, 20, 11, 0)),
                distance = 5.0,
                caloriesBurned = 300.0,
                averageSpeed = 10.0,
                path = listOf(GeoPoint(37.4219983, -122.084), GeoPoint(37.4220, -122.0841)),
                photos = listOf(
                    PhotoData(
                        photoUrl = "https://upload.wikimedia.org/wikipedia/commons/4/47/PNG_transparency_demonstration_1.png",
                        latitude = 37.4219983,
                        longitude = -122.084
                    ),
                    PhotoData(
                        photoUrl = "https://upload.wikimedia.org/wikipedia/commons/6/6d/Windows_Settings_app_icon.png",
                        latitude = 37.4220,
                        longitude = -122.0841
                    )
                )
            ),
            TrackData(
                documentId = "2",
                userId = "userId1",
                startTime = Timestamp(Date(2024 - 1900, 9, 21, 12, 0)),
                endTime = Timestamp(Date(2024 - 1900, 9, 21, 13, 0)),
                distance = 3.0,
                caloriesBurned = 200.0,
                averageSpeed = 9.0,
                path = listOf(GeoPoint(37.4219983, -122.084), GeoPoint(37.4221, -122.0842)),
                photos = listOf(
                    PhotoData(
                        photoUrl = "https://upload.wikimedia.org/wikipedia/commons/e/ec/Free_image_5.jpg",
                        latitude = 37.4219983,
                        longitude = -122.084
                    )
                )
            ),
            TrackData(
                documentId = "3",
                userId = "userId1",
                startTime = Timestamp(Date(2024 - 1900, 9, 22, 14, 0)),
                endTime = Timestamp(Date(2024 - 1900, 9, 22, 15, 0)),
                distance = 6.5,
                caloriesBurned = 400.0,
                averageSpeed = 12.0,
                path = listOf(GeoPoint(37.4219983, -122.084), GeoPoint(37.4222, -122.0843)),
                photos = listOf(
                    PhotoData(
                        photoUrl = "https://upload.wikimedia.org/wikipedia/commons/b/b6/Image_created_with_a_mobile_phone.png",
                        latitude = 37.4219983,
                        longitude = -122.084
                    ),
                    PhotoData(
                        photoUrl = "https://upload.wikimedia.org/wikipedia/commons/3/3f/JPEG_example_flower.jpg",
                        latitude = 37.4222,
                        longitude = -122.0843
                    )
                )
            )
        )

        // Clear the existing list and add simulated data.
        trackList.clear()
        trackList.addAll(simulatedTracks)

        // Notify that the RecyclerView data has been updated.
        trackAdapter.notifyDataSetChanged()

    }




    private fun fetchTracks() {
            firestore.collection("tracks")
                .whereEqualTo("userId",intent.getStringExtra("userId") )
                .orderBy("startTime", Query.Direction.DESCENDING)
                .get()
                .addOnSuccessListener { result ->
                    trackList.clear()
                    for (document in result) {
                        val track = document.toObject(TrackData::class.java)
                        track.documentId = document.id
                        trackList.add(track)
                    }
                    trackAdapter.notifyDataSetChanged()
                }
                .addOnFailureListener { exception ->
                    Log.d("fetchTracks","" + exception.message)
                }
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            android.R.id.home -> {
                finish()
                true
            }

            else -> super.onOptionsItemSelected(item)
        }
    }
}