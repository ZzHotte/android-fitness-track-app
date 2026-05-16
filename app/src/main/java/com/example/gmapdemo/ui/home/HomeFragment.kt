package com.example.gmapdemo.ui.home

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.location.Location
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import androidx.fragment.app.Fragment

import android.os.Bundle
import android.os.Environment
import android.os.Handler
import android.os.SystemClock
import android.provider.MediaStore
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.bumptech.glide.Glide
import com.example.gmapdemo.LoginActivity
import com.example.gmapdemo.R
import com.example.gmapdemo.retrofit.RetrofitClient
import com.example.gmapdemo.bean.PhotoData
import com.example.gmapdemo.bean.PlaylistResponse
import com.example.gmapdemo.bean.Track
import com.example.gmapdemo.bean.TrackData
import com.example.gmapdemo.bean.User
import com.example.gmapdemo.databinding.FragmentMapsBinding
import com.example.gmapdemo.utils.MusicPlayerManager
import com.google.android.exoplayer2.Player
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices

import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.OnMapReadyCallback
import com.google.android.gms.maps.SupportMapFragment
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.MarkerOptions
import com.google.android.gms.maps.model.PolygonOptions
import com.google.android.gms.maps.model.Polyline
import com.google.android.gms.maps.model.PolylineOptions
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.GeoPoint
import com.google.firebase.storage.FirebaseStorage
import java.io.File
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response



class HomeFragment : Fragment(), SensorEventListener {

    private var _binding: FragmentMapsBinding? = null

    // This property is only valid between onCreateView and
    // onDestroyView.
    private val binding get() = _binding!!

    private lateinit var mMap: GoogleMap
    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private lateinit var locationCallback: LocationCallback
    private var polyline: Polyline? = null
    private val pathPoints = mutableListOf<LatLng>()

    private var isTracking = false
    private var startTime: Long = 0
    private var totalDistance: Double = 0.0 // Unit: kilometers
    private var previousLocation: Location? = null

    private lateinit var firestore: FirebaseFirestore
    private lateinit var trackData: TrackData
    private lateinit var storage: FirebaseStorage
    private val photoList = mutableListOf<PhotoData>() // Store photo URL and coordinates

    private var currentPhotoPath: String = ""

    private var userWeight = 70.0 // Replace with actual user weight (kg)

    private lateinit var handler: Handler
    private lateinit var timeUpdater: Runnable

    private var currentTrackId: String? = null

    //Accelerometer
    private lateinit var sensorManager: SensorManager
    private var accelerometer: Sensor? = null


    //Music Player
    private lateinit var musicPlayerManager: MusicPlayerManager
    private var playlist: List<Track> = listOf()
    private var currentTrackIndex: Int = -1

    private lateinit var mediaPlayer: MediaPlayer
    private val fallThreshold = 25.0
    private val stillnessThreshold = 1.5
    private val stillnessTime = 1000L
    private var lastFallTime: Long = 0

    // Alarms and Timers.
    private var alertDialog: AlertDialog? = null
    private val alertTimeout = 20_000L // 20-second countdown

    private val requestCameraPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val deniedPermissions = permissions.filter { !it.value }.keys
        if (deniedPermissions.isEmpty()) {
            // All permissions have been granted, perform the relevant operations.
            Toast.makeText(requireContext(), "Permission Granted", Toast.LENGTH_SHORT).show()
            dispatchTakePictureIntent()
        } else {
            // Permission denied, prompt the user that the related function is unavailable.
            Toast.makeText(requireContext(), "Permission denied, some functions will be unavailable.", Toast.LENGTH_SHORT).show()
        }
    }


    private val callback = OnMapReadyCallback { googleMap ->
        mMap = googleMap
        // Check location permissions
        if (ContextCompat.checkSelfPermission(
                requireContext(),
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
        ) {
            startLocationUpdates()
        } else {
            // Request permission
            requestPermissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentMapsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val mapFragment = childFragmentManager.findFragmentById(R.id.map) as SupportMapFragment?
        mapFragment?.getMapAsync(callback)

        // Initialize position client
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(requireActivity())

        // Initial Firestore
        firestore = FirebaseFirestore.getInstance()
        storage = FirebaseStorage.getInstance()

        // Initialise Accelerometer Sensor
        sensorManager = requireContext().getSystemService(Context.SENSOR_SERVICE) as SensorManager
        accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        if (accelerometer == null) {
            Toast.makeText(requireContext(), "Accelerometer sensor not available", Toast.LENGTH_SHORT).show()
        }

        musicPlayerManager = MusicPlayerManager(requireContext())

        // initialise alarm sound
        mediaPlayer = MediaPlayer.create(requireContext(), R.raw.alarm_sound)

        binding.btnPlayStop.setOnClickListener {
            toggleTracking()
        }
        binding.btnCamera.setOnClickListener{
            if (isTracking) {
                val result = checkAndRequestPermissions()
                if (result) {
                    dispatchTakePictureIntent()
                }
            } else {
                Toast.makeText(requireContext(), "Please start tracking first", Toast.LENGTH_SHORT).show()
            }
        }

        // Set up button click event
        binding.btnMusic.setOnClickListener {
            togglePlayPause()
        }

/*        binding.buttonNext.setOnClickListener {
            playNextTrack()
        }

        binding.buttonPrev.setOnClickListener {
            playPrevTrack()
        }*/

        // Get playlist
        fetchPlaylist()

        // Add ExoPlayer listener
        musicPlayerManager.addListener(playerListener)

        loadUserProfile()

        handler = Handler(requireActivity().mainLooper)
        timeUpdater = object : Runnable {
            override fun run() {
                if (isTracking) {
                    updateElapsedTime()
                    handler.postDelayed(this, 1000) // Update every second
                }
            }
        }

    }
    private fun fetchPlaylist() {
        val call = RetrofitClient.instance.search("running")
        call.enqueue(object : Callback<PlaylistResponse> {
            override fun onResponse(call: Call<PlaylistResponse>, response: Response<PlaylistResponse>) {
                if (response.isSuccessful) {
                    val playlistResponse = response.body()
                    playlistResponse?.let {
                        playlist = it.data
                        if (playlist.isNotEmpty()) {
                            // Auto-play the first song
                            if (isTracking){
                                playTrack(0)
                            }
                        }
                    }
                } else {
                    Toast.makeText(requireContext(), "Failed to get playlist: ${response.code()}", Toast.LENGTH_SHORT).show()
                }
            }

            override fun onFailure(call: Call<PlaylistResponse>, t: Throwable) {
                Toast.makeText(requireContext(), "Failed to get playlist: ${t.message}", Toast.LENGTH_SHORT).show()
            }
        })
    }

    private fun playTrack(index: Int) {
        if (index in playlist.indices) {
            currentTrackIndex = index
            val track = playlist[index]
            musicPlayerManager.play(track.preview)
            // updateCurrentTrackInfo(track)
            updatePlayPauseButton(true)
            Toast.makeText(requireContext(), "Now Playing: ${track.title}", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(requireContext(), "No more songs", Toast.LENGTH_SHORT).show()
        }
    }

    private fun togglePlayPause() {
        if (currentTrackIndex == -1) {
            // If there is no currently playing track, play the first one in the playlist.
            if (playlist.isNotEmpty()) {
                playTrack(0)
            } else {
                Toast.makeText(requireContext(), "Playlist is empty", Toast.LENGTH_SHORT).show()
            }
        } else {
            if (musicPlayerManager.isPlaying()) {
                musicPlayerManager.pause()
                updatePlayPauseButton(false)
                Toast.makeText(requireContext(), "Pause playback", Toast.LENGTH_SHORT).show()
            } else {
                musicPlayerManager.resume()
                updatePlayPauseButton(true)
                Toast.makeText(requireContext(), "Continue Playing", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun playNextTrack() {
        if (currentTrackIndex + 1 < playlist.size) {
            playTrack(currentTrackIndex + 1)
        } else {
            Toast.makeText(requireContext(), "It's the last one", Toast.LENGTH_SHORT).show()
        }
    }

    private fun playPrevTrack() {
        if (currentTrackIndex - 1 >= 0) {
            playTrack(currentTrackIndex - 1)
        } else {
            Toast.makeText(requireContext(), "Already the first", Toast.LENGTH_SHORT).show()
        }
    }

/*
    private fun updateCurrentTrackInfo(track: Track) {
        binding.textTitleCurrent.text = track.title
        binding.textArtistCurrent.text = track.artist.name
        Glide.with(this)
            .load(track.album.cover)
            .into(binding.imageCoverCurrent)
    }
*/

    private fun updatePlayPauseButton(isPlaying: Boolean) {
        if (isPlaying) {
            binding.btnMusic.setImageResource(R.drawable.ic_pause)
        } else {
            binding.btnMusic.setImageResource(R.drawable.music)
        }
    }

    private val playerListener = object : Player.Listener {
        override fun onPlaybackStateChanged(state: Int) {
            if (state == Player.STATE_ENDED) {
                // end play next song
                playNextTrack()
            }
        }

        override fun onPlayerError(error: com.google.android.exoplayer2.PlaybackException) {
            Toast.makeText(requireContext(), "Playback Error: ${error.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun updateElapsedTime() {
        val elapsedTime = System.currentTimeMillis() - startTime
        val seconds = (elapsedTime / 1000) % 60
        val minutes = (elapsedTime / (1000 * 60) % 60)
        val hours = (elapsedTime / (1000 * 60 * 60))
        binding.tvTime.text = "%02d:%02d:%02d".format(hours, minutes, seconds)
    }

    // Create ActivityResultLauncher
    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted: Boolean ->
        if (isGranted) {
            // Permission granted, execute relevant actions
            startLocationUpdates()
        } else {
            // Permission denied, display prompt message
            Toast.makeText(
                requireContext(),
                "Location permission denied. Some features will not be available.",
                Toast.LENGTH_SHORT
            ).show()
        }
    }
    
    @SuppressLint("MissingPermission")
    private fun initLocation() {
        // Enable my location layer
        mMap.isMyLocationEnabled = true
        // Get current location
        fusedLocationClient.lastLocation
            .addOnSuccessListener { location ->
                if (location != null) {
                    val userLatLng = LatLng(location.latitude, location.longitude)
                    mMap.moveCamera(CameraUpdateFactory.newLatLngZoom(userLatLng, 17f))
                    // Add a marker at the current location.
                    mMap.addMarker(
                        MarkerOptions()
                            .position(userLatLng)
                            .title("")
                    )
                } else {
                    Toast.makeText(requireContext(), "Unable to get current location.", Toast.LENGTH_SHORT).show()
                }
            }
            .addOnFailureListener { e ->
                Toast.makeText(requireContext(), "Failed to get location: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }

    @SuppressLint("MissingPermission")
    private fun startLocationUpdates() {
        initLocation() //Get the location once first.

        // Create LocationRequest
        val locationRequest = LocationRequest.create().apply {
            interval = 5000 // Update interval, unit: milliseconds
            fastestInterval = 2000 // Fastest update interval, unit: milliseconds
            priority = LocationRequest.PRIORITY_HIGH_ACCURACY
        }

        // Create LocationCallback
        locationCallback = object : LocationCallback() {
            override fun onLocationResult(locationResult: LocationResult) {
                for (location in locationResult.locations) {
                    updateLocationOnMap(location)
                }
            }
        }
        // Start position update
        fusedLocationClient.requestLocationUpdates(
            locationRequest,
            locationCallback,
            requireActivity().mainLooper
        )
    }

    private fun updateLocationOnMap(location: Location) {
        val currentLatLng = LatLng(location.latitude, location.longitude)
//        pathPoints.add(currentLatLng)

        if (isTracking) {
            pathPoints.add(currentLatLng) // to resolve multiple markers issue
            // Calculate distance
            previousLocation?.let {
                val distance = it.distanceTo(location) / 1000.0 // Convert to kilometers
                totalDistance += distance
                binding.tvDistance.text = "%.2f km".format(totalDistance)
            }
            previousLocation = location

            // Calculate elapsed time
            val elapsedTime = System.currentTimeMillis() - startTime

            // Calculate average speed
            val hoursElapsed = elapsedTime / (1000.0 * 60 * 60)
            val averageSpeed = if (hoursElapsed > 0) totalDistance / hoursElapsed else 0.0
            binding.tvAcceleration.text = "%.2f km/h".format(averageSpeed)

            // Based on average speed, select MET value
            val met = when {
                averageSpeed < 5 -> 3.3 // Walk
                averageSpeed < 8 -> 6.0 // Jog
                averageSpeed < 12 -> 8.0 // Run
                else -> 10.0 // High intensity running or other high intensity activities
            }

            // Calculate activity time (hours)
            val activityTimeHours = hoursElapsed

            // Calculate calories
            val caloriesBurned = met * userWeight * activityTimeHours
            binding.tvCalories.text = "%.2f kcal".format(caloriesBurned)

            val summaryData = hashMapOf(
                "distance" to totalDistance,
                "averageSpeed" to averageSpeed,
                "caloriesBurned" to caloriesBurned,
                "path" to com.google.firebase.firestore.FieldValue.arrayUnion(
                    GeoPoint(location.latitude, location.longitude)
                ),
            )

            // Update path array in FireStore
            currentTrackId?.let { trackId ->
                firestore.collection("tracks")
                    .document(trackId)
                    .update(summaryData)
                    .addOnSuccessListener {
                        Log.d("HomeFragment", "The position has been added to the path array.")
                    }
                    .addOnFailureListener { e ->
                        Log.w("HomeFragment", "Failed to add location to the path array.", e)
                    }}
        }

        // Update Polyline
        if (polyline == null) {
            // Initialize Polyline
            val polylineOptions = PolylineOptions()
                .color(ContextCompat.getColor(requireContext(), R.color.purple_500))
                .width(10f)
                .addAll(pathPoints)
            polyline = mMap.addPolyline(polylineOptions)
        } else {
            // Update Polyline with new path points
            polyline?.points = pathPoints
        }

        // Move camera to current location
        mMap.animateCamera(CameraUpdateFactory.newLatLng(currentLatLng))
    }

    private fun toggleTracking() {
        if (isTracking) {
            // Stop tracking
            isTracking = false
            binding.btnPlayStop.setImageResource(R.drawable.ic_play)
            handler.removeCallbacks(timeUpdater)

            // Log end time
            val endTime = Timestamp.now()

            // Calculate elapsed time
            val elapsedTime = System.currentTimeMillis() - startTime

            // Calculate average speed
            val hoursElapsed = elapsedTime / (1000.0 * 60 * 60)
            val averageSpeed = if (hoursElapsed > 0) totalDistance / hoursElapsed else 0.0

            // Based on average speed, select MET value
            val met = when {
                averageSpeed < 5 -> 3.3 // Walk
                averageSpeed < 8 -> 6.0 // Jog
                averageSpeed < 12 -> 8.0 // Run
                else -> 10.0 // High intensity running or other high intensity activities
            }

            // Calculate activity time (hours)
            val activityTimeHours = hoursElapsed

            // Calculate calories
            val caloriesBurned = met * userWeight * activityTimeHours

            // Create TrackData object
            trackData = TrackData(
                userId = FirebaseAuth.getInstance().currentUser?.uid ?: "",
                startTime = Timestamp(Date(startTime)),
                endTime = endTime,
                distance = totalDistance,
                averageSpeed = averageSpeed,
                caloriesBurned = caloriesBurned,
                path = pathPoints.map { GeoPoint(it.latitude, it.longitude) },
                photos = photoList
            )

            // Upload track data to Firestore
            currentTrackId?.let { trackId ->
                val summaryData = hashMapOf(
                    "endTime" to endTime,
                    "distance" to totalDistance,
                    "averageSpeed" to averageSpeed,
                    "caloriesBurned" to caloriesBurned,
                    "path" to pathPoints.map { GeoPoint(it.latitude, it.longitude) },
                    "photos" to photoList
                )
                firestore.collection("tracks")
                    .document(trackId)
                    .update(summaryData)
                    .addOnSuccessListener {
                        Toast.makeText(requireContext(), "Trajectory data uploaded successfully!", Toast.LENGTH_SHORT).show()
                        Log.d("HomeFragment", "Trajectory data has been updated.")
                    }
                    .addOnFailureListener { e ->
                        Toast.makeText(requireContext(), "Trajectory data upload failed:${e.message}", Toast.LENGTH_SHORT).show()
                        Log.w("HomeFragment", "Failed to update trajectory data", e)
                    }
            }


            // Reset tracking data
            startTime = 0
            totalDistance = 0.0
            pathPoints.clear()
            polyline?.remove()
            polyline = null
            binding.tvDistance.text = "0.0 km"
            binding.tvTime.text = "00:00:00"
            binding.tvAcceleration.text = "0.0 km/h"
            binding.tvCalories.text = "0.00 kcal"
            previousLocation = null
        } else {
            // Start tracking
            isTracking = true
            // Initialize or reset photoList
            photoList.clear()
            binding.btnPlayStop.setImageResource(R.drawable.ic_stop)
            startTime = System.currentTimeMillis()
            Toast.makeText(requireContext(), "Start Tracking", Toast.LENGTH_SHORT).show()
            handler.post(timeUpdater)

            // Create a new track in Firestore
            currentTrackId = UUID.randomUUID().toString();
            val trackDataInitial = hashMapOf(
                "userId" to (FirebaseAuth.getInstance().currentUser?.uid ?: ""),
                "startTime" to Timestamp(Date(startTime)),
                "endTime" to null,
                "distance" to 0.0,
                "averageSpeed" to 0.0,
                "caloriesBurned" to 0.0,
                "path" to emptyList<GeoPoint>(),
                "photos" to emptyList<PhotoData>()
            )
            firestore.collection("tracks")
                .document(currentTrackId!!)
                .set(trackDataInitial)
                .addOnSuccessListener {
                    Log.d("HomeFragment", "Track created with ID: $currentTrackId")
                    Toast.makeText(requireContext(), "Track created", Toast.LENGTH_SHORT).show()
                }
                .addOnFailureListener { e ->
                    Log.w("HomeFragment", "Failed to create track", e)
                    Toast.makeText(requireContext(), "Unable to create track", Toast.LENGTH_SHORT).show()
                }
        }
    }

    private fun uploadTrackData(trackData: TrackData) {
        firestore.collection("tracks")
            .add(trackData)
            .addOnSuccessListener { documentReference ->
                Toast.makeText(requireContext(), "Track data uploaded successfully!", Toast.LENGTH_SHORT).show()
            }
            .addOnFailureListener { e ->
                Toast.makeText(requireContext(), "Track data upload failed：${e.message}", Toast.LENGTH_SHORT).show()
            }
    }

    // Check and request permission.
    private fun checkAndRequestPermissions(): Boolean {
        val cameraPermission = ContextCompat.checkSelfPermission(
            requireContext(), Manifest.permission.CAMERA
        )
        /*val storagePermission = ContextCompat.checkSelfPermission(
            requireContext(), Manifest.permission.WRITE_EXTERNAL_STORAGE
        )*/

        val listPermissionsNeeded = mutableListOf<String>()

        if (cameraPermission != PackageManager.PERMISSION_GRANTED) {
            listPermissionsNeeded.add(Manifest.permission.CAMERA)
        }

        /*if (storagePermission != PackageManager.PERMISSION_GRANTED) {
            listPermissionsNeeded.add(Manifest.permission.WRITE_EXTERNAL_STORAGE)
        }*/

        return if (listPermissionsNeeded.isNotEmpty()) {
            //requestPermissions(listPermissionsNeeded.toTypedArray(), REQUEST_PERMISSIONS_CODE)
            requestPermissionsLauncher.launch(listPermissionsNeeded.toTypedArray())
            false
        } else {
            true
        }
    }

    private val requestPermissionsLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        // Handle the result of each permission request here
        val allPermissionsGranted = permissions.entries.all { it.value }
        if (allPermissionsGranted) {
            // All required permissions are granted, start the camera or location updates as needed
            dispatchTakePictureIntent()
        } else {
            Toast.makeText(requireContext(), "Permission denied, unable to take photo", Toast.LENGTH_SHORT).show()
        }
    }


    companion object {
        private const val REQUEST_PERMISSIONS_CODE = 100
        private const val REQUEST_TAKE_PHOTO = 1
    }

    // Handle permission request results
    /*override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQUEST_PERMISSIONS_CODE) {
            var allGranted = true
            for (result in grantResults) {
                if (result != PackageManager.PERMISSION_GRANTED) {
                    allGranted = false
                    break
                }
            }
            if (allGranted) {
                dispatchTakePictureIntent()
            } else {
                Toast.makeText(requireContext(), "Permission denied, unable to take photo", Toast.LENGTH_SHORT).show()
            }
        }
    }*/

    // Activate Take Picture Intent
    private fun dispatchTakePictureIntent() {
        val takePictureIntent = Intent(MediaStore.ACTION_IMAGE_CAPTURE)
        // Ensure that there is a camera application to handle this Intent.
        if (takePictureIntent.resolveActivity(requireContext().packageManager) != null) {
            // Create a file to save photos.
            var photoFile: File? = null
            try {
                photoFile = createImageFile()
            } catch (ex: IOException) {
                // Error occurred while creating the file
                Toast.makeText(requireContext(), "Failed to create image file", Toast.LENGTH_SHORT).show()
            }

            // Continue only if the file was successfully created
            if (photoFile != null) {
                val photoURI: Uri = FileProvider.getUriForFile(
                    requireContext(),
                    "${requireContext().packageName}.fileprovider",
                    photoFile
                )
                takePictureIntent.putExtra(MediaStore.EXTRA_OUTPUT, photoURI)
                startActivityForResult(takePictureIntent, REQUEST_TAKE_PHOTO)
            }
        } else {
            Toast.makeText(requireContext(), "No camera app available", Toast.LENGTH_SHORT).show()
        }
    }

    // Create a file to save photos
    @Throws(IOException::class)
    private fun createImageFile(): File {
        // Create an image file name
        val timeStamp: String = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val storageDir: File? = requireContext().getExternalFilesDir(Environment.DIRECTORY_PICTURES)
        return File.createTempFile(
            "JPEG_${timeStamp}_", /* Prefix */
            ".jpg", /* Suffix */
            storageDir /* Storage Directory for the photo */
        ).apply {
            // Save the path for future use.
            currentPhotoPath = absolutePath
        }
    }

    // Handle the result of the photo taking activity
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQUEST_TAKE_PHOTO && resultCode == Activity.RESULT_OK) {
            // The photo has been saved to the specified path.
            // Upload the photo to Firebase Storage
            uploadPhotoToFirebase(currentPhotoPath)
        }
    }

    // Upload photo to Firebase Storage
    @SuppressLint("MissingPermission")
    private fun uploadPhotoToFirebase(photoPath: String) {
        val file = Uri.fromFile(File(photoPath))
        val currentUser = FirebaseAuth.getInstance().currentUser
        if (currentUser == null) {
            Toast.makeText(requireContext(), "Please log in first", Toast.LENGTH_SHORT).show()
            return
        }

        val userId = currentUser.uid
        val fileName = "photo_${System.currentTimeMillis()}.jpg"
        val storageRef = FirebaseStorage.getInstance().reference.child("users/$userId/photos/$fileName")

        storageRef.putFile(file)
            .addOnSuccessListener {
                storageRef.downloadUrl.addOnSuccessListener { uri ->
                    val photoUrl = uri.toString()
                    // Get current location
                    fusedLocationClient.lastLocation
                        .addOnSuccessListener { location ->
                            if (location != null) {
                                val photoData = PhotoData(
                                    photoUrl = photoUrl,
                                    latitude = location.latitude,
                                    longitude = location.longitude
                                )
                                photoList.add(photoData)
                                Toast.makeText(requireContext(), "Photo uploaded successfully.", Toast.LENGTH_SHORT).show()
                                // Update photos array in Firestore
                                currentTrackId?.let { trackId ->
                                    firestore.collection("tracks")
                                        .document(trackId)
                                        .update("photos", com.google.firebase.firestore.FieldValue.arrayUnion(photoData))
                                        .addOnSuccessListener {
                                            Log.d("HomeFragment", "The photo has been added to the photos array.")
                                        }
                                        .addOnFailureListener { e ->
                                            Log.w("HomeFragment", "Failed to add photo to the photos array.", e)
                                        }
                                }
                            } else {
                                Toast.makeText(requireContext(), "Unable to obtain current location, photos not associated", Toast.LENGTH_SHORT).show()
                            }
                        }
                        .addOnFailureListener { e ->
                            Toast.makeText(requireContext(), "Failed to get location: ${e.message}", Toast.LENGTH_SHORT).show()
                        }
                }
            }
            .addOnFailureListener { e ->
                Toast.makeText(requireContext(), "Photo upload failed: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }

    private fun loadUserProfile() {
        val currentUser = FirebaseAuth.getInstance().currentUser
        if (currentUser == null) {
            Toast.makeText(requireContext(), "User is not logged in", Toast.LENGTH_SHORT).show()
            return
        }

        val userId = currentUser.uid

        firestore.collection("users").document(userId)
            .get()
            .addOnSuccessListener { document ->
                if (document.exists()) {
                    val userProfile = document.toObject(User::class.java)
                    userProfile?.let { profile ->
                        if (profile.weight > 0 ){
                            userWeight = profile.weight
                        }
                    }
                }
            }
            .addOnFailureListener { exception ->
            }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        try {
            fusedLocationClient.removeLocationUpdates(locationCallback)
        } catch (e: Exception) {
            // Handle exception, e.g., print log or display error message
            e.printStackTrace()
        }

        // Remove update callback
        handler.removeCallbacks(timeUpdater)

        // Release Polyline
        polyline?.remove()
        polyline = null

        // Clear path points
        pathPoints.clear()

        // Unregister sensor listeners (extra security measure)
        sensorManager.unregisterListener(this)

        musicPlayerManager.removeListener(playerListener)
        musicPlayerManager.release()

        mediaPlayer.release() // Release media player resources

        mMap.clear() // To resolve multiple markers issue

        // Cleaning up bindings
        _binding = null
    }

    override fun onResume() {
        super.onResume()
        accelerometer?.also { accel ->
            sensorManager.registerListener(this, accel, SensorManager.SENSOR_DELAY_NORMAL)
        }
    }

    override fun onPause() {
        super.onPause()
        sensorManager.unregisterListener(this)
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event?.sensor?.type == Sensor.TYPE_ACCELEROMETER) {
            val x = event.values[0]
            val y = event.values[1]
            val z = event.values[2]

            // Find the axis with the maximum acceleration
            val maxAxis = when {
                x >= y && x >= z -> "X"
                y >= x && y >= z -> "Y"
                else -> "Z"
            }

            val maxAcceleration = when (maxAxis) {
                "X" -> x
                "Y" -> y
                else -> z
            }

            // Update UI to display maximum acceleration
           // binding.tvAcceleration?.text = "Max Acceleration Axis: $maxAxis, Value: %.2f m/s²".format(maxAcceleration)

            // Calculate total acceleration
            val acceleration = Math.sqrt((x * x + y * y + z * z).toDouble())

            // If acceleration exceeds threshold, display fall warning
            if (acceleration > fallThreshold) {
                lastFallTime = System.currentTimeMillis()
                showFallAlert() // Show fall warning window
            }
        }
    }


    override fun onAccuracyChanged(p0: Sensor?, p1: Int) {
    }


    private fun showFallAlert() {
        // If a dialog box is already displayed, return directly
        if (alertDialog?.isShowing == true) return

        // Create a fall prompt dialog
        alertDialog = AlertDialog.Builder(requireContext())
            .setTitle("Fall detected")
            .setMessage("Please confirm whether it is safe. If you do not respond, the alarm will be triggered after 20 seconds.")
            .setCancelable(false)
            .setPositiveButton("I'm fine") { dialog, _ ->
                // User confirms safety and cancels the alarm
                cancelAlarm()
                dialog.dismiss()
            }
            .show()

        // 20-second countdown, trigger alarm if not closed
        handler.postDelayed({
            if (alertDialog?.isShowing == true) {
                // User does not respond, triggering an alarm
                triggerAlarm()
            }
        }, alertTimeout)
    }

    private fun triggerAlarm() {
        // Play alarm sound
        mediaPlayer.isLooping = true
        mediaPlayer.start()

        // Update the dialog to show a button to stop the alert
        alertDialog?.apply {
            setMessage("The alarm has been triggered! Click the button to stop the alarm.")
            setButton(AlertDialog.BUTTON_POSITIVE, "Stop the alarm") { _, _ ->
                cancelAlarm()
            }
        }
    }

    private fun cancelAlarm() {
        // Stop the alarm sound
        if (mediaPlayer.isPlaying) {
            mediaPlayer.stop()
            mediaPlayer.prepare() // Ready for next play
        }

        // Remove countdown callback
        handler.removeCallbacksAndMessages(null)
    }

}