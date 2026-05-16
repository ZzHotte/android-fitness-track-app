package com.example.gmapdemo.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.gmapdemo.BuildConfig
import com.example.gmapdemo.bean.CurrentWeather
import com.example.gmapdemo.bean.Forecast
import com.example.gmapdemo.retrofit.RetrofitInstance
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainViewModel : ViewModel() {

    private val mutableCurrentWeatherLiveData = MutableLiveData<CurrentWeather>()
    val currentWeatherLiveData: MutableLiveData<CurrentWeather> = mutableCurrentWeatherLiveData

    private val mutableForecastLiveData = MutableLiveData<Forecast>()
    val forecastLiveData: LiveData<Forecast> = mutableForecastLiveData

    private val weatherApi = RetrofitInstance.service

    fun getCurrentWeather(lat: Double, lon: Double) {
        viewModelScope.launch {
            val currentWeather = withContext(Dispatchers.IO) {
                weatherApi.getCurrentWeather(
                    lat = lat,
                    lon = lon,
                    key = BuildConfig.WEATHERBIT_API_KEY
                )
            }
            mutableCurrentWeatherLiveData.value = currentWeather
        }
    }

    fun getForecastWeather(lat: Double, lon: Double) {
        viewModelScope.launch {
            val forecast = withContext(Dispatchers.IO) {
                weatherApi.getForecastWeather(
                    lat = lat,
                    lon = lon,
                    key = BuildConfig.WEATHERBIT_API_KEY
                )
            }
            mutableForecastLiveData.value = forecast
        }
    }
}