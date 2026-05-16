package com.example.gmapdemo.ui.weather
import android.Manifest
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.gmapdemo.R
import com.example.gmapdemo.adapter.ForecastAdapter
import com.example.gmapdemo.databinding.FragmentWeatherBinding
import com.example.gmapdemo.bean.CurrentWeather
import com.example.gmapdemo.bean.Data
import com.example.gmapdemo.bean.ForecastModel
import com.example.gmapdemo.viewmodel.MainViewModel
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class WeatherFragment : Fragment() {

    private var _binding: FragmentWeatherBinding? = null
    private val binding get() = _binding!!

    private val viewModel: MainViewModel by viewModels()
    private lateinit var fusedLocationProviderClient: FusedLocationProviderClient

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentWeatherBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        fusedLocationProviderClient = LocationServices.getFusedLocationProviderClient(requireContext())

        // Check location permissions
        if (checkPermissions()) {
            CoroutineScope(Dispatchers.IO).launch {
                getLocation()
            }
        } else {
            requestPermissions()
        }

        // Set RecyclerView
        binding.recyclerForecast.layoutManager = LinearLayoutManager(requireContext())

        // Observe ViewModel data
        viewModel.currentWeatherLiveData.observe(viewLifecycleOwner) {
            showMainInfo(it)
        }
        viewModel.forecastLiveData.observe(viewLifecycleOwner) {
            showWeatherOnRecycler(it.data)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun checkPermissions(): Boolean {
        return ActivityCompat.checkSelfPermission(
            requireContext(), Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED &&
                ActivityCompat.checkSelfPermission(
                    requireContext(), Manifest.permission.ACCESS_COARSE_LOCATION
                ) == PackageManager.PERMISSION_GRANTED
    }

    private fun requestPermissions() {
        requestPermissions(
            arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION),
            1001
        )
    }

    private fun getLocation() {
        val ct = CancellationTokenSource()

        // No need to check permissions again, because it has already been requested and confirmed in MainActivity.
        fusedLocationProviderClient
            .getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, ct.token)
            .addOnCompleteListener {
                val location = it.result
                if (location != null) {
                    viewModel.getCurrentWeather(location.latitude, location.longitude)
                    viewModel.getForecastWeather(location.latitude, location.longitude)
                } else {
                    Toast.makeText(requireContext(), "Unable to get location", Toast.LENGTH_SHORT).show()
                }
            }
    }


    private fun showMainInfo(currentWeather: CurrentWeather) {
        binding.apply {
            currentWeather.data.forEach {
                tvCityName.text = it.city_name
                tvMainTemp.text = "${it.temp.toInt()} °C"
                tvWindSpeed.text = "Wind: ${it.wind_spd.toInt()} m/s"
                tvFeelsLike.text = "Feels like: ${it.app_temp.toInt()} °C"
                tvDescription.text = it.weather.description
                imageMain.setImageDrawable(getMainBackground(it.weather.description))

            }
        }
    }

    private fun showWeatherOnRecycler(data: List<Data>) {
        binding.progressCircle.visibility = View.INVISIBLE
        val forecastModels = data.map { track ->
            ForecastModel(
                max_temp = track.max_temp,
                min_temp = track.min_temp,
                imageIcon = getForecastIcon(track.weather.description),
                imageBackground = getForecastBackground(track.weather.description)
            )
        }
        binding.recyclerForecast.adapter = ForecastAdapter(models = forecastModels)
    }

    private fun getMainBackground(description: String): Drawable? {
        return when {
            description.contains("Cloudy", ignoreCase = true) -> ContextCompat.getDrawable(requireContext(), R.drawable.ic_main_cloud)
            description.contains("Rain", ignoreCase = true) -> ContextCompat.getDrawable(requireContext(), R.drawable.ic_main_rain)
            description.contains("Snow", ignoreCase = true) -> ContextCompat.getDrawable(requireContext(), R.drawable.ic_main_snow)
            description.contains("thunderstorm", ignoreCase = true) -> ContextCompat.getDrawable(requireContext(), R.drawable.ic_main_thunder)
            description.contains("Flurries", ignoreCase = true) ||
                    description.contains("Mist", ignoreCase = true) ||
                    description.contains("Smoke", ignoreCase = true) ||
                    description.contains("Haze", ignoreCase = true) ||
                    description.contains("Sand/dust", ignoreCase = true) ||
                    description.contains("Fog", ignoreCase = true) ||
                    description.contains("Freezing Fog", ignoreCase = true) -> ContextCompat.getDrawable(requireContext(), R.drawable.ic_main_fog)
            else -> ContextCompat.getDrawable(requireContext(), R.drawable.ic_main_sun)
        }
    }

    private fun getForecastBackground(description: String): Drawable? {
        return when {
            description.contains("clouds", ignoreCase = true) -> ContextCompat.getDrawable(requireContext(), R.drawable.ic_forecast_cloud)
            description.contains("Rain", ignoreCase = true) -> ContextCompat.getDrawable(requireContext(), R.drawable.ic_forecast_cloud)
            description.contains("Snow", ignoreCase = true) -> ContextCompat.getDrawable(requireContext(), R.drawable.ic_forecast_snow)
            else -> ContextCompat.getDrawable(requireContext(), R.drawable.ic_forecast_sun)
        }
    }

    private fun getForecastIcon(description: String): Drawable? {
        return when {
            description.contains("clouds", ignoreCase = true) -> ContextCompat.getDrawable(requireContext(), R.drawable.ic_cloud_small_icon)
            description.contains("Rain", ignoreCase = true) -> ContextCompat.getDrawable(requireContext(), R.drawable.ic_rain_small_icon)
            description.contains("Snow", ignoreCase = true) -> ContextCompat.getDrawable(requireContext(), R.drawable.ic_snow_small_icon)
            description.contains("thunderstorm", ignoreCase = true) -> ContextCompat.getDrawable(requireContext(), R.drawable.ic_thunderstorm_small_icon)
            description.contains("Flurries", ignoreCase = true) ||
                    description.contains("Mist", ignoreCase = true) ||
                    description.contains("Smoke", ignoreCase = true) ||
                    description.contains("Haze", ignoreCase = true) ||
                    description.contains("Sand/dust", ignoreCase = true) ||
                    description.contains("Fog", ignoreCase = true) ||
                    description.contains("Freezing Fog", ignoreCase = true) -> ContextCompat.getDrawable(requireContext(), R.drawable.ic_fog_small_icon)

            else -> ContextCompat.getDrawable(requireContext(), R.drawable.ic_sun_small_icon)
        }
    }
}
