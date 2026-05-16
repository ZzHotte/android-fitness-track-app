package com.example.gmapdemo.ui.record

import android.annotation.SuppressLint
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.MenuItem
import android.widget.Button
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.bumptech.glide.Glide
import com.example.gmapdemo.R
import com.example.gmapdemo.bean.TrackData
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.MapView
import com.google.android.gms.maps.OnMapReadyCallback
import com.google.android.gms.maps.model.*
import com.google.firebase.firestore.EventListener
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import java.text.SimpleDateFormat
import java.util.Locale

class TrackDetailActivity : AppCompatActivity(), OnMapReadyCallback {

    private lateinit var firestore: FirebaseFirestore
    private lateinit var mapView: MapView
    private var googleMap: GoogleMap? = null

    private val MAP_VIEW_BUNDLE_KEY = "MapViewBundleKey"
    private var trackListenerRegistration: ListenerRegistration? = null
    private var polyline: Polyline? = null
    private val pathPoints = mutableListOf<LatLng>()
    private var currentPathIndex = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_track_detail)

        // Set up ActionBar
        supportActionBar?.apply {
            setDisplayHomeAsUpEnabled(true)  // Show back button
            title = "Track Details"
        }

        firestore = FirebaseFirestore.getInstance()

        // Initialize MapView
        var mapViewBundle: Bundle? = savedInstanceState?.getBundle(MAP_VIEW_BUNDLE_KEY)
        mapView = findViewById(R.id.mapView)
        mapView.onCreate(mapViewBundle)
        mapView.getMapAsync(this)

        // Fetch track data or start real-time updates if needed
        intent.getStringExtra("trackId")?.let { trackId ->
            fetchTrackData(trackId)
            if (intent.getBooleanExtra("isFromMemberList", false)) {
                startRealtimeLocationUpdates(trackId)
            }
        }

        // Return to previous activity
        findViewById<ImageButton>(R.id.buttonBack).setOnClickListener { finish() }
    }

    private fun fetchTrackData(trackId: String) {
        firestore.collection("tracks")
            .document(trackId)
            .get()
            .addOnSuccessListener { document ->
                if (document.exists()) {
                    val track = document.toObject(TrackData::class.java)
                    track?.let {
                        displayTrackDetails(it)
                        drawTrackOnMap(it)
                    } ?: Toast.makeText(this, "Unable to parse trajectory data", Toast.LENGTH_SHORT)
                        .show()
                } else {
                    Toast.makeText(this, "Track does not exist", Toast.LENGTH_SHORT).show()
                }
            }
            .addOnFailureListener { exception ->
                Toast.makeText(
                    this,
                    "Failed to obtain trajectory data: ${exception.message}",
                    Toast.LENGTH_SHORT
                )
                    .show()
                Log.e("TrackDetailActivity", "Error fetching track data", exception)
            }
    }

    private fun displayTrackDetails(track: TrackData) {
        // Set distance, speed, and calories with two decimal places
        findViewById<TextView>(R.id.tvDistance).text = "%.2f".format(track.distance)
        findViewById<TextView>(R.id.tvAcceleration).text = "%.1f km/h".format(track.averageSpeed)
        findViewById<TextView>(R.id.tvCalories).text = "%.2f".format(track.caloriesBurned)

        // Format and set time
        val dateFormat = SimpleDateFormat("MM-dd HH:mm", Locale.getDefault())
        findViewById<TextView>(R.id.tvTime).text =
            "Time: ${dateFormat.format(track.startTime.toDate())}"
    }

    private fun drawTrackOnMap(track: TrackData) {
        if (track.path.isNotEmpty()) {
            pathPoints.clear()
            track.path.forEach { geoPoint ->
                pathPoints.add(LatLng(geoPoint.latitude, geoPoint.longitude))
            }
            currentPathIndex = pathPoints.size

            // Draw polyline for the track
            polyline = googleMap?.addPolyline(
                PolylineOptions()
                    .width(10f)
                    .color(ContextCompat.getColor(this, R.color.purple_500))
                    .geodesic(true)
                    .addAll(pathPoints)
            )

            // Center the camera to show the whole track
            if (pathPoints.isNotEmpty()) {
                val bounds = LatLngBounds.builder().apply {
                    pathPoints.forEach { include(it) }
                }.build()
                googleMap?.animateCamera(CameraUpdateFactory.newLatLngBounds(bounds, 100))
            }

            // Add markers for photos
            track.photos.forEach { photo ->
                googleMap?.addMarker(
                    MarkerOptions()
                        .position(LatLng(photo.latitude, photo.longitude))
                        .title("Photo")
                        .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_AZURE))
                )?.tag = photo.photoUrl
            }

            // Handle marker click events
            googleMap?.setOnMarkerClickListener { marker ->
                (marker.tag as? String)?.let { showPhotoDialog(it) }
                true
            }
        }
    }

    @SuppressLint("MissingInflatedId")
    private fun showPhotoDialog(photoUrl: String) {
        AlertDialog.Builder(this).apply {
            setTitle("Photo")
            val linearLayout =
                LinearLayout(this@TrackDetailActivity).apply { orientation = LinearLayout.VERTICAL }
            val imageView = ImageView(this@TrackDetailActivity).apply {
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, 800
                ).apply { setMargins(16, 16, 16, 16) }
                scaleType = ImageView.ScaleType.CENTER_CROP
            }
            Glide.with(this@TrackDetailActivity).load(photoUrl).into(imageView)
            linearLayout.addView(imageView)
            setView(linearLayout)
            setPositiveButton("Close") { dialog, _ -> dialog.dismiss() }
        }.show()
    }

    override fun onMapReady(map: GoogleMap) {
        googleMap = map
    }

    // MapView lifecycle methods
    override fun onStart() {
        super.onStart(); mapView.onStart()
    }

    override fun onResume() {
        super.onResume(); mapView.onResume()
    }

    override fun onPause() {
        mapView.onPause(); super.onPause()
    }

    override fun onStop() {
        mapView.onStop(); super.onStop()
    }

    override fun onDestroy() {
        mapView.onDestroy(); super.onDestroy()
    }

    override fun onLowMemory() {
        super.onLowMemory(); mapView.onLowMemory()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        var mapViewBundle = outState.getBundle(MAP_VIEW_BUNDLE_KEY) ?: Bundle().also {
            outState.putBundle(MAP_VIEW_BUNDLE_KEY, it)
        }
        mapView.onSaveInstanceState(mapViewBundle)
    }

    // Handle back button in ActionBar
    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            android.R.id.home -> {
                finish(); true
            }

            else -> super.onOptionsItemSelected(item)
        }
    }

    private var currentMarker: Marker? = null
    private fun drawRealtimeUpdateOnMap(newLatLng: LatLng) {
        pathPoints.add(newLatLng)
        currentPathIndex++

        // Update polyline and move camera
        polyline?.points = pathPoints
        googleMap?.let { map ->
            map.animateCamera(CameraUpdateFactory.newLatLngZoom(newLatLng, 15f))
            currentMarker?.remove()
            currentMarker = map.addMarker(
                MarkerOptions()
                    .position(newLatLng)
                    .title("Current Position")
                    .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_RED))
            )
        }
    }

    private fun startRealtimeLocationUpdates(trackId: String) {
        // Real-time Firestore listener for track updates
        trackListenerRegistration = firestore.collection("tracks")
            .document(trackId)
            .addSnapshotListener(EventListener { snapshot, error ->
                if (error != null) {
                    Log.w("TrackDetailActivity", "Listen failed.", error)
                    return@EventListener
                }

                snapshot?.takeIf { it.exists() }?.toObject(TrackData::class.java)
                    ?.let { updatedTrack ->
                        updateStatsOnPage(
                            updatedTrack.distance,
                            updatedTrack.caloriesBurned,
                            updatedTrack.averageSpeed
                        )
                        val updatedPathPoints =
                            updatedTrack.path.map { LatLng(it.latitude, it.longitude) }
                        if (updatedPathPoints.size > pathPoints.size) {
                            updatedPathPoints.subList(pathPoints.size, updatedPathPoints.size)
                                .forEach {
                                    drawRealtimeUpdateOnMap(it)
                                }
                        }
                    }
            })
    }

    // Update distance, calories, and average speed
    private fun updateStatsOnPage(distance: Double, caloriesBurned: Double, averageSpeed: Double) {
        findViewById<TextView>(R.id.tvDistance).text = "Distance: %.2f km".format(distance)
        findViewById<TextView>(R.id.tvAcceleration).text =
            "Average Speed: %.2f km/h".format(averageSpeed)
        findViewById<TextView>(R.id.tvCalories).text = "Calories: %.2f kcal".format(caloriesBurned)
    }
}