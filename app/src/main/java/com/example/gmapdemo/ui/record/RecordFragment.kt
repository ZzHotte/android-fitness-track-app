package com.example.gmapdemo.ui.record

import android.app.DatePickerDialog
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.gmapdemo.adapter.TrackAdapter
import com.example.gmapdemo.bean.TrackData
import com.example.gmapdemo.databinding.FragmentRecordBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import java.util.Calendar
import java.util.Date
import kotlin.math.roundToInt

class RecordFragment : Fragment() {

    private var _binding: FragmentRecordBinding? = null
    private val binding get() = _binding!!

    private lateinit var firestore: FirebaseFirestore
    private lateinit var auth: FirebaseAuth
    private lateinit var trackAdapter: TrackAdapter
    private val trackList = mutableListOf<TrackData>()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentRecordBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        firestore = FirebaseFirestore.getInstance()
        auth = FirebaseAuth.getInstance()

        // Set up RecyclerView
        trackAdapter = TrackAdapter(trackList) { track ->
            // Handle track item click (e.g., navigate to TrackDetailActivity)

            val intent = Intent(requireContext(), TrackDetailActivity::class.java)
            intent.putExtra("trackId", track.documentId)
            startActivity(intent)
        }

        binding.recyclerViewTracks.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = trackAdapter
        }

        binding.tvCurrentDate.setOnClickListener {
            // Display date picker dialog
            val calendar = Calendar.getInstance()
            val year = calendar.get(Calendar.YEAR)
            val month = calendar.get(Calendar.MONTH)
            val day = calendar.get(Calendar.DAY_OF_MONTH)

            // Create and show date picker dialog
            val datePickerDialog = DatePickerDialog(requireContext(), { _, selectedYear, selectedMonth, selectedDay ->
                // Set selected date in TextView
                val selectedDate = "%04d-%02d-%02d".format(selectedYear, selectedMonth + 1, selectedDay)
                binding.tvCurrentDate.text = selectedDate
            }, year, month, day)

            datePickerDialog.show()
        }

        // Fetch and display track data
        fetchTracks()
    }

    // Generate a bitmap image of the track
    private fun generateTrackBitmap(): Bitmap {
        val width = 200
        val height = 200
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = Paint().apply {
            color = Color.RED
            style = Paint.Style.STROKE
            strokeWidth = 8f
            isAntiAlias = true
        }

        // Draw a sample track path
        val path = Path().apply {
            moveTo(20f, 180f)
            lineTo(60f, 140f)
            lineTo(100f, 160f)
            lineTo(140f, 80f)
            lineTo(180f, 100f)
        }

        canvas.drawColor(Color.WHITE) // Set background color
        canvas.drawPath(path, paint) // Draw path on canvas

        return bitmap
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun fetchTracks() {
        val currentUser = auth.currentUser
        if (currentUser != null) {
            firestore.collection("tracks")
                .whereEqualTo("userId", currentUser.uid)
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
                    calculateTotalStats()
                }
                .addOnFailureListener { exception ->
                    Log.d("RecordFragment", "Error getting tracks: ${exception.message}")
                }
        }
    }

    private fun calculateTotalStats() {
        var totalCalories = 0.0
        var totalDistance = 0.0
        var totalDuration = 0L

        // Calculate the total calories, distance, and duration of all tracks
        for (track in trackList) {
            totalCalories += track.caloriesBurned
            totalDistance += track.distance

            // Calculate duration of each track and add to total duration
            val duration = track.endTime?.toDate()?.time?.minus(track.startTime.toDate().time) ?: 0L
            totalDuration += duration
        }

        val totalMinutes = (totalDuration / (1000 * 60)).toInt()

        val adjustedMinutes = if (totalMinutes == 0) 10 else totalMinutes * 10
        val adjustedDistance = if (totalDistance == 0.0) 10 else (totalDistance * 10).toInt()
        val adjustedCalories = if (totalCalories == 0.0) 10 else (totalCalories * 10).toInt()

        // Update progress bar with adjusted values
        binding.progressSteps.progress = adjustedDistance
        binding.progressCalories.progress = adjustedCalories
        binding.progressTime.progress = adjustedMinutes

        // Update TextViews with actual values
        binding.tvTotalSteps.text = String.format("%.2f KM", totalDistance)
        binding.tvTotalCalories.text = "${totalCalories.roundToInt()} KCAL"
        binding.tvTotalTime.text = "$totalMinutes MIN"
    }

    // Generate mock track data for testing
    private fun generateMockTracks() {
        trackList.clear()

        val currentTime = System.currentTimeMillis()
        for (i in 1..10) {
            val startTimeMillis = currentTime - (i * 2 * 60 * 60 * 1000) // Start time within the past 2 hours
            val endTimeMillis = currentTime - (i * 60 * 60 * 1000) // End time 1 hour after start

            val track = TrackData(
                userId = auth.currentUser?.uid ?: "test_user",
                startTime = com.google.firebase.Timestamp(Date(startTimeMillis)),
                endTime = com.google.firebase.Timestamp(Date(endTimeMillis)),
                distance = (1..10).random() * 0.5, // Random distance, 0.5 km to 5 km
                caloriesBurned = (50..500).random().toDouble() // Random calories, 50 to 500 kcal
            )
            trackList.add(track)
        }

        trackAdapter.notifyDataSetChanged()
        calculateTotalStats()
    }
}
