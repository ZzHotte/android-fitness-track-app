package com.example.gmapdemo.adapter

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.gmapdemo.R
import com.example.gmapdemo.bean.TrackData
import java.text.SimpleDateFormat
import java.util.Locale

class TrackAdapter(
    private val tracks: List<TrackData>,
    private val onItemClick: (TrackData) -> Unit
) : RecyclerView.Adapter<TrackAdapter.TrackViewHolder>() {

    inner class TrackViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val textViewDistance: TextView = itemView.findViewById(R.id.textViewDistance)
        val textViewTime: TextView = itemView.findViewById(R.id.textViewTime)
        val textViewAverageSpeed: TextView = itemView.findViewById(R.id.textViewAverageSpeed)
        val textViewCalories: TextView = itemView.findViewById(R.id.textViewCalories)
        val imageViewIcon: ImageView = itemView.findViewById(R.id.imageViewIcon)

        init {
            itemView.setOnClickListener {
                val position = adapterPosition
                if (position != RecyclerView.NO_POSITION) {
                    onItemClick(tracks[position])
                }
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TrackViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.track_item, parent, false)
        return TrackViewHolder(view)
    }

    override fun onBindViewHolder(holder: TrackViewHolder, position: Int) {
        val track = tracks[position]


        holder.textViewDistance.text = "Distance: %.2f km".format(track.distance)
        holder.textViewAverageSpeed.text = "Average Speed: %.2f km/h".format(track.averageSpeed)
        holder.textViewCalories.text = "Calories: %.2f kcal".format(track.caloriesBurned)


        val dateFormat = SimpleDateFormat("MM-dd HH:mm", Locale.getDefault())
        holder.textViewTime.text = "Time: ${dateFormat.format(track.startTime.toDate())}"

        // Generate a motion trajectory and set it as the image of the ImageView.
        val trackBitmap = generateTrackBitmap()
        holder.imageViewIcon.setImageBitmap(trackBitmap) // Setting track bitmap
    }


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

        // Draw the simulated movement trajectory.
        val path = Path().apply {
            moveTo(20f, 180f)
            lineTo(60f, 140f)
            lineTo(100f, 160f)
            lineTo(140f, 80f)
            lineTo(180f, 100f)
        }

        canvas.drawColor(Color.WHITE) // Set the background to white.
        canvas.drawPath(path, paint) // Draw trajectory path

        return bitmap
    }

    override fun getItemCount(): Int = tracks.size
}